"""Write data pack entries for a single loader and Minecraft release."""

import json
from catalog_data import SOURCE, food_products, read
from guide import MILESTONES
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
mc, directory = sys.argv[1:]
out = Path(directory)
out.mkdir(parents=True, exist_ok=True)
for file in (SOURCE / "chemical_reaction").glob("*.json"):
    if file.stem == "knead_cookery":
        continue
    dest = out / "data/cvera/chemical_reaction" / file.name
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_text(json.dumps(json.loads(file.read_text()), indent=2) + "\n")


def put(key, value, namespace="cvera"):
    file = out / "data" / namespace / (key + ".json")
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


modern = mc.startswith("26.")
neo = mc == "1.21.1" or modern


def optional(key):
    return {"id": key, "required": False}


def farmers(body, enabled=True):
    prefix = "neoforge" if neo else "forge"
    loaded = dict(type=prefix + ":mod_loaded", modid="farmersdelight")
    body["neoforge:conditions" if neo else "conditions"] = [
        loaded if enabled else dict(type=prefix + ":not", value=loaded)
    ]
    return body


def tag(kind, key, values, ns="cvera"):
    folder = kind if neo else kind + "s"
    put("tags/" + folder + "/" + key, dict(replace=False, values=values), ns)


tag("item", "soil_nutrients", ["minecraft:bone_meal", "minecraft:rotten_flesh"])
tag("item", "milling/wheat", ["minecraft:wheat"])
tag("item", "milling/sorghum", ["cvera:sorghum"])
# Keep packaged food out of the generic tin-can fallback, including optional products.
cans, liquids = food_products(read("foods"))
tag(
    "item",
    "exclude_from_food_canning",
    ["cvera:tomato_noodles"]
    + [optional(can["id"]) for can in cans]
    + [optional(liquid["package"]) for liquid in liquids],
    "mhera",
)
tag("block", "rich_farmland", [optional("farmersdelight:rich_soil_farmland")])
tag("block", "trellises", [optional("farmersdelight:rope")])


def item(key):
    if modern:
        return key
    return {"tag": key[1:]} if key.startswith("#") else {"item": key}


def result(key, count=1):
    return {"id" if neo else "item": key, "count": count}


def recipe(name, body):
    if name in ("tomato_noodles", "cut_flax", "corn_beef_patty", "grape_roll"):
        if modern:
            return
        farmers(body)
    put(("recipe/" if neo else "recipes/") + name, body)


def shapeless(name, ingredients, target, n=1):
    recipe(
        name,
        {
            "type": "minecraft:crafting_shapeless",
            "ingredients": [item(i) for i in ingredients],
            "result": result(target, n),
        },
    )


machines = read("machines")
symbols = json.loads((SOURCE / "ingredients.json").read_text())
conventions = "c" if neo else "forge"
tag("item", "buckets/ethanol", ["cvera:ethanol_bucket"], conventions)


# Only interchangeable supplies use generic tags. Tools, preloaded machines and samples keep their identity.
materials = {
    "G": ("glass", "glass_blocks/colorless" if neo else "glass/colorless"),
    "I": ("iron_casing", "casings/iron"),
    "T": ("tin_casing", "casings/tin"),
    "C": ("circuit", None),
    "V": ("advanced_circuit", None),
    "W": ("copper_cable", None),
    "E": ("electric_motor", None),
    "L": ("coil", None),
    "R": ("iron_plate", "plates/iron"),
    "Y": ("linen_strap", None),
    "A": ("advanced_housing", None),
    "B": ("housing", None),
    "P": ("small_bronze_fluid_pipe", None),
}
for letter, (key, alias) in materials.items():
    tag(
        "item",
        "assembly/" + key,
        [symbols[letter]] + ([optional("#" + conventions + ":" + alias)] if alias else []),
    )
    symbols[letter] = "#cvera:assembly/" + key
tag("item", "can_casings", ["#cvera:assembly/tin_casing", "#cvera:assembly/iron_casing"])


def assemble(path, grid):
    pattern = grid.replace(".", " ").split("/")
    letters = sorted(set("".join(pattern)) - {" "})

    def body(materials):
        return dict(
            type="cvera:assembly",
            pattern=pattern,
            key={k: item(materials[k]) for k in letters},
            result=result("cvera:" + path),
        )

    if path in {
        "soil_enricher",
        "kitchen_base",
        "electric_pot",
        "electric_board",
        "electric_skillet",
    }:
        if not modern:
            recipe(path, farmers(body(symbols)))
    elif path in {"food_processor", "porridge_cooker"}:
        fallback = body(dict(symbols, O="minecraft:cauldron", K="minecraft:shears"))
        if modern:
            recipe(path, fallback)
        else:
            recipe(path, farmers(body(symbols)))
            recipe(path + "_standalone", farmers(fallback, False))
    else:
        recipe(path, body(symbols))


