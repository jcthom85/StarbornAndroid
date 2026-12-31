"""Phase 4m. Compare continuous reports and follow each missed target separately."""
import json
import sys
from collections import Counter
from pathlib import Path


def examine(fight, cast, damage, applied, campaign, mixed):
    """Stop at replacement, expiration, KO or the end. Never assign a refresh two new turns."""
    target = damage[4]
    unit = fight["units"][target]
    case = dict(seed=campaign, encounter=fight["enemy"], cast=cast[0], skill=cast[5],
                target=target, armor=unit["armor"], evasion=unit["evasion"],
                mixed=mixed, applied=[event[5] for event in applied], windows=[])
    events = fight["events"]
    for effect in applied:
        status = effect[5]
        prior = [e for e in events if e[0] < effect[0] and e[2] in ("apply", "expire")
                 and e[3:5] == [target, status]]
        refresh = bool(prior and prior[-1][2] == "apply")
        end = next((e for e in events if e[0] > effect[0] and (
            (e[2] in ("apply", "expire") and e[3:5] == [target, status]) or
            (e[2] == "damage" and e[4] == target and e[8]))), None)
        limit = end[0] if end else float("inf")
        commands = [e for e in events if effect[0] < e[0] < limit and e[3] == target and e[2] == "action"]
        skips = [e[4] for e in events if effect[0] < e[0] < limit and e[3] == target and e[2] == "skip"]
        decisions = [b for b in fight["blocked"] if b["actor"] == target and effect[0] < b["at"] < limit]
        if status == "silence":
            assert [b["at"] for b in decisions] == [e[0] for e in commands], (case, commands, decisions)
        case["windows"].append(dict(status=status, refresh=refresh, decisions=decisions,
                                    choices=[e[4] for e in commands], skips=skips,
                                    ended=end[2] if end else "end"))
    return case


def inspect_fight(fight, seed, totals, skills, extras, cases, gear):
    units, events = fight["units"], fight["events"]
    assert all(a[0] < b[0] for a, b in zip(events, events[1:]))
    boundaries = [i for i, e in enumerate(events) if e[2] == "action"] + [len(events)]
    totals["fights"] += 1
    totals[fight["world"]] += 1
    totals["all blocked decisions"] += len(fight["blocked"])
    seen = set()
    for first, last in zip(boundaries, boundaries[1:]):
        action, results = events[first], events[first + 1:last]
        _, _, _, actor, kind, skill, targets, requested, power = action
        side = "enemy" if units[actor]["side"] == "ENEMY" else "crew"
        hits = [e for e in results if e[2] == "damage" and e[3] == actor and not e[7]
                and (units[e[4]]["side"] == "ENEMY") != (side == "enemy")]
        missed = [e for e in hits if e[6] == "miss"]
        mixed = 0 < len(missed) < len(hits)
        if requested and power > 0:
            assert kind == "SkillUse" and sorted(targets) == sorted(e[4] for e in hits), (action, hits)
            totals[side + " control casts"] += 1
            totals[side + " mixed control casts"] += int(mixed)
            totals[side + " control casts with misses"] += int(bool(missed))
            skills[skill, "casts"] += 1
        for e in hits:
            category = "control" if requested else kind
            totals[f"{side} {category} targets"] += 1
            if requested:
                skills[skill, "targets"] += 1
                unit = units[e[4]]
                if skill == "source_tide":
                    gear[e[4], unit["armor"], unit["evasion"], e[6] == "miss"] += 1
            if e[6] != "miss":
                continue
            assert e[5] == 0 and not e[8]
            seen.add(e[0])
            totals[f"{side} {category} misses"] += 1
            # Bind applications to this victim within the same command, never a hit on a sibling.
            applied = [s for s in results if s[2] == "apply" and s[3] == e[4] and s[0] > e[0]]
            hard = [s for s in applied if s[5]]
            for s in applied:
                if not s[5]:
                    extras[skill, s[4]] += 1
            if requested or hard:
                assert sum(h[4] == e[4] for h in hits) == 1, "Review repeat strikes manually"
                skills[skill, "misses"] += 1
                cases.append(examine(fight, action, e, hard, seed, mixed))
    assert seen == {e[0] for e in events if e[2] == "damage" and e[6] == "miss"}
    # Cross-check direct damage coverage, excluding reflections and independent status ticks.
    direct = [e for e in events if e[2] == "damage" and not e[7] and not e[3].startswith("status_")]
    totals["direct"] += len(direct)


