"""Check explicit CC BY-SA attribution and JSON syntax, including new untracked artwork."""

import json
from pathlib import Path

from wiki_book import validate_assets

assets = Path("assets")
ledger = (assets / "SOURCES.md").read_text(encoding="utf-8").splitlines()
entries = [line.split(" | ")[0][2:] for line in ledger if " | new | " in line]
actual = []
# Scan both brand/ and cvera/ without counting the top-level ledger itself.
for file in sorted(assets.glob("*/**/*")):
    if not file.is_file() or file.name.startswith("."):
        continue
    actual.append(file.relative_to(assets).as_posix())
    if file.suffix in {".json", ".mcmeta"}:
        json.loads(file.read_text(encoding="utf-8"))
if sorted(entries) != sorted(actual):
    raise SystemExit(
        f"Missing or stale assets (including duplicates): {set(entries) ^ set(actual)}"
    )
print(f"Validated {len(actual)} Cultivera asset sources.")

# Fail the normal build if a new item lacks its own page or generated articles have gone stale.
validate_assets()

# Verify animated fluid textures (still + flow + mcmeta) and sound definitions / bilingual subtitles.
from catalog_data import food_products, read, wine_grades
from fluid_palette import fluid_visuals

_, _liquids = food_products(read("foods"))
_drinks = read("drinks")
_visuals = fluid_visuals(_liquids, _drinks, wine_grades(_drinks))
for _fluid, (_style, _tint) in _visuals.items():
    for _variant in ("still", "flow"):
        _png = assets / f"cvera/textures/block/liquid/{_style}_{_variant}.png"
        _meta = _png.with_name(_png.name + ".mcmeta")
        if not _png.is_file() or not _meta.is_file():
            raise SystemExit(f"Missing animated fluid asset for {_fluid}: {_png} / {_meta}")
        if "animation" not in json.loads(_meta.read_text(encoding="utf-8")):
            raise SystemExit(f"Missing animation section in {_meta}")

_sounds = json.loads((assets / "cvera/sounds.json").read_text(encoding="utf-8"))
_locales = {
    lang: json.loads((assets / f"cvera/lang/{lang}.json").read_text(encoding="utf-8"))
    for lang in ("zh_cn", "en_us")
}
for _event, _entry in _sounds.items():
    for _clip in _entry["sounds"]:
        _ogg = assets / ("cvera/sounds/" + _clip.removeprefix("cvera:") + ".ogg")
        if not _ogg.is_file() or _ogg.read_bytes()[:4] != b"OggS":
            raise SystemExit(f"Missing or invalid Ogg audio for {_event}: {_ogg}")
    _sub = _entry["subtitle"]
    for _lang, _table in _locales.items():
        if not _table.get(_sub):
            raise SystemExit(f"Missing {_lang} subtitle {_sub} for sound {_event}")
print(f"Validated {len(_visuals)} animated fluids and {len(_sounds)} sound events.")
