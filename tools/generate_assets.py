"""Author 16 px Cultivera sprites, block models and bilingual names from the game catalog."""

from catalog_data import GRADES, food_products, read, wine_grades
from food_art import food, food_fluid, packaged
import guide
import kitchen_models
import machine_animation
import hashlib
import json
import math
import random
import shutil
from pathlib import Path

from PIL import Image, ImageDraw, ImageColor
from machine_lang import strings

root = Path(__file__).resolve().parents[1]
assets = root / "assets/cvera"
zh, en = strings("zh_cn"), strings("en_us")
item_art = {}


def save(name, data):
    path = assets / (name + ".json")
    path.parent.mkdir(exist_ok=True, parents=True)
    if name.startswith("models/block/electric_") and "elements" in data:
        # Keep each authored cuboid on one line in the generated block model.
        header = {key: value for key, value in data.items() if key != "elements"}
        parts = ",\n    ".join(json.dumps(p, separators=(",", ":")) for p in data["elements"])
        path.write_text(json.dumps(header, indent=2)[:-2] + ',\n  "elements": [\n    ' + parts + '\n  ]\n}\n', encoding="utf8")
        return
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


def item(path, c, e, img=None, *, shell=None):
    loc("item.cvera." + path.replace("/", "."), c, e)
    texture = "cvera:item/" + path
    layers = {"layer0": shell, "layer1": texture} if shell else {"layer0": texture}
    save(
        "models/item/" + path,
        {"parent": "minecraft:item/generated", "textures": layers},
    )
    if img is not None:
        previous = item_art.setdefault(img.tobytes(), path)
        if previous != path:
            raise ValueError(f"Identical inventory sprites: {path} and {previous}")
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
            "can_shaper",
            "porridge_cooker",
        ]:
            d.rectangle((5, 5, 10, 10), edge)
            d.rectangle((6, 6, 9, 9), dark)
            d.line((5, 11, 11, 11), high)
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
    for x, y in [(1, 1), (14, 1), (1, 14), (14, 14)]:
        d.point((x, y), outer)
    return img


loc("itemGroup.cvera", "农厨纪元", "Cultivera")
for m in read("machines"):
    p = m["id"]
    loc("block.cvera." + p, m["zh"], label(p))
    cookware = p in kitchen_models.BUILDERS
    if cookware:
        kitchen_models.sheets(p, sprite, pixels)
        (assets / "textures/block" / (p + "_active.png.mcmeta")).write_text(
            '{"animation":{"frametime":3}}\n', encoding="utf8"
        )
    else:
        for face in ["side", "top"]:
            sprite("block/" + p + "_" + face, machine(p, m["group"], False, face))
    states = {}
    for active in (False, True):
        name = p + ("_active" if active else "")
        if cookware:
            save("models/block/" + name, kitchen_models.Appliance(p, active).model())
        else:
            front = machine(p, m["group"], active)
            if active:
                front = machine_animation.strip(p, front)
                (assets / "textures/block" / (name + ".png.mcmeta")).write_text(
                    json.dumps({"animation": {"frametime": machine_animation.TIMING[p]}}) + "\n",
                    encoding="utf8",
                )
            sprite("block/" + name, front)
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


def drink_effect(source):
    im = start()
    d = ImageDraw.Draw(im)
    c = swatch(source)
    d.rectangle((6, 2, 9, 7), dark)
    d.rectangle((7, 3, 8, 7), light)
    d.rectangle((5, 1, 10, 3), dark)
    d.line((6, 2, 9, 2), "#d18a4d")
    d.polygon(
        [(6, 5), (9, 5), (12, 7), (12, 12), (10, 14), (5, 14), (3, 12), (3, 7)],
        "#bfd9dc",
        outline=dark,
    )
    d.rectangle((4, 7, 11, 12), c)
    d.line((5, 13, 10, 13), colour(c, -92))
    d.line((11, 8, 11, 12), colour(c, -42))
    d.line((5, 6, 5, 9), "#effdf4")
    d.line((7, 9, 10, 9), "#f9edc4")
    d.line((7, 10, 10, 10), colour(c, -55))
    stamp = hashlib.blake2b(source.encode(), digest_size=2).digest()
    for i in range(4):
        d.point((6 + i, 11), colour(c, -35 if stamp[0] & (1 << i) else 35))
    return im


