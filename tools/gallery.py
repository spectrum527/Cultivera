"""Build the local evidence viewer from runClient screenshots and the game catalog."""

import base64
from catalog_data import read

import json
from pathlib import Path
from urllib.parse import quote

from packaged_lines import verify

# The full kitchen gallery is captured with the optional cooking integration.
VERSIONS = ("1.19.2", "1.20.1", "1.21.1")

BASE = Path(__file__).resolve().parents[1]
EVIDENCE = BASE / "build/evidence"
TEXTURES = BASE / "assets/cvera/textures"


def picture(path):
    return "data:image/png;base64," + base64.b64encode(path.read_bytes()).decode(
        "ascii"
    )


def data():
    names = json.loads((BASE / "assets/cvera/lang/en_us.json").read_text())
    machines = read("machines")
    items = [
        {
            "key": "creative",
            "zh": "创造栏",
            "en": "Creative inventory",
            "image": picture(TEXTURES / "item/grape.png"),
            "text": "只加载机电纪元与农夫乐事，检查基础机器、食材和包装物品。",
            "group": "总览",
        }
    ]
    for m in machines:
        key = m["id"]
        items.append(
            dict(
                key=key,
                zh=m["zh"],
                en=names["block.cvera." + key],
                text=m["description"],
                group=m["group"],
                supply=m["supply"],
                draw=m["fe_per_tick"],
                ticks=m["ticks"],
                image=picture(TEXTURES / f"block/{key}_active.png"),
            )
        )
    for i, entry in enumerate(items):
        filename = f"{i:02d}-{entry['key']}.png"
        entry["shot"] = filename
        for folder in ("client", "client-en"):
            for version in VERSIONS:
                path = EVIDENCE / folder / version / filename
                if not path.is_file() or path.read_bytes()[:8] != bytes.fromhex(
                    "89504e470d0a1a0a"
                ):
                    raise ValueError(f"Missing capture {path}")
    viewers = {}
    servers = {}
    for version in VERSIONS:
        runs = (EVIDENCE / "packaged" / version).glob("test-*/launch.log")
        for log in sorted(runs, key=lambda path: path.stat().st_mtime, reverse=True):
            body = log.read_text(errors="replace")
            if "Stopping server" not in body or "CVERA_PRODUCTION_FINISHED" not in body:
                continue
            try:
                verify(version, body)
            except RuntimeError:
                continue
            servers[version] = log.relative_to(EVIDENCE).as_posix()
            break
        for viewer in ("jei", "emi"):
            folder = EVIDENCE / "viewers" / version
            path = folder / (viewer + "-0.png")
            results = sorted(
                (folder / "runs").glob("*/result.json"),
                key=lambda item: item.stat().st_mtime,
            )
            for result in results:
                if json.loads(result.read_text())["viewer"] == viewer:
                    path = result.parent / (viewer + "-0.png")
            if path.exists():
                viewers[version + viewer] = quote(path.relative_to(EVIDENCE).as_posix())
    matrix = EVIDENCE / "verification/matrix.json"
    results = json.loads(matrix.read_text()) if matrix.exists() else []
    return {"items": items, "viewers": viewers, "servers": servers, "results": results}


if __name__ == "__main__":
    template = (BASE / "tools/gallery.html").read_text(encoding="utf8")
    content = json.dumps(data(), ensure_ascii=False, separators=(",", ":")).replace(
        "</", "<\\/"
    )
    (EVIDENCE / "index.html").write_text(
        template.replace("@EVIDENCE@", content), encoding="utf8"
    )
    print(EVIDENCE / "index.html")