for machine in machines:
    assemble(machine["id"], machine["craft"])
assemble("meal_flask", ".Y./GZG/TCT")
shapeless("peel_flax", ["cvera:flax"], "cvera:flax_fiber")
shapeless("grape_seeds", ["cvera:grape"], "cvera:grape_seeds")
shapeless("corn_kernels", ["cvera:corn"], "cvera:corn_kernels", 2)
tag("item", "linen_fibers", ["cvera:flax_fiber"])
shapeless("flax_string", ["#cvera:linen_fibers"] * 2, "minecraft:string")
recipe(
    "linen_strap",
    dict(
        type="minecraft:crafting_shaped",
        pattern=["FFF"],
        key={"F": item("#cvera:linen_fibers")},
        result=result("cvera:linen_strap"),
    ),
)
for row in read("campfire"):
    recipe(
        row["id"].split(":")[-1],
        dict(
            type="minecraft:campfire_cooking",
            ingredient=item(row["ingredient"]),
            result=result(row["id"]) if neo else row["id"],
            experience=0.35,
            cookingtime=600,
        ),
    )
recipe(
    "tomato_noodles",
    dict(
        type="farmersdelight:cooking",
        cookingtime=200,
        experience=0.5,
        ingredients=[item("cvera:tomato_noodle_mix")],
        container=result("minecraft:bowl"),
        result=result("cvera:tomato_noodles"),
    ),
)
knife = item("#c:tools/knife" if neo else "#forge:tools/knives")
tools = (
    knife
    if mc == "1.19.2"
    else [
        dict(
            type="farmersdelight:" + ("item_ability" if neo else "tool_action"),
            action="knife_dig",
        ),
        knife,
    ]
)
flax = result("cvera:flax_fiber", 2)
recipe(
    "cut_flax",
    dict(
        type="farmersdelight:cutting",
        ingredients=[item("cvera:flax")],
        tool=tools,
        result=[{"item": flax} if neo else flax],
    ),
)
block_loot = "loot_table/blocks/" if neo else "loot_tables/blocks/"


def drops(block, pools):
    put(block_loot + block, dict(type="minecraft:block", pools=pools))


def pool(name, low=1, high=1, conditions=()):
    entry = {"type": "minecraft:item", "name": name}
    if low != 1 or high != 1:
        amount = low if low == high else {"type": "minecraft:uniform", "min": low, "max": high}
        entry["functions"] = [dict(function="minecraft:set_count", count=amount)]
    return dict(rolls=1, entries=[entry], conditions=list(conditions))


for machine in machines:
    path = machine["id"]
    drops(path, [pool("cvera:" + path)])
