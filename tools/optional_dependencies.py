"""Fetch audited optional builds into the ignored .deps directory."""

import argparse
import hashlib
import json
import shutil
import re
import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CURIO = {
    "1.19.2": ("uUAY30IE", "8f0d645f03f5472a823597a1fe8369aedca89b67058f1cfa9786a0a04767afc6"),
    "1.20.1": ("IPQlZkz1", "1e817919a35b37cf30524aaec73f0ca5130452f23f168f844854df282eb8e51f"),
    "1.21.1": ("KJsZIQrT", "5ae6703ac25a5cfb138ce34924799b642021c8109aacef578e899e8591d67a3e"),
    "26.1.2": ("dRnRThvD", "ea1e92cd9dbfb93d2d363e2aced406a1749a4ed3e47bf06cce463903a99fd267"),
    "26.2": ("BI7D0sbK", "5cb4a8b45301c5c32279ad80c24d4da8ebcd9879b140ffdb3057fc7c331b8500"),
}


def obtain(mc, name):
    target = ROOT / ".deps" / f"{name}-{mc}.jar"
    target.parent.mkdir(exist_ok=True)
    if name in ("jade", "wthit", "top"):
        script = (ROOT / "gradle/probes.gradle").read_text()
        scope = script.split(f"'{mc}': [", 1)[1].split("\n    ],", 1)[0]
        slug, version, expected = re.search(
            rf"{name}: \['([^']+)', '([^']+)', '([0-9a-f]+)'\]", scope
        ).groups()
        base = (
            Path.home() / ".gradle/caches/modules-2/files-2.1/maven.modrinth" / slug / version
        )
        cached = next(base.glob(f"*/{slug}-{version}.jar"), None)
        source = f"https://api.modrinth.com/maven/maven/modrinth/{slug}/{version}/{slug}-{version}.jar"
        digest = hashlib.sha256
    elif name == "badpackets":
        pinned = json.loads((ROOT / "tools/badpackets-lock.json").read_text())[mc]
        source, expected, digest, cached = (
            pinned["url"],
            pinned["sha512"],
            hashlib.sha512,
            None,
        )
    elif name == "curios":
        version, expected = CURIO[mc]
        source = f"https://api.modrinth.com/maven/maven/modrinth/curios/{version}/curios-{version}.jar"
        base = (
            Path.home() / ".gradle/caches/modules-2/files-2.1/maven.modrinth/curios" / version
        )
        cached = next(base.glob(f"*/curios-{version}.jar"), None)
        digest = hashlib.sha256
    else:
        pinned = json.loads((ROOT / "tools/kaleidoscope-lock.json").read_text())[mc][name]
        source, expected, digest, cached = (
            pinned["url"],
            pinned["sha512"],
            hashlib.sha512,
            None,
        )
    if target.exists():
        if digest(target.read_bytes()).hexdigest() != expected:
            raise RuntimeError(f"Unexpected file at {target}. Refusing to replace it.")
        return target
    with tempfile.TemporaryDirectory(dir=target.parent) as temp:
        staged = Path(temp) / "dependency.jar"
        if cached:
            shutil.copyfile(cached, staged)
        else:
            subprocess.run(
                [
                    "curl",
                    "--fail",
                    "--location",
                    "--retry",
                    "2",
                    "--silent",
                    "--show-error",
                    "--proto",
                    "=https",
                    "--max-time",
                    "90",
                    "--output",
                    str(staged),
                    source,
                ],
                check=True,
            )
        if digest(staged.read_bytes()).hexdigest() != expected:
            raise RuntimeError(f"Invalid checksum for {source}")
        staged.rename(target)
    return target


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("targets", nargs="*", default=list(CURIO))
    for mc in parser.parse_args().targets:
        if mc not in CURIO:
            raise SystemExit(f"Unsupported target {mc}")
        names = ["curios", "jade", "top", "wthit", "badpackets"]
        if mc in ("1.20.1", "1.21.1"):
            names += ["cookery", "tavern"]
        for name in names:
            print(obtain(mc, name))
