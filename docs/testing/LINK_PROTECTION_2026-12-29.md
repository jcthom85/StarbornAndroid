# Hold the Stars | Would Link protect the pair in time?

December 29, 2026 · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Recovery baseline](LINK_RECOVERY_2026-12-29.md) · [Option B](../design/COMBAT_ECONOMY_AND_SOURCE_ARTS_OVERHAUL.md)

**Recommendation for discussion.** Keep the Opening trigger. Brief protection reached four times as many earned fights as immediate Stability restoration. It rarely overlapped Guard or Cover. It also expired unused on most follow-ups and missed most of the hits that prompted a Medkit+ in main Silence. Keep active Link until we agree what a satisfying contribution looks like and how much recovery the crew can afford.

## What we measured

The [test observer](../../app/src/test/java/com/example/starborn/domain/playtest/LinkProtectionTrace.kt) logs live defenses, crew HP, turns, incoming damage, healing and item targets. The [analysis](../../scripts/summarize_link_protection.py) overlays a hypothetical window on the unchanged [recovery comparison](LINK_RECOVERY_2026-12-29.md). Both sides retain the same commands. One can choose active Link, the other skips it. No damage reduction, new status, cue, change to AI or gameplay adjustment was applied.

- Start after a living teammate consumes Nova’s Opening and both are alive. Exclude fight-ending actions. One action counts once even if it consumes several marks.
- Watch Nova and the teammate independently until each takes a positive direct enemy hit, acts, loses a turn, falls or combat ends. Exclude status damage, reflection and misses. A second Opening cannot stack a second pending hit on Nova. A hit can consume only one window. A later trigger can reopen a spent window.
- A **catch** means a hit occurred in time. A single trigger can catch hits on both partners. No amount of damage prevented is assumed. Shield source comes from live state before the enemy hit because the log omits some party shields. Track Guard separately and check its actual damage reduction.
- Pair all 336 starts over four plans and both Link choices. The headline plan casts one-pip Construct at the first affordable damaging warning, at most once. The 320 primary starts include 64 earned campaign arrivals and 256 controls. Report the 16 Zeke 530 HP repeats separately. These are independent seeded fights, with inventory reset at each start.

## First-warning results

| Group | Follow-ups before fight end | Triggers catching a hit | Fights reached | Hits on Nova / partner | Hits with Guard / Cover |
|---|---:|---:|---:|---:|---:|
| All 320, Link available | 1,931 | 209 | 153 | 74 / 150 | 3 / 2 |
| All 320, Link skipped | 2,053 | 201 | 145 | 73 / 146 | 2 / 5 |
| Earned 64, available | 346 | 34 | 28 | 9 / 27 | 2 / 1 |
| Earned 64, skipped | 355 | 39 | 28 | 15 / 27 | 2 / 1 |

**The benefit extends to Nova.** In the skipped-Link primary comparison, 201 of 2,053 triggers (9.8%) caught 219 of 1,763 direct hits. Eighteen triggers reached both partners. Of the 219 hits, 210 had no Guard, Cover, other Shield or logged Brace reduction. The earlier 15 Stability proposal found room on 29 triggers in 15 fights. These are opportunities under two different tests. Neither count estimates damage saved.

**On earned arrivals**, a hit landed in time in 28/64 fights versus 7/64 with room for Stability. Nova was hit 15 times in the window, compared with zero opportunities to restore her Stability. Of 42 hits, 38 had none of the observed defenses, two had Guard, one had Cover and one had another Shield. Overlap with Construct and Zeke looks limited. Triggering a conspicuous effect on every follow-up would still risk repeated feedback with little visible payoff.

| Link skipped | Triggers catching a hit / follow-ups | Fights reached | Hits caught / direct hits | Item uses following a caught threshold crossing / uses |
|---|---:|---:|---:|---:|
| Main Deep Tear | 10/90 | 8/16 | 10/33 | 3/10 |
| Optional Deep Tear | 8/67 | 8/16 | 8/27 | 1/2 |
| Main Silence | 16/121 | 8/16 | 19/119 | 5/21 |
| Optional Silence | 5/77 | 4/16 | 5/37 | 0/5 |
| Wounded Deep Tear, 1 HP | 27/211 | 22/64 | 27/546 | 26/476 |
| Deep Tear, 170 HP | 47/365 | 33/64 | 47/306 | 41/220 |
| Post-dock | 31/339 | 27/64 | 31/108 | 8/23 |
| Isolated Silence | 57/783 | 35/64 | 72/587 | 20/153 |
| Separate main Silence, Zeke at 530 HP | 16/121 | 8/16 | 19/119 | 5/22 |

The last column associates each item with the last hit that moved its chosen target below 40% HP. It counts item decisions. Repeated uses during one low-HP spell can share a hit. An earlier reduction might also change a later decision. The column cannot tell us which items a passive would actually save.

## Main Silence and Orion

