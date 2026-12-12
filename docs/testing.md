# 构建与游戏测试

先按[构建说明](../README.md)准备精确匹配的依赖。所有涉及世界的测试都应使用临时目录或存档副本。不要将开发测试模组放入玩家的整合包。

## 数据与跨端构建

```bash
./gradlew spotlessCheck check build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
python3 tools/test_packaged.py 1.19.2 --inspect
python3 tools/test_packaged.py 1.20.1 --inspect
python3 tools/test_packaged.py 1.21.1 --inspect
```

`check` 会校验公共层导入、素材来源、配方、菜单布局和能量收支，并执行 JUnit 测试。成品检查核对 JAR 内的元数据、Java 版本、装配配方、化学反应池和服务声明，也检查是否混入了测试代码。

## 游戏内验证

```bash
./gradlew -Pcvera.qa=true :forge:1.19.2:runGameTestServer :forge:1.20.1:runGameTestServer :neoforge:1.21.1:runGameTestServer
python3 tools/test_matrix.py --jobs 3
python3 tools/test_viewers.py 1.20.1 both --wikiera --transfer
```

GameTest 覆盖机器、作物、灌装与饮用、管道、供电和附属接口。独立脚本使用 Gradle 离线模式。运行 [36 组安装组合](../src/test/fixtures/installations.csv)前，先备好相邻环保纪元仓库的三端 3.1.0 构建。联动、探针和卸载复验详见[联动说明](optional.md)。

配方查看器脚本分别启动 JEI 与 EMI。需要对应平台的百科纪元构建以及 [MezzConfig 0.7.3](../gradle/viewers.gradle) 等配套依赖。检查数据包重载前后的配方数量、用途查询和实际物品转移。

## 成品专服

把加载器目录、测试环境已接受的 EULA 文件和对应 Java 路径替换为本机路径。Forge 使用 Java 17，NeoForge 使用 Java 21。以下示例适合 macOS 与 Linux。

```bash
python3 tools/test_packaged.py 1.20.1 --loader /path/to/server --eula /path/to/server/eula.txt --java /path/to/java17/bin/java --processes
```

脚本会在 `build/evidence/packaged/` 下新建世界，只监听本机回环地址。它将成品与两个前置放入临时目录，执行两次重载，用控制台准备输入并复核游戏刻推进后的库存、液体与电量。将 `--processes` 改为 `--omit mhera` 或 `--omit farmersdelight` 可检查缺少前置时的错误提示。

## 双语界面

```bash
python3 tools/test_machines.py --client --language zh_cn
python3 tools/test_machines.py --client --language en_us
python3 tools/gallery.py
```

每种语言、每端各保存创造栏和 14 台机器的截图。完成后在浏览器打开本地 `build/evidence/index.html`。截图、日志、构建产物和测试世界均不随源代码分发。
