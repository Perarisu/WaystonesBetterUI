# 0.5.0 石碑休整与服务端选装实测

Minecraft 1.20.1，Forge 47.4.28，Java 17.0.19，Waystones 14.1.21，Balm 7.3.44。测试使用全新的隔离世界。

交付包 SHA-256：`3639f0b22bbbc6bffd2bae8b50528356cc71e0a54b4e81ec3bf3d981ccbc2efb`。

- 离线构建、55 项列表断言、RestTimerRegression、依赖核验通过。[专服加载](dependencies.json)验证了无地图启动和分别缺少两个前置时的拦截。
- [客户端与内置服务端](integrated.json)使用 Diorama 0.13.0。验证地图点选、费用与冷却。关闭自然恢复后受伤，111 刻后生命值由 9 到 10，再过 25 刻升到 11。客户端和服务端均为生命恢复 II，更强药效得到保留。两碑重叠处观测到第 103 刻食物从 12 到 13，饱和度从 0 到 2。离开后原有效果自然结束。观察点只收到一个半径 8 的底座中心。
- [无地图紧凑界面](inventory.json)验证普通与共享石碑、收藏、搜索和背包返回。
- 专服均由一个本机客户端加入，关闭自然恢复，初始生命值 8。两组都打开列表并从 Amber Camp 传送到 Mountain Pass。仅客户端安装时[生命仍为 8，无恢复和圈](basic.json)，[列表截图](basic-list.png)。双端安装时[生命升至 18，生命恢复 II 和范围同步生效](full.json)，[列表截图](full-list.png)。首次双端连接超时，测试客户端优先使用 IPv4 回环后复测通过。
- 未验收多名玩家并发、完整整合包、外网联机。专服实测覆盖原生石碑传送，地图点击和饱和间隔在单人内置服务端验证。

![单层绿色范围圈](rest-ring.png)

复测使用上一级目录的 forge_dependency_gate.py 和 interaction_smoke.py（分别传 --diorama 或 --compact --inventory-return）。optional_server_smoke.py 使用同一组客户端、前置与附属参数，去掉 --gate-run，添加 --server-libraries 和已接受条款的 --eula 文件。默认依次运行 basic 与 full 两种模式。
