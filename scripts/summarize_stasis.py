"""Verify the Phase 4i controls before reporting the isolated Stasis decisions."""
import csv
import json
import sys
from collections import Counter, defaultdict
from pathlib import Path

PLANS = ("normal", "first", "save", "stasis", "blast", "save-warning", "warning", "wave-warning")
STASIS = "source_art_stasis"
WAVE = "nova_blast_wave"
RECOVERY = ("orion_stasis_stitch", "orion_field_treatment", "orion_nano_repair")


def read(panel, baseline):
    pairs = defaultdict(dict)
    references = sorted(baseline.glob("passive-*.json"))
    assert len(references) == 16
    for path in references:
        old = json.loads(path.read_text())
        seed = int(path.stem.split("-")[1])
        current = json.loads((panel / f"stasis-reference-{seed}.json").read_text())
        previous_mode, mode = old.pop("mode"), current.pop("mode")
        assert previous_mode == "passive" and mode == "stasis-reference"
        assert old == current, seed
        assert bool(old["creditsSeen"]) == (seed != 79)
        eligible = {}
        assert len(old["encounters"]) == len(old["progression"])
        for fight, step in zip(old["encounters"], old["progression"]):
            if STASIS in step["abilities"].get("nova", []):
                eligible[seed, fight["enemy"]] = fight
        assert len(eligible) == (1 if seed == 79 else 8)
        with (panel / f"{seed}.jsonl").open() as stream:
            for row in map(json.loads, stream):
                key = seed, row["enemy"]
                if key[1] == "hk_droid":
                    assert row["room"] == "deep_anchor_chamber"
                    assert row["plan"] == "normal" or key in eligible
                    eligible.setdefault(key, row)
                original = eligible[key]
                plan = row["plan"]
                assert plan in PLANS and plan not in pairs[key]
                assert row["outcome"] in ("Victory", "Defeat")
                for name in ("room", "world", "seed", "owned", "inventory", "credits", "crew", "hp"):
                    assert original[name] == row[name], (key, plan, name)
                if plan == "normal":
                    for name in original.keys() - {"carried", "carriedHp", "carriedCredits"}:
                        assert original[name] == row[name], (key, name)
                pairs[key][plan] = row
    assert len(pairs) == 137
    for key, runs in pairs.items():
        assert runs.keys() == set(PLANS)
        for control, options in (("normal", ("first",)), ("save", ("stasis", "blast")),
                                 ("save-warning", ("warning", "wave-warning"))):
            baseline = runs[control]
            choice = runs[options[0]]["cast"]
            for plan in options:
                r = runs[plan]
                cast = r["cast"]
                if not choice:
                    assert {**r, "plan": control} == baseline, (key, plan)
                    continue
                assert cast["bank"] in (2, 3) and cast["after"] == 0
                assert cast["skill"] == (WAVE if plan in ("blast", "wave-warning") else STASIS)
                for name in ("target", "prefix", "turn", "at", "bank", "grace", "before", "warnings"):
                    assert cast[name] == choice[name], (key, plan, name)
                n = cast["prefix"]
                assert r["actions"][:n] == baseline["actions"][:n], key
                n = cast["turn"]
                assert r["decisions"][:n-1] == baseline["decisions"][:n-1], key
                for name in ("at", "bank", "reason", "warnings", "wave"):
                    assert r["decisions"][n-1][name] == baseline["decisions"][n-1][name], key
                assert r["decisions"][n-1]["choice"] == cast["skill"]
    return pairs


def metrics(row):
    skills = row["skills"]
    m = Counter(n=1, wins=int(row["outcome"] == "Victory"), ko=int(bool(row["ko"])),
                items=sum(row["items"].values()), orion=sum(skills.get(k, 0) for k in RECOVERY),
                ms=row["ms"], anchor=skills.get(STASIS, 0), wave=skills.get(WAVE, 0))
    c = row["cast"]
    if c:
        m.update(forced=1, maxBank=int(c["bank"] == 3), singleFoe=int(c["enemyCount"] == 1),
                 freeze=int("freeze" in c["applied"]), stun=int("stun" in c["applied"]),
                 opening=int("crew_opening" in c["applied"]), dead=int(c["dead"]), grace=int(c["grace"] > 0),
                 alreadyRecovering=int(c["recovering"]), alreadyBroken=int(c["breakBefore"] > 0),
                 alreadyControlled=int(bool(set(c["before"]) & {"stun", "freeze", "short"})),
                 impact=c["damage"], focused=c["focused"], warnings=int(bool(c["warnings"])),
                 interrupted=int(any(s.endswith(" interrupted") for s in c["skips"])),
                 recoveryAfter=int(c["recoveryAfter"]))
    return m


