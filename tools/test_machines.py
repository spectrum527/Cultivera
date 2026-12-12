"""Run the live network and machine extension fixtures, or capture a disposable client."""

import argparse
import os
from pathlib import Path
import shutil
import subprocess
import sys
import uuid

ROOT = Path(__file__).resolve().parents[1]
VERSIONS = {"1.20.1": ("forge", 3465), "1.19.2": ("forge", 3120), "1.21.1": ("neoforge", 3955)}


def run(mc, capture, language):
    loader, data_version = VERSIONS[mc]
    token = uuid.uuid4().hex[:12]
    folder = ROOT / "build" / "machine-qa" / token
    logs = (
        ROOT
        / "build"
        / "evidence"
        / (("client-en" if language == "en_us" else "client") if capture else "network")
        / mc
    )
    logs.mkdir(parents=True, exist_ok=True)
    mode = "client" if capture else "gameTestServer"
    task = "runClient" if capture else "runGameTestServer"
    home = folder / loader / mc / "run" / mode
    home.mkdir(parents=True, exist_ok=False)
    launch = [
        "./gradlew",
        "--offline",
        "--project-cache-dir",
        str(folder / "cache"),
        "-I",
        "tools/machine-tests.gradle",
        "-Pcvera.qa=true",
        "-Pcvera.machineRun=" + token,
    ]
    env = dict(os.environ)
    if capture:
        env["CVERA_CAPTURE"] = "1"
        launch.append("-Pcvera.capture=true")
        options = (
            f"version:{data_version}\nlang:{language}\nguiScale:3\n"
            "pauseOnLostFocus:false\nonboardAccessibility:false\ntutorialStep:none\n"
            "renderDistance:3\nsimulationDistance:5\nfullscreen:false\n"
            "maxFps:45\nenableVsync:false\nnarrator:0\nsoundCategory_master:0.0\n"
        )
        (home / "options.txt").write_text(options, encoding="utf-8")
    else:
        (home / "server.properties").touch()
    launch.append(f":{loader}:{mc}:{task}")
    log = folder / (task + ".log")
    print("Running", mc, log, flush=True)
    with log.open("w", encoding="utf-8") as out:
        result = subprocess.run(launch, cwd=ROOT, env=env, stdout=out, stderr=subprocess.STDOUT)
    text = log.read_text(encoding="utf-8", errors="replace")
    for line in text.splitlines():
        if any(
            mark in line
            for mark in ("CVERA ", "required tests passed", "error:", "failed!", "failed at ")
        ):
            print(line, flush=True)
    expected = (
        ["CVERA CAPTURE OK 14", "CVERA CAPTURE client control acknowledged"]
        if capture
        else ["CVERA LIVE NETWORK", "CVERA MACHINE SPI OK", "required tests passed"]
    )
    if result.returncode or not all(mark in text for mark in expected):
        return False
    if capture:
        shots = list((home / "screenshots/cvera").glob("*.png"))
        if len(shots) != 15 or any(p.stat().st_size < 1024 for p in shots):
            return False
        for file in shots:
            shutil.copy2(file, logs / file.name)
    shutil.copy2(log, logs / log.name)
    print("Evidence", logs, flush=True)
    return True


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--client", action="store_true", help="Open a development client in a new test directory"
    )
    parser.add_argument("--language", choices=["zh_cn", "en_us"], default="zh_cn")
    parser.add_argument("--mc", choices=VERSIONS)
    args = parser.parse_args()
    selected = [args.mc] if args.mc else VERSIONS
    passed = [run(mc, args.client, args.language) for mc in selected]
    sys.exit(0 if all(passed) else 1)
