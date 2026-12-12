# 农厨纪元 · Cultivera

农厨纪元（`cvera`）把田间作物、自动厨房和酒窖接到机电纪元的电网与管道。当前工程版本为 **3.1.0**。五种作物、十四台机器和配套容器支持从田间采收到装瓶、装罐和酿造的自动化。

## 安装与兼容

客户端与服务端都需要农厨纪元、配套机电纪元和农夫乐事原作。每端只放一份对应的机电纪元。普通 3.1.0 旧包缺少定量装瓶接口，农厨在启动时会提示更换。配套文件的 SHA-256 见[依赖锁](gradle/dependencies.properties)。

| 目标端 | Java | 加载器 | 农夫乐事原作 |
| --- | --- | --- | --- |
| Forge 1.19.2 | 17 | 43.5.0 | [1.2.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/5051241) |
| Forge 1.20.1 | 17 | 47.4.28 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765179) |
| NeoForge 1.21.1 | 21 | 21.1.265 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765184) |

NeoForge 26.1.2 和 26.2 保留平台契约和版本参数，等待农夫乐事原作者提供适配版本。工程不生成这两个版本的游戏包。

**更改联动模组前先备份并清点。** 卸载森罗厨房或酒馆会使普通箱子里的对应独立物品面临永久丢失风险。只换箱子无法规避。详见[联动说明与存档清点步骤](docs/optional.md)。

## 从种植到加工

- 从野株或学徒农民处取种。葡萄和啤酒花长到第 3 期后需要相邻木栅栏或上方绳索，玉米和高粱要留上部空间。亚麻可手剥纤维，带刀上砧板可多得一份。
- 有机培育仓保留泥土与样本。以葡萄为例，每 300 刻消耗 250 mB 水，耗电 4,800 EU，净增一串。另加 100 mB 肥浆时净增三串，耗电 14,400 EU，仍然扣水。
- 两串葡萄榨出 250 mB 果汁。用机电的流体装罐机或装罐机的灌装模式装进玻璃瓶，喝完返瓶。餐瓶能装 8,000 mB 同一种食品流体。饱食度已满或余量不够补满两项时，餐瓶不会扣液。
- 罐头塑形机把一个锡质或铁质外壳压成一个可回收空罐。用一个农厨空罐封装一根金胡萝卜，吃完退空罐。用六个机电空锡罐仍能做六个满锡罐。
- 在供电底座正上方放电厨锅、切割板或电煎锅。做番茄酱时两个原料格各放番茄，另放一只碗。未放碗时酱留在锅里。底座提供电池槽、升级槽和下方自动化接口。
- 四串葡萄与 1,000 mB 水可酿一桶红葡萄酒。木桶每轮 6,000 刻，铁皮桶每轮 4,500 刻，最多三轮。品质延长增益时间，不增加酒量和发电收益。

[附属开发与数据包](docs/catalog.md) · [可选联动和存档安全](docs/optional.md) · [测试方法](docs/testing.md)

## 工程构建

使用仓库内的 Gradle 9.2.1 包装器、ModDevGradle 2.0.148、JDK 17 和 21、Python 3.9 以上。Gradle 本身推荐在 JDK 21 上运行。公共逻辑使用 Java 17，不依赖游戏或加载器。首次运行需下载构建依赖。美术和音频已随源码登记，常规构建无需重新生成。

1. 机电纪元使用基线 `b555c3e73eec5724c13d79a45e0241fe126e16e6` 和[独立补丁](docs/patches/Machinera-b555c3e7-cultivera.patch)。补丁提供装瓶、排空和原料栈校验接口，并修复 Forge 1.20.1 的 WTHIT 入口。完整构建还需要 JDK 25 和[百科纪元](https://github.com/spectrum527/Wikiera)的 `common-3.1.0.jar`。以下命令从农厨目录开始，在相邻的全新机电副本中应用一次补丁。

```bash
git clone https://github.com/spectrum527/Machinera.git ../Machinera-cvera
git -C ../Machinera-cvera checkout --detach b555c3e73eec5724c13d79a45e0241fe126e16e6
patch_file="$PWD/docs/patches/Machinera-b555c3e7-cultivera.patch"
git -C ../Machinera-cvera apply --check "$patch_file"
git -C ../Machinera-cvera apply "$patch_file"
(cd ../Machinera-cvera && ./gradlew -Pwikiera_common_jar=/path/to/common-3.1.0.jar check build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar)
```

2. 在农厨目录中运行下面的命令。脚本从机电构建输出取三份配套发行包，按文件号下载农夫乐事原作并校验。已有农夫乐事文件时可增加 `--farmer-dir /path/to/jars`。文件均放在 Git 忽略的 `.deps/`。构建时会对 Forge 发行包做开发映射，成品不内嵌任何模组。百科接口默认取相邻 WikiEra 仓库，也可指定 `-Pwikiera_common_jar=/path/to/common-3.1.0.jar` 或放入 `.deps/wikiera-common-3.1.0.jar`。

```bash
python3 tools/setup_dependencies.py --machinera ../Machinera-cvera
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
python3 tools/test_machines.py
python3 tools/test_machines.py --client --mc 1.20.1 --language zh_cn
```

客户端和专服的任务前缀同样可换为 `:forge:1.19.2` 或 `:neoforge:1.21.1`。开发世界在对应项目的 `build/run`，GameTest 世界在 `build/game-tests/run`。只在隔离的测试目录运行游戏用例。带测试钩子的构建禁止打包。基础组合默认不装选装模组。选装组合、成品专服与界面复验见[测试方法](docs/testing.md)。

## 许可

[源代码](LICENSE)使用 LGPL-3.0-only。[原创美术和音效](LICENSE-ASSETS)使用 CC BY-SA 4.0。详见[署名表](assets/SOURCES.md)和[项目声明](NOTICE.md)。
