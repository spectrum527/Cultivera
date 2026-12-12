"""Author 16 px Cultivera sprites, block models and bilingual names from the game catalog."""

from catalog_data import food_products, read, wine_grades
import guide
import hashlib
import json
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageColor
from machine_lang import strings

root = Path(__file__).resolve().parents[1]
assets = root / "assets/cvera"
zh, en = strings("zh_cn"), strings("en_us")


def save(name, data):
    path = assets / (name + ".json")
    path.parent.mkdir(exist_ok=True, parents=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf8")


def loc(k, c, e):
    zh[k] = c
    en[k] = e


def label(k):
    return k.split("/")[-1].split(":")[-1].replace("_", " ").title()


def colour(c, n=0):
    rgb = ImageColor.getrgb(c) if isinstance(c, str) else c
    return tuple(max(0, min(255, int(x + n))) for x in rgb)


def start():
    return Image.new("RGBA", (16, 16))


def sprite(name, img):
    p = assets / "textures" / (name + ".png")
    p.parent.mkdir(exist_ok=True, parents=True)
    img.save(p)


def item(path, c, e, img=None):
    loc("item.cvera." + path.replace("/", "."), c, e)
    save(
        "models/item/" + path,
        {"parent": "minecraft:item/generated", "textures": {"layer0": "cvera:item/" + path}},
    )
    if img is not None:
        sprite("item/" + path, img)


def swatch(key):
    k = key.split("/")[-1].split(":")[-1]
    if "green_grape" in k:
        return "#89b844"
    for words, shade in [
        ("golden gold_grape honey", "#efb439"),
        ("ice_grape", "#6bc4ea"),
        ("grape wine beetroot chorus sorghum", "#974470"),
        ("flax", "#7799d0"),
        ("carrot pumpkin orange", "#e78528"),
        ("tomato red_chili apple sweet_berr beef watermelon melon_slice", "#cf493a"),
        ("berries glow_berr corn egg wheat", "#e7b64b"),
        ("potato dough bread baked toast cookie", "#bd7739"),
        ("leaf lettuce cabbage peas hops kelp green_chili", "#6da647"),
        ("rice flour onion sugar mushroom", "#dfcfb4"),
        ("mutton ham pork bacon salmon", "#ca7560"),
        ("cod fish chicken", "#ddac7b"),
        ("ethanol", "#42b6b7"),
    ]:
        if any(s in k for s in words.split()):
            return shade
    return ["#c26f40", "#b3725a", "#eac773", "#cb5342", "#988048"][sum(map(ord, k)) % 5]


def pixels(img, pattern, palette, x=0, y=0):
    for j, row in enumerate(pattern):
        for i, char in enumerate(row):
            if char in palette:
                img.putpixel((i + x, j + y), colour(palette[char]) + (255,))


def family(name):
    return {
        "农田": "#86bf65",
        "厨房": "#efaa55",
        "封装": "#acc3d6",
        "备餐": "#45c1b8",
        "酿造": "#bb7296",
    }[name]


dark = "#26313e"
edge = "#566673"
light = "#d8e5e5"
# Each front has a framed ten-pixel work area and a separate power lamp.
facades = {
    "organic_chamber": [
        "..~~~...",
        "~..~..~~",
        "~~~|~~~.",
        ".~~|~~..",
        "...|....",
        "..===...",
        "========",
    ],
    "soil_enricher": [
        "...~~...",
        "~~~|....",
        "..~|~~..",
        "..===...",
        "=======.",
        "=o===o==",
        "========",
    ],
    "kitchen_base": [
        "...++...",
        "..++....",
        ".+++....",
        "++++++++",
        "....++..",
        "...++...",
        "..++....",
    ],
    "electric_pot": [
        "...oo...",
        "..++++..",
        ".oooooo.",
        "o++++++o",
        ".o====o.",
        ".oooooo.",
        "..++++..",
    ],
    "electric_board": [
        "......oo",
        "....ooo.",
        "...oo...",
        "..oo....",
        ".o..~~~.",
        "========",
        "o......o",
    ],
    "electric_skillet": [
        ".++..++.",
        ".+....+.",
        "..====..",
        "o====ooo",
        ".ooooo..",
        "..+.+...",
        ".+++++..",
    ],
    "can_shaper": [
        "..oooo..",
        "..o++o..",
        ".oooooo.",
        "........",
        "..oooo..",
        "..o==o..",
        ".oooooo.",
    ],
    "juicer": [".oooooo.", "..o==o..", "...oo...", "...+....", "..+++...", "..+++...", "...+...."],
    "food_processor": [
        ".o.oo.o.",
        ".o.=..o.",
        "..oooo..",
        "..+==+..",
        ".++oo++.",
        ".o++++o.",
        ".oooooo.",
    ],
    "porridge_cooker": [
        ".+..+...",
        "..+..+..",
        "...+..+.",
        "..oooo..",
        ".oooooo.",
        "o++++++o",
        ".oooooo.",
    ],
    "barrel": ["...oo...", "..o==o..", "..oooo..", "...++...", "...+....", "...o....", "........"],
    "iron_barrel": [
        "..oooo..",
        ".o++++o.",
        ".o+oo+o.",
        ".o++++o.",
        "..oooo..",
        "...+....",
        "...o....",
    ],
    "distiller": [
        ".oo...o.",
        ".o.oooo.",
        "oo....o.",
        "oo....o.",
        "oo...+..",
        "oo..+++.",
        ".oooooo.",
    ],
    "rectifier": [
        "..o..o..",
        "..oooo..",
        "..o++o..",
        "..oooo..",
        "..o++o..",
        "..oooo..",
        ".++++++.",
    ],
}


def machine(path, group, active, side="front"):
    img = start()
    d = ImageDraw.Draw(img)
    wood = path.endswith("barrel")
    accent = family(group)
    outer, inner, high = (
        ("#553525", "#9c643b", "#d29a5d") if wood else ("#394551", "#82949f", "#c2d2d7")
    )
    d.rectangle((0, 0, 15, 15), outer)
    d.rectangle((1, 1, 14, 14), inner)
    d.line([(1, 14), (1, 1), (14, 1)], high)
    d.line([(2, 14), (14, 14), (14, 2)], colour(inner, -28))
    if wood:
        for x in (3, 6, 9, 12):
            d.line((x, 1, x, 14), colour(inner, -36))
            d.line((x + 1, 2, x + 1, 13), colour(inner, 15))
        for y in (2, 12):
            d.rectangle((0, y, 15, y + 1), edge if path == "iron_barrel" else outer)
            d.line((1, y, 14, y), high if path == "barrel" else light)
    if side == "top":
        d.rectangle((3, 3, 12, 12), outer)
        d.rectangle((4, 4, 11, 11), inner)
        if path in [
            "juicer",
            "food_processor",
            "organic_chamber",
            "soil_enricher",
            "electric_pot",
            "can_shaper",
            "porridge_cooker",
        ]:
            d.rectangle((5, 5, 10, 10), edge)
            d.rectangle((6, 6, 9, 9), dark)
            d.line((5, 11, 11, 11), high)
        elif path == "electric_board":
            d.rectangle((2, 3, 13, 12), "#d19857", outline="#795339")
            for y in (5, 8, 10):
                d.line((4, y, 11, y), "#b27a43")
        elif path == "electric_skillet":
            d.ellipse((2, 2, 13, 13), dark, outline=light)
            d.rectangle((12, 7, 15, 8), dark)
        else:
            d.ellipse((5, 5, 10, 10), outer, outline=high)
            d.rectangle((7, 7, 8, 8), accent)
    elif side == "side" and not wood:
        d.line((1, 3, 14, 3), accent)
        for y in (7, 9, 11):
            d.line((4, y, 11, y), outer)
            d.line((4, y + 1, 11, y + 1), high)
    elif side == "front":
        if not wood:
            d.rectangle((2, 2, 13, 11), edge)
            d.rectangle((3, 3, 12, 10), dark)
            d.line((2, 11, 13, 11), high)
            d.line((3, 13, 8, 13), outer)
            d.line((11, 13, 13, 13), "#72eb89" if active else "#4d575e")
        d.line((3, 2, 12, 2), accent)
        pixels(
            img,
            facades[path],
            {
                "~": "#87ce55",
                "|": "#56973f",
                "=": "#b76a3a" if group == "农田" else accent,
                "o": light,
                "+": "#fff498" if active else colour(accent, -33),
            },
            4,
            4,
        )
        if active:
            d.point((11, 3), "#fff9dd")
            d.point((4, 3), "#ffe481")
    for x, y in [(1, 1), (14, 1), (1, 14), (14, 14)]:
        d.point((x, y), outer)
    return img


loc("itemGroup.cvera", "农厨纪元", "Cultivera")
for m in read("machines"):
    p = m["id"]
    loc("block.cvera." + p, m["zh"], label(p))
    for face in ["side", "top"]:
        sprite("block/" + p + "_" + face, machine(p, m["group"], False, face))
    states = {}
    for active in (False, True):
        name = p + ("_active" if active else "")
        sprite("block/" + name, machine(p, m["group"], active))
        save(
            "models/block/" + name,
            {
                "parent": "minecraft:block/orientable",
                "textures": {
                    "front": "cvera:block/" + name,
                    "top": "cvera:block/" + p + "_top",
                    "side": "cvera:block/" + p + "_side",
                },
            },
        )
        for rot, face in enumerate(("north", "east", "south", "west")):
            states[f"facing={face},active={str(active).lower()}"] = {
                "model": "cvera:block/" + name,
                "y": 90 * rot,
            }
    save("blockstates/" + p, {"variants": states})
    save("models/item/" + p, {"parent": "cvera:block/" + p})


def packed(kind, source):
    im = start()
    d = ImageDraw.Draw(im)
    c = swatch(source)
    ink = colour(c, -92)
    if kind == "can":
        d.rectangle((3, 3, 12, 12), dark)
        d.rectangle((4, 2, 11, 13), dark)
        d.rectangle((4, 3, 11, 12), light)
        d.line((10, 3, 10, 12), "#8294a1")
        d.line((5, 3, 5, 12), "#f3faee")
        d.rectangle((4, 5, 11, 10), c)
        d.line((10, 5, 10, 10), colour(c, -45))
        d.line((4, 4, 11, 4), edge)
        d.line((4, 11, 11, 11), edge)
        if source == "empty_can":
            d.rectangle((4, 3, 11, 5), dark)
            d.rectangle((4, 6, 11, 10), "#a5bec8")
            d.line((5, 6, 5, 10), light)
        else:
            d.ellipse((5, 6, 9, 9), "#fff2c9")
            d.line((7, 6, 7, 8), ink)
            d.point((8, 7), ink)
    elif kind == "bowl":
        d.polygon(
            [(1, 7), (14, 7), (13, 11), (10, 13), (5, 13), (2, 11)], "#a05931", outline="#462335"
        )
        d.ellipse((1, 4, 14, 9), "#d69256", outline="#5b3928")
        d.ellipse((3, 5, 12, 8), colour(c, 45))
        for x in (5, 7, 9, 10):
            d.point((x, 6 + x % 3), colour(c, -25))
        d.line((4, 10, 6, 10), "#f2b063")
    else:
        neck = 4 if kind == "sauce" else 6
        d.rectangle((neck, 2, 15 - neck, 7), dark)
        d.rectangle((neck + 1, 3, 14 - neck, 7), light)
        d.rectangle((neck - 1, 1, 16 - neck, 3), dark)
        d.line((neck, 2, 15 - neck, 2), "#d18a4d")
        d.polygon(
            [(neck, 5), (15 - neck, 5), (12, 7), (12, 12), (10, 14), (5, 14), (3, 12), (3, 7)],
            "#bfd9dc",
            outline=dark,
        )
        d.rectangle((4, 7, 11, 12), c)
        d.line((5, 13, 10, 13), ink)
        d.line((11, 8, 11, 12), colour(c, -42))
        d.line((5, 6, 5, 9), "#effdf4")
        d.line((7, 9, 10, 9), "#f9edc4")
        d.line((7, 10, 10, 10), colour(c, -55))
        if kind == "sauce":
            d.line((4, 5, 11, 5), c)
    # The centre label is a tiny pictogram, with an independent source-mark on the rim.
    if kind == "can" and source != "empty_can":
        art = "fruit"
        for motif, terms in [
            ("grain", "bread dough cookie pasta corn sorghum rice"),
            ("steak", "beef ham chicken pork bacon mutton steak lamb"),
            ("fish", "salmon cod fish"),
            ("root", "carrot potato radish"),
            ("leaf", "leaf kelp cabbage lettuce onion chili"),
            ("berry", "grape berries berry chorus"),
        ]:
            if any(k in source for k in terms.split()):
                art = motif
                break
        pictures = {
            "grain": ["...o", "..o.", ".oo.", "o..."],
            "steak": [".oo.", "o.oo", "ooo.", "oo.."],
            "fish": ["...o", ".oo.", "ooo.", "..o."],
            "leaf": [".ooo", "o.oo", "oo..", "o..."],
            "root": ["..oo", ".o..", "oo..", "o..."],
            "berry": ["o.o.", ".o.o", "o.o.", ".o.."],
            "fruit": ["..o.", "oooo", "o.oo", ".oo."],
        }
        d.rectangle((5, 6, 10, 9), "#f5e5b3")
        pixels(im, pictures[art], {"o": ink}, 6, 6)
    stamp = hashlib.blake2b(source.encode(), digest_size=2).digest()
    if source != "empty_can":
        for i in range(4):
            d.point(
                (6 + i, 11 if kind != "can" else 10), colour(c, -35 if stamp[0] & (1 << i) else 35)
            )
        if "kaleidoscope_" in source:
            d.point((9, 3), "#ffd74b" if "tavern" in source else "#85fa72")
    return im


def produce(name):
    im = start()
    d = ImageDraw.Draw(im)
    c = swatch(name)
    stem = "#426833"
    if name == "sorghum":
        d.line((3, 15, 11, 2), "#946532", 2)
        d.line((4, 12, 2, 7), "#ad8c39", 2)
        d.line((5, 11, 12, 9), "#d3ac49", 2)
        for x, y in ((6, 7), (8, 5), (9, 8), (11, 6), (12, 3), (9, 2)):
            d.ellipse((x - 1, y - 1, x + 1, y + 1), "#b94935", outline="#6b2c1d")
            d.point((x, y), "#ffa862")
    elif name == "hops":
        d.line((8, 6, 10, 1), stem, 2)
        d.polygon([(9, 4), (4, 1), (4, 3), (7, 5)], "#699643")
        for j in range(4):
            for i in range(2 if j < 3 else 1):
                x = 4 + i * 4 + (j == 3) * 2
                y = 3 + j * 2
                d.polygon(
                    [(x, y), (x + 4, y), (x + 3, y + 3), (x + 2, y + 5), (x, y + 3)],
                    "#98c246",
                    outline="#407033",
                )
                d.point((x + 2, y + 1), "#e7ed6c")
    elif name == "grape":
        for i in range(3):
            for j in range(3 - i):
                x, y = 2 + i * 2 + j * 4, 4 + 3 * i
                d.ellipse((x, y, x + 4, y + 4), c, outline=colour(c, -73))
                d.point((x + 1, y + 1), colour(c, 80))
        d.line((7, 5, 10, 1), stem, 2)
        d.polygon([(8, 3), (3, 1), (4, 4), (7, 5)], "#77aa49")
    elif name in ("corn", "roasted_corn"):
        c = "#ce7131" if "roasted" in name else "#efba36"
        d.polygon([(3, 9), (8, 2), (13, 1), (14, 5), (9, 12), (4, 13)], c, outline="#8d4626")
        for y in range(4, 11, 2):
            for x in range(12 - y // 2, 15 - y // 2, 2):
                d.point((x, y), "#ffe488")
        d.polygon([(2, 15), (2, 7), (6, 10), (11, 9), (6, 14)], "#7b9833", outline="#405522")
    elif name.endswith(("seeds", "kernels", "rhizome")):
        for x, y in ((4, 5), (9, 4), (7, 9), (2, 10), (11, 8)):
            d.rectangle((x, y, x + 2, y + 2), colour(c, -50))
            d.line((x, y + 1, x + 1, y), colour(c, 58))
    elif "fiber" in name or name in ("flax", "linen_strap"):
        for i in range(5):
            d.line(
                (2 + i, 14, 9 + i, 2), ["#936440", "#f7d590", "#c59762", "#f5dc97", "#835d30"][i]
            )
        d.line((5, 6, 10, 9), "#62502e", 2)
        if name == "linen_strap":
            im = start()
            d = ImageDraw.Draw(im)
            d.rounded_rectangle((2, 3, 13, 12), 4, "#af7145", outline="#673526", width=1)
            d.rounded_rectangle((4, 5, 11, 10), 2, (0, 0, 0, 0), outline="#e6ba7a")
            d.rectangle((6, 2, 9, 5), "#d1cc9a", outline="#785430")
            d.line((7, 12, 14, 8), "#e1a359", 2)
        if name == "flax":
            for x, y in ((7, 3), (12, 4), (10, 1)):
                d.ellipse((x - 1, y - 1, x + 1, y + 1), "#88acfc")
    elif name == "tomato_noodles":
        return packed("bowl", "tomato")
    elif name in ["ethanol_cell", "meal_flask"]:
        d.rounded_rectangle((3, 2, 12, 14), 2, "#73888e", dark)
        d.rectangle((4, 4, 11, 12), "#40979c", outline=light)
        d.rectangle((6, 1, 9, 2), "#d2dad5", outline=dark)
        d.line((5, 7, 10, 7), "#95ebda")
        if name == "meal_flask":
            d.line([(2, 11), (1, 5), (4, 3), (10, 3), (14, 8), (14, 12)], "#9a632e")
            d.line((7, 6, 7, 10), "#f5cf8e")
            d.line((6, 8, 9, 8), "#f5cf8e")
    elif name in (
        "sorghum_dough",
        "grape_roll_dough",
        "grape_roll",
        "sorghum_flatbread",
        "corn_beef_patty",
    ):
        raw = name.endswith("dough")
        bread = "#edcd98" if raw else "#bb703e"
        if "roll" in name:
            d.rounded_rectangle((2, 4, 13, 12), 3, bread, outline="#74372d")
            d.ellipse((7, 4, 14, 12), "#f1c68c", outline="#82422e")
            d.arc((9, 6, 12, 10), -65, 245, "#8f395d", 2)
            d.line((4, 5, 4, 7), "#ffecab")
        else:
            d.ellipse((1, 5, 14, 12), bread, outline="#703f2f")
            d.ellipse((1, 4, 14, 10), colour(bread, 20), outline="#784033")
            for x, y in ((6, 7), (9, 9), (4, 8), (10, 6), (8, 5)):
                d.point((x, y), "#eba832" if "patty" in name else "#9e5534")
            if "patty" in name:
                d.line((4, 11, 11, 11), "#6b3525")
    elif "flour" in name or "mix" in name:
        d.polygon(
            [(5, 2), (10, 2), (9, 5), (13, 9), (13, 13), (3, 13), (3, 9), (6, 5)],
            "#ebd7a7",
            outline="#755039",
        )
        d.line((5, 5, 10, 5), c, 2)
        d.rectangle((6, 8, 10, 11), c)
    else:
        d.ellipse((1, 5, 14, 13), c, outline=colour(c, -65))
        d.ellipse((1, 3, 14, 10), colour(c, 33), outline=colour(c, -42))
        for i in range(4):
            d.line((4 + i * 2, 5, 3 + i * 2, 7), colour(c, -33))
        if "patty" in name:
            d.line((3, 9, 12, 9), "#7d3025", 2)
    return im


for code, c in dict(
    empty_can="空罐头",
    flax_fiber="亚麻纤维",
    linen_strap="亚麻带",
    wheat_flour="小麦面粉",
    sorghum_flour="高粱粉",
    sorghum_dough="高粱面团",
    tomato_noodle_mix="番茄面料包",
    corn_beef_patty_mix="玉米牛肉饼馅",
    grape_roll_dough="葡萄面包卷生坯",
    roasted_corn="烤玉米",
    sorghum_flatbread="高粱饼",
    corn_beef_patty="玉米牛肉饼",
    grape_roll="葡萄面包卷",
    tomato_noodles="番茄汤面",
    meal_flask="餐瓶",
    ethanol_cell="乙醇单元",
).items():
    item(code, c, label(code), packed("can", code) if code == "empty_can" else produce(code))


def liquid(path, c, e, shade):
    if not path.startswith("cvera:"):
        return
    path = path[6:]
    loc("fluid.cvera." + path.replace("/", "."), c, e)
    img = start()
    rng = random.Random(path)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), colour(shade, rng.randrange(-11, 12)) + (255,))
    sprite("block/liquid/" + path, img)


