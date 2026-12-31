"""Verify the paired combat traces and summarize fixed policies. No gameplay changes."""
import argparse
import csv
import json
from collections import defaultdict
from pathlib import Path

from summarize_momentum_saving import HEALS, INPUTS, KEY, WAVE, measure

DEEP = {"momentum", "momentum-no-link", "respond", "one-basic", "bank", "area", "area-break"}
SILENCE = {"power-low", "rescue", "rescue-no-link", "after-loss", "solo-build", "momentum", "momentum-no-link", "one-basic"}
REND = {"rend", "rend-build", "no-rend", "rend-build-control"}
EXTRA = {"livingCrew", "low", "foes", "rendTargets", "broken", "recharge", "rendHits", "plasma"}


def rows(path):
    with path.open() as stream:
        for line in stream:
            yield json.loads(line)


def identity(row):
    return tuple(row[k] for k in KEY)


def common(row):
    copy = {k: v for k, v in row.items() if k not in ("novaLevel", "rendOwned", "inventory")}
    copy["decisions"] = [{k: v for k, v in d.items() if k not in EXTRA} for d in row["decisions"]]
    return copy


def metrics(row):
    d = row["decisions"]
    nova = [a for a in d if a["actor"] == "nova"]
    wave = [a for a in nova if a["skill"] == WAVE]
    stats = measure(row)
    result = dict(win=stats["win"], timeout=int(row["outcome"] == "timeout"), ko=stats["ko"],
                  items=stats["items"], links=stats["links"], ms=stats["ms"], incoming=stats["damage"],
                  interrupts=stats["interrupts"], nova=len(nova), basics=stats["basics"],
                  waves=len(wave), castsOnGroup=sum(a["foes"] > 1 for a in wave),
                  waveFights=int(bool(wave)), groupWaveFights=int(any(a["foes"] > 1 for a in wave)),
                  plasma=sum(a["plasma"] for a in nova),
                  rend=sum(a["rendHits"] for a in nova), windows=sum(bool(a["rendTargets"]) for a in nova),
                  rendFights=int(any(a["rendHits"] for a in nova)),
                  rendChoices=sum(a.get("savingChoice") == "rend" for a in nova),
                  builds=sum(a.get("savingChoice") == "build" for a in nova),
                  lastNova=sum(a["livingCrew"] == 1 for a in nova),
                  orionPatches=sum(a["skill"] in ("orion_stasis_stitch", "orion_field_treatment") and
                                   a["healing"] > 0 for a in d),
                  recover=row["enemySkills"].get("source_recover", 0))
    assert result["rend"] == row["passives"].get("Rend Round", 0)
    assert result["plasma"] == row["passives"].get("Plasma Burst", 0)
    for a in nova:
        if a["rendHits"]:
            assert a["kind"] == "basic" and set(a["rendTargets"]).intersection(a["damagedTargets"])
        if a["plasma"]:
            assert a["kind"] == "basic" and a["before"] < 2 <= a["after"] and a["recharge"] == 0
        if a.get("savingChoice") == "rend":
            assert not a["preparing"] and a["rendTargets"] and a["kind"] == "basic"
        if a.get("savingChoice") == "build" and row["policy"].startswith("area"):
            assert not a["preparing"] and a["foes"] > 1
    return result


