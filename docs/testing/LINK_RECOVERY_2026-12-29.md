# Hold the Stars | Recovery before converting Link

December 29, 2026 · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Construct control](CONSTRUCT_PROTECTION_2026-12-29.md) · [Option B](../design/COMBAT_ECONOMY_AND_SOURCE_ARTS_OVERHAUL.md)

**Recommendation for discussion.** Keep active Link in the game while we reconsider the reward. The proposed trigger reliably recognizes teamwork. In the closest comparison, 98.6% of qualifying actions before the fight ended found both recipients at full Stability. Increasing the amount above 15 would still miss those actions. Losing the group heal also has a cost that wins alone conceal.

## What changed in the experiment

Only the test driver changed. One side can choose active Link as usual. The other declines it even when legal. Both can use the same Orion skills, carried supplies, Cover and one-pip Construct. All other decisions follow the same rules. A skipped cast frees Nova’s action and changes subsequent choices, incoming damage and timing. No passive was applied. Construct, Link, Orion, enemies, the economy and saves are unchanged.

We paired 336 starts across four plans for 2,688 fights. The primary 320 comprise 64 earned campaign arrivals and four 64-fight stress or control groups. The extra 16 repeat main Silence with Zeke at 530 HP. The two earned routes each contribute 16 seeds at each of two encounters. Each replay starts with its original inventory. A route total sums separate fights and cannot establish how many supplies a player would have left at the end of a campaign.

## First affordable damaging warning

Nova can spend one pip on Construct once at the first eligible warning. Otherwise the crew uses the established Break strategy in Deep Tear and Momentum strategy in Silence. Each cell gives **Link available → Link skipped**. A KO fight has at least one crew knockout. Orion recovery counts Field Patch, Field Treatment and Nano Repair casts. Time includes defeats.

| Start | Wins | KO fights | Items | Orion recovery | Mean seconds |
|---|---:|---:|---:|---:|---:|
| Main Deep Tear, 16 | 16 → 16 | 0 → 0 | 6 → 10 | 8 → 15 | 47.07 → 46.77 |
| Optional Deep Tear, 16 | 16 → 16 | 0 → 0 | 1 → 2 | 8 → 8 | 33.33 → 33.35 |
| Main Silence, 16 | 16 → 16 | 0 → 0 | 3 → 21 | 13 → 47 | 75.25 → 79.10 |
| Optional Silence, 16 | 16 → 16 | 0 → 0 | 4 → 5 | 4 → 5 | 50.50 → 48.98 |
| **Earned subtotal, 64** | **64 → 64** | **0 → 0** | **14 → 38** | **33 → 75** | **51.54 → 52.05** |
| Deep Tear, Nova at 1 HP, 64 | 56 → 52 | 28 → 36 | 296 → 476 | 141 → 180 | 80.03 → 86.04 |
| Deep Tear, Nova at 170 HP, 64 | 63 → 61 | 11 → 17 | 119 → 220 | 109 → 194 | 67.85 → 67.74 |
| Deep Tear after dock, 64 | 64 → 64 | 0 → 0 | 18 → 23 | 34 → 37 | 41.69 → 41.43 |
| Isolated Silence, 64 | 64 → 64 | 5 → 15 | 67 → 153 | 128 → 256 | 121.29 → 126.08 |
| **Primary total, 320** | **311 → 305** | **44 → 68** | **514 → 910** | **445 → 742** | **72.48 → 74.67** |
| Separate main Silence, Zeke at 530 HP, 16 | 16 → 16 | 0 → 0 | 4 → 22 | 12 → 47 | 74.61 → 78.96 |

**Main Silence carries most of the earned cost.** Across the 64 earned fights, every item used was a Medkit+. In main Silence 3 of 16 fights used one with Link. Without it 13 of 16 used at least one, up to four. This accounts for 18 of the 24 additional kits. The old Zeke HP control shows the same increase. Orion spent 13 of 128 turns on recovery with Link and 47 of 136 without it. Disruption Pulse fell from 13 to 7. This is the clearest place to check whether a player still has interesting choices as Orion.

**The extra losses were concentrated in wounded starts.** Five wins became defeats and one defeat became a win at 1 HP. Two wins became defeats at 170 HP. No outcome changed after dock or on either earned route. Across 320 starts, 142 used more items and 24 used fewer. Construct casts moved from 130 to 135. Active Link contributed 374 casts in 225 fights and 145,537 direct HP restored. Direct Patch and Treatment healing moved from 20,719 to 31,244. This excludes Regen ticks, which can have several sources. Orion spent 20.2% → 32.8% of turns on recovery and used Pulse 96 → 70 times.

## Would the proposed Bridge reward do anything?

The [observer](../../app/src/test/java/com/example/starborn/domain/playtest/LinkRecoveryTrial.kt) requires an actual follow-up event against a target bearing Nova’s Opening before the hit. One teammate action counts once even across several targets. It records both participants before and after resolution. For each living pair, cap the possible restoration at 15 per person and exclude actions ending the encounter from the practical count.

| First-warning plan | Actions consuming Nova’s Opening | Before fight end | Any Stability missing | Fights with room | Points that could fit |
|---|---:|---:|---:|---:|---:|
| Primary, available | 1,983 | 1,931 | 39 | 14/320 | 585 |
| Primary, skipped | 2,111 | 2,053 | 29 | 15/320 | 435 |
| Earned subset, available | 356 | 346 | 20 | 6/64 | 300 |
| Earned subset, skipped | 368 | 355 | 18 | 7/64 | 270 |

