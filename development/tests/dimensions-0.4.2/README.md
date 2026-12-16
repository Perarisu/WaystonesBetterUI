# 0.4.2 模组维度名称回归

Forge 1.20.1-47.4.28、Java 17.0.19、Waystones 14.1.21、Balm 7.3.44。交付包与四份报告的 SHA-256 均为 `e5c2fd855615de1372202d6b0d1eccb21a5ce33e4154d215792dbd95d97b2b52`。

Java 17 离线构建、55 项列表与手势断言、休整回归、Forge 和 CurseForge 依赖核对均通过。回归包含资源包维度名优先、维度类型、嵌套路径、命名空间隔离和缺译回退。

## 实测

| 隔离环境 | 结果 |
| --- | --- |
| [简中，GUI 4](compact-zh/summary.json) | [侧栏](compact-zh/dimension-sidebar.png)、[编辑页](compact-zh/dimension-editor.png)、[搜索](compact-zh/dimension-search.png) 均显示「万古熔炉」。 |
| [英文，GUI 2，Diorama 0.13.0](diorama-en/summary.json) | [侧栏](diorama-en/dimension-sidebar.png)、[编辑页](diorama-en/dimension-editor.png)、[搜索](diorama-en/dimension-search.png) 显示 Forge of Aeons。另测地图键、点选、传送、休整。Forge EARLYDISPLAY 记录一次 GLFW 初始化耗时 1.85 秒的 ERROR，客户端正常退出，附属模组无错误。 |
| [仅必装前置，简中](no-map/summary.json) | 普通及共享石碑传送、背包取消与确认、改名权限、翻页和长名称通过，不依赖灾变或地图。 |
| [隔离专服](dedicated/summary.json) | 最小依赖启动并正常退出，分别缺少 Waystones 或 Balm 时拦截。无玩家接入。 |

两组灾变客户端均使用实际模组语言文件，逐项核对八个维度的中英文译名，另测未知命名空间仍返回完整 ID。在内置服务端进入 `cataclysm_dimension:cataclysm_forge_of_aeons`，放置并激活「迎风驿碑」，核对编辑页、原生菜单及侧栏。切到全部维度后，输入完整 ID 和本地化名称各命中该石碑一次。其余七个维度未逐一进世界放碑。

## 复测

先用 `forge_dependency_gate.py` 创建隔离世界，再给 `interaction_smoke.py` 的必需参数加上 `--cataclysm <灾变维度1.6.2> <灾变3.31> <LionfishAPI3.0> <Curios5.14.1>`，按顺序传入四个 JAR 路径。简中组加 `--language zh_cn --compact`，英文组加 `--language en_us --diorama <地图JAR>`。无地图组只加 `--language zh_cn --compact --inventory-return`。探针只对带有测试标记的临时世界确认 Forge 实验性维度提示。各组报告保留探针事件，截图仅归档维度相关画面。

本次使用与客户端描述匹配的 Mojang 资源索引和隔离资源目录。未修改正式客户端、模组或存档。完整整合包、专服玩家操作及多人联机未验收。
