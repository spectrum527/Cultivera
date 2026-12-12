"""Run a fresh native GameTest with only the named optional dependencies enabled."""

import argparse
import subprocess
import sys
from optional_dependencies import ROOT, obtain


def run(mc, flags, scenario=None, migration=None, copy_world=None, snapshot=None, client=False):
    if "wthit" in flags:
        flags = [*flags, "badpackets"]
    loader = "neoforge" if mc == "1.21.1" else "forge"
    scenario = scenario or mc.replace(".", "") + "-" + ("-".join(sorted(flags)) or "base")
    if client:
        scenario += "-client"
    if mc == "1.19.2" and (set(flags) & {"cookery", "tavern"}):
        raise ValueError("Kaleidoscope does not support 1.19.2")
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
    for flag in sorted(flags):
        if flag == "ecolera":
            jars = list(
                (ROOT.parent / "Ecolera/src" / loader / mc / "build/libs").glob(
                    f"ecera-{loader}-{mc}-3.1.0.jar"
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
    if client:
        (run_dir / "options.txt").write_text(
            "onboardAccessibility:false\nfullscreen:false\noverrideWidth:800\noverrideHeight:500\n"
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
        proc = subprocess.run(command, cwd=ROOT, stdout=out, stderr=subprocess.STDOUT)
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
    if client:
        return int(bool(proc.returncode) or not any("CVERA CLIENT PASS" in line for line in lines))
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
    parser.add_argument("mc", choices=["1.19.2", "1.20.1", "1.21.1"])
    parser.add_argument("mods", nargs="*")
    parser.add_argument("--client", action="store_true")
    args = parser.parse_args()
    if set(args.mods) - {"curios", "cookery", "tavern", "ecolera", "jade", "top", "wthit"}:
        parser.error("Unknown optional mod")
    sys.exit(run(args.mc, sorted(set(args.mods)), client=args.client))