With Link skipped, 291 of 320 fights had a qualifying action. The 2,111 actions included 1,462 Basics and consumed 2,120 marks. Five actions consumed multiple marks. Both participants were alive on every trigger. Of the 29 opportunities before fight end, six were for Nova and 23 for the teammate. No action could benefit both. At least one was missing HP on 1,737 of the 2,053 actions.

In the earned subset, all 64 fights triggered. **No earned Deep Tear follow-up had room for the reward.** Main Silence had four opportunities in 121 continuing actions, all for Orion. Optional Silence had 14, including 13 for GH0ST. Nova had none across either earned route. The reward was most available on the route with the smaller recovery problem.

The [engine](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatEngine.kt) resets Stability to full on Break, and Guard can prevent Stability damage. A full bar can therefore accompany substantial HP pressure. Pre-action and post-action snapshots agreed on missing Stability for these continuing first-warning triggers. The sums describe space on unchanged traces. They cannot predict later Breaks prevented, repeated restoration into a previously filled gap, or the outcome of an implemented passive.

## Other strategies and time limit

These reuse the same 320 starts. Each pair reads available → skipped. Five minutes remains the bound.

| Plan | Wins | KO fights | Items | Orion recovery | Timeouts |
|---|---:|---:|---:|---:|---:|
| Usual without Construct | 311 → 300 | 43 → 65 | 527 → 905 | 421 → 708 | 0 → 1 |
| First warning | 311 → 305 | 44 → 68 | 514 → 910 | 445 → 742 | 0 → 0 |
| Deliberate saving without Construct | 310 → 302 | 38 → 67 | 500 → 901 | 411 → 684 | 0 → 1 |
| Deliberate saving with Construct | 310 → 303 | 41 → 72 | 484 → 913 | 437 → 692 | 0 → 1 |

All plans won all 64 earned fights on both sides. Saving without Construct reduced skipped-Link earned item use to 29 against 16 with Link. Its main Silence cost was 12 kits against five. The risk persists under different decisions.

Three skipped-Link isolated Silence cases failed the bound. Unspent 79 under usual play repeats a historical case. Protection 41 with saving and Construct and protection 113 with saving alone were new failures against these controls. The earlier offense-only and rescue policies are outside this panel. A separate extended diagnostic matched every original decision and observed trigger through 300 seconds. Zeke was the sole survivor at the limit in all three. All ended in defeat, at 354.15, 411.55 and 313.35 seconds respectively. Keep all three recorded as timeouts in the bounded results.

## Review before implementation

Keep the Opening trigger and Orion’s primary healing role as design goals. Reconsider immediate Stability restoration as the sole payoff. I recommend discussing a short, non-stacking protection effect for the linked pair that can absorb part of a subsequent hit. Before changing any rules, measure how often the pair takes damage before their next turns, including overlap with Guard and Cover, and when Orion could legally help before a kit is used. Prioritize main Silence and check the other starts for regressions. Decide the effect, its duration and acceptable recovery cost with Jason before converting Link. No new meter, HP heal, Orion buff or enemy adjustment is proposed for this measurement.

## Reproduction

Use the frozen Build 327 post-dock input and the Construct archive. The [driver](../../app/src/test/java/com/example/starborn/domain/playtest/CrewBalanceExperiment.kt) retains the five original Construct plans. The recovery test requires the dock fixture and omits only the duplicate banked plan, which matched first warning on the one-pip build.

```sh
export CREW_BALANCE_DOCK_FIXTURE="$PWD/app/build/reports/crew-balance-experiments/pre-b-327-v2/after-dock.json"
export CREW_BALANCE_REPORT=recovery-327
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.compareRecoveryWithAndWithoutLink' \
  --tests '*LegalRouteCampaignRunnerTest.compareConstructBeforeImpact' \
  --tests '*LegalRouteCampaignRunnerTest.earnedRoutesTraceUnlocksAndEquipmentBeforeCombat' \
  --tests '*SkillEconomyTest' --tests '*CrewOpeningInteractionTest' \
  --tests '*CrewTalentCombatTest' --tests '*OpeningCombatRuntimeTest'
python3 scripts/summarize_link_recovery.py playtests/artifacts/construct-327/guard/construct.jsonl \
  app/build/reports/crew-balance-experiments/recovery-327/recovery.jsonl results.csv
```

The [audit](../../scripts/summarize_link_recovery.py) checks 1,344 active controls against the original records, including decisions, and both sides through the first Link choice. All commands were accepted. The full 1,680-row Construct replay and earned progression trace matched the previous pass byte for byte. Both unchanged campaign routes reached credits unaided. The skipped-Link comparisons start at specific encounters. A continuous campaign without Link and human play remain untested.

Both runs produced byte-identical recovery traces and passed 59 of 60 host checks each. The recovery test writes all rows before failing its 300-second assertion on the three cases above. The local archive at `playtests/artifacts/recovery-327/comparison.tar.gz` preserves the traces, test sources, analysis, original checks and extended diagnostic. No phone, emulator or returning-save check was needed for this test-only pass.
