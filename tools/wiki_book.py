"""Generate item-bound Wikiera articles from the live catalog and localized item names."""

import json
import re
from collections import defaultdict

from catalog_data import SOURCE, GRADES, read, food_products, wine_grades, unique
from wiki_articles import ARTICLES, MACHINES

ASSETS = SOURCE.parents[1] / "assets/cvera"
LANGS = ("zh_cn", "en_us")
CATEGORIES = {
    "production": ("种植与收获", "Growing and harvesting", "grape_seeds"),
    "machines": ("机器与厨具", "Machines and appliances", "organic_chamber"),
    "materials": ("材料与容器", "Materials and containers", "meal_flask"),
    "kitchen": ("面点与备料", "Ingredients and meals", "roasted_corn"),
    "cans": ("罐头", "Canned food", "can/minecraft/golden_carrot"),
    "juice": ("果蔬汁", "Juices", "bottle/juice/cvera/grape"),
    "sauce": ("酱料", "Purées", "bottle/sauce/minecraft/apple"),
    "porridge": ("粥", "Porridge", "bowl/corn_porridge"),
    "wine": ("酿造酒与烈酒", "Wines and spirits", "bottle/wine/red_wine/young"),
}
MATERIALS = {"empty_can", "flax_fiber", "linen_strap", "meal_flask", "ethanol_cell", "ethanol_bucket"}
CRAFT = {"grape_seeds", "corn_kernels", "flax_fiber", "linen_strap", "meal_flask"}
MACHINERA = {
    "solid_canner": ("固体装罐机", "Solid Canner"),
    "canner": ("流体/固体装罐机", "Canning Machine"),
    "fluid_bottler": ("流体装罐机", "Fluid Bottler"),
    "chemical_reaction_pool": ("化学反应池", "Chemical Reaction Pool"),
    "semifluid_generator": ("半流质发电机", "Semifluid Generator"),
    "fluid_cell": ("通用流体单元", "Universal Fluid Cell"),
    "fertilizer_slurry": ("肥浆", "Fertilizer Slurry"),
    "overclocker_upgrade": ("超频升级", "Overclocker"),
    "transformer_upgrade": ("高压升级", "Transformer"),
    "energy_storage_upgrade": ("储能升级", "Energy Storage"),
    "redstone_inverter_upgrade": ("红石信号反转升级", "Redstone Inverter"),
    "pulling_upgrade": ("抽入升级", "Pulling"),
    "advanced_pulling_upgrade": ("高级抽入升级", "Advanced Pulling"),
    "ejector_upgrade": ("弹出升级", "Ejector"),
    "advanced_ejector_upgrade": ("高级弹出升级", "Advanced Ejector"),
    "fluid_pulling_upgrade": ("流体抽入升级", "Fluid Pulling"),
    "fluid_ejector_upgrade": ("流体弹出升级", "Fluid Ejector"),
}
MODULES = {
    "farmersdelight": ("农夫乐事", "Farmer’s Delight"),
    "kaleidoscope_tavern": ("森罗酒馆", "Kaleidoscope Tavern"),
    "kaleidoscope_cookery": ("森罗厨房", "Kaleidoscope Cookery"),
}
EFFECTS = {
    "minecraft:regeneration": ("生命恢复", "Regeneration"),
    "minecraft:absorption": ("伤害吸收", "Absorption"),
    "minecraft:resistance": ("抗性提升", "Resistance"),
    "minecraft:fire_resistance": ("抗火", "Fire Resistance"),
    "minecraft:night_vision": ("夜视", "Night Vision"),
    "minecraft:poison": ("中毒", "Poison"),
    "minecraft:hunger": ("饥饿", "Hunger"),
    "farmersdelight:nourishment": ("滋养", "Nourishment"),
    "farmersdelight:comfort": ("舒适", "Comfort"),
    "kaleidoscope_cookery:sulfur": ("硫磺", "Sulfur"),
}
BUFFS = {
    "wheat_beer": ("攻击速度 +10%", "+10% attack speed"),
    "red_wine": ("攻击伤害 +1", "+1 attack damage"),
    "dry_cider": ("攻击速度和移动速度各 +6%", "+6% attack speed and movement speed"),
    "berry_wine": ("移动速度 +10%", "+10% movement speed"),
    "rice_wine": (
        "攻击伤害 +1，击退抗性 +0.05",
        "+1 attack damage and +0.05 knockback resistance",
    ),
    "sorghum_spirit": ("攻击伤害 +2", "+2 attack damage"),
    "corn_whiskey": ("攻击速度 +15%", "+15% attack speed"),
    "brandy": ("攻击伤害 +1，攻击速度 +10%", "+1 attack damage and +10% attack speed"),
    "tea_rice_wine": (
        "攻击速度 +8%，击退抗性 +0.05",
        "+8% attack speed and +0.05 knockback resistance",
    ),
    "ice_wine": (
        "攻击伤害 +1，移动速度 +8%",
        "+1 attack damage and +8% movement speed",
    ),
}
# English ingredient names for vanilla descriptions whose IDs do not match their item names.
NAMES = {
    "minecraft:cooked_beef": "Steak",
    "minecraft:melon_slice": "Melon Slice",
    "farmersdelight:wheat_dough": "Wheat Dough",
    "farmersdelight:cooked_chicken_cuts": "Cooked Chicken Cuts",
    "farmersdelight:cooked_mutton_chops": "Cooked Mutton Chops",
    "kaleidoscope_cookery:sticky_rice_cake": "Sticky Rice Cake",
    "kaleidoscope_cookery:tea_egg": "Tea Egg",
}
INGREDIENTS = {
    "minecraft:wheat": ("小麦", "Wheat"),
    "minecraft:sweet_berries": ("甜浆果", "Sweet Berries"),
    "minecraft:apple": ("苹果", "Apple"),
    "farmersdelight:rice": ("大米", "Rice"),
    "kaleidoscope_cookery:dried_tea_leaves": ("干茶叶", "Dried Tea Leaves"),
    "kaleidoscope_tavern:ice_grape": ("冰葡萄", "Ice Grape"),
}


