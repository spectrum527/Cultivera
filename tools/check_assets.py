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
