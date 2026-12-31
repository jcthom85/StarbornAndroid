# Deep Tear, Silence and Rend Round · December 29, 2026

**Review before Source Arts.** Keep the current economy, healing, enemies and both Attack upgrades intact. The strongest finding is how much active Link covers for the crew. A player who uses an item and heals after losing a teammate can still recover. Building Momentum when Nova is already alone rarely saves the fight. Rend’s bonus increased damage on individual hits and rarely changed fight length.

Jason approved a focused test only. No gameplay, asset, UI or save changes. The directed playthrough remains at Hank. [Return to the roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md).

## What we compared

The [upgrade pass](NOVA_WEAPON_UPGRADES_2026-12-29.md) is the immediate control. Earlier comparisons are the [economy alone](COMBAT_ECONOMY_PASS_2026-12-29.md) and [Build 327](COMBAT_ECONOMY_BASELINE_2026-12-29.md). All 960 overlapping upgrade traces matched on their original fields, including every decision. The full sample contains 2,864 fights on 400 starts. All commands were accepted and the personal Momentum accounting reconciled. Three isolated cases exceeded the unchanged 300-second limit.

| Momentum-aware, 64 fights each | Wins | Fights with KO | Items | Mean simulated seconds |
|---|---:|---:|---:|---:|
| Wounded Deep Tear, Build 327 | 59 | 25 | 169 | 62.02 |
| Economy alone | 56 | 25 | 264 | 72.48 |
| With upgrades, reproduced | 55 | 27 | 303 | 80.76 |
| Isolated Silence, Build 327 | 64 | 3 | 43 | 85.58 |
| Economy alone | 64 | 12 | 93 | 98.10 |
| With upgrades, reproduced | 64 | 1 | 72 | 118.09 |

These stress cases restore four builds across 16 seeds. The wounded Ring starts level-9 Nova at 1 HP. The isolated Silence starts her at level 10 without Rend. Separately, the legal main and optional routes reached credits without assistance. Copies captured at the fights were replayed over 16 seeds each, retaining the route’s HP, inventory, purchases and equipment. Main and optional Nova entered Deep Tear at levels 10 and 11 with 329 and 430 HP. Both entered Silence at level 12 with 430 and 301 HP. The two routes are different starts. The 32 replays per encounter do not represent 32 independent campaigns.

## Deep Tear

On protection seed 179, the losing script opened with Link. On Nova’s third turn the conductor was both Broken and marked. The one-Basic plan passed up that Opening because the target was Broken. Nova alternated Tether and Kick and the crew lost in 110.85 seconds after seven rations.

In the paired win, Nova used Link, two Basics and Blast Wave against both enemies. The second Basic crossed two pips, triggering Plasma. The crew won in 68.05 seconds without an item. A plan that avoided building against Broken targets also won this seed in 75.30 seconds, using three items and **no Blast Wave**. The seed shows a way out, with several decisions and subsequent rolls changing together.

| Plan | Wounded wins / 64 | Wounded items | Waves cast against a group¹ | Route wins / 32 | Route items | Route seconds |
|---|---:|---:|---:|---:|---:|---:|
| Momentum-aware | 55 | 303 | 17 | 32 | 10 | 42.77 |
| Build only while multiple foes remain | 56 | 291 | 27 | 32 | 8 | 40.67 |
| Also build against Broken targets | 56 | 315 | 38 | 32 | 8 | 39.75 |
| Build even against a lone foe, respecting Break | 56 | 286 | 27 | 32 | 8 | 42.20 |

¹ Counts casts with at least two foes alive at selection on the wounded start. Recovery and live windups take priority. The group plans build when Wave is off cooldown and spend when available. The comparison includes prioritizing a ready Wave during enemy windups. The separate windup-only control won 55/64 using 301 items.

Allowing builds into Break was faster in 19 of 32 route pairs, slower in four and tied in nine. On the wounded start the same plan saved one loss but cost 12 more items overall. Changing only Nova’s starting HP to 170 moved the Momentum-aware result to 63/64 with 124 items. From the frozen post-dock save it was 64/64 with 16. **Do not tune enemy HP around the 1 HP start.**

## Silence and recovery

| Isolated plan, 64 each | Wins by 300s | Timeouts | Fights with KO | Items |
|---|---:|---:|---:|---:|
| Strongest offense against lowest HP | 36 | 1 | 57 | 0 |
| Same offense, Nova builds to two when alone | 37 | 0 | 57 | 0 |
| Same offense, enable existing recovery after first KO | 63 | 0 | 57 | 89 |
| Same offense, allow recovery throughout | 64 | 0 | 7 | 112 |
| Recovery throughout, skip Link | 62 | 1 | 21 | 255 |
| Momentum-aware | 64 | 0 | 1 | 72 |
| Momentum-aware, skip Link | 62 | 1 | 11 | 141 |
| One-Basic saving plan | 64 | 0 | 2 | 70 |

Recovery uses current Link, Orion, carried items and Cover priorities. The delayed policy repeated every decision up to the first KO, then protected surviving allies. No revival was added. Offense-only scripts choose no healing commands or items. Equipment can still provide incidental healing.