def local(key):
    return key.removeprefix("cvera:")


def entry_id(key):
    return local(key).replace("/", "_")


def paragraph(text):
    return {"type": "paragraph", "text": text}


def section(key, title, *lines):
    return dict(id=key, title=title, blocks=[paragraph(line) for line in lines if line])


class Book:
    def __init__(self, language, strings, save):
        self.lang = language
        self.i = LANGS.index(language)
        self.strings = strings
        self.save = save
        self.pages = {}
        self.groups = defaultdict(int)
        self.conditional = []
        self.foods = unique(read("foods"))
        self.effects = json.loads((SOURCE / "effects.json").read_text(encoding="utf8"))
        self.machines = unique(read("machines"))
        self.layouts = json.loads((SOURCE / "layouts.json").read_text(encoding="utf8"))
        self.drinks = unique(read("drinks"))

    def t(self, cn, us):
        return (cn, us)[self.i]

    def name(self, key):
        if key.startswith("mhera:"):
            return MACHINERA[key.split(":")[1]][self.i]
        key = local(key)
        prefix = "block" if key in self.machines else "item"
        return self.strings[prefix + ".cvera." + key.replace("/", ".")]

    def link(self, key):
        anchor = key if key.startswith("mhera:") else "cvera:" + entry_id(key)
        return f"§<link;{anchor}#overview;{self.name(key)}>"

    def links(self, text):
        return re.sub(r"\{([a-z0-9_:/]+)\}", lambda m: self.link(m[1]), text)

    def join(self, elements):
        return self.t("、", ", ").join(elements)

    def page(
        self, key, category, summary, sections, tags=(), craft=False, optional=False
    ):
        key = local(key)
        intro = key == "field"
        icon = "cvera:" + ("grape_seeds" if intro else key)
        title = (
            self.t("从第一株葡萄开始", "Your first vineyard")
            if intro
            else self.name(key)
        )
        identifier = entry_id(key)
        if identifier in self.pages:
            raise ValueError("Duplicate wiki article " + identifier)
        self.groups[category] += 1
        if craft:
            sections.append(
                dict(
                    id="crafting",
                    title=self.t("合成", "Crafting"),
                    blocks=[dict(type="recipe", item=icon, title=title)],
                )
            )
        data = dict(
            id=identifier,
            category=category,
            order=100 * list(CATEGORIES).index(category) + self.groups[category],
            title=title,
            summary=summary,
            icon=icon,
            tags=list(dict.fromkeys([CATEGORIES[category][self.i], *tags])),
            item_bindings=[] if intro else [icon],
            sections=sections,
        )
        self.pages[identifier] = data
        folder = "entries"
        if optional:
            self.conditional.append(icon)
            folder = "conditional"
        self.save(f"{folder}/{self.lang}/{identifier}", data)

    def basics(self):
        crops = {c[k] for c in read("crops") for k in ("seed", "produce")}
        for key, versions in ARTICLES.items():
            summary, *lines = versions[self.i]
            category = (
                "production"
                if key in crops or key == "field"
                else "materials"
                if key in MATERIALS
                else "kitchen"
            )
            heading = {
                "production": ("种植与收获", "Growing and harvesting"),
                "materials": ("获取与使用", "Obtaining and using"),
                "kitchen": ("制作方法", "Preparation"),
            }[category]
            blocks = [section("overview", heading[self.i], *map(self.links, lines))]
            self.page(key, category, summary, blocks, craft=key in CRAFT)

    def equipment(self):
        for key, row in self.machines.items():
            summary, *lines = MACHINES[key][self.i]
            blocks = [
                section(
                    "overview", self.t("使用方法", "Operation"), *map(self.links, lines)
                )
            ]
            tier = row["tier"]
            if tier == "无":
                note = self.t(
                    "发酵无需供电。酒桶没有电池槽或升级槽。",
                    "Fermentation needs no EU. Barrels have no battery or upgrade slots.",
                )
                blocks.append(
                    section("power", self.t("供电与升级", "Power and upgrades"), note)
                )
            else:
                level = {"LV": 1, "MV": 2, "HV": 3, "底座": 1}[tier]
                max_eu = 32 * 4 ** (level - 1)
                supply = (
                    self.t("底座电压等级", "Base voltage tier ")
                    if tier == "底座"
                    else self.t("电压等级", "Voltage tier ")
                )
                limit = self.t(
                    f"{supply}{level}，最大电压{max_eu} EU/p。",
                    f"{supply}{level}, max voltage {max_eu} EU/p. ",
                )
                draw = int(row["eu_per_tick"])
                if key == "organic_chamber":
                    limit += self.t(
                        "功耗按样本和产量计算，普通葡萄为 16 EU/t，增效时为 48 EU/t。",
                        "Power scales with sample and yield. Grapes draw 16 EU/t or 48 EU/t with a booster.",
                    )
                elif draw:
                    limit += self.t(
                        f"基础功耗 {draw} EU/t。", f"Base draw is {draw} EU/t."
                    )
                else:
                    limit += self.t(
                        "用电量取决于上方厨具。",
                        "Power draw depends on the appliance above.",
                    )
                if tier == "底座":
                    upgrades = self.t(
                        "在下方的{kitchen_base}安装电池及升级，厨具本身不接电缆。",
                        "Install batteries and upgrades in the {kitchen_base} below. Connect the cable to that base.",
                    )
                    upgrades = self.links(upgrades)
                else:
                    ids = [
                        "overclocker",
                        "transformer",
                        "energy_storage",
                        "redstone_inverter",
                        "pulling",
                        "advanced_pulling",
                        "ejector",
                        "advanced_ejector",
                    ]
                    gauges = {g["role"] for g in self.layouts[key]["gauges"]}
                    if gauges & {"water", "booster", "base_wine", "finished_wine"}:
                        ids.append("fluid_pulling")
                    if gauges & {"juice", "sauce", "porridge", "spirit", "ethanol"}:
                        ids.append("fluid_ejector")
                    names = self.join(self.link("mhera:" + u + "_upgrade") for u in ids)
                    upgrades = self.t(
                        f"四个升级槽可安装{names}。",
                        f"The four upgrade slots accept {names}.",
                    )
                blocks.append(
                    section(
                        "power",
                        self.t("供电与升级", "Power and upgrades"),
                        limit.strip(),
                        upgrades,
                    )
                )
            self.page(key, "machines", summary, blocks, craft=True)

    def ingredient(self, source):
        if source.startswith("cvera:"):
            return self.link(source)
        if source in INGREDIENTS:
            return INGREDIENTS[source][self.i]
        row = self.foods[source]
        return self.t(
            row["zh"], NAMES.get(source, source.split(":")[1].replace("_", " ").title())
        )

    def effects_for(self, key):
        lines = []
        for e in self.effects.get(key, []):
            action = e.get("handler")
            if action == "cvera:extinguish":
                lines.append(
                    self.t(
                        "食用时会扑灭身上的火。", "Extinguishes you if you are on fire."
                    )
                )
            elif action == "cvera:chorus_teleport":
                lines.append(
                    self.t(
                        "食用后会尝试随机传送，与紫颂果共享 1 秒冷却。",
                        "Attempts a random teleport and shares a one-second cooldown with chorus fruit.",
                    )
                )
            elif action == "cvera:magic_damage":
                n = e["amount"]
                lines.append(
                    self.t(
                        f"食用时受到 {n} 点魔法伤害。",
                        f"Deals {n} magic damage when eaten.",
                    )
                )
            else:
                name = EFFECTS[e["effect"]][self.i]
                if e["amplifier"]:
                    name += " " + ("I", "II", "III", "IV")[e["amplifier"]]
                duration = e["ticks"] // 20
                chance = e["percent"]
                version = " / ".join(e.get("versions", []))
                prefix = (
                    self.t(f"在 {version} 中，", f"{version} · ") if version else ""
                )
                if chance < 100:
                    lines.append(
                        prefix
                        + self.t(
                            f"有 {chance}% 的概率获得{name}，持续 {duration} 秒。",
                            f"{chance}% chance of {name} for {duration} seconds.",
                        )
                    )
                else:
                    lines.append(
                        prefix
                        + self.t(
                            f"获得{name}，持续 {duration} 秒。",
                            f"Grants {name} for {duration} seconds.",
                        )
                    )
        return self.t("", " ").join(lines)

    def food_stats(self, hunger, sat):
        return self.t(
            f"恢复 {hunger} 点饱食度和 {float(sat):g} 点饱和度。",
            f"Restores {hunger} hunger and {float(sat):g} saturation.",
        )

    def related(self, source, current):
        if not source:
            return ""
        links = [self.link(k) for k in self.alternatives[source] if k != current]
        if not links:
            return ""
        others = self.join(links)
        return self.t(
            f"同一种原料还可制成{others}。",
            f"Other products from this ingredient include {others}.",
        )

    def supplier(self, key):
        return MODULES.get(key.split(":")[0], ("", ""))[self.i]

    def canned(self, row):
        source = row["source"]
        food = self.foods[source]
        original = self.ingredient(source)
        module = self.supplier(source)
        serving = self.food_stats(food["hunger"], float(food["saturation"]) or 0.6)
        prep = self.t(
            f"把 1 份{original}和 1 个{{empty_can}}放入{{mhera:solid_canner}}，也可用{{mhera:canner}}的固体装罐模式。",
            f"Combine 1 × {original} and 1 × {{empty_can}} in a {{mhera:solid_canner}} or select solid canning in a {{mhera:canner}}.",
        )
        returned = {
            "minecraft:bowl": ("和原来的碗", " and the original bowl"),
            "minecraft:stick": ("和原来的木棍", " and the original stick"),
            "": ("", ""),
        }[food["return_item"]][self.i]
        use = self.t(
            f"饱食度已满时仍能吃。吃完返还{{empty_can}}{returned}。",
            f"Can be eaten at full hunger. Returns the {{empty_can}}{returned}.",
        )
        effect = self.effects_for(source)
        self.page(
            row["id"],
            "cans",
            serving,
            [
                section(
                    "overview",
                    self.t("装罐", "Canning"),
                    self.links(prep),
                    self.related(source, row["id"]),
                ),
                section("food", self.t("食用", "Eating"), effect, self.links(use)),
            ],
            tags=filter(None, [self.ingredient_name(source), module]),
            optional=bool(module),
        )

    def ingredient_name(self, source):
        if source.startswith("cvera:"):
            return self.name(source)
        return self.ingredient(source)

    def liquid(self, row):
        source = row["source"]
        key = row["package"]
        kind = row["type"]
        stats = self.food_stats(row["hunger"], row["saturation"])
        module = self.supplier(source or row["id"])
        tags = [module]
        count = row["count"]
        amount = row["output_mb"]
        water = row["water"]
        side = ""
        machine = None
        if kind == "porridge":
            machine = "porridge_cooker"
            grain = self.ingredient(source)
            source_text = self.ingredient_name(source)
            summary = self.t("每碗 250 mB，", "A 250 mB bowl. ") + stats
            prep = self.t(
                f"在{{porridge_cooker}}中加入 {count} 份{grain}和 {water} mB 水，得到 {amount} mB 粥。用空碗右击出液面，每次盛出 250 mB。",
                f"Combine {count} × {grain} with {water} mB of water in the {{porridge_cooker}} for {amount} mB of porridge. Use an empty bowl on the outlet to draw 250 mB.",
            )
            if source == "farmersdelight:rice":
                side = self.t(
                    "也接受森罗厨房的大米。每锅需使用同一来源的两份大米。",
                    "Kaleidoscope Cookery rice also works. Both portions must come from the same source.",
                )
            use = self.t(
                "吃完返还空碗。也可以直接用粥液灌装{meal_flask}。",
                "Eating returns an empty bowl. You can also fill a {meal_flask} directly with porridge.",
            )
            effect = self.t(
                "装有农夫乐事时，", "With Farmer’s Delight, this also "
            ) + self.effects_for(row["id"]).replace("Grants", "grants")
            tags += [source_text, self.name("porridge_cooker")]
        else:
            summary = self.t(f"每瓶 250 mB，{stats}", "A 250 mB bottle. " + stats)
            if source:
                original = self.ingredient(source)
                machine = "juicer" if kind == "juice" else "food_processor"
                process = self.link(machine)
                action = (
                    self.t("榨汁", "Press")
                    if kind == "juice"
                    else self.t("打酱", "Purée")
                )
                extra = (
                    self.t(f"和 {water} mB 水", f" with {water} mB of water")
                    if water
                    else ""
                )
                prep = self.t(
                    f"在{process}中用 {count} 份{original}{extra}{action}，产出 {amount} mB，正好装一瓶。",
                    f"{action} {count} × {original}{extra} in the {process} to make {amount} mB, enough for one bottle.",
                )
                remainder = self.foods[source]["return_item"]
                if remainder:
                    shell = {
                        "minecraft:bowl": ("碗", "bowl"),
                        "minecraft:stick": ("木棍", "stick"),
                    }[remainder][self.i]
                    side = self.t(
                        f"加工时退回原料的{shell}，请留出余物槽。",
                        f"Leave room in the byproduct slot for the original {shell}.",
                    )
                tags += [self.ingredient_name(source), self.name(machine)]
            else:
                berry = "glow_berries" if "glow_berries" in key else "sweet_berries"
                fruit = (
                    self.t("发光浆果", "Glow Berry")
                    if berry == "glow_berries"
                    else self.t("甜浆果", "Sweet Berry")
                )
                prep = self.t(
                    f"从森罗酒馆引入{fruit}汁原液并送至灌装设备。用原版浆果榨出的{{bottle/juice/minecraft/{berry}}}是另一种产品，两种汁液须分开存放。",
                    f"Pipe {fruit} Juice from Kaleidoscope Tavern to the bottler. Keep it separate from {{bottle/juice/minecraft/{berry}}} pressed from vanilla berries.",
                )
                tags.append(fruit)
            use = self.t(
                "用{mhera:fluid_bottler}和玻璃瓶灌装。饮用后退回玻璃瓶。也可将原液装进{meal_flask}。",
                "Fill a glass bottle in a {mhera:fluid_bottler}. Drinking returns the glass bottle. You can also store the liquid in a {meal_flask}.",
            )
            effect = self.effects_for(source)
        extras = {
            "cvera:sauce/cvera/grape": (
                "用 250 mB 酱液和两份面团制作两个{grape_roll_dough}。",
                "Combine 250 mB with two wheat dough to make two portions of {grape_roll_dough}.",
            ),
            "cvera:sauce/minecraft/cooked_beef": (
                "250 mB 牛肉酱可制备两份{corn_beef_patty_mix}。",
                "Use 250 mB of purée in a batch of two {corn_beef_patty_mix}.",
            ),
            "cvera:juice/farmersdelight/tomato": (
                "250 mB 鲜汁可制备一份{tomato_noodle_mix}。",
                "Use 250 mB of juice for one {tomato_noodle_mix}.",
            ),
            "cvera:sauce/farmersdelight/tomato": (
                "将 250 mB 酱液和一只空碗送入{mhera:chemical_reaction_pool}，得到农夫乐事的番茄酱。",
                "Combine 250 mB with one empty bowl in the {mhera:chemical_reaction_pool} to make Farmer’s Delight tomato sauce.",
            ),
        }
        detail = extras.get(row["id"], ("", ""))[self.i]
        cost = ""
        if machine:
            spec = self.machines[machine]
            ticks = int(spec["ticks"])
            eu = ticks * int(spec["eu_per_tick"])
            cost = self.t(
                f"未安装升级时，每批加工 {ticks} 刻，耗电 {eu:,} EU。",
                f"Without upgrades, each batch takes {ticks} ticks and uses {eu:,} EU.",
            )
        blocks = [
            section(
                "overview",
                self.t("制作方法", "Preparation"),
                self.links(prep),
                side,
                cost,
            ),
            section("food", self.t("分装与食用", "Serving"), self.links(use), effect),
        ]
        alternatives = self.related(source, key) if kind != "porridge" else ""
        if detail or alternatives:
            blocks.append(
                section(
                    "uses",
                    self.t("相关加工", "Related recipes"),
                    self.links(detail),
                    alternatives,
                )
            )
        self.page(
            key, kind, summary, blocks, tags=filter(None, tags), optional=bool(module)
        )

    def wine(self, row):
        key = row["bottle"]
        drink_id, grade = key.split("/")[-2:]
        drink = self.drinks[drink_id]
        module = self.supplier(drink["requires"])
        route = drink["route"]
        n = next(i for i, g in enumerate(GRADES, 1) if g[0] == grade)
        grade_name = GRADES[n - 1][1 + self.i]
        seconds = row["buff_ticks"] // 20
        benefit = BUFFS[drink_id][self.i]
        ethanol = drink["ethanol_per_250"]
        summary = self.t(
            f"饮用后{benefit}，持续 {seconds} 秒。",
            f"Grants {benefit} for {seconds} seconds.",
        )
        input_row = self.drinks[route] if route not in ("ferment", "mash") else drink
        ingredients = [part.split("@") for part in input_row["ingredients"].split()]
        portions = self.join(
            f"{count} × {self.ingredient(raw)}" for raw, count in ingredients
        )
        wood = int(self.machines["barrel"]["ticks"]) * n
        iron = int(self.machines["iron_barrel"]["ticks"]) * n
        rounds = self.t(f"{n} 轮", f"{n} round" if n == 1 else f"{n} rounds")
        process = self.t(
            f"每批用 {portions} 和 1,000 mB 水。选择「{grade_name}」，发酵 {rounds}。{{barrel}}共需 {wood:,} 刻，{{iron_barrel}}共需 {iron:,} 刻。",
            f"Use {portions} and 1,000 mB of water per batch. Select {grade_name} and ferment for {rounds}. A {{barrel}} takes {wood:,} ticks and an {{iron_barrel}} takes {iron:,} ticks.",
        )
        if route == "ferment":
            output = self.t(
                "每批得到 1,000 mB 成酒，可装 4 瓶。",
                "One batch yields 1,000 mB, enough for four bottles.",
            )
            if drink_id == "red_wine":
                output += self.t(
                    f"也可将整批送入{{distiller}}制成 500 mB 同品质的{{bottle/wine/brandy/{grade}}}。",
                    f" Alternatively, use a {{distiller}} to make 500 mB of {{bottle/wine/brandy/{grade}}} from the whole batch.",
                )
        else:
            base = (
                self.t("酒醪", "mash")
                if route == "mash"
                else self.link("bottle/wine/" + route + "/" + grade)
            )
            output = self.t(
                f"将酿出的 1,000 mB {base}送入{{distiller}}，产出 500 mB 同品质成酒，够装两瓶。",
                f"Feed all 1,000 mB of {base} into the {{distiller}} to produce 500 mB of spirits of the same grade, enough for two bottles.",
            )
        if drink_id in ("tea_rice_wine", "rice_wine"):
            module = module or MODULES["farmersdelight"][self.i]
            output += self.t(
                "大米可用农夫乐事或森罗厨房的品种，同一批用同一种大米。",
                " Use a single kind of rice per batch, from Farmer’s Delight or Kaleidoscope Cookery.",
            )
        if drink_id == "red_wine":
            output += self.t(
                "森罗酒馆的普通葡萄也能用，同一批请勿混用两种葡萄。",
                " Regular grapes from Kaleidoscope Tavern also work. Use one variety per batch.",
            )
        serving = self.t(
            "用{mhera:fluid_bottler}每瓶灌装 250 mB，喝完退回玻璃瓶。所有酒品共享 5 秒冷却，后喝的酒会替换上一次的增益。",
            "The {mhera:fluid_bottler} fills 250 mB per bottle. Drinking returns the bottle. Alcoholic drinks share a 5-second cooldown. A new drink replaces the previous effect.",
        )
        recovery = self.t(
            f"每 250 mB 成酒在{{rectifier}}中产出 {ethanol} mB 乙醇。升品延长增益时间，不增加乙醇产量。",
            f"The {{rectifier}} yields {ethanol} mB of ethanol per 250 mB of this drink. Aging extends its effect without increasing ethanol yield.",
        )
        variants = self.join(
            self.link("bottle/wine/" + drink_id + "/" + g[0])
            for g in GRADES
            if g[0] != grade
        )
        related = self.t(
            f"同酒种的其他品质有{variants}。", f"Other grades include {variants}."
        )
        self.page(
            key,
            "wine",
            summary,
            [
                section(
                    "overview",
                    self.t("单批酿造", "One batch"),
                    self.links(process),
                    self.links(output),
                ),
                section(
                    "serving",
                    self.t("饮用与精馏", "Drinking and refining"),
                    self.links(serving),
                    self.links(recovery),
                    related,
                ),
            ],
            tags=filter(
                None,
                [
                    grade_name,
                    module,
                    *[self.ingredient_name(raw) for raw, _ in ingredients],
                ],
            ),
            optional=bool(module),
        )

    def build(self):
        self.basics()
        self.equipment()
        cans, liquids = food_products(self.foods.values())
        self.alternatives = defaultdict(list)
        for row in cans:
            self.alternatives[row["source"]].append(row["id"])
        for row in liquids:
            if row["source"] and row["type"] != "porridge":
                self.alternatives[row["source"]].append(row["package"])
        for row in cans:
            self.canned(row)
        for row in liquids:
            self.liquid(row)
        for row in wine_grades(self.drinks.values()):
            self.wine(row)


