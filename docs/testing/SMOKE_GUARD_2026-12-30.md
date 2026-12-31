# Phase 4p · Smoke Bomb and Nova’s Guard

December 30, 2026 · Test-only comparison against [playable Phase 4o](CONTROL_HIT_2026-12-30.md) · [Living roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md)

**Recommendation for Jason.** Convert Smoke Bomb into the proposed level-four Guard upgrade if we accept losing the option to layer Shielded and Guard. Retain the unlock and grant +15 Evasion for two personal turns when Nova herself chooses Guard. Refresh the bonus without stacking it. Keep Shielded off the upgraded Guard. The strongest case is one fewer command, a useful benefit while Silenced and a modest reward for timing a defense. Ordinary Guard performed just as well on clears and often used fewer supplies. I would leave the numbers alone.

The playable build remains at 4o. Jason approved only the experiment. The [prototype](../../app/src/test/java/com/example/starborn/domain/playtest/SmokeGuardTrial.kt) replaces the active entry with a passive in the test catalogue and adds Evasion when the real Guard command applies its defense buff. It requires the earned unlock. Construct, another ally’s Guard, a pre-unlock Nova, other skills and the underlying combat rules retain their existing behavior.

## What changed for Nova

| One action | Current Smoke Bomb | Current Guard | Proposed Guard |
|---|---|---|---|
| Evasion | +15 for two turns | No extra Evasion | +15 for two turns |
| Other protection | Shielded for three turns | Guard and +20 defense for two turns | Same as current Guard |
| Momentum | Keep bank | Keep bank | Keep bank |
| Reuse | Three-turn cooldown | Immediately available | Immediately available |
| While Silenced | Blocked | Available | Available |

Turns here are Nova’s own. Existing accessory exceptions still apply. The [fixture tests](../../app/src/test/java/com/example/starborn/domain/combat/SmokeGuardPrototypeTest.kt) cover all four Momentum balances, ownership, Construct, skipped skill access under Silence, repeat Guard, expiry and the Kinetic Bracelet’s existing point. Five successive Guards kept one +15 buff, with no innate Momentum gain. The +10 opening Evasion accessory buff became +15 under the engine’s existing same-stat merge. The two bonuses did not add to +25. With the current and candidate commands, the tested late campaign list went from eight actives to seven on the earned route. This does not establish the maximum with every optional purchase.

## Continuous campaigns

Each panel uses the same 16 seeds. The original repeats seed 17 in the first nine encounters. The varied panel starts with each assigned seed. Keep the panels separate because the routes and seeds overlap. Each cell gives **original / varied** totals. All campaigns carried HP, equipment and supplies forward without assistance or retries.

| Strategy | Credits out of 16 | Combat items | Crew knockouts | Nova decisions under Silence |
|---|---:|---:|---:|---:|
| 4o behavior | 15 / 15 | 514 / 507 | 8 / 14 | 26 / 28 |
| Upgrade available, same decisions | 15 / 15 | 514 / 507 | 8 / 14 | 26 / 28 |
| Prioritize active Smoke Bomb once | 16 / 16 | 600 / 597 | 5 / 5 | 82 / 76 |
| Choose ordinary Guard once | 16 / 16 | 547 / 548 | 6 / 4 | 60 / 56 |
| Choose upgraded Guard once | 16 / 16 | 558 / 555 | 5 / 5 | 60 / 56 |

The unmodified runner never used either defensive command for Nova. All 425 original and 432 varied encounters and their reports reproduced 4o byte for byte. With the upgrade present but unused, the only differences were removal of Smoke Bomb from the ability list at 345 / 352 encounter starts and from the otherwise affordable skills recorded at 26 / 28 decisions under Silence. Combat events, drops, party HP, resources and outcomes matched.

**The extra clears reflect changed decisions.** All three defensive plans reached credits on every seed. Each completed 432 encounters per panel, seven more than the original 4o panel. Compared with the active Smoke Bomb plan, upgraded Guard used 42 fewer items in each panel. Compared with ordinary Guard, it used 11 more in the original and seven more in the varied panel. Changing the first defense can change later choices, incoming attacks and resources. These figures do not show a general saving from +15 Evasion.

**How I chose when to defend.** After the usual healing and support priorities, I used the first Nova decision in each fight with a pending damaging attack aimed at her, Silence, or HP at or below 75%. The threshold is a test assumption. The Smoke Bomb plan used ordinary Guard if Silence prevented the cast. The two-action stress tests defended again at Nova’s next eligible decision, even if the threat had passed. Recovery remained higher priority, so the two defenses were not always consecutive. No future rolls or enemy decisions informed the choice.

## Identical earned starts

I restored every owned, non-retreat arrival from the two reference routes, including both known defeats. The original and varied panels supplied 329 and 336 starts. The trigger fired on 190 and 202. The comparisons below include only these matched starts, with the same initial inventory, HP, combat seed and event prefix through the decision. Every isolated ordinary replay matched its own continuous reference before settlement. The two sets produced 1,608 and 1,682 isolated fights including checks on starts without a trigger.

