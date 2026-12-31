"""Phase 4p. Keep each panel, defensive decision and carry-forward route separate."""
import json
import sys
from collections import Counter
from pathlib import Path

PLANS = ("normal", "smoke", "guard", "upgrade", "guard2", "upgrade2", "smoke2")
BOMB = "nova_smoke_bomb"
NOVA = "nova"


def metrics(row):
    events = row["audit"]["events"]
    hits = [e for e in events if e[2] == "damage" and e[4] == NOVA]
    blocked = row["audit"]["blocked"]
    return Counter({row["outcome"]: 1, "items": sum(row["items"].values()), "ko": len(row["ko"]),
                    "nova_ko": row["ko"].count(NOVA), "ms": row["ms"],
                    "blocked": len(blocked), "nova_blocked": sum(b["actor"] == NOVA for b in blocked),
                    "nova_damage": sum(e[5] for e in hits), "party_hp": sum(row["endHp"].values()),
                    "nova_hp": row["endHp"].get(NOVA, 0), "commands": len(row["actions"]),
                    "guards": sum(e[2:5] == ["action", NOVA, "Defend"] for e in events),
                    "casts": row["skills"].get(BOMB, 0), "orion_hp": row.get("heals", {}).get("orion", 0)})


def totals(rows):
    stats = Counter()
    for row in rows:
        stats.update(metrics(row))
    return dict(stats)


def first_difference(original, upgraded):
    # Only attribute the first divergence. Ignore log offsets and the added evasion buff itself.
    def events(row):
        return [e[1:] for e in row["audit"]["events"] if not (
            e[2] in ("apply", "expire") and e[3:5] == [NOVA, "buff_evasion"])]
    a, b = events(original), events(upgraded)
    if a == b:
        return None
    for i, (hit, miss) in enumerate(zip(a, b)):
        if hit == miss:
            continue
        assert hit[1:4] == miss[1:4] and hit[1] == "damage" and hit[3] == NOVA, (hit, miss)
        assert hit[5] != "miss" and miss[5] == "miss"
        action = next(e for e in reversed(a[:i]) if e[1] == "action")
        assert action[2] == hit[2]
        end = next((j for j in range(i + 1, len(a)) if a[j][1] == "action"), len(a))
        controls = [e[4] for e in a[i:end] if e[1:3] == ["apply", NOVA] and e[4]]
        return (action[4] or action[3], hit[4], tuple(controls))
    raise AssertionError("Truncated trace")


def third_turn(row):
    # Count attacks in the extra Shielded interval, stopping at replacement or loss.
    if not row["responses"][0]["cast"]:
        return []
    events = row["audit"]["events"]
    after = row["responses"][0]["end"]
    evade_end = next((e[0] for e in events if e[0] >= after and e[2:5] == ["expire", NOVA, "buff_evasion"]), None)
    if evade_end is None:
        return []
    shield_end = next((e[0] for e in events if e[0] >= after and e[2] in ("expire", "apply")
                       and e[3:5] == [NOVA, "shield"]), float("inf"))
    return [e for e in events if evade_end < e[0] < shield_end and e[2] == "damage" and e[4] == NOVA
            and e[3] in row["audit"]["units"] and row["audit"]["units"][e[3]]["side"] == "ENEMY" and not e[7]]


def while_stacked(row):
    """Only direct enemy hits while both effects from the two commands coexist."""
    responses = row["responses"]
    if len(responses) != 2 or not responses[0]["cast"] or not responses[1]["shield"]:
        return []
    events = row["audit"]["events"]
    start = responses[1]["end"]
    stop = next((e[0] for e in events if e[0] >= start and e[2] in ("apply", "expire")
                 and e[3] == NOVA and e[4] in ("shield", "guard")), float("inf"))
    return [e for e in events if start <= e[0] < stop and e[2] == "damage" and e[4] == NOVA and not e[7]
            and row["audit"]["units"].get(e[3], {}).get("side") == "ENEMY"]


