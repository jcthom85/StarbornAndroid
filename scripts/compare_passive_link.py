#!/usr/bin/env python3
"""Compare the production Link reports to the frozen 4g and 4h prototype runs."""
import json
import sys
from collections import Counter
from itertools import zip_longest
from pathlib import Path
from statistics import median

from summarize_construct import INPUTS
from summarize_link_campaign import measure, stock
from summarize_link_recovery import key, metrics

CAMPAIGNS = Path("playtests/artifacts")
FOCUS = Path("app/build/reports/crew-balance-experiments")
LINK = "nova_link"


def hits(records):
    # The interceptor recorded its private grant index and pre-hit HP too.
    return [{k: v for k, v in hit.items() if k not in ("trigger", "hp")} for hit in records]


def compare(expected, actual, path):
    if expected == actual:
        return
    if isinstance(expected, dict) and isinstance(actual, dict) and expected.keys() == actual.keys():
        for key in expected:
            compare(expected[key], actual[key], f"{path}/{key}")
    elif isinstance(expected, list) and isinstance(actual, list):
        for i, (left, right) in enumerate(zip_longest(expected, actual)):
            compare(left, right, f"{path}/{i}")
    raise ValueError(f"{path}: {str(expected)[:180]} != {str(actual)[:180]}")


def freeze_arrivals(directory):
    directory.mkdir(parents=True, exist_ok=True)
    starts = {}
    with (FOCUS / "link-prototype-327/prototype.jsonl").open() as old:
        for line in old:
            row = json.loads(line)
            if row["start"] not in ("compliance_avatar", "ascended_god"):
                continue
            name = f"{row['build']}-{row['start']}.json"
            data = {"partyMemberHp": row["startHp"], "inventory": row["inventory"]}
            compare(starts.setdefault(name, data), data, name)
    compare(4, len(starts), "arrival count")
    for name, data in starts.items():
        (directory / name).write_text(json.dumps(data, indent=2))


def focused():
    count = protected = 0
    with (FOCUS / "link-prototype-327/prototype.jsonl").open() as old, (
        FOCUS / "link-passive-327/passive.jsonl"
    ).open() as new:
        for i, (left, right) in enumerate(zip_longest(old, new)):
            expected, actual = json.loads(left), json.loads(right)
            expected["reductions"] = hits(expected.pop("prototype"))
            for decision in expected["decisions"]:
                decision["available"] = [s for s in decision["available"] if s != LINK]
                decision["blocked"].pop(LINK, None)
            compare(expected, actual, f"focus/{i}")
            count += 1
            protected += len(actual["reductions"])
    compare(1344, count, "focused fight count")
    print(f"Focused fights matched {count}, hits {protected}")


def campaigns():
    old = CAMPAIGNS / "link-campaign-327"
    new = CAMPAIGNS / "link-passive-327"
    files = sorted(old.glob("panel/prototype-*.json"))
    compare(16, len(files), "panel size")
    for group, runs in [("panel", files), ("retry", [old / "prototype-79-retry-17.json"])]:
        encounters = protected = credits = 0
        for file in runs:
            replacement = new / file.relative_to(old).with_name(file.name.replace("prototype", "passive"))
            expected = json.loads(file.read_text())
            actual = json.loads(replacement.read_text())
            compare("prototype", expected.pop("mode"), file.name)
            compare("passive", actual.pop("mode"), replacement.name)
            for step in expected["progression"]:
                nova = step["abilities"].get("nova", [])
                if LINK in nova:
                    nova.remove(LINK)
            for fight in expected["encounters"]:
                fight["hits"] = hits(fight["hits"])
                protected += len(fight["hits"])
            compare(expected, actual, file.name)
            encounters += len(actual["encounters"])
            credits += int(actual.get("creditsSeen", False))
        print(f"{group} matched {len(runs)}, encounters {encounters}, hits {protected}, credits {credits}")


def costs():
    # Compare only completed pairs here. The campaign audit above includes the loss.
    old = CAMPAIGNS / "link-campaign-327/panel"
    new = CAMPAIGNS / "link-passive-327/panel"
    grants = Counter()
    for mode, directory in (("active", old), ("passive", new)):
        result = Counter()
        ending = []
        for file in new.glob("passive-*.json"):
            seed = file.stem.split("-")[1]
            if not json.loads(file.read_text())["creditsSeen"]:
                continue
            route = json.loads((directory / f"{mode}-{seed}.json").read_text())
            compare(True, route["creditsSeen"], f"{mode}/{seed}")
            ending.append(stock(route["inventory"]))
            # The 4h interceptor attributed each identical hit to its first pending grant.
            prototype = json.loads((old / f"prototype-{seed}.json").read_text())
            for fight, reference in zip(route["encounters"], prototype["encounters"]):
                if not fight["owned"]:
                    continue
                if mode == "passive":
                    fight["hits"] = reference["hits"]  # restore trigger index and pre-hit HP for measure()
                    counts = Counter(hit["trigger"] for hit in fight["hits"])
                    for event in fight["recovery"]["triggers"]:
                        if not event["terminal"] and all(unit["alive"] for unit in event["after"].values()):
                            grants[counts[event["index"]]] += 1
                result.update(measure([fight]))
        compare(15, len(ending), "matched completions")
        print(mode, dict(result), "median stock", median(ending))
    print("Hits per continuing grant, using 4h attribution", dict(grants))


def recovery():
    controls = {}
    with (FOCUS / "recovery-327/recovery.jsonl").open() as stream:
        for row in map(json.loads, stream):
            if row["construct"]["plan"] == "first" and not row["recovery"]["skipLink"]:
                controls[key(row)] = row
    for label, path in [("matched", FOCUS / "link-passive-327/passive.jsonl"),
                        ("live", CAMPAIGNS / "link-passive-327/natural.jsonl")]:
        if label == "live" and not path.exists():
            continue
        totals = {k: Counter() for k in ("primary active", "primary passive", "earned active", "earned passive")}
        with path.open() as stream:
            for row in map(json.loads, stream):
                if row["construct"]["plan"] != "first" or row["start"] == "silence-530":
                    continue
                control = controls[key(row)]
                if label == "matched":
                    for field in INPUTS:
                        compare(control[field], row[field], f"{key(row)}/{field}")
                for mode, fight in (("active", control), ("passive", row)):
                    data = metrics(fight)
                    totals[f"primary {mode}"].update(data)
                    if fight["build"] in ("main", "optional"):
                        totals[f"earned {mode}"].update(data)
        for name, total in totals.items():
            print(label, name, {k: total[k] for k in ("n", "wins", "ko", "items", "medkits", "orion", "pulse")})


if __name__ == "__main__":
    if sys.argv[1:] == ["--freeze-arrivals"]:
        freeze_arrivals(CAMPAIGNS / "link-passive-327/arrivals")
    else:
        campaigns()
        focused()
        costs()
        recovery()
