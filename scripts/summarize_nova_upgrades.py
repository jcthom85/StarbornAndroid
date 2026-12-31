"""Check the matched level-12 ownership experiment and summarize each policy."""
import argparse
import json
from collections import defaultdict
from pathlib import Path

from summarize_momentum_saving import INPUTS, measure

VARIANTS = ("neither", "plasma", "rend", "both")
SKILLS = ("nova_plasma_burst", "nova_rend_round")


def read(path, converted):
    results = {}
    starts = {}
    variants = defaultdict(set)
    for line in path.open():
        row = json.loads(line)
        case = tuple(row[k] for k in ("room", "seed", "build", "policy"))
        variant = row["start"]
        key = (*case, variant)
        assert key not in results and variant in VARIANTS
        variants[case].add(variant)
        inputs = [row[k] for k in INPUTS]
        assert inputs == starts.setdefault(case, inputs), key
        assert row["outcome"] in ("victory", "defeat") and not row["rejectedCommands"], key
        measure(row)
        if converted:
            assert not set(SKILLS).intersection(row["skillsUsed"])
            for decision in row["decisions"]:
                assert set(SKILLS).isdisjoint(decision["available"])
                assert set(SKILLS).isdisjoint(decision["blocked"])
            if variant in ("neither", "rend"):
                assert "Plasma Burst" not in row["passives"]
            if variant in ("neither", "plasma"):
                assert "Rend Round" not in row["passives"]
            assert all(tick <= 120 for tick in row.get("meltdownTicks", []))
        results[key] = row
    assert results and all(owned == set(VARIANTS) for owned in variants.values())
    return results, starts


def summarize(rows):
    metrics = list(map(measure, rows))
    n = len(rows)

    def total(k):
        return sum(m[k] for m in metrics)

    def events(k):
        return sum(r["passives"].get(k, 0) for r in rows)

    return (n, total("win"), total("ko"), total("items"), round(total("ms") / n / 1000, 2),
            round(100 * total("basics") / total("nova"), 1), total("casts"), total("interrupts"),
            *(sum(r["skillsUsed"].get(skill, 0) for r in rows) for skill in SKILLS),
            events("Plasma Burst"), events("Rend Round"),
            sum("Rend Round" in r["passives"] for r in rows))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("active", type=Path)
    parser.add_argument("upgraded", type=Path)
    args = parser.parse_args()
    old, old_starts = read(args.active, False)
    new, new_starts = read(args.upgraded, True)
    assert old_starts == new_starts
    for case in old_starts:
        key = (*case, "neither")
        assert old[key] == {k: v for k, v in new[key].items() if k != "meltdownTicks"}, key
    print("Matched cases and unchanged negative controls", len(old_starts))
    print("policy build ownership fights wins KO items seconds NovaBasic% Wave interrupts PlasmaCasts RendCasts PlasmaProcs RendHits RendFights")
    for policy in ("tactical", "momentum", "one-basic"):
        for label, dataset in (("active", old), ("upgraded", new)):
            for variant in VARIANTS:
                rows = [v for k, v in dataset.items() if k[-2:] == (policy, variant)]
                print(policy, label, variant, *summarize(rows))


if __name__ == "__main__":
    main()
