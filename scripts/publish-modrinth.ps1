#requires -Version 7.0
<#
.SYNOPSIS
    将 Advanced Player Detector 的全部版本发布到 Modrinth。

.DESCRIPTION
    读取令牌后执行：项目不存在则创建草稿（含图标），随后上传各版本的 JAR，
    最后在项目仍为草稿/被拒时提交审核。已存在的版本号会自动跳过，可重复执行。

    令牌来源优先级：-Token 参数 > 环境变量 MODRINTH_TOKEN > 用户目录下的 .modrinth_token 文件。

.EXAMPLE
    .\scripts\publish-modrinth.ps1

.EXAMPLE
    .\scripts\publish-modrinth.ps1 -SkipSubmit
#>
[CmdletBinding()]
param(
    [string]$Token,
    [string]$ProjectSlug = "adv-player-detector",
    [switch]$SkipSubmit
)

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$api = "https://api.modrinth.com/v2"
$fabricApiId = "P7dR8mSH"
$modMenuId = "mOgUt4GM"

# 版本矩阵与默认版本以 settings.gradle.kts 为准，避免脚本与构建配置漂移
$settingsText = Get-Content (Join-Path $root "settings.gradle.kts") -Raw -Encoding UTF8
$vcsVersion = ([regex]::Match($settingsText, 'vcsVersion\s*=\s*"([^"]+)"')).Groups[1].Value
if (-not $vcsVersion) { throw "未能从 settings.gradle.kts 解析出 vcsVersion" }

$targets = [regex]::Matches($settingsText, 'version\("([^"]+)"\)') |
    ForEach-Object { @{ Mc = $_.Groups[1].Value; Featured = ($_.Groups[1].Value -eq $vcsVersion) } }
if ($targets.Count -eq 0) { throw "未能从 settings.gradle.kts 解析出版本矩阵" }

$propsPath = Join-Path $root "versions\$vcsVersion\gradle.properties"
if (-not (Test-Path $propsPath)) { throw "缺少版本属性文件：$propsPath" }
$modVersion = ([regex]::Match((Get-Content $propsPath -Raw -Encoding UTF8), '(?m)^mod_version=(.+)$')).Groups[1].Value.Trim()
if (-not $modVersion) { throw "未能从 $propsPath 解析出 mod_version" }

$userAgent = "AdvancedPlayerDetector/$modVersion"

if (-not $Token) {
    if ($env:MODRINTH_TOKEN) {
        $Token = $env:MODRINTH_TOKEN.Trim()
    }
    else {
        $tokenFile = Join-Path $env:USERPROFILE ".modrinth_token"
        if (Test-Path $tokenFile) { $Token = (Get-Content $tokenFile -Raw).Trim() }
    }
}
else {
    $Token = $Token.Trim()
}
if (-not $Token) {
    throw "未找到 Modrinth 令牌：请设置环境变量 MODRINTH_TOKEN，或把令牌写入 $env:USERPROFILE\.modrinth_token"
}

$script:headers = @{ Authorization = $Token; "User-Agent" = $userAgent }

function Invoke-Modrinth {
    param(
        [Parameter(Mandatory)][string]$Method,
        [Parameter(Mandatory)][string]$Uri,
        [hashtable]$Form,
        [string]$Json,
        [switch]$AllowNotFound
    )
    for ($attempt = 1; $attempt -le 5; $attempt++) {
        try {
            $params = @{ Method = $Method; Uri = $Uri; Headers = $script:headers; TimeoutSec = 180 }
            if ($Form) { $params.Form = $Form }
            elseif ($Json) { $params.Body = $Json; $params.ContentType = "application/json" }
            return Invoke-RestMethod @params
        }
        catch {
            $status = 0
            if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
            if ($status -eq 404 -and $AllowNotFound) { return $null }
            if ($attempt -lt 5 -and ($status -eq 429 -or $status -ge 500)) {
                $wait = $attempt * 5
                $retryAfter = $_.Exception.Response.Headers.RetryAfter
                if ($retryAfter -and $retryAfter.Delta) { $wait = [int]$retryAfter.Delta.TotalSeconds }
                Write-Host "  HTTP $status，$wait 秒后重试（第 $attempt 次）..." -ForegroundColor Yellow
                Start-Sleep -Seconds $wait
                continue
            }
            $detail = $_.ErrorDetails.Message
            throw "请求失败 [$Method $Uri] HTTP $status`n$detail`n$($_.Exception.Message)"
        }
    }
}

Write-Host "== 检查 Modrinth 项目 ==" -ForegroundColor Cyan
$project = Invoke-Modrinth -Method Get -Uri "$api/project/$ProjectSlug" -AllowNotFound
if ($project) {
    Write-Host "项目已存在：$($project.title)（$($project.id)），状态 $($project.status)"
}

