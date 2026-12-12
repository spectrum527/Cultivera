"""Run an installed loader with the distributable mod, reload twice and stop cleanly."""

import argparse
import hashlib
from pathlib import Path
import queue
import shutil
import subprocess
import tempfile
import threading
import time
import zipfile

ROOT = Path(__file__).resolve().parents[1]
TARGETS = {
    "1.19.2": ("forge", "1.19.2-43.5.0", "1.2.4"),
    "1.20.1": ("forge", "1.20.1-47.4.28", "1.3.4"),
    "1.21.1": ("neoforge", "21.1.265", "1.3.4"),
}


def inspect(mc):
    loader, version, fd = TARGETS[mc]
    jar = ROOT / "src" / loader / mc / "build/libs" / f"cvera-{loader}-{mc}-3.1.0.jar"
    metadata = "META-INF/" + ("neoforge." if loader == "neoforge" else "") + "mods.toml"
    with zipfile.ZipFile(jar) as archive:
        names = archive.namelist()
        assert archive.testzip() is None and len(names) == len(set(names))
        for key in (
            metadata,
            "com/cultivera/cvera/Cultivera.class",
            "cvera/catalog.json",
            "cvera_layouts.json",
            "META-INF/services/com.cultivera.cvera.api.CultiveraExtensionProvider",
            "assets/cvera/lang/zh_cn.json",
            "assets/cvera/era_wiki/book.json",
            "assets/cvera/sounds.json",
            "META-INF/services/com.wikiera.core.api.EraRecipeProvider",
            "com/cultivera/cvera/machine/MachineNode.class",
            "LICENSE",
            "COPYING",
            "NOTICE.md",
        ):
            if key not in names:
                raise ValueError("Missing " + key)
        forbidden = {p.stem for p in (ROOT / "src/qa").rglob("*.java")}
        for name in names:
            if name.endswith(".class"):
                if Path(name).stem.split("$", 1)[0] in forbidden:
                    raise ValueError("QA class in packaged JAR: " + name)
                if not name.startswith("com/cultivera/cvera/"):
                    raise ValueError("Bundled external class " + name)
            if (
                name.startswith("META-INF/services/")
                and not name.endswith("/")
                and b".qa." in archive.read(name)
            ):
                raise ValueError("Test provider in packaged JAR")
            if (
                name.startswith(
                    (
                        "com/machinera/",
                        "vectorwing/",
                        "design/",
                        "tasks/",
                        "orchard/",
                        "data/orchard/",
                    )
                )
                or name.endswith(
                    (
                        ".jar",
                        ".py",
                        ".html",
                        "KitchenChecks.class",
                        "MachineChecks.class",
                        "FarmChecks.class",
                        "RouteTest.class",
                    )
                )
                or "/qa/" in name
            ):
                raise ValueError("Unexpected archive entry " + name)
        contents = archive.read("com/cultivera/cvera/Cultivera.class")
        if int.from_bytes(contents[6:8], "big") != (65 if loader == "neoforge" else 61):
            raise ValueError("Incorrect class file level")
        prefix = "data/cvera/recipe/" if loader == "neoforge" else "data/cvera/recipes/"
        import json

        machines = json.loads(archive.read("cvera_layouts.json"))
        if len(machines) != 14:
            raise ValueError("Machine layout count")
        for machine in machines:
            recipe = json.loads(archive.read(prefix + machine + ".json"))
            if recipe["type"] != "cvera:assembly":
                raise ValueError("Missing assembly checks for " + machine)
        text = archive.read(metadata).decode()
        for item in ["cvera", "mhera", "farmersdelight", mc, "3.1.0", fd]:
            if item not in text:
                raise ValueError("Missing metadata for " + item)
        assert b"orchard:" not in archive.read("cvera/catalog.json")
        assert (
            len(
                [
                    s
                    for s in names
                    if s.startswith("data/cvera/chemical_reaction/")
                    and s.endswith(".json")
                ]
            )
            == 6
        )
    print(mc, jar.name, hashlib.sha256(jar.read_bytes()).hexdigest(), flush=True)
    return [
        jar,
        ROOT / ".deps" / f"mhera-{loader}-{mc}-3.1.0.jar",
        ROOT / ".deps" / f"FarmersDelight-{mc}-{fd}.jar",
    ]