liquid("cvera:ethanol", "乙醇", "Ethanol", "#61aabd")


def provenance(key):
    if "kaleidoscope_cookery" in key:
        return "（森罗厨房）", " (Kaleidoscope Cookery)"
    if "kaleidoscope_tavern" in key:
        return "（森罗酒馆）", " (Kaleidoscope Tavern)"
    if "farmersdelight" in key:
        return "（农夫乐事）", " (Farmer's Delight)"
    return "", ""


cans, liquids = food_products(read("foods"))
for row in cans:
    key = row["id"][6:]
    cn, us = provenance(key)
    item(key, row["zh"] + cn, "Canned " + label(key) + us, packed("can", key))
for row in liquids:
    p = row["package"][6:]
    k = row["type"]
    cn, us = provenance(p)
    base = label(p)
    e = (base if k == "porridge" else base + " " + ("Juice" if k == "juice" else "Purée")) + us
    liquid(row["id"], row["zh"] + cn, e, swatch(p))
    item(
        p,
        ("碗装" if k == "porridge" else "瓶装") + row["zh"] + cn,
        e,
        packed("bowl" if k == "porridge" else k, p),
    )
drinks = {d["id"]: d for d in read("drinks")}
for row in wine_grades(drinks.values()):
    key = row["bottle"][6:]
    typ, grade = key.split("/")[-2:]
    e = label(grade) + " " + label(typ)
    item(key, row["zh"], e)
    path = assets / "textures/item" / (key + ".png")
    # The original bottle sprites are tracked directly under assets/cvera.
    if not path.is_file():
        raise FileNotFoundError(path)
    liquid(row["id"], row["zh"], e, drinks[typ]["liquid"])
    if "/mash/" in row["barrel_product"] or ":mash/" in row["barrel_product"]:
        liquid(row["barrel_product"], row["zh"] + "酒醪", e + " Mash", "#b88646")
    loc("effect.cvera.buff." + typ, drinks[typ]["zh"], label(typ))
    sprite("mob_effect/buff/" + typ, packed("juice", typ))