def main(panel, baseline):
    pairs = read(panel, baseline)
    print("16 matched campaigns, 121 matched Anchor encounters plus 16 optional Droid fights,",
          len(pairs)*len(PLANS), "isolated fights")
    optional = {k: v for k, v in pairs.items() if k[1] == "hk_droid"}
    pairs = {k: v for k, v in pairs.items() if k not in optional}
    assert len(pairs) == 121
    normal = [r["normal"] for r in pairs.values()]
    ds = [d for r in normal for d in r["decisions"]]
    ready = [d for d in ds if d["reason"] == "ready"]
    print("Offensive decisions", len(ds), Counter(d["reason"] for d in ds))
    print("Ready", len(ready), "in", sum(any(d["reason"] == "ready" for d in r["decisions"]) for r in normal),
          "fights, wave ready", sum(d["wave"] for d in ready), "under warning", sum(bool(d["warnings"]) for d in ready))
    print("Chosen on ready turns", Counter(d["choice"] for d in ready))
    print("Wave element on banked casts", Counter(x["blast"]["cast"]["element"]
          for x in pairs.values() if x["blast"]["cast"]))
    for plan in ("warning", "wave-warning"):
        warnings = [r[plan]["cast"] for r in pairs.values() if r[plan]["cast"]]
        print(plan, "after warning", Counter((c["dead"], c["phaseChange"], c["pendingAfter"],
            any(x.endswith(" interrupted") for x in c["skips"])) for c in warnings))
    for plan in PLANS:
        group = [x[plan] for x in optional.values()]
        print("Droid", plan, "repairs", sum(r["repairs"] for r in group),
              "hp", sum(r["repairedHp"] for r in group), "fights with repair", sum(r["repairs"] > 0 for r in group))
    with (panel.parent / "results.csv").open("w", newline="") as stream:
        writer = None
        for group in ["all", *sorted({k[1] for k in pairs}), "seed79", "hk_droid"]:
            for plan in PLANS:
                counts = Counter()
                for (seed, enemy), runs in (optional if group == "hk_droid" else pairs).items():
                    if group in ("all", enemy) or (seed == 79 and group == "seed79"):
                        counts.update(metrics(runs[plan]))
                if writer is None:
                    fields = list(metrics(next(r["stasis"] for r in pairs.values() if r["stasis"]["cast"])))
                    writer = csv.DictWriter(stream, ["group", "plan", *fields])
                    writer.writeheader()
                writer.writerow(dict(group=group, plan=plan, **{k: counts[k] for k in fields}))
                if group == "all":
                    print(plan, dict(counts))
    for a, b in (("stasis", "blast"), ("warning", "wave-warning")):
        delta = Counter()
        for runs in pairs.values():
            ca, cb = runs[a]["cast"], runs[b]["cast"]
            if not ca:
                continue
            delta["less focused" if ca["focused"] < cb["focused"] else
                  "more focused" if ca["focused"] > cb["focused"] else "equal focused"] += 1
            if ca["warnings"]:
                for label, c in (("anchor", ca), ("wave", cb)):
                    if not c["dead"] and not any(x.endswith(" interrupted") for x in c["skips"]):
                        delta[label+" survived without interrupt"] += 1
        print(a, "vs", b, delta)
        for title, group in (("main", pairs), ("droid", optional)):
            matched = [(runs[a], runs[b]) for runs in group.values() if runs[a]["cast"]]
            solo = [(x["cast"]["focused"], y["cast"]["focused"])
                    for x, y in matched if x["cast"]["enemyCount"] == 1]
            print(title, "solo casts", len(solo), "focused damage", [sum(col) for col in zip(*solo)])
            print(title, "paired outcomes", Counter((x["outcome"], y["outcome"]) for x, y in matched))
            print(title, "paired items, Stasis minus Wave", Counter(
                sum(x["items"].values()) - sum(y["items"].values()) for x, y in matched))


if __name__ == "__main__":
    main(*map(Path, sys.argv[1:]))
