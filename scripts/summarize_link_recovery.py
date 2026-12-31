"""Audit paired Link decisions against the Construct build. Inputs are construct.jsonl and recovery.jsonl."""
import argparse
import csv
import json
from collections import Counter, defaultdict
from pathlib import Path

from summarize_construct import INPUTS

PLANS = ("normal", "first", "save", "save-cast")
LINK = "nova_link"
PATCH = "orion_stasis_stitch"
TREAT = "orion_field_treatment"
REPAIR = "orion_nano_repair"


def key(row):
    return row["start"], row["build"], row["seed"], row["construct"]["plan"]


def metrics(row):
    obs = row["recovery"]
    ds = row["decisions"]
    assert row["rejectedCommands"] == 0 and len(ds) == row["playerActions"]
    assert row["outcome"] in ("victory", "defeat", "timeout")
    assert sum(obs["healsBySource"].values()) == row["healing"]
    assert sum(row["itemUses"].values()) == row["itemsUsed"]
    skills = Counter(d["skill"] for d in ds if d["skill"])
    assert skills == Counter(row["skillsUsed"])
    assert not obs["skipLink"] or not skills[LINK]
    assert all(d["skill"] in d["available"] for d in ds if d["skill"])
    m = Counter(n=1, wins=int(row["outcome"] == "victory"), timeout=int(row["outcome"] == "timeout"),
                ko=int(row["knockouts"] > 0), items=row["itemsUsed"], ms=row["combatMs"],
                medkits=row["itemUses"].get("medkit_plus", 0), supplied=int(row["itemsUsed"] > 0),
                links=skills[LINK], used=int(skills[LINK] > 0), construct=skills["source_art_construct"],
                orion=skills[PATCH]+skills[TREAT]+skills[REPAIR], patch=skills[PATCH],
                treatment=skills[TREAT], repair=skills[REPAIR], pulse=skills["orion_disruption_pulse"],
                orionTurns=sum(d["actor"] == "orion" for d in ds),
                orionHP=sum(d["healing"] for d in ds if d["skill"] in (PATCH, TREAT)),
                linkHP=sum(d["healing"] for d in ds if d["skill"] == LINK),
                regen=obs["healsBySource"].get("status_regen", 0), hp=row["healing"],
                damage=row["incomingDamage"], crew=row["playerActions"], enemies=row["enemyActions"],
                waves=skills["nova_blast_wave"], interrupted=row["enemyInterruptions"])
    seen = set()
    for e in obs["triggers"]:
        i = e["index"]
        assert i not in seen and e["targets"]
        seen.add(i)
        d = ds[i]
        assert d["actor"] == e["actor"] != "nova" and d["kind"] in ("basic", "skill")
        assert set(e["targets"]) <= set(d["followUps"]) & set(d["damagedTargets"])
        assert set(e["after"]) == {"nova", e["actor"]}
        m.update(actions=1, marks=len(e["targets"]), multi=int(len(e["targets"]) > 1),
                 terminal=int(e["terminal"]), basic=int(d["kind"] == "basic"))
        for phase in ("before", "after"):
            pair = e[phase]
            assert all(u["missing"] >= 0 for u in pair.values())
            # Two living partners, one restoration apiece, no spillover, no simulated carry-forward.
            if not all(u["alive"] for u in pair.values()):
                m[phase+"Down"] += 1
                continue
            gaps = [pair[actor]["missing"] for actor in ("nova", e["actor"])]
            potential = sum(min(15, gap) for gap in gaps)
            m[phase+"Useful"] += int(potential > 0)
            m[phase+"Points"] += potential
            if phase == "after":
                m.update(novaGap=int(gaps[0] > 0), partnerGap=int(gaps[1] > 0), bothGap=int(all(gaps)),
                         hpGap=int(any(u["missingHp"] for u in pair.values())),
                         novaPoints=min(15, gaps[0]), partnerPoints=min(15, gaps[1]),
                         broken=int(any(u["broken"] for u in pair.values())))
                if not e["terminal"]:
                    m.update(live=1, liveUseful=int(potential > 0), livePoints=potential,
                             liveHpGap=int(any(u["missingHp"] for u in pair.values())),
                             liveNova=int(gaps[0] > 0), livePartner=int(gaps[1] > 0))
    m["triggerFights"] = int(bool(seen))
    m["usefulFights"] = int(m["liveUseful"] > 0)
    return m


def audit(control, experiment):
    with control.open() as stream:
        controls = {key(row): row for row in map(json.loads, stream) if row["construct"]["plan"] in PLANS}
    assert len(controls) == 21 * 16 * len(PLANS)
    records = []
    with experiment.open() as stream:
        for line in stream:
            a, b = json.loads(line), json.loads(next(stream))
            k = key(a)
            assert k == key(b) and not a["recovery"]["skipLink"] and b["recovery"]["skipLink"]
            assert controls.pop(k) == {field: value for field, value in a.items() if field != "recovery"}, k
            assert all(a[field] == b[field] for field in INPUTS + ("room", "policy", "checkpoint")), k
            x, y = metrics(a), metrics(b)
            ix = next((i for i, d in enumerate(a["decisions"]) if d["skill"] == LINK), None)
            assert a["decisions"][:ix] == b["decisions"][:ix], k
            if ix is None:
                assert x == y and a["recovery"]["triggers"] == b["recovery"]["triggers"], k
            else:
                assert all(a["decisions"][ix][field] == b["decisions"][ix][field]
                           for field in ("ms", "actor", "before", "available", "preparing")), k
            records.append((k, x, y))
    assert not controls
    return records


def summarize(rows, output):
    groups = defaultdict(Counter)
    pairs = defaultdict(Counter)
    fields = sorted({k for _, x, y in rows for m in (x, y) for k in m})
    with output.open("w", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["start", "build", "seed", "plan", "link", *fields])
        for (start, build, seed, plan), x, y in rows:
            names = [start]
            if start != "silence-530":
                names.append("primary")
            if start in ("compliance_avatar", "ascended_god"):
                names += ["routes", build+"-"+start]
            for mode, m in (("on", x), ("skip", y)):
                writer.writerow([start, build, seed, plan, mode, *(m[k] for k in fields)])
                for name in names:
                    groups[name, plan, mode].update(m)
            for name in names:
                pairs[name, plan].update(lost=int(x["wins"] > y["wins"]), gained=int(x["wins"] < y["wins"]),
                                         moreItems=int(y["items"] > x["items"]), fewerItems=int(y["items"] < x["items"]))
            if x["wins"] != y["wins"] or x["timeout"] or y["timeout"]:
                print("Outcome", start, build, seed, plan, x["wins"], y["wins"], x["timeout"], y["timeout"])
    cols = ("n wins timeout ko items links used construct orion pulse orionTurns orionHP linkHP regen "
            "actions marks multi basic terminal afterDown triggerFights novaGap partnerGap bothGap "
            "afterUseful afterPoints liveUseful livePoints usefulFights hpGap beforeUseful beforePoints "
            "medkits supplied live liveHpGap liveNova livePartner").split()
    print("group plan link", *cols, "seconds lost gained moreItems fewerItems")
    for (name, plan, mode), m in sorted(groups.items()):
        p = pairs[name, plan]
        print(name, plan, mode, *(m[c] for c in cols), round(m["ms"]/m["n"]/1000, 2),
              *(p[k] for k in ("lost", "gained", "moreItems", "fewerItems")))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("control", type=Path)
    parser.add_argument("experiment", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    summarize(audit(args.control, args.experiment), args.output)