tag(
    "block",
    "mineable/pickaxe",
    ["cvera:" + m["id"] for m in machines if m["id"] != "barrel"],
    "minecraft",
)
tag("block", "mineable/axe", ["cvera:barrel"], "minecraft")
biomes = {
    "grape": ["#minecraft:is_forest"],
    "hops": ["#minecraft:is_river", "minecraft:swamp"],
    "flax": ["minecraft:meadow", "minecraft:sunflower_plains"],
    "corn": ["minecraft:plains", "minecraft:sunflower_plains"],
    "sorghum": ["#minecraft:is_savanna"],
}
profiles = json.loads((ROOT / "src/datagen/parts/04/fields.json").read_text(encoding="utf8"))
platform = "neoforge" if neo else "forge"
for profile in profiles:
    species = profile["produce"].split(":")[1]
    block = species + "_crop"
    seed = profile["seed"]
    wild = "wild_" + species
    harvest = profile["harvest"]

    def state(properties):
        return dict(
            condition="minecraft:block_state_property",
            block=profile["block"],
            properties=properties,
        )

    lower = state({"top": "false"})
    mature = state({"age": "7", "top": "false"})
    produce = pool(profile["produce"], harvest["min"], harvest["max"], [mature])
    if seed == profile["produce"]:
        pools = [
            pool(seed, 1, 1, [lower, dict(condition="minecraft:inverted", term=mature)]),
            produce,
        ]
        drops(wild, [pool(seed, 2, 3)])
    else:
        pools = [pool(seed, 1, 1, [lower]), produce]
        if harvest["seed_max"] > 1:
            pools.append(
                pool(
                    seed,
                    1,
                    1,
                    [mature, dict(condition="minecraft:random_chance", chance=0.5)],
                )
            )
        drops(wild, [pool(seed, 1, 2), pool(profile["produce"])])
        tag("item", "seeds/" + species, [seed], conventions)
    drops(block, pools)
    tag("item", "crops/" + species, [profile["produce"]], conventions)
    put("tags/worldgen/biome/has_" + wild, dict(replace=False, values=biomes[species]))
    plant = dict(
        type="minecraft:simple_block",
        config={
            "to_place": {
                "type": "minecraft:simple_state_provider",
                "state": {"Name": "cvera:" + wild},
            }
        },
    )
    ground = dict(
        type="minecraft:block_predicate_filter",
        predicate={
            "type": "minecraft:all_of",
            "predicates": [
                {"type": "minecraft:matching_blocks", "blocks": ["minecraft:air"]},
                {
                    "type": "minecraft:matching_blocks",
                    "blocks": ["minecraft:grass_block", "minecraft:dirt"],
                    "offset": [0, -1, 0],
                },
            ],
        },
    )
    placement = [
        {"type": "minecraft:rarity_filter", "chance": 24},
        {"type": "minecraft:in_square"},
        {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
        {"type": "minecraft:biome"},
    ]
    if modern:
        # 26.x moved random patch repetition and spread into the placement pipeline.
        def spread(n):
            return dict(type="minecraft:trapezoid", min=-n, max=n, plateau=0)

        placement.extend(
            [
                dict(type="minecraft:count", count=3),
                dict(type="minecraft:random_offset", xz_spread=spread(3), y_spread=spread(1)),
                ground,
            ]
        )
    else:
        plant = dict(
            type="minecraft:random_patch",
            config=dict(
                tries=3,
                xz_spread=3,
                y_spread=1,
                feature=dict(feature=plant, placement=[ground]),
            ),
        )
    put("worldgen/configured_feature/" + wild, plant)
    put("worldgen/placed_feature/" + wild, dict(feature="cvera:" + wild, placement=placement))
    put(
        platform + "/biome_modifier/" + wild,
        dict(
            type=platform + ":add_features",
            biomes="#cvera:has_" + wild,
            features="cvera:" + wild,
            step="vegetal_decoration",
        ),
    )
tag(
    "item",
    "crops",
    ["#" + conventions + ":crops/" + key for key in biomes],
    conventions,
)
tag("item", "seeds", [p["seed"] for p in profiles], conventions)
tag("block", "crops", [p["block"] for p in profiles], "minecraft")
tag("block", "wild_crops", ["cvera:wild_" + k for k in biomes])
tag("item", "seeds", [p["seed"] for p in profiles])
tag("item", "field_harvest", [p["produce"] for p in profiles])


def owned(key):
    return key if ":" in key else "cvera:" + key


if modern:
    for model in (ROOT / "assets/cvera/models/item").rglob("*.json"):
        path = model.relative_to(ROOT / "assets/cvera/models/item")
        target = out / "assets/cvera/items" / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(
            json.dumps(
                {
                    "model": {
                        "type": "minecraft:model",
                        "model": "cvera:item/" + path.with_suffix("").as_posix(),
                    }
                }
            )
        )


for i, (key, icon, *_) in enumerate(MILESTONES):
    kitchen = key in {"soil", "kitchen", "first_meal"}
    if kitchen and modern:
        continue
    icon = owned(icon)
    display = {
        "title": {"translate": "advancements.cvera." + key},
        "description": {"translate": "advancements.cvera." + key + ".desc"},
        "icon": result(icon) if neo else item(icon),
        "frame": "challenge" if key == "ethanol" else "task",
        "show_toast": True,
        "announce_to_chat": False,
        "hidden": False,
    }
    if neo:
        display["icon"].pop("count", None)

    def inventory(*keys):
        return {
            "trigger": "minecraft:inventory_changed",
            "conditions": {"items": [{"items": list(keys)}]},
        }

    criteria = {"held": inventory(icon)}
    if key == "root":
        criteria = {"seed": inventory(*(p["seed"] for p in profiles))}
        display["background"] = (
            "minecraft:gui/advancements/backgrounds/stone"
            if modern
            else "minecraft:textures/block/oak_planks.png"
        )
    if key == "first_meal":
        criteria = {"meal": dict(trigger="minecraft:impossible")}
    if key == "kitchen":
        criteria["base"] = inventory("cvera:kitchen_base")
    data = {"display": display, "criteria": criteria}
    if i > 0:
        data["parent"] = "cvera:" + MILESTONES[i - 1][0]
    if key == "can":
        data["parent"] = "cvera:root"
    if kitchen:
        farmers(data)
    put(("advancement/" if neo else "advancements/") + key, data)