if (-not $project) {
    Write-Host "项目不存在，正在创建草稿..." -ForegroundColor Cyan
    $bodyPath = Join-Path $PSScriptRoot "modrinth-description.md"
    if (-not (Test-Path $bodyPath)) { throw "缺少项目描述文件：$bodyPath" }
    $iconPath = Join-Path $root "src\main\resources\assets\adv_player_detector\icon.png"
    if (-not (Test-Path $iconPath)) { throw "缺少模组图标：$iconPath" }

    $projectData = @{
        slug         = $ProjectSlug
        title        = "Advanced Player Detector"
        description  = "A highly customizable player detector block with GUI configuration, selection wand, delayed command sequences, direction filtering, and redstone output. Supports Minecraft 1.18.2-26.4."
        body         = (Get-Content $bodyPath -Raw -Encoding UTF8)
        categories   = @("utility", "management", "technology")
        client_side  = "required"
        server_side  = "required"
        license_id   = "MIT"
        project_type = "mod"
        source_url   = "https://github.com/XiaoEliot/Advanced-Player-Detector"
        issues_url   = "https://github.com/XiaoEliot/Advanced-Player-Detector/issues"
        is_draft     = $true
    } | ConvertTo-Json -Depth 10 -Compress

    $project = Invoke-Modrinth -Method Post -Uri "$api/project" -Form @{
        data = $projectData
        icon = Get-Item $iconPath
    }
    Write-Host "项目已创建：$($project.id)" -ForegroundColor Green
}

$changelog = @"
### $modVersion

**Multi-version support (1.18.2 - 26.4)**
- One codebase now builds for 11 Minecraft versions: 1.18.2, 1.19.2, 1.19.4, 1.20.1, 1.20.4, 1.20.6, 1.21.1, 1.21.4, 1.21.5, 1.21.11 and 26.4
- Version-specific adapters isolate rendering, NBT, registry, network, command and permission APIs

**Security**
- Console execution is capped at permission level 2, so OP level 2 players can no longer run op/ban/whitelist through the detector GUI

**Fixes**
- Session lifecycle: sequences clean up after completion, fallback commands only run when a sequence is actually interrupted, disconnect handling fixed
- Selection wand re-checks OP level 2 before applying a selection
- Hardened network and config input handling (empty NBT, enum clamping)

**中文**
- 多版本支持：同一份源码构建 1.18.2 - 26.4 共 11 个版本
- 安全修复：控制台执行身份固定为权限等级 2，OP 2 玩家无法再借 GUI 执行 op/ban/whitelist 等高权限命令
- 修复会话生命周期、选区杖权限复检与网络/配置输入健壮性问题
"@

Write-Host "== 读取已有版本 ==" -ForegroundColor Cyan
try {
    $existing = Invoke-Modrinth -Method Get -Uri "$api/project/$($project.id)/version"
}
catch {
    # 幂等性依赖该列表，查询失败必须中止，否则会重复上传全部版本
    throw "无法读取已有版本列表，为避免重复上传已中止：$($_.Exception.Message)"
}
$existingNumbers = @($existing | ForEach-Object { $_.version_number })

$uploaded = 0
$skipped = 0

foreach ($target in $targets) {
    $mc = $target.Mc
    $libs = Join-Path $root "versions\$mc\build\libs"
    if (-not (Test-Path $libs)) { throw "缺少构建目录：$libs（请先运行 .\gradlew.bat :$mc:build）" }

    $expectedName = "adv-player-detector-$modVersion+$mc.jar"
    $jar = Get-ChildItem $libs -Filter $expectedName -File | Select-Object -First 1
    if (-not $jar) {
        throw "未找到 $mc 的构建产物：$libs\$expectedName（请先运行 .\gradlew.bat :$mc:build）"
    }

    $versionNumber = "$modVersion+$mc"
    if ($existingNumbers -contains $versionNumber) {
        Write-Host "跳过 $versionNumber（已存在；如需替换请先在 Modrinth 删除该版本或提升 mod_version）" -ForegroundColor DarkGray
        $skipped++
        continue
    }

    $dependencies = @(@{ project_id = $fabricApiId; dependency_type = "required" })
    if ($mc -ne "26.4") {
        $dependencies += @{ project_id = $modMenuId; dependency_type = "optional" }
    }

    $versionData = @{
        project_id     = $project.id
        name           = "$modVersion for $mc"
        version_number = $versionNumber
        changelog      = "$changelog`n`n---`n`n本版本对应 Minecraft $mc / This build targets Minecraft $mc."
        dependencies   = $dependencies
        game_versions  = @($mc)
        version_type   = "release"
        loaders        = @("fabric")
        featured       = [bool]$target.Featured
        status         = "listed"
        file_parts     = @("file")
        primary_file   = "file"
        environment    = "client_and_server"
    } | ConvertTo-Json -Depth 10 -Compress

    Write-Host "上传 $versionNumber ..." -ForegroundColor Cyan
    $result = Invoke-Modrinth -Method Post -Uri "$api/version" -Form @{
        data = $versionData
        file = $jar
    }
    Write-Host "  完成：$($result.id)" -ForegroundColor Green
    $uploaded++
    Start-Sleep -Milliseconds 800
}

if (-not $SkipSubmit) {
    if ($project.status -in @("draft", "rejected", "withheld")) {
        Write-Host "== 提交审核 ==" -ForegroundColor Cyan
        # 草稿送审需要把状态置为 processing（requested_status 只改变可见性，不会触发审核）
        $submit = @{ status = "processing" } | ConvertTo-Json
        Invoke-Modrinth -Method Patch -Uri "$api/project/$($project.id)" -Json $submit | Out-Null
        Write-Host "已提交审核" -ForegroundColor Green
    }
    else {
        Write-Host "项目当前状态为 $($project.status)，无需重复送审，已跳过" -ForegroundColor Yellow
    }
}

Write-Host ""
Write-Host "完成：上传 $uploaded 个版本，跳过 $skipped 个" -ForegroundColor Green
Write-Host "项目地址：https://modrinth.com/mod/$($project.slug)"
