<h1><img src="assets/brand/icon.png" width="56" height="56" align="absmiddle" alt=""> 农厨纪元 (Cultivera)</h1>

**简体中文** · [English](README.en.md)

![农厨纪元 (Cultivera) 项目封面](assets/brand/cover.png)

> `main` 分支仅维护 4.x，3.9.9 保留在 `Legacy` 分支。升级旧存档前请先保留原档，仅在相同 Minecraft 与加载器版本的副本上升级。机电纪元 4.0.0 首次打开 3.2.5 或 3.9.9 世界时会[自动备份并迁移](https://github.com/spectrum527/Machinera/blob/v4.0.0/tools/migration/README.md)。

农厨纪元（Cultivera，Mod ID：`cvera`）是纪元（Era）科技模组生态的农业种植、食品加工与酿造扩展模组，将作物培育、厨房烹饪与酒窖酿造接入机电纪元（Machinera）的 FE 电网与管道系统。当前版本为 `4.1.0`，基础内容包含五种作物、九台机器及配套容器；安装农夫乐事（Farmer's Delight）后可使用全部十四台机器。

## 游戏画廊

中文界面和百科截图启用了 Modern UI；设备墙展示了安装农夫乐事后可用的全部机器。点击图片可查看原图。

<table>
  <tr>
    <td align="center">
      <a href="docs/gallery/01-machine-wall.png"><img src="docs/gallery/01-machine-wall.png" alt="14 台机器设备墙" width="260"></a><br>
      14 台机器设备墙
    </td>
    <td align="center">
      <a href="docs/gallery/zh-cn/01-organic-chamber.png"><img src="docs/gallery/zh-cn/01-organic-chamber.png" alt="有机培育仓" width="260"></a><br>
      有机培育仓
    </td>
    <td align="center">
      <a href="docs/gallery/zh-cn/02-electric-pot.png"><img src="docs/gallery/zh-cn/02-electric-pot.png" alt="全自动电厨锅" width="260"></a><br>
      全自动电厨锅
    </td>
  </tr>
</table>

<details>
<summary>更多截图</summary>

<table>
  <tr>
    <td align="center">
      <a href="docs/gallery/zh-cn/03-juicer.png"><img src="docs/gallery/zh-cn/03-juicer.png" alt="榨汁机" width="260"></a><br>
      榨汁机
    </td>
    <td align="center">
      <a href="docs/gallery/zh-cn/04-iron-barrel.png"><img src="docs/gallery/zh-cn/04-iron-barrel.png" alt="铁皮酒桶" width="260"></a><br>
      铁皮酒桶
    </td>
    <td align="center">
      <a href="docs/gallery/zh-cn/05-wiki-getting-started.png"><img src="docs/gallery/zh-cn/05-wiki-getting-started.png" alt="百科：从第一株葡萄开始" width="260"></a><br>
      百科：从第一株葡萄开始
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center">
      <a href="docs/gallery/zh-cn/06-wiki-organic-chamber.png"><img src="docs/gallery/zh-cn/06-wiki-organic-chamber.png" alt="百科：有机培育仓" width="260"></a><br>
      百科：有机培育仓
    </td>
  </tr>
</table>

</details>

## 安装与兼容

客户端与专服均需安装匹配平台的农厨纪元与机电纪元 4.x。农夫乐事为可选联动模组，联机时客户端与服务端需保持相同的选装组合与版本。配套依赖的 SHA-256 校验值见 [依赖锁](gradle/dependencies.properties)。

| 目标平台 | Java | 加载器版本 | 农夫乐事（可选） |
| --- | ---: | --- | --- |
| Forge 1.19.2 | 17 | 43.5.0 | [1.2.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/5051241) |
| Forge 1.20.1 | 17 | 47.4.28 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765179) |
| NeoForge 1.21.1 | 21 | 21.1.265 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765184) |
| NeoForge 26.1.2 | 25 | 26.1.2.128 | 暂未接入 |
| NeoForge 26.2 | 25 | 26.2.0.95 | 暂未接入 |

