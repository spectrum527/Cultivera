"""Verify cross-references, processing costs and the machine screens before packaging."""

import json
from collections import Counter

from catalog_data import SOURCE, food_products, read, unique, wine_grades


def require(ok, key):
    if not ok:
        raise ValueError(f"Invalid Cultivera data: {key}")


def load(name):
    return json.loads((SOURCE / (name + ".json")).read_text(encoding="utf8"))


def check_screens(machines):
    layouts = load("layouts")
    require(layouts.keys() == machines.keys(), "machine layout IDs")
    symbols = load("ingredients")
    for name, layout in layouts.items():
        pattern = machines[name]["craft"].split("/")
        require(
            len(pattern) == 3
            and all(len(r) == 3 and set(r) <= symbols.keys() for r in pattern),
            name,
        )
        width, height = layout["size"]
        occupied = set()
        counts = Counter()

        def reserve(role, x, y, w, h):
            require(0 <= x < x + w <= width and 16 <= y < y + h <= height, (name, role))
            area = {(i, j) for i in range(x, x + w) for j in range(y, y + h)}
            require(occupied.isdisjoint(area), (name, role, "overlap"))
            occupied.update(area)

        for slot in layout["slots"]:
            counts[slot["role"]] += slot["cols"] * slot["rows"]
            reserve(
                slot["role"],
                slot["x"] - 1,
                slot["y"] - 1,
                18 * slot["cols"],
                18 * slot["rows"],
            )
        for gauge in layout["gauges"]:
            reserve(gauge["role"], gauge["x"], gauge["y"], gauge["w"], gauge["h"])
        powered = name not in {"barrel", "iron_barrel"}
        require(counts["inventory"] == 27 and counts["hotbar"] == 9, name)
        require(
            counts["battery"] == int(powered) and counts["upgrade"] == 4 * powered, name
        )
        if name == "electric_pot":
            require(
                counts["ingredient"] == counts["remainder"] == 6
                and counts["holding"] == 1,
                name,
            )


def check_costs(machines, samples, drinks, liquids):
    def eu(machine):
        return int(machines[machine]["eu_per_tick"]) * int(machines[machine]["ticks"])

    def grow(item):
        return int(samples[item]["eu_per_tick"]) * int(
            machines["organic_chamber"]["ticks"]
        )

    for key in samples:
        require(
            grow(key) > 0
            and not key.startswith(
                ("minecraft:golden_", "minecraft:enchanted_golden_")
            ),
            key,
        )
    for crop in ("wheat", "wheat_seeds", "sugar_cane", "cactus"):
        require(8 * grow("minecraft:" + crop) > 400000, crop)
    for crop in read("crops"):
        for part in ("seed", "produce"):
            require("cvera:" + crop[part] in samples, crop[part])

    for name, drink in drinks.items():
        distilled = drink["route"] != "ferment"
        servings = 2 if distilled else 4
        recovered = 24 * servings * int(drink["ethanol_per_250"])
        spent = servings * eu("rectifier") + (eu("distiller") if distilled else 0)
        cultivation = 0
        for raw in drink["ingredients"].split():
            key, amount = raw.split("@")
            cultivation += grow(
                key.replace(":dried_tea_leaves", ":fresh_tea_leaves")
            ) * int(amount)
        # A farm can generate power, but using a powered chamber must consume more than it returns.
        require(0 < recovered - spent < cultivation, (name, "ethanol balance"))

    for sub in read("substitutions"):
        primary, alt = sub["primary"], sub["alternative"]
        require(
            sub["policy"] == "same_source_per_batch"
            and alt.split(":")[0] == sub["requires"],
            alt,
        )
        require(grow(primary) == grow(alt), (primary, alt))
        if sub["process"] == "brew":
            recipe = drinks[sub["recipe"].split("/")[-1]]
            require(primary + "@" + sub["count"] in recipe["ingredients"].split(), alt)
        else:
            recipe = liquids[sub["recipe"]]
            require(
                recipe["source"] == primary and recipe["count"] == int(sub["count"]),
                alt,
            )


def check_food(foods, liquids):
    effects = load("effects")
    expected = {k for k, f in foods.items() if f["has_effect"] == "1"}
    expected.update(key for key, item in liquids.items() if item["type"] == "porridge")
    require(effects.keys() == expected, "food effects")
    for key, entries in effects.items():
        if key in foods:
            require(int(foods[key]["portions"]) == 1, key)
        for effect in entries:
            require(("effect" in effect) != ("handler" in effect), key)
            require(
                1 <= effect.get("percent", 100) <= 100 and effect.get("ticks", 1) > 0,
                key,
            )
    for path in (SOURCE / "chemical_reaction").glob("*.json"):
        recipe = json.loads(path.read_text(encoding="utf8"))
        require(recipe["heat_tier"] == "none" and recipe["duration"] > 0, path)
        allowed = {
            "minecraft",
            "cvera",
            "mhera",
            "farmersdelight",
            *recipe["required_mods"],
        }
        for item in recipe["item_inputs"] + recipe["item_outputs"]:
            require(item["item"].split(":")[0] in allowed, path)
        for fluid in recipe["fluid_inputs"]:
            require(
                fluid["fluid"] == "minecraft:water" or fluid["fluid"] in liquids, path
            )


if __name__ == "__main__":
    machines = unique(read("machines"))
    foods = unique(read("foods"))
    drinks = unique(read("drinks"))
    cans, liquids = food_products(foods.values())
    wines = wine_grades(drinks.values())
    check_screens(machines)
    check_costs(machines, unique(read("samples")), drinks, unique(liquids))
    check_food(foods, unique(liquids))
    print(
        f"Checked {len(machines)} layouts, {len(cans)} cans, {len(liquids)} liquids and {len(wines)} wine grades."
    )
