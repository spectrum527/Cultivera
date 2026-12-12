"""Shared inputs for the packaged catalog, recipes, asset generator and tests."""

import csv
from pathlib import Path

SOURCE = Path(__file__).resolve().parents[1] / "src/datagen"
VERSIONS = ("1.19.2", "1.20.1", "1.21.1", "26.1.2", "26.2")
TAVERN = "kaleidoscope_tavern"
# Stable registry suffix, display names and effect duration in ascending barrel order.
GRADES = (
    ("young", "标准", "Standard", 600),
    ("aged", "佳品", "Premium", 900),
    ("reserve", "典藏", "Reserve", 1200),
)


def read(name):
    with (SOURCE / "catalog" / (name + ".csv")).open(
        encoding="utf8", newline=""
    ) as stream:
        rows = list(csv.DictReader(stream))
    if not rows or any(None in row or None in row.values() for row in rows):
        raise ValueError(f"Empty or malformed catalog table: {name}")
    return rows


def unique(rows, key="id"):
    result = {}
    for row in rows:
        if row[key] in result:
            raise ValueError(f"Duplicate {key}: {row[key]}")
        result[row[key]] = row
    return result


def food_products(foods):
    """Derive both the internal IDs and the item models from the same portion rules."""
    cans, liquids = [], []
    for food in foods:
        key = food["id"]
        path = key.replace(":", "/")
        if food["canning"] == "1":
            cans.append(
                dict(id="cvera:can/" + path, zh=food["zh"] + "罐头", source=key)
            )
        count = int(food["portions"])
        for kind in ("juice", "sauce"):
            if not food[kind]:
                continue
            item = kind + "/" + path
            imported = kind == "juice" and key.startswith(TAVERN + ":")
            liquids.append(
                dict(
                    id=key + "_juice" if imported else "cvera:" + item,
                    zh=food[kind],
                    type=kind,
                    source=key,
                    count=count,
                    water=int(food["water"]) if kind == "juice" else 0,
                    output_mb=250,
                    package="cvera:bottle/" + item,
                    hunger=min(20, int(food["hunger"]) * count),
                    saturation=min(
                        20, max(1, round(float(food["saturation"]) * count, 1))
                    ),
                )
            )
    # These two external juices are accepted by pipes. They have no pressing recipe.
    by_id = unique(liquids)
    for berry in ("sweet_berries", "glow_berries"):
        base = by_id["cvera:juice/minecraft/" + berry]
        liquids.append(
            dict(
                base,
                id=TAVERN + ":" + berry + "_juice",
                source="",
                count=0,
                package="cvera:bottle/juice/" + TAVERN + "/" + berry,
            )
        )
    for row in read("porridge"):
        liquids.append(
            dict(
                id="cvera:porridge/" + row["id"],
                zh=row["zh"],
                type="porridge",
                source=row["grain"],
                count=2,
                water=500,
                output_mb=500,
                package="cvera:bowl/" + row["id"] + "_porridge",
                hunger=int(row["hunger"]),
                saturation=float(row["saturation"]),
            )
        )
    unique(cans)
    unique(liquids)
    unique(liquids, "package")
    return cans, liquids


def wine_grades(drinks):
    wines = []
    for drink in drinks:
        route = drink["route"]
        for grade, label, english, ticks in GRADES:
            path = drink["id"] + "/" + grade
            product = "cvera:wine/" + path
            if route == "mash":
                product = "cvera:mash/" + path
            elif route != "ferment":
                product = "cvera:wine/" + route + "/" + grade
            wines.append(
                dict(
                    id="cvera:wine/" + path,
                    zh=drink["zh"] + "（" + label + "）",
                    grade_en=english,
                    bottle="cvera:bottle/wine/" + path,
                    barrel_product=product,
                    buff_ticks=ticks,
                )
            )
    unique(wines)
    unique(wines, "bottle")
    return wines