def field(name, stage, top=False, wild=False):
    im = start()
    d = ImageDraw.Draw(im)
    tall = name in ("corn", "sorghum") and not wild
    shift = 16 if top else 0
    tip = (15 - [2, 4, 7, 10, 18, 21, 25, 29][stage] if tall else 14 - stage * 2) + shift
    leaf = "#52843c" if stage < 7 or name != "sorghum" else "#967338"
    d.line((7, 15 + shift, 7, tip), leaf, 2)
    for i, y in enumerate(range(13 + shift, tip, -3)):
        dx = (1 if i % 2 else -1) * min(stage + 3, 6)
        d.polygon(
            [(7, y), (7 + dx, y - 4), (7 + dx, y - 2), (7, y + 1)], ["#7dae44", "#558b32"][i % 2]
        )
        d.point((7 + dx, y - 4), "#a7cc5e")
    if stage > 4:
        c = swatch(name) if stage == 7 else "#a0b953"
        for x, y in ((6, tip + 1), (10, tip + 4), (3, tip + 5)):
            if name in ("grape", "sorghum", "hops"):
                d.ellipse((x - 1, y, x + 2, y + 3), c, outline=colour(c, -41))
                d.point((x, y + 1), colour(c, 53))
            elif name == "flax":
                d.line((x - 1, y, x + 1, y), c)
                d.line((x, y - 1, x, y + 1), c)
                d.point((x, y), "#ffe88e")
            else:
                d.rectangle((x - 1, y + 1, x + 1, y + 5), c, outline=colour(c, -49))
                d.point((x, y + 2), "#fff1a7")
    return im


