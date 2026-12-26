# Advanced Player Detector - 高级玩家检测器

[![Minecraft](https://img.shields.io/badge/Minecraft-1.18.2%20~%2026.4-brightgreen)](https://www.minecraft.net/)
[![Fabric](https://img.shields.io/badge/Mod%20Loader-Fabric-dbb979)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-17%20%2F%2021%20%2F%2025-orange)](https://adoptium.net/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

一个功能强大的 Minecraft Fabric 模组，提供高度可定制的玩家检测器方块，支持 GUI 配置、选区杖快速选区、延迟指令调度和红石信号输出。

**Mod ID:** `adv_player_detector`  
**版本:** 1.5.0（多版本工程：同一份源码构建 11 个 Minecraft 版本）

## 支持版本

| Minecraft | Fabric API | Java | 状态 |
|---|---|---|---|
| 1.18.2 | 0.76.0+1.18.2 | 17 | 已支持 |
| 1.19.2 | 0.76.0+1.19.2 | 17 | 已支持 |
| 1.19.4 | 0.87.2+1.19.4 | 17 | 已支持 |
| 1.20.1 | 0.92.2+1.20.1 | 17 | 已支持 |
| 1.20.4 | 0.97.0+1.20.4 | 17 | 已支持（默认激活版本） |
| 1.20.6 | 0.100.8+1.20.6 | 21 | 已支持 |
| 1.21.1 | 0.116.0+1.21.1 | 21 | 已支持 |
| 1.21.4 | 0.119.4+1.21.4 | 21 | 已支持 |
| 1.21.5 | 0.128.1+1.21.5 | 21 | 已支持 |
| 1.21.11 | 0.140.0+1.21.11 | 21 | 已支持 |
| 26.4 | 0.169.2+26.4 | 25 | 已支持 |

> 全部 11 个版本均已构建通过；各版本的关键差异见「[多版本支持](#多版本支持)」章节。

## 功能特性

### 检测模式

- **单点检测** - 在指定坐标检测玩家；检测盒为以 P1 为角的 1×1×1 方块
- **AABB 区域检测** - 在定义的区域内检测玩家；P1/P2 直接作为检测盒的两个角（**不再自动 +1**）
- **小数坐标（精确边界）** - 坐标输入框支持小数（如 `10.5`），可框定 0.1 格精度的边界；区域模式下 P1/P2 直接就是盒子两角，厚度为 0 的轴会自动补 1 格，避免盒子体积为 0 而失效
- **旧存档自动迁移** - 旧版区域盒子按 `[min, max + 1]` 解释，加载时自动换算为精确边界并写入 `CoordsExact` 标记，原有检测范围保持不变

### 选区杖快速选区

- **检测器选区杖**（`adv_player_detector:selection_wand`） - 仿照创世神（WorldEdit）魔杖的用法，两次右键即可设定检测范围，免去在 GUI 里手输坐标
- 堆叠上限 1，已加入创造模式「红石」标签页；模型复用原版金剑贴图（`minecraft:item/golden_sword`）
- **自动判定检测模式** - 两点完全重合时自动切换为「单点」模式，否则切换为「区域」模式
- **精确取点** - 捕获玩家脚部的精确坐标并向下取整到 0.1，支持 0.1 格级别选区
- **零厚度自动补齐** - 区域模式下若某个轴没有厚度，会自动向外补 1 格，避免生成体积为 0、永远无法触发的盒子
- **安全出口** - 潜行 + 右键可随时取消本次选点
- **关联检测器** - 手持选区杖右键「玩家检测器」方块即关联该检测器并进入选区模式（此时不打开 GUI）
- **轻量绑定** - 绑定关系只保存在服务端内存，断线、选完或取消即失效，不写入存档；中途切换手持物品不会丢失会话
- **校验完备** - 需权限节点 `adv_player_detector.wand`（未安装 LuckPerms 或节点未定义时回退 OP 等级 2+）；玩家与检测器必须在同一维度；检测器所在区块未加载时提示靠近（不会为了校验而同步加载区块）；检测器被破坏时提示并自动结束本次选点

### 匹配模式

- **最近玩家** - 仅触发距离检测器最近的玩家
- **全员独立** - 每个玩家独立触发，互不影响
- **抢占锁屏** - 第一个进入区域的玩家锁定检测器，其他玩家无法触发

### 进入方向过滤（闸机 / 逆行检测）

- GUI「匹配与冲突」区域新增「进入方向」设置，可选：任意方向（默认）、+X (东)、-X (西)、+Z (南)、-Z (北)、+Y (上)、-Y (下)
- 仅当玩家**朝指定方向进入**检测范围时才触发指令序列；从其他方向进入不触发
- 方向按两次检测扫描之间的主要移动轴判定；几乎未移动、刚登录 / 切维度（没有上一轮位置）时不触发，避免误报
- 典型用途：闸机正向通行不触发，逆行进入才执行提示或惩罚指令
- 红石输出不受该设置影响，仍按范围内是否有玩家工作

### 指令系统

- **延迟指令调度** - 支持自定义延迟的指令序列
- **占位符支持** - 使用 `%player%` 自动替换为玩家名称
- **@p 选择器支持** - 控制台执行时也会设置命令源位置，使 @p 等选择器正常工作
- **指令长度限制** - 单条指令最大支持 1024 字符
- **指令条数限制** - 单个列表最多 16 条指令，GUI 与服务端双重校验
- **中断机制** - 玩家离开时可中断正在执行的指令序列
- **兜底指令** - 中断后可执行预设的兜底指令
- **执行身份** - 支持以控制台或玩家身份执行指令（控制台固定为权限等级 2，防止 OP 2 配置者借界面执行 `op`/`ban` 等高权限命令）
- **静默执行** - 控制台执行命令时使用静默模式，不广播到聊天栏

### 冲突策略

- **重置** - 取消旧会话，启动新会话
- **并行** - 新旧会话同时执行
- **忽略** - 保持旧会话，忽略新触发

### 红石输出

- **持续状态** - 有玩家时持续输出红石信号
- **脉冲模式** - 检测到玩家时输出指定时长的红石脉冲
- **可调信号强度** - 1-15 级红石信号强度

### GUI 配置界面

- 半透明面板设计（类似原版命令方块风格）
- 半透明深色背景（`0xC0101010`），配合深色标题栏（`0xD0222222`）与深色底栏
- **固定面板 + 内容区整体滚动**架构，面板尺寸固定（最大 420×330，随窗口自适应缩放），不随指令条数增长
- 面板分为三段式布局：
  - **固定标题栏** - 始终显示界面标题
  - **可滚动内容区** - 所有配置项与说明文字整体上下滚动，并裁剪（`enableScissor`/`disableScissor`）到视口内
  - **固定底部按钮栏** - 「保存」「取消」固定在底栏，任何情况下都可见可点击
- 内容区滚动方式：鼠标滚轮、拖动右侧滚动条、点击滚动条轨道（滚动范围由内容总高度决定）
- 清晰的功能分区，通过深色背景条和半透明白色分隔线划分区域：
  - **检测设置** - 检测模式、坐标/区域、间隔等核心参数
  - **匹配与冲突** - 匹配模式、进入方向过滤和重复触发冲突策略
  - **指令序列** - 延迟指令列表及排序操作
  - **中断与兜底** - 中断开关和兜底指令
  - **执行与红石** - 执行身份、红石输出模式、脉冲时长与信号强度
- 规整的布局：所有标签、说明与控件沿同一个游标顺序生成，标签与控件坐标天然对齐
- 实时修改检测参数；滚动时只更新控件 Y 坐标与可见性，不重建控件，因此不会丢失输入焦点与正在编辑的文本
- 指令列表不再分页，直接滚动浏览；「+添加」后会自动滚动到新增行
- 指令左侧显示序号，便于定位和管理
- 指令支持上移/下移/删除排序（▲ / ▼ / ✕）
- 指令旁边有 %P 快捷填入按钮，点击可在光标位置插入 %player%
- 指令条数上限与服务端校验一致（单个列表 16 条），区块标题行显示 `n / 16` 计数器，达到上限时「+添加」按钮禁用并提示原因
- **Tab 键命令自动补全** - 在指令输入框中按 Tab 键触发服务端命令建议查询（需权限节点 `adv_player_detector.suggest`，未安装 LuckPerms 或节点未定义时回退 OP 等级 2+；服务端按节点计算后随界面打开数据下发，仅影响 UI 提示，不是安全边界）
- **内置解释/提示系统**：
  - **悬停提示（Tooltip）** - 鼠标悬停在下拉按钮/输入框上即显示该选项的工作方式，覆盖检测模式、检测间隔、P1/P2 坐标、匹配模式、进入方向、冲突策略、+添加、指令输入框、%P 占位符、延迟、s→t 换算、上移/下移/删除、中断离开、兜底指令、执行身份、红石输出、脉冲时长、信号强度
  - **区域内嵌说明** - 各区域下方提供灰色小字段落说明（随内容滚动），解释该区域内各选项如何配合工作
- 坐标输入框提供占位提示：坐标为 0 时输入框留空，由灰色占位符 `0` 提示默认值，无需每次打开都手动删除预填的 0；保存时空白坐标框按占位符语义视为 0，而切换模式、增删指令等其他交互时空框保留原值，不会静默把坐标重置为 0
- 坐标输入框支持小数输入（如 `10.5`），字符上限 13 位、宽度加大，可容纳 `-30000000.000` 这类合法极值（服务端允许 ±30000000，Y 限制 -64..320；NaN / Infinity 等非有限值由服务端归零）
- 权限校验：打开 GUI 与保存配置需权限节点 `adv_player_detector.edit`（未安装 LuckPerms 或节点未定义时回退 OP 等级 2+）；权限判定通过内嵌的 Fabric Permissions API 完成，无需单独安装
- 兼容 LuckPerms 权限系统：LuckPerms 显式授予（TRUE）放行、显式拒绝（FALSE）拒绝（可压过原版 OP 等级 2），未安装 LuckPerms 时行为与旧版本一致
- Mod Menu 集成支持（26.4 除外：该版本暂无 Mod Menu 集成）

### 权限节点（LuckPerms）

权限判定通过内嵌的 Fabric Permissions API（`me.lucko:fabric-permissions-api`，以 jar-in-jar 打包进模组 JAR，**无需单独安装**；Fabric Loader 会自动与 LuckPerms 自带的同名库去重）完成。判定语义：LuckPerms 显式 TRUE 放行、显式 FALSE 拒绝（可压过原版 OP 等级 2）；未安装 LuckPerms 或节点未定义时回退原版 OP 等级 2+，与旧版本行为一致。

| 权限节点 | 作用 | 说明 |
|---|---|---|
| `adv_player_detector.edit` | 右键打开检测器 GUI、保存配置（C2S `config_sync`） | **安全提示**：授予该节点等价于允许该玩家通过检测器配置以控制台权限等级 2 执行的指令（如 `give`/`tp` 等；`op`/`ban` 需 3+ 不可执行），仅授予可信玩家 |
| `adv_player_detector.wand` | 选区杖绑定检测器与选区应用 | 未安装 LuckPerms 或节点未定义时回退 OP 等级 2+ |
| `adv_player_detector.suggest` | GUI 指令输入框 Tab 命令补全 | 服务端按节点计算后随界面打开数据下发；仅 UI 体验提示，不是安全边界 |

> 兼容性提示：1.20.6+ 的界面打开数据（`DetectorScreenData`）新增了 boolean 字段（Tab 补全权限），属于破坏性线格式变更，客户端与服务端需使用同一版本模组；≤1.20.4 已做旧服务端兼容读取（缺字段默认不允许 Tab 补全）。

### 数据持久化

- 使用 NBT 格式保存所有配置
- 服务器重启后自动恢复设置
- 坐标以 `putDouble` 保存（键名不变，读取时兼容旧 INT 标签）；新增 `EntryDirection`（int 0-6，进入方向）与 `CoordsExact`（boolean，坐标是否已是精确边界）字段
- 1.21.11 / 26.4 的方块实体改用 `ValueInput` / `ValueOutput` 数据 API，写入键名与旧版 `CompoundTag` 路径完全一致，存档可平滑升级

## 安装说明

### 环境要求

本模组按 Minecraft 版本分别构建，请下载与你的游戏版本对应的 JAR：

| Minecraft | Fabric Loader | Fabric API | Java |
|---|---|---|---|
| 1.18.2 | 0.15.3+ | 0.76.0+1.18.2 | 17 |
| 1.19.2 | 0.15.3+ | 0.76.0+1.19.2 | 17 |
| 1.19.4 | 0.15.3+ | 0.87.2+1.19.4 | 17 |
| 1.20.1 | 0.15.3+ | 0.92.2+1.20.1 | 17 |
| 1.20.4 | 0.15.3+ | 0.97.0+1.20.4 | 17 |
| 1.20.6 | 0.15.11+ | 0.100.8+1.20.6 | 21 |
| 1.21.1 | 0.16.14+ | 0.116.0+1.21.1 | 21 |
| 1.21.4 | 0.16.14+ | 0.119.4+1.21.4 | 21 |
| 1.21.5 | 0.16.14+ | 0.128.1+1.21.5 | 21 |
| 1.21.11 | 0.17.3+ | 0.140.0+1.21.11 | 21 |
| 26.4 | 0.20.1+ | 0.169.2+26.4 | 25 |

> 26.4 为官方未混淆版本，构建与运行均需 Java 25；其余版本按上表使用 Java 17 / 21。
> 1.21.11 的 Fabric Loader 下限为 0.17.3：内嵌的 fabric-permissions-api 0.6.1 要求 Loader >=0.17.0，Fabric API 0.140.0+1.21.11 本身也要求 0.17.3+。

### 安装步骤

1. 确保已安装 [Fabric Loader](https://fabricmc.net/use/installer/)
2. 下载 [Fabric API](https://modrinth.com/mod/fabric-api) 并放入 `mods` 文件夹
3. 下载与游戏版本匹配的本模组 JAR（文件名形如 `adv-player-detector-1.5.0+1.20.4.jar`）并放入 `mods` 文件夹
4. 启动游戏

### 从源码构建

```bash
# 克隆仓库
git clone https://github.com/XiaoEliot/Advanced-Player-Detector.git
cd Advanced-Player-Detector

# 构建单个版本（Windows 请改用 .\gradlew.bat :1.20.4:build）
./gradlew :1.20.4:build

# 构建全部 11 个版本
./gradlew build

# 构建产物位于 versions/<版本>/build/libs/adv-player-detector-1.5.0+<版本>.jar
```

> 构建环境说明：
> - Gradle 9.8.0 由 wrapper 固定，**必须用 Java 25 运行**（`JAVA_HOME=C:\Program Files\Java\jdk-25.0.2`）
> - 编译 toolchain 由各版本 `versions/<版本>/gradle.properties` 的 `java_version` 决定：1.18–1.20.4 为 Java 17，1.20.5–1.21.11 为 Java 21，26.4 为 Java 25；Gradle 会自动定位/下载对应 JDK
> - 版本矩阵在 `settings.gradle.kts` 注册（共 11 个版本），当前激活版本由 `stonecutter.gradle.kts` 指定（1.20.4）
> - 1.18.2–1.21.11 走 `build-legacy.gradle.kts`（Mojang 官方映射 + `fabric-loom-remap`）；26.4 走 `build-modern.gradle.kts`（官方未混淆，`fabric-loom`，无需映射）
> - `versions/1.20.4/gradle.properties` 仍保留 `yarn_mappings` 字段，但构建脚本统一使用 Mojang 官方映射，该字段当前未被使用

### 发布到 Modrinth

线上项目：[Advanced Player Detector](https://modrinth.com/mod/adv-player-detector)（项目 ID `9a9ELYd6`）

**前置条件**

1. 先构建全部 11 个版本（`.\gradlew.bat build`），产物需位于 `versions/<版本>/build/libs/`
2. 运行 Gradle 需 Java 25（见上方「从源码构建」的环境说明）
3. 在 Modrinth 账号设置中创建 PAT，权限至少包含：`PROJECT_READ`、`PROJECT_CREATE`、`PROJECT_WRITE`、`VERSION_CREATE`、`VERSION_WRITE`
4. 令牌保存位置（按优先级）：`-Token` 参数 > 环境变量 `MODRINTH_TOKEN` > `%USERPROFILE%\.modrinth_token` 文件

**执行命令**

```powershell
# 上传全部版本并提交审核
.\scripts\publish-modrinth.ps1

# 只上传，不提交审核
.\scripts\publish-modrinth.ps1 -SkipSubmit
```

**脚本行为要点**

- 项目不存在时以草稿创建（正文读取 `scripts/modrinth-description.md`，图标取 `src/main/resources/assets/adv_player_detector/icon.png`）；项目已存在则直接复用
- 版本矩阵与默认版本从 `settings.gradle.kts` 解析，`mod_version` 从 `versions/<vcsVersion>/gradle.properties` 读取，新增版本时无需改脚本
- 按 `adv-player-detector-<mod_version>+<MC版本>.jar` 精确匹配主 JAR，避免误传旧产物
- 每个版本自动配置：对应 Minecraft 版本、`fabric` 加载器、`release` 类型、Fabric API 必需依赖、Mod Menu 可选依赖（26.4 除外）、中英双语 changelog；`vcsVersion`（1.20.4）标记为 featured
- 幂等：已存在的版本号自动跳过，可重复执行；遇到 429 限流或 5xx 会按 `Retry-After` 退避重试（最多 5 次）
- 仅当项目处于 `draft` / `rejected` / `withheld` 时，才 PATCH `status=processing` 提交审核；审核中或已上架时跳过送审

## 多版本支持

### 版本矩阵

| Minecraft | 状态 | 关键差异 |
|---|---|---|
| 1.18.2 | 已支持 | `PoseStack` 渲染 + `CreativeModeTabMixin` 注入红石标签页 + 自绘 tooltip |
| 1.19.2 | 已支持 | 同上 |
| 1.19.4 | 已支持 | `PoseStack` 渲染，控件 tooltip 走原版 `setTooltip` |
| 1.20.1 | 已支持 | `GuiGraphics` 渲染 |
| 1.20.4 | 已支持 | 默认激活版本（`stonecutter.gradle.kts`） |
| 1.20.6 | 已支持 | `CustomPayload` 网络 + `DetectorScreenData` |
| 1.21.1 | 已支持 | 同上 |
| 1.21.4 | 已支持 | 同上 |
| 1.21.5 | 已支持 | 同上，NBT getter 返回 `Optional` |
| 1.21.11 | 已支持 | `ResourceLocation` → `Identifier` 重命名 + `ValueInput`/`ValueOutput` 数据 API + `PermissionSet` |
| 26.4 | 已支持 | `GuiGraphicsExtractor` 渲染 + `ExtendedMenuProvider`/`ExtendedMenuType` + `CreativeModeTabEvents` + `BlockSoundSets`；无 Mod Menu 集成 |

### 版本差异处理

- **渲染层**：1.18/1.19 使用 `PoseStack` + `GuiComponent`（`MatrixStackGuiRenderer`）；1.20–1.21.11 使用 `GuiGraphics`（`DrawContextGuiRenderer`）；26.4 使用 `GuiGraphicsExtractor`（同名 `DrawContextGuiRenderer` 覆盖实现），统一由 `GuiRenderer` 接口抽象 `fill` / `drawString` / `enableScissor` 等原语
- **创造模式标签页**：1.18.2/1.19.2 没有 `ItemGroupEvents`，通过 `CreativeModeTabMixin` 注入原版红石标签页；1.19.3–1.21.11 使用 `ItemGroupEvents.modifyEntriesEvent`；26.4 改用 `CreativeModeTabEvents.modifyOutputEvent`
- **悬停提示**：1.18.2/1.19.2 没有 `AbstractWidget#setTooltip`，由 GUI 自绘 tooltip（`renderCustomTooltip`）；1.19.4+ 使用 `Tooltip.create(...)`
- **网络**：1.20.4 及更早使用 `PacketByteBuf` 通道；1.20.6–26.4 使用 `CustomPayload`（`ConfigSyncPayload`）与 `DetectorScreenData` 数据对象
- **NBT**：1.21.5 的 getter 返回 `Optional`，由 `NbtCompat` 统一适配为 `getXxxOr` / `getListOrEmpty`；1.21.11 / 26.4 的方块实体改用 `ValueInput` / `ValueOutput`，由版本覆盖的 `NbtCodec` 承接（键名与 `CompoundTag` 路径一致）
- **标识符**：1.21.11 / 26.4 将 `ResourceLocation` 重命名为 `Identifier`，由版本覆盖的 `Id` / `RegistryCompat` 收敛
- **权限**：1.21.11+ 使用 `PermissionSet`（`LevelBasedPermissionSet.GAMEMASTER` / `MODERATOR`），旧版本使用 int 权限等级，由 `PermissionCompat` / `CommandSourceCompat` 收敛；权限节点（`adv_player_detector.edit` / `.wand` / `.suggest`）经内嵌 Fabric Permissions API 判定，未安装 LuckPerms 时回退原版 OP 等级 2+
- **菜单注册**：1.20.6–1.21.11 使用 Fabric `ExtendedScreenHandlerType`；26.4 改用 Fabric menu API 的 `ExtendedMenuType` + `ExtendedMenuProvider`，界面在 `onInitializeClient` 中直接注册到 `BuiltInClientRegistries.MENU_SCREEN`（Fabric 会延迟该注册表冻结）
- **注册表 / 坐标 / 命令 / 数学**：分别由 `RegistryCompat`、`PosCompat`、`CommandCompat`、`CommandSourceCompat`、`MathCompat` 收敛差异

### 高版本适配要点

- **1.21.11**：`ResourceLocation` 重命名为 `Identifier`（`Id`、`RegistryCompat` 覆盖）；方块实体数据读写改为 `ValueInput`/`ValueOutput`（`NbtCodec` 覆盖）；权限改为 `PermissionSet`（`PermissionCompat`、`CommandSourceCompat` 内条件编译）
- **26.4**：GUI 渲染层重写为 `GuiGraphicsExtractor`（`DrawContextGuiRenderer` 覆盖，`PlayerDetectorScreen` 走 `extractRenderState`）；菜单改用 `ExtendedMenuProvider`/`ExtendedMenuType`，界面在客户端初始化时注册到 `BuiltInClientRegistries.MENU_SCREEN`；创造页改用 `CreativeModeTabEvents`；方块音效改用 `BlockSoundSets`；构建走 `build-modern.gradle.kts`（官方未混淆，无需映射）；该版本无 Mod Menu 集成

## 使用方法

### 放置检测器

1. 在创造模式红石标签页找到"玩家检测器"方块（同一标签页内还有「检测器选区杖」）
2. 放置在合适的位置

### 用选区杖快速设定范围

不想在 GUI 里手输坐标时，可用「检测器选区杖」快速框定范围：

1. 手持选区杖右键「玩家检测器」方块，完成关联并进入选区模式（此时不会打开 GUI）
2. 走到目标位置后右键（对着空气或不可交互的方块均可），设定第一个点 P1
3. 再走到另一个角后右键，设定第二个点 P2 —— 取玩家脚部的精确坐标（向下取整到 0.1）
4. 两点设完后自动退出选区模式，并把范围写入检测器配置

> 规则说明：
> - **两点完全重合时自动切换为「单点」模式**，否则切换为「区域」模式；提示中显示的范围与实际检测范围一致（自动取最小/最大角）
> - **精确坐标**：选区杖捕获玩家脚部坐标并向下取整到 0.1，支持 0.1 格级别选区；区域模式下若某个轴没有厚度，会自动向外补 1 格，避免生成体积为 0、永远无法触发的盒子
> - 潜行 + 右键 = 取消本次选点（安全出口）
> - 绑定关系只保存在服务端内存，不写入存档：断线、选区完成或取消后即失效；中途切换手持物品不会丢失会话，切回选区杖可继续选点
> - 需要权限节点 `adv_player_detector.wand`（未安装 LuckPerms 或节点未定义时回退 OP 等级 2+）；玩家与检测器必须在同一维度；检测器所在区块未加载时会提示靠近后再选点
> - 右键空气或石头等不可交互方块均可选点；对着箱子、工作台等可交互方块右键时会被其界面拦截，不会选点（原版交互链路的固有行为，可退回对着空气右键）

### 配置检测器

1. 右键点击检测器方块打开 GUI（若手持的是选区杖，则改为关联检测器，需先切换到其他物品再右键打开 GUI）
2. 配置以下参数：
   - **检测模式**：单点或 AABB 区域
   - **检测坐标/区域**：设置检测范围，支持小数（如 `10.5`）；区域模式下 P1/P2 就是盒子的两个角，不再自动 +1（坐标输入框提供占位提示；**坐标为 0 时输入框留空**，由灰色占位符 `0` 提示默认值，保存时空白坐标框即按 0 处理）
   - **检测间隔**：检测频率（tick）
   - **匹配模式**：最近玩家/全员独立/抢占锁屏
   - **进入方向**：任意方向/+X 东/-X 西/+Z 南/-Z 北/+Y 上/-Y 下
   - **指令列表**：添加延迟指令序列（支持上移/下移/删除排序，左侧显示序号）
   - **中断设置**：是否在离开时中断指令
   - **兜底指令**：中断后执行的指令
   - **冲突策略**：重复触发时的处理方式
   - **红石模式**：持续状态或脉冲模式
3. 界面内容区可整体滚动浏览：使用鼠标滚轮、拖动右侧滚动条或点击滚动条轨道。「保存」「取消」按钮固定在底部，滚动时始终可见
4. 鼠标悬停在任一选项的按钮或输入框上，即可查看该选项的说明；各区域下方还有内嵌的段落级说明（灰色小字），随内容一起滚动
5. 在指令输入框中按 Tab 键可触发命令自动补全，从服务端获取可用命令建议
6. 指令编辑时可点击 %P 按钮快速插入 %player% 占位符
7. 指令中可使用 `%player%` 或 `@p` 来引用触发检测的玩家
8. 每个指令列表最多 16 条指令（与服务端上限一致），区块标题行会显示 `n / 16` 计数器；点击「+添加」后会自动滚动到新增行

### 小数坐标与精确边界

坐标输入框支持小数，例如 `10.5`、`-64.25`：

- **区域模式**：P1/P2 直接就是检测盒子的两个角，盒子范围即 `[min, max]`，**不再自动 +1**。例如 P1 = `0, 64, 0`、P2 = `10, 70, 10`，检测范围就是 X 0..10 / Y 64..70 / Z 0..10
- **单点模式**：仍是以 P1 为角的 1×1×1 方块，与小数无关
- **每个轴都必须有厚度**：区域模式下若某个轴的两端相同（如 P1X = P2X），该轴厚度为 0，盒子体积为 0，不会检测到任何玩家（GUI 内嵌说明中已提示）
- **输入校验**：坐标绝对值上限 ±30000000，Y 限制在 -64..320；NaN / Infinity 等非有限值由服务端归零
- **旧存档兼容**：旧版区域盒子按 `[min, max + 1]` 保存，加载时自动换算为精确边界并写入 `CoordsExact` 标记，原有检测范围保持不变

### 「进入方向」闸机示例

「进入方向」用于只对朝特定方向进入的玩家触发指令，典型场景是闸机与逆行检测：

1. 在 GUI「匹配与冲突」区域把「进入方向」设为所需方向，例如 `-Z (北)`
2. 在指令序列中写入提示，例如 `msg %player% 禁止逆行`
3. 效果：正向（+Z）通过不触发；逆行（-Z）进入时才执行指令序列

> 说明：
> - 方向按两次检测扫描之间的主要移动轴判定；几乎未移动、刚登录 / 切维度（没有上一轮位置）时不触发，避免误报
> - 红石输出不受该设置影响，仍按范围内是否有玩家工作
> - 薄区域建议把检测间隔调小，否则玩家可能在两次扫描之间直接穿过

### 指令格式

```
# 基本指令
give %player% diamond 1

# 带延迟的指令（在右侧延迟框中填 100，即 100 tick = 5 秒）
msg %player% 欢迎！

# 使用 @p 选择器
tp @p 0 64 0

# 执行身份为控制台
tp %player% 0 64 0
```

> 说明：延迟是每条指令的独立字段（`CommandEntry.delayTicks`），请在指令行右侧的延迟输入框中填写，不需要、也不会写在指令文本里；调度器按列表顺序累加各行延迟后依次执行。延迟框旁的 s→t 按钮可把当前的「秒」值换算为「刻」，换算结果会按服务端上限收敛到 0–12000 刻（例如 50000 秒会得到 12000 刻），避免超出延迟框 6 位上限而被静默截断。

### 红石连接

检测器可以输出红石信号，用于触发其他红石设备：

- 持续模式：有玩家时持续输出信号
- 脉冲模式：检测到玩家时输出指定时长的脉冲
- 红石输出独立于指令队列工作，有玩家即输出信号

## 技术架构

### 项目结构

```
.
├── settings.gradle.kts              # Stonecutter 版本矩阵注册（1.18.2 ~ 26.4，共 11 个版本）
├── stonecutter.gradle.kts           # 当前激活版本（1.20.4）
├── build-legacy.gradle.kts          # 混淆版本构建脚本（≤1.21.11，fabric-loom-remap）
├── build-modern.gradle.kts          # 26.4 未混淆版本构建脚本（fabric-loom，无需映射）
├── gradle.properties                # 公共 Gradle 配置
├── scripts/                         # 发布脚本
│   ├── publish-modrinth.ps1         # Modrinth 批量发布（PowerShell 7）
│   └── modrinth-description.md      # Modrinth 项目页中英双语描述正文
├── src/main/java/com/advplayerdetector/   # 共享源码（所有版本共用）
│   ├── AdvPlayerDetectorMod.java          # 模组主类
│   ├── AdvPlayerDetectorClient.java       # 客户端初始化
│   ├── CommandEntry.java                  # 指令条目数据类
│   ├── core/                              # 无 Minecraft 依赖的检测核心
│   │   ├── DetectorConfig.java            # 配置模型（含 clamp 收敛）
│   │   ├── DetectionEngine.java           # 扫描 / 匹配 / 方向过滤 / 会话
│   │   ├── PlayerRef.java                 # 玩家抽象
│   │   ├── WorldRef.java                  # 世界抽象
│   │   ├── Box.java                       # AABB
│   │   └── Vec3.java                      # 三维向量
│   ├── platform/                          # 跨版本适配层
│   │   ├── Id.java                        # ResourceLocation 构造
│   │   ├── NbtCodec.java                  # 配置 NBT 编解码
│   │   ├── NbtCompat.java                 # NBT 读取（1.21.5 Optional getter）
│   │   ├── GuiRenderer.java               # GUI 渲染原语接口
│   │   ├── DrawContextGuiRenderer.java    # 1.20+ GuiGraphics / 26.4 GuiGraphicsExtractor 实现
│   │   ├── MatrixStackGuiRenderer.java    # 1.18/1.19 PoseStack 实现（版本覆盖）
│   │   ├── GuiWidgets.java                # 按钮创建
│   │   ├── WidgetCompat.java              # 控件坐标访问
│   │   ├── TextCompat.java                # 文本组件构造
│   │   ├── RegistryCompat.java            # 注册表访问
│   │   ├── PlayerCompat.java              # 玩家世界访问
│   │   ├── PosCompat.java                 # 方块坐标访问
│   │   ├── CommandCompat.java             # 命令执行
│   │   ├── CommandSourceCompat.java       # 客户端命令源
│   │   ├── LevelCompat.java               # 方块更新
│   │   ├── GuiInputCompat.java            # GUI 输入事件
│   │   ├── PermissionCompat.java          # 命令源权限 + LuckPerms 权限节点判定（1.21.11+ PermissionSet）
│   │   ├── MathCompat.java                # 数学工具（跨版本收敛）
│   │   └── NetworkClient.java             # 客户端网络发送
│   ├── block/                             # 方块注册与检测器方块
│   ├── blockentity/                       # 方块实体注册与配置持久化
│   ├── compat/                            # Mod Menu 集成
│   ├── item/                              # 物品注册与选区杖
│   ├── network/                           # 网络通信
│   ├── scheduler/                         # 延迟指令调度器
│   └── screen/                            # GUI 与屏幕处理器
└── versions/<版本>/                       # 版本专属覆盖与属性
    ├── gradle.properties                  # loader / fabric-api / modmenu / fabric-permissions-api / java 版本
    ├── src/main/java/...                  # 仅覆盖有差异的类
    └── src/main/resources/...             # 仅 1.18.2 / 1.19.2 / 26.4 提供 fabric.mod.json；1.18.2 / 1.19.2 另提供 mixins 配置
```

版本专属覆盖（`versions/<版本>/src/main/java`）当前包含：

- `1.18.2`、`1.19.2`：`item/ModItems.java`（`CreativeModeTabMixin` 注入红石标签页）、`mixin/CreativeModeTabMixin.java`、`platform/MatrixStackGuiRenderer.java`，以及 `fabric.mod.json` / `adv_player_detector.mixins.json`
- `1.19.4`：`platform/MatrixStackGuiRenderer.java`
- `1.20.6`、`1.21.1`、`1.21.4`、`1.21.5`：`network/ConfigSyncPayload.java`、`network/DetectorNetworkC2S.java`、`platform/NetworkClient.java`、`screen/DetectorScreenData.java`、`screen/ModScreenHandlers.java`、`screen/PlayerDetectorScreenHandler.java`
- `1.21.11`：上述 `network/` 与 `screen/` 覆盖文件，另加 `platform/Id.java`（`Identifier`）、`platform/NbtCodec.java`（`ValueInput`/`ValueOutput`）、`platform/RegistryCompat.java`
- `26.4`：`platform/DrawContextGuiRenderer.java`（`GuiGraphicsExtractor`）、`platform/Id.java`、`platform/NbtCodec.java`、`platform/RegistryCompat.java`、`platform/NetworkClient.java`、`network/` 与 `screen/` 覆盖文件，以及 `fabric.mod.json`（无 Mod Menu 入口）

### 核心组件

- **PlayerDetectorBlock** - 方块类，处理红石输出和 GUI 打开；手持选区杖右键时改为关联检测器（拦截在 `onUse`，优先于 GUI 打开）
- **SelectionWandItem** - 选区杖物品，维护每个玩家的选区会话（仅服务端内存），负责关联检测器、依次选定 P1/P2 并写入配置；选点捕获玩家脚部精确坐标（向下取整到 0.1），零厚度轴自动补 1 格
- **PlayerDetectorBlockEntity** - 方块实体，负责配置管理与 NBT 持久化（`NbtCodec` + `NbtCompat`），检测逻辑委托 `core/DetectionEngine`；负责小数坐标检测盒构建与旧存档边界迁移；26.4 下实现 `ExtendedMenuProvider<DetectorScreenData>`
- **core/DetectionEngine** - 无 Minecraft 依赖的检测核心：扫描玩家、匹配模式、进入方向过滤、会话生命周期与红石状态，所有版本复用同一份实现
- **core/DetectorConfig** - 纯 Java 配置模型，所有字段的合法区间收敛集中在 `clamp()`
- **platform/** - 跨版本适配层，隔离渲染、NBT、注册表、网络、命令与权限 API 差异
- **DetectorScheduler** - 全局调度器，管理延迟指令执行
- **PlayerDetectorScreen** - 客户端配置界面，三段式布局（标题栏/滚动内容区/固定底栏），内置悬停提示与区域说明；Tab 补全按 Brigadier 的 `Suggestion`/`Range` 精确替换
- **PlayerDetectorScreenHandler** - 服务端/客户端配置同步

### 技术栈

| 组件 | 版本 |
|------|------|
| Minecraft | 1.18.2 / 1.19.2 / 1.19.4 / 1.20.1 / 1.20.4 / 1.20.6 / 1.21.1 / 1.21.4 / 1.21.5 / 1.21.11 / 26.4 |
| Fabric Loader | 0.15.3（1.18–1.20.4）/ 0.15.11（1.20.6）/ 0.16.14（1.21.1–1.21.5）/ 0.17.3（1.21.11）/ 0.20.1（26.4） |
| Fabric API | 见「环境要求」版本表 |
| Fabric Permissions API | 内嵌（jar-in-jar，无需单独安装）：0.3.1（1.18.2–1.21.1）/ 0.3.3（1.21.4–1.21.5）/ 0.6.1（1.21.11）/ 0.7.2（26.4）；可选集成 LuckPerms |
| Fabric Loom | 1.19.7（1.18–1.21.11 用 `net.fabricmc.fabric-loom-remap`；26.4 用 `net.fabricmc.fabric-loom`） |
| Stonecutter | 0.10.1 |
| 映射 | Mojang 官方映射（1.18–1.21.11）；26.4 官方未混淆，无需映射 |
| Java | 17（1.18–1.20.4）/ 21（1.20.5–1.21.11）/ 25（26.4）；Gradle 运行需 Java 25 |
| Gradle | 9.8.0 |

## 更新日志

### 2026-12-26 - LuckPerms 适配（权限节点 + 内嵌 Fabric Permissions API）

**权限节点（对外契约）**
- 新增三个权限节点：`adv_player_detector.edit`（右键打开检测器 GUI、保存配置 C2S `config_sync`）、`adv_player_detector.wand`（选区杖绑定检测器与选区应用）、`adv_player_detector.suggest`（GUI 指令输入框 Tab 命令补全）
- 判定语义：LuckPerms 显式 TRUE 放行、显式 FALSE 拒绝（可压过原版 OP 等级 2）；未安装 LuckPerms 或节点未定义时回退原版 OP 等级 2+，与旧版本行为一致
- `edit` 安全提示：授予该节点等价于允许该玩家通过检测器配置以控制台权限等级 2 执行的指令（如 `give`/`tp` 等；`op`/`ban` 需 3+ 不可执行），仅授予可信玩家
- `suggest` 仅影响 UI 体验提示，不是安全边界：服务端按节点计算后随界面打开数据下发

**后端改动**
- `platform/PermissionCompat.java`：新增节点常量、`hasPermission(Player, String)`、`hasVanillaPermission`；原 `GuiInputCompat.hasPermission` 已移除并迁入
- 调用点：`block/PlayerDetectorBlock`（打开 GUI）、`item/SelectionWandItem`（绑定与选区应用）、各版本 `network/DetectorNetworkC2S`（保存配置）、`blockentity/PlayerDetectorBlockEntity` + `screen/PlayerDetectorScreenHandler` + `screen/DetectorScreenData`（`suggest` 下发）
- 依赖内嵌：`me.lucko:fabric-permissions-api` 以 jar-in-jar 打包进模组 JAR，用户无需单独安装；Fabric Loader 会自动与 LuckPerms 自带的同名库去重
- `build-legacy.gradle.kts` 使用 `include(modImplementation(...))` 且设置 `isTransitive = false`；`build-modern.gradle.kts` 使用 `include(implementation(...))`
- 修复 1.21.4+ 启动崩溃：方块与物品的 `Properties` 未调用 `setId(...)`（`PlayerDetectorBlock`、`ModItems`；1.21.11 报 `NullPointerException: Block id not set`），1.21.4 / 1.21.5 / 1.21.11 / 26.4 均受影响，现按版本条件编译补齐 `setId`

**前端改动**
- `screen/PlayerDetectorScreen` 改为读取 `handler.canSuggest()` 控制 Tab 补全入口（不再直接查询 OP 等级）

**数据/配置变更**
- 1.20.6+ 的界面打开数据（`DetectorScreenData`）新增 boolean 字段（Tab 补全权限），属于破坏性线格式变更，需要客户端与服务端使用同一版本模组；≤1.20.4 已做旧服务端兼容读取（缺字段默认不允许 Tab 补全）
- 每个版本 `versions/<版本>/gradle.properties` 新增 `fabric_permissions_version`（1.18.2–1.21.1 用 0.3.1，1.21.4 / 1.21.5 用 0.3.3，1.21.11 用 0.6.1，26.4 用 0.7.2）
- 4 份 `fabric.mod.json` 的 depends 增加 `"fabric-permissions-api-v0": "*"`
- `versions/1.21.11/gradle.properties` 的 `loader_version` 由 `0.16.14` 提升为 `0.17.3`（内嵌的 fabric-permissions-api 0.6.1 要求 Fabric Loader >=0.17.0；Fabric API 0.140.0+1.21.11 本身也要求 0.17.3+）
- `mod_version` 提升至 1.5.0
- 无 NBT 字段变化、无数据库迁移、无新增环境变量

**验证**
- 11 个版本全量构建通过；代码审查通过；安全审计通过；1.20.4 专用服务端 `runServer` 启动成功（Fabric Loader 0.15.3，模组与内嵌权限 API 正常加载）；1.21.11 专用服务端 `runServer` 启动成功（Fabric Loader 0.17.3，`1.5.0+1.21.11` 与内嵌权限 API 0.6.1 正常加载并到达 `Done`）

**部署与运维注意**
- 1.21.11 需 Fabric Loader 0.17.3+；其余版本加载器要求不变
- 1.20.6+ 客户端与服务端必须使用同一版本模组（界面打开数据线格式变更）
- 未安装 LuckPerms 时行为与旧版本一致（OP 等级 2+）；安装 LuckPerms 后可用 `/lp user <玩家> permission set adv_player_detector.edit true` 等方式授予节点
- 模组版本由 1.4.1 提升至 1.5.0；1.21.4+ 已修复启动崩溃，可直接替换旧 JAR

### 2026-12-12 - 新增 Modrinth 发布脚本，模组上线 Modrinth

**发布脚本**
- 新增 `scripts/publish-modrinth.ps1`（PowerShell 7）：通过 Modrinth API v2 批量发布全部 11 个版本
- 令牌来源优先级：`-Token` 参数 > 环境变量 `MODRINTH_TOKEN` > `%USERPROFILE%\.modrinth_token` 文件
- 项目不存在时以草稿创建（含图标与描述正文），已存在则复用；版本矩阵从 `settings.gradle.kts` 解析，按 `adv-player-detector-<mod_version>+<MC版本>.jar` 精确匹配主 JAR
- 每个版本自动配置对应 Minecraft 版本、`fabric` 加载器、`release` 类型、Fabric API 必需依赖、Mod Menu 可选依赖（26.4 除外）与中英双语 changelog；`vcsVersion`（1.20.4）标记为 featured
- 幂等：已存在的版本号自动跳过，可重复执行；429 限流与 5xx 按 `Retry-After` 退避重试（最多 5 次）；`-SkipSubmit` 可只上传不提交审核
- 仅当项目处于 `draft` / `rejected` / `withheld` 时，才 PATCH `status=processing` 提交审核

**文档**
- 新增 `scripts/modrinth-description.md`：Modrinth 项目页的中英双语描述正文，脚本创建项目时读取该文件
- README 新增「发布到 Modrinth」小节，并在「项目结构」中补充 `scripts/`

**数据/配置变更**
- 无 NBT 字段变化、无数据库迁移、无新增构建依赖
- 新增可选环境变量 `MODRINTH_TOKEN`（仅发布脚本使用，不影响构建与游戏运行）

**部署与运维注意**
- 发布前需先构建全部 11 个版本，且运行 Gradle 需 Java 25
- PAT 需具备 `PROJECT_READ`、`PROJECT_CREATE`、`PROJECT_WRITE`、`VERSION_CREATE`、`VERSION_WRITE` 权限
- 线上项目：https://modrinth.com/mod/adv-player-detector（项目 ID `9a9ELYd6`），已上传 11 个版本，当前状态为审核中（`processing`）

### 2026-12-11 - 多版本扩展至 11 个版本（新增 1.21.11 与 26.4）

**构建体系**
- `settings.gradle.kts` 版本矩阵扩展为 11 个版本：1.18.2 / 1.19.2 / 1.19.4 / 1.20.1 / 1.20.4 / 1.20.6 / 1.21.1 / 1.21.4 / 1.21.5 / 1.21.11 / 26.4；`stonecutter.gradle.kts` 激活版本仍为 1.20.4
- 1.18.2–1.21.11 走 `build-legacy.gradle.kts`（Mojang 官方映射 + `net.fabricmc.fabric-loom-remap`）；26.4 启用 `build-modern.gradle.kts`（官方未混淆，`net.fabricmc.fabric-loom`，无需映射）
- 编译 toolchain：1.18–1.20.4 为 Java 17，1.20.5–1.21.11 为 Java 21，26.4 为 Java 25；Gradle 9.8.0 需用 Java 25 运行
- 11 个版本全部构建通过，产物为 `versions/<版本>/build/libs/adv-player-detector-1.4.1+<版本>.jar`

**后端改动**
- 新增 `versions/1.21.11/src/main/java` 覆盖：`platform/Id.java`（`ResourceLocation` → `Identifier`）、`platform/NbtCodec.java`（方块实体改用 `ValueInput`/`ValueOutput`）、`platform/RegistryCompat.java`，以及 `network/`、`screen/` 下的 `ConfigSyncPayload` / `DetectorNetworkC2S` / `NetworkClient` / `DetectorScreenData` / `ModScreenHandlers` / `PlayerDetectorScreenHandler`
- 新增 `versions/26.4/src/main/java` 覆盖：`platform/DrawContextGuiRenderer.java`（`GuiGraphicsExtractor`）、`platform/Id.java`、`platform/NbtCodec.java`、`platform/RegistryCompat.java`、`platform/NetworkClient.java` 与 `network/`、`screen/` 覆盖文件
- `platform/PermissionCompat`、`platform/CommandSourceCompat` 增加 1.21.11+ 的 `PermissionSet` 分支（`LevelBasedPermissionSet.GAMEMASTER` / `MODERATOR`）
- `blockentity/PlayerDetectorBlockEntity` 在 26.4 实现 `ExtendedMenuProvider<DetectorScreenData>`，1.20.5–1.21.11 实现 `ExtendedScreenHandlerFactory<DetectorScreenData>`
- `item/ModItems` 在 26.4 改用 `CreativeModeTabEvents.modifyOutputEvent`；`block/PlayerDetectorBlock` 在 26.4 改用 `BlockSoundSets.METAL`
- `compat/ModMenuIntegration` 在 26.4 整体条件编译剔除（该版本无 Mod Menu 集成）

**前端改动**
- 26.4 的 `PlayerDetectorScreen` 改走 `extractRenderState(GuiGraphicsExtractor)`，渲染原语由版本覆盖的 `DrawContextGuiRenderer` 承接
- 26.4 的菜单类型改用 Fabric menu API 的 `ExtendedMenuType`，界面在 `onInitializeClient` 中直接注册到 `BuiltInClientRegistries.MENU_SCREEN`
- 1.21.11 的菜单类型仍为 `ExtendedScreenHandlerType`，界面注册方式不变

**数据/配置变更**
- 无 NBT 字段变化：1.21.11 / 26.4 的 `ValueInput`/`ValueOutput` 路径与 `CompoundTag` 路径写入键名完全一致，旧存档可直接升级
- 新增 `versions/1.21.11`、`versions/26.4` 的 `gradle.properties`（loader / fabric-api / modmenu / java 版本）
- 1.18.2 / 1.19.2 各自提供 `fabric.mod.json` 与 `adv_player_detector.mixins.json`；26.4 仅提供 `fabric.mod.json`（不含 `modmenu` 入口，也不再需要 mixin 配置）
- 无数据库迁移、无新增环境变量

**部署与运维注意**
- 构建命令：Windows `.\gradlew.bat :<版本>:build`，Linux/macOS `./gradlew :<版本>:build`；`.\gradlew.bat build` 构建全部 11 个版本
- 运行 Gradle 前请确认 `JAVA_HOME` 指向 Java 25（如 `C:\Program Files\Java\jdk-25.0.2`），否则 wrapper 无法启动
- 26.4 需 Java 25 运行游戏；1.20.5–1.21.11 需 Java 21；1.18–1.20.4 需 Java 17
- 发布时按 Minecraft 版本分别分发 JAR，客户端与服务端保持同一版本

### 2026-12-11 - 多版本支持改造（1.18.2 ~ 1.21.5）

**构建体系迁移到 Stonecutter 多版本工程**
- Gradle 升级到 9.8.0（wrapper 固定，需用 Java 25 运行）；引入 Stonecutter 0.10.1 管理版本矩阵，Fabric Loom 1.19.7（`net.fabricmc.fabric-loom-remap`），映射统一为 Mojang 官方映射
- `settings.gradle.kts` 注册 1.18.2 / 1.19.2 / 1.19.4 / 1.20.1 / 1.20.4 / 1.20.6 / 1.21.1 / 1.21.4 / 1.21.5 九个版本，`stonecutter.gradle.kts` 激活版本为 1.20.4
- 新增 `build-legacy.gradle.kts`（≤1.21.11 混淆版本，`fabric-loom-remap`）与 `build-modern.gradle.kts`（26.x 未混淆版本，暂未启用）
- 每版本属性独立放在 `versions/<版本>/gradle.properties`（`loader_version` / `fabric_version` / `modmenu_version` / `java_version`）；编译 toolchain 1.18–1.20.4 为 Java 17，1.20.5+ 为 Java 21
- 产物命名 `adv-player-detector-1.4.1+<版本>.jar`，输出到 `versions/<版本>/build/libs/`

**后端改动（架构分层）**
- 新增 `core/`：`DetectorConfig`、`DetectionEngine`、`PlayerRef`、`WorldRef`、`Box`、`Vec3`，检测逻辑与 Minecraft 类型解耦，所有版本复用同一份实现
- 新增 `platform/` 适配层：`Id`、`NbtCodec`、`NbtCompat`、`GuiRenderer`、`DrawContextGuiRenderer`、`GuiWidgets`、`WidgetCompat`、`TextCompat`、`RegistryCompat`、`PlayerCompat`、`PosCompat`、`CommandCompat`、`CommandSourceCompat`、`LevelCompat`、`GuiInputCompat`、`PermissionCompat`、`NetworkClient`
- `blockentity/PlayerDetectorBlockEntity` 改为委托 `DetectionEngine` 执行扫描、匹配、进入方向过滤与会话生命周期；NBT 读写统一走 `NbtCodec` + `NbtCompat`
- 版本专属覆盖放在 `versions/<版本>/src/main/java`：1.18.2/1.19.2 的 `ModItems` + `CreativeModeTabMixin`（注入原版红石标签页）、1.18.2/1.19.2/1.19.4 的 `MatrixStackGuiRenderer`、1.20.6+ 的 `ConfigSyncPayload` / `DetectorNetworkC2S` / `NetworkClient` / `DetectorScreenData` / `ModScreenHandlers` / `PlayerDetectorScreenHandler`

**前端改动（GUI 跨版本）**
- 1.18/1.19 使用 `PoseStack` + `GuiComponent` 渲染（`MatrixStackGuiRenderer`）；1.20+ 使用 `GuiGraphics`（`DrawContextGuiRenderer`），由 `GuiRenderer` 接口统一 `fill` / `drawString` / `enableScissor` 等原语
- 1.18.2/1.19.2 没有 `AbstractWidget#setTooltip`，改为自绘 tooltip（`renderCustomTooltip`）；1.19.4+ 使用 `Tooltip.create(...)`
- 1.20.6/1.21.1/1.21.4/1.21.5 的 GUI 打开数据改为 `CustomPayload` + `DetectorScreenData` 数据对象，配置同步走 `ConfigSyncPayload`
- 1.21.5 的 NBT getter 返回 `Optional`，统一由 `NbtCompat` 的 `getXxxOr` / `getListOrEmpty` 适配

**数据/配置变更**
- 无 NBT 字段变化、无数据库迁移、无新增环境变量
- 新增构建期依赖：Stonecutter 0.10.1、Fabric Loom 1.19.7；Gradle 升级到 9.8.0
- 新增 `versions/<版本>/gradle.properties` 版本属性文件

**暂缓版本**
- 1.21.11：`ResourceLocation` → `Identifier` 重命名 + `ValueInput`/`ValueOutput` 数据 API 变更，需先完成适配
- 26.4：GUI 渲染层需重写为 `GuiGraphicsExtractor`，另有客户端注册与命令 API 变化，待 1.18–1.21.11 全部完成后再启用

**部署与运维注意**
- 构建命令改为按版本执行：Windows `.\gradlew.bat :1.20.4:build`，Linux/macOS `./gradlew :1.20.4:build`；产物在 `versions/<版本>/build/libs/`
- Gradle 需用 Java 25 运行；编译 toolchain 由各版本 `java_version` 决定（17 / 21），请确保本机可定位对应 JDK
- 发布时请按 Minecraft 版本分别分发 JAR，客户端与服务端保持同一版本

### v1.4.1 (2026-12-07)

**安全修复：控制台执行权限收敛**（`scheduler/DetectorScheduler.java`）
- 此前控制台身份以权限等级 4 执行，而 GUI 仅要求 OP 等级 2，OP 2 玩家可借配置界面执行 `op`、`deop`、`ban`、`whitelist` 等命令，等同提权
- 现在控制台固定使用权限等级 2（游戏管理员），常规玩法命令不受影响，但 3 级以上管理命令无法再通过检测器执行
- 这是一项有意的行为变更：如需高权限管理命令，请让具备相应权限的玩家以「玩家身份」执行，或使用服务器管理工具

**会话生命周期修复**（`blockentity/PlayerDetectorBlockEntity.java`、`scheduler/DetectorScheduler.java`）
- 指令序列执行完后自动清理会话记录；「最近玩家」模式维护在场触发标记与待触发队列：同一玩家停留期间只触发一次，占用期间从正确方向进入的其他玩家会在空闲后补触发
- `abortOnLeave=false` 时保留会话记录，让重复进入正确走冲突策略（重置 / 并行 / 忽略），避免同一玩家重复创建会话
- 兜底指令只在原序列仍在执行（真正被中断）时触发，序列已跑完不再误触发；兜底序列也纳入会话清理，方块被破坏时可一并取消
- 玩家断线时由全局调度器取消标记为「离开即中断」的会话；`abortOnLeave=false` 与兜底序列仍按原语义继续执行
- 移除调度器中无效的断连玩家集合，异常日志补充完整堆栈

**选区杖权限复检**（`item/SelectionWandItem.java`）
- 每次应用选区前重新校验 OP 等级 2+；选区过程中被撤销 OP 时立即终止会话并提示

**输入健壮性**
- 网络配置包 NBT 为空时直接丢弃并记录日志，不再向主线程传入 null（`network/DetectorNetworkC2S.java`）
- 客户端 GUI 收到空配置时使用空 NBT 兜底，避免界面初始化空指针（`screen/PlayerDetectorScreenHandler.java`）
- 读取存档时对检测模式、匹配模式、冲突策略、红石模式、检测间隔、脉冲时长等枚举/数值统一收敛到合法区间（`blockentity/PlayerDetectorBlockEntity.java`）

**数据/配置变更**
- 无 NBT 字段变化、无数据库迁移、无新增环境变量、无新增依赖

**部署与运维注意**
- 版本号已升至 1.4.1，无特殊迁移命令，直接替换 JAR 并重启服务端/客户端即可
- 「控制台执行身份」现固定为权限等级 2：若服务器依赖检测器执行 3 级以上管理命令，请改用「玩家身份」执行或调整管理方式

### 2026-12-07 - 开源仓库整理

- **仓库与元数据**：新增 `.gitignore`、`.gitattributes` 与 MIT `LICENSE`；`fabric.mod.json` 的作者修正为 `XiaoEliot`，`contact` 指向实际仓库，图标路径指向 `assets/adv_player_detector/icon.png`
- **资源**：新增 128×128 模组图标（`src/main/resources/assets/adv_player_detector/icon.png`）
- **文档**：README 顶部补充 Minecraft / Fabric / License badges，克隆地址替换为实际仓库 URL；环境要求中的 Fabric Loader 版本修正为与 `fabric.mod.json` 的 `>=0.15.0` 一致
- **数据/配置变更**：无数据库迁移、无新增环境变量、无新增依赖
- **部署与运维注意**：无需特殊迁移，直接重新构建即可（Linux/macOS 用 `./gradlew build`，Windows 用 `.\gradlew.bat build`）

### v1.4.0 (2026-10-25)

**新增检测范围小数坐标（精确边界）**（`blockentity/PlayerDetectorBlockEntity.java`、`network/DetectorNetworkC2S.java`、`screen/PlayerDetectorScreen.java`）
- 坐标输入框支持小数（如 `10.5`），可用于 0.1 格精度的检测边界
- **语义变更**：区域模式下 P1/P2 直接作为检测盒子的两个角，**不再自动 +1**；单点模式仍为以 P1 为角的 1×1×1 方块
- 旧存档自动迁移：旧版区域盒子为 `[min, max + 1]`，加载时自动换算为精确边界并写入新标记 `CoordsExact`，原有检测范围保持不变
- 输入校验：非有限值（NaN / Infinity）归零，坐标范围 ±30000000，Y 限制 -64..320；读盘路径同样收敛，手工编辑 NBT 不会产生越界值
- 坐标框字符上限由 10 放宽到 13、宽度加大，以容纳 `-30000000.000` 这类合法值
- 退化盒子兜底：区域模式下厚度为 0 的轴会自动补 1 格（`Box.contains` 为 `min <= v < max`，零厚度盒子永远不命中），GUI 与选区杖行为一致

**新增进入方向过滤（闸机 / 逆行检测）**（`blockentity/PlayerDetectorBlockEntity.java`、`screen/PlayerDetectorScreen.java`、语言文件）
- GUI「匹配与冲突」区域新增「进入方向」设置，可选：任意方向（默认）、+X 东、-X 西、+Z 南、-Z 北、+Y 上、-Y 下
- 仅当玩家**朝指定方向进入**检测范围时才触发指令序列；其他方向进入不触发
- 方向按两次检测扫描之间的主要移动轴判定；几乎未移动、刚登录 / 切维度（没有上一轮位置）时不触发，避免误报
- 闸机示例：设为「-Z (北)」后，正向（+Z）通过不触发，逆行（-Z）进入才执行指令；把「禁止逆行」提示写进指令序列（如 `msg %player% 禁止逆行`）即可
- 薄区域建议把检测间隔调小，否则玩家可能在两次扫描之间直接穿过
- 红石输出不受该设置影响（仍按范围内是否有玩家工作）

**修复秒→刻换算超出延迟上限**（`screen/PlayerDetectorScreen.java`）
- 现象：在指令行的延迟框中输入较大的秒数（如 50000）后点击 `s→t`，换算出的刻数超过延迟框 6 位上限，被静默截断，显示值与输入不符
- 修复：换算时按服务端上限收敛到 0–12000 刻（与服务端 `DetectorNetworkC2S` 的校验一致）

**修复 Tab 补全 `setblock` 命令时删掉已有参数**（`screen/PlayerDetectorScreen.java`）
- 现象：输入 `setblock ~ ~ ~ stone` 后按 Tab，在补全列表中点击候选（例如下一参数的 `replace`），`stone` 会被删掉，命令变成 `setblock ~ ~ ~ replace`
- 根因：补全逻辑没有使用 Brigadier 返回的替换范围（`Suggestion.getRange()`），而是自己从光标往回找到空格当作词首，把「上一个参数」也当成本次要替换的内容
- 修复：改为使用服务端返回的 `Suggestion` 对象与它的 `Range` 精确替换（空范围 = 纯插入，不删除任何已有文本），并处理输入框文本带/不带 `/` 前缀时的索引偏移
- 顺带加固：光标位于开头 `/` 之前时不再发起补全请求，避免 Brigadier 抛 `IllegalStateException("Can't find node before cursor")` 导致客户端崩溃

**选区杖配合小数坐标**（`item/SelectionWandItem.java`）
- 选区杖选点改为捕获玩家精确坐标（向下取整到 0.1），支持 0.1 格级别选区
- 区域模式下若某个轴没有厚度，会自动向外补 1 格，避免生成体积为 0、永远无法触发的盒子
- 两点完全重合时仍自动切换为单点模式

**数据/配置变更**
- `zh_cn.json` 与 `en_us.json` 各新增 10 个翻译键（现各 88 键、完全对称）：`advplayerdetector.gui.entry_direction`、`.tip`、`.hint`，以及 `advplayerdetector.gui.dir.any/east/west/south/north/up/down`
- 新增 NBT 字段：`EntryDirection`（int 0-6）、`CoordsExact`（boolean 标记）
- 坐标 NBT 由 `putInt` 改为 `putDouble`（键名不变，读取时兼容旧 INT 标签）
- 无数据库迁移、无新增环境变量、无新增依赖

**部署与运维注意**
- 无特殊迁移命令，直接替换 JAR 并重启服务端/客户端即可（旧存档在首次加载时自动迁移，无需手动处理）
- 因新增方块实体 NBT 字段与翻译键，客户端与服务端请使用同一版本，避免提示显示为原始键
- 区域模式语义有变更（不再自动 +1）：新版本框定的区域即精确边界；旧存档会沿用原有检测范围

### v1.3.1 (2026-10-19)

**修复点击命令补全候选导致游戏崩溃（NPE）**（`screen/PlayerDetectorScreen.java`）
- 现象：在指令输入框中按 Tab 弹出命令补全列表后，用鼠标点击任一候选条目，客户端立即抛出空指针异常并崩溃
- 根因：`TextFieldWidget.setText(...)` 会触发输入框的 `changedListener`（该监听器调用 `clearSuggestions()`），从而把 `suggestionTarget` 置为 null；`applySuggestion(...)` 随后仍解引用 `suggestionTarget` 调用 `setCursor(...)`，触发 NPE
- 修复：`applySuggestion(...)` 先将 `suggestionTarget` 保存到局部变量 `target`，后续的 `getText` / `setText` / `setCursor` 全部改用局部变量，即使监听器在 `setText` 期间清空字段也安全
- 顺带加固（同一补全链路）：
  - 重写 `resize(...)`，在窗口缩放 / 修改 GUI 缩放重建控件前先提交当前输入并清理补全状态，避免补全列表继续绑定到已被移除的旧输入框，同时不再丢失尚未提交的输入
  - 异步补全回包增加焦点校验，焦点已移走时直接丢弃回包，避免把候选列表挂到已失焦的输入框上
- 影响范围：仅客户端 GUI 逻辑，不涉及数据格式、网络协议、翻译键或配置字段变更

**数据/配置变更**
- 无数据库迁移、无新增环境变量、无新增依赖

**部署与运维注意**
- 无特殊迁移命令，直接替换 JAR 并重启服务端/客户端即可
- 仅客户端修复，服务端可选同步升级；客户端与服务端保持同一版本仍是推荐做法

### v1.3.0 (2026-09-25)

**新增检测器选区杖**（`item/SelectionWandItem.java`、`item/ModItems.java`）
- 新增物品 `adv_player_detector:selection_wand`（中文「检测器选区杖」/ 英文 "Detector Selection Wand"），堆叠上限 1，已加入创造模式「红石」标签页，模型复用原版金剑贴图（`minecraft:item/golden_sword`）
- 手持选区杖右键「玩家检测器」方块即关联该检测器并进入选区模式（此时不打开 GUI）；随后两次右键依次设定 P1 / P2（取玩家当前所在的方块），完成后自动退出选区模式并把范围写入检测器配置
- 两点重合（同一方块）时自动切换为「单点」模式，否则切换为「区域」模式（`PlayerDetectorBlockEntity.applySelection`）；区域提示中的范围已按 min/max 规范化，与实际检测范围一致
- 潜行 + 右键 = 取消本次选点（安全出口）
- 绑定关系仅保存在服务端内存，不写入存档：断线（`DISCONNECT` 回调）、停服（`SERVER_STOPPED`）、选区完成或取消即清理；中途切换手持物品不会丢失会话，切回选区杖可继续选点
- 校验完备：OP 等级 2+；玩家与检测器必须在同一维度；检测器必须存在；先判断检测器所在区块是否加载（不为了校验而同步加载区块），未加载时提示靠近；检测器被破坏时提示并结束会话
- 交互链路实现要点：绑定入口放在 `PlayerDetectorBlock.onUse`，因为原版 `ServerPlayerInteractionManager.interactBlock` 会**先调用方块的 `onUse`**，仅当它返回未受理时才调用 `ItemStack.useOnBlock`，而检测器方块的 `onUse` 原本返回受理（打开 GUI），故必须在方块侧拦截；潜行右键会跳过 `onUse` 直接进入 `useOnBlock`，因此物品侧 `useOnBlock` 作为补充保留

**GUI 坐标输入框不再预填 0**（`screen/PlayerDetectorScreen.java`）
- 坐标为 0 时输入框留空，由原有灰色占位符 `0` 提示默认值，避免每次打开都要先删掉预填的 0
- 语义：保存时空坐标框按占位符语义视为 0；其余交互（切换模式、增删指令等）时空框保留原值，不会静默把坐标重置为 0
- 坐标框字符上限从 7 放宽到 10，以容纳 `-30000000` 这类合法极值（服务端允许 ±30000000）

**数据/配置变更**
- `zh_cn.json` 与 `en_us.json` 各新增 14 个翻译键（连同 v1.2.0 的 64 个，两个文件共 78 个键、完全对称）
- 新增键涵盖物品名 `item.adv_player_detector.selection_wand`、物品悬停提示 `advplayerdetector.selection.wand.tooltip.*`（bind / point / auto / cancel）与操作反馈 `advplayerdetector.selection.*`（bound / no_session / p1_set / applied_single / applied_region / cancelled / missing / chunk_unloaded / wrong_dimension）
- 无数据库迁移、无新增环境变量、无新增依赖

**部署与运维注意**
- 无特殊迁移命令，直接替换 JAR 并重启服务端/客户端即可
- 因新增物品与语言键，客户端与服务端请使用同一版本，避免物品名/提示显示为原始键

### v1.2.0 (2026-09-25)

**GUI 架构完全重构**（`screen/PlayerDetectorScreen.java`）
- 修复「匹配」「冲突策略」两个按钮的 Y 坐标漏加面板偏移，导致控件跑到面板外的错位问题
- 修复 `backgroundHeight` 随指令条数无限增长，导致底部「保存」按钮被顶出屏幕、无法点击的问题
- 面板尺寸改为固定（最大 420×330，随窗口自适应缩放），不再随指令条数增长
- 面板重构为三段式：**固定标题栏** / **可滚动内容区** / **固定底部按钮栏**
- 内容区整体上下滚动：支持鼠标滚轮、拖动右侧滚动条、点击滚动条轨道；使用 `enableScissor`/`disableScissor` 裁剪到视口内
- 新增「取消」按钮，与「保存」一同固定在底栏，任何情况下均可见可点击
- 所有标签、说明与控件在构建时沿同一游标（`cursor`）顺序生成，标签与控件坐标天然一致，消除错位
- 滚动时只更新控件 Y 坐标与可见性（`applyScroll()`），不重建控件，因此不会丢失输入焦点与正在编辑的文本
- 指令列表取消分页限制，改为整体滚动浏览；点击「+添加」后自动滚动到新增行

**新增 GUI 内置解释/提示系统**
- 悬停提示（Tooltip）：鼠标悬停在下拉按钮/输入框上即显示该选项工作方式，覆盖检测模式、检测间隔、P1/P2 坐标、匹配模式、冲突策略、+添加、指令输入框、%P 占位符、延迟、s→t 换算、上移/下移/删除、中断离开、兜底指令、执行身份、红石输出、脉冲时长、信号强度
- 区域内嵌说明（灰色小字，随内容滚动）：检测设置、匹配与冲突、指令序列、兜底指令、执行与红石各区域下方提供段落级说明，解释该区域选项如何配合工作

**指令条数上限对齐**
- GUI 的「+添加」与服务端 16 条/列表上限保持一致，达到上限时按钮禁用并显示提示
- 区块标题行显示 `n / 16` 计数器；此前 GUI 可无限添加但服务端会静默截断为 16 条，导致保存后配置丢失

**其他修复**
- 方块翻译键命名空间修正：`block.advplayerdetector.player_detector_block` → `block.adv_player_detector.player_detector_block`（原先与注册 ID 命名空间 `adv_player_detector` 不匹配，导致方块名显示为原始键）
- `rebuild()` 时显式 `setFocused(null)`，避免键盘输入被派发给已丢弃的旧控件
- 命令补全列表健壮性：改用代次（generation）计数丢弃在途的过期回包；修正列表内边距导致的错误命中；点击列表外任意位置会正确关闭列表

**数据/配置变更**
- `zh_cn.json` 与 `en_us.json` 各新增 25 个翻译键，两个文件保持 64 个键、完全对称
- 新增内容涵盖区域段落说明（`advplayerdetector.gui.*.hint`）、悬停提示（`advplayerdetector.gui.*.tip`）、节标题 `advplayerdetector.gui.execute_section` 与「取消」按钮文案 `advplayerdetector.gui.cancel`
- 移除已废弃的 `advplayerdetector.gui.ticks`
- 无数据库迁移、无新增环境变量、无新增依赖

**部署与运维注意**
- 无特殊迁移命令，直接替换 JAR 并重启服务端/客户端即可
- 因方块翻译键命名空间已修正，客户端与服务端请使用同一版本，避免方块名显示为原始键

### v1.1.0 (2026-08-12)

**GUI 全新重设计**
- 从实心灰色容器改为半透明全屏面板，风格类似原版命令方块
- 半透明深色背景（`0xC0101010`），配合深色标题栏
- 清晰的功能分区，通过深色背景条（`drawSectionHeader`）和半透明白色分隔线（`drawSeparatorLine`）划分五大区域：
  - 检测设置（`advplayerdetector.gui.detection_settings`）
  - 匹配与冲突
  - 指令序列
  - 中断与兜底
  - 执行与红石
- 规整的布局，标签与控件坐标严格对齐

**Tab 键命令自动补全**
- 在指令输入框中按 Tab 键触发命令建议查询
- 通过 `CommandDispatcher` 获取服务端命令补全建议
- 线程安全设计：UI 修改在渲染线程上执行
- 需 OP 等级 2+ 方可使用（2026-12-26 起改为权限节点 `adv_player_detector.suggest`，未安装 LuckPerms 时仍回退 OP 等级 2+）

**其他改进**
- 新增翻译键 `advplayerdetector.gui.detection_settings`（中文：检测设置 / 英文：Detection Settings）
- 指令最大可见行数从 4 增加到 5

### v1.0.0 (2026-08-09)

**初始版本**
- 检测模式：单点检测 / AABB 区域检测
- 三种匹配模式：最近玩家、全员独立、抢占锁屏
- 延迟指令调度系统，指令长度最大 1024 字符
- %player% 占位符支持
- @p 选择器支持 - 控制台执行时也会设置命令源位置
- 中断与兜底指令机制
- 重复触发冲突策略：重置刷新、并行叠加、阻塞忽略
- 红石信号输出（持续状态/脉冲模式），独立于指令队列工作
- 全功能 GUI 配置界面，支持中文
- 指令列表支持滚动显示，最多显示 4 条
- %P 快捷填入按钮
- 权限校验（OP 等级 2+），兼容 LuckPerms（2026-12-26 起改为三个权限节点 + 回退 OP 等级 2+，见置顶更新日志）
- NBT 数据持久化
- Mod Menu 兼容
- 控制台执行命令使用静默模式

## 许可证

本项目采用 MIT 许可证。详见 [LICENSE](LICENSE) 文件。
