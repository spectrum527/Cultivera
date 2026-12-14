"""Compile the built-in profiles and merge extension providers."""

import argparse
import collections
import json
import re
import shutil
from decimal import Decimal
from pathlib import Path

from catalog_data import SOURCE, VERSIONS, food_products, read, unique, wine_grades
from fluid_palette import fluid_visuals

PARTS = SOURCE / "parts"


def meta(kind, key, mod="cvera"):
    return dict(kind=kind, id=key, requires=[mod], schema=1)


def nutrition(row):
    return {
        "hunger": int(row["hunger"]),
        "saturation_tenths": int(Decimal(str(row["saturation"])) * 10),
    }


def defaults():
    machines = unique(read("machines"))
    samples = unique(read("samples"))
    foods = read("foods")
    drinks = read("drinks")
    cans, liquids = food_products(foods)
    by_source = unique(cans, "source")
    wines = wine_grades(drinks)
    effects = json.loads((SOURCE / "effects.json").read_text(encoding="utf-8"))
    result = dict(
        profiles=[],
        versions={},
        effects={},
        external=[],
        mashes={},
        machines=[],
        substitutions=read("substitutions"),
        rules=json.loads((SOURCE / "profile.schema.json").read_text())["definitions"],
    )
    add = result["profiles"].append
    for key, row in machines.items():
        result["machines"].append(
            dict(
                id="cvera:" + key,
                supply=row["supply"],
                ticks=int(row["ticks"]),
                reserve=int(row["reserve"]),
                fe_per_tick=int(row["fe_per_tick"]),
            )
        )

    for key, row in samples.items():
        profile = meta(
            "sample", "cvera:sample/" + key.replace(":", "/"), key.split(":")[0]
        )
        profile.update(
            input=key,
            fe_per_tick_per_copy=int(row["fe_per_tick"]),
            water_mb=250,
            booster_mb=100,
            ticks=int(machines["organic_chamber"]["ticks"]),
            outputs=[1, 3],
            preserve_sample=True,
        )
        if key in ("minecraft:torchflower_seeds", "minecraft:pitcher_pod"):
            result["versions"][profile["id"]] = VERSIONS[1:]
        add(profile)

    processes = collections.defaultdict(list)
    for row in liquids:
        source = row["source"]
        if row["type"] == "porridge":
            add(
                dict(
                    meta("porridge", row["id"], source.split(":")[0]),
                    grain=dict(item=source, count=row["count"]),
                    water_mb=row["water"],
                    amount_mb=row["output_mb"],
                    fluid=row["id"],
                    bowl=row["package"],
                    nutrition=nutrition(row),
                    effect=effects[row["id"]][0]["effect"],
                    duration=effects[row["id"]][0]["ticks"],
                )
            )
        elif source:
            machine = (
                "cvera:juicer" if row["type"] == "juice" else "cvera:food_processor"
            )
            processes[source].append(
                dict(
                    machine=machine,
                    count=row["count"],
                    water_mb=row["water"],
                    fluid=row["id"],
                    amount_mb=row["output_mb"],
                    bottle=row["package"],
                )
            )
        else:
            # Tavern berry juice can arrive by pipe. It has no zero-input pressing recipe.
            result["external"].append(
                dict(fluid=row["id"], filled=row["package"], **nutrition(row))
            )

    for row in foods:
        key = row["id"]
        profile = meta("food", "cvera:food/" + key.replace(":", "/"), key.split(":")[0])
        profile.update(
            input=key,
            nutrition=nutrition(row),
            process=processes[key],
            effect="cvera:none",
        )
        if key in by_source:
            profile["can"] = by_source[key]["id"]
        if row["return_item"]:
            profile["remainder"] = row["return_item"]
        if key in effects:
            profile["effect"] = profile["id"]
            result["effects"][profile["id"]] = effects[key]
        add(profile)

    for row in drinks:
        key = "cvera:wine/" + row["id"]
        distilled = row["route"] != "ferment"
        grades = []
        for wine in (w for w in wines if w["id"].startswith(key + "/")):
            grade = dict(bottle=wine["bottle"], duration=wine["buff_ticks"])
            if distilled:
                grade.update(input=wine["barrel_product"], output=wine["id"])
            else:
                grade.update(fluid=wine["id"])
            grades.append(grade)
        recipe = meta("distillation" if distilled else "brew", key, row["requires"])
        recipe.update(
            grades=grades,
            buff="cvera:buff/" + row["id"],
            ethanol_mb_per_250=int(row["ethanol_per_250"]),
        )
        items = [
            dict(item=s.split("@")[0], count=int(s.split("@")[1]))
            for s in row["ingredients"].split()
        ]
        for ingredient in items:
            mod = ingredient["item"].split(":")[0]
            if mod not in {"cvera", "minecraft"} and mod not in recipe["requires"]:
                recipe["requires"].append(mod)
        if distilled:
            still = machines["distiller"]
            recipe.update(
                input_mb=1000,
                output_mb=500,
                ticks=int(still["ticks"]),
                fe_per_tick=int(still["fe_per_tick"]),
            )
            if row["route"] == "mash":
                result["mashes"][key] = items
        else:
            recipe.update(water_mb=1000, output_mb=1000, ingredients=items)
        add(recipe)
    return result


def generate(output):
    catalog = defaults()
    services = collections.defaultdict(set)
    for part in sorted(PARTS.glob("*/*.json")):
        data = json.loads(part.read_text(encoding="utf-8"))
        if part.name == "services.json":
            for service, names in data.items():
                for name in [service, *names]:
                    if not re.fullmatch(
                        r"[A-Za-z_$][A-Za-z0-9_$]*(?:\.[A-Za-z_$][A-Za-z0-9_$]*)+", name
                    ):
                        raise ValueError(f"Invalid service class in {part}: {name}")
                overlap = services[service].intersection(names)
                if overlap or len(set(names)) != len(names):
                    raise ValueError(f"Duplicate providers for {service} in {part}")
                services[service].update(names)
        else:
            catalog["profiles"].extend(data if isinstance(data, list) else [data])
    seen = set()
    for entry in catalog["profiles"]:
        if entry["id"] in seen or entry["kind"] not in catalog["rules"]:
            raise ValueError("Invalid or duplicate profile " + entry["id"])
        seen.add(entry["id"])
    for service, names in services.items():
        path = output / "META-INF/services" / service
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(
            "".join(name + "\n" for name in sorted(names)), encoding="utf-8"
        )
    (output / "cvera").mkdir(parents=True, exist_ok=True)
    (output / "cvera/catalog.json").write_text(
        json.dumps(catalog, sort_keys=True, ensure_ascii=False, separators=(",", ":"))
        + "\n",
        encoding="utf-8",
    )
    _, liquids = food_products(read("foods"))
    drinks = read("drinks")
    wines = wine_grades(drinks)
    (output / "cvera/fluid_visuals.json").write_text(
        json.dumps(
            fluid_visuals(liquids, drinks, wines),
            sort_keys=True,
            ensure_ascii=False,
            separators=(",", ":"),
        )
        + "\n",
        encoding="utf-8",
    )
    # Keep the optional recipe outside data/*/chemical_reaction, which Machinera scans unconditionally.
    shutil.copyfile(
        SOURCE / "chemical_reaction/knead_cookery.json",
        output / "cvera/knead_cookery.json",
    )
    shutil.copyfile(SOURCE / "layouts.json", output / "cvera_layouts.json")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    generate(parser.parse_args().output)
