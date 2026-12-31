"""Compare Scan to the same policies before the Lens became passive.

Pass the upgrades, focused and Scan report directories, in that order.
The panels overlap. Never add their fight counts together.
"""
import argparse
import json
from collections import Counter, defaultdict
from pathlib import Path

from summarize_momentum_saving import KEY, INPUTS

SCAN = "source_art_scan"


def exposures(row):
    """Count enemy instances, including lethal hits. Check later actual hits, not selected targets."""
    events = {}
    commands = row["decisions"]
    for i, command in enumerate(commands):
        assert SCAN not in command["available"] and SCAN not in command["blocked"]
        assert command["skill"] != SCAN
        for target, result in command.get("scans", {}).items():
            assert command["kind"] == "basic" and command["actor"] == "nova"
            assert target in command["damagedTargets"] and target not in events
            assert set(result["extra"]) <= set(result["elements"])
            assert result["alive"] or not result["discord"]
            later = [d for d in commands[i + 1:] if target in d.get("liveScans", [])]
            used = any(set(result["extra"]).intersection(d.get("weakHits", {}).get(target, [])) for d in later)
            events[target] = Counter(
                targets=1, lethal=int(not result["alive"]), discord=int(result["discord"]),
                positive=int(bool(result["elements"])), new=int(bool(result["extra"])),
                opportunity=int(bool(result["extra"] and later)), matched=int(used),
            )
    totals = Counter()
    for event in events.values():
        totals.update(event)
    for field in ("targets", "new", "opportunity", "matched"):
        totals[field + "Fights"] = int(totals[field] > 0)
    assert row["passives"].get("Scan", 0) == sum("scans" in d for d in commands)
    return totals


def key(row):
    return tuple(row[k] for k in (*KEY, "policy"))


def metrics(row):
    return Counter(wins=int(row["outcome"] == "victory"), ko=int(row["knockouts"] > 0),
                   items=row["itemsUsed"], ms=row["combatMs"], damage=row["incomingDamage"],
                   actions=row["playerActions"], links=row["skillsUsed"].get("nova_link", 0),
                   pulses=row["skillsUsed"].get("orion_disruption_pulse", 0))


def audit(old, new, panel, hold_hp=False):
    with (old / (panel + ".jsonl")).open() as stream:
        controls = {}
        for row in map(json.loads, stream):
            assert key(row) not in controls
            controls[key(row)] = {k: v for k, v in row.items() if k != "decisions"}
    groups = defaultdict(lambda: (Counter(), Counter(), Counter()))
    held = {}
    if hold_hp:
        with (new / "silence-530.jsonl").open() as stream:
            for row in map(json.loads, stream):
                assert row["build"] == "main" and row["start"] == "ascended_god"
                assert row["startHp"]["zeke"] == 530 and not row["rejectedCommands"]
                held[key(row)] = row
    with (new / (panel + ".jsonl")).open() as stream:
        for row in map(json.loads, stream):
            prior = controls.pop(key(row))
            if hold_hp and row["build"] == "main" and row["start"] == "ascended_god":
                row = held.pop(key(row))
            assert row["rejectedCommands"] == prior["rejectedCommands"] == 0
            assert len(row["decisions"]) == row["playerActions"]
            assert not prior["skillsUsed"].get(SCAN)
            a, b, obs = metrics(prior), metrics(row), exposures(row)
            differences = [field for field in INPUTS + ("inventory", "novaLevel", "rendOwned")
                           if prior.get(field) != row.get(field)]
            if differences:
                assert not hold_hp and panel == "focus" and differences == ["startHp"]
                assert row["build"] == "main" and row["start"] == "ascended_god"
                assert prior["startHp"] == dict(row["startHp"], zeke=530)
            obs.update(n=1, changedStarts=int(bool(differences)), won=int(b["wins"] > a["wins"]),
                       lost=int(b["wins"] < a["wins"]))
            if row["outcome"] == "timeout" or prior["outcome"] == "timeout":
                print("Bound", key(row), prior["outcome"], row["outcome"])
            names = ["all", (row["start"], row["policy"])]
            if row["checkpoint"] == "route" and row["start"] == "ascended_god":
                names.append((row["build"] + "-silence", row["policy"]))
            if panel in ("economy", "saving") and row["start"] in ("earned", "silence"):
                names.append(("main", row["policy"]))
                if row["policy"] == "momentum":
                    names.append(("room", row["start"], row["room"]))
            for name in names:
                before, after, counts = groups[name]
                before.update(a)
                after.update(b)
                counts.update(obs)
    assert not controls and not held
    if hold_hp:
        panel = "fixed"
    for name, (a, b, counts) in groups.items():
        n = counts["n"]
        for stats in (a, b):
            stats["sec"] = round(stats.pop("ms") / n / 1000, 2)
            stats["damage"] = round(stats["damage"] / n, 1)
        print(panel, name, dict(counts), dict(a), dict(b))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("upgrades", "focus", "scan"):
        parser.add_argument(name, type=Path)
    paths = parser.parse_args()
    for panel in ("economy", "saving", "upgrades", "focus"):
        audit(paths.focus if panel == "focus" else paths.upgrades, paths.scan, panel)
    audit(paths.focus, paths.scan, "focus", hold_hp=True)