for row in read("crops"):
    p = row["id"]
    block = p + "_crop"
    item(row["produce"], row["produce_zh"], label(row["produce"]), produce(row["produce"]))
    if row["seed"] != row["produce"]:
        item(row["seed"], row["seed_zh"], label(row["seed"]), produce(row["seed"]))
    loc("block.cvera." + block, row["zh"] + "植株", label(p) + " Crop")
    loc("block.cvera.wild_" + p, "野生" + row["zh"], "Wild " + label(p))
    variants = {}

    def cross(model, art):
        sprite("block/" + model, art)
        save(
            "models/block/" + model,
            dict(
                parent="minecraft:block/cross",
                render_type="minecraft:cutout",
                textures={"cross": "cvera:block/" + model},
            ),
        )
        return {"model": "cvera:block/" + model}

    save("blockstates/wild_" + p, {"variants": {"": cross("wild_" + p, field(p, 7, wild=True))}})
    for stage in range(8):
        lower = cross(block + "_" + str(stage), field(p, stage))
        variants[f"age={stage},top=false"] = lower
        variants[f"age={stage},top=true"] = (
            cross(block + "_top_" + str(stage), field(p, stage, True))
            if stage >= 4 and p in ("corn", "sorghum")
            else lower
        )
    save("blockstates/" + block, {"variants": variants})
loc("message.cvera.short", "还差 %s mB", "Needs %s mB more")
loc("message.cvera.auto.true", "自动进食已开启", "Automatic feeding enabled")
loc("message.cvera.auto.false", "自动进食已关闭", "Automatic feeding disabled")
loc("tooltip.cvera.has_effect", "含进食效果，请留意原料", "Retains the ingredient’s eating effects")
loc("tooltip.cvera.volume", "%s / %s mB", "%s / %s mB")
loc("tooltip.cvera.unavailable", "原液暂不可用 %s", "Unavailable fluid %s")
guide.generate(save, read, loc, zh, en)
save("lang/zh_cn", zh)
save("lang/en_us", en)
lines = ["| Path | Origin | Author | License |", "| --- | --- | --- | --- |"]
for f in sorted(assets.rglob("*")):
    if f.is_file() and not f.name.startswith("."):
        lines.append(
            "| "
            + f.relative_to(assets.parent).as_posix()
            + " | new | Alex9125 / Era Ecosystem | CC BY-SA 4.0 |"
        )
(assets.parent / "SOURCES.md").write_text("\n".join(lines) + "\n", encoding="utf8")
