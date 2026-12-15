# 附属与数据包

## 4.x 供电与存档

机器档案用 `fe_per_tick` 表示基础功耗，样本用 `fe_per_tick_per_copy` 表示每多培育一份的功耗。两者均按 FE/t 计。单次消耗为功耗乘实际工作刻数。旧档案中的 EU 数值乘 4 后写入对应字段，移除旧键。样本数量、时长、流体量保持原值。

`MachineProcess.Spec` 的 `supply` 取值为 `DIRECT`（设备自己用电）、`BASE`（厨房供电底座）、`APPLIANCE`（从下方底座取电）和 `PASSIVE`（无电）。只有前两类暴露外部 FE 输入，且底座顶面不接线。

同端 3.9.9 副本迁移时，方块实体的 `cvera` 和携带机器的 `cvera_machine` 使用相同映射。版本 1 的 `energy` 为双精度 EU，版本 2 改为长整型 `fe`。`draw` 和 `reserve` 从整型改为长整型，`signature.power` 仍用整型。这四项分别乘 4，保留未满 1 FE 的账目。保留 `paid`、`ticks`、`signature.ticks`、物料和酒品品质。未转换的旧记录保持隔离。

依赖农夫乐事的档案在 `requires` 中声明 `farmersdelight`。同时使用不同模组的原料时应逐一列出。化学反应池配方在 `required_mods` 中声明依赖。仅为玉米粥和高粱粥附加的舒适效果在农夫乐事缺席时跳过，两种粥仍可制作。

## 调整一条配方

服务器从 `data/<命名空间>/cvera_profiles/<类别>/*.json` 加载档案。按档案里的 `id` 覆盖同名内置条目。下面的例子保留原版苹果物品和苹果样本，单独关闭苹果的罐头、果汁和果酱。在数据包中保存为 `data/example/cvera_profiles/food/apple.json`，随后执行 `/reload`。

```json
{
  "schema": 1,
  "id": "cvera:food/minecraft/apple",
  "enabled": false
}
```

撤回这个文件并重载，内置条目会重新生效。需要只关一道工序时，从构建生成的 `cvera/catalog.json` 中取对应的完整档案，去掉目标工序后覆盖。物品和流体注册在游戏启动时冻结，新增 ID 需要由附属自身完成注册并重启两端。

[字段规范](../src/datagen/profile.schema.json)和[九种示例](../src/test/fixtures/addon/)分别覆盖作物、培育样本、食品、酒品、增效液、粥、蒸馏、包装和通用加工。示例中的 `orchard` 为假想附属，默认安装不会注册梨子等示例内容。提供状态效果或酒品增益时还要在代码里登记可信处理器。

## 标签与数量

- 机器通用加工的 `inputs`、粥的 `grain` 和酿造的 `ingredients` 支持 `{"tag":"example:grains/millet","count":2}`。物品输入也可使用 `item`，同一输入不能同时指定两种匹配方式。一次用料必须从同一来源取足。
- 需要扩展基础机器的等价材料时，向 `cvera:can_casings`、`cvera:soil_nutrients`、`cvera:milling/wheat` 和 `cvera:milling/sorghum` 添加已核算过的原料。Forge 的物品标签文件在 `tags/items`，NeoForge 1.21.1 和 26.x 在 `tags/item`。选装物品引用应允许缺失。
- 模板复制的功耗、原料的罐头身份、食用效果、成品流体和酒品品质使用精确 ID。原料有附加成分、品质或储液时须供专用适配器校验。不要把所有种子、蔬菜或葡萄都加到同一复制名单。
- 饱和度使用十分之一点。食用流体每份为 250 mB。机器配方记录整批数量。瓶、流体和空容器的映射必须能唯一确定结果。两种酒馆浆果汁只作为外来流体接收，不生成空输入配方。

## 包装食品与联动

瓶装果汁、酱料、碗装粥、罐头和番茄面都登记了原版食物属性。每份的饥饿值和饱和度来自启动目录，罐头在饱食时也能吃。酒只提供增益，随身餐瓶按需消耗储液，两者不作为整份食物发酵。

用 `Catalogs.server().serving(成品ID)` 查询当前每瓶或每碗的营养，用 `cans()` 查询罐头。Forge 和 NeoForge 1.21.1 可用 `stack.getFoodProperties(null)` 获取重载后的数值。直接读取 `FOOD` 组件的模组只能看到物品栈上的值。26.x 进食按当前档案结算，重载不会改写现有物品栈的默认组件。

有机发酵机按饥饿值计算沼气，返还一个玻璃瓶、碗或空罐。食用联动罐头时，原料附带的碗或木棍仍会交给玩家。附属的成品可加入物品标签 `mhera:exclude_from_food_canning`，防止通用锡罐配方吞掉包装。明确登记的配方仍然有效。

战利品条件 `cvera:active_can` 的 `item` 字段填罐头成品 ID，生成战利品时检查当前目录。数据包与其他附属的装瓶映射冲突时，服务器保留上一份目录和对应的装罐配方。

## Java 扩展

在附属 JAR 的 `META-INF/services/com.cultivera.cvera.api.CultiveraExtensionProvider` 中逐行列出实现类。入口类须公开且具有无参构造器。下面展示如何注册一个供食品档案引用的效果。

```java
package org.example.orchard;

import com.cultivera.cvera.api.CultiveraExtensionProvider;
import com.cultivera.cvera.api.RegistrationContext;

public final class OrchardExtension implements CultiveraExtensionProvider {
    @Override public String ownerId() { return "orchard:food"; }

    @Override public void register(RegistrationContext context) {
        context.effect("orchard:pear_swiftness",
            (eater, portions) -> eater.status("minecraft:speed", 600, 0));
    }
}
```

