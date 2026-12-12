# 0.4.1 灰蓝内凹图标槽实机记录

Minecraft 1.20.1 / Forge 47.4.28，Java 17.0.19，Waystones 14.1.21，Balm 7.3.44。交付 JAR、三个隔离客户端及无地图专服中的模组 SHA-256 均为 `b7b79eb6c3a0f1e19cf798d98a4368ff1e182417a114036d5199560e5aca68da`。

`gradlew.bat --offline build` 通过，包含列表与手势 46 项断言和休整回归。`tools/verify_dependencies.py --jar` 核对了 Forge 与 CurseForge 依赖、版本和嵌套 JAR。

| 环境与原始报告 | 操作与画面 |
| --- | --- |
| [简中，1280×960，GUI 4](compact-zh/summary.json) | [列表](compact-zh/waystone-list.png) · [悬停](compact-zh/waystone-row-hover.png) · [长按](compact-zh/waystone-drag.png) · [编辑](compact-zh/waystone-editor.png) · [选图](compact-zh/icon-grid.png) · [地图传送](compact-zh/map-confirmation.png) |
| [英文，1100×680，GUI 2](minimal-en/summary.json) | [列表](minimal-en/waystone-list.png) · [选图](minimal-en/icon-grid.png)，复测地图点选、确认、取消、传送及冷却。 |
| [简中，无地图，仅必装前置](no-map/summary.json) | [共享石碑](no-map/sharestone-list.png) · [十座石碑翻页](no-map/waystone-page.png) · [背包传送](no-map/inventory-confirmation.png)，核对最近石碑取消与确认后两端的位置。 |
| [隔离专服](dedicated/summary.json) | 无地图正常启动并保存退出；分别缺少 Waystones、Balm 时阻止加载。未连接玩家。 |

先运行 [专服门禁](../forge_dependency_gate.py)，再向 [交互测试](../interaction_smoke.py) 传入同一 JAR 和 `--gate-run`。前两组使用 `--diorama` 指向 Diorama 0.13.0，第三组使用 `--inventory-return`；简中组均加 `--language zh_cn --compact`。每组使用新建的隔离世界，保留客户端 `events.tsv`、原始汇总和所列代表截图。

[Java 探针](../WaystoneInteractionProbe.java) 在真实帧上采样四边，检查列表的 22×22 深灰槽、当前位置的灰蓝槽和弹窗的 36×36 预览。悬停只提亮整行；长按图标显示拖动预览，移出松开不排序也不传送。短按普通及共享石碑图标后，客户端和内置服均到达目标。两组地图测试按实际绑定的 `M` 键打开大地图，[点位检查](../MapPinChecks.java) 验证六种石碑及自选图标的像素与命中范围。

三组客户端均进服、存盘并正常退出，ERROR / FATAL 均为 0。两组地图各 95 条 WARN，无地图 91 条，主要来自新世界的配置初始化。地图组另有与 0.4.0 相同的可选 FTB Chunks 类缺失警告，以及 Diorama 自带适配查找 `WaystonesListReceivedEvent` 失败的警告；本模组的点位和传送实测通过。首次英文测试跨午夜分卷，启动记录在压缩日志中，汇总未通过；归档的是未跨日、原检查全部通过的重跑结果。

未验收：专服玩家传送、多人联机、完整整合包、其余语言及所有资源包组合。
