# 传送石碑-更好的界面 · Waystones – Better UI

面向 Minecraft **1.20.1 / Forge** 的独立 Waystones 附属模组，计划在 **CurseForge** 分发。首版面向单人世界与多人服务器，玩家和整合包作者可按需选配地图。

**0.4.2 试玩版**　右键已激活的普通石碑或共享石碑即可打开目的地选择页。Forge 模组列表可搜索 `Better UI` 或 `传送石碑`。

## 石碑界面

支持按本地化维度名或完整维度 ID 搜索，例如「万古熔炉」或 `cataclysm_dimension:cataclysm_forge_of_aeons`。支持「灾变：维度」的八个维度。没有译名时仍显示完整 ID。资源包可用 `dimension.<命名空间>.<路径>` 提供维度名，路径中的 `/` 换成 `.`。

列表、编辑、选图和传送确认使用灰蓝 OreUI 控件。浅蓝突出所选页签与主要操作，暗蓝标记所选维度和当前位置，金色星标表示收藏。列表中的图标嵌在灰蓝凹槽里，点击图标和点击所在行效果相同。按钮按下后可移出再松开以取消。按名称、坐标或维度搜索，点星标收藏常用目的地，长按拖动调整顺序。短按目的地按 Waystones 的规则传送。界面提供简中、繁中、英语、日语、韩语、法语、西班牙语、巴西葡萄牙语和越南语。

「全部传送点」和「收藏」分别记住当前窗口内的维度与滚动位置。按 `Ctrl+F` 搜索。聚焦「⋮」后用上下方向键打开菜单，`Home` / `End` 跳到首末可用项，`Esc` 返回原行。选图时可从搜索框按 `↓` 进入网格，用方向键、`Page Up` / `Page Down` 或 `Home` / `End` 移动，空格选择图标。

从列表「⋮ → 编辑」或 Diorama 大地图右键石碑打开编辑页。同维度、距离石碑中心 8 格以内且有编辑权限时可更改公共名称。其他情况下可设置个人别名，留空并保存即可恢复公共名称。点击名称左侧的图标，选好后点「选用」，再点「保存」。别名和图标按玩家、世界或服务器及石碑分别保存。

选图页默认列出石碑图案。输入文件名、资源路径或已翻译的物品、方块名称，可以查找已加载模组和资源包中的 PNG，例如 `diamond` 或 `minecraft:textures/item/diamond.png`。资源包可将自定义透明图案放在 `assets/<namespace>/textures/waypoint_icons/`，例如 `assets/my_pack/textures/waypoint_icons/camp.png`。建议使用 16×16 贴图，以小写英文、数字或下划线命名。启用资源包并重载后，搜索 `camp` 即可选用。六款内置石碑图案由 `tools/DrawWaystoneIcons.java` 的 16×16 手绘像素网格生成，可用 JDK 17 运行 `java tools/DrawWaystoneIcons.java --write-assets` 重新导出。

## 大地图与休整

- **Diorama 小地图**　启用小地图和点位显示后，只显示当前视野内已激活的普通石碑。可见范围跟随缩放、旋转和圆形或方形边界变化。
- **Diorama 全屏地图**　按地图键（默认 M）打开。石碑图标的基准边长为 24 个 GUI 像素，随地图的点位大小设置缩放。每座石碑的描边颜色随机分配后固定。彩色描边绘制在图案下方，总宽 2 个 GUI 像素，外侧露出 1 像素，内侧 1 像素由原图覆盖。左键点图标查看目的地、坐标、来源和预计费用，Esc 返回原视角。附近可触及的石碑或服务器允许的背包传送可作为来源，Waystones 在服务端执行传送。
- **石碑休整**　默认在已激活或公开的普通石碑 8 格范围内，每 40 tick 恢复 1 点生命。受伤后先等 100 tick，再累计恢复间隔，第一次回血约在 7 秒后。离开范围中断累计，多碑重叠只生效一次。在存档的 `serverconfig/waystones_better_ui-server.toml` 中可调整半径、受伤等待时间、恢复间隔、回血量和饥饿恢复量（默认 0）。

## 安装关系

| 组件 | 安装位置 | 版本或用途 |
| --- | --- | --- |
| Minecraft、Forge、Java | 客户端和服务端 | Minecraft 1.20.1、Forge 47.4.16 至 47.x、Java 17。开发基线 Forge 47.4.28 |
| Waystones | 双端必装 | 14.1.17 起的 14.x，开发基线 14.1.21 |
| Balm | 双端必装 | 7.3.28 起的 7.x，开发基线 7.3.44 |
| Diorama | 客户端选装 | 全屏地图与 HUD 小地图适配 0.13.0+forge-1.20.1 |
| Xaero’s World Map、JourneyMap、FTB Chunks | 玩家按需选择 | 规划中的全屏地图适配，地图本身的前置和安装端别以该项目说明为准 |

适配从 Waystones 读取当前玩家已知的石碑，并在 Diorama 原生点位布局中按 UUID 合并。图标沿用地图自身的投影和命中检测。[Diorama 上游](https://github.com/SunkenInTime/diorama)

## Build from source

Use JDK 17. Gradle resolves Forge, Waystones and Balm from public repositories.

```shell
./gradlew build
```

On Windows, run `gradlew.bat build`. The development JAR is written to `build/libs/`. To check the packaged Forge and CurseForge metadata, run the following command with Python 3.11 or later.

```shell
python tools/verify_dependencies.py --jar build/libs/waystones-better-ui-forge-1.20.1-0.4.2.jar
```

## CurseForge distribution

For each release, generate the upload API's `metadata` field from the release notes and the project's file relations. The command prints JSON for the chosen release channel.

```shell
python publishing/curseforge_metadata.py --changelog CHANGELOG.md --release-type beta
```

Use the path to the release's Markdown changelog. [File relations](publishing/curseforge-relations.json) · [CurseForge upload API](https://support.curseforge.com/en/support/solutions/articles/9000197321-curseforge-api)

Project code is available under the MIT license. [License](LICENSE) · [Credits and third-party notices](THIRD_PARTY.md)
