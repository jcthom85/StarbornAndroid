"""Compare Phase 4n campaign and isolated arms to the two archived 4m panels."""
import json
import sys
from collections import Counter
from pathlib import Path

from summarize_control_misses import inspect_fight

SHORE = "silent_shore_wraith"
ARMS = {"shore": "CONTROL", "hit": "REQUIRE_HIT", "rolls": "MATCH_ROLLS"}


def read_run(folder, seed):
    return tuple(json.loads((folder / f"{kind}-{seed}.json").read_text()) for kind in ("passive", "events"))


def summarize(panel, root, archive):
    paths = {key: root / f"{key}-{panel}" for key in ARMS}
    seeds = sorted(int(p.stem.split("-")[-1]) for p in (archive / panel).glob("passive-*.json"))
    assert len(seeds) == 16
    totals = {key: Counter() for key in ARMS}
    shore = {key: Counter() for key in ARMS}
    cases = {key: [] for key in ARMS}
    extras = {key: Counter() for key in ARMS}
    print(panel)
    for seed in seeds:
        runs = {key: read_run(path, seed) for key, path in paths.items()}
        assert runs["shore"] == read_run(archive / panel, seed), seed
        assert runs["rolls"] == runs["hit"], ("Resistance roll drift", seed)
        reference, events = runs["shore"]
        route = [e["enemy"] for e in events]
        start = route.index(SHORE) if SHORE in route else len(route)
        isolated = paths["shore"] / f"shore-{seed}.jsonl"
        assert isolated.exists() == (SHORE in route)
        if isolated.exists():
            trials = [json.loads(line) for line in isolated.read_text().splitlines()]
            assert [t["arm"] for t in trials] == list(ARMS.values())
        for key, (report, audits) in runs.items():
            assert report["mode"] == "passive" and not report["assistance"]
            fights = report["encounters"]
            assert len(fights) == len(audits) == len(route)
            assert audits[:start] == events[:start] and fights[:start] == reference["encounters"][:start]
            total, local = totals[key], shore[key]
            total["credits"] += int(report["creditsSeen"])
            if not report["creditsSeen"]:
                print(key, "no credits", seed, fights[-1]["enemy"])
            for i, (fight, audit) in enumerate(zip(fights, audits)):
                assert fight["enemy"] == route[i]
                assert all(fight[k] == audit[k] for k in ("world", "room", "enemy", "seed", "outcome"))
                assert fight["seed"] == (17 if panel == "baseline" and i < 9 else seed)
                inspect_fight(audit, seed, total, Counter(), extras[key], cases[key], Counter())
                for bucket in ([total, local] if i == start else [total]):
                    bucket.update({"ms": fight["ms"], "KO": len(fight["ko"]), "items": sum(fight["items"].values()),
                                   "blocked": len(audit["blocked"]), fight["outcome"]: 1,
                                   "skills": sum(fight["skills"].values()), "turns": sum(fight["turns"].values())})
                if i == start:
                    before_settlement = {k: v for k, v in fight.items() if k not in ("carried", "carriedHp", "carriedCredits")}
                    trial = next(t for t in trials if t["arm"] == ARMS[key])
                    assert trial == dict(before_settlement, arm=ARMS[key], audit=audit), (seed, key)
                    assert all(fight[k] == reference["encounters"][i][k] for k in ("inventory", "hp", "credits", "crew"))
        candidate, new_events = runs["hit"]
        if runs["shore"] != runs["hit"]:
            changes = [route[i] for i, (a, b) in enumerate(zip(events, new_events)) if a != b]
            assert changes[0] == SHORE
            old, new = events[start], new_events[start]
            first = next(i for i, (a, b) in enumerate(zip(old["events"], new["events"])) if a != b)
            diff = old["events"][first]
            assert diff[2] == "apply" and diff[5] == "silence"
            cast = next(e for e in reversed(old["events"][:first]) if e[2] == "action")
            assert cast[5] == "source_tide"
            # Compare the first divergent cast before later commands can change the trajectory.
            def contacts(audit):
                segment = [e for e in audit["events"] if e[0] > cast[0]]
                end = next((i for i, e in enumerate(segment) if e[2] == "action"), len(segment))
                damage = [e for e in segment[:end] if e[2] == "damage" and e[3] == cast[3]]
                applied = [e[3] for e in segment[:end] if e[2] == "apply" and e[5] == "silence"]
                return damage, applied

            damage, applied = contacts(old)
            evaded = {e[4] for e in damage if e[6] == "miss"}
            assert diff[3] in evaded
            assert contacts(new) == (damage, [target for target in applied if target not in evaded])

            def summary(report, audit):
                fight = report["encounters"][start]
                return (len(audit["blocked"]), fight["ms"], sum(fight["items"].values()),
                        sum(fight["endHp"].values()), sum(fight["skills"].values()))
            print(seed, changes, "blocked/ms/items/HP/skills", summary(reference, old), "->", summary(candidate, new),
                  "changed report fields", [k for k in reference if reference[k] != candidate[k]])
    for key, total in totals.items():
        assert total["direct"] == sum(n for k, n in total.items() if k.endswith(" targets"))
        if key != "shore":
            assert not any(c["applied"] for c in cases[key])
        print(key, "Silent Shore", dict(shore[key]))
        print("Campaign", dict(sorted(total.items())))
        print("Control misses", Counter((c["skill"], c["target"], tuple(c["applied"])) for c in cases[key]))
        print("Other statuses on misses", dict(extras[key]))


if __name__ == "__main__":
    output, prior = map(Path, sys.argv[1:])
    for study in ("baseline", "varied"):
        summarize(study, output, prior)