注册回调在模组构造阶段同步运行。此时可以调用 `context.environment()` 检查游戏端和可选版本。只能在当前回调线程提交定义，不能提前解引用尚未绑定的物品。公共 API 采用 Java 17，入口见 [api](../src/common/src/main/java/com/cultivera/cvera/api/)。

| 阶段 | 可调用的接口 |
| --- | --- |
| 构造与注册 | `context.profile(json)`、`context.crop`、`context.effect`、`context.kitchen`、`context.container`、`context.machine` |
| 物品和流体冻结后 | `Catalogs.registry()` 返回只读查询。标签在服务器完成绑定后参与配方选择 |
| 游戏线程 | 用 `Catalogs.server()` 或 `Catalogs.client()` 分别取得逻辑端的不可变目录。单次结算使用同一份目录 |
| 重载与断开 | `Catalogs.watch((side, snapshot) -> ...)` 返回可关闭的订阅，在对应的游戏线程通知。断开只重置相应逻辑端。进程共享的机电表通过 `Catalogs.active()` 优先读取集成服务器 |

例如，`Catalogs.server().liquid("juice", "cvera:grape")` 返回葡萄的榨汁工序，`Catalogs.server().candidates(recipeId, ingredient)` 返回标签成员或受限替代品。查询 `cans()` 用成品 ID，查询 `foods()` 和 `samples()` 用原料 ID。附属想实现带组件的容器或厨具适配，可参考 [容器桥](../src/minecraft/shared/src/main/java/com/cultivera/cvera/integration/machinera/ContainerTransfers.java)、[测试提供者](../src/qa/shared/src/main/java/com/cultivera/cvera/qa/WorkshopExtension.java)和[厨具适配器](../src/minecraft/shared/src/main/java/com/cultivera/cvera/kitchen/ItemStackKitchenAdapter.java)。接入现有实体机器的专用工序时调用 [MachineRecipes.contribute](../src/minecraft/shared/src/main/java/com/cultivera/cvera/machine/MachineRecipes.java)，按实际机器声明槽组、进出料判断和提交回调。

## 厨锅预设与缓存供料

农夫乐事的厨锅配方由服务端配方管理器提供。使用原有配方类型的数据包随重载更新，无需另列菜品 ID。预设仅改变输入匹配和盛餐时机，成品、组件、余物和时长仍由配方计算。

- 通过 `context.kitchen(id, adapter)` 注册 [ItemStackKitchenAdapter](../src/minecraft/shared/src/main/java/com/cultivera/cvera/kitchen/ItemStackKitchenAdapter.java) 时，可实现 `preset()` 返回 [MachinePreset](../src/minecraft/shared/src/main/java/com/cultivera/cvera/machine/MachinePreset.java)。每份食材声明一个 `Part(示例栈, 匹配条件)`，相同食材可重复声明。结果栈的数量是每批份数，餐具栈表示每份消耗一个，直接出锅用 `ItemStack.EMPTY`。已有适配器默认只参与自由烹饪。
- 通过 `MachineRecipes.contribute` 增加机器工序时，可实现 `presets(ServerLevel)`，返回本命名空间内的配方 ID 与预设。支持预设的布局声明 `presets` 区域。注册、撤销或数据包重载后，旧菜单会失效，重新打开即可读取新列表。
- 匹配器可检查标签和组件。解析器按声明顺序收到每份一个的食材副本，未使用的格子为空。工序按逻辑位置各扣一个，主机负责合并同一缓存格的消耗。出锅前会再次校验配方、餐具和输出空间。请保持预览餐具与 `dish` 或 `serve` 的实际要求一致，避免在匹配时扣料或掷随机数。
- 自动化程序可在服务端校验配置权限后调用 `MachineNode.selectPreset(id)`，用 `presetId()` 查询，传空字符串恢复自由烹饪。进行中的批次和未盛出的食物会阻止切换。示例见[附属厨锅配方](../src/qa/shared/src/main/java/com/cultivera/cvera/qa/WorkshopExtension.java)和[动态注册与撤销](../src/qa/shared/src/main/java/com/cultivera/cvera/machine/KitchenChecks.java)。

## 冲突与同步

默认值、Java 提供者、服务器数据包依次生效。重复的同层档案 ID、没有输入或输出的加工、无效数量、冲突包装、循环蒸馏和未授权处理器都会导致对应候选失败。依赖不在场的档案会跳过。机器候选优先精确输入，再按优先级降序和 ID 排列。标签为空的附属默认配方不启用。数据包引用空标签时保留上一份有效目录。

单条档案上限 16 KiB，最多 2,048 条。预设菜单增加了同步字段，客户端与服务端须一起更新到协议版本 5。必需通道名称包括有独立注册项的可选分支和注册摘要。首次加入下发有效目录，后续只发变动档案和当前引用的标签成员。单帧上限 768 KiB。客户端核对会话、代数、档案格式和注册项。数据文件与网络消息均不能指令加载任意 Java 类。

## 修改内置内容

游戏的基础配方与物品参数在 [catalog](../src/datagen/catalog/)，装配符号、效果、液槽和菜单布局在 [src/datagen](../src/datagen/)。食品的罐头准入由 `canning` 控制，`has_effect` 与效果表逐一核对。新增酒方需要检查精馏产能与培育成本。运行 `./gradlew checkCatalog` 可核对这些约束。

内置扩展档案放在 `src/datagen/parts/<模块>/*.json`。同目录的 `services.json` 按接口全名映射到实现类列表。由 [生成器](../tools/generate_catalog.py) 和 Gradle 统一合并，开发态的测试提供者只在 `-Pcvera.qa=true` 时并入。重复资源根下的同名服务文件可能被加载器遮蔽。
