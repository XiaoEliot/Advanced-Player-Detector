# Advanced Player Detector

**English** | [中文说明](#中文说明)

A Fabric mod that adds a highly configurable **player detector block**. Place it, define a point or an AABB area, and it will run delayed command sequences, emit redstone signals, and optionally filter by the direction a player enters from.

Everything is configured in-game through a scrollable GUI with built-in tooltips — no config files, no commands to memorize.

## Features

- **Two detection modes** — single block or AABB area, with 0.1-block precision (decimal coordinates)
- **Selection wand** — right-click a detector to bind it, then right-click twice to set P1/P2, just like a WorldEdit wand
- **Three matching modes** — nearest player, all players independently, or first-player-locks-the-detector
- **Entry direction filter** — only trigger when a player enters from a specific direction (+X/-X/+Z/-Z/+Y/-Y), ideal for turnstiles and wrong-way detection
- **Delayed command sequences** — up to 16 commands per list, each with its own delay, `%player%` placeholder and `@p` selector support
- **Conflict policies** — reset, run in parallel, or ignore when a detector is triggered again
- **Interrupt & fallback** — optionally abort a running sequence when the player leaves, then run fallback commands
- **Redstone output** — continuous signal or timed pulse, adjustable strength 1–15
- **Execution identity** — run commands as console (capped at permission level 2) or as the triggering player
- **Tab completion** — command suggestions are fetched from the server inside the GUI
- **NBT persistence** — all settings survive server restarts; old worlds migrate automatically
- **Permissions** — three permission nodes via LuckPerms (Fabric Permissions API is bundled, nothing extra to install): `adv_player_detector.edit` (open/save the GUI), `adv_player_detector.wand` (selection wand bind & apply), `adv_player_detector.suggest` (Tab completion, UI hint only); falls back to OP level 2+ when LuckPerms is not installed or a node is undefined. Note: granting `edit` lets the player run commands as console at permission level 2 via the detector config (e.g. `give`/`tp`; `op`/`ban` need level 3+ and are blocked) — grant only to trusted players
- **Mod Menu** — optional integration for the mod list (not available on 26.4)

## Supported Versions

| Minecraft | Fabric API | Java |
|---|---|---|
| 1.18.2 | 0.76.0+1.18.2 | 17 |
| 1.19.2 | 0.76.0+1.19.2 | 17 |
| 1.19.4 | 0.87.2+1.19.4 | 17 |
| 1.20.1 | 0.92.2+1.20.1 | 17 |
| 1.20.4 | 0.97.0+1.20.4 | 17 |
| 1.20.6 | 0.100.8+1.20.6 | 21 |
| 1.21.1 | 0.116.0+1.21.1 | 21 |
| 1.21.4 | 0.119.4+1.21.4 | 21 |
| 1.21.5 | 0.128.1+1.21.5 | 21 |
| 1.21.11 | 0.140.0+1.21.11 | 21 |
| 26.4 | 0.169.2+26.4 | 25 |

Download the JAR that matches your Minecraft version. Client and server should use the same mod version.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) (0.15.3+ for 1.18–1.20.4, 0.15.11+ for 1.20.6, 0.16.14+ for 1.21.1–1.21.5, 0.17.3+ for 1.21.11, 0.20.1+ for 26.4)
2. Install [Fabric API](https://modrinth.com/mod/fabric-api)
3. Drop the matching `adv-player-detector-<version>+<mc>.jar` into your `mods` folder
4. Launch the game

## Usage

1. Find the **Player Detector** block in the creative Redstone tab (the **Detector Selection Wand** is there too)
2. Right-click the block to open the configuration GUI
3. Set the detection mode, coordinates/area, interval, matching mode, entry direction, command list, conflict policy and redstone options
4. Hover any control to see a tooltip explaining what it does

### Selection wand

1. Hold the wand and right-click a detector to bind it (this does not open the GUI)
2. Right-click once to set P1, right-click again to set P2
3. The selection is written to the detector automatically; two identical points switch to single-block mode
4. Sneak + right-click cancels the selection

### Command examples

```text
give %player% diamond 1
msg %player% Welcome!
tp @p 0 64 0
```

`%player%` is replaced with the triggering player's name. Delays are set per command in the GUI (in ticks, 20 ticks = 1 second).

## Compatibility

- **Fabric API** — required
- **Mod Menu** — optional, adds a config entry to the mod list (not available on 26.4)
- Works in singleplayer and on dedicated servers; the detector logic runs server-side

## Links

- Source code: https://github.com/XiaoEliot/Advanced-Player-Detector
- Issues: https://github.com/XiaoEliot/Advanced-Player-Detector/issues

## License

MIT

---

# 中文说明

一个 Fabric 模组，新增高度可配置的**玩家检测器方块**。放置方块、划定单点或 AABB 区域后，它就能执行带延迟的指令序列、输出红石信号，还可以只对从指定方向进入的玩家生效。

所有配置都在游戏内的滚动式 GUI 中完成，内置悬停提示，不需要改配置文件，也不需要记命令。

## 功能特性

- **两种检测模式** — 单点方块或 AABB 区域，支持 0.1 格精度的小数坐标
- **检测器选区杖** — 右键检测器完成绑定，再右键两次设定 P1/P2，用法类似创世神魔杖
- **三种匹配模式** — 最近玩家、全员独立、抢占锁屏
- **进入方向过滤** — 仅在玩家从指定方向（+X/-X/+Z/-Z/+Y/-Y）进入时触发，适合闸机与逆行检测
- **延迟指令序列** — 单个列表最多 16 条指令，每条可单独设置延迟，支持 `%player%` 占位符与 `@p` 选择器
- **冲突策略** — 重复触发时可选择重置、并行或忽略
- **中断与兜底** — 玩家离开时可中断正在执行的序列，并执行预设的兜底指令
- **红石输出** — 持续信号或定时脉冲，信号强度 1–15 可调
- **执行身份** — 可选择以控制台（权限等级固定为 2）或触发玩家身份执行指令
- **Tab 补全** — 在 GUI 内直接向服务端请求命令补全建议
- **NBT 持久化** — 所有设置重启后保留，旧存档自动迁移
- **权限** — 通过 LuckPerms 提供三个权限节点（Fabric Permissions API 已内嵌，无需单独安装）：`adv_player_detector.edit`（打开 / 保存 GUI）、`adv_player_detector.wand`（选区杖绑定与选区应用）、`adv_player_detector.suggest`（Tab 补全，仅 UI 提示）；未安装 LuckPerms 或节点未定义时回退 OP 等级 2+。注意：授予 `edit` 等价于允许该玩家通过检测器配置以控制台权限等级 2 执行指令（如 `give`/`tp`；`op`/`ban` 需 3+ 不可执行），仅授予可信玩家
- **Mod Menu** — 可选的模组列表集成（26.4 暂不支持）

## 支持版本

| Minecraft | Fabric API | Java |
|---|---|---|
| 1.18.2 | 0.76.0+1.18.2 | 17 |
| 1.19.2 | 0.76.0+1.19.2 | 17 |
| 1.19.4 | 0.87.2+1.19.4 | 17 |
| 1.20.1 | 0.92.2+1.20.1 | 17 |
| 1.20.4 | 0.97.0+1.20.4 | 17 |
| 1.20.6 | 0.100.8+1.20.6 | 21 |
| 1.21.1 | 0.116.0+1.21.1 | 21 |
| 1.21.4 | 0.119.4+1.21.4 | 21 |
| 1.21.5 | 0.128.1+1.21.5 | 21 |
| 1.21.11 | 0.140.0+1.21.11 | 21 |
| 26.4 | 0.169.2+26.4 | 25 |

请下载与你的 Minecraft 版本对应的 JAR。客户端与服务端请使用同一模组版本。

## 安装

1. 安装 [Fabric Loader](https://fabricmc.net/use/installer/)（1.18–1.20.4 需 0.15.3+，1.20.6 需 0.15.11+，1.21.1–1.21.5 需 0.16.14+，1.21.11 需 0.17.3+，26.4 需 0.20.1+）
2. 安装 [Fabric API](https://modrinth.com/mod/fabric-api)
3. 把对应的 `adv-player-detector-<版本>+<MC版本>.jar` 放进 `mods` 文件夹
4. 启动游戏

## 使用方法

1. 在创造模式「红石」标签页找到**玩家检测器**方块（同一标签页内还有**检测器选区杖**）
2. 右键方块打开配置界面
3. 设置检测模式、坐标/区域、检测间隔、匹配模式、进入方向、指令列表、冲突策略与红石选项
4. 鼠标悬停在任意控件上即可查看该选项的说明

### 选区杖

1. 手持选区杖右键检测器完成绑定（此时不会打开 GUI）
2. 右键一次设定 P1，再右键一次设定 P2
3. 选区会自动写入检测器；两点完全重合时自动切换为单点模式
4. 潜行 + 右键可取消本次选点

### 指令示例

```text
give %player% diamond 1
msg %player% 欢迎！
tp @p 0 64 0
```

`%player%` 会被替换为触发玩家的名称。延迟在 GUI 中按每条指令单独设置（单位为刻，20 刻 = 1 秒）。

## 兼容性

- **Fabric API** — 必需
- **Mod Menu** — 可选，为模组列表添加配置入口（26.4 暂不支持）
- 支持单人游戏与专用服务器；检测逻辑运行在服务端

## 链接

- 源码：https://github.com/XiaoEliot/Advanced-Player-Detector
- 问题反馈：https://github.com/XiaoEliot/Advanced-Player-Detector/issues

## 许可证

MIT
