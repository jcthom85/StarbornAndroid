"""Audit the 5d isolated Warden runs against the frozen 5c and 5b results."""
import csv
import sys
from collections import Counter
from pathlib import Path
from statistics import mean

DELAYS = (0, 750, 1500, 2000, 2500, 3000)
PAIRS = {(str(seed), intel) for seed in (17, 41, 73, 101, 137, 193) for intel in ("false", "true")}


def load(folder, size):
    with (folder / "build/reports/authored-encounters/warden.csv").open() as fp:
        rows = list(csv.DictReader(fp))
    assert len(rows) == size and all(None not in r for r in rows), folder
    assert "ran=1 failed=0 skipped=0" in (folder / "run.log").read_text(), folder
    assert all(r["outcome"] == "Victory" for r in rows), folder
    return rows


def cell(rows, plan, delay=0):
    group = [r for r in rows if r["plan"] == plan and int(r.get("delayMs", 0)) == delay]
    assert len(group) == 12 and {(r["seed"], r["scouted"]) for r in group} == PAIRS
    return group


def report(rows, plan, delay=0):
    g = cell(rows, plan, delay)
    outcomes = Counter("wedge" if int(r["wedge"]) else r["firstLock"] for r in g)
    assert all(not int(r["wedge"]) or int(r["gapHit"]) > 0 for r in g)
    damage = sum(int(r["damage"]) for r in g)
    used = sum(7 - int(r["medkits"]) for r in g)
    print(plan, delay, dict(outcomes), "damage", damage, "medkits", used)


def main(root):
    prev = root.parent / "momentum-5c-328"
    old = root.parent / "pricing-328"
    for path in ("frozen-launch.json", "both/SkillEconomy.kt"):
        assert (root / path).read_bytes() == (prev / path).read_bytes() == (old / path).read_bytes()
    baseline = load(prev / "timing", 216)
    match = load(root / "cues-match", 216)
    fields = baseline[0].keys()
    assert [{k: r[k] for k in fields} for r in match] == baseline
    assert all("Reverse" not in r["hints"] for r in match if r["plan"] == "WEDGE")
    full = load(root / "cues-zero", 216)
    short = load(root / "fast-zero", 216)
    assert all(a[k] == b[k] for a, b in zip(full, short) for k in fields if k != "attempts")
    for name, rows in (("5c", match), ("full", full), ("short", short)):
        print(name, "mean first warning (s)", mean(int(r["lockTick"]) for r in cell(rows, "VENT")) * .05)
        for delay in DELAYS:
            for plan in ("VENT", "WEDGE", "LATE"):
                report(rows, plan, delay)
            if rows is match or delay > 2000:
                continue
            for r in cell(rows, "WEDGE", delay):
                assert r["bank"] in ("1", "2") and r["firstLockCommands"] == "2"
                assert "n:BasicAttack n:nova_arc_tether z:zeke_shatter_blow" in r["commands"]
                assert "Reverse" in r["hints"] and "Save 1 Momentum" in r["prior"]
            for r in cell(rows, "VENT", delay):
                assert "n:BasicAttack z:zeke_shatter_blow n:nova_arc_tether" in r["commands"]
                assert r["firstLock"] == "vent" and "Arc Tether stops burst" in r["hints"]
    for mode in ("ally", "wait", "guard", "kick", "cryo", "relay"):
        spending = mode in ("kick", "cryo", "relay")
        rows = load(root / ("fast-" + mode), 72 if spending else 216)
        print(mode)
        for plan in (("VENT",) if spending else ("VENT", "WEDGE")):
            report(rows, plan)
        if mode in ("wait", "guard"):
            assert all("Reverse" not in r["hints"] for r in rows)
        if spending:
            skill = "nova_hydraulic_kick" if mode == "kick" else "nova_cryo_vent"
            assert all(skill in r["commands"] and r["bank"] in ("1", "2") for r in cell(rows, "VENT"))
    # Only the wording changed in the final pass. Preserve order, timing, and all results.
    for mode in ("zero", "wait", "guard", "ally", "kick", "cryo", "relay"):
        size = 72 if mode in ("kick", "cryo", "relay") else 216
        first = load(root / ("fast-" + mode), size)
        final = load(root / ("final-" + mode), size)
        for before, after in zip(first, final):
            expected = dict(before)
            expected["prior"] = expected["prior"].replace("Save 1 Momentum", "Save Momentum")
            expected["hints"] = expected["hints"].replace("Reverse weakens", "Tether first weakens")
            assert after == expected, (mode, after["seed"], after["plan"], after["delayMs"])
        if mode == "zero":
            rev = cell(final, "WEDGE")
            assert Counter((r["bank"], r["wedge"]) for r in rev) == {("1", "1"): 7, ("2", "0"): 5}
            assert all(r["scouted"] == "true" and r["firstLock"] == "break" for r in rev if r["bank"] == "2")
            assert all("Tether first" in r["hints"] for r in rev)
        if mode in ("guard", "wait"):
            assert all("Nova Attack" in r["hints"] for r in cell(final, "VENT"))
        if mode == "relay":
            assert all(r["wedge"] == "1" and int(r["gapHit"]) > 0 for r in cell(final, "VENT"))
    print("Final hint repeat matched all 1,080 trials")
    original = load(old / "both/fixed", 72)
    for name in ("fixed-start", "fixed-full", "fixed-short"):
        rows = load(root / name, 72)
        if name == "fixed-start":
            assert rows == original
        print(name)
        for plan in ("ATTACK", "GUARD", "MISS", "VENT", "WEDGE", "LATE"):
            report(rows, plan)


if __name__ == "__main__":
    if not __debug__:
        sys.exit("Enable assertions to check the recorded trials")
    main(Path(sys.argv[1]))
