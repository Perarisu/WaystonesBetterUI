<p align="center">
  <img src="publishing/waystones-better-ui-logo.png" width="96" alt="Waystones – Better UI logo">
</p>

# Waystones – Better UI · 传送石碑-更好的界面

A Forge 1.20.1 add-on for [Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones) with a redesigned OreUI-style destination interface, search, favorites, custom sorting, personal aliases, custom icons, Diorama map integration and waystone resting.<br>
面向 Minecraft 1.20.1（Forge）的 [Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones) 附属模组，提供全新 OreUI 风格传送界面、搜索筛选、收藏排序、私人别名、自定义图标、Diorama 地图联动与石碑休整功能。

## 主要功能 · Features

- **传送界面与搜索 · Interface & Search** — 重新设计普通石碑与共享石碑的目的地界面，支持 `Ctrl + F` 按名称、坐标、维度译名或维度 ID 搜索，并按维度筛选。
- **收藏与排序 · Favorites & Sorting** — 点击金色星标加入收藏，长按拖动目的地行或左侧维度即可排序，也支持通过 `⋮` 菜单置顶、上下移动或遗忘。
- **私人别名与图标 · Aliases & Custom Icons** — 同维度 8 格内且有权限时可编辑公共名称，其他情况可设置仅自己可见的私人别名。内置 6 款像素石碑图标，并支持搜索原版、已装模组与资源包贴图。
- **Diorama 地图联动 · Map Integration** — 安装 [Diorama](https://github.com/SunkenInTime/diorama) 后在全屏地图和小地图上显示已激活的普通石碑标记，右键可编辑，双端安装时左键可预览费用并确认传送。
- **石碑休整 · Waystone Resting** — 服务端安装（或单人游戏）时，停留在已激活或公开普通石碑的绿色粒子范围内，5 秒未受伤即可获得生命恢复与饥饿恢复，多座石碑不叠加。
- **多语言支持 · Languages** — 内置英语、简繁中文、日语、韩语、法语、西班牙语、巴西葡萄牙语与越南语。

## 安装要求与兼容 · Requirements & Compatibility

| 组件 · Component | 安装位置 · Side | 版本要求 · Version |
| --- | --- | --- |
| Minecraft / Java | 双端 · Both | Minecraft 1.20.1 / Java 17 |
| Forge | 双端 · Both | 47.4.16+ (47.x) |
| [Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones) | 双端必装 · Required (Both) | 14.1.17+ (14.x) |
| [Balm](https://www.curseforge.com/minecraft/mc-mods/balm) | 双端必装 · Required (Both) | 7.3.28+ (7.x) |
| [Diorama](https://www.curseforge.com/minecraft/mc-mods/diorama) | 客户端选装 · Optional (Client) | 兼容的 Forge 1.20.1 版本 |

- **仅客户端安装 · Client-only** — 可加入已安装 Waystones 和 Balm 的服务器，使用全新界面、搜索、收藏、排序、私人别名、自定义图标、常规传送与 Diorama 标记。
- **双端安装或单人游戏 · Both sides / Singleplayer** — 额外启用地图点选传送、公共名称编辑权限查询与石碑休整。

## 配置与自定义图标 · Configuration & Resource Packs

- 服务端休整配置位于 `serverconfig/waystones_better_ui-server.toml`（开关、半径、受伤延迟、恢复等级、饱食间隔与粒子）。
- 客户端显示配置位于 `config/waystones_better_ui-client.toml`（范围粒子开关、密度、距离、效果图标与药水粒子）。
- 资源包可将 16×16 透明 PNG 放入 `assets/<namespace>/textures/waypoint_icons/`，重载后即可在选图页搜索选用。

## 从源码构建 · Build from Source

需要 JDK 17。使用 Gradle 构建即可在 `build/libs/` 生成模组 JAR。

```shell
./gradlew build
```

Windows 下可运行 `gradlew.bat build`。如需校验 Forge 与 CurseForge 依赖元数据，可使用 Python 3.11+ 运行以下命令。

```shell
python tools/verify_dependencies.py
```

## 鸣谢与许可 · Credits & License

- 特别感谢 [arcad1a](https://www.curseforge.com/members/arcad1a/projects) 授权将石碑界面作为独立附属模组发布。
- 目的地浏览界面与相关译文经授权改编自 hanzo 的 Duelcraft，感谢 Waystones、Balm 与 Diorama（SunkenInTime）的开发者。
- 本项目在创作过程中使用了 AI 辅助。（AI tools were used to assist in the creation of this project.）

本项目原创代码采用 [MIT License](LICENSE)，第三方署名与条款见 [THIRD_PARTY.md](THIRD_PARTY.md)。CurseForge 双语介绍稿见 [publishing/curseforge-description.md](publishing/curseforge-description.md)。
