"""Launch a fresh client to verify live recipe counts, two reloads and optional transfer.

Run after the normal dependencies are cached. Examples:
    python3 tools/test_viewers.py 1.20.1 both --wikiera --transfer
    python3 tools/test_viewers.py 1.21.1 emi

JEI needs .deps/mezz_config-<Modrinth ID>.jar on 1.x and 26.1.2. The 26.2 pin bundles it.
Use --mezz-config or --wikiera-jar to supply an external dependency without copying it.
No worlds, mods or options from an installed game are changed.
"""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import uuid

ROOT = Path(__file__).resolve().parents[1]
# Loader, data pack format, data version, JEI, EMI and MezzConfig.
TARGETS = {
    "1.19.2": ("forge", 10, 3120, "yr59GtS6", "lvh62wOB", "oMKjSl9g"),
    "1.20.1": ("forge", 15, 3465, "8v3RFqan", "Axuu9I9R", "eqVRAF1i"),
    "1.21.1": ("neoforge", 48, 3955, "lDv3cHMp", "5sIPA1To", "20M07wi0"),
    "26.1.2": ("neoforge", 101, 4790, "dptdI3yM", "N2tHzL14", "DbkwO49N"),
    "26.2": ("neoforge", 107, 4903, "lU7Sz0zI", "jlaivqox", None),
}
BUTTON = {"jei": (87, -57), "emi": (88, -42)}


def require(file):
    if not file.is_file():
        raise FileNotFoundError(file)
    return file.resolve()


def viewer_jar(plugin, pin):
    local = ROOT / ".deps" / f"{plugin}-{pin}.jar"
    if local.is_file():
        return local
    if plugin == "emi" and pin in ("N2tHzL14", "jlaivqox"):
        plugin = "TfSvU3a3"
    home = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
    folder = home / "caches/modules-2/files-2.1/maven.modrinth" / plugin / pin
    jars = list(folder.glob(f"*/{plugin}-{pin}.jar"))
    if len(jars) != 1:
        raise FileNotFoundError(f"Run the normal Gradle build first, or supply {local}")
    return jars[0]


