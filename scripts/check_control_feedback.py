"""Phase 4l. Preserve all 4k data, including the failed first attempt and per-target events."""
import json
import sys
from collections import Counter
from itertools import zip_longest
from pathlib import Path

from summarize_control_reliability import compare


def check(panel, previous, stasis):
    compare(panel, stasis)
    totals = Counter()
    by_skill = Counter()
    for path in sorted(previous.glob("*.jsonl")):
        reference = previous / f"stasis-reference-{path.stem}.json"
        assert json.loads((panel / reference.name).read_text()) == json.loads(reference.read_text())
        with (panel / path.name).open() as new, path.open() as old:
            for i, (a, b) in enumerate(zip_longest(new, old)):
                assert a and b, (path, i)
                row = json.loads(a)
                for entry in row["control"]:
                    warning = entry.pop("protection")
                    drawer = entry.pop("drawerProtection")
                    protected = entry["grace"] > 0
                    assert bool(warning) == protected, (path, i, entry)
                    if protected:
                        effects = " & ".join(status.title() for status in entry["requested"])
                        assert warning == f"Recovering · {effects} blocked"
                        assert drawer.endswith(f"· {effects} blocked") and not entry["applied"], (path, i, entry)
                        if entry["hint"]:
                            totals["protected with tactical hint"] += 1
                        by_skill[entry["skill"]] += 1
                        totals["kills" if entry["dead"] else "survivors"] += 1
                        if row["plan"] == "normal" and row["enemy"] != "hk_droid" and not entry["dead"]:
                            totals["ordinary protected survivors"] += 1
                    totals["contacts"] += 1
                assert row == json.loads(b), (path, i)
                totals["fights"] += 1
    assert totals["fights"] == 1096 and totals["contacts"] == 7800
    print("All original Phase 4k fields match", dict(totals))
    print("Protected contacts including lethal hits", dict(by_skill))


if __name__ == "__main__":
    check(*map(Path, sys.argv[1:]))