def meal_flask():
    # The steel ramp matches Machinera's fluid cell. Keep the gauge above the fill bar.
    palette = {
        "#": "#28303b", "s": "#4e5b6b", "m": "#7e8e9f", "b": "#b2c0ce",
        "L": "#e9f1f7", "W": "#ffffff",
        "c": "#744027", "C": "#b56c36", "d": "#edac61",
        "a": "#c96112", "o": "#ff9e22", "y": "#ffda44", "Y": "#fff6ae",
        "g": "#28541a", "G": "#65ac3f", "l": "#c5ef79",
    }
    icon = start()
    pixels(icon, [
        "........#####...",
        "....####msmsm#..",
        "...#WLLLm#..#s#.",
        "...#Lbmbs#...#m#",
        "....#sss#....#s#",
        "..##WLLbm##..#L#",
        ".#WLs###sbs#.#d#",
        ".#Lb#Wyo#ms#.#C#",
        ".#Lb#yoo#Gl#.##.",
        ".#dC#yoY#lG#....",
        ".#Cc#yoo#gs#....",
        ".#Lb#ooY#ms#....",
        ".#bm#oaa#bs#....",
        ".#ssm###mss#....",
        ".#LWLbbbmms#....",
        "..#########.....",
    ], palette)

    # Unfold each FlaskHeadset cuboid using Minecraft's west/north/east/south UV order.
    atlas = Image.new("RGBA", (64, 64))

    def box(u, v, w, h, depth, sides, top="b", base="s"):
        assert len(sides) == h and all(len(row) == 2 * (w + depth) for row in sides)
        pixels(atlas, [(top * w + base * w)] * depth, palette, u + depth, v)
        pixels(atlas, sides, palette, u, v + depth)

    # Linen band, stitched edge and catches.
    box(0, 0, 19, 3, 1, [
        "cCCmmmCCdCdCdCdCmmmCC" + "C" * 19,
        "CCdL#bCCCCCCCCCCL#bCd" + "C" * 19,
        "cccsssccccccccccssscc" + "c" * 19,
    ], "C", "c")
    box(0, 4, 1, 3, 17, [
        "CdCdCdCdmmmCdCdCdC" * 2,
        "CCCCCCCCL#bCCCCCCC" * 2,
        "ccccccccsssccccccc" * 2,
    ], "C", "c")

    # The outer sight glass and the front leaf clasp are visible from different angles.
    box(0, 24, 6, 9, 8, [
        "ssssssss" + "smbbms" + "sm####ms" + "smbbms",
        "mmssssmm" + "bLbbms" + "Lb#Wyo#s" + "bLbbms",
        "mmssssmm" + "bLgggs" + "Lb#yoo#s" + "bLbbms",
        "CCCCCCCC" + "dglGgC" + "dC#yoY#c" + "dCCCCc",
        "cccccccc" + "cGggcc" + "Cc#yoo#c" + "CccccC",
        "mmssssmm" + "mLbbms" + "Lb#ooY#s" + "bLbbms",
        "mmssssmm" + "mLbbms" + "Lb#ooo#s" + "bLbbms",
        "mmssssmm" + "mbbbms" + "bm#oaY#s" + "mbbbms",
        "ssssssss" + "smbbms" + "sm####ms" + "smbbms",
    ])
    box(32, 24, 7, 2, 9, [
        "mbbbbbbbm" + "bWLLbbm" + "bWLLLbbmm" + "bLLbbmm",
        "sssssssss" + "mbbmms#" + "mbbmmmss#" + "mbbmms#",
    ])
    box(40, 0, 4, 2, 4, ["Lbmb" * 4, "ms#s" * 4], "L", "#")
    box(40, 6, 3, 3, 2, ["dCCCd" * 2, "CC#CC" * 2, "ccccc" * 2], "d", "c")
    box(40, 11, 2, 2, 7, ["smsmsmsms" * 2, "#" * 18], "m", "#")
    box(32, 35, 7, 2, 2, ["msmsmsmsm" * 2, "#" * 18], "m", "#")
    box(50, 35, 3, 3, 3, ["dCC" * 4, "C#C" * 4, "ccc" * 4], "d", "c")
    sprite("entity/meal_flask", atlas)
    return icon


def produce(name):
    if name == "empty_can":
        return packaged("can", name)
    im = start()
    d = ImageDraw.Draw(im)
    if name.endswith(("seeds", "rhizome")):
        c = swatch(name)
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
    elif name == "meal_flask":
        return meal_flask()
    else:
        return food(name)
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
).items():
    item(code, c, label(code), produce(code))


