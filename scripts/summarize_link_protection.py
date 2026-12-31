"""Audit Link windows on two identical recovery panels, with and without extra observations."""
import argparse
import csv
import json
import math
from collections import Counter, defaultdict
from itertools import zip_longest
from pathlib import Path

from summarize_link_recovery import PATCH, TREAT, key


def measure(row, trace, items):
    turns, events = trace["turns"], trace["events"]
    hp, maximum = row["startHp"].copy(), trace["maxHp"]
    assert len(turns) == len(row["decisions"])
    assert sum(e["amount"] for e in events if e["kind"] == "damage") == row["incomingDamage"]
    assert sum(e["amount"] for e in events if e["kind"] == "heal") == row["healing"]
    grants = {}
    for e in row["recovery"]["triggers"]:
        if e["terminal"] or not all(u["alive"] for u in e["after"].values()):
            continue
        i = e["index"]
        assert row["decisions"][i]["actor"] == e["actor"] != "nova"
        grants[turns[i]["end"]] = e
    m = Counter(fights=1, grants=len(grants), triggered=int(bool(grants)), wins=int(row["outcome"] == "victory"))
    credited, pending = Counter(), {}
    # Track each continuous spell below the policy's healing and item thresholds.
    # A previous item on the same target cannot earn another opportunity on the same Orion turn.
    episodes = {limit: defaultdict(set) for limit in (40, 65)}
    crossing = {}
    index = 0
    timeline = [(e["at"], 1, e) for e in events] + [(at, 0, e) for at, e in grants.items()]
    for at, is_log, e in sorted(timeline):
        if not is_log:
            for target in ("nova", e["actor"]):
                assert hp[target] > 0
                # No stacking. Keep the original trigger until a hit consumes it or the target acts.
                if target in pending:
                    m["duplicates"] += 1
                else:
                    pending[target] = at
            continue
        k, t = e["kind"], e["target"]
        if k in ("turn", "skip"):
            pending.pop(t, None)
            if k == "skip":
                m["skips"] += 1
                continue
            d, u = row["decisions"][index], turns[index]
            index += 1
            assert d["actor"] == t and u["start"] == at and u["hp"] == hp
            if t == "orion":
                legal = {PATCH, TREAT}.intersection(d["available"])
                for limit, people in episodes.items():
                    for person, value in hp.items():
                        if 0 < value < maximum[person] * (limit / 100):
                            people[person].add("turn")
                            if legal:
                                people[person].add("legal")
                                if d["skill"] in legal and person in d["targets"]:
                                    people[person].add("healed")
                                elif d["skill"] in legal:
                                    people[person].add("other")
            if d["kind"] == "item":
                person = u["itemTarget"]
                assert 0 < hp[person] < maximum[person] * .4
                m["items"] += 1
                for limit, people in episodes.items():
                    seen = people.pop(person, set())
                    for label in seen:
                        m[label + str(limit)] += 1
                    if "legal" in seen and "healed" not in seen:
                        m["unused" + str(limit)] += 1
                # Attribute only the hit that took this target below the item threshold.
                # Earlier damage, future retargeting and intervening heals can still matter.
                hit = crossing.get(person, {})
                m["itemLinked"] += int(bool(hit))
                items.append(dict(zip(("start", "build", "seed", "plan"), key(row)),
                                  link="skip" if row["recovery"]["skipLink"] else "on",
                                  ms=d["ms"], actor=t, target=person, hp=hp[person],
                                  maxHp=maximum[person], lowAllies=sum(
                                      0 < v < maximum[a]*.4 for a, v in hp.items()), **hit))
                m["itemAfterHit"] += int(m["hits"] > 0)
                m["itemAfterGrant"] += int(any(g < at for g in grants))
            continue

        before = hp[t]
        if k == "heal":
            hp[t] += e["amount"]
        else:
            assert k == "damage"
            hp[t] = max(0, before - e["amount"])
            catch = False
            if e["direct"] and e["amount"] > 0 and before:
                defense = e["defenses"]
                assert defense["guarded"] == (e["guard"] > 0)
                m.update(direct=1, loss=before-hp[t])
                if t in pending:
                    catch = True
                    credited[pending.pop(t)] += 1
                    cover = defense["shield"] == "zeke"
                    guard = defense["guarded"]
                    other = bool(defense["shield"]) and not cover
                    m.update(hits=1, nova=int(t == "nova"), partner=int(t != "nova"),
                             guard=int(guard), cover=int(cover), overlap=int(guard or cover),
                             otherShield=int(other), brace=int(e["brace"] > 0),
                             clear=int(not (guard or cover or other or e["brace"])),
                             exposed=before-hp[t], lethal=int(hp[t] == 0))
            if before >= maximum[t]*.4 > hp[t]:
                crossing[t] = dict(skill=e["skill"], before=before, damage=e["amount"],
                                   gap=math.ceil(maximum[t]*.4)-hp[t], shield=defense["shield"],
                                   guard=defense["guarded"]) if catch else {}
                m["crossings"] += 1
                m["linkedCrossings"] += int(catch)
        if not hp[t]:
            pending.pop(t, None)
        for limit, people in episodes.items():
            if not hp[t] or hp[t] >= maximum[t]*(limit/100):
                people.pop(t, None)
    assert hp == row["endHp"] and index == len(turns) and m["items"] == row["itemsUsed"]
    assert all(n in (1, 2) for n in credited.values())
    m.update(useful=len(credited), both=sum(n == 2 for n in credited.values()),
             reached=int(bool(credited)), clearFights=int(m["clear"] > 0))
    return m


def audit(baseline, observed):
    records = {}
    items = []
    with baseline.open() as a, observed.open() as b:
        for old, new in zip_longest(a, b):
            row = json.loads(new)
            trace = row.pop("protection")
            identity = (*key(row), "skip" if row["recovery"]["skipLink"] else "on")
            assert row == json.loads(old) and identity not in records and not row["rejectedCommands"], identity
            records[identity] = measure(row, trace, items)
    assert len(records) == 2688
    return records, items


def summarize(records, items, output):
    groups = defaultdict(Counter)
    cols = sorted({k for m in records.values() for k in m})
    with output.with_suffix(".items.csv").open("w", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=list(dict.fromkeys(k for item in items for k in item)))
        writer.writeheader()
        writer.writerows(items)
    with output.open("w", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["start", "build", "seed", "plan", "link", *cols])
        for identity, m in records.items():
            start, build, _, plan, mode = identity
            writer.writerow([*identity, *(m[k] for k in cols)])
            names = [start]
            if start != "silence-530":
                names.append("primary")
            if start in ("ascended_god", "compliance_avatar"):
                names.extend(["routes", build+"-"+start])
            for name in names:
                groups[name, plan, mode].update(m)
    for key_tuple, metrics in sorted(groups.items()):
        print(*key_tuple, json.dumps({k: metrics[k] for k in cols}))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for arg in ("baseline", "observed", "output"):
        parser.add_argument(arg, type=Path)
    args = parser.parse_args()
    summarize(*audit(args.baseline, args.observed), args.output)
