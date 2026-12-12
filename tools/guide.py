"""Wiki and advancement text for base gameplay. External registry names are never guessed."""

MILESTONES = [
    (
        "root",
        "grape_seeds",
        "第一畦",
        "First planting",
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
        "三轮窖藏",
        "Reserve vintage",
        "取得一瓶窖藏红葡萄酒",
        "Bottle a third-round red wine.",
    ),
    (
        "ethanol",
        "ethanol_cell",
        "一单元的收成",
        "Fuel from the harvest",
        "收集一整单元乙醇，供半流质发电机使用",
        "Collect a full ethanol cell for the semifluid generator.",
    ),
]
ENGLISH = {
    "organic_chamber": "Keep one dirt block and one plain sample. Every 300 ticks, 250 mB of water yields one copy. A full booster dose adds two copies at triple power.",
    "soil_enricher": "Use dirt with bone meal or rotten flesh. A 100 mB dose of fertilizer slurry doubles the yield to two blocks of rich soil.",
    "kitchen_base": "Powers a single appliance directly above it. Insert batteries and upgrades here. Removing the base pauses processing.",
    "electric_pot": "Place two tomatoes in separate slots. One bowl serves one portion of tomato sauce. Without a bowl, the sauce stays in the pot.",
    "electric_board": "Load a matching tool and one ingredient. The tool loses durability only when the cut finishes. Cutting rice panicles also yields straw.",
    "electric_skillet": "Uses campfire recipes. A 600-tick recipe cooks in 120 ticks. Smoking recipes do not apply.",
    "can_shaper": "Forms one reusable empty can from a tin or iron casing. Use the empty can in a canner with one eligible food.",
    "juicer": "Press two grapes into 250 mB of juice. Some dry ingredients require water. Keep room for returned bowls and sticks.",
    "food_processor": "Use purée mode for plant ingredients or cooked meat. In milling mode, grind wheat or sorghum into flour.",
    "porridge_cooker": "Cook two portions of the same grain in 500 mB of water. Draw a 250 mB serving from the output face with a bowl.",
    "barrel": "Seal four grapes with 1,000 mB of water. Wait one to three rounds. Drawing any wine fixes the grade of the rest.",
    "iron_barrel": "Seals up to four identical batches at once. Each round takes 4,500 ticks. Empty the last batch before refilling.",
    "distiller": "Distill 1,000 mB of mash or red wine into 500 mB of spirits at the same grade.",
    "rectifier": "Refine 250 mB of finished wine into ethanol. Each 1,000 mB cell generates 24,000 EU before processing costs.",
}
NEXT = {
    "organic_chamber": "juicer",
    "soil_enricher": "organic_chamber",
    "kitchen_base": "electric_pot",
    "electric_pot": "kitchen_base",
    "electric_board": "kitchen_base",
    "electric_skillet": "kitchen_base",
    "can_shaper": "mhera:solid_canner",
    "juicer": "mhera:canner",
    "food_processor": "mhera:chemical_reaction_pool",
    "porridge_cooker": "meal_flask",
    "barrel": "distiller",
    "iron_barrel": "barrel",
    "distiller": "rectifier",
    "rectifier": "mhera:semifluid_generator",
}


