"""Stage only verified release jars. Check every download against the SHA-256 lock."""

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
        help="Machinera checkout with completed build and Forge reobfJar tasks",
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
    for mc in (*FD, "26.1.2", "26.2"):
        version, code = FD.get(mc, (None, None))
        loader = "forge" if mc in ("1.19.2", "1.20.1") else "neoforge"
        jar = f"mhera-{loader}-{mc}-3.2.5.jar"
        fd = f"FarmersDelight-{mc}-{version}.jar"
        for name in ([jar, fd] if version else [jar]):
            dest = cache / name
            if dest.is_file() and digest(dest) == checks[name]:
                print("Verified", name)
                continue
            tmp = cache / (name + ".part")
            if name == jar and args.machinera:
                shutil.copyfile(
                    args.machinera / "src" / loader / mc / "build/libs" / name, tmp
                )
            elif name != jar and args.farmer_dir:
                shutil.copyfile(args.farmer_dir / name, tmp)
            else:
                url = (
                    f"https://github.com/spectrum527/Machinera/releases/download/v3.2.5/{name}"
                    if name == jar
                    else "https://edge.forgecdn.net/files/" + code + "/" + name
                )
                with (
                    urllib.request.urlopen(url, timeout=90) as src,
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