def launch(opts):
    mc = opts.mc
    if opts.processes and opts.omit:
        raise ValueError("Production fixtures need both dependencies")
    if opts.processes:
        import packaged_lines
    mods = inspect(mc)
    if opts.inspect:
        return
    if (
        not opts.loader
        or not opts.eula
        or "eula=true" not in opts.eula.read_text().splitlines()
    ):
        raise SystemExit(
            "Supply an installed server directory and the already accepted EULA of the test environment."
        )
    loader, version, _ = TARGETS[mc]
    group = "minecraftforge" if loader == "forge" else "neoforged"
    launcher = Path(f"libraries/net/{group}/{loader}/{version}/unix_args.txt")
    if not (opts.loader / launcher).is_file():
        raise FileNotFoundError(opts.loader / launcher)
    out = ROOT / "build/evidence/packaged" / mc
    out.mkdir(parents=True, exist_ok=True)
    base = Path(tempfile.mkdtemp(prefix="test-", dir=out))
    print("Server output", base, flush=True)
    (base / "libraries").symlink_to(
        (opts.loader / "libraries").resolve(), target_is_directory=True
    )
    shutil.copyfile(opts.eula, base / "eula.txt")
    (base / "server.properties").write_text(
        "server-ip=127.0.0.1\nserver-port=0\nonline-mode=true\nlevel-seed=20261212\nview-distance=3\nsimulation-distance=3\nspawn-protection=0\n"
    )
    (base / "mods").mkdir()
    for file in mods:
        if opts.omit and file.name.lower().startswith(opts.omit):
            continue
        shutil.copy2(file, base / "mods" / file.name)
    cmd = [opts.java, "-Xmx2G", "@" + str(launcher), "nogui"]
    q = queue.Queue()
    proc = subprocess.Popen(
        cmd,
        cwd=base,
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        encoding="utf8",
        errors="replace",
    )

    def stream():
        for line in proc.stdout:
            q.put(line)
        q.put(None)

    threading.Thread(target=stream, daemon=True).start()
    text = []
    expected = 40 if mc == "1.19.2" else 42
    action = 0
    end = time.monotonic() + 220

    def send(command):
        with (base / "console.txt").open("a", encoding="utf8") as record:
            print(command, file=record)
        proc.stdin.write(command + "\n")
        proc.stdin.flush()

    try:
        with (base / "launch.log").open("w", encoding="utf8") as log:
            while True:
                line = q.get(timeout=max(1, end - time.monotonic()))
                if line is None:
                    break
                text.append(line)
                log.write(line)
                log.flush()
                if "Done (" in line and action == 0:
                    if opts.omit:
                        send("stop")
                    else:
                        if opts.processes:
                            send("forceload add 0 0")
                        send("reload")
                    action = 1
                elif "Cultivera active catalog" in line and 1 <= action <= 2:
                    action += 1
                    if action == 3 and opts.processes:
                        time.sleep(2)
                        packaged_lines.install(mc, send)
                    else:
                        send("reload" if action == 2 else "stop")
                elif (
                    opts.processes
                    and action == 3
                    and "[Server] CVERA_PRODUCTION_READY" in line
                ):
                    # The longest batch takes 300 actual game ticks. Do not accelerate it.
                    time.sleep(19)
                    packaged_lines.check(mc, send)
                elif opts.processes and "[Server] CVERA_PRODUCTION_FINISHED" in line:
                    send("stop")
                if time.monotonic() > end:
                    raise TimeoutError("server did not finish")
        result = proc.wait(timeout=30)
    finally:
        if proc.poll() is None:
            proc.terminate()
            proc.wait(timeout=20)
    body = "".join(text)
    if opts.omit:
        # Both launchers can report a dependency failure and exit with status zero.
        diagnostic = f"Mod ID: '{opts.omit}', Requested by: 'cvera'"
        assert any(diagnostic in line and "[MISSING]" in line for line in text)
        assert "Done (" not in body and "Cultivera ready" not in body
        print("Confirmed missing dependency", opts.omit)
        return
    assert (
        result == 0
        and action == 3
        and "Stopping server" in body
        and "Machinera first server tick" in body
    )
    assert (
        body.count(
            f"has {expected} samples, 45 cans, 80 meal fluids and 24 wine grades"
        )
        >= 3
    )
    failures = [
        s
        for s in text
        if any(
            flag in s
            for flag in (
                "ERROR",
                "FATAL",
                "Skipping invalid chemical reaction",
                "Cultivera catalog observer failed",
                "Retained Cultivera catalog",
                "Missing data pack",
            )
        )
    ]
    if failures:
        raise ValueError("".join(failures[:8]))
    if opts.processes:
        packaged_lines.verify(mc, body)
        print(
            "Verified",
            len(packaged_lines.fixtures(mc)),
            "in-world block results for",
            mc,
        )
    print("Verified packaged startup, two reloads and shutdown for", mc)


if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("mc", choices=TARGETS)
    p.add_argument("--loader", type=Path)
    p.add_argument("--eula", type=Path)
    p.add_argument("--java", default="java")
    p.add_argument(
        "--processes",
        action="store_true",
        help="Run live processing fixtures in the disposable world",
    )
    p.add_argument("--inspect", action="store_true")
    p.add_argument("--omit", choices=["farmersdelight", "mhera"])
    launch(p.parse_args())