def _clamp(v, lo=0, hi=255):
    return max(lo, min(hi, int(round(v))))


def _lerp_rgb(a, b, t):
    t = max(0.0, min(1.0, t))
    return (
        _clamp(a[0] + (b[0] - a[0]) * t),
        _clamp(a[1] + (b[1] - a[1]) * t),
        _clamp(a[2] + (b[2] - a[2]) * t),
    )


def _det_noise(x, y, seed):
    h = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    h ^= h >> 16
    return (h & 0xFFFF) / 65535.0


def _write_mcmeta(png_path, frametime, interpolate=True):
    meta = {"animation": {"frametime": frametime, "interpolate": interpolate}}
    png_path.with_name(png_path.name + ".mcmeta").write_text(
        json.dumps(meta, indent=2) + "\n", encoding="utf8"
    )


def animated_fluids():
    """Author seamless 32-frame animated still (16x512) and flowing (32x1024) fluid strips."""
    folder = assets / "textures/block/liquid"
    if folder.exists():
        shutil.rmtree(folder)
    folder.mkdir(parents=True, exist_ok=True)
    frames = 32
    ethanol_stops = [
        colour("#285771"),
        colour("#418399"),
        colour("#61aabd"),
        colour("#8bd9d9"),
        colour("#cef9ed"),
    ]

    def ethanol_rgb(val):
        u = max(0.0, min(1.0, val)) * (len(ethanol_stops) - 1)
        idx = min(len(ethanol_stops) - 2, int(u))
        return _lerp_rgb(ethanol_stops[idx], ethanol_stops[idx + 1], u - idx)

    # Style specs: (seed, still_frametime, flow_frametime, base_alpha)
    styles = {
        "ethanol": (17, 2, 1, 224),
        "juice": (31, 2, 1, 240),
        "sauce": (47, 4, 3, 255),
        "porridge": (61, 4, 3, 255),
        "wine": (79, 2, 2, 236),
        "mash": (97, 3, 2, 252),
    }

    # Pre-place subtle organic drifting flecks/bubbles for thick or fermenting archetypes.
    def flecks(seed, count, period):
        rng = random.Random(seed)
        return [
            (
                rng.uniform(0, period),
                rng.uniform(0, period),
                rng.uniform(0, math.tau),
                rng.choice((-1.0, 1.0)),
                rng.choice((1, 2)),
            )
            for _ in range(count)
        ]

    for style, (seed, still_ft, flow_ft, alpha) in styles.items():
        still = Image.new("RGBA", (16, 16 * frames))
        still_flecks = flecks(seed + 500, 12 if style == "porridge" else 9, 16)
        for f in range(frames):
            phase = math.tau * f / frames
            for y in range(16):
                uy = math.tau * y / 16.0
                for x in range(16):
                    ux = math.tau * x / 16.0
                    n = (_det_noise(x, y, seed) - 0.5) * 0.16
                    if style == "ethanol":
                        w = (
                            0.48 * math.sin(ux + uy + phase)
                            + 0.34 * math.cos(ux - 2.0 * uy - phase)
                            + 0.18 * math.sin(2.0 * ux + uy + 2.0 * phase)
                        )
                        ridge = max(0.0, w - 0.55) / 0.45
                        val = 0.50 + 0.36 * (w + n) + 0.18 * (ridge**1.4)
                        rgb = ethanol_rgb(val)
                        px_a = min(244, alpha + int(18 * ridge))
                        still.putpixel((x, f * 16 + y), rgb + (px_a,))
                        continue
                    if style == "juice":
                        w = (
                            0.46 * math.sin(ux + uy + phase)
                            + 0.34 * math.cos(2.0 * ux - uy - phase)
                            + 0.20 * math.sin(ux - 2.0 * uy + phase)
                        )
                        caustic = 18.0 * (max(0.0, w - 0.42) / 0.58) ** 1.3
                        lum = _clamp(210 + (w + n) * 44 + caustic, 158, 255)
                    elif style == "wine":
                        w = (
                            0.50 * math.sin(ux + 0.6 * math.sin(uy + phase) + phase)
                            + 0.32 * math.cos(ux - 2.0 * uy - phase)
                            + 0.18 * math.sin(2.0 * (ux + uy) + phase)
                        )
                        shimmer = 22.0 * (max(0.0, w - 0.46) / 0.54) ** 1.3
                        lum = _clamp(208 + (w + n) * 44 + shimmer, 156, 255)
                    elif style == "sauce":
                        w = (
                            0.54 * math.sin(ux + math.sin(uy + phase) * 0.9 + phase)
                            + 0.46 * math.cos(uy - ux + phase)
                        )
                        fleck = 0.0
                        for fx, fy, fp, sign, _ in still_flecks:
                            cx = (fx + 1.4 * math.sin(phase + fp)) % 16.0
                            cy = (fy + 1.4 * math.cos(phase + fp)) % 16.0
                            dx = min(abs(x - cx), 16.0 - abs(x - cx))
                            dy = min(abs(y - cy), 16.0 - abs(y - cy))
                            if dx < 1.15 and dy < 0.9:
                                fleck += sign * 22.0
                        lum = _clamp(212 + (w + n) * 38 + fleck, 156, 255)
                    elif style == "porridge":
                        w = (
                            0.52 * math.sin(ux + phase) * math.cos(uy - phase)
                            + 0.48 * math.cos(ux + uy + phase)
                        )
                        grain = 0.0
                        for fx, fy, fp, sign, _ in still_flecks:
                            cx = (fx + 1.0 * math.sin(phase + fp)) % 16.0
                            cy = (fy + 1.0 * math.cos(phase + fp)) % 16.0
                            dx = min(abs(x - cx), 16.0 - abs(x - cx))
                            dy = min(abs(y - cy), 16.0 - abs(y - cy))
                            dist = math.hypot(dx, dy)
                            if dist < 1.1:
                                grain += 24.0 if sign > 0 else -22.0
                            elif dist < 1.6 and sign > 0:
                                grain += 8.0
                        lum = _clamp(216 + (w + n) * 32 + grain, 162, 255)
                    else:  # mash: turbid grain brew with emerging fermentation bubbles
                        w = (
                            0.46 * math.sin(ux + uy + phase)
                            + 0.34 * math.cos(2.0 * ux + uy - phase)
                            + 0.20 * math.sin(uy - 2.0 * phase)
                        )
                        bubble = 0.0
                        for fx, fy, fp, sign, _ in still_flecks:
                            pulse = max(0.0, math.sin(phase + fp))
                            if pulse < 0.2:
                                continue
                            dx = min(abs(x - fx), 16.0 - abs(x - fx))
                            dy = min(abs(y - fy), 16.0 - abs(y - fy))
                            d = math.hypot(dx, dy)
                            if d < 1.2:
                                bubble += (34.0 if sign > 0 else -20.0) * pulse
                        lum = _clamp(206 + (w + n) * 38 + bubble, 154, 255)
                    still.putpixel((x, f * 16 + y), (lum, lum, lum, alpha))
        still_path = folder / f"{style}_still.png"
        still.save(still_path)
        _write_mcmeta(still_path, still_ft, True)

        flow = Image.new("RGBA", (32, 32 * frames))
        flow_flecks = flecks(seed + 900, 26 if style in ("porridge", "mash") else 18, 32)
        for f in range(frames):
            phase = math.tau * f / frames
            shift_y = f  # 1 px per frame over 32 frames = seamless downward stream
            for y in range(32):
                sy = (y - shift_y) % 32
                uy = math.tau * sy / 32.0
                for x in range(32):
                    ux = math.tau * x / 32.0
                    n = (_det_noise(x, sy, seed + 100) - 0.5) * 0.16
                    streak = (
                        0.48 * math.sin(2.0 * ux + 1.15 * math.sin(uy))
                        + 0.34 * math.cos(ux - 2.0 * uy + phase)
                        + 0.18 * math.sin(4.0 * ux + uy)
                    )
                    if style == "ethanol":
                        ridge = max(0.0, streak - 0.52) / 0.48
                        val = 0.50 + 0.36 * (streak + n) + 0.18 * (ridge**1.4)
                        rgb = ethanol_rgb(val)
                        px_a = min(244, alpha + int(18 * ridge))
                        flow.putpixel((x, f * 32 + y), rgb + (px_a,))
                        continue
                    if style in ("juice", "wine"):
                        caustic = 20.0 * (max(0.0, streak - 0.44) / 0.56) ** 1.3
                        lum = _clamp(208 + (streak + n) * 44 + caustic, 156, 255)
                    else:
                        fleck = 0.0
                        for fx, fy, fp, sign, _ in flow_flecks:
                            dx = min(abs(x - fx), 32.0 - abs(x - fx))
                            dy = min(abs(sy - fy), 32.0 - abs(sy - fy))
                            if dx < 1.2 and dy < 1.45:
                                fleck += 22.0 if sign > 0 else -20.0
                        base = 212 if style == "sauce" else 216 if style == "porridge" else 206
                        lo = 156 if style != "mash" else 154
                        lum = _clamp(base + (streak + n) * 38 + fleck, lo, 255)
                    flow.putpixel((x, f * 32 + y), (lum, lum, lum, alpha))
        flow_path = folder / f"{style}_flow.png"
        flow.save(flow_path)
        _write_mcmeta(flow_path, flow_ft, True)


