"""Compare paired continuous main-route traces and keep separate retries out of totals."""
import argparse
import csv
import json
import re
from collections import Counter
from pathlib import Path
from statistics import median

SUPPLIES = ("ration_pack", "medkit", "medkit_plus", "orbital_glimmer_tonic")
RECOVERY = ("orion_stasis_stitch", "orion_field_treatment", "orion_nano_repair")
MODES = ("active", "prototype")


def stock(inventory):
    return sum(inventory.get(k, 0) for k in SUPPLIES)


def audit(route, seed, mode, historical):
    rows = route["encounters"]
    assert route["mode"] == mode and not route["assistance"]
    assert len(rows) == len(route["progression"])
    assert [r["enemy"] for r in rows] == [r["enemy"] for r in historical[:len(rows)]]
    assert route["progression"][:10] == historical[:10]
    if mode == "active" and seed == 17:
        assert route["progression"] == historical
    if route["creditsSeen"]:
        assert len(rows) == len(historical) and sum("_mq" in q for q in route["quests"]) == 30
        assert rows[-1]["carried"] == route["inventory"]
    else:
        assert rows[-1]["outcome"] in ("timeout", "Defeat")
    for i, (fight, p) in enumerate(zip(rows, route["progression"])):
        assert fight["inventory"] == p["inventory"] and fight["credits"] == p["credits"]
        assert fight["owned"] == ("nova_link" in p["abilities"].get("nova", [])) == (i >= 9)
        assert fight["seed"] == (seed if fight["owned"] else 17)
        if i < len(rows)-1 or route["creditsSeen"]:
            assert fight["outcome"] == ("Retreat" if fight["enemy"] == "stalker_vine" else "Victory")
        if mode == "prototype":
            assert not fight["skills"].get("nova_link")
        else:
            assert not fight["hits"]
        if fight["owned"]:
            assert set(fight["items"]) <= set(SUPPLIES)
            for k in SUPPLIES:
                assert fight["inventory"].get(k, 0) - fight["items"].get(k, 0) == fight["afterCombat"].get(k, 0)
            triggers = {g["index"]: g for g in fight["recovery"]["triggers"]}
            assert len({(h["trigger"], h["target"]) for h in fight["hits"]}) == len(fight["hits"])
            for h in fight["hits"]:
                g = triggers[h["trigger"]]
                assert not g["terminal"] and h["target"] in {"nova", g["actor"]}
                assert h["amount"] == round(h["raw"] * .8)
    buys = [re.search(r'bought=(\w+) quantity=(\d+) cost=(\d+)', line).groups()
            for line in route["log"] if " bought=" in line]
    assert buys == [("medkit_plus", "6", "978"), ("orbital_glimmer_tonic", "1", "375"),
                    ("medkit_plus", "10", "1630"), ("orbital_glimmer_tonic", "2", "750")][:len(buys)]
    assert len(buys) == (4 if route["creditsSeen"] else 2)
    return [f for f in rows if f["owned"]]


def measure(fights):
    m = Counter()
    for f in fights:
        sk = f["skills"]
        m.update(f["items"])
        m.update(n=1, ms=f["ms"], items=sum(f["items"].values()), ko=int(bool(f["ko"])),
                 down=len(f["ko"]), links=sk.get("nova_link", 0), recovery=sum(sk.get(s, 0) for s in RECOVERY),
                 pulse=sk.get("orion_disruption_pulse", 0), orion=f["turns"].get("orion", 0),
                 construct=sk.get("source_art_construct", 0), reached=int(bool(f["hits"])), hits=len(f["hits"]),
                 direct=sum(min(h["hp"], h["raw"])-min(h["hp"], h["amount"]) for h in f["hits"]),
                 protected=sum(h["amount"] < h["hp"] <= h["raw"] for h in f["hits"]),
                 emptyStart=int(not stock(f["inventory"])))
    return m