def report_isolated(folder, reference):
    grouped = []
    assert len(list(reference.glob("passive-*.json"))) == 16
    n = 0
    for file in sorted(reference.glob("passive-*.json")):
        seed = int(file.stem.split("-")[-1])
        for name in (file.name, f"events-{seed}.json"):
            assert (folder / name).read_bytes() == (reference / name).read_bytes()
        data = json.loads(file.read_text())
        audits = json.loads((reference / f"events-{seed}.json").read_text())
        pending = {f["enemy"]: (f, a) for f, a, r in zip(data["encounters"], audits, data["progression"])
                   if f["outcome"] != "Retreat" and BOMB in r["abilities"].get(NOVA, [])}
        lines = iter(map(json.loads, (folder / f"choices-{seed}.jsonl").read_text().splitlines()))
        idle = folder.with_name(folder.name.replace("isolated-", "idle-"))
        second = iter(map(json.loads, (idle / f"choices-{seed}.jsonl").read_text().splitlines()))
        for normal in lines:
            assert normal["plan"] == "normal"
            fight, audit = pending.pop(normal["enemy"])
            assert normal["audit"] == audit
            assert all(normal[k] == v for k, v in fight.items() if not k.startswith("carried"))
            n += 1
            stacked = next(second)
            assert stacked["enemy"] == normal["enemy"] and stacked["plan"] == "smoke2"
            if not normal["first"]:
                assert not stacked["first"] and stacked["audit"] == audit
                continue
            group = {"normal": normal}
            cut = normal["first"]["at"]
            for plan in PLANS[1:]:
                row = stacked if plan == "smoke2" else next(lines)
                assert row["plan"] == plan and row["first"] == normal["first"]
                assert all(row[k] == normal[k] for k in ("hp", "inventory", "credits", "crew", "seed", "enemy"))
                assert [e for e in row["audit"]["events"] if e[0] < cut] == [e for e in audit["events"] if e[0] < cut]
                assert row["responses"][0]["at"] == cut
                assert row["responses"][0]["cast"] == (plan.startswith("smoke") and not row["first"]["silenced"])
                group[plan] = row
            grouped.append((seed, group))
        assert not pending and next(second, None) is None
    assert all(g[plan]["outcome"] in ("Victory", "Defeat") for _, g in grouped for plan in PLANS)
    print("Matched arrivals", n, "decisions", len(grouped), "isolated fights", 2 * n + 5 * len(grouped))
    print("Triggers (warnings, hurt, silenced)", Counter((bool(g["normal"]["first"]["warnings"]),
          g["normal"]["first"]["wounded"],g["normal"]["first"]["silenced"]) for _,g in grouped))
    for plan in PLANS:
        rows = [g[plan] for _, g in grouped]
        print(plan, totals(rows), "losses", [(s,g[plan]["enemy"]) for s,g in grouped if g[plan]["outcome"]!="Victory"])
    for suffix in ("", "2"):
        hits = []
        for seed, g in grouped:
            before, after = g["guard" + suffix], g["upgrade" + suffix]
            diff = first_difference(before, after)
            if diff:
                hits.append((seed, before["enemy"], *diff))
        print("Added evasion", suffix or "1", len(hits), "first damage avoided", sum(h[3] for h in hits),
              "first controls", [h for h in hits if h[4]], "skills", Counter(h[2] for h in hits))
    pairs = [g["smoke2"]["responses"] for _,g in grouped]
    print("Second commands after Smoke plan", sum(len(pair) == 2 for pair in pairs),
          "stacked shield and guard", sum(len(pair)==2 and pair[1]["shield"]>0 and pair[1]["guard"]>0 for pair in pairs))
    overlap = [while_stacked(g["smoke2"]) for _,g in grouped]
    print("Shield and guard overlap, fights taking damage", sum(any(e[5] for e in hits) for hits in overlap),
          "hits", sum(e[5] > 0 for hits in overlap for e in hits))
    tail = [third_turn(g["smoke"]) for _, g in grouped]
    print("Third turn", sum(any(e[5] for e in hits) for hits in tail), "fights with damage",
          sum(e[5] > 0 for hits in tail for e in hits), "hits", sum(e[5] for hits in tail for e in hits), "damage taken")
    for left, right in [("smoke","upgrade"),("guard","upgrade"),("normal","upgrade"),("upgrade","upgrade2"),("smoke2","upgrade2")]:
        changes = Counter()
        items = Counter()
        for _,g in grouped:
            d = metrics(g[right])["items"] - metrics(g[left])["items"]
            changes["same" if not d else "more" if d > 0 else "fewer"] += 1
            items[g[left]["enemy"]] += d
        print(right,"vs", left, "items", dict(changes), {k:v for k,v in items.items() if v})
    for enemy in ("silent_shore_wraith", "compliance_avatar", "ascended_god"):
        print(enemy)
        for plan in PLANS:
            rows = [g[plan] for _,g in grouped if g[plan]["enemy"] == enemy]
            stats = totals(rows)
            if enemy == "silent_shore_wraith":
                events = [e for row in rows for e in row["audit"]["events"]]
                choices = [next(e for e in row["audit"]["events"] if e[0] == row["first"]["at"]) for row in rows]
                print("Shore", Counter(e[5] or e[4] for e in choices),
                      "Tides", sum(e[2] == "action" and e[5] == "source_tide" for e in events),
                      "interrupts", sum(e[2] == "skip" and e[4].startswith("Silence tide gathering interrupted") for e in events))
            print(plan, {k:stats.get(k,0) for k in ("Victory","items","ko","nova_ko","blocked","nova_blocked","ms")})


