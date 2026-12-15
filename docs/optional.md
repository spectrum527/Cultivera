# 可选联动和卸载前清点

## 农夫乐事

基础安装只需要农厨纪元和配套机电纪元。1.19.2、1.20.1 和 1.21.1 可同时在客户端与服务端添加农夫乐事。请在更改模组组合后重启游戏和服务器。仅重载数据包无法增加新的物品、流体注册项。

没有农夫乐事时，等价材料标签允许缺少绳索与沃土。料理机使用剪刀，电粥锅使用炼药锅。育肥机、底座和三台厨具保留已有方块的注册名，不再提供装配配方和创造栏入口。需要农夫乐事食材的罐头、果汁、酱料、大米粥和米酒不进入可用目录。茶香米酒还需要森罗厨房。

## 卸载前先处理独立物品

在已有存档中卸载农夫乐事，加载器可能报告缺失映射。请先在副本里清点农夫乐事的方块、物品和相应农厨成品，特别留意大米粥、清米酒和茶香米酒。后者按森罗厨房归类。

**在 Forge 1.20.1 和 NeoForge 1.21.1 的存档副本中，移除森罗厨房或酒馆后，原版木桶里的 3 个对应罐头都消失了。装回后数量仍为 0。** 玩家背包、外部箱子和管道中的物品也可能受加载器缺失映射处理影响。保留完整备份，在相关模组仍在时先消耗、排空或迁出这些物品。换到另一个普通箱子无法避免丢失。

1. 停服或退出世界，保留未改动的原始存档和当时的模组清单。用副本做清点和后续恢复演练。
2. 在仓库根目录运行下面的命令。第一个参数是包含 `level.dat` 的存档副本，第二个是存档目录外尚不存在的 CSV 文件。脚本只读世界，使用 Python 3.9 以上版本的标准库。

```bash
python3 tools/export_optional.py /path/to/world-copy /path/to/optional-items.csv
```

3. 先按 `module` 筛选要卸载的模组，查看 `kind` 为 `item` 或 `mB` 的库存，再检查 `reference`。按 `file`、`position` 和 `field` 定位容器或玩家数据。标记为 `recipe snapshot` 的存档字段只表示配方指纹，不能作为第二份原料计数。`chunk palette` 表示某个区块出现过该类方块。
4. 停止自动物流，清空带品质和独立 ID 的选装物品，处理管道、待领取的餐具和正在酿造的批次。再次清点并在另一份副本中测试卸载。如果发现丢失或错配，恢复整份备份。不要以新存档覆盖原始副本。

工具扫描 `level.dat` 中的单人玩家、`playerdata`、各维度的区块与实体区域，以及 `data` 目录中的常规 NBT 文件。它识别农夫乐事、森罗厨房、酒馆、对应农厨成品和培养液的明确 ID。压缩仅支持常见的 GZip、Zlib 和未压缩区块，异常文件会报告路径并令命令失败。其他模组自定义二进制、私有储存或按数字编码的物品需要另外核对。CSV 含存档相对路径、玩家文件名和坐标，应放在本地妥善保管。

## 自有机器和餐瓶

机器在解码前检查原始物品、流体、组件和在制酒的等级。发现缺失项会原样封存整个机器，停止加工和自动输入输出。恢复对应版本并重新打开副本后再核对。餐瓶保留原始流体和数量，当前目录找不到这种食物时不能自动进食或手动饮用。

两个支持森罗模块的平台均用独立 GameTest 世界验证过移除与恢复。每个模块各有 2 件原料、333 mB 果汁、1,000 mB 正在升品的酒和 777 mB 餐瓶。缺少依赖时机器进入隔离状态，装回后原量可读。续作 5,995 刻后，第一轮已多运行 5 刻的酒批进入第二轮，体积仍是 1,000 mB。原版木桶独立罐头的丢失另行记录，不能据此承诺无损卸载。

## 测试组合

| 游戏端 | 森罗厨房 | 森罗酒馆 | Curios | 环保纪元 |
| --- | --- | --- | --- | --- |
| Forge 1.19.2 | 关闭 | 关闭 | 5.1.6.4 | 4.0.0 |
| Forge 1.20.1 | 1.7.0 | 1.2.0 | 5.14.1 | 4.0.0 |
| NeoForge 1.21.1 | 1.7.0 | 1.2.0 | 9.6.0、9.6.1 | 4.0.0 |
| NeoForge 26.1.2 | 关闭 | 关闭 | 15.0.0 | 4.0.0 |
| NeoForge 26.2 | 关闭 | 关闭 | 16.0.0 | 4.0.0 |

