<h1><img src="assets/brand/icon.png" width="56" height="56" align="absmiddle" alt=""> 农厨纪元 (Cultivera)</h1>

**简体中文** · [English](README.en.md)

![农厨纪元 (Cultivera) 项目封面](assets/brand/cover.png)

> `main` 仅维护 4.x。3.9.9 保留在 `Legacy` 分支。请保留原世界，在 Minecraft 和加载器版本不变的副本上升级。机电纪元 4.0.0 首次打开 3.2.5 或 3.9.9 世界时会[自动备份并迁移](https://github.com/spectrum527/Machinera/blob/v4.0.0/tools/migration/README.md)。

农厨纪元（`cvera`）把田间作物、自动厨房和酒窖接到机电纪元的电网与管道。当前工程版本为 **4.0.0**。基础玩法包含五种作物、九台机器和配套容器。安装农夫乐事后可使用全部十四台机器。

## 游戏画廊

中文界面和百科截图启用了 Modern UI；设备墙包含安装农夫乐事后可用的全部机器。点击图片可查看原图。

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

本版精馏机产出机电纪元的乙醇（`mhera:ethanol`），每种酒的产量不变。请同时更新两款模组，确认机电纪元包含乙醇。旧版精馏机的储罐和未完成批次会在读取时转换。自定义配方中原有的乙醇、乙醇桶和乙醇单元也要改用 `mhera` 命名空间。

客户端与服务端都需要农厨纪元和机电纪元 4.x。**农夫乐事为可选模组**，联机时请让两端的安装选择和版本保持一致。每端只放一份对应的机电纪元。配套文件的 SHA-256 见[依赖锁](gradle/dependencies.properties)。

| 目标端 | Java | 加载器 | 农夫乐事（可选） |
| --- | --- | --- | --- |
| Forge 1.19.2 | 17 | 43.5.0 | [1.2.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/5051241) |
| Forge 1.20.1 | 17 | 47.4.28 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765179) |
| NeoForge 1.21.1 | 21 | 21.1.265 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765184) |
| NeoForge 26.1.2 | 25 | 26.1.2.128 | 暂未接入 |
| NeoForge 26.2 | 25 | 26.2.0.95 | 暂未接入 |

没有农夫乐事时，可用原版剪刀制作料理机，用炼药锅制作电粥锅。种植、培育、罐头、果汁、酱料、玉米粥、高粱粥和非米酒酿造均可使用。安装农夫乐事后，料理机和电粥锅改用原有材料，并开放育肥机、厨房机器供电底座、全自动电厨锅、全自动切割板、全自动电煎锅以及相关原料、餐食和米酒。粥的舒适效果也需要农夫乐事。

