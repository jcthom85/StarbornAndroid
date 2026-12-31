"""Pair the Link prototype with the observed active and skipped recovery controls."""
import argparse
import csv
import json
from collections import Counter, defaultdict
from pathlib import Path

from summarize_construct import INPUTS
from summarize_link_protection import measure
from summarize_link_recovery import key, metrics


def check_hits(row, skipped):
    # Reconstruct the expected hit list independently using the observer's log offsets.
    hits, trace = row["prototype"], row["protection"]
    expected = [(i["at"], i["target"], i["amount"], i["hp"], i["trigger"]) for i in hits]
    turns = trace["turns"]
    starts = [(turns[e["index"]]["end"], 0, e) for e in row["recovery"]["triggers"]
              if not e["terminal"] and all(u["alive"] for u in e["after"].values())]
    hp, pending, actual = row["startHp"].copy(), {}, []
    for at, log, e in sorted(starts + [(e["at"], 1, e) for e in trace["events"]]):
        if not log:
            for target in ("nova", e["actor"]):
                pending.setdefault(target, e["index"])
            continue
        t = e["target"]
        if e["kind"] in ("turn", "skip"):
            pending.pop(t, None)
        elif e["kind"] == "heal":
            hp[t] += e["amount"]
        elif e["kind"] == "damage":
            if t in pending and e["direct"] and hp[t] and e["amount"]:
                actual.append((at, t, e["amount"], hp[t], pending.pop(t)))
            hp[t] = max(0, hp[t]-e["amount"])
            if not hp[t]:
                pending.pop(t, None)
    assert expected == actual, key(row)
    assert all(h["amount"] == round(.8*h["raw"]) for h in hits)
    if not hits:
        assert {k: v for k, v in row.items() if k != "prototype"} == skipped, key(row)
        return
    first = hits[0]
    n = sum(turn["end"] <= first["at"] for turn in turns)
    assert row["decisions"][:n] == skipped["decisions"][:n]
    events = trace["events"]
    j = next(i for i, e in enumerate(events) if e["at"] == first["at"])
    reference = skipped["protection"]["events"]
    assert events[:j] == reference[:j] and dict(events[j], amount=first["raw"]) == reference[j]


def analyze(row):
    m = metrics(row)
    timing = measure(row, row["protection"], [])
    hits = row.get("prototype", [])
    m.update(catches=timing["hits"], reached=timing["reached"], useful=timing["useful"],
             urgent=timing["legal40"], loss=timing["loss"],
             saved=sum(min(h["raw"], h["hp"])-min(h["amount"], h["hp"]) for h in hits),
             survived=sum(h["amount"] < h["hp"] <= h["raw"] for h in hits))
    return m


def compare(controls, candidate):
    seen = set()
    with controls.open() as baseline, candidate.open() as stream:
        for row in map(json.loads, stream):
            active, skip = json.loads(next(baseline)), json.loads(next(baseline))
            k = key(row)
            assert key(active) == key(skip) == k and k not in seen
            seen.add(k)
            assert not active["recovery"]["skipLink"] and skip["recovery"]["skipLink"] and row["recovery"]["skipLink"]
            assert all(active[f] == skip[f] == row[f] for f in INPUTS + ("room", "policy", "checkpoint"))
            check_hits(row, skip)
            a, b, c = map(analyze, (active, skip, row))
            assert c["catches"] == len(row["prototype"])
            assert b["reached"] == c["reached"]
            for label, m in (("active", a), ("skip", b), ("prototype", c)):
                if label == "prototype":
                    for name, reference in (("Active", a), ("Skip", b)):
                        m["lost"+name] = int(reference["wins"] > m["wins"])
                        m["gained"+name] = int(reference["wins"] < m["wins"])
                        m["more"+name] = int(reference["items"] < m["items"])
                        m["fewer"+name] = int(reference["items"] > m["items"])
                yield (*k, label), m
        assert len(seen) == 1344 and next(baseline, None) is None


def summarize(results, output):
    groups = defaultdict(Counter)
    cols = ("n wins timeout ko items medkits orion pulse orionTurns links construct ms loss live useful "
            "reached catches saved survived gainedSkip lostSkip fewerSkip moreSkip gainedActive lostActive").split()
    with output.open("w", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["start", "build", "seed", "plan", "mode", *cols])
        for identity, m in results:
            start, build, _, plan, mode = identity
            writer.writerow([*identity, *(m[k] for k in cols)])
            names = [start]
            if start != "silence-530":
                names.append("primary")
            if start in ("ascended_god", "compliance_avatar"):
                names.extend(["routes", build+"-"+start])
            for name in names:
                groups[name, plan, mode].update(m)
    print("group plan mode", *cols, "seconds")
    for group, m in sorted(groups.items()):
        print(*group, *(m[k] for k in cols), round(m["ms"]/m["n"]/1000, 2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for arg in ("controls", "candidate", "output"):
        parser.add_argument(arg, type=Path)
    args = parser.parse_args()
    summarize(compare(args.controls, args.candidate), args.output)
