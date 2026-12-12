"""Verify a live Wikiera index and open representative entries in a disposable client."""

import argparse
import os
from pathlib import Path
import shutil
import subprocess
import uuid

from test_viewers import ROOT, TARGETS, require


def run(args):
    mc = args.mc
    loader, _, version, *_ = TARGETS[mc]
    lib = require(
        args.wikiera
        or ROOT.parent
        / f"WikiEra/src/{loader}/{mc}/build/libs/wikiera-{loader}-{mc}-3.2.5.jar"
    )
    run_id = "wiki-" + uuid.uuid4().hex[:12]
    folder = ROOT / "build/machine-qa" / run_id
    home = folder / loader / mc / "run/client"
    home.mkdir(parents=True)
    (home / "options.txt").write_text(
        f"version:{version}\nlang:{args.language}\nguiScale:2\n"
        "onboardAccessibility:false\ntutorialStep:none\npauseOnLostFocus:false\n"
        "renderDistance:3\nsimulationDistance:5\nfullscreen:false\n"
        "maxFps:45\nenableVsync:false\nnarrator:0\nsoundCategory_master:0.0\n",
        encoding="utf8",
    )
    cmd = [
        "./gradlew",
        "--offline",
        "--project-cache-dir",
        str(folder / "cache"),
        "-I",
        "tools/machine-tests.gradle",
        "-I",
        "tools/wiki-tests.gradle",
        "-Pcvera.qa=true",
        "-Pcvera.capture=true",
        "-Pcvera.machineRun=" + run_id,
        f"-Pcvera.wikiera={lib}",
    ]
    if args.standalone:
        cmd.append("-Pcvera.omit=farmersdelight")
    if mc.startswith("26."):
        (home / "config").mkdir()
        (home / "config/neoforge-client.toml").write_text("showLoadWarnings = false\n")
    if args.full:
        for name in ("cookery", "tavern"):
            jar = require(ROOT / ".deps" / f"{name}-{mc}.jar")
            cmd.append(f"-Pcvera.{name}={jar}")
    cmd.append(f":{loader}:{mc}:runClient")
    log = folder / "wiki.log"
    print("Testing", mc, args.language, log, flush=True)
    with log.open("w", encoding="utf8") as stream:
        result = subprocess.run(
            cmd,
            cwd=ROOT,
            env=dict(os.environ, CVERA_WIKI_CAPTURE="1"),
            stdout=stream,
            stderr=subprocess.STDOUT,
        )
    text = log.read_text(errors="replace")
    marker = (
        "CVERA WIKI PASS "
        + (
            "268 items 11"
            if args.full
            else "125 items 7" if args.standalone else "188 items 9"
        )
        + " captures "
        + args.language
    )
    shots = list((home / "screenshots/wiki").glob("*.png"))
    if (
        result.returncode
        or marker not in text
        or len(shots) != (11 if args.full else 7 if args.standalone else 9)
    ):
        raise SystemExit(f"Missing Wikiera coverage, see {log}")
    out = (
        ROOT
        / "build/evidence/wiki"
        / mc
        / args.language
        / ("full" if args.full else "standalone" if args.standalone else "base")
    )
    out.mkdir(parents=True, exist_ok=True)
    for path in [log, *shots]:
        shutil.copy2(path, out / path.name)
    print(marker, out)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mc", choices=TARGETS, default="1.20.1")
    parser.add_argument("--wikiera", type=Path)
    parser.add_argument("--language", choices=["zh_cn", "en_us"], default="zh_cn")
    parser.add_argument(
        "--full",
        action="store_true",
        help="Include audited Cookery and Tavern jars in .deps",
    )
    parser.add_argument(
        "--standalone", action="store_true", help="Check only the registered base items"
    )
    args = parser.parse_args()
    if args.mc.startswith("26."):
        args.standalone = True
    if args.full and (args.standalone or args.mc == "1.19.2"):
        parser.error("The two optional mods are unavailable for this Minecraft version")
    run(args)
