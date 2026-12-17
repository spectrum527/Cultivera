"""Run a fresh native GameTest with only the named optional dependencies enabled."""

import argparse
import os
import uuid
import subprocess
import sys
from optional_dependencies import ROOT, obtain


def run(
    mc,
    flags,
    scenario=None,
    migration=None,
    copy_world=None,
    snapshot=None,
    client=False,
    standalone=False,
):
    if "wthit" in flags:
        flags = [*flags, "badpackets"]
    modern = mc.startswith("26.")
    standalone = standalone or modern
    loader = "neoforge" if modern or mc == "1.21.1" else "forge"
    scenario = scenario or mc.replace(".", "") + "-" + ("-".join(sorted(flags)) or "base")
    if client:
        scenario += "-client"
    if standalone:
        scenario += "-" + uuid.uuid4().hex[:8]
    if mc not in ("1.20.1", "1.21.1") and (set(flags) & {"cookery", "tavern"}):
        raise ValueError(f"No Kaleidoscope fixtures for {mc}")
    where = ROOT / "build/optional-qa" / scenario
    where.mkdir(parents=True, exist_ok=True)
    command = [
        "./gradlew",
        "--offline",
        "--project-cache-dir",
        str(where / "project-cache"),
        "-I",
        "tools/optional-tests.gradle",
        "-Pcvera.qa=true",
        "-Pcvera.scenario=" + scenario,
    ]
    if standalone:
        command.append("-Pcvera.omit=farmersdelight")
    for flag in sorted(flags):
        if flag == "ecolera":
            jars = list(
                (ROOT.parent / "Ecolera/src" / loader / mc / "build/libs").glob(
                    f"ecera-{loader}-{mc}-4.1.0.jar"
                )
            )
            if len(jars) != 1:
                raise ValueError("Build the matching Ecolera release JAR first")
            jar = jars[0]
        else:
            jar = obtain(mc, flag)
        command.append(f"-Pcvera.{flag}={jar}")
    if snapshot:
        command.append("-Pcvera.snapshot=" + snapshot)
    if migration:
        command.append("-Pcvera.migration=" + migration)
    command.append(f":{loader}:{mc}:" + ("runClient" if client else "runGameTestServer"))
    run_dir = where / loader / mc / "run" / ("client" if client else "gameTestServer")
    run_dir.mkdir(parents=True, exist_ok=True)
    env = dict(os.environ)
    if client:
        if standalone:
            env["CVERA_BASE_CAPTURE"] = "1"
            if {"jade", "wthit", "top"} & set(flags):
                env["CVERA_PROBE_CAPTURE"] = "1"
        if modern:
            (run_dir / "config").mkdir(exist_ok=True)
            (run_dir / "config/fml.toml").write_text("disableConfigWatcher = true\n")
            (run_dir / "config/neoforge-client.toml").write_text("showLoadWarnings = false\n")
        (run_dir / "options.txt").write_text(
            "lang:zh_cn\npauseOnLostFocus:false\nguiScale:3\nrenderDistance:3\nsimulationDistance:5\nsoundCategory_master:0.0\nonboardAccessibility:false\nfullscreen:false\noverrideWidth:800\noverrideHeight:500\n"
        )
    else:
        (run_dir / "server.properties").touch(exist_ok=True)
    if copy_world:
        import shutil

        shutil.copytree(
            copy_world, run_dir / "world", ignore=shutil.ignore_patterns("session.lock")
        )
    log = where / "launch.log"
    print(log, flush=True)
    with log.open("w", encoding="utf-8") as out:
        proc = subprocess.run(command, env=env, cwd=ROOT, stdout=out, stderr=subprocess.STDOUT)
    lines = log.read_text(errors="replace").splitlines()
    for line in lines:
        if "CVERA " in line or "required tests passed" in line or "error:" in line:
            print(line, flush=True)
    evidence = {
        "wthit": "Initializing common plugin cvera:process",
        "jade": "com.cultivera.cvera.compat.probe.JadeProcess",
        "top": "Cultivera process probe registered with The One Probe",
    }
    for mod, evidence_line in evidence.items():
        if mod in flags and not any(evidence_line in line for line in lines):
            print("Missing evidence for", mod, flush=True)
            return 1
    if "wthit" in flags and (
        not any("Initializing common plugin mhera:devices" in line for line in lines)
        or any(
            "ClassCastException" in line or "[WTHIT] Error creating instance" in line
            for line in lines
        )
    ):
        print("A WTHIT provider failed to start", flush=True)
        return 1
    if standalone:
        markers = (
            ["CVERA BASE CLIENT OK"] if client else ["CVERA BASE OK", "required tests passed"]
        )
        if client and "CVERA_PROBE_CAPTURE" in env:
            markers.append("CVERA PROBE CAPTURE OK")
        if not client and modern:
            markers.append("CVERA PROBE OK")
        if "curios" in flags:
            markers.append("CVERA CURIOS PASS")
            if client and "CVERA_PROBE_CAPTURE" not in env:
                markers.append("CVERA FLASK CAPTURE OK")
        if not client and "ecolera" in flags:
            markers.extend(["CVERA CULTURE PASS", "CVERA FERMENTER PASS"])
        diagnostics = [line for line in lines if "/ERROR]" in line or "/FATAL]" in line]
        # TOP logs its first config file creation at FATAL on some loaders.
        notice = (
            "[mc.th.TheOneProbe/CORE]: theoneprobe config just got changed on the file system!"
        )
        errors = [
            line for line in diagnostics if not ("top" in flags and line.endswith(notice))
        ]
        if len(errors) != len(diagnostics):
            print("The One Probe reported a configuration change, see", log)
        if (
            proc.returncode
            or not all(any(m in line for line in lines) for m in markers)
            or errors
        ):
            print(*errors[:4], sep="\n")
            print("Missing optional checks or unexpected error", log)
            return 1
        return 0
    if client:
        return int(
            bool(proc.returncode) or not any("CVERA CLIENT PASS" in line for line in lines)
        )
    if (
        proc.returncode
        or not any("CVERA OPTIONAL PASS" in line for line in lines)
        or not any("required tests passed" in line for line in lines)
        or migration
        and sum("CVERA MIGRATION PASS" in line for line in lines) != 2
    ):
        print("\n".join(lines[-20:]), flush=True)
        return 1
    return 0


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mc", choices=["1.19.2", "1.20.1", "1.21.1", "26.1.2", "26.2"])
    parser.add_argument("mods", nargs="*")
    parser.add_argument("--client", action="store_true")
    parser.add_argument(
        "--standalone",
        action="store_true",
        help="Exercise the base installation without Farmer's Delight",
    )
    args = parser.parse_args()
    if set(args.mods) - {"curios", "cookery", "tavern", "ecolera", "jade", "top", "wthit"}:
        parser.error("Unknown optional mod")
    sys.exit(
        run(args.mc, sorted(set(args.mods)), client=args.client, standalone=args.standalone)
    )