On precision seed 101, after Gh0st fell, Orion used an item at 24.60 seconds and Nova cast Link at 27.35. The crew won at 152.85 with two items. Starting recovery earlier won at 90.55 with no KO. Waiting until Nova was alone and then building to two still ended in defeat at 117.75, despite four Plasma triggers and two Waves.

### Cost of skipping Link

The test driver declined Link while retaining the complete kit and all existing rules. This measures dependence on its active heal. Neither the proposed passive nor Construct protection was simulated.

| Momentum-aware | Wins with → without | Items | Orion healing casts² |
|---|---:|---:|---:|
| Wounded Deep Tear / 64 | 55 → 53 | 303 → 462 | 126 → 144 |
| Earned Deep Tear / 32 | 32 → 32 | 10 → 18 | 24 → 32 |
| Isolated Silence / 64 | 64 → 62 | 72 → 141 | 111 → 196 |
| Earned Silence / 32 | 32 → 32 | 11 → 29 | 9 → 40 |

² Field Patch and Field Treatment actions that logged healing. The scripts do not deliberately replace Link with Construct. On main-route Silence alone, items rose from six to 24. The optional route used five either way. Survival alone would have missed the pressure on the main route.

### Three timeouts remain open

The full test failed its original five-minute condition. Separate longer replays reproduced every decision through the limit. None was a frozen simulation. All three came from the isolated Silence fixture.

| Build and seed | Script | At 300 seconds | Extended outcome |
|---|---|---|---|
| Precision 101 | Offense only, historical failure | 98 commands, Nova alone | Defeat at 319.10s |
| Break 53 | Offense plus recovery, Link skipped | 110 commands, Nova and Orion alive | Victory at 381.25s |
| Unspent 79 | Momentum-aware, Link skipped | 68 commands, Zeke alone | Defeat at 354.15s |

The latter two were additional stress tests introduced here. Keep the 300-second check. Track the point where the crew loses its ability to recover, plus actual items and elapsed time, through any future recovery comparison.

## Rend Round

The main route earned Rend for Silence. The optional route carried it into six fights. Replaying those seven starts on 16 seeds gives 112 comparisons per plan. In each sensitivity pair the test removed just the Rend unlock on a temporary copy. The targeting logic continued to recognize Broken and Staggered enemies. Decisions matched through selection of the first boosted hit.

| Strategy | Wins | Rend hits / fights with Rend damage | Items | Mean seconds |
|---|---:|---:|---:|---:|
| Momentum-aware, Rend withheld | 112 | 0 / 0 | 20 | 31.36 |
| Momentum-aware, Rend owned | 112 | 36 / 34 | 20 | 31.23 |
| Basic on vulnerability below two pips, Rend withheld | 112 | 0 / 0 | 16 | 30.58 |
| Same targeting, Rend owned | 112 | 191 / 96 | 14 | 30.50 |
| Basic on vulnerability at any bank, Rend owned | 112 | 242 / 102 | 18 | 30.83 |

On the 96 paired first hits from the below-two plan, logged damage rose from 10,150 to 11,675 in total, a median gain of 13 per first hit. The bonus changed elapsed time in 20 of 112 fights, 13 faster and seven slower. The same targeting without the bonus captured most of the improvement. These are logged damage amounts and include potential overkill. In the 32 earned Silence fights, deliberate building increased Rend use from 17 fights to all 32.

Keep the 15% trial. The Attack label previews Momentum and potential Opening gains. Character details and the activation banner explain Rend, but the command does not identify an eligible target before the hit. That is a visibility question for a player test. No human or physical-device observation was made here.

## Review and repeat

**Proposed next decision for Jason.** Retain the two upgrades and current costs. Agree on a recovery comparison before changing Link. Preserve an unchanged control, then compare prevention and Orion’s recovery on the same earned and wounded starts. Judge items, late KOs and duration alongside wins. Decide on implementation separately. No Source Arts work has started.

The [runner](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt) captures both routes. The [experiment](../../app/src/test/java/com/example/starborn/domain/playtest/CrewBalanceExperiment.kt) and [observations](../../app/src/test/java/com/example/starborn/domain/playtest/FocusedCombat.kt) are test-only. The full run passed 37/38 tests, with the timeout assertion above. A separate two-seed regression run passed 192/192. All 358 focused, 740 economy, 992 saving and 384 level-12 rows for seeds 17 and 179 matched their respective controls. The 69 recorded route entries matched the prior progression report byte for byte.

Local archive `playtests/artifacts/deep-silence-327/comparison.tar.gz` contains the reports, diagnostic traces, scripts and test sources. SHA-256 is `c4a8edb6793eaf28322af603b7bb88a9727f9c1d7cc6b794a2d5d831058ee1f8`. Restore the archived upgrade control and frozen dock fixture if needed. Use a fresh output name. Run the audit after the bounded test writes its rows even when the timeout assertion fails.

```sh
reports=app/build/reports/crew-balance-experiments
export CREW_BALANCE_REPORT=deep-silence-review
export CREW_BALANCE_DOCK_FIXTURE="$PWD/$reports/pre-b-327-v2/after-dock.json"
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.compareDeepTearAndSilence'
python3 scripts/summarize_deep_silence.py "$reports/$CREW_BALANCE_REPORT/focus.jsonl" \
  "$reports/upgrades-327-match" "$reports/$CREW_BALANCE_REPORT/summary.csv"
```
