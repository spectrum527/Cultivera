"""Canonical fluid colour palette and animated archetype assignments (stdlib only)."""

# Dark edge, pulp, body, lit edge, glint. The same ink is used for a fruit's juice, jar and tin.
FLAVOURS = {
    "apple": "661729 a41e24 e53928 ff7951 ffc391",
    "cherry": "5c1429 9b1633 cf1e47 ff5071 ffa091",
    "berry": "481533 86143f bf2157 f34678 ffa3a6",
    "plum": "3b153b 742054 aa3360 dd5c86 ff9bb3",
    "grape": "32133e 581656 8f207f d43fa5 f68ad6",
    "violet": "2f204e 55307c 8452b2 b481dc f5c4ff",
    "ice": "253b6a 3064a1 4fabe0 8ceaff d7ffff",
    "lime": "294c2b 54872e 89bd2d c7e952 fafa9b",
    "leaf": "163e2c 286736 469c47 83d653 d7f18c",
    "kelp": "192e28 255442 407b50 78a854 b7dd7d",
    "olive": "434323 807528 a6ae35 d5d951 f6ffa2",
    "pumpkin": "812b19 c95015 fa831b ffb834 ffe285",
    "carrot": "842119 ce3c12 fc621b ff9738 ffe38d",
    "gold": "8c4113 da7515 ffb019 ffe343 fffca9",
    "corn": "90451e d57f1f f8b731 ffdc61 fff7ae",
    "wheat": "744024 ac642a e79a36 f7c966 ffebac",
    "toast": "60281d 9c461f d27229 f7a749 ffda87",
    "flour": "815139 b28355 e6b972 f7da9c fff2d3",
    "rice": "755649 b28c64 e2c89e fbe9c0 fffbe5",
    "beef": "481d22 782a26 a44831 e07945 ffb06c",
    "pork": "69212a aa3642 e36655 fa9a74 ffcca6",
    "mutton": "55162b 8d2633 c65044 eb7c61 ffb18c",
    "salmon": "792137 c1453c f9754b ffaa74 ffdcaa",
    "cod": "34354c 495478 6e89a1 a2bcc8 fceacc",
    "onion": "5e3151 965877 c48491 f1b5b0 ffe2cf",
}

# Names shared between mod namespaces get the same ingredient, with a different seal.
LABELS = {
    "apple": "apple apple",
    "bread": "wheat loaf",
    "golden_apple": "gold apple",
    "enchanted_golden_apple": "gold apple",
    "cookie": "toast cookie",
    "melon_slice": "cherry melon",
    "dried_kelp": "kelp kelp",
    "carrot": "carrot root",
    "potato": "flour potato",
    "baked_potato": "toast baked",
    "poisonous_potato": "olive toxic",
    "golden_carrot": "gold root",
    "chorus_fruit": "violet chorus",
    "beetroot": "plum beet",
    "sweet_berries": "berry berry",
    "glow_berries": "pumpkin berry",
    "cooked_beef": "beef steak",
    "cooked_porkchop": "pork chop",
    "cooked_mutton": "mutton steak",
    "cooked_chicken": "toast leg",
    "cooked_rabbit": "wheat leg",
    "cooked_cod": "cod fish",
    "cooked_salmon": "salmon fish",
    "cabbage": "lime cabbage",
    "tomato": "apple tomato",
    "onion": "onion onion",
    "tomato_sauce": "cherry sauce",
    "wheat_dough": "flour dough",
    "raw_pasta": "wheat pasta",
    "pumpkin_slice": "pumpkin pumpkin",
    "cabbage_leaf": "lime leaf",
    "sweet_berry_cookie": "toast sweet",
    "melon_popsicle": "cherry stick",
    "cooked_rice": "rice rice",
    "beef_patty": "beef patty",
    "cooked_chicken_cuts": "wheat meat",
    "cooked_bacon": "pork bacon",
    "cooked_cod_slice": "cod fillet",
    "cooked_salmon_slice": "salmon fillet",
    "cooked_mutton_chops": "mutton chop",
    "smoked_ham": "mutton ham",
    "fried_egg": "corn egg",
    "grape": "grape grape",
    "corn": "corn corn",
    "roasted_corn": "toast roast",
    "sorghum_flatbread": "toast bread",
    "lettuce": "leaf lettuce",
    "red_chili": "apple chili",
    "green_chili": "leaf chili",
    "mantou": "rice bun",
    "sticky_rice_cake": "flour cake",
    "zongzi": "olive wrap",
    "cooked_lamb_chops": "mutton chop",
    "cooked_cow_offal": "beef offal",
    "cooked_pork_belly": "pork belly",
    "cooked_cut_small_meats": "beef meat",
    "cooked_meatball": "beef meatball",
    "tea_egg": "toast egg",
    "ice_grape": "ice grape",
    "green_grape": "lime grape",
    "gold_grape": "gold grape",
}
for _fruit, _color in (
    ("glow_berry", "pumpkin"),
    ("sweet_berry", "berry"),
    ("chorus_fruit", "violet"),
    ("apple", "apple"),
):
    LABELS[_fruit + "_skewer"] = _color + " skewer"
    LABELS["candied_" + _fruit + "_skewer"] = _color + " candy"

PORRIDGE_COLORS = {
    "bowl/corn_porridge": "#fac24d",
    "bowl/sorghum_porridge": "#ae4255",
    "bowl/rice_porridge": "#f6dcaf",
}

MASH_COLOR = "#b88646"


def food_fluid(path):
    """Make the liquid seen through tank glass match the bottled or plated food."""
    if path.startswith("bowl/"):
        return PORRIDGE_COLORS[path]
    hue, _ = LABELS[path.rsplit("/", 1)[1]].split()
    return "#" + FLAVOURS[hue].split()[2]


def _argb(hex_color, alpha="FF"):
    return (alpha + hex_color.lstrip("#")).upper()


def fluid_visuals(liquids, drinks, wines):
    """Return {local_fluid_path: [style, argb_hex]} for every registered cvera fluid."""
    by_drink = {d["id"]: d for d in drinks}
    visuals = {
        # Pre-colored animated strip so world block particles match ethanol without a block color handler.
        "ethanol": ["ethanol", "FFFFFFFF"],
    }
    for row in liquids:
        fid = row["id"]
        if not fid.startswith("cvera:"):
            continue
        local = fid[6:]
        kind = row["type"]
        pkg = row["package"][6:]
        visuals[local] = [kind, _argb(food_fluid(pkg))]
    for row in wines:
        fid = row["id"]
        if fid.startswith("cvera:"):
            local = fid[6:]
            typ = local.split("/")[1]
            visuals[local] = ["wine", _argb(by_drink[typ]["liquid"])]
        bp = row["barrel_product"]
        if bp.startswith("cvera:mash/"):
            visuals[bp[6:]] = ["mash", _argb(MASH_COLOR)]
    return dict(sorted(visuals.items()))
