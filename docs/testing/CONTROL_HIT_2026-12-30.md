# Phase 4o · Playable control on damaging hits

December 30, 2026 · [Demo and campaign roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · Contains spoilers

**Decision implemented.** Jason approved the [Phase 4n proposal](CONTROL_HIT_PROTOTYPE_2026-12-30.md) including Arc Tether and resistance roll order. I recommend retaining it. An evade now protects that target from new or refreshed Short, Stun, Freeze and Silence on a damaging skill. This applies to crew and enemies. Existing control continues for its remaining duration. Hit targets in the same cast resolve independently.

## What changed

- The [action processor](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatActionProcessor.kt) records the evading target at the point of the failed skill accuracy check. That record is local to the cast. Weapon payloads still use HP loss. Zero damage alone never sets the miss flag.
- The [combat engine](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatEngine.kt) checks the flag after the existing protection checks and any eligible resistance draw, before mutating hard control. An evader consumes exactly the resistance rolls they previously would. Guard Break, marks, damage over time, status-only effects, friendly effects and other sources of control retain their own rules.
- Arc Tether’s existing trigger now has neither a landed hit nor an applied Short on a miss. It creates no Opening in that case. An earlier Opening belonging to Zeke survived the test. Momentum spend and cooldown still apply. No talent, skill data, enemy, economy, UI, save or progression code changed in this pass.

## Comparison with the approved prototype

The playable engine ran directly in the roll-preserving arm. The [JVM comparison helper](../../app/src/test/java/com/example/starborn/domain/playtest/ControlHitTrial.kt) emulates the previous rule and skipped-draw alternative only for historical comparisons. The four captured directories contained **159 byte-identical files** relative to 4n. These include the reports and event logs for both continuous panels under the old and playable rules, plus 31 isolated files with all three outcomes per arrival. Each playable isolated fight matched its own continuous fight through combat resolution.

The arrows below compare the pre-change rules with the playable result. Every right-hand number also matches the 4n roll-preserving prototype. Both panels use the same 16 assigned seeds. The original panel repeats seed 17 for its first nine fights. The varied panel starts with the assigned seed. Keep them separate.

| Result | Original opening | Varied opening |
|---|---:|---:|
| Encounters | 425 → 425 | 432 → 432 |
| Credits | 15/16 → 15/16 | 15/16 → 15/16 |
| Silent Shore victories | 15/15 → 15/15 | 16/16 → 16/16 |
| Shore decisions under Silence | 115 → 97 | 111 → 100 |
| Shore crew skill uses | 226 → 246 | 256 → 272 |
| Shore items | 22 → 20 | 23 → 23 |
| Campaign items | 514 → 514 | 507 → 507 |
| Campaign knockouts | 9 → 8 | 14 → 14 |
| Hard control applications on misses | 11 → 0 | 9 → 0 |
| Timeouts | 0 → 0 | 0 → 0 |

- **Who benefited?** Nova evaded five damaging control attacks and Zeke four in the first playable panel. The second had four and five respectively. All came from Silence Tide. No hard control landed from those misses. Both panels preserved all 17 encounter marks on misses. New choices can change later attacks, so the original 11 missed targets became nine in that replay.
- **Who could lose an Opening?** Crew control missed zero of 2,071 and zero of 2,128 targets in the two playable panels. The Arc Tether consequence has forced-test coverage only. No claim about its frequency for human players follows from these routes.
- **Where do we still lose?** Original seed 79 lost to the Compliance Avatar in Deep Tear before Shore. Varied seed 29 still used 15 items at Shore and reached Ascended God with Orion at 51 HP. The original seed 29 saved two Medkit Pluses at Shore, used them at Ascended Vale and kept Nova alive in the winning finale. Neither panel gained a clear. No retries or assisted combat.

## Verification

- **328 selected Android JVM checks passed.** The [catalogue checks](../../app/src/test/java/com/example/starborn/domain/combat/ControlReliabilityTest.kt) exercise 10 crew and 22 enemy skills in both progression versions, including the non-damaging Roar. On forced mixed casts, Wave and Tide controlled only the hit target. In 64 paired tests with both targets at 50% resistance, the hit target matched the old outcome all 64 times. Skipping the first draw changed 33 results. Warden’s shield relay, the Beast’s Committed warning and Titan’s Insulated chassis remained covered.
- **A prior check exposed a real rule change.** The initial [Vale test](../../app/src/test/java/com/example/starborn/feature/combat/OpeningCombatRuntimeTest.kt) failed. Its first Command on seed 19 knocked Orion out. Its next Command missed Nova, who previously received Silence anyway. The revised suite keeps seed 19 and requires that miss without Silence. Seed 17 separately requires a landed hit on a survivor, actual Silence and its logged expiration.
- **51 shared runtime and 34 desktop checks passed.** The [desktop test](../../desktopApp/src/test/kotlin/com/example/starborn/desktop/DesktopCombatClarityTest.kt) ran a two-target Tide with deterministic evasion, checked that only Zeke received Silence and rendered Nova’s miss through the desktop damage bubble. This is a component check. The wider suite covered combat screens, controls and formation rendering.
- **All 20 Android emulator checks passed on the final run.** In the [instrumented screen test](../../app/src/androidTest/java/com/example/starborn/StasisControlDeviceTest.kt) I removed Vale’s boss grace before firing Blast Wave, forced Vale to evade and let the Hunter-Killer Droid take the hit. Both targets were in the command. Vale kept 3,110 HP and received neither Stun nor Opening. The Droid took 40 damage, Stun and the Opening. Nova spent two Momentum. The first timing check let Compose run past the transient label. Stepping the test clock captured “MISS!” over Vale. At the captured moment, the other target’s impact effect partly covered the word. The Droid’s bar also overlapped its Stunned chip. Track readability during later phone testing. I left the presentation unchanged.
- The four continuous campaign invocations each failed their existing all-credits assertion on the previously recorded defeat for that panel. All 16 traces per invocation were saved. The two historical control runs are for comparison only. The two playable runs use the normal engine.
- The regular Playtest APK and test APK built successfully. The isolated test package ran on a read-only Android emulator. The migration check used an older synthetic quicksave. No regular profile, physical Pixel, actual January 1 save, completionist route or fresh human playthrough was exercised.

## Repeating the comparison

Run with JDK 21 and the Android SDK. Use a clean reports folder for each label. The following commands use the same environment names as 4n. Inspect each campaign failure and its XML before comparing records.

```sh
export LINK_CAMPAIGN=passive
export CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191
out=$(mktemp -d)
prior=playtests/artifacts/control-hit-prototype-327
for mode in rolls shore; do
  for panel in baseline varied; do
    label=$mode-$panel
    CAMPAIGN_MISS_AUDIT=$panel CONTROL_HIT_TRIAL=$mode \
      ./gradlew :app:testDebugUnitTest --rerun --console=plain \
      --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison'
    cp app/build/test-results/testDebugUnitTest/*LegalRouteCampaignRunnerTest.xml "$out/$label.xml"
    cp -R "app/build/reports/control-hit-$label" "$out/$label"
    diff -qr "$prior/$label" "$out/$label"
  done
done
```

Local evidence is in `playtests/artifacts/control-hit-327/comparison.tar.gz`. It includes the raw records, reports, comparison code, test commands, the earlier test failures, captured frames and checksums. The production diff relative to 4n covers only the two combat files above.

## Next discussion

I recommend keeping the shared rule and moving to a **test-only Smoke Bomb comparison**. Evasion now prevents control on damaging attacks. That makes the proposed level-four Guard upgrade worth testing against the existing Shielded effect and evasion command. Compare matched earned starts where guarding is a real option. Measure the lost shield, repeated Guard use, missed attacks, actual decisions spared from control and recovery cost. Keep all other mechanics at 4o. Agree on the comparison before building it.

Keep the Anchor’s identity open. The earlier [repair timing results](CONTROL_RELIABILITY_2026-12-30.md) still give little support for a short repair block. Tune World’s unlock, four voices versus six Echoes, the final command list and save compatibility remain on the roadmap. No follow-on phase has been approved.
