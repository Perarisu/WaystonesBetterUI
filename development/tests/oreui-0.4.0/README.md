# 0.4.0 灰蓝 OreUI 实机记录

Minecraft 1.20.1，Forge 47.4.28，JDK 17.0.19，Waystones 14.1.21，Balm 7.3.44。四份报告和交付包的 SHA-256 均为 `be7ac15b8253cb5e4d5894e0202b13f6a48a71b69605c2833eac76f906cbc318`。

`gradlew.bat --offline build` 通过，包括浏览器、手势与滚动条的 46 项断言及休整计时回归。`tools/verify_dependencies.py` 核对了 Forge、CurseForge 依赖和打包版本。

| 测试 | 运行条件与结果 | 代表画面 |
| --- | --- | --- |
| [中文小窗口](compact-zh/summary.json) | `--language zh_cn --compact --diorama`，1280×960，GUI 4，逻辑 320×240。确认页签与菜单像素、取消遗忘、排序、改名、选图、地图传送与冷却。 | [列表](compact-zh/waystone-list.png) · [菜单](compact-zh/waystone-menu.png) · [编辑](compact-zh/waystone-editor.png) · [选图](compact-zh/icon-grid.png) · [确认](compact-zh/map-confirmation.png) |
| [英文常规窗口](minimal-en/summary.json) | `--language en_us --diorama`，1100×680，GUI 2，逻辑 550×340。重复地图及石碑交互，检查不同语言和缩放。 | [列表](minimal-en/waystone-list.png) · [菜单](minimal-en/waystone-menu.png) |
| [无地图](no-map/summary.json) | `--language zh_cn --compact --inventory-return`，仅模组及两个必装前置。验证背包最近目标的取消和确认、访客别名和所有者改名、十座石碑翻页以及返回原位置。 | [共享石碑](no-map/sharestone-list.png) · [背包](no-map/inventory-confirmation.png) · [分页](no-map/waystone-page.png) · [长名称](no-map/waystone-tooltip.png) |
| [隔离专服](dedicated/summary.json) | 无地图时成功启动并正常停服。分别缺 Waystones、Balm 时均按预期阻止加载。 | 无客户端连接 |

先用 `../forge_dependency_gate.py` 生成开发测试世界，再用 `../interaction_smoke.py` 指定同一 JAR 和 `--gate-run`，地图用例的 `--diorama` 指向 Diorama 0.13.0。Java 探针在临时世界放置石碑并分别核对客户端与内置服的操作结果。每组保留 `events.tsv` 和原始 `summary.json`，只归档部分截图。160×120 为探针对图标选择器的额外逻辑尺寸测试，并非另一个实际窗口。

三次客户端均完成进服、存盘、退出，ERROR / FATAL 均为 0。无地图有 91 条 WARN，地图两次各 95 条，包括新世界 Forge 初始化服务端配置。两次地图运行中，Mixin 报告未找到可选的 FTB Chunks 类，Diorama 自身读取 Waystones 时报告缺少 `WaystonesListReceivedEvent`。本模组的地图桥接另经实测：读取实际绑定的 `M` 键，核对六种材质的图标像素、地图点选、取消后视角、别名图标及传送两端的到达位置。

未验收：多人联机、专服玩家传送、完整整合包、系统输入法候选窗口、其余七种语言的实机排版以及所有输入和游戏状态组合。