The earlier 16 earned main Silence fights still cost 3 Medkit+ with Link and 21 without. Both sides won all 16. Of those 21 uses, only five followed a threshold crossing inside the window. Each of those five had the same HP immediately after the hit and at the item decision. The last column is the minimum HP needed to reach 40% for that target with everything else held fixed.

| Seed | Follow-up by | Hit on | Attack | HP lost | HP needed |
|---|---|---|---|---:|---:|
| 3 | Orion | Nova | Fractured Command | 122 | 12 |
| 29 | Zeke | Nova | Great Silence | 275 | 76 |
| 97 | GH0ST | GH0ST | Great Silence | 273 | 126 |
| 113 | Orion | Orion | Great Silence | 265 | 71 |
| 151 | Orion | Orion | Erase the Memory | 92 | 67 |

Seed 113 had another ally below 40% at the same decision. Seed 151 already had Zeke’s Cover. Seed 3 is the clearest case where a modest reduction could change the immediate choice. Scaling the passive to rescue the largest deficits would give it a much bigger defensive role than these observations justify.

**Orion rarely had a free choice once an ally was in danger.** Count his real decisions while the selected item target remained below the relevant threshold, up to and including the item choice. Reset after recovery above the threshold or a previous item on that target. Require a living target and legal Field Patch or Field Treatment. Count one opportunity per item even if he could act several times.

- Below the 40% item threshold, Orion had no turn in 18 of 21 cases. In two he was choosing the item himself with both direct heals on cooldown. In one he used Field Patch on GH0ST, who still needed a kit. There was no unused legal direct heal in this urgent window.
- Starting earlier, below the 65% healing threshold, Orion had a legal direct heal in six cases. He treated the eventual item target in four. In the other two he treated other wounded allies. This does not establish that retargeting would have been better.
- Across all 64 earned fights without Link, Orion had a legal direct heal during just one of 38 urgent item decisions. The same measure was 28 of 910 across all 320 starts. He used it on the target in each case. A stronger heal would still require a turn and an available skill.

## Sensitivity and limits

| Skipped-Link plan | Primary triggers catching a hit | Earned fights reached | Main Silence item uses following a caught crossing |
|---|---:|---:|---:|
| Usual without Construct | 220/2,112 | 24/64 | 2/24 |
| First warning | 201/2,053 | 28/64 | 5/21 |
| Save without Construct | 179/1,798 | 22/64 | 4/12 |
| Save with Construct | 172/1,672 | 22/64 | 0/14 |

The timing problem persists across plans. The routes were earned with current gameplay. A continuous campaign without active Link, altered decisions after mitigation, player comprehension and mobile pacing remain untested.

**Next decision with Jason.** Decide whether Link should be occasional, automatic damage prevention and what supply cost is acceptable. If that role appeals, compare one modest, non-stacking first-hit reduction in a test-only prototype against both controls before converting Link. Keep Guard, Cover and Orion distinct. Look for fewer urgent item decisions, manageable Orion workload and no new stalls. No magnitude, prototype or conversion is approved.

## Reproduction and checks

Use the frozen post-dock input and the recovery report. Keep the original five-minute assertion. The runner writes all rows before checking the limit.

```sh
export CREW_BALANCE_DOCK_FIXTURE="$PWD/app/build/reports/crew-balance-experiments/pre-b-327-v2/after-dock.json"
export CREW_BALANCE_REPORT=link-protection-327 CREW_BALANCE_LINK_PROTECTION=1
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.compareRecoveryWithAndWithoutLink' \
  --tests '*LegalRouteCampaignRunnerTest.earnedRoutesTraceUnlocksAndEquipmentBeforeCombat' \
  --tests '*SkillEconomyTest' --tests '*CrewOpeningInteractionTest' \
  --tests '*CrewTalentCombatTest' --tests '*OpeningCombatRuntimeTest'
reports=app/build/reports/crew-balance-experiments
python3 scripts/summarize_link_protection.py "$reports/recovery-327/recovery.jsonl" \
  "$reports/link-protection-327/recovery.jsonl" results.csv > results.txt
```

Two final traces were byte-identical. All 2,688 records matched the recovery baseline after removing the new observations. The audit reconciled incoming damage, healing, turn order, HP at each decision, final HP and item counts. No commands were rejected. Earned progression matched the previous trace. No production changes or device tests.

The repeat passed 58/59 host checks. The unchanged recovery assertion still flags three skipped-Link isolated Silence timeouts, protection 41 with saving and Construct, protection 113 with saving alone and unspent 79 with usual play. The [extended recovery diagnostics](LINK_RECOVERY_2026-12-29.md) remain applicable. On one run the separate World 4 Titan Walker test also failed to select Orion within 20 seconds. It passed three isolated reruns of the 23-test runtime suite and the full repeat. Its intermittent cause remains open.

The local archive at `playtests/artifacts/link-protection-327/comparison.tar.gz` contains the new trace, sources, seed-level results, item details, logs and checks. Keep the earlier recovery archive as the paired control.