def report_campaign(folder, reference, plan):
    seeds = sorted(int(p.stem.split("-")[-1]) for p in reference.glob("passive-*.json"))
    assert len(seeds) == 16
    rows, failures = [], []
    dropped = 0
    removed_under_silence = 0
    all_guards = 0
    completed = 0
    for seed in seeds:
        report = json.loads((folder / f"passive-{seed}.json").read_text())
        prior = json.loads((reference / f"passive-{seed}.json").read_text())
        events = json.loads((folder / f"events-{seed}.json").read_text())
        assert not report["assistance"] and len(report["encounters"]) == len(events) == len(report["progression"])
        if report["creditsSeen"]:
            completed += 1
        else:
            failures.append((seed, report["encounters"][-1]["enemy"]))
        for fight, audit, checkpoint in zip(report["encounters"],events,report["progression"]):
            assert fight["enemy"] == audit["enemy"] == checkpoint["enemy"]
            assert audit["outcome"] == fight["outcome"]
            rows.append(dict(fight, audit=audit))
            nova = checkpoint["abilities"].get(NOVA, [])
            owned = checkpoint["levels"].get(NOVA, 0) >= 4
            if plan in ("idle", "upgrade"):
                assert BOMB not in nova
                dropped += int(owned)
            else:
                assert (BOMB in nova) == owned
            if plan in ("guard","upgrade","smoke") and fight.get("first"):
                assert len(fight["responses"]) == 1
                assert fight["responses"][0]["cast"] == (plan == "smoke" and not fight["first"]["silenced"])
                all_guards += 1
        if plan == "idle":
            # Remove only the standalone command in the reference drawer. Compare all other fields.
            for checkpoint in prior["progression"]:
                skills = checkpoint["abilities"].get(NOVA, [])
                if BOMB in skills:
                    skills.remove(BOMB)
            assert report == prior, (folder,seed,[k for k in report if report[k] != prior[k]])
            name = f"events-{seed}.json"
            old_events = json.loads((reference / name).read_text())
            for fight in old_events:
                for choice in fight["blocked"]:
                    if BOMB in choice["affordable"]:
                        assert choice["actor"] == NOVA
                        choice["affordable"].remove(BOMB)
                        removed_under_silence += 1
            assert events == old_events, (folder, seed)
    result = totals(rows)
    result.pop("orion_hp", None)  # No pre-Link heal ledger on the historical full route.
    assert not result.get("timeout")
    if plan in ("guard","upgrade","smoke"):
        assert result["guards"] + result["casts"] == all_guards
    print("Campaign",plan,"encounters",len(rows),"credits",completed,"losses",failures,"drawer drops",dropped,"removed under Silence",removed_under_silence,result)
    for boss in ("titan_walker_boss","compliance_avatar","silent_shore_wraith","ascended_god"):
        subset = [r for r in rows if r["enemy"] == boss]
        stats = totals(subset)
        print(boss, len(subset), {k:stats.get(k,0) for k in ("items","ko","blocked","nova_blocked","casts","guards")})


if __name__ == "__main__":
    root, prior = map(Path, sys.argv[1:])
    for panel in ("baseline","varied"):
        print(panel)
        report_isolated(root / ("isolated-" + panel), prior / ("rolls-" + panel))
        for plan in ("normal","idle","smoke","guard","upgrade"):
            folder = root / (("isolated" if plan == "normal" else plan) + "-" + panel)
            report_campaign(folder, prior / ("rolls-" + panel), plan)
