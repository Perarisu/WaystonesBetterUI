# 项目开发约定

- 传送石碑-更好的界面（Waystones – Better UI）是面向所有 Forge 1.20.1 玩家和整合包的独立开源模组。GitHub 主仓库为 `Perarisu/WaystonesBetterUI`，面向玩家的分发平台为 CurseForge。
- 使用 Java 17。Waystones 和 Balm 是双端必装前置。基础功能在仅有这两个前置的环境中运行。地图桥接由客户端按安装情况加载，服务端仅处理石碑数据、传送规则和恢复效果。
- 首要地图目标为 SunkenInTime/diorama。按玩家实际绑定的全屏地图键测试石碑图标和单击，确认服务器沿用 Waystones 的可见性、来源、费用和冷却规则。
- 新增依赖时同步 Forge 的 `META-INF/mods.toml` 和 CurseForge 的 `publishing/curseforge-relations.json`。地图自身的依赖交由地图项目声明。第三方源码和资源沿用其来源许可与署名。
- 用开发用实例与临时世界执行 JavaTest，分别记录客户端、内置服务端、专用服务器和多人验收情况。