def liquid(path, c, e, shade):
    if not path.startswith("cvera:"):
        return
    path = path[6:]
    loc("fluid.cvera." + path.replace("/", "."), c, e)


def ethanol():
    # Keep the metalwork in the base models. Only the fluid is painted here.
    tones = dict(d="#285771", s="#418399", m="#61aabd", l="#8bd9d9", h="#cef9ed")
    cell = start()
    pixels(
        cell,
        ["hhll", "hmls", "hlls", "lmms", "mlmd", "hlms", "lmms", "lsld", "mlms", "lmss"],
        tones, 6, 3,
    )
    item("ethanol_cell", "乙醇单元", "Ethanol Cell", cell, shell="mhera:items/cell/fluid_cell")

    # Machinera uses three stepped rows inside the iron rim, lit from the upper left.
    bucket = start()
    pixels(bucket, [".ssmmlmss.", "smlhhmllms", "..mlmmms.."], tones, 3, 3)
    item("ethanol_bucket", "乙醇桶", "Ethanol Bucket", bucket, shell="minecraft:item/bucket")
    liquid("cvera:ethanol", "乙醇", "Ethanol", tones["m"])
    loc("block.cvera.ethanol", "乙醇", "Ethanol")
    save("blockstates/ethanol", {"variants": {"": {"model": "cvera:block/ethanol"}}})
    save(
        "models/block/ethanol",
        {
            "parent": "minecraft:block/block",
            "textures": {"particle": "cvera:block/liquid/ethanol_still"},
        },
    )


