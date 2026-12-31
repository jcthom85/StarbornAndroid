# Hold the Stars | Link protection prototype

December 29, 2026 · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Protection timing](LINK_PROTECTION_2026-12-29.md) · [Active and skipped controls](LINK_RECOVERY_2026-12-29.md)

**Recommendation for discussion.** Keep active Link in the game for now. The prototype gives a teammate a reason to follow Nova’s Opening and occasionally buys another turn. It offsets only five of the 24 extra Medkit+ uses and two of the 42 extra Orion recovery actions on earned arrivals. Before deciding the permanent reward, compare the cost over a continuous route with the party carrying its actual supplies forward. Avoid raising the percentage on these results alone.

## What we tried

Jason approved a test-only first-hit prototype. I chose **20%** as one modest trial value. The game retains active Link. The [test driver](../../app/src/test/java/com/example/starborn/domain/playtest/CrewBalanceExperiment.kt) skips casting it in the prototype and in the skipped control. Construct, Orion, enemies, skill costs and all other gameplay rules remain unchanged.

After a teammate consumes Nova’s Opening, both living partners independently receive protection until their next action, forced skip, KO or first positive direct enemy hit. Count one grant per action, including spread attacks. Repeated grants cannot stack. Once spent, a fresh follow-up can protect that person again. Exclude fight-ending triggers, reflection, status ticks and misses.

The [prototype](../../app/src/test/java/com/example/starborn/domain/playtest/LinkProtectionPrototype.kt) reduces the remaining HP damage after existing defenses, rounded to the nearest point, before the engine resolves a KO. It preserves the original Stability input. Subsequent turns, healing decisions, inventory, warnings and outcomes follow the controller normally. No production code, save data, UI or audio changed. The prototype uses the existing Link unlock on these starts. It does not test removing the active command from the menu.

## First affordable damaging warning

The same one-pip Construct strategy applies to all three columns. It can cast at most once. Orion recovery counts Field Patch, Field Treatment and Nano Repair. A KO fight has at least one crew knockout. Time is simulated and includes defeats.

| Measure | Active Link | Skip Link | 20% protection |
|---|---:|---:|---:|
| Earned victories | 64/64 | 64/64 | 64/64 |
| Earned KO fights | 0 | 0 | 0 |
| Medkit+ used | 14 | 38 | 33 |
| Earned fights using a kit | 11 | 27 | 25 |
| Orion recovery actions | 33 | 75 | 73 |
| Orion turns | 351 | 357 | 356 |
| Disruption Pulse casts | 22 | 17 | 17 |
| Mean seconds | 51.54 | 52.05 | 52.00 |
| All primary victories | 311/320 | 305/320 | 304/320 |
| Primary KO fights | 44 | 68 | 63 |
| Primary items | 514 | 910 | 856 |
| Primary Orion recovery actions | 445 | 742 | 722 |
| Primary mean seconds | 72.48 | 74.67 | 73.67 |

**What the pair gained.** In the earned fights, 38 of 354 continuing follow-ups reduced 40 hits across 28 fights and preserved 1,297 HP directly. Six fights used fewer kits than the skipped control and two used more. Across all 320 starts, 207 of 2,070 follow-ups reduced 225 hits in 145 fights. The reduction preserved 7,074 HP after capping at the target’s remaining health. Six individual hits that would have been lethal at that moment left someone alive. Later choices can erase or increase that benefit. They can also change who gets targeted.

**Where the cost remains.** The following cells read active / skipped / prototype. Each earned row contains 16 independent arrivals. The stress and control rows contain 64 each. The last row repeats main Silence with Zeke at 530 HP and stays outside the primary total.

| Start | Wins | KO fights | Items | Orion recovery |
|---|---:|---:|---:|---:|
| Main Deep Tear | 16 / 16 / 16 | 0 / 0 / 0 | 6 / 10 / 9 | 8 / 15 / 17 |
| Optional Deep Tear | 16 / 16 / 16 | 0 / 0 / 0 | 1 / 2 / 2 | 8 / 8 / 8 |
| Main Silence | 16 / 16 / 16 | 0 / 0 / 0 | 3 / 21 / 17 | 13 / 47 / 44 |
| Optional Silence | 16 / 16 / 16 | 0 / 0 / 0 | 4 / 5 / 5 | 4 / 5 / 4 |
| Wounded Deep Tear, 1 HP | 56 / 52 / 51 | 28 / 36 / 34 | 296 / 476 / 452 | 141 / 180 / 171 |
| Deep Tear, 170 HP | 63 / 61 / 61 | 11 / 17 / 14 | 119 / 220 / 207 | 109 / 194 / 197 |
| After dock | 64 / 64 / 64 | 0 / 0 / 1 | 18 / 23 / 19 | 34 / 37 / 38 |
| Isolated Silence | 64 / 64 / 64 | 5 / 15 / 14 | 67 / 153 / 145 | 128 / 256 / 243 |
| Separate main Silence, Zeke 530 | 16 / 16 / 16 | 0 / 0 / 0 | 4 / 22 / 18 | 12 / 47 / 44 |

In main Silence the prototype reduced 17 hits across eight fights. Orion devoted 44 of 133 turns to recovery compared with 13 of 128 for active Link. Pulse stayed at seven casts against 13 with active Link. Twelve fights still used kits, compared with three active and 13 skipped. The optional route’s much smaller increase deserves separate treatment. Applying broad healing or enemy adjustments now risks changing fights that are already working.

