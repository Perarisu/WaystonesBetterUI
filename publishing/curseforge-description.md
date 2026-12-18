# Waystones – Better UI<br>传送石碑 - 更好的界面

**Minecraft 1.20.1 · Forge · 0.5.0 Beta**

Waystones – Better UI is a [Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones) add-on that helps you find, organize and personalize your destinations.<br>
传送石碑 - 更好的界面是 [Waystones（传送石碑）](https://www.curseforge.com/minecraft/mc-mods/waystones) 的附属模组，方便你查找、整理传送点，为每个目的地设置自己的名称和图标。

Give your mountain base a star, mark your mine with a diamond and find your Nether farm by typing its coordinates.<br>
给山顶基地加颗星，用钻石标记矿场，或者输入坐标找到下界农场。

## Find a destination<br>查找目的地

Right-click an activated waystone or sharestone to open the destination list.<br>
右键点击已激活的石碑或共享石碑，即可打开目的地列表。

The gray-blue, OreUI-inspired interface highlights your current location and the selected dimension.<br>
灰蓝色的 OreUI 风格界面会突出显示你所在的位置和选中的维度。

Press **Ctrl + F** to search by name, coordinates, translated dimension name or dimension ID.<br>
按 **Ctrl + F**，即可按名称、坐标、维度译名或维度 ID 搜索。

For example, search for `cataclysm_dimension:cataclysm_forge_of_aeons` or use its name in your game language.<br>
例如，使用简体中文时，输入「万古熔炉」或 `cataclysm_dimension:cataclysm_forge_of_aeons` 都能找到该维度的传送点。

Select a dimension to narrow the list, then click a destination to travel under your server’s Waystones rules.<br>
选择维度即可缩小查找范围，再单击目的地，按服务器的 Waystones 规则传送。

## Favorites and custom sorting<br>收藏与自定义排序

Click the gold star beside a destination to add it to **Favorites**.<br>
点击目的地旁的星标，将它加入**收藏**。

Press and hold a row, then drag it to change its position.<br>
长按一行并拖动，即可调整它在列表中的位置。

While the screen is open, **All Destinations** and **Favorites** each remember your selected dimension and scroll position.<br>
在本次打开的界面中，**全部传送点**和**收藏**会分别记住你选中的维度和滚动位置。

## Personal names and icons<br>私人别名与自定义图标

Open **⋮ → Edit** to give a waystone a name that only you can see.<br>
打开 **⋮ → 编辑**，即可为石碑设置仅自己可见的别名。

Clear the alias and save to display the public name again.<br>
清空别名并保存，即可恢复显示公共名称。

Click the icon beside the name to choose from six built-in designs or search for textures from Minecraft, installed mods and resource packs.<br>
点击名称旁的图标，可以从六款内置图案中挑选，也可以搜索原版、已安装模组和资源包中的贴图。

Try searching for `diamond` or `minecraft:textures/item/diamond.png` to mark a mine.<br>
试着搜索「钻石」或 `minecraft:textures/item/diamond.png`，为矿场选一个钻石图标。

The client saves your aliases and icons separately for each player, world or server, and waystone.<br>
客户端会按玩家、世界或服务器以及具体石碑，分别保存你的别名和图标。

To change a public name, you need edit permission and must be in the same dimension, within eight blocks of the waystone’s center.<br>
要修改公共名称，你需要拥有编辑权限，且与石碑处于同一维度，距离石碑中心不超过 8 格。

## Diorama map integration<br>Diorama 地图联动

Install [Diorama](https://www.curseforge.com/minecraft/mc-mods/diorama) on your client to see activated waystones on the fullscreen map and minimap.<br>
客户端安装 [Diorama](https://www.curseforge.com/minecraft/mc-mods/diorama) 后，即可在全屏地图和小地图上看到已激活的普通石碑。

Open the fullscreen map with your configured map key (**M** by default) and right-click a marker to edit it.<br>
按你绑定的全屏地图键（默认为 **M**）打开地图，右键点击石碑标记即可编辑。

With the add-on installed on both sides, left-click a marker to review the destination, coordinates, departure point and estimated cost before confirming travel.<br>
双端安装本附属后，左键点击标记即可查看目的地、坐标、传送来源和预计费用，再决定是否确认传送。

Press **Esc** to return to the same map view.<br>
按 **Esc** 即可返回先前的地图视角。

Waystones checks which destinations you can see, where you can travel from, how much the trip costs and whether your cooldown has expired.<br>
Waystones 会在服务端检查目的地可见性、传送来源、费用和冷却时间。

Support for Xaero’s World Map, JourneyMap and FTB Chunks is planned.<br>
Xaero’s World Map、JourneyMap 和 FTB Chunks 的适配仍在计划中。

## Resting at a waystone<br>石碑休整

A green ring marks the resting area around an activated or global waystone, with a default radius of eight blocks.<br>
已激活或公开的普通石碑周围会出现绿色粒子圈，标出默认半径为 8 格的休整范围。

By default, if you are missing health and have avoided damage for five seconds, you gain Regeneration II while resting.<br>
默认设置下，如果你的生命值未满，且已连续 5 秒未受伤，休整时就会获得生命恢复 II。

If you are hungry, every five seconds of uninterrupted rest restores one hunger point and up to two saturation points.<br>
饥饿时，每连续休整 5 秒可恢复 1 点饥饿值和最多 2 点饱和度。

Leaving the area or taking damage interrupts recovery, and overlapping resting areas give the same benefits as a single waystone.<br>
离开范围或再次受伤会打断休整，多座石碑的恢复效果不会叠加。

**Server settings**<br>
**服务端设置**

In your world’s `serverconfig/waystones_better_ui-server.toml`, you can turn resting on or off and adjust its radius, damage delay, regeneration level, hunger recovery interval and particles.<br>
在存档的 `serverconfig/waystones_better_ui-server.toml` 中，可以开关休整功能，设置范围半径、受伤后的等待时间、生命恢复等级、饱食恢复间隔和粒子效果。

**Client settings**<br>
**客户端设置**

Use `config/waystones_better_ui-client.toml` to control particle visibility, density, render distance, effect icons and potion particles.<br>
在 `config/waystones_better_ui-client.toml` 中，可以调整范围粒子的显示、密度和可见距离，以及状态效果图标和药水粒子的显示方式。

## Installation and multiplayer<br>安装与多人游戏

Use **Minecraft 1.20.1**, **Java 17** and **Forge 47.4.16 or later in the 47.x series**.<br>
请使用 **Minecraft 1.20.1**、**Java 17** 和 **Forge 47.4.16 起的 47.x 版本**。

Both the client and server need [Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones) 14.1.17 or later in the 14.x series and [Balm](https://www.curseforge.com/minecraft/mc-mods/balm) 7.3.28 or later in the 7.x series.<br>
客户端和服务端均需安装 [Waystones](https://www.curseforge.com/minecraft/mc-mods/waystones)（14.1.17 起的 14.x 版本）和 [Balm](https://www.curseforge.com/minecraft/mc-mods/balm)（7.3.28 起的 7.x 版本）。

**Install Better UI on the client to use the new interface.**<br>
**在客户端安装 Better UI 即可使用新界面。**

On a server running just Waystones and Balm, you can search, sort, save favorites, customize names and icons, travel from the list and see markers in Diorama.<br>
服务器只安装 Waystones 和 Balm 时，你仍可搜索、排序、收藏、设置私人别名和图标、从列表传送，以及在 Diorama 中查看石碑标记。

**Install the same version of Better UI on the server to enable map travel, public name permission checks and waystone resting.**<br>
**服务端安装同版 Better UI 后，即可启用地图传送、公共名称编辑权限查询和石碑休整。**

Singleplayer includes these features automatically, and map features require Diorama on the client.<br>
单人游戏自动具备上述服务端功能，地图联动还需在客户端安装 Diorama。

## Languages<br>支持语言

The interface is available in English, Simplified Chinese, Traditional Chinese, Japanese, Korean, French, Spanish, Brazilian Portuguese and Vietnamese.<br>
界面支持英语、简体中文、繁体中文、日语、韩语、法语、西班牙语、巴西葡萄牙语和越南语。

## Frequently asked questions<br>常见问题

**Can I use Better UI without a map mod?**<br>
**没有地图模组也能用吗？**

Yes, you can use the destination list, search, favorites, sorting, aliases and icons with just the required dependencies.<br>
可以，只装必需的前置模组就能使用目的地列表、搜索、收藏、排序、私人别名和图标。

**Can I add my own icons?**<br>
**怎样添加自己的图标？**

Place a 16×16 transparent PNG in your resource pack at `assets/my_pack/textures/waypoint_icons/camp.png`, reload the pack and search for `camp` in the icon picker.<br>
将一张 16×16 的透明 PNG 放到资源包的 `assets/my_pack/textures/waypoint_icons/camp.png`，重载资源包后，在选图页搜索 `camp` 即可。

**Does clicking the map let me teleport from anywhere?**<br>
**点击地图就能从任意地点传送吗？**

You need a valid departure point, such as a waystone within reach or inventory teleportation enabled by the server.<br>
你需要有效的传送来源，例如附近可触及的石碑，或服务器允许使用的背包传送。

**Can I include Better UI in a modpack?**<br>
**可以把 Better UI 加入整合包吗？**

Modpack authors are welcome to include Better UI under the [project license](https://github.com/Perarisu/WaystonesBetterUI/blob/main/LICENSE) and [applicable third-party terms](https://github.com/Perarisu/WaystonesBetterUI/blob/main/THIRD_PARTY.md).<br>
欢迎整合包作者在遵守[项目许可证](https://github.com/Perarisu/WaystonesBetterUI/blob/main/LICENSE)及[第三方授权条款](https://github.com/Perarisu/WaystonesBetterUI/blob/main/THIRD_PARTY.md)的前提下收录本模组。

## Credits<br>特别鸣谢

**Special thanks to [arcad1a](https://www.curseforge.com/members/arcad1a/projects) for granting permission to release the waystone UI as a standalone add-on.**<br>
**特别感谢 [arcad1a](https://www.curseforge.com/members/arcad1a/projects) 授权我们将石碑界面作为独立附属模组发布。**

We adapted the destination browser and its translations from hanzo’s Duelcraft with permission.<br>
目的地选择界面及相关译文经授权改编自 hanzo 的 Duelcraft。

Thanks to the developers of Waystones and Balm, and to SunkenInTime for creating Diorama.<br>
感谢 Waystones 和 Balm 的开发者，也感谢 SunkenInTime 制作了 Diorama。

## AI disclosure<br>AI 使用声明

We used AI tools to help design the project logo and to write and translate this description.<br>
本项目使用 AI 工具辅助设计项目 Logo，并撰写和翻译本页介绍。

The logo started with an AI-generated draft based on the mod’s standard waystone icon and was refined on a 64×64 pixel grid.<br>
项目 Logo 以模组内的普通石碑图标为参考，由 AI 生成草图，再按 64×64 像素网格整理成稿。

## Source code and feedback<br>源码与反馈

Perarisu maintains [Waystones – Better UI on GitHub](https://github.com/Perarisu/WaystonesBetterUI).<br>
本项目由 Perarisu 维护，源码托管在 [GitHub](https://github.com/Perarisu/WaystonesBetterUI)。

You can [report bugs or suggest features](https://github.com/Perarisu/WaystonesBetterUI/issues) in English or Chinese.<br>
欢迎使用中文或英文[反馈问题或提出功能建议](https://github.com/Perarisu/WaystonesBetterUI/issues)。