def run(args, plugin):
    mc = args.minecraft
    loader, fmt, data, jei, emi, mezz = TARGETS[mc]
    jar = viewer_jar(plugin, jei if plugin == "jei" else emi)
    token = uuid.uuid4().hex[:12]
    folder = ROOT / "build/viewer-qa" / token
    home = folder / loader / mc / "run/client"
    home.mkdir(parents=True, exist_ok=False)
    command = [
        "./gradlew",
        "--offline",
        "--project-cache-dir",
        str(folder / "project-cache"),
        "-I",
        "tools/viewer-tests.gradle",
        "-Pcvera.qa=true",
        "-Pcvera.viewerRun=" + token,
        f"-Pcvera.{plugin}={jar}",
    ]
    if args.standalone:
        command.append("-Pcvera.omit=farmersdelight")
    if plugin == "jei" and mezz:
        config = require(args.mezz_config or ROOT / ".deps" / f"mezz_config-{mezz}.jar")
        command.append(f"-Pcvera.mezz_config={config}")
    wiki = args.wikiera or args.wikiera_jar is not None
    if wiki:
        library = require(
            args.wikiera_jar
            or ROOT.parent
            / f"WikiEra/src/{loader}/{mc}/build/libs/wikiera-{loader}-{mc}-3.2.5.jar"
        )
        command.append(f"-Pcvera.wikiera={library}")
    command.append(f":{loader}:{mc}:runClient")
    x, y = args.offset or BUTTON[plugin]
    pack = {"description": "Cvera viewer test"}
    if mc.startswith("26."):
        pack.update(min_format=[fmt, 1], max_format=[fmt, 1])
        (home / "config").mkdir()
        (home / "config/neoforge-client.toml").write_text("showLoadWarnings = false\n")
    else:
        pack["pack_format"] = fmt
    env = dict(
        os.environ,
        CVERA_VIEWER=plugin,
        CVERA_PACK=json.dumps({"pack": pack}),
        CVERA_WIKI=str(int(wiki)),
        CVERA_TRANSFER=str(int(args.transfer)),
        CVERA_CLICK_X=str(x),
        CVERA_CLICK_Y=str(y),
    )
    options = (
        f"version:{data}\nlang:{args.language}\nguiScale:2\n"
        "onboardAccessibility:false\ntutorialStep:none\npauseOnLostFocus:false\n"
        "renderDistance:3\nsimulationDistance:5\nfullscreen:false\n"
        "maxFps:45\nenableVsync:false\nnarrator:0\nsoundCategory_master:0.0\n"
    )
    (home / "options.txt").write_text(options, encoding="utf-8")
    log = folder / f"{plugin}-{mc}.log"
    print(f"Testing {plugin} on {mc}. Log at {log}", flush=True)
    with log.open("w", encoding="utf-8") as out:
        result = subprocess.run(
            command, env=env, cwd=ROOT, stdout=out, stderr=subprocess.STDOUT
        )
    body = log.read_text(encoding="utf-8", errors="replace")
    for line in body.splitlines():
        if "CVERA " in line or "error:" in line:
            print(line, flush=True)
    counts = [
        int(n) for n in re.findall(r"CVERA VIEWER \w+ round [012] matched (\d+) recipes", body)
    ]
    initial = 80 if mc == "1.19.2" else 84
    if args.standalone:
        initial -= 14
    files = sorted((home / "screenshots/viewer").glob(f"{plugin}-*.png"))
    ok = (
        result.returncode == 0
        and "CVERA VIEWER FAILED" not in body
        and not re.search(r"/(?:ERROR|FATAL)\].*(?:cvera|cultivera)", body, re.I)
        and (
            not args.standalone
            or not re.search(r"/(?:ERROR|FATAL)\].*farmersdelight", body, re.I)
        )
        and "NoClassDefFoundError: vectorwing/" not in body
        and f"CVERA VIEWER OK {plugin}" in body
        and counts == [initial, initial - 2, initial]
        and (not args.transfer or f"CVERA TRANSFER OK {plugin}" in body)
        and (not wiki or body.count("CVERA WIKIERA OK") == 3)
        and len(files) == (5 if args.transfer else 3)
        and all(f.stat().st_size > 1024 for f in files)
    )
    if not ok:
        print(
            f"Incomplete viewer check. Inspect {log} and {home}/screenshots/viewer",
            file=sys.stderr,
        )
        return False
    evidence = ROOT / "build/evidence/viewers" / mc / "runs" / token
    evidence.mkdir(parents=True)
    for file in files + [log]:
        shutil.copy2(file, evidence / file.name)
    summary = dict(
        viewer=plugin,
        minecraft=mc,
        recipes=counts,
        transfer=args.transfer,
        farmersdelight=not args.standalone,
        wikiera=wiki,
        screens={f.name: hashlib.sha256(f.read_bytes()).hexdigest() for f in files},
    )
    (evidence / "result.json").write_text(
        json.dumps(summary, indent=2) + "\n", encoding="utf-8"
    )
    print("Verified", evidence, flush=True)
    return True


if __name__ == "__main__":
    cli = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter
    )
    cli.add_argument("minecraft", choices=TARGETS)
    cli.add_argument("--standalone", action="store_true", help="Run without Farmer's Delight")
    cli.add_argument("viewer", choices=("jei", "emi", "both"))
    cli.add_argument("--language", default="zh_cn", choices=("zh_cn", "en_us"))
    cli.add_argument("--mezz-config", type=Path)
    cli.add_argument(
        "--wikiera", action="store_true", help="Test live Wikiera SPI lookups on every reload"
    )
    cli.add_argument("--wikiera-jar", type=Path)
    cli.add_argument(
        "--transfer", action="store_true", help="Also click the shaper recipe transfer button"
    )
    cli.add_argument(
        "--offset",
        type=int,
        nargs=2,
        metavar=("X", "Y"),
        help="Viewer transfer button center relative to the GUI center in scaled pixels",
    )
    args = cli.parse_args()
    if args.minecraft.startswith("26."):
        args.standalone = True
    selected = ["jei", "emi"] if args.viewer == "both" else [args.viewer]
    results = [run(args, plugin) for plugin in selected]
    sys.exit(0 if all(results) else 1)
