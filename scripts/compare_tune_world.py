"""Check the opt-in 4r trace against the two unassisted 4q Guard campaigns."""
import json
import re
import sys
from collections import Counter
from pathlib import Path


def compare(panel, baseline):
    summaries = sorted(baseline.glob("passive-*.json"))
    assert len(summaries) == 16
    banners = Counter()
    damage = []
    results = {}
    encounters = 0
    for path in summaries:
        seed = path.stem.split("-")[-1]
        for name in (path.name, f"events-{seed}.json"):
            assert (panel / name).read_bytes() == (baseline / name).read_bytes(), name
        data = json.loads(path.read_text())
        assert data["creditsSeen"] and not data["assistance"]
        assert all("source_art_tune_world" not in step["abilities"].get("nova", []) for step in data["progression"])
        encounters += len(data["encounters"])
        text = (panel / f"ending-{seed}.txt").read_text()
        checkpoints = dict(line.split(" | ", 1) for line in text.splitlines() if " | room=" in line)
        assert len(checkpoints) == 14
        assert "key=0 art=false" in checkpoints["Before reunion"]
        for name in ("Reunion finished", "Focus locked", "Vale down", "Interlude reload",
                     "Silence down", "Focus available", "Wrong phrase", "Correct phrase"):
            assert "key=1 art=false" in checkpoints[name] and "complete=false credits=false" in checkpoints[name]
        assert "pending=[scene_w6_final_note]" in checkpoints["Correct phrase"]
        assert "complete=true credits=false" in checkpoints["Finished scene_w6_final_note"]
        assert "pending=[scene_w6_epilogue_credits]" in checkpoints["Finished scene_w6_final_note"]
        def xp(label):
            return int(re.search(r"xp=(\d+)", checkpoints[label])[1])
        for name in ("Finished scene_w6_final_note", "Finished scene_w6_epilogue_credits",
                     "Diner reload", "Photo replay", "NG+ seed only"):
            assert "key=1 art=true" in checkpoints[name]
            assert xp(name) == xp("Focus available") + 3000
        for name in ("Finished scene_w6_epilogue_credits", "Diner reload", "Photo replay"):
            assert "complete=true credits=true" in checkpoints[name]
        assert "complete=false credits=false" in checkpoints["NG+ seed only"]
        assert "Walk | source_memory_stair_node_scale_02 enemies=[distorted_sentinel]" in text
        for bank in range(4):
            reason = f"Need {3-bank} more Momentum" if bank < 3 else "null"
            assert f"Nova | bank={bank} unavailable={reason} targeting=NONE" in text
        cast = next(line for line in text.splitlines() if line.startswith("Cast |"))
        assert "targets=[distorted_sentinel] bank=0 cooldown=5" in cast
        banners[cast.split("banner=")[1].split(" detail=")[0]] += 1
        assert "momentumSpent=3" in text and "statusId=stun" in text and "isResisted=true" in text
        damage.append(int(re.search(r"amount=(\d+), element=source, critical=true", text)[1]))
        results[seed] = text[text.index("Walk |"):]
    print(panel.name, len(summaries), "credits,", encounters, "matched fights, postgame damage",
          min(damage), max(damage), "final banner", dict(banners))
    return results


if __name__ == "__main__":
    current, previous = map(Path, sys.argv[1:])
    original, varied = [compare(current / name, previous / ("upgrade-" + name)) for name in ("baseline", "varied")]
    print("Identical return walks and casts by seed", sum(value == varied[key] for key, value in original.items()))
