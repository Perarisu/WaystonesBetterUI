# 传送石碑-更好的界面 · Waystones – Better UI

面向 Minecraft **1.20.1 / Forge** 的独立 Waystones 附属模组，计划在 **CurseForge** 分发。首版面向单人世界与多人服务器，玩家和整合包作者可按需选配地图。

**0.1.1 试玩版**　右键已激活的普通石碑或共享石碑，即可使用新的目的地选择页。Forge 模组列表可搜索 `Better UI` 或 `传送石碑`。

## 石碑界面

按名称、坐标或维度搜索，点星标收藏常用目的地，长按拖动调整顺序。短按目的地按 Waystones 的规则传送。界面提供简中、繁中、英语、日语、韩语、法语、西班牙语、巴西葡萄牙语和越南语。石碑浏览器由 hanzo 的 Duelcraft 3.1.0 实现经授权移植。

## 后续计划

- **全屏地图**　用玩家设置的大地图键打开地图，单击已知石碑，进入选中该石碑的传送界面。确认传送时沿用服务端的来源、费用、冷却和跨维规则。
- **石碑休整**　靠近有效石碑并脱离战斗后逐渐恢复，距离、间隔和恢复量由服务器配置。

## 安装关系

| 组件 | 安装位置 | 版本或用途 |
| --- | --- | --- |
| Minecraft、Forge、Java | 客户端和服务端 | Minecraft 1.20.1、Forge 47.4.16 至 47.x、Java 17。开发基线 Forge 47.4.28 |
| Waystones | 双端必装 | 14.1.17 起的 14.x，开发基线 14.1.21 |
| Balm | 双端必装 | 7.3.28 起的 7.x，开发基线 7.3.44 |
| Diorama | 客户端选装 | 优先适配 SunkenInTime 的 Diorama 0.13.0 |
| Xaero’s World Map、JourneyMap、FTB Chunks | 玩家按需选择 | 规划中的全屏地图适配，地图本身的前置和安装端别以该项目说明为准 |

首个 Diorama 测试组合是 `Diorama 0.13.0 + Waystones 14.1.21`。这一版 Diorama 查找的 `WaystonesListReceivedEvent` 在这版 Waystones 中缺失，游戏日志会提示无法读取石碑。适配将读取玩家已知石碑，按 UUID 去重，并验证旋转地图上的单击与拖动。[Diorama 上游](https://github.com/SunkenInTime/diorama) · [0.13.0 的石碑实现](https://github.com/SunkenInTime/diorama/blob/v0.13.0/src/main/java/dev/diorama/waypoint/Waystones.java)

## Build from source

Use JDK 17. Gradle resolves Forge, Waystones and Balm from public repositories.

```shell
./gradlew build
```

On Windows, run `gradlew.bat build`. The development JAR is written to `build/libs/`. To check the packaged Forge and CurseForge metadata, run the following command with Python 3.11 or later.

```shell
python tools/verify_dependencies.py --jar build/libs/waystones-better-ui-forge-1.20.1-0.1.1.jar
```

## CurseForge distribution

For each release, generate the upload API's `metadata` field from the release notes and the project's file relations. The command prints JSON for the chosen release channel.

```shell
python publishing/curseforge_metadata.py --changelog CHANGELOG.md --release-type beta
```

Use the path to the release's Markdown changelog. [File relations](publishing/curseforge-relations.json) · [CurseForge upload API](https://support.curseforge.com/en/support/solutions/articles/9000197321-curseforge-api)

Project code is available under the MIT license. [License](LICENSE) · [Credits and third-party notices](THIRD_PARTY.md)
