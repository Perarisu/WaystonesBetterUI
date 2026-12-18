# Waystones – Better UI<br>传送石碑 - 更好的界面

**Minecraft 1.20.1 · Forge · Java 17**

Waystones – Better UI is a [Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones) add-on that redesigns the destination screen and adds search, favorites, custom sorting, personal aliases, custom icons, map integration and waystone resting.<br>
传送石碑 - 更好的界面是 [Waystones（传送石碑）](https://www.curseforge.com/minecraft/mc-mods/waystones) 的附属模组，重新设计了目的地界面，并加入搜索、收藏、自定义排序、私人别名、自定义图标、地图联动和石碑休整功能。

## Redesigned Interface & Search<br>全新界面与搜索

Right-click an activated waystone or sharestone to open a gray-blue OreUI-style destination list that highlights your current location and selected dimension.<br>
右键点击已激活的石碑或共享石碑，即可打开灰蓝色 OreUI 风格的目的地列表，清晰标出当前位置与选中维度。

Press **Ctrl + F** to search by waystone name, coordinates, localized dimension name or full dimension ID, and filter destinations by dimension in the sidebar.<br>
按 **Ctrl + F** 即可按石碑名称、坐标、本地化维度名或完整维度 ID 搜索，也可以在左侧边栏按维度筛选目的地。

Click a destination to teleport under your server’s existing Waystones rules, costs and cooldowns.<br>
单击目的地即可按照服务器现有的 Waystones 规则、费用与冷却时间进行传送。

## Favorites & Custom Sorting<br>收藏与自定义排序

Click the gold star beside any destination to pin it to the **Favorites** tab.<br>
点击目的地旁的金色星标，即可将其加入**收藏**页签。

Press and hold a destination row or a sidebar dimension to drag and reorder it, or open the **⋮** menu to move a destination up, down, to the top, or forget it.<br>
长按目的地行或左侧维度即可拖动排序，也可以打开 **⋮** 菜单进行置顶、上移、下移或遗忘操作。

## Personal Names & Custom Icons<br>私人别名与自定义图标

Open **⋮ → Edit** (or right-click a waystone marker on the Diorama map) to customize a destination’s name and icon.<br>
打开 **⋮ → 编辑**（或在 Diorama 地图上右键点击石碑标记），即可自定义目的地的名称与图标。

When you stand within eight blocks of a waystone in the same dimension and have edit permission, you edit its public name (and global visibility if permitted).<br>
当你与石碑处于同一维度、距离不超过 8 格且拥有编辑权限时，修改的是石碑的公共名称（有权限时也可切换公开可见性）。

Otherwise, you set a personal alias that only you can see, and clearing it restores the public name.<br>
其他情况下，你可以设置仅自己可见的私人别名，清空并保存即可恢复显示公共名称。

Click the icon slot to pick from six built-in pixel waystone designs or search textures from Minecraft, installed mods and resource packs by item name, filename or resource path.<br>
点击图标槽即可从六款内置像素石碑图案中挑选，也可以按物品名、文件名或资源路径搜索原版、已安装模组和资源包中的贴图。

Personal aliases and custom icons are saved locally per player, world or server, and waystone.<br>
私人别名与自定义图标会在客户端按玩家、世界或服务器以及具体石碑分别保存。

## Map Integration<br>地图联动

Install [Diorama](https://www.curseforge.com/minecraft/mc-mods/diorama) on your client to display activated ordinary waystones with your custom icons on both the fullscreen map and minimap.<br>
客户端安装 [Diorama](https://www.curseforge.com/minecraft/mc-mods/diorama) 后，即可在全屏地图与小地图上以自定义图标显示已激活的普通石碑。

With Waystones – Better UI installed on both client and server (or in singleplayer), left-click a map marker to preview its coordinates, departure source and estimated cost, then confirm to teleport.<br>
双端安装本模组（或在单人游戏）时，左键点击地图标记即可预览坐标、传送来源与预计费用，确认后即可传送。

Map teleportation requires a valid departure source, such as a reachable waystone or server-enabled inventory travel, and follows all Waystones rules and cooldowns.<br>
地图传送需要有效的传送来源（例如附近可触及的石碑或服务器允许的背包传送），并完全遵循 Waystones 的传送规则与冷却。

Support for Xaero’s World Map, JourneyMap and FTB Chunks is planned.<br>
Xaero’s World Map、JourneyMap 与 FTB Chunks 的适配仍在计划中。

## Waystone Resting<br>石碑休整

When installed on the server (or in singleplayer), activated and global ordinary waystones project a green particle ring marking a resting area (8 blocks by default).<br>
服务端安装本模组（或单人游戏）时，已激活或公开的普通石碑周围会出现绿色粒子圈，标出休整范围（默认半径 8 格）。

Staying inside after avoiding damage for 5 seconds grants Regeneration II while injured, and every 5 seconds of uninterrupted rest restores hunger and saturation while hungry.<br>
连续 5 秒未受伤后停留在范围内，生命未满时会获得生命恢复 II，饥饿时每连续休整 5 秒会恢复饥饿值与饱和度。

Taking damage or leaving the area interrupts resting, and overlapping waystone zones do not stack.<br>
再次受伤或离开范围会打断休整，多座石碑的休整范围不会叠加。

Server owners can disable or tune resting in `serverconfig/waystones_better_ui-server.toml`, and players can customize particle and effect display in `config/waystones_better_ui-client.toml`.<br>
服务器管理员可在 `serverconfig/waystones_better_ui-server.toml` 中关闭或调整休整参数，玩家可在 `config/waystones_better_ui-client.toml` 中自定义粒子与效果显示。

## Installation & Multiplayer<br>安装与多人兼容

Requires **Minecraft 1.20.1**, **Java 17**, **Forge 47.4.16+** (47.x), [Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones) **14.1.17+** (14.x) and [Balm](https://www.curseforge.com/minecraft/mc-mods/balm) **7.3.28+** (7.x) on both sides.<br>
双端均需 **Minecraft 1.20.1**、**Java 17**、**Forge 47.4.16+**（47.x）、[Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones) **14.1.17+**（14.x）与 [Balm](https://www.curseforge.com/minecraft/mc-mods/balm) **7.3.28+**（7.x）。

**Client-only multiplayer** works on servers running Waystones and Balm, giving you the redesigned interface, search, favorites, custom sorting, personal aliases, custom icons, standard teleportation and Diorama map markers.<br>
**仅客户端安装**即可加入已安装 Waystones 和 Balm 的服务器，使用全新界面、搜索、收藏、排序、私人别名、自定义图标、常规传送与 Diorama 地图标记。

**Client + server installation** (or singleplayer) additionally enables map teleportation, public name edit permission checks and waystone resting.<br>
**客户端与服务端同时安装**（或单人游戏）将额外启用地图点选传送、公共名称编辑权限查询与石碑休整。

Interface languages include English, Simplified Chinese, Traditional Chinese, Japanese, Korean, French, Spanish, Brazilian Portuguese and Vietnamese.<br>
界面支持英语、简体中文、繁体中文、日语、韩语、法语、西班牙语、巴西葡萄牙语与越南语。

## Resource Packs & Modpacks<br>资源包与整合包

To add custom icons via a resource pack, place 16×16 transparent PNG files under `assets/<namespace>/textures/waypoint_icons/`, reload resource packs and search their filename in the icon picker.<br>
如需通过资源包添加自定义图标，将 16×16 透明 PNG 放入 `assets/<namespace>/textures/waypoint_icons/`，重载资源包后在选图页搜索文件名即可。

Modpacks are welcome to include this mod under the [MIT License](https://github.com/Perarisu/WaystonesBetterUI/blob/main/LICENSE) and [third-party notices](https://github.com/Perarisu/WaystonesBetterUI/blob/main/THIRD_PARTY.md).<br>
欢迎整合包在遵守 [MIT 许可证](https://github.com/Perarisu/WaystonesBetterUI/blob/main/LICENSE)与[第三方声明](https://github.com/Perarisu/WaystonesBetterUI/blob/main/THIRD_PARTY.md)的前提下收录本模组。

## Credits & Disclosure<br>特别鸣谢与说明

**Special thanks to [arcad1a](https://www.curseforge.com/members/arcad1a/projects) for granting permission to release the waystone UI as a standalone add-on.**<br>
**特别感谢 [arcad1a](https://www.curseforge.com/members/arcad1a/projects) 授权将石碑界面作为独立附属模组发布。**

The destination browser and its UI translations are adapted from Duelcraft by hanzo with permission.<br>
目的地浏览界面及相关译文经授权改编自 hanzo 的 Duelcraft。

Thanks to the authors of Waystones, Balm and SunkenInTime’s Diorama.<br>
感谢 Waystones、Balm 以及 SunkenInTime 的 Diorama 的开发者。

AI tools were used to assist in the creation of this project.<br>
本项目在创作过程中使用了 AI 辅助。

Source code and issue tracking are hosted on [GitHub](https://github.com/Perarisu/WaystonesBetterUI) ([Issues](https://github.com/Perarisu/WaystonesBetterUI/issues)).<br>
源码与问题反馈托管在 [GitHub](https://github.com/Perarisu/WaystonesBetterUI)（[Issues](https://github.com/Perarisu/WaystonesBetterUI/issues)）。