| Strategy | Wins out of 190 / 202 | Items | Crew knockouts | Nova decisions under Silence |
|---|---:|---:|---:|---:|
| Keep the 4o choice | 189 / 201 | 345 / 354 | 7 / 13 | 26 / 28 |
| Smoke Bomb when available | 190 / 201 | 423 / 461 | 5 / 10 | 70 / 78 |
| Ordinary Guard | 190 / 202 | 366 / 393 | 6 / 11 | 56 / 60 |
| Upgraded Guard | 190 / 202 | 369 / 391 | 6 / 11 | 54 / 58 |
| Smoke Bomb then Guard | 189 / 201 | 384 / 419 | 7 / 9 | 57 / 65 |
| Ordinary Guard twice | 190 / 202 | 350 / 376 | 6 / 7 | 55 / 61 |
| Upgraded Guard twice | 189 / 201 | 346 / 374 | 7 / 9 | 53 / 59 |

- **The Evasion contribution was small.** After excluding the added buff’s own log entries, the first combat difference between single ordinary and upgraded Guards was a hit becoming a miss in 15 / 14 fights. Those first evades avoided 688 / 571 damage. Only one such hit in each panel would have applied hard control, the same Vale Command on seed 151. Nova avoided 60 damage and Silence and could use Arc Tether. Her total decisions under Silence fell by two in each panel. These panels share that example.
- **Recovery still matters.** With one response, effective HP restored from Orion’s logged heals was 5,601 / 5,912 with Smoke Bomb, 4,392 / 4,465 with ordinary Guard and 4,584 / 4,683 with the upgrade. Upgraded Guard changed item use relative to ordinary Guard in just eight original and six varied fights. With two defenses the upgrade had more knockouts than repeating ordinary Guard. There is no evidence here of a dominant repeat loop.
- **A real loss of flexibility.** In the single Smoke Bomb plan Nova took a direct hit after Evasion expired but before Shielded ended in 13 / 17 fights. In the two-action Smoke plan, 178 / 188 fights layered Shielded with Guard. Nova took direct damage during that overlap in 26 / 28 fights. In a controlled Tide fixture, layering took one damage versus eight from guarding twice with the prototype. This example demonstrates the mechanism. It does not predict Tide damage on an earned character.

## Where defense helped and hurt

- **Deep Tear, seed 79.** On the original arrival the 4o party lost to the Compliance Avatar after using three Medkit Pluses. All three single defenses won using one. Ordinary Guard took 71 damage from Joint Execution and Nova finished at 63 HP. The upgrade evaded that hit and she finished at 134 HP. Spending the next opportunity defending again displaced Arc Tether. Both Smoke Bomb then Guard and two upgraded Guards lost this fight in both panels.
- **Finale, varied seed 29.** On the 4o arrival Orion had 51 HP and the party had no kits. Both single Guards won with two crew knockouts. The single Smoke Bomb plan still lost. Earlier choices mattered in the continuous runs. With upgraded Guard the party arrived with Orion at 429 HP, three Medkit Pluses, two ration packs and one Medkit. They spent all six items to win.
- **Silent Shore.** A defensive response replaced Arc Tether on 12 of 15 original and 13 of 16 varied arrivals. It replaced a Basic Attack on the rest. Single ordinary and upgraded Guards produced the same results here, with no extra Tide evades. Compared with keeping the 4o choice, Tide interrupts fell from 21 to 11 and 21 to 13. Tide casts rose from 19 to 28 and 28 to 29. Crew decisions under Silence rose from 97 to 165 and 100 to 173. Item use went from 20 to 46 and 23 to 50. Knockouts fell from two and three to zero. This is a reason to preserve the choice to interrupt. I would avoid teaching players to Guard every warning.

## Verification and reproduction

All 332 selected Android JVM checks passed, including four new prototype checks. Six defensive campaign runs passed the all-credits assertion. The two unchanged reference runs and two unused-upgrade runs retained the known assertion failures, original seed 79 at Deep Tear and varied seed 29 at the finale. No new failures or timeouts. The production diff stayed identical to 4o. These are automated comparisons. No emulator session, player feedback or returning January save was tested in this phase.

The [runner](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt) records isolated branches within the reference run. The [analysis script](../../scripts/summarize_smoke_guard.py) checks results against the archived 4o reports. The local archive is `playtests/artifacts/smoke-guard-327/comparison.tar.gz` with source snapshots, raw evidence, logs, summaries and checksums. Run from the repository root with the 4o evidence available. Keep the four expected failures visible and inspect their XML before accepting the comparison.

```sh
export LINK_CAMPAIGN=passive
export CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191
out=$(mktemp -d)
for panel in baseline varied
do
  for mode in isolated idle smoke guard upgrade
  do
    CAMPAIGN_MISS_AUDIT=$panel SMOKE_GUARD=$mode ./gradlew :app:testDebugUnitTest --rerun --console=plain \
      --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison' || echo "Check $mode-$panel"
    cp app/build/test-results/testDebugUnitTest/*LegalRouteCampaignRunnerTest.xml "$out/$mode-$panel.xml"
    cp -R "app/build/reports/smoke-$mode-$panel" "$out/$mode-$panel"
  done
done
python3 -B scripts/summarize_smoke_guard.py "$out" playtests/artifacts/control-hit-327
```

## Decision before 4q

Would we trade the standalone three-turn shield and its overlap with Guard for a shorter list and Evasion on Nova’s own Guard, including during Silence? I recommend yes. If Jason agrees, preserve the existing unlock ID and progression, verify that the older AP tree’s separate Smoke Bomb node still unlocks Pickpocket Master and Shadow Escape, test pre- and post-unlock saves, and make the reward clear on the phone. Compare the playable result with 4o and this prototype before any further changes. Leave all other gameplay values alone. Tune World, the wider command list and the return to Hank remain separate decisions.
