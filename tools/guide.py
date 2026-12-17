"""Wiki and advancement text for base gameplay. External registry names are never guessed."""

MILESTONES = [
    (
        "root",
        "grape_seeds",
        "农厨纪元",
        "Cultivera",
        "从野株或学徒农民处取得任意一种种子",
        "Collect seeds from a wild plant or an apprentice farmer.",
    ),
    ("soil", "farmersdelight:rich_soil", "沃土", "Rich soil", "获得一块沃土", "Obtain rich soil."),
    (
        "kitchen",
        "electric_pot",
        "接上电厨锅",
        "Electric cooking",
        "备好厨房机器供电底座和全自动电厨锅",
        "Collect an electric pot and its powered base.",
    ),
    (
        "first_meal",
        "farmersdelight:tomato_sauce",
        "开饭了",
        "Dinner is served",
        "取出全自动电厨锅做好的番茄酱",
        "Collect tomato sauce from an electric pot.",
    ),
    (
        "can",
        "can/minecraft/golden_carrot",
        "留着空罐",
        "Keep the can",
        "用农厨空罐封装一根金胡萝卜",
        "Can a golden carrot in a reusable can.",
    ),
    ("flask", "meal_flask", "随身一餐", "A meal to go", "制作一只餐瓶", "Craft a meal flask."),
    (
        "cellar",
        "bottle/wine/red_wine/reserve",
        "三轮成典藏",
        "Reserve vintage",
        "取得一瓶典藏品质的红葡萄酒",
        "Bottle a Reserve Red Wine.",
    ),
    (
        "ethanol",
        "mhera:ethanol_cell",
        "一单元的收成",
        "Fuel from the harvest",
        "收集一整单元乙醇，供半流质发电机使用",
        "Collect a full ethanol cell for the semifluid generator.",
    ),
]


def generate(save, rows, loc, zh, en):
    for key, cn, us in [
        ("harvest", "采摘果实", "Fruit picked"),
        ("seal", "木酒桶密封", "Barrel seals"),
        ("seal_iron", "铁皮酒桶密封", "Iron barrel latches"),
        ("unseal", "酒桶开阀", "Barrel valve opens"),
        ("chop", "砧板切菜", "Cutting board chops"),
        ("press", "塑形机压制", "Can shaper stamps"),
        ("simmer", "锅中沸煮", "Pot simmers"),
        ("machine.cultivate", "培育仓运转", "Organic chamber hums"),
        ("machine.churn", "育肥机搅拌", "Soil enricher churns"),
        ("machine.simmer", "锅中沸煮", "Pot simmers"),
        ("machine.sizzle", "煎锅滋响", "Skillet sizzles"),
        ("machine.chop", "砧板切菜", "Cutting board chops"),
        ("machine.press", "塑形机压制", "Can shaper stamps"),
        ("machine.juice", "榨汁机运转", "Juicer extracts"),
        ("machine.blend", "料理机搅打", "Food processor blends"),
        ("machine.distill", "蒸馏机沸腾", "Distiller percolates"),
        ("machine.rectify", "精馏塔运转", "Rectifier hums"),
    ]:
        loc("subtitles.cvera." + key, cn, us)
    for key, _, cn, us, desc, english in MILESTONES:
        loc("advancements.cvera." + key, cn, us)
        loc("advancements.cvera." + key + ".desc", desc, english)
    loc("gui.cvera.machine.current_grade", "当前品质 %s", "Current grade %s")
    loc(
        "gui.cvera.machine.quarantined",
        "缺少依赖，物料已封存",
        "Missing dependency, contents isolated",
    )
    loc("tag.item.mhera.exclude_from_food_canning", "不可重复装罐的食品", "Foods Excluded from Tin Canning")
    for key, value in {
        "can_casings": "可压罐的金属外壳",
        "soil_nutrients": "育肥机有机料",
        "milling.sorghum": "可磨粉的高粱",
        "milling.wheat": "可磨粉的小麦",
        "linen_fibers": "亚麻纤维",
        "field_harvest": "田间作物",
        "seeds": "农厨种子",
        "assembly.iron_casing": "铁质外壳",
        "assembly.tin_casing": "锡质外壳",
        "assembly.glass": "无色玻璃",
        "assembly.circuit": "电路板",
        "assembly.advanced_circuit": "高级电路板",
        "assembly.coil": "线圈",
        "assembly.copper_cable": "铜质导线",
        "assembly.small_bronze_fluid_pipe": "小型青铜流体管道",
        "assembly.electric_motor": "电动马达",
        "assembly.linen_strap": "亚麻带",
        "assembly.iron_plate": "铁板",
        "assembly.housing": "基础机械外壳",
        "assembly.advanced_housing": "高级机械外壳",
    }.items():
        loc("tag.item.cvera." + key, value, key.split(".")[-1].replace("_", " ").title())
    for typ in rows("crops"):
        for ns in ("forge", "c"):
            loc("tag.item." + ns + ".crops." + typ["id"], typ["zh"], typ["id"].title())
            loc(
                "tag.item." + ns + ".seeds." + typ["id"],
                typ["seed_zh"],
                typ["seed"].replace("_", " ").title(),
            )
    loc("config.jade.plugin_cvera.process", "加工状态与酒品", "Processing Status and Wine Quality")
    loc("config.waila.plugin_cvera", "农厨纪元", "Cultivera")
    loc("viewer.cvera.retained", "样本和泥土保留", "Sample and dirt are retained")
    loc("viewer.cvera.manual_fluid", "液体由管道或容器供应", "Supply liquids by pipe or container")
    loc("viewer.cvera.milling", "干磨模式", "Milling mode")
    loc("tooltip.cvera.recovery", "饱食度 +%s　饱和度 +%s", "Hunger +%s   Saturation +%s")
    loc(
        "tooltip.cvera.harm",
        "小心，食用后会受伤或产生负面效果",
        "Warning, may cause injury or negative effects",
    )
    loc(
        "tooltip.cvera.wine",
        "%s，持续 %s 秒，覆盖其他酒的增益",
        "%s for %s s, replaces other wine effects",
    )
    loc("tooltip.cvera.teleport", "食用后会随机传送", "Teleports you on consumption")
    loc("tooltip.cvera.drink", "瓶装量 250 mB", "250 mB per bottle")
    loc(
        "tooltip.cvera.flask_toggle",
        "潜行使用切换自动进食",
        "Sneak and use to toggle automatic feeding",
    )
    loc("tooltip.cvera.flask_inactive", "饱食度已满时停止进食", "Feeding stops at full hunger")

    from wiki_book import generate as write_book

    write_book(lambda key, value: save("era_wiki/" + key, value), zh, en)
