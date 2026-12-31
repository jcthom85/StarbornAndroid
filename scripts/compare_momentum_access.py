"""Check Phase 5c controller logs and compare the same Launch Bay save against 5b."""
import csv
import hashlib
import sys
from itertools import product
from pathlib import Path


def logs(folder, tag):
    lines = (folder / "run.log").read_text().splitlines()
    results = [line for line in lines if " ran=" in line]
    assert results and all(line.endswith("failed=0 skipped=0") for line in results), folder
    return [line.split()[1:] for line in lines if line.startswith(tag + " ")]


def tutorials(root):
    flags = ["false", "true"]
    seeds = [str(i) for i in range(1, 21)]
    isolated = logs(root / "loader", "LOADER")
    assert sorted((s, scout) for s, scout, *_ in isolated) == sorted(product(seeds, flags))
    for _, scout, bank, _, _, _, left, broken, _, _, step in isolated:
        if scout == "true":
            assert bank == "1" and int(broken) > 0 and step == "SUCCESS"
        else:
            assert bank == broken == "0" and 1 <= int(left) <= 5 and step == "null"
    for arm in ["earned", "retry", "partner"]:
        yard, post, reloads = [logs(root / arm, tag) for tag in ("YARD", "POST", "RELOAD")]
        assert sorted(tuple(r[:3]) for r in yard) == sorted(product(seeds, flags, ["true"]))
        assert all(r[5:7] == ["0", "0"] and int(r[7]) > 0 for r in yard)
        assert [r[:3] for r in post] == reloads
        assert sorted(map(tuple, reloads)) == sorted(product(seeds, flags, flags))
        shield = "guard+shield"
        for r in post:
            assert r[3:5] == [shield, shield] and r[6:10] == [shield, shield, "1", "-"]
        no_damage = [r[:3] for r in post if r[5] == "0"]
        assert len(no_damage) == 12
        if arm != "earned":
            assert no_damage == [r[:3] for r in logs(root / arm, "MISS") if r[3] == "true"]
            assert yard == logs(root / "earned", "YARD")
        if arm == "retry":
            assert post == logs(root / "earned", "POST")
        print(arm, len(yard), "guided breaks,", len(post), "strips and reloads,",
              len(no_damage), "zero-damage Basics")


def warden(folder):
    with (folder / "build/reports/authored-encounters/warden.csv").open() as f:
        return list(csv.DictReader(f))


def compare(root, old):
    frozen = (root / "frozen-launch.json").read_bytes()
    assert frozen == (old / "frozen-launch.json").read_bytes()
    print("Launch Bay", hashlib.sha256(frozen).hexdigest())
    for arm in ["both", "kick"]:
        assert (root / arm / "SkillEconomy.kt").read_bytes() == (old / arm / "SkillEconomy.kt").read_bytes()
    reference = warden(old / "kick/fixed")
    assert reference == warden(old / "current/fixed") and len(reference) == 72
    plans = ["VENT", "WEDGE", "LATE"]
    delays = [0, 750, 1500, 2000, 2500, 3000]
    for arm in ["control", "timing"]:
        rows = warden(root / arm)
        traces = logs(root / arm, "TRACE")
        assert len(rows) == len(traces) == 216 and all(r["outcome"] == "Victory" for r in rows)
        if arm == "control":
            immediate = [{k: r[k] for k in reference[0]} for r in rows if r["delayMs"] == "0"]
            assert immediate == [r for r in reference if r["plan"] in plans]
        else:
            assert [r for r in rows if int(r["delayMs"]) not in (2000, 2500)] == warden(root / "warden")
            gauges = [float(t[3]) for t in traces if t[1:3] == ["WEDGE", "0"]]
            assert len(gauges) == 12 and max(gauges) < 1
            print("Reverse order, highest immediate Nova gauge", max(gauges))
        for plan, delay in product(plans, delays):
            group = [r for r in rows if r["plan"] == plan and int(r["delayMs"]) == delay]
            assert [(r["seed"], r["scouted"]) for r in group] == [
                (r["seed"], r["scouted"]) for r in reference if r["plan"] == plan]
            assert len(group) == 12
            print(arm, plan, delay, "ms", *totals(group))
    for plan in plans:
        print("5b both", plan, *totals([r for r in warden(old / "both/fixed") if r["plan"] == plan]))


def totals(rows):
    return ["vents", sum(r["firstLock"] == "vent" for r in rows),
            "wedges", sum(int(r["wedge"]) for r in rows),
            "breaks", sum(r["firstLock"] == "break" for r in rows),
            "fight damage", sum(int(r["damage"]) for r in rows)]


if __name__ == "__main__":
    if not __debug__:
        sys.exit("Run with assertions enabled")
    root, old = map(Path, sys.argv[1:])
    tutorials(root)
    compare(root, old)