未安装农夫乐事时，作物种植与有机培育、罐头与榨汁制酱，以及煮粥和果粮酒酿造均可独立运行；安装农夫乐事后，额外开放育肥机与厨房机器供电底座，解锁电厨锅、切割板与电煎锅，并加入米酒和联动菜肴。

五端均可选兼容 JEI、EMI（26.x 使用 [EMI Port Forward](https://modrinth.com/mod/TfSvU3a3)）、Curios、Jade、The One Probe、WTHIT（需搭配对应版本 Bad Packets）、百科纪元与环保纪元。变更可选饮食联动模组前请先备份存档并清点容器物品，详见 [可选联动与存档说明](docs/optional.md)。

## 核心内容

1. 作物与有机培育：新增葡萄、啤酒花、玉米、高粱与亚麻五种作物，可通过有机培育仓接入水、电力与肥浆持续培育产出。
2. 饮品、酱料与食品罐装：提供榨汁机、料理机、电粥锅与罐头塑形机，支持可回收食品罐头、玻璃瓶灌装与大容量餐瓶，并与机电纪元装罐机及流体管道互通。
3. 酿造与乙醇精馏：支持使用木桶与铁皮酒桶分轮次陈酿标准、佳品、典藏三档酒类，也可通过精馏机制取机电纪元乙醇（`mhera:ethanol`）。
4. 自动化厨房设备（需安装农夫乐事）：在厨房机器供电底座上方组合电厨锅、切割板或电煎锅，支持菜谱预设、自由配料烹饪以及自动化供料与出餐。

[附属开发与数据包](docs/catalog.md) · [可选联动与存档说明](docs/optional.md) · [测试方法](docs/testing.md)

## 工程构建与测试

工程使用仓库自带的 Gradle 9.2.1 包装器与 ModDevGradle 2.0.148，需准备 JDK 17、JDK 21 与 JDK 25 及 Python 3.9 以上环境（推荐以 JDK 21 启动 Gradle）。`src/common` 为不依赖游戏与加载器的纯 Java 17 模块，美术与音效资源已随源码提交。

1. 先在相邻的机电纪元 4.1.0 仓库完成五端构建与 Forge 重混淆打包，依赖准备脚本会读取本地成品并校验 SHA-256。
2. 在本仓库根目录执行下列命令拉取开发依赖（1.x 编译可选厨房接口所需的农夫乐事 JAR 会自动下载至 `.deps/`，也可通过 `--farmer-dir <目录>` 指定本地缓存；百科接口默认读取相邻 `WikiEra` 仓库或 `-Pwikiera_common_jar`）并完成构建。

```bash
python3 tools/setup_dependencies.py --machinera ../Machinera
./gradlew spotlessApply check
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
python3 tools/test_packaged.py 1.20.1 --inspect
```

构建产物位于 `src/<加载器>/<游戏版本>/build/libs/`（Forge 端请使用 `reobfJar` 输出包）。如需重新生成音效或程序化纹理，可分别运行 `python3 tools/generate_sounds.py`（需带 `libvorbis` 的 FFmpeg）与 `python3 tools/generate_assets.py`（需 Pillow）。

可在仓库根目录运行以下命令启动开发环境或执行自动化测试（更多选装组合与专服复验步骤见 [测试方法](docs/testing.md)）。

```bash
./gradlew :forge:1.20.1:runClient
./gradlew :forge:1.20.1:runServer
python3 tools/test_machines.py --standalone
python3 tools/test_machines.py
```

## 开源协议与声明

- 源代码采用 `LGPL-3.0-only` 许可（见 [LICENSE](LICENSE)）。
- 原创美术与音效资源采用 `CC BY-SA 4.0` 许可（见 [LICENSE-ASSETS](LICENSE-ASSETS) 与 [assets/SOURCES.md](assets/SOURCES.md)）。
- 权利与生态维护说明见 [NOTICE.md](NOTICE.md)。
