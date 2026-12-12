"""Run each supported mod set in its own GameTest server. Do not count empty test suites."""

from concurrent.futures import ThreadPoolExecutor, as_completed
import argparse
import csv
import json
from test_optional import run, ROOT


def exercise(row):
    mc = row["mc"]
    modules = ["cookery", "tavern", "curios", "ecolera"]
    flags = [key for key in modules if row[key] == "1"]
    code = mc.replace(".", "") + "-" + "".join(row[k] for k in modules)
    scenario = "matrix-" + code
    log = ROOT / "build/optional-qa" / scenario / "launch.log"
    result = run(mc, flags, scenario=scenario)
    body = log.read_text(errors="replace")
    counts = (
        f"CVERA OPTIONAL PASS {row['samples']} samples, {row['cans']} cans, "
        f"{row['food_fluids']} meal fluids, {row['wine_bottles']} wines, {row['pools']} pool, "
        f"curios={row['curios']}, kitchen={row['cookery']}, tavern={row['tavern']}, ecolera={row['ecolera']}"
    )
    passed = (
        result == 0
        and counts in body
        and "All 1 required tests passed" in body
        and "BUILD SUCCESSFUL" in body
        and ("curios" not in flags or "CVERA CURIOS PASS" in body)
        and not any(
            x in body
            for x in (
                "[WTHIT] Error creating instance",
                "ClassCastException",
                "Rejected Cultivera data",
                "Exception in thread",
                "Parsing error loading recipe cvera:",
                "Couldn't parse data file cvera:",
            )
        )
    )
    return {
        "id": code,
        "passed": passed,
        "log": log.relative_to(ROOT).as_posix(),
        "mods": flags,
        "observed": next(
            (
                line.split("CVERA OPTIONAL PASS ")[1]
                for line in body.splitlines()
                if "CVERA OPTIONAL PASS " in line
            ),
            "",
        ),
    }


def main():
    options = argparse.ArgumentParser(description=__doc__)
    options.add_argument("--jobs", type=int, choices=(1, 2, 3), default=1)
    cli = options.parse_args()
    out = ROOT / "build/evidence/verification/matrix.json"
    out.parent.mkdir(exist_ok=True, parents=True)
    with (ROOT / "src/test/fixtures/installations.csv").open(encoding="utf8") as handle:
        rows = list(csv.DictReader(handle))
    results = []
    with ThreadPoolExecutor(max_workers=cli.jobs) as workers:
        tasks = [workers.submit(exercise, row) for row in rows]
        for task in as_completed(tasks):
            result = task.result()
            results.append(result)
            out.write_text(
                json.dumps(sorted(results, key=lambda v: v["id"]), ensure_ascii=False, indent=2)
                + "\n"
            )
            print(
                f"Matrix {len(results)}/{len(rows)} {result['id']} {'PASS' if result['passed'] else 'FAILED'}",
                flush=True,
            )
    if not all(r["passed"] for r in results) or len(results) != 36:
        raise SystemExit("One or more installations failed. Inspect " + str(out))


if __name__ == "__main__":
    main()