def main(folder, historical, output, retry=None):
    control = [r for r in json.loads(historical.read_text()) if r["route"] == "main"]
    data = {}
    for file in sorted(folder.glob("*.json")):
        if not re.fullmatch(r"(active|prototype)-[0-9]+", file.stem):
            continue
        mode, seed = file.stem.split("-")
        key = int(seed), mode
        data[key] = route = json.loads(file.read_text())
        audit(route, *key, control)
    seeds = sorted({s for s, mode in data})
    assert len(seeds) == 16 and len(data) == 32
    if retry:
        diagnostic = json.loads(retry.read_text())
        attempts = diagnostic["encounters"]
        assert diagnostic["creditsSeen"] and not diagnostic["assistance"]
        assert attempts[:20] == data[79, "prototype"]["encounters"]
        for field in ("inventory", "hp", "crew", "enemy", "credits"):
            assert attempts[19][field] == attempts[20][field]
        assert attempts[19]["outcome"] == "Defeat" and attempts[20]["outcome"] == "Victory"
        assert attempts[20]["seed"] == 17 and all(e["seed"] == 79 for e in attempts[21:])
        print("Separate retry, kits used", attempts[20]["items"], "remaining at credits", stock(diagnostic["inventory"]))
    for s in seeds:
        a, b = [data[s, m] for m in MODES]
        assert a["encounters"][:9] == b["encounters"][:9]
        for l, r in zip(a["progression"], b["progression"]):
            for field in ("enemy", "world", "room", "weapons", "armor", "otherGear", "purchases", "abilities"):
                assert l[field] == r[field], (s, field, l["enemy"])
        assert [(x["room"], x["afterEncounters"]) for x in a["rests"][:len(b["rests"])]] == [
            (x["room"], x["afterEncounters"]) for x in b["rests"][:len(a["rests"])]]
    complete = [s for s in seeds if all(data[s, m]["creditsSeen"] for m in MODES)]
    print("Paired seeds", seeds, "both at credits", complete)
    cols = "n items ration_pack medkit medkit_plus orbital_glimmer_tonic ko down recovery orion pulse links construct hits reached protected direct emptyStart ms".split()
    with output.open("w", newline="") as stream:
        w = csv.writer(stream)
        w.writerow(["seed", "mode", "last", "complete", *cols, "credits", "remaining", *("end_"+k for k in SUPPLIES)])
        for (seed, mode), r in sorted(data.items()):
            m = measure(r["encounters"][9:])
            w.writerow([seed, mode, r["encounters"][-1]["enemy"], r["creditsSeen"], *(m[c] for c in cols),
                        r["credits"], stock(r["inventory"]), *(r["inventory"].get(k, 0) for k in SUPPLIES)])
    print("group mode", *cols)
    for label, subset, sl in [("common", seeds, slice(9, 20)), ("completed", complete, slice(9, None)),
                              ("finish", complete, slice(-1, None)), ("original", [17], slice(9, None))]:
        for mode in MODES:
            m = measure(f for s in subset for f in data[s, mode]["encounters"][sl])
            print(label, mode, *(m[k] for k in cols))
    for mode in MODES:
        totals = [stock(data[s, mode]["inventory"]) for s in complete]
        deep = [stock(data[s, mode]["encounters"][19]["inventory"]) for s in seeds]
        print(mode, "at Deep Tear", min(deep), median(deep), max(deep))
        print(mode, "median remaining", median(totals), "empty", totals.count(0),
              "median used", median(measure(data[s, mode]["encounters"][9:])["items"] for s in complete))
    change = [measure(data[s, "prototype"]["encounters"][9:])["items"] -
              measure(data[s, "active"]["encounters"][9:])["items"] for s in complete]
    print("paired item changes", change, "median", median(change))
    print("encounter pairs | items KO fights Orion recovery Pulse Link casts prototype hits")
    for i in range(9, len(control)):
        paired = [s for s in seeds if all(len(data[s, mode]["encounters"]) > i for mode in MODES)]
        a, b = [measure(data[s, m]["encounters"][i] for s in paired) for m in MODES]
        print(control[i]["enemy"], len(paired), *(str(a[k])+"/"+str(b[k]) for k in ("items","ko","recovery","pulse")), a["links"], b["hits"])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for arg in ("folder", "historical", "output"):
        parser.add_argument(arg, type=Path)
    parser.add_argument("--retry", type=Path)
    args = parser.parse_args()
    main(args.folder, args.historical, args.output, args.retry)