animated_fluids()
ethanol()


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
    item(key, row["zh"] + cn, "Canned " + label(key) + us, packaged("can", key))
for row in liquids:
    p = row["package"][6:]
    k = row["type"]
    cn, us = provenance(p)
    base = label(p)
    e = (base if k == "porridge" else base + " " + ("Juice" if k == "juice" else "Purée")) + us
    liquid(row["id"], row["zh"] + cn, e, food_fluid(p))
    item(
        p,
        ("碗装" if k == "porridge" else "瓶装") + row["zh"] + cn,
        e,
        food(p) if k == "porridge" else packaged(k, p),
    )
for rank, (_, cn, us, _) in enumerate(GRADES, 1):
    loc(f"grade.cvera.{rank}", cn, us)
drinks = {d["id"]: d for d in read("drinks")}
for row in wine_grades(drinks.values()):
    key = row["bottle"][6:]
    typ = key.split("/")[-2]
    e = row["grade_en"] + " " + label(typ)
    item(key, row["zh"], e)
    path = assets / "textures/item" / (key + ".png")
    # The original bottle sprites are tracked directly under assets/cvera.
    if not path.is_file():
        raise FileNotFoundError(path)
    liquid(row["id"], row["zh"], e, drinks[typ]["liquid"])
    if "/mash/" in row["barrel_product"] or ":mash/" in row["barrel_product"]:
        liquid(row["barrel_product"], row["zh"] + "酒醪", e + " Mash", "#b88646")
    loc("effect.cvera.buff." + typ, drinks[typ]["zh"], label(typ))
    sprite("mob_effect/buff/" + typ, drink_effect(typ))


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
for f in sorted(assets.parent.glob("*/**/*")):
    if f.is_file() and not f.name.startswith("."):
        lines.append(
            "| "
            + f.relative_to(assets.parent).as_posix()
            + " | new | Alex9125 / Era Ecosystem | CC BY-SA 4.0 |"
        )
(assets.parent / "SOURCES.md").write_text("\n".join(lines) + "\n", encoding="utf8")