五个版本都支持 JEI、EMI、Curios、Jade、The One Probe、WTHIT、百科纪元和环保纪元。26.x 使用 [EMI Port Forward](https://modrinth.com/mod/TfSvU3a3)，暂未接入农夫乐事。安装 WTHIT 时请一并安装匹配版本的 Bad Packets。[联动版本与用法](docs/optional.md)列出了各端的依赖版本。

**更改联动模组前先备份并清点。** 卸载农夫乐事、森罗厨房或酒馆会使普通箱子里的对应独立物品面临永久丢失风险。只换箱子无法规避。详见[联动说明与存档清点步骤](docs/optional.md)。

## 从种植到加工

- 从野株或学徒农民处取种。葡萄和啤酒花长到第 3 期后需要相邻木栅栏，装有农夫乐事时也可用上方绳索，玉米和高粱要留上部空间。亚麻可手剥纤维，装有农夫乐事时带刀上砧板可多得一份。
- 有机培育仓保留泥土与样本。以葡萄为例，每 300 刻消耗 250 mB 水，耗电 19,200 FE，净增一串。另加 100 mB 肥浆时净增三串，耗电 57,600 FE，仍然扣水。
- 两串葡萄榨出 250 mB 果汁。用机电的流体装罐机或装罐机的灌装模式装进玻璃瓶，喝完返瓶。餐瓶能装 8,000 mB 同一种食品流体。饱食度已满或余量不够补满两项时，餐瓶不会扣液。
- 罐头塑形机把一个锡质或铁质外壳压成一个可回收空罐。用一个农厨空罐封装一根金胡萝卜，吃完退空罐。用六个机电空锡罐仍能做六个满锡罐。
- 装有农夫乐事时，在供电底座正上方放电厨锅、切割板或电煎锅。厨锅右侧可以预设菜谱。做番茄酱时，往任一缓存格放 4 个番茄，餐具格放 2 只碗，就能连续做 2 份。默认从上方送食材，左侧送餐具，底座下方取成品。缺餐具或输出格放不下整锅菜时，预设会等待。选“自由烹饪”可按格配料或用 JEI、EMI 填充，缺碗时成品留在锅里。
- 四串葡萄与 1,000 mB 水可酿一桶红葡萄酒。木桶每轮 6,000 刻，铁皮桶每轮 4,500 刻，最多三轮。每轮结束后，酒的品质依次为标准、佳品、典藏。提高品质会延长增益时间，不增加酒量和发电收益。

[附属开发与数据包](docs/catalog.md) · [可选联动和存档安全](docs/optional.md) · [测试方法](docs/testing.md)

## 工程构建

使用仓库内的 Gradle 9.2.1 包装器、ModDevGradle 2.0.148、JDK 17、21 和 25、Python 3.9 以上。Gradle 本身推荐在 JDK 21 上运行。公共逻辑使用 Java 17，不依赖游戏或加载器。首次运行需下载构建依赖。美术和音频已随源码登记，常规构建无需重新生成。

1. 先在相邻的机电纪元 4.0.0 仓库执行五端构建和 Forge 重混淆。依赖脚本读取本地成品并核对 SHA-256。

2. 在农厨目录中运行下面的命令。编译三个 1.x 版本的可选厨房接口仍需农夫乐事开发依赖，脚本会按文件号下载并校验。26.x 的编译和运行都不需要它。已有农夫乐事文件时可增加 `--farmer-dir /path/to/jars`。文件均放在 Git 忽略的 `.deps/`。构建时会对 Forge 发行包做开发映射，成品不内嵌任何模组。百科接口默认取相邻 WikiEra 仓库，也可指定 `-Pwikiera_common_jar=/path/to/common-4.0.0.jar` 或放入 `.deps/wikiera-common-4.0.0.jar`。

```bash
python3 tools/setup_dependencies.py --machinera ../Machinera
./gradlew spotlessApply
./gradlew check
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
python3 tools/test_packaged.py 1.20.1 --inspect
```

各端输出在 `src/<加载器>/<游戏版本>/build/libs/`。Forge 请使用经 `reobfJar` 处理的包。数据生成可单跑 `./gradlew generateCatalog :forge:1.20.1:generateResources`。需要重建音效或美术时，分别运行 `python3 tools/generate_sounds.py`（需带 libvorbis 的 FFmpeg，路径可用 `FFMPEG` 指定）和 `python3 tools/generate_assets.py`（需 Pillow）。酒瓶原图直接保存在游戏资源目录，生成器会保留它们。

## 启动和复验

```bash
./gradlew :forge:1.20.1:runClient
./gradlew :forge:1.20.1:runServer
./gradlew -Pcvera.qa=true :forge:1.20.1:runGameTestServer
./gradlew -Pcvera.qa=true :forge:1.19.2:runGameTestServer
./gradlew -Pcvera.qa=true :neoforge:1.21.1:runGameTestServer
python3 tools/test_machines.py --standalone
python3 tools/test_machines.py --standalone --client
python3 tools/test_machines.py
python3 tools/test_machines.py --client --mc 1.20.1 --language zh_cn
```

开发任务的前缀可换为表中对应平台和版本，例如 `:neoforge:26.2:runClient`。三个 1.x 开发环境默认启用厨房联动，追加 `-Pcvera.omit=farmersdelight` 即可不加载农夫乐事。用 `tools/test_machines.py --standalone` 在全新临时目录复验五端基础玩法。带测试钩子的构建禁止打包。选装组合、成品专服与界面复验见[测试方法](docs/testing.md)。

## 许可

[源代码](LICENSE)使用 LGPL-3.0-only。[原创美术和音效](LICENSE-ASSETS)使用 CC BY-SA 4.0。详见[署名表](assets/SOURCES.md)和[项目声明](NOTICE.md)。
