"""Audit the saving experiment against that build's economy.jsonl and emit one CSV row per fight."""
import argparse
import csv
import hashlib
import json
from collections import Counter, defaultdict
from pathlib import Path

WAVE = "nova_blast_wave"
HEALS = {"nova_link", "source_art_construct", "orion_field_treatment", "orion_stasis_stitch", "orion_nano_repair"}
PLANS = {"tactical", "momentum", "respond", "bank", "reserve", "one-basic"}
KEY = ("checkpoint", "start", "room", "build", "seed")
INPUTS = ("startHp", "purchases", "unusedAp", "weapons", "mods", "enemies")


def digest(row):
    return hashlib.sha256(json.dumps(row, sort_keys=True, separators=(",", ":")).encode()).digest()


def measure(row):
    decisions = row["decisions"]
    assert len(decisions) == row["playerActions"]
    for d in decisions:
        if "spent" in d:
            change = d["basic"] + d["combo"] - d["spent"]
        else:
            change = d["basic327"] + len(d["followUps"]) - d["overflow327"] - d["spend327"]
        assert 0 <= d["after"] == d["before"] + change <= 3
        assert not d["skill"] or d["skill"] in d["available"]
    nova = [d for d in decisions if d["actor"] == "nova"]
    ready = [i for i, d in enumerate(nova, 1) if WAVE in d["available"]]
    cast = [i for i, d in enumerate(nova, 1) if d["skill"] == WAVE]
    windup = [d for d in nova if d["preparing"]]
    choices = Counter(d.get("savingChoice") for d in nova)
    charge = Counter(d["charge"] for d in nova)
    assert all(d["before"] >= 2 and WAVE in d["available"] and not d["preparing"]
               for d in nova if d.get("savingChoice") == "hold")
    held = False
    held_responses = 0
    held_interrupts = 0
    for d in nova:
        if d.get("savingChoice") == "hold":
            held = True
        if held and d.get("savingChoice") == "respond":
            held_responses += 1
            held_interrupts += d["interruptions"]
        if d["after"] < 2 or d["skill"] == WAVE:
            held = False
    return dict(
        win=int(row["outcome"] == "victory"), ko=int(row["knockouts"] > 0),
        crew=row["playerActions"], enemies=row["enemyActions"], ms=row["combatMs"],
        damage=row["incomingDamage"], healing=row["healing"], items=row["itemsUsed"],
        heals=sum(d["skill"] in HEALS for d in decisions), links=row["skillsUsed"].get("nova_link", 0),
        preps=row["enemyPreparations"], interrupts=row["enemyInterruptions"],
        nova=len(nova), basics=sum(d["kind"] == "basic" for d in nova),
        firstReady=ready[0] if ready else 0, firstCast=cast[0] if cast else 0, casts=len(cast),
        waveInterrupts=sum(nova[i - 1]["interruptions"] for i in cast),
        firstWindowReady=int(bool(windup) and WAVE in windup[0]["available"]),
        heldInterrupts=held_interrupts, cappedHolds=sum(
            d.get("savingChoice") == "hold" and d["before"] == 3 for d in nova),
        windows=len(windup), ready=sum(WAVE in d["available"] for d in windup),
        short=sum("Momentum" in d["blocked"].get(WAVE, "") for d in windup),
        responses=sum(d["skill"] == WAVE for d in windup),
        holds=choices["hold"], heldResponses=held_responses, builds=choices["build"],
        starts=charge["start"], releases=charge["release"], cancels=charge["cancel"],
        plasmaCancels=sum(d["charge"] == "cancel" and d["skill"] == "nova_plasma_burst" for d in nova),
    )


def audit(path, reference):
    # Each build must reproduce its own archived controls, including the full command trace.
    controls = {}
    with reference.open() as stream:
        for row in map(json.loads, stream):
            if row["policy"] in ("tactical", "momentum"):
                controls[tuple(row[k] for k in KEY) + (row["policy"],)] = digest(row)
    cases = defaultdict(set)
    inputs = {}
    records = []
    with path.open() as stream:
        for row in map(json.loads, stream):
            key = tuple(row[k] for k in KEY)
            policy = row["policy"]
            assert policy not in cases[key], (key, policy)
            cases[key].add(policy)
            start = digest({k: row[k] for k in INPUTS})
            assert inputs.setdefault(key, start) == start, key
            # The original sensitivity runs only recorded tactical and skip-link.
            if policy == "tactical" or (policy == "momentum" and key[1] not in ("hp-only", "after-dock")):
                assert controls[key + (policy,)] == digest(row), (key, policy)
            assert row["outcome"] in ("victory", "defeat") and row["rejectedCommands"] == 0, (key, policy)
            records.append(dict(zip(KEY, key), policy=policy, **measure(row)))
    seeds = {key[-1] for key in cases}
    expected = {k[:-1] for k in controls if k[-1] == "tactical" and k[-2] in seeds
                and k[1] in ("earned", "silence", "hp-only", "after-dock", "charged")}
    assert seeds and len(cases) == 82 * len(seeds) and cases.keys() == expected
    for key, policies in cases.items():
        assert policies == (PLANS | {"finish", "tactical-finish"} if key[1] == "charged" else PLANS), key
    return records, inputs


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("saving", type=Path)
    parser.add_argument("reference", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    records, _ = audit(args.saving, args.reference)
    with args.output.open("w", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=records[0])
        writer.writeheader()
        writer.writerows(records)