## Three decisions worth replaying

- **Main Silence 3.** Nova took 98 instead of 122 from Fractured Command. Her 194 HP stayed above the 40% item threshold. At 170 HP in the skipped control, GH0ST used a Medkit+. In the prototype GH0ST used Headshot and the fight finished without an item.
- **Wounded Deep Tear, precision 97.** This was the one lost win against skipped Link in the primary plan. A hit on GH0ST fell from 184 to 147. Later GH0ST had 150/346 HP instead of 113. Zeke chose Shatter Blow instead of a ration. Both trials used 12 items. The skipped control won in 111.1 seconds and the prototype lost in 112.6. The recorded strategy changes abruptly at the item threshold. This single reversal is weak evidence for changing encounter difficulty.
- **After dock, protection 97.** GH0ST had 219/346 HP in place of 187 following a reduced hit. That crossed Zeke’s 55% Cover threshold. He attacked instead. The party won faster without an item, but Orion fell. Both controls finished without a KO.

## Other plans and timeouts

All plans won every earned fight on all three sides. The same 320 starts recur across plans. Do not add them as independent players.

| Plan | Primary wins, active / skipped / prototype | Earned items | Earned Orion recovery | Primary timeouts |
|---|---:|---:|---:|---:|
| Usual, no Construct | 311 / 300 / 301 | 15 / 39 / 34 | 22 / 69 / 64 | 0 / 1 / 1 |
| First warning | 311 / 305 / 304 | 14 / 38 / 33 | 33 / 75 / 73 | 0 / 0 / 0 |
| Save without Construct | 310 / 302 / 302 | 16 / 29 / 27 | 31 / 67 / 67 | 0 / 1 / 1 |
| Save with Construct | 310 / 303 / 302 | 17 / 32 / 30 | 37 / 70 / 72 | 0 / 1 / 1 |

Three isolated Silence cases crossed 300 seconds in both skipped and prototype runs. Separate diagnostics matched the full bounded decision and hit history before extending the clock.

| Case | Skip Link extended | Prototype extended |
|---|---:|---:|
| Protection 41, save and cast | Defeat 411.55 s | Defeat 411.55 s |
| Protection 113, save | Defeat 313.35 s | Victory 304.20 s |
| Unspent 79, usual | Defeat 354.15 s | Defeat 354.15 s |

Protection 113 kept Orion alive with Zeke at the bound. Its late victory is meaningful evidence that the effect can matter. All three still fail the five-minute check.

## Decision before conversion

The scripted fights reset supplies to the original campaign arrivals. They cannot establish whether spending another kit is a reasonable cost or leaves the crew short later. The 33 kits are spread over independent trials. A single player is not expected to spend that total. Orion spending more turns on healing is consistent with his role, but the lost opportunities for Pulse are worth observing.

**Proposed next step, pending Jason’s agreement.** Run the active control and this same test-only prototype from the same early save through the Link unlock and onward on the main route. Track carried inventory, required purchases, healing turns, other Orion choices, KOs, retries and where the routes diverge. Keep the optional route for comparison if the main route shows pressure. Preserve the frozen fights. Discuss acceptable attrition and the cue for a useful follow-up before committing to any conversion. No retuning or further phase has been approved.

## Reproduction and checks

Use the [frozen dock](COMBAT_ECONOMY_BASELINE_2026-12-29.md) and matching [protection control traces](LINK_PROTECTION_2026-12-29.md). Use separate report directories. The opt-in test writes all rows before asserting the original time limit.

```sh
export CREW_BALANCE_DOCK_FIXTURE="$PWD/app/build/reports/crew-balance-experiments/pre-b-327-v2/after-dock.json"
export CREW_BALANCE_REPORT=link-prototype-327 CREW_BALANCE_LINK_PROTOTYPE=1
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.compareRecoveryWithAndWithoutLink' \
  --tests '*LegalRouteCampaignRunnerTest.earnedRoutesTraceUnlocksAndEquipmentBeforeCombat' \
  --tests '*LinkProtectionPrototypeTest' --tests '*SkillEconomyTest' --tests '*CrewOpeningInteractionTest' \
  --tests '*CrewTalentCombatTest' --tests '*OpeningCombatRuntimeTest'
reports=app/build/reports/crew-balance-experiments
python3 scripts/summarize_link_prototype.py "$reports/link-protection-327/recovery.jsonl" \
  "$reports/link-prototype-327/prototype.jsonl" results.csv > results.txt
```

Two 1,344-fight prototype runs were byte-identical. The rerun of all 2,688 active and skipped records matched the previous protection traces byte for byte. The unchanged earned progression trace also matched. The [audit](../../scripts/summarize_link_prototype.py) pairs all starts and strategies, checks decisions until the first changed hit and reconstructs every eligible reduction from the log. All 753 prototype rows without a protected hit reproduced the entire skipped record apart from the added prototype field. No commands were rejected. Four [focused tests](../../app/src/test/java/com/example/starborn/domain/playtest/LinkProtectionPrototypeTest.kt) cover survival, unchanged Stability damage, personal expiry, stacking, excluded damage and reactivation. The repeat passed 62/63 checks. The sole failure was the three timeouts above. The World 4 Orion selection check passed on the repeat. No physical device or save migration was involved.

Local traces, scripts, logs and extended diagnostics are preserved in `playtests/artifacts/link-prototype-327/comparison.tar.gz`.