def generate(save, rows, loc, zh, en):
    for key, cn, us in [
        ("seal", "酒桶密封", "Barrel seals"),
        ("simmer", "锅中冒泡", "Pot bubbles"),
        ("chop", "砧板切菜", "Knife chops"),
        ("press", "机械压合", "Press closes"),
        ("harvest", "采摘果实", "Fruit picked"),
    ]:
        loc("subtitles.cvera." + key, cn, us)
    for key, _, cn, us, desc, english in MILESTONES:
        loc("advancements.cvera." + key, cn, us)
        loc("advancements.cvera." + key + ".desc", desc, english)
    loc("gui.cvera.machine.current_grade", "当前品质 %s 级", "Current grade %s")
    loc(
        "gui.cvera.machine.quarantined",
        "缺少依赖，物料已封存",
        "Missing dependency, contents isolated",
    )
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

    def wiki(key, value):
        save("era_wiki/" + key, value)

    wiki(
        "book",
        dict(
            id="cvera",
            required_mod="cvera",
            order=60,
            icon="cvera:grape",
            accent_color="#7CB060",
            title=dict(zh_cn="农厨纪元", en_us="Cultivera"),
            subtitle=dict(zh_cn="作物、厨房与酒窖", en_us="Field crops, kitchens and cellars"),
            landing_entry="cvera:field",
        ),
    )
    wiki(
        "categories/production",
        dict(
            id="production",
            parent="",
            order=10,
            icon="cvera:organic_chamber",
            title=dict(zh_cn="种植与加工", en_us="Growing and processing"),
        ),
    )
    for lang in ["en_us", "zh_cn"]:
        cn = lang == "zh_cn"

        def text(first, second):
            return first if cn else second

        def page(key, order, icon, title, summary, detail, bindings=None, craft=True):
            blocks = [dict(type="paragraph", text=detail)]
            if craft:
                blocks.append(dict(type="recipe", item=icon, title=text("合成", "Crafting")))
            wiki(
                "entries/" + lang + "/" + key,
                dict(
                    id=key,
                    category="production",
                    order=order,
                    title=title,
                    summary=summary,
                    icon=icon,
                    item_bindings=bindings or [icon],
                    sections=[
                        dict(id="overview", title=text("使用方法", "Operation"), blocks=blocks)
                    ],
                ),
            )

        page(
            "field",
            1,
            "cvera:grape_seeds",
            text("从第一株葡萄开始", "Your first vineyard"),
            text(
                "在森林找野葡萄，或向学徒农民购买种子。",
                "Find wild grapes in forests or buy seeds from an apprentice farmer.",
            ),
            text(
                "在耕地或沃土耕地上种植。葡萄和啤酒花长到第 3 期后，旁边需有木栅栏，或上方要有绳索。成熟时右击采摘，挖根才返种。玉米和高粱需要两格空间。把两串葡萄送进§<link;cvera:juicer#overview;榨汁机>，也可以留一串放入§<link;cvera:organic_chamber#overview;有机培育仓>。",
                "Plant on normal or rich farmland. Grapes and hops need a wooden fence beside them or rope above after stage three. Pick ripe vines to keep growing. Corn and sorghum need two blocks of space. Press two grapes in a §<link;cvera:juicer#overview;juicer> or keep a sample in an §<link;cvera:organic_chamber#overview;organic chamber>.",
            ),
            [
                f"cvera:{p}"
                for p in sorted({row[k] for row in rows("crops") for k in ["seed", "produce"]})
            ],
        )
        page(
            "meal_flask",
            2,
            "cvera:meal_flask",
            text("餐瓶", "Meal Flask"),
            text("容量 8,000 mB，只装一种食品流体。", "Holds 8,000 mB of one edible liquid."),
            text(
                "在§<link;mhera:canner#overview;装罐机>的灌装模式中加入果汁、酱或粥。饱食度低于 20 时长按使用，按两个缺口中较大的用量补满。液量不足不扣。安装 Curios 后可在头饰功能槽自动进食，潜行使用可关闭。",
                "Fill with juice, purée or porridge in a §<link;mhera:canner#overview;canner>. Hold to refill both hunger and saturation when hunger is below 20. An insufficient dose stays in the flask. With Curios, equip it in the head slot and sneak-use to toggle automatic feeding.",
            ),
        )
        page(
            "empty_can",
            3,
            "cvera:empty_can",
            text("可回收罐头", "Reusable cans"),
            text(
                "每罐封装一份原料，吃完回收空罐。",
                "One ingredient per can. Eating returns the shell.",
            ),
            text(
                "在§<link;cvera:can_shaper#overview;罐头塑形机>压出空罐，搭配一根金胡萝卜送入§<link;mhera:solid_canner#overview;固体装罐机>。饱食度已满也能吃，增加的饱和度可供自然恢复消耗。",
                "Form a shell in the §<link;cvera:can_shaper#overview;can shaper>. Use it with a golden carrot in a §<link;mhera:solid_canner#overview;solid canner>. You can eat a can at full hunger to replenish saturation for natural regeneration.",
            ),
            craft=False,
        )
        for i, m in enumerate(rows("machines")):
            k = m["id"]
            tier = m["tier"]
            watts = {"LV": 32, "MV": 128, "HV": 512, "底座": 32, "无": 0}[tier]
            name = text(m["zh"], en["block.cvera." + k])
            summary = text(m["description"], ENGLISH[k])
            detail = summary + " "
            if watts:
                if tier == "底座":
                    detail += text(
                        "电力和升级由下方的底座提供。",
                        "The base below supplies power and upgrades. ",
                    )
                detail += text(f"耐压 {watts} EU/包。", f"Voltage limit {watts} EU per packet. ")
                if m["eu_per_tick"] != "0":
                    cost = m["eu_per_tick"]
                    detail += text(f"基础功耗 {cost} EU/t。", f"Base draw {cost} EU/t. ")
                detail += text(
                    "支持§<link;mhera:overclocker_upgrade#overview;超频升级>、高压、储能、红石反转，以及普通和高级物品抽入与弹出。",
                    "Accepts §<link;mhera:overclocker_upgrade#overview;overclockers>, transformer, energy storage, redstone inverter, standard and advanced item pulling and ejector upgrades. ",
                )
                if m["has_tank"] == "1":
                    detail += text(
                        "另支持与液槽方向相符的流体抽入或弹出升级。",
                        "Fluid pulling and ejector upgrades follow the tank directions. ",
                    )
            else:
                detail += text("无需供电，不安装升级。", "No power or upgrades. ")
            nxt = NEXT[k]
            if ":" not in nxt:
                nxt = "cvera:" + nxt
            detail += (
                text("关联设备 ", "Related equipment ")
                + "§<link;"
                + nxt
                + "#overview;§<item;"
                + nxt
                + ">>"
            )
            target = {
                "mhera:chemical_reaction_pool": ("化学反应池", "Chemical Reaction Pool"),
                "mhera:solid_canner": ("固体装罐机", "Solid Canner"),
                "mhera:canner": ("装罐机", "Canner"),
                "mhera:semifluid_generator": ("半流质发电机", "Semifluid Generator"),
            }
            linkname = (
                text(*target[nxt])
                if nxt in target
                else (zh if cn else en).get(
                    "block." + nxt.replace(":", "."), text("餐瓶", "Meal Flask")
                )
            )
            detail = detail.replace("§<item;" + nxt + ">", linkname)
            page(k, i + 10, "cvera:" + k, name, summary, detail)