def audit(path, control):
    cases = defaultdict(dict)
    results = []
    for r in rows(path):
        case, policy = identity(r), r["policy"]
        assert policy not in cases[case], (case, policy)
        cases[case][policy] = r
        assert r["rejectedCommands"] == 0 and r["outcome"] in ("victory", "defeat", "timeout")
        if policy in ("rescue-no-link", "momentum-no-link"):
            assert "nova_link" not in r["skillsUsed"]
        if policy in ("power-low", "solo-build"):
            # Offensive hits can trigger passive self-healing on equipped route saves.
            assert not r["itemsUsed"] and HEALS.isdisjoint(r["skillsUsed"])
            assert all(not d["healing"] or d["damage"] > 0 for d in r["decisions"])
        results.append(dict(zip(KEY, case), policy=policy, **metrics(r)))
    seeds = {k[-1] for k in cases}
    assert seeds and len(cases) == 25 * len(seeds)
    expected = {}
    for case, variants in cases.items():
        ref = variants["momentum"]
        enemy = ref["enemies"][0]
        policies = DEEP if enemy == "compliance_avatar" else SILENCE if enemy == "ascended_god" else {"momentum"}
        assert set(variants) == (policies | REND if ref["rendOwned"] else policies), case
        for policy, row in variants.items():
            assert all(ref[k] == row[k] for k in (*INPUTS, "inventory", "novaLevel")), (case, policy)
            assert row["rendOwned"] == (ref["rendOwned"] and policy not in ("no-rend", "rend-build-control"))
            if case[0] != "route" and policy in {"momentum", "respond", "one-basic", "bank", "power-low"}:
                expected[case, policy] = common(row)
        if ref["rendOwned"]:
            for active, disabled in [("momentum", "no-rend"), ("rend-build", "rend-build-control")]:
                control_decisions = variants[disabled]["decisions"]
                assert "Rend Round" not in variants[disabled]["passives"]
                for i, d in enumerate(variants[active]["decisions"]):
                    if d.get("rendHits"):
                        # Same state and attack up to the first damage bonus.
                        assert all(d[k] == control_decisions[i][k] for k in ("ms", "kind", "before", "targets"))
                        break
                    assert d == control_decisions[i], (case, active, i)
        if "power-low" in variants:
            # Defensive choices cannot affect the run before a KO in the delayed policy.
            base = variants["power-low"]["decisions"]
            for policy in ("after-loss", "solo-build"):
                changed = variants[policy]["decisions"]
                for i, d in enumerate(base):
                    if d["livingCrew"] < len(ref["startHp"]) and policy == "after-loss":
                        break
                    if d["livingCrew"] == 1 and d["actor"] == "nova" and policy == "solo-build":
                        break
                    assert d == changed[i], (case, policy, i)
    count = len(expected)
    for filename in ("saving.jsonl", "economy.jsonl"):
        for row in rows(control / filename):
            key = identity(row), row["policy"]
            if key in expected:
                assert row == expected.pop(key), key
    assert not expected and count == 60 * len(seeds)
    print("Matched starts", len(cases), "identical control traces", count, "fights", len(results))
    print("Timeouts", [tuple(r[k] for k in (*KEY, "policy")) for r in results if r["timeout"]])
    return results


def summarize(records):
    grouped = defaultdict(list)
    for r in records:
        name = r["start"]
        if r["checkpoint"] == "route":
            if name != "compliance_avatar" and r["policy"] in REND | {"momentum"}:
                grouped["all-rend-encounters", r["policy"]].append(r)
            if name not in ("compliance_avatar", "ascended_god"):
                continue
            name = "route-" + name
        grouped[name, r["policy"]].append(r)
    print("start policy n wins timeouts KO items meanSeconds waves groupWaves plasma rendHits rendFights links orionPatches")
    for (name, policy), group in grouped.items():
        def total(k):
            return sum(r[k] for r in group)
        print(name, policy, len(group), total("win"), total("timeout"), total("ko"), total("items"),
              round(total("ms") / (1000 * len(group)), 2), total("waves"), total("castsOnGroup"),
              total("plasma"), total("rend"), total("rendFights"), total("links"), total("orionPatches"))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("focus", type=Path)
    parser.add_argument("control", type=Path)
    parser.add_argument("csv", type=Path)
    args = parser.parse_args()
    records = audit(args.focus, args.control)
    summarize(records)
    with args.csv.open("w", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=records[0])
        writer.writeheader()
        writer.writerows(records)
