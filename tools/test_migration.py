"""Test independent optional mod removal against copies of a synthetic Minecraft save."""

import argparse
import secrets
import shutil
from test_optional import run, ROOT


def migrate(mc):
    loader = "forge" if mc == "1.20.1" else "neoforge"
    prefix = mc.replace(".", "") + "-migration-" + secrets.token_hex(4)

    # Freeze the input once. The registry and codecs must come from the same revision in all launches.
    snapshot = ROOT / "build/optional-qa" / prefix / "sources"
    for folder in ["common", "minecraft", "forge", "neoforge", "qa"]:
        shutil.copytree(
            ROOT / "src" / folder,
            snapshot / folder,
            ignore=shutil.ignore_patterns("build", ".gradle", ".DS_Store"),
        )

    def launch(suffix, mods, phase, source=None):
        name = prefix + "-" + suffix
        if run(mc, mods, name, phase, source, prefix):
            raise SystemExit(
                f"Migration failed during {suffix}. See build/optional-qa/{name}/launch.log"
            )
        world = ROOT / "build/optional-qa" / name / loader / mc / "run/gameTestServer/world"
        if not (world / "level.dat").is_file():
            raise SystemExit(f"No save exported to {world}")
        return world

    both = ["cookery", "tavern"]
    seed = launch("seed", both, "seed")
    for absent in both:
        missing = launch("remove-" + absent, [m for m in both if m != absent], "removed", seed)
        launch("restore-" + absent, both, "restore", missing)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mc", choices=["1.20.1", "1.21.1"])
    migrate(parser.parse_args().mc)
