#!/usr/bin/env python3
"""Measure build cache behaviour of the demo's build-info task.

For each scenario and trial:
  1. Start from an empty local build cache.
  2. Copy the project to checkout A and build once (fills the cache).
  3. In checkout A: clean, then build again   -> "same_checkout".
  4. Copy the project to a new checkout B and build -> "new_checkout".

Usage: python3 -I scripts/measure_cache.py <work-dir> [trials]
Writes <work-dir>/results.json and raw logs under <work-dir>/logs.
"""

import json
import platform
import re
import shutil
import statistics
import subprocess
import sys
import time
from pathlib import Path

DEMO = Path(__file__).resolve().parent.parent
INIT = DEMO / "scripts" / "isolated-cache.init.gradle.kts"
IGNORE = shutil.ignore_patterns("build", ".gradle", ".kotlin", ".idea")

# The halfway stage (-Pshipit.brokenStage=halfway) is left out: on
# Gradle 9.9.1 it fails validation before anything is cached.
SCENARIOS = {
    "broken-original": ("Broken", []),
    "fixed": ("Fixed", []),
}

TASK_LINE = re.compile(r"^> Task (\S+)(?: (\S[\S ]*))?$")
SUMMARY = re.compile(r"^(\d+) actionable tasks?: (.*)$")


def copy_project(dest: Path) -> None:
    if dest.exists():
        shutil.rmtree(dest)
    shutil.copytree(DEMO, dest, ignore=IGNORE)


def gradle(checkout: Path, cache: Path, args, log: Path):
    cmd = [
        str(checkout / "gradlew"),
        "-p",
        str(checkout),
        "--init-script",
        str(INIT),
        f"-Pshipit.cacheDir={cache}",
        "--build-cache",
        "--console=plain",
        *args,
    ]
    start = time.perf_counter()
    proc = subprocess.run(cmd, capture_output=True, text=True)
    seconds = time.perf_counter() - start
    log.write_text(proc.stdout + proc.stderr)
    if proc.returncode != 0:
        raise SystemExit(f"gradle failed, see {log}")
    return proc.stdout, seconds


def parse(stdout: str, flavor: str):
    outcomes = {}
    summary = None
    for line in stdout.splitlines():
        task = TASK_LINE.match(line)
        if task:
            outcomes[task.group(1)] = task.group(2) or "EXECUTED"
        total = SUMMARY.match(line)
        if total:
            summary = line
    watch = [
        f":app:generate{flavor}DebugBuildInfo",
        f":app:merge{flavor}DebugAssets",
        f":app:compress{flavor}DebugAssets",
        f":app:package{flavor}Debug",
    ]
    return {
        "watched": {name: outcomes.get(name) for name in watch},
        "summary": summary,
        "executedTasks": sorted(
            name for name, result in outcomes.items()
            if result == "EXECUTED"
        ),
    }


def run_trial(work: Path, name: str, trial: int):
    flavor, extra = SCENARIOS[name]
    target = [f"assemble{flavor}Debug", *extra]
    cache = work / "cache"
    logs = work / "logs" / name / f"trial-{trial}"
    logs.mkdir(parents=True, exist_ok=True)
    if cache.exists():
        shutil.rmtree(cache)
    checkout_a = work / "checkout-a"
    checkout_b = work / f"checkout-b-{name}-{trial}"
    copy_project(checkout_a)
    gradle(checkout_a, cache, target, logs / "1-fill.log")
    gradle(checkout_a, cache, ["clean"], logs / "2-clean.log")
    out_a, sec_a = gradle(checkout_a, cache, target, logs / "3-same.log")
    copy_project(checkout_b)
    out_b, sec_b = gradle(checkout_b, cache, target, logs / "4-new.log")
    shutil.rmtree(checkout_b)
    return {
        "same_checkout": {"seconds": round(sec_a, 2), **parse(out_a, flavor)},
        "new_checkout": {"seconds": round(sec_b, 2), **parse(out_b, flavor)},
    }


def main() -> None:
    work = Path(sys.argv[1]).resolve()
    trials = int(sys.argv[2]) if len(sys.argv) > 2 else 5
    work.mkdir(parents=True, exist_ok=True)
    results = {
        "machine": {
            "os": f"{platform.system()} {platform.release()}",
            "arch": platform.machine(),
        },
        "scenarios": {},
    }
    for name in SCENARIOS:
        runs = [run_trial(work, name, i + 1) for i in range(trials)]
        medians = {
            step: round(statistics.median(r[step]["seconds"] for r in runs), 2)
            for step in ("same_checkout", "new_checkout")
        }
        results["scenarios"][name] = {"medianSeconds": medians, "runs": runs}
        print(name, medians, flush=True)
    (work / "results.json").write_text(json.dumps(results, indent=2))


if __name__ == "__main__":
    main()
