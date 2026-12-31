"""Compare the Scan build with the Construct trial. Give the two construct.jsonl paths in that order."""
import argparse
import json
from collections import Counter, defaultdict

ART = "source_art_construct"
PLANS = ("normal", "first", "banked", "save", "save-cast")
INPUTS = ("enemies", "startHp", "inventory", "weapons", "mods", "purchases", "unusedAp", "novaLevel", "rendOwned")


def read(path, protection):
    rows = defaultdict(dict)
    with open(path) as stream:
        for row in map(json.loads, stream):
            key = tuple(row[k] for k in ("start", "build", "seed"))
            cast = row["construct"]
            plan = cast["plan"]
            assert plan not in rows[key]
            assert row["rejectedCommands"] == 0 and row["outcome"] in ("victory", "defeat", "timeout")
            assert len(row["decisions"]) == row["playerActions"]
            uses = [d for d in row["decisions"] if d["skill"] == ART]
            assert len(uses) == int("bank" in cast)
            if uses:
                use, = uses
                assert plan not in ("normal", "save") and use["preparing"]
                assert use["before"] == cast["bank"] and use["spent"] == cast["spent"]
                assert use["after"] == use["before"] - use["spent"]
                if protection:
                    assert use["spent"] == 1 and use["healing"] == 0
                    # The caster can still receive an unrelated end-of-turn Regen tick.
                    assert all(amount == 0 for target, amount in cast["hp"].items() if target != "nova")
                    assert cast["stability"] == {k: min(15, v) for k, v in cast["missing"].items()}
                else:
                    assert not any(cast["stability"].values()) and use["after"] == 0
            rows[key][plan] = row
    assert rows, "No trial records"
    for key, variants in rows.items():
        assert set(variants) == set(PLANS)
        if protection:
            assert variants["banked"]["decisions"] == variants["first"]["decisions"], key
    return rows


def clean(d):
    return dict(d, available=[k for k in d["available"] if k != ART],
                blocked={k: v for k, v in d["blocked"].items() if k != ART})


def measure(row):
    cast = row["construct"]
    hits = cast.get("hits", [])
    skills = row["skillsUsed"]
    guard = [h for h in hits if h["prevented"]]
    warned = [h for h in hits if h["warned"]]
    return Counter(n=1, win=int(row["outcome"] == "victory"), ko=int(row["knockouts"] > 0),
                   items=row["itemsUsed"], ms=row["combatMs"], incoming=row["incomingDamage"],
                   links=skills.get("nova_link", 0), pulse=skills.get("orion_disruption_pulse", 0),
                   orion=sum(skills.get(k, 0) for k in ("orion_field_treatment", "orion_stasis_stitch", "orion_nano_repair")),
                   waves=skills.get("nova_blast_wave", 0), warnings=int("firstBank" in cast),
                   empty=int(cast.get("firstBank") == 0), casts=int("bank" in cast),
                   healed=sum(d["healing"] for d in row["decisions"] if d["skill"] == ART),
                   stability=sum(cast.get("stability", {}).values()),
                   restored=int(any(cast.get("stability", {}).values())), guarded=int(bool(guard)),
                   warned=int(bool(warned)), protected=int(any(h["prevented"] for h in warned)),
                   preexisting=int(bool(cast.get("alreadyGuarded"))),
                   prevented=sum(h["prevented"] for h in guard), warnedHP=sum(h["prevented"] for h in warned))


def compare(old, new):
    assert old.keys() == new.keys()
    groups = defaultdict(Counter)
    choices = defaultdict(Counter)
    for key in old:
        label = key[0]
        if label != "silence-530":
            # Same build, same pre-cast commands. Identify which alternative Guard displaced.
            for base, timed in (("normal", "first"), ("save", "save-cast")):
                a, b = new[key][base], new[key][timed]
                steps = b["decisions"]
                i = next((i for i, d in enumerate(steps) if d["skill"] == ART), None)
                assert a["decisions"][:i] == steps[:i]
                if i is None:
                    continue
                other = a["decisions"][i]
                assert all(other[k] == steps[i][k] for k in ("actor", "before", "ms", "preparing"))
                alternative = other["skill"] or other["kind"]
                for name in ("all", alternative, "bank-" + str(other["before"])):
                    choices[base, name].update(
                        n=1, more_damage=int(b["incomingDamage"] > a["incomingDamage"]),
                        incoming=b["incomingDamage"] - a["incomingDamage"],
                        items=b["itemsUsed"] - a["itemsUsed"],
                        ko=int(b["knockouts"] > 0) - int(a["knockouts"] > 0),
                        interruptions=b["enemyInterruptions"] - a["enemyInterruptions"],
                        ms=b["combatMs"] - a["combatMs"])
        for plan in PLANS:
            a, b = old[key][plan], new[key][plan]
            assert all(a[k] == b[k] == old[key]["normal"][k] for k in INPUTS), (key, plan)
            if plan in ("normal", "save"):
                assert "bank" not in a["construct"] and "bank" not in b["construct"]
            if plan != "first":
                assert a["construct"].get("bank") == b["construct"].get("bank")
                assert a["construct"].get("warnings") == b["construct"].get("warnings")
                # Same choices through the cast, except availability, payment and effects.
                for x, y in zip(a["decisions"], b["decisions"]):
                    if x["skill"] == ART:
                        assert all(x[k] == y[k] for k in ("skill", "actor", "before", "targets", "ms")), key
                        break
                    assert clean(x) == clean(y), (key, plan)
                else:
                    assert len(a["decisions"]) == len(b["decisions"])
                    assert measure(a) == measure(b), (key, plan)
            for build, row in (("old", a), ("new", b)):
                data = measure(row)
                if build == "new":
                    data.update(won=int(data["win"] > measure(a)["win"]), lost=int(data["win"] < measure(a)["win"]))
                    if data["won"] or data["lost"]:
                        print("Flip", key, plan, a["outcome"], b["outcome"])
                for group in [label, "all"] + (["primary"] if label != "silence-530" else []):
                    groups[group, build, plan].update(data)
                if label in ("ascended_god", "compliance_avatar"):
                    groups["routes", build, plan].update(data)
                if key in (("hp-only", "protection", 29), ("ascended_god", "main", 17)):
                    print("Case", key, build, plan, row["itemsUsed"], row["knockedOutCrew"],
                          row["combatMs"], row["construct"].get("warnings"), data["prevented"])
    for key, counts in sorted(choices.items()):
        print("Choice", *key, dict(counts))
    header = list(measure(next(iter(old.values()))["normal"])) + ["won", "lost"]
    print("group build plan", *header)
    for key, counts in sorted(groups.items()):
        counts["ms"] = round(counts["ms"] / counts["n"])
        counts["incoming"] = round(counts["incoming"] / counts["n"], 1)
        print(*key, *(counts[k] for k in header))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("control")
    parser.add_argument("candidate")
    args = parser.parse_args()
    compare(read(args.control, False), read(args.candidate, True))