餐瓶支持表中各版 Curios 的同系列补丁更新。把餐瓶放在“首饰”（`head`）功能槽后，每 10 刻按槽位顺序选第一只开启自动进食且液量足够的餐瓶。手持餐瓶时潜行右键切换自动进食。外观槽只显示餐瓶，隐藏功能槽的外观也不影响进食。

在 1.20.1 和 1.21.1 上，森罗厨房 1.7.x 和森罗酒馆 1.2.x 可分别启用。只接受匹配加载器和游戏版本的正式补丁版本。联机时两端仍应安装相同版本。缺硫磺效果只影响茶叶蛋酱。装有环保纪元时，培养液可进入增效槽，肥浆始终可用。Jade、WTHIT 和 TOP 只追加加工状态、进度和品质，电量和流体由机电纪元提供。WTHIT 还需要对应端的 Bad Packets。

## 配方查看器与探针

| 游戏版本 | Jade | The One Probe | WTHIT | Bad Packets |
| --- | --- | --- | --- | --- |
| 1.19.2 | 8.9.2 | 6.2.2 | 5.36.2 | 0.2.3 |
| 1.20.1 | 11.13.3 | 10.0.6 | 8.22.0 | 0.4.3 |
| 1.21.1 | 15.10.6 | 12.0.9 | 12.10.3 | 0.8.2 |
| 26.1.2 | 26.1.12 | 14.0.1 | 19.0.1 | 0.12.2 |
| 26.2 | 26.2.10 | 15.0.2 | 20.0.1 | 0.12.2 |

JEI 和 EMI 可查询原料、产物、液量、时间和耗电。打开对应机器的菜单后，用配方页的加号转移固体原料。液体仍由容器或管道供给。锁定槽位、手持物品或机器模式不匹配时，配方查看器不会搬动物品。服务器重载数据包后，配方和百科纪元的用途查询一同更新。

26.1.2 使用 [JEI 29.54.0.123](https://modrinth.com/mod/jei/version/dptdI3yM) 和 [MezzConfig 0.7.1](https://modrinth.com/mod/7tEfOcA7/version/DbkwO49N)。26.2 的 [JEI 30.48.0.244](https://modrinth.com/mod/jei/version/lU7Sz0zI) 已内含 MezzConfig。EMI 在两个新版本上分别使用 [Port Forward 26.1.2](https://modrinth.com/mod/TfSvU3a3/version/N2tHzL14) 和 [Port Forward 26.2](https://modrinth.com/mod/TfSvU3a3/version/jlaivqox)。各版本的文件编号和校验值见[配方查看器](../gradle/viewers.gradle)、[探针](../gradle/probes.gradle)和 [Curios](../gradle/curios.gradle) 的依赖表。

## 独立复跑

依赖配置完成后，用下列命令分别检查纯前置客户端、两种森罗模块、Curios、培养液、探针和副本迁移。可选文件放在忽略目录 `.deps`。脚本验证已锁定的文件哈希，环保纪元使用相邻仓库的对应 4.0.0 构建。Gradle 使用离线模式，需要提前取得构建依赖。启动日志和独立游戏目录位于 `build/optional-qa`。迁移测试会创建新世界和四份副本，不读取玩家存档。

```bash
python3 -B tools/optional_dependencies.py 26.1.2 26.2
python3 -B tools/test_optional.py 26.1.2 curios jade top ecolera
python3 -B tools/test_optional.py 26.2 curios wthit ecolera
python3 -B tools/test_optional.py 26.2 curios jade --client
python3 -B tools/test_optional.py 1.21.1 curios --standalone --client
python3 -B tools/test_optional.py 1.20.1 curios top --client --standalone
python3 -B tools/test_optional.py 1.20.1 --client
python3 -B tools/test_optional.py 1.20.1 cookery
python3 -B tools/test_optional.py 1.20.1 tavern
python3 -B tools/test_optional.py 1.20.1 cookery tavern curios ecolera
python3 -B tools/test_optional.py 1.20.1 jade top
python3 -B tools/test_optional.py 1.20.1 wthit
python3 -B tools/test_migration.py 1.20.1
python3 -B tools/test_migration.py 1.21.1
```

三个 1.x 版本默认以完整厨房环境运行，客户端用例启动到标题界面。追加 `--standalone` 或选择 26.x 时，客户端进入没有农夫乐事的临时世界。启用 Curios 后会验证自动进食，未选探针时还会检查佩戴模型的注册并保存第三人称截图 `screenshots/meal_flask.png`。选择探针后会瞄准装有标准红葡萄酒的酒桶，保存 `screenshots/probe.png`。分别运行 `jade`、`top`、`wthit` 可独立核对各自的悬浮提示。服务端用例检查实际注册、加工进度、功能槽及物料读写。