def generate(save, zh, en):
    save(
        "book",
        dict(
            id="cvera",
            required_mod="cvera",
            order=60,
            icon="cvera:grape",
            accent_color="#7CB060",
            title=dict(zh_cn="农厨纪元", en_us="Cultivera"),
            subtitle=dict(
                zh_cn="作物、厨房与酒窖", en_us="Field crops, kitchens and cellars"
            ),
            landing_entry="cvera:field",
        ),
    )
    for n, (key, (cn, us, icon)) in enumerate(CATEGORIES.items(), 1):
        save(
            "categories/" + key,
            dict(
                id=key,
                parent="",
                order=n * 10,
                icon="cvera:" + icon,
                title=dict(zh_cn=cn, en_us=us),
            ),
        )
    books = []
    for lang, strings in zip(LANGS, [zh, en]):
        book = Book(lang, strings, save)
        book.build()
        books.append(book)
    if (
        books[0].conditional != books[1].conditional
        or books[0].pages.keys() != books[1].pages.keys()
    ):
        raise ValueError("Missing wiki translation")
    save(
        "conditional/index",
        {key: entry_id(key) for key in sorted(books[0].conditional)},
    )
    return books


def documents():
    result = {}

    def add(path, data):
        result[path + ".json"] = json.dumps(data, indent=2, ensure_ascii=False) + "\n"

    generate(
        add,
        *(
            json.loads((ASSETS / "lang" / (lang + ".json")).read_text(encoding="utf8"))
            for lang in LANGS
        ),
    )
    return result