def compare_late_contacts(fights, path):
    """The separate 4l observer sampled real commands rather than parsing the final log."""
    indexed = {f["enemy"]: f for f in fights}
    count = 0
    for row in map(json.loads, path.read_text().splitlines()):
        if row["plan"] != "normal" or row["enemy"] == "hk_droid":
            continue
        events = indexed[row["enemy"]]["events"]
        for contact in row["control"]:
            segment = [e for e in events if contact["at"] <= e[0] < contact["end"]]
            command, = [e for e in segment if e[2] == "action" and e[3] == contact["actor"]]
            assert command[5] == contact["skill"] and command[7] == contact["requested"]
            hit, = [e for e in segment if e[2] == "damage" and e[3] == contact["actor"]
                    and e[4] == contact["target"] and not e[7]]
            assert hit[5] == contact["damage"] and hit[6] == contact["element"]
            assert [e[5] for e in segment if e[2] == "apply" and e[3] == contact["target"]
                    and e[5]] == contact["applied"]
            count += 1
    return count


def summarize(folder, reference):
    totals, skills, extras, gear = Counter(), Counter(), Counter(), Counter()
    cases, failures, openings = [], [], set()
    files = sorted(reference.glob("stasis-reference-*.json"))
    assert len(files) == 16
    for path in files:
        seed = int(path.stem.split("-")[-1])
        report = json.loads((folder / f"passive-{seed}.json").read_text())
        assert report["mode"] == "passive" and not report["assistance"]
        if folder.name == "baseline":
            previous = json.loads(path.read_text())
            assert previous["mode"] == "stasis-reference"
            assert {**report, "mode": previous["mode"]} == previous, seed
        if not report["creditsSeen"]:
            failures.append((seed, report["encounters"][-1]["enemy"]))
        fights = json.loads((folder / f"events-{seed}.json").read_text())
        assert len(fights) == len(report["encounters"])
        openings.add(json.dumps([f["events"] for f in fights[:9]]))
        if folder.name == "baseline":
            totals["4l contacts matched"] += compare_late_contacts(fights, reference / f"{seed}.jsonl")
        for i, (fight, control) in enumerate(zip(fights, report["encounters"])):
            assert all(fight[k] == control[k] for k in ("world", "room", "enemy", "seed", "outcome"))
            assert fight["seed"] == (17 if folder.name == "baseline" and i < 9 else seed)
            inspect_fight(fight, seed, totals, skills, extras, cases, gear)
    assert totals["direct"] == sum(n for k, n in totals.items() if k.endswith(" targets"))
    print(folder.name, "no credits", failures, "distinct opening traces", len(openings))
    print(dict(sorted(totals.items())))
    print("Control skills", dict(sorted(skills.items())))
    print("Tide targets by gear and miss", dict(sorted(gear.items())))
    print("Other applications on missed targets", dict(sorted(extras.items())))
    print("Affected seeds", sorted({case["seed"] for case in cases}))
    print("Misses by skill, target, mixed, applied", Counter(
        (c["skill"], c["target"], c["mixed"], tuple(c["applied"])) for c in cases))
    for refresh in (False, True):
        windows = [w for c in cases for w in c["windows"] if w["refresh"] == refresh]
        choices = Counter(a for w in windows for a in w["choices"])
        decisions = [b for w in windows for b in w["decisions"]]
        print("Refresh" if refresh else "Fresh", len(windows), "choices", choices,
              "skips", Counter(s for w in windows for s in w["skips"]),
              "affordable", sum(bool(b["affordable"]) for b in decisions), "banks",
              Counter(b["bank"] for b in decisions), "ended", Counter(w["ended"] for w in windows))
    return cases


if __name__ == "__main__":
    root, previous = map(Path, sys.argv[1:])
    for panel in ("baseline", "varied"):
        result = summarize(root / panel, previous)
        (root / f"{panel}-cases.json").write_text(json.dumps(result, indent=2) + "\n")
