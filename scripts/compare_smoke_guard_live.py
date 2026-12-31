"""Phase 4q. Compare playable Guard with 4o and the frozen 4p prototype."""
import json
import sys
from collections import Counter
from pathlib import Path

from summarize_smoke_guard import BOMB, NOVA, report_campaign


def compare_panel(live, trial, reference, panel):
    counts = Counter()
    prior = reference / f"rolls-{panel}"
    print(panel)
    for mode in ("idle", "upgrade"):
        folder = live / f"{mode}-{panel}"
        expected = trial / folder.name
        report_campaign(folder, prior, mode)
        for prefix in ("passive", "events"):
            names = {p.name for p in prior.glob(f"{prefix}-*.json")}
            assert len(names) == 16 and names == {p.name for p in folder.glob(f"{prefix}-*.json")}
            for name in sorted(names):
                assert (folder / name).read_bytes() == (expected / name).read_bytes(), (folder, name)
                counts["identical campaign files"] += 1

    matched = trial / f"isolated-{panel}"
    for seed in prior.glob("passive-*.json"):
        name = seed.name.replace("passive-", "choices-") + "l"
        actual = iter((live / f"idle-{panel}" / name).read_text().splitlines())
        for line in (matched / name).read_text().splitlines():
            old = json.loads(line)
            plan = old["plan"]
            if plan not in ("normal", "upgrade", "upgrade2"):
                continue
            new = next(actual)
            if plan == "normal":
                # 4p normal retained the active skill, even in lists of blocked commands.
                for decision in old["audit"]["blocked"]:
                    if BOMB in decision["affordable"]:
                        assert decision["actor"] == NOVA
                        decision["affordable"].remove(BOMB)
                        counts["retired from blocked lists"] += 1
                assert json.loads(new) == old, (name, old["enemy"])
            else:
                assert new == line, (name, old["enemy"], plan)
                counts[(plan, old["outcome"])] += 1
            counts[plan] += 1
        assert next(actual, None) is None
    print(dict(counts))


if __name__ == "__main__":
    live, trial, reference = map(Path, sys.argv[1:])
    for panel in ("baseline", "varied"):
        compare_panel(live, trial, reference, panel)
