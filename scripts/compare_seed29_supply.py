"""Reconcile Phase 5e campaign captures, matched finales and unmodified recovery routes."""
from collections import Counter
import json
from pathlib import Path
import sys

from compare_ally_opening import SEEDS, stock
from compare_momentum_prices import ARMS, PANELS, POLICIES, schedule, load, measures


def capture(root, name):
    return root / name / "build/reports" / ("ally-opening-" + name.split("-", 1)[1])


def checked(folder):
    assert "ran=1 failed=0 skipped=0" in (folder / "run.log").read_text(), folder
    return folder


def campaigns(root, old):
    for panel in PANELS:
        for arm in ARMS:
            for policy in POLICIES:
                group = f"{policy}-{panel}"
                name = f"{arm}-{group}"
                checked(root / name)
                load(capture(root, name), 29, [old / arm / group])
        name = f"fast-ordinary-{panel}"
        folder = checked(root / ("panel-" + name)) / "build/reports" / f"ally-opening-ordinary-{panel}"
        load(folder, 29, [capture(root, name)])
        repeat = checked(root / f"panel-fast-basic-{panel}") / "build/reports" / f"ally-opening-basic-{panel}"
        totals = Counter()
        late = []
        for seed in SEEDS:
            trial, events, orders = load(folder, seed, [repeat])
            base = load(old / "both" / f"ordinary-{panel}", seed, [])[0]
            assert schedule(trial) == schedule(base) and not trial["assistance"]
            assert trial["creditsSeen"] and sum("_mq" in q for q in trial["quests"]) == 30
            encounters = trial["encounters"]
            assert len(encounters) == len(events) == len(orders) == len(trial["progression"]) == 27
            for i, (f, audit, commands) in enumerate(zip(encounters, events, orders)):
                assert f["outcome"] == ("Retreat" if i == 6 else "Victory")
                ref = base["encounters"][i]
                assert all(f[k] == ref[k] for k in ("seed", "enemy", "crew", "room"))
                a, b = trial["progression"][i], base["progression"][i]
                assert all(a[k] == b[k] for k in a.keys() - {"inventory", "credits"})
                if i < 5:
                    assert f == ref
                if i == 5:
                    assert f != ref
                measures(f, commands, audit["events"], ARMS["both"])
                totals["items"] += sum(f["items"].values())
                totals["ko_fights"] += int(bool(f["ko"]))
            totals["warden"] += sum(encounters[5]["items"].values())
            totals["shore"] += sum(encounters[22]["items"].values())
            totals["finish_empty"] += int(not stock(encounters[-1]["afterCombat"]))
            if not stock(encounters[-1]["inventory"]):
                late.append(seed)
        print(panel, totals, "arrived empty", late)
    print("12 seed 29 controls and both repeated candidate routes matched")
    print("96 candidate files identical across the two strategies")


def results(root, name):
    path = checked(root / (name + "-replay")) / "results.jsonl"
    rows = [json.loads(line) for line in path.read_text().splitlines()]
    assert len(rows) == len({r["name"] for r in rows})
    for r in rows:
        assert r["credits"] == (r["encounters"][-1]["outcome"] == "Victory")
        assert all(f["seed"] == 29 for f in r["encounters"])
    return {r["name"]: r for r in rows}


def replay(root):
    matrix = {n: (src, enemy, qty) for n, src, enemy, qty in
              (line.split() for line in (root / "matrix.txt").read_text().splitlines())}
    checks = 0
    for rule in ("both-ordinary", "kick-basic", "kick-ordinary", "current-ordinary", "current-basic"):
        rows = results(root, "check-" + rule if rule == "current-basic" else rule)
        assert rows.keys() == matrix.keys() and len(rows) == 54
        for label, row in rows.items():
            src, enemy, qty = matrix[label]
            first = row["encounters"][0]
            start = json.loads((root / src / f"{enemy}-29.json").read_text())
            assert first["hp"] == start["partyMemberHp"] and first["enemy"] == enemy
            inv = start["inventory"].copy()
            if qty != "same":
                for k, n in zip(("ration_pack", "medkit_plus", "medkit", "orbital_glimmer_tonic"), map(int, qty.split("/"))):
                    if n:
                        inv[k] = n
                    else:
                        inv.pop(k, None)
            assert first["inventory"] == inv
            if qty == "same" and (src.startswith(rule) or (src.startswith("fast") and rule == "both-ordinary")):
                route, _, commands = load(capture(root, src), 29, [])
                start_at = next(i for i, f in enumerate(route["encounters"]) if f["enemy"] == enemy)
                assert row["encounters"] == route["encounters"][start_at:] and row["commands"] == commands[start_at:]
                checks += 1
        low = rows["low-shore"]["encounters"]
        high = rows["high-shore"]["encounters"]
        assert sum(low[0]["items"].values()) == 14 and sum(high[0]["items"].values()) == 10
        assert not rows["low-shore"]["credits"] and rows["high-shore"]["credits"]
        assert low[0]["actions"][:25] == high[0]["actions"][:25]
        assert "itemId=medkit_plus" in low[0]["actions"][25] and "itemId=ration_pack" in high[0]["actions"][25]
        assert not any(rows[n]["credits"] for n in rows if n.startswith("silence-"))
        assert all(r["credits"] for n, r in rows.items() if n.startswith("mix-"))
        if rule == "current-basic":
            extended = results(root, "extend-current-basic")
            assert set(extended) == {n for n, r in rows.items() if r["encounters"][-1]["outcome"] == "timeout"}
            for key, r in extended.items():
                first = rows[key]["encounters"][-1]
                last = r["encounters"][-1]
                assert last["outcome"] == "Defeat" and last["ms"] == 267950
                assert last["actions"][:len(first["actions"])] == first["actions"]
        print(rule, "first loss", low[-1]["enemy"], "timeouts",
              [n for n, r in rows.items() if r["encounters"][-1]["outcome"] == "timeout"],
              "lost mixes", [n for n, r in rows.items() if n.startswith("mix-") and not r["credits"]])
    assert checks == 24
    print(checks, "natural suffixes matched")
    for plan in ("save", "rest", "late"):
        for rule in ("both-ordinary", "kick-basic", "current-ordinary"):
            rows = results(root, f"{plan}-{rule}")
            assert len(rows) == 5
            for r in rows.values():
                first = r["encounters"][0]
                arrival = json.loads((root / r["source"] / "silent_shore_wraith-29.json").read_text())
                assert first["inventory"] == arrival["inventory"]
                if plan == "save":
                    assert "orbital_glimmer_tonic" not in first["items"]
                elif plan == "rest" or r["credits"]:
                    assert r["rests"][-1]["afterEncounters"] == (3 if plan == "rest" else 4)
                    assert r["rests"][-1]["room"] == "source_memory_bridge_span"
            if plan != "late" or rule != "current-ordinary":
                assert all(r["credits"] for r in rows.values())
            print(plan, rule, sum(r["credits"] for r in rows.values()), "of 5")


if __name__ == "__main__":
    if not __debug__:
        sys.exit("Run with assertions enabled")
    root = Path(sys.argv[1])
    campaigns(root, root.parent / "pricing-328")
    replay(root)
