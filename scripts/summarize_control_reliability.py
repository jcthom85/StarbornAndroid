"""Compare the read-only Phase 4k panel to every original Phase 4j field."""
import json
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from itertools import zip_longest
from pathlib import Path

from summarize_stasis import STASIS, WAVE, read


def compare(panel, baseline):
    reports = sorted(baseline.glob("stasis-reference-*.json"))
    assert len(reports) == 16
    rows = []
    total = credits = 0
    for path in reports:
        campaign = json.loads((panel / path.name).read_text())
        assert campaign == json.loads(path.read_text()), path
        seed = path.stem.split("-")[-1]
        assert bool(campaign["creditsSeen"]) == (seed != "79")
        credits += int(bool(campaign["creditsSeen"]))
        total += len(campaign["encounters"])
        name = seed + ".jsonl"
        with (panel / name).open() as new, (baseline / name).open() as old:
            for i, (a, b) in enumerate(zip_longest(new, old)):
                assert a and b, (name, i)
                row = json.loads(a)
                assert {k: v for k, v in row.items() if k != "control"} == json.loads(b), (name, i)
                rows.append(row)
    assert len(rows) == 1096 and total == 425
    print("Identical campaigns, credits, encounters, isolated fights", len(reports), credits, total, len(rows))
    return rows


def focus(row):
    cast = row["cast"]
    contacts = [e for e in row["control"] if e["at"] == cast["at"]]
    target, = [e for e in contacts if e["target"] == cast["target"]]
    assert target["skill"] == (WAVE if row["plan"] in ("blast", "wave-warning") else STASIS)
    return target, [e for e in contacts if e != target]


def disposition(e):
    if e["dead"]:
        return "kill"
    if e["grace"]:
        return "protected"
    if e["pending"]:
        return "windup"
    if e["recovering"]:
        return "interrupt recovery"
    if set(e["before"]).intersection(("short", "stun", "freeze")):
        return "existing control"
    if e["broken"]:
        return "broken"
    return "fresh"


def report(rows):
    contacts = [e for row in rows for e in row["control"]]
    assert contacts and all(e["requested"] and e["target"] for e in contacts)
    print("All crew contacts, including incidental uses and secondary targets")
    for skill in sorted({e["skill"] for e in contacts}):
        subset = [e for e in contacts if e["skill"] == skill]
        print(skill, len(subset), Counter("kill" if e["dead"] else "applied" if e["applied"]
                                         else "grace" if e["grace"] else "other" for e in subset),
              "miss", sum(e["element"] == "miss" for e in subset))
    ordinary = [e for r in rows if r["plan"] == "normal" and r["enemy"] != "hk_droid"
                for e in r["control"]]
    print("Ordinary main contacts", len(ordinary), "survived under protection",
          Counter(e["skill"] for e in ordinary if e["grace"] and not e["dead"]))
    for plan in ("first", "stasis", "blast", "warning", "wave-warning"):
        chosen = [r for r in rows if r["plan"] == plan and r["cast"]]
        main = [r for r in chosen if r["enemy"] != "hk_droid"]
        targets = [focus(r)[0] for r in main]
        extra = [e for r in main for e in focus(r)[1]]
        print(plan, "main", len(main), Counter(map(disposition, targets)),
              "secondary", len(extra), "controlled", sum(bool(e["applied"]) for e in extra))
        # A skip label is evidence of what was logged, not of an extra lost action.
        fresh = [e for e in targets if disposition(e) == "fresh"]
        print("  first subsequent event on fresh targets", Counter(e["events"][0] if e["events"] else "end" for e in fresh))
        for r in main:
            e, _ = focus(r)
            if e["grace"]:
                print("  protected", r["seed"], e["target"], e["spent"], e["hint"] or "no hint",
                      "still preparing", r["cast"]["pendingAfter"])
        print("  focused resistance, Guard or Brace", Counter((r["cast"]["resistance"],
              bool(set(r["cast"]["before"]).intersection(("guard", "braced")))) for r in main))
        if plan not in ("stasis", "blast", "first"):
            continue
        droids = [r for r in rows if r["plan"] == plan and r["enemy"] == "hk_droid"]
        replies = [focus(r)[0]["replies"] for r in droids if r["cast"]]
        print("  Droid first event", Counter(tuple(focus(r)[0]["events"][:1]) for r in droids if r["cast"]))
        print("  Droid wins", sum(r["outcome"] == "Victory" for r in droids),
              "total repairs", sum(r["repairs"] for r in droids), "casts", len(replies),
              "first reply", Counter(seq[0] if seq else "none" for seq in replies),
              "first repair position", Counter(seq.index("nature_heal") + 1 if "nature_heal" in seq
                                                else "never" for seq in replies),
              "all subsequent repairs", sum(seq.count("nature_heal") for seq in replies))


def diagnostics(folder):
    xml, = folder.glob("*ControlReliabilityTest.xml")
    lines = ET.parse(xml).findtext("system-out").splitlines()
    samples = [s.split("|") for s in lines if s.startswith("CONTROL|")]
    for version in "01":
        for side in ("crew", "enemy"):
            group = [r for r in samples if r[1:3] == [version, side]]
            assert group
            print(version, side, Counter((r[4], r[6], r[7] != "-") for r in group))
    print(*[s for s in lines if s.startswith("PARTIAL|")], sep="\n")


if __name__ == "__main__":
    current, previous, link = map(Path, sys.argv[1:])
    read(previous, link)
    report(compare(current / "panel", previous))
    diagnostics(current / "regression")
