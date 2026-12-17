# 构建与游戏测试

先按[构建说明](../README.md)准备精确匹配的依赖。所有涉及世界的测试都应使用临时目录或存档副本。不要将开发测试模组放入玩家的整合包。

## 数据与跨端构建

```bash
./gradlew spotlessCheck check build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
python3 tools/test_packaged.py 1.19.2 --inspect
python3 tools/test_packaged.py 1.20.1 --inspect
python3 tools/test_packaged.py 1.21.1 --inspect
python3 tools/test_packaged.py 26.1.2 --inspect
python3 tools/test_packaged.py 26.2 --inspect
```

`check` 会校验公共层导入、素材来源、配方、菜单布局和能量收支，并执行 JUnit 测试。成品检查核对 JAR 内的元数据、Java 版本、装配配方、化学反应池和服务声明，也检查是否混入了测试代码。

## 游戏内验证

```bash
./gradlew -Pcvera.qa=true :forge:1.19.2:runGameTestServer :forge:1.20.1:runGameTestServer :neoforge:1.21.1:runGameTestServer
python3 tools/test_machines.py --standalone
python3 tools/test_machines.py --standalone --client
python3 tools/test_viewers.py 1.20.1 both --standalone --wikiera
python3 tools/test_matrix.py --jobs 3
python3 tools/test_viewers.py 1.20.1 both --wikiera --transfer
python3 tools/test_viewers.py 26.1.2 both --wikiera --transfer
python3 tools/test_viewers.py 26.2 both --wikiera --transfer
```

`--standalone` 在不安装农夫乐事的全新目录中运行，默认测试五端。用 `--mc 26.2` 可单独选端。服务端逐一加工 49 种食品流体，核对 27 种罐头、21 个酒品等级、机器装配配方和存档读回。26.x 还会校验物品与流体的事务回滚。客户端进入临时世界，核对目录同步、榨汁机液量和背包，再把截图及日志保存到 `build/evidence/standalone/`。26.2 仅在测试目录中关闭加载警告弹窗。脚本遇到错误日志或缺少测试标记时会失败。

三个 1.x 版本默认带农夫乐事的 GameTest 覆盖机器、作物、灌装与饮用、管道、供电和附属接口。独立脚本使用 Gradle 离线模式。运行 [36 组安装组合](../src/test/fixtures/installations.csv)前，先备好相邻环保纪元仓库的三端 4.0.0 构建。联动、探针和卸载复验详见[联动说明](optional.md)。

配方查看器脚本分别启动 JEI 与 EMI。加 `--wikiera` 前准备好对应平台的百科纪元构建。1.x 的 JEI 测试使用 MezzConfig 0.7.3，26.1.2 使用 0.7.1，可传 `--mezz-config /path/to/file.jar` 或放入 `.deps/mezz_config-DbkwO49N.jar`。26.2 使用 JEI 内置的 MezzConfig。脚本用数据包暂时关闭葡萄样本，核对配方减少两条及恢复，再点击加号核对转移前后的玩家背包和真实机器槽位。文件版本见[联动说明](optional.md)。

## 包装食品

运行 `python3 tools/test_optional.py 26.2 ecolera --standalone` 可在临时世界逐个检查有机发酵机的输入、返壳、堵塞保护和产气量。换成其他四个游戏版本也可运行。需要相邻环保纪元仓库中对应版本的 4.0.0 构建。

在 Forge 1.20.1 或 NeoForge 1.21.1 上，可在独立 GameTest 中用 AppleSkin 的查询接口逐项检查营养值。例如用下列命令运行 NeoForge 1.21.1，把路径替换为本机的 AppleSkin 文件。测试专用依赖不会写入发行包。

```bash
./gradlew --offline -Pcvera.qa=true -Pcvera.omit=farmersdelight \
  -Pcvera.appleskin=/path/to/appleskin-neoforge-mc1.21-3.0.9.jar \
  :neoforge:1.21.1:runGameTestServer
```

## 成品专服

把加载器目录、测试环境已接受的 EULA 文件和对应 Java 路径替换为本机路径。Forge 使用 Java 17，NeoForge 1.21.1 使用 Java 21，26.x 使用 Java 25。以下示例适合 macOS 与 Linux。

```bash
python3 tools/test_packaged.py 1.20.1 --loader /path/to/server --eula /path/to/server/eula.txt --java /path/to/java17/bin/java --processes
```

脚本会在 `build/evidence/packaged/` 下新建世界，只监听本机回环地址。脚本加载农厨与配套机电成品，执行两次重载，用控制台准备输入并复核游戏刻推进后的库存、液体与电量。三个 1.x 版本默认加载农夫乐事，检查 13 项。其中两组厨锅分别按格配料和按预设连续制作番茄酱，检查碗、缓存、成品及底座耗电。追加 `--omit farmersdelight` 或运行 26.x 时检查 9 项基础加工。将 `--processes` 改为 `--omit mhera` 可核对机电纪元缺失时的加载器提示。

## 双语界面

```bash
python3 tools/test_machines.py --client --language zh_cn
python3 tools/test_machines.py --client --language en_us
python3 tools/gallery.py
```

这组完整厨房用例在三个 1.x 版本上运行，每种语言、每端各保存创造栏和 14 台机器的截图。完成后在浏览器打开本地 `build/evidence/index.html`。截图、日志、构建产物和测试世界均不随源代码分发。

## Wikiera 物品词条

`python3 tools/test_wiki.py --mc 26.2` 会在没有农夫乐事的临时世界逐项核对 124 件可见物品的词条和正文链接，打开 8 个代表页面并截图，包括精馏机和蒸馏机。乙醇单元和乙醇桶归入机电纪元的乙醇词条。26.1.2 同样适用，三个 1.x 版本可用 `--standalone` 选择这套测试。

`python3 tools/wiki_book.py` 从中英文物品名、配方参数、食品效果和[独立正文](../tools/wiki_articles.py)更新百科资源与署名表。完整素材生成也会执行同一套词条生成逻辑。`python3 tools/check_assets.py` 检查每个物品模型是否有中英文独立词条、链接是否有效、实际资源与生成结果是否一致。

本地测试需要对应版本的 Wikiera 4.0.0。默认读取相邻 WikiEra 仓库的构建，也可以用 `--wikiera` 指定同一游戏版本的 JAR。添加 `--full` 前准备好对应版本的森罗厨房和森罗酒馆依赖。

```bash
python3 tools/test_wiki.py --mc 1.19.2 --language zh_cn
python3 tools/test_wiki.py --mc 1.20.1 --language zh_cn --full
python3 tools/test_wiki.py --mc 1.21.1 --language en_us --full
```

客户端会在一次性世界中检查创造栏物品的独立入口、正文语言和关联词条，随后打开代表性页面并将截图和日志保存到 `build/evidence/wiki/`。基础组合预期有 187 个物品与机器入口，森罗双开为 267 个。另有一篇不占用物品绑定的种植入门。
