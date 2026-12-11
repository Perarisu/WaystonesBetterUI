# 传送石碑-更好的界面 · Waystones – Better UI

面向 Minecraft **1.20.1 / Forge** 的独立 Waystones 附属模组，计划在 **CurseForge** 分发。首版面向单人世界与多人服务器，玩家和整合包作者可按需选配地图。

**0.3.0 试玩版**　右键已激活的普通石碑或共享石碑即可打开目的地选择页。Forge 模组列表可搜索 `Better UI` 或 `传送石碑`。

## 石碑界面

按名称、坐标或维度搜索，点星标收藏常用目的地，长按拖动调整顺序。短按目的地按 Waystones 的规则传送。界面提供简中、繁中、英语、日语、韩语、法语、西班牙语、巴西葡萄牙语和越南语。石碑浏览器由 hanzo 的 Duelcraft 3.1.0 实现经授权移植。

## 大地图与休整

- 在列表的「⋮ → 编辑」或 Diorama 大地图上右键石碑，点击名称左侧的图标框。选择图标后，点「选用」回到编辑页，再点「保存」。图标按玩家、世界或服务器及石碑分别保存。
- 启用 Diorama 小地图和地图点位显示后，已激活的普通石碑直接显示在小地图上。六种材质共用同一轮廓，各有自己的颜色和符文。
- 资源包可将透明 PNG 放在 `assets/<namespace>/textures/waypoint_icons/`，例如 `assets/my_pack/textures/waypoint_icons/camp.png`。建议使用 16×16 贴图，以小写英文、数字或下划线命名。启用资源包并重载后，在选图页搜索 `camp` 即可使用。

- **Diorama 全屏地图**　按地图键（默认 M），左键单击一座已知普通石碑。确认页显示名称、维度、来源和预计费用。Esc 返回原地图。附近可触及的石碑或服务器允许的背包传送可作为来源，Waystones 在服务端执行传送。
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
python tools/verify_dependencies.py --jar build/libs/waystones-better-ui-forge-1.20.1-0.3.0.jar
```

## CurseForge distribution

For each release, generate the upload API's `metadata` field from the release notes and the project's file relations. The command prints JSON for the chosen release channel.

```shell
python publishing/curseforge_metadata.py --changelog CHANGELOG.md --release-type beta
```

Use the path to the release's Markdown changelog. [File relations](publishing/curseforge-relations.json) · [CurseForge upload API](https://support.curseforge.com/en/support/solutions/articles/9000197321-curseforge-api)

Project code is available under the MIT license. [License](LICENSE) · [Credits and third-party notices](THIRD_PARTY.md)