def validate_assets():
    wiki = ASSETS / "era_wiki"
    models = ASSETS / "models/item"
    items = {
        "cvera:" + p.relative_to(models).with_suffix("").as_posix()
        for p in models.rglob("*.json")
    }
    generated = documents()
    paths = {p.relative_to(wiki).as_posix() for p in wiki.rglob("*.json")}
    if paths != generated.keys():
        raise ValueError(
            f"Missing or retired Wikiera resources: {paths ^ generated.keys()}"
        )
    for path, value in generated.items():
        if (wiki / path).read_text(encoding="utf8") != value:
            raise ValueError(f"Stale article {path}. Run python3 tools/wiki_book.py")
    index = json.loads(generated["conditional/index.json"])
    for lang in LANGS:
        bindings = {}
        anchors = set()
        pages = {}
        for folder in ("entries", "conditional"):
            for path in (wiki / folder / lang).glob("*.json"):
                page = json.loads(generated[path.relative_to(wiki).as_posix()])
                key = page["id"]
                if (
                    key in pages
                    or key != path.stem
                    or page["category"] not in CATEGORIES
                ):
                    raise ValueError(f"Invalid or duplicate Wikiera page: {path}")
                pages[key] = page
                for part in page["sections"]:
                    anchors.add(key + "#" + part["id"])
                if key == "field" and not page["item_bindings"]:
                    continue
                item = page["icon"]
                if page["item_bindings"] != [item] or item in bindings:
                    raise ValueError(f"Non-unique Wikiera binding: {path}")
                if (folder == "conditional") != (index.get(item) == key):
                    raise ValueError(f"Wrong Wikiera provider for {item}")
                bindings[item] = key
        if bindings.keys() != items:
            raise ValueError(
                f"Missing or unknown {lang} bindings: {bindings.keys() ^ items}"
            )
        for key, page in pages.items():
            for anchor in re.findall(
                r"§<link;cvera:([^;]+);", json.dumps(page, ensure_ascii=False)
            ):
                if anchor not in anchors:
                    raise ValueError(f"Broken Wikiera link {key} -> {anchor}")
                if page["icon"] not in index and anchor.split("#")[0] in index.values():
                    raise ValueError(f"Base page {key} requires optional {anchor}")
    print(
        f"Checked {len(items)} item pages and the introduction in {len(LANGS)} languages."
    )


if __name__ == "__main__":
    wiki = ASSETS / "era_wiki"
    for name, value in documents().items():
        path = wiki / name
        path.parent.mkdir(exist_ok=True, parents=True)
        path.write_text(value, encoding="utf8")
    ledger = ASSETS.parent / "SOURCES.md"
    existing = ledger.read_text(encoding="utf8").splitlines()
    source = {s.split(" | ")[0][2:]: s for s in existing[2:]}
    for path in wiki.rglob("*.json"):
        name = path.relative_to(ASSETS.parent).as_posix()
        source.setdefault(
            name, "| " + name + " | new | Alex9125 / Era Ecosystem | CC BY-SA 4.0 |"
        )
    ledger.write_text(
        "\n".join(
            existing[:2]
            + [
                source[path.relative_to(ASSETS.parent).as_posix()]
                for path in sorted(ASSETS.rglob("*"))
                if path.is_file() and not path.name.startswith(".")
            ]
        )
        + "\n",
        encoding="utf8",
    )
