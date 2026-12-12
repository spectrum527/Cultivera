"""Stage only verified release jars. Machinera is built separately from the matching source tree."""

import argparse
import hashlib
import shutil
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FD = {
    "1.19.2": ("1.2.4", "5051/241"),
    "1.20.1": ("1.3.4", "8765/179"),
    "1.21.1": ("1.3.4", "8765/184"),
}


def digest(file):
    return hashlib.sha256(file.read_bytes()).hexdigest()


def main():
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument(
        "--machinera",
        type=Path,
        help="Patched Machinera checkout with completed build and Forge reobfJar tasks",
    )
    args.add_argument(
        "--farmer-dir",
        type=Path,
        help="Use local original Farmer’s Delight jars instead of downloading",
    )
    args = args.parse_args()
    cache = ROOT / ".deps"
    cache.mkdir(exist_ok=True)
    checks = dict(
        line.split("=", 1)
        for line in (ROOT / "gradle/dependencies.properties").read_text().splitlines()
        if "=" in line
    )
    for mc, (version, code) in FD.items():
        loader = "neoforge" if mc == "1.21.1" else "forge"
        jar = f"mhera-{loader}-{mc}-3.1.0.jar"
        fd = f"FarmersDelight-{mc}-{version}.jar"
        for name in [jar, fd]:
            dest = cache / name
            if dest.is_file() and digest(dest) == checks[name]:
                print("Verified", name)
                continue
            tmp = cache / (name + ".part")
            if name == jar:
                if not args.machinera:
                    raise SystemExit("Missing patched Machinera. Specify --machinera.")
                shutil.copyfile(args.machinera / "src" / loader / mc / "build/libs" / name, tmp)
            elif args.farmer_dir:
                shutil.copyfile(args.farmer_dir / name, tmp)
            else:
                with (
                    urllib.request.urlopen(
                        "https://edge.forgecdn.net/files/" + code + "/" + name, timeout=90
                    ) as src,
                    tmp.open("wb") as target,
                ):
                    shutil.copyfileobj(src, target)
            if digest(tmp) != checks[name]:
                raise SystemExit(
                    f"Hash mismatch for {name}, got {digest(tmp)}. Existing files unchanged."
                )
            tmp.replace(dest)
            print("Staged", name)


if __name__ == "__main__":
    main()
