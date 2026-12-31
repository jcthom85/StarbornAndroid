# Phase 4n · Does evading a damaging skill also evade its control?

December 30, 2026 · Test-only comparison for [Hold the Stars](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · Contains spoilers

**Recommendation for discussion.** Apply the same rule to both sides. A target that evades a damaging skill should avoid new Short, Stun, Freeze or Silence from that skill, including refreshes. Resolve each other target normally. Preserve the resistance roll sequence and let a missed Arc Tether lose the Opening it got through Short. The evidence supports making evasion trustworthy. It gives little reason to expect easier campaign clears or lower total supply costs. Jason has approved the experiment only.

## Silent Shore from the same earned arrivals

The [Phase 4m observations](CONTROL_MISSES_2026-12-30.md) placed every natural control miss at Silence Tide. I captured the pending fight with earned inventory and replayed each arrival with the current rules, a hit requirement and a version preserving resistance rolls. All three isolated results, including the action and status traces, matched their own continuous campaigns through combat resolution. No isolated result carried into the route.

| Silent Shore totals, current → prototype | Original opening | Varied opening |
|---|---:|---:|
| Wins | 15/15 → 15/15 | 16/16 → 16/16 |
| Changed fights | 7 | 6 |
| Decisions while Silenced | 115 → 97 | 111 → 100 |
| Crew skill uses | 226 → 246 | 256 → 272 |
| Crew commands | 399 → 403 | 432 → 438 |
| Items used | 22 → 20 | 23 → 23 |
| Crew knockouts | 2 → 2 | 3 → 3 |
| Simulated seconds, summed | 536.90 → 520.60 | 631.80 → 628.20 |

**What changed for a player?** On seed 179 Nova evaded Tide. Previously she used two Basics while Silenced. With the prototype the driver picked Arc Tether and Hydraulic Kick on those decisions. The fight took 3.05 seconds longer. Even with Stasis and Blast Wave available in the earlier comparison, this driver preferred cheaper skills. This pass tells us that an evade can restore a real choice. It cannot establish which command a person would enjoy most.

**Pacing varied.** On the original opening, four fights sped up, three slowed down and eight played identically. Seed 127 gained five skill uses, took 4.95 seconds longer and finished with the same six decisions under Silence. Seed 29 alone saved 19.95 seconds, more than the net reduction. Without it, the other fourteen took 3.65 seconds longer in total. These times come from the test scheduler. Silence blocks abilities while leaving other commands available. The decision counts include all Silence sources and refreshes in each run. They are not skipped turns.

## Continuous main campaign

The original opening uses seed 17 for the first nine encounters, then the assigned seed. The varied opening uses the assigned seed throughout. Each uses the same 16 seeds as 4m. These panels overlap. Keep them separate. Every unchanged report and event trace matched 4m. Every encounter before Silent Shore matched across all three arms. On the first differing Tide in each changed fight the damage results and Silence on landed targets matched, with Silence removed only from evaders.

| Continuous totals, current → prototype | Original opening | Varied opening |
|---|---:|---:|
| Campaigns reaching credits | 15/16 → 15/16 | 15/16 → 15/16 |
| Encounters | 425 → 425 | 432 → 432 |
| Crew damaging control misses / targets | 0/2,058 → 0/2,071 | 0/2,117 → 0/2,128 |
| Enemy damaging control misses / targets | 11/85 → 9/78 | 9/86 → 9/85 |
| Hard control applications on misses | 11 → 0 | 9 → 0 |
| Crew decisions under Silence | 129 → 113 | 129 → 118 |
| In-combat items | 514 → 514 | 507 → 507 |
| Crew knockouts | 9 → 8 | 14 → 14 |
| Timeouts | 0 → 0 | 0 → 0 |

Once an evade frees up a skill, subsequent commands and the number of enemy attacks can change. In the original panel, the prototype faced nine misses instead of eleven. No missed target took hard control in either prototype panel. The same other effects still appeared on misses in each panel, including all 17 encounter marks per panel. End inventories, credits and completed quests matched per seed.

- **Original seed 29.** Silent Shore cost six Medkit Pluses instead of eight and the same four ration packs. The rest restored both parties. The two saved kits were spent against Ascended Vale, which also added two decisions under Silence. Orion entered Ascended God with 429 HP instead of 328. Nova survived the winning finale. This one run accounts for the entire knockout difference.
- **Varied seed 29.** Zeke was the sole survivor of Silent Shore with 534 HP instead of 278. Both runs used 15 items. The rest erased the HP difference and every later fight played identically. Orion still entered the final fight at 51 HP and Ascended God still defeated the party.
- **Original seed 79.** The Compliance Avatar still defeated the party in Deep Tear, before Silent Shore. There were no retries, assisted fights or changes to the two outstanding first-attempt failures.

## Both sides and resistance

The [test wrapper](../../app/src/test/java/com/example/starborn/domain/playtest/ControlHitTrial.kt) reads the explicit miss for the same command, source and hostile target. It excludes reflections. A hit dealing zero damage still qualifies, a previous miss cannot suppress a new cast, and a miss leaves existing control in place without refreshing it. The normal arm bypasses the wrapper. One prototype skips the missed status attempt. The other lets the engine resolve the attempt for its random draw and discards the resulting state. The two prototypes produced identical continuous reports and event traces in both panels, as well as identical isolated outcomes.

- **Crew evidence is synthetic.** Neither continuous panel had a crew control miss. The [forced tests](../../app/src/test/java/com/example/starborn/domain/combat/ControlReliabilityTest.kt) exercised 10 crew and 22 enemy skills in each of the two skill catalogues. Under forced misses all 10 damaging crew skills and 21 damaging enemy skills lost their hard control, including both effects on Stasis. Roar of the Source kept its status-only Stun. Regular hits and the Brace, resistance, shock and recovery fixtures matched their respective versions. The different legacy protection behavior remains a separate issue.
- **Mixed targets.** Both Blast Wave and Tide preserved control on the hit and withheld it from the evader. Guard Break still removed Guard. The current [Arc Tether trigger](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/TalentEffects.kt) can grant an Opening on a miss if Short applies. Losing that Opening was the only extra target status difference in the forced miss comparison. I would accept that cost. A complete miss should not set up the next attacker through a status that never landed. Keep existing Openings from other actions.
- **Resistance order.** With the first target evading and both targets at an artificial 50% status resistance, skipping the first roll switched the hit target’s Silence outcome on 33 of 64 paired seeds. Preserving roll order matched the hit target on all 64. This measures sensitivity to draw order, not a change in resistance probability. Once players choose different actions, matching future draws cannot guarantee the same fight.

## Decision before any playable change

I recommend a narrow Phase 4o **only with Jason’s approval**. Use the actual per-target hit result inside [skill resolution](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatActionProcessor.kt). Preserve the draw the [engine](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatEngine.kt) would normally take after protection checks. Avoid copying the test wrapper or inferring misses from HP lost. Limit the rule to hard control from that damaging skill. Preserve status-only skills, scripted effects, encounter marks, Guard Break, boss protection and existing combat values. Check Warden’s relay, Beast’s committed warning, existing Openings and real hit feedback explicitly. The test wrapper discards the whole missed status result and cannot certify every authored message or screen.

Compare the playable result with the roll-preserving prototype on both panels and matched Shore starts. Recheck feedback on Android and desktop. Keep Link at 20%, Stasis at two Momentum, repair suppression on hold and the phone route paused at Hank. This experiment used JVM fixtures and scripted main routes only. It did not touch a device, an actual returning profile or January 1 saves.

## Verification and reproduction

All 326 selected JVM checks passed separately. The six campaign invocations each failed their unchanged all-credits assertion on the single defeat for that panel. All 16 records per invocation were retained. The tracked production diff was identical before and after and matched 4m. The separate economy and weapon upgrade files matched their archived copies.

Use JDK 21 with the Android SDK and the Phase 4m reports available locally. Run each combination in sequence. Inspect the failure in each XML before accepting the reports. Use fresh output directories to avoid stale files.

```sh
export LINK_CAMPAIGN=passive
export CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191
out=$(mktemp -d)
for arm in shore hit rolls; do
  for panel in baseline varied; do
    label=$arm-$panel
    CAMPAIGN_MISS_AUDIT=$panel CONTROL_HIT_TRIAL=$arm \
      ./gradlew :app:testDebugUnitTest --rerun --console=plain \
      --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison'
    cp app/build/test-results/testDebugUnitTest/*LegalRouteCampaignRunnerTest.xml "$out/$label.xml"
    cp -R "app/build/reports/control-hit-$label" "$out/$label"
  done
done
python3 -B scripts/summarize_control_hit_prototype.py "$out" playtests/artifacts/control-misses-327
```

Local evidence is in `playtests/artifacts/control-hit-prototype-327/comparison.tar.gz`. It includes the commands, checks, raw records, [comparison script](../../scripts/summarize_control_hit_prototype.py), results and checksums. The unchanged runs inside the archive reproduce the [4m reference](CONTROL_MISSES_2026-12-30.md).
