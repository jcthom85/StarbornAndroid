# Phase 5d · Earning the Warden counter

December 31, 2026 · Isolated controller tests on tagged 328 · [5c](MOMENTUM_ACCESS_2026-12-31.md) · [5b](MOMENTUM_PRICING_2026-12-31.md) · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md)

**Both orders are viable when Nova attacks before the warning.** Carry the shorter opening into the next comparison. Keep the playable build unchanged. The main risks are how the Warden’s gauge looks when it advances, how quickly the player recognizes the choice and the remaining supply margin in the finale.

## What changed

Kept the 5c one-Momentum minimum for Arc Tether and Hydraulic Kick. Both still spend the bank. No resource grant. In a test copy of the [controller](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/viewmodel/CombatController.kt) we varied only the Warden’s follow-up timing after his first Riot Shield at Launch Bay. He still raises his shield first. Triple Burst starts at its usual 20% gauge, with the same first-warning grace, turn speeds, damage, Stability, healing, enemy moves and later shield timing. Tested new hint logic in a copy of the [shared presentation](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/presentation/CombatIntentPresentation.kt).

| First shield | Time to first warning with immediate input | Effect |
| --- | ---: | --- |
| 5c, 88% head start | 1.00 s | Nova had to earn Momentum during the warning. |
| 40% head start, preliminary trial | — | All 12 earned it beforehand with instant selection, eight at 0.75 s and none at 1.5 s. Too sensitive to reaction time. |
| Normal refill from zero | 5.20 s | Both orders worked. More time for Zeke to spend his turn before the warning. |
| Shorter opening | 2.97 s average | Refill normally until Nova acts, then bring the Warden up to 88% if still below it. The warning still arrives if she waits. |

Times use the probe’s 50 ms clock from screen readiness, with animations acknowledged by the harness. The two longer openings matched on commands and outcomes across all 216 planned trials. With immediate inputs the shorter one saves about 2.2 seconds. It can visibly advance the boss gauge when Nova acts. Check that on the phone before accepting it. If it looks like a penalty for attacking, the normal refill is the simpler alternative.

## Both orders on the same earned save

Six seeds (17, 41, 73, 101, 137, 193) × Warden intel present or absent. Each cell is 12 fights. Nova uses a Basic when ready, then waits for the warning. The script holds Zeke for the combination. If the warning arrives first, Nova builds during it as in 5c. Each delay applies before selecting each required ready portrait, including the opening Attack. The menu does not hold the clock during that delay.

| Delay | 5c stops | 5d stops | 5c reverse results | 5d reverse results |
| --- | ---: | ---: | --- | --- |
| Immediate | 12 | 12 | 12 unweakened bursts | 7 wedges, 5 Breaks |
| 0.75 s | 12 | 12 | Same | 7 wedges, 5 Breaks |
| 1.5 s | 12 | 12 | Same | 7 wedges, 5 Breaks |
| 2 s | 12 | 12 | Same | 7 wedges, 5 Breaks |
| 2.5 s | 0 | 8 | Same | 12 unweakened bursts |
| 3 s | 0 | 4 | Same | 12 unweakened bursts |

- **Zeke first.** Shatter Blow → Arc Tether stopped Triple Burst in all 12 immediate trials. Total damage over the fights went from 2,353 to 2,305, with two medkits used in either case. Starting at 90% enemy gauge still worked only with immediate input. Even a 0.75 s pause lost all 12 late attempts.
- **Nova first.** Both commands landed in sequence in all 12 immediate trials. Seven earned one Momentum, weakened the burst and landed the follow-up through the shield. The other five had intel, earned two and broke Stability instead. Count them separately. Total damage fell from 3,166 to 2,483 and medkits from six to one. The 5c zero-Tether reference gave ten wedges and two Breaks. The two-pip cases also had lower starting Stability from intel, so the difference cannot be attributed to the pip alone.
- **Timing margin.** In a successful two-second reverse trial Zeke acted at 99.3% enemy gauge. At 2.5 seconds none finished the reverse. These samples bracket the limit for this party and input policy. Later actions and rolls diverge. Whole-fight totals cannot establish campaign balance or human reaction time.

## What if players choose something else?

- Waiting or using Guard before the warning left Nova at zero. With immediate inputs, Attack → Shatter Blow → Tether still stopped all 12 in each case. Neither group could lead with Tether. The updated prompt withheld that order.
- If Zeke also took a Basic when time allowed, he got it in before the shorter warning in six of 12 immediate trials. The stopping plan produced eight vents and four Breaks. The reverse produced six wedges and six Breaks. With normal refill he acted early in all 12, and ten of the stopping attempts became Breaks.
- To test a spent bank legally, Nova used the first affordable skill on her next turn during the warning. Kick broke Stability in ten of 12 immediate trials. The other two bursts fired. Cryo Vent alone let all 12 bursts fire. When Zeke followed its Opening with Shatter Blow, all 12 wedged and got a hit through. The [existing rule](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/WardenLockOn.kt) recognizes Nova’s Opening. Tether is one of several ways to lead. Keep the example simple and preserve that discovery.
- Replayed the separate 5b script which acts with ready crew before the warning. With only Basics and fallback healing, the first burst fired in 12/12 on 5c timing, 8/12 with normal refill and 10/12 with the shorter opening. Ignoring the warning let it fire 12/12 on each. All three 72-fight panels ended in victory. The test party could already win without mastering the combinations.

## Hint checks and limits

Before the first warning, test “Nova · Attack to build Momentum”, then “Save Momentum for Arc Tether”. The second line accommodates one or two earned pips. During the warning, show the build sequence at zero when charging is still feasible, name Shatter Blow → Arc Tether for the stop and add “Tether first weakens it” only while both skills and portraits are ready and the enemy gauge is at most 65%. Then switch to the appropriate follow-up or fallback. The 65% display cutoff is experimental. A hint describes a choice now and cannot guarantee completion after a delay.

The controller tests checked availability and the generated text. The [Android screen](../../app/src/main/java/com/example/starborn/feature/combat/ui/CombatScreen.kt) currently caches threats without turn gauges. A future implementation needs to update on readiness changes, place the pre-warning cue, align Inspect and check [two-line phone warnings](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/combat/AuthoredEncounterPanel.kt) and desktop auto-selection. No UI was installed or observed. Validate readability, flicker and the gauge transition with human inputs.

## Evidence and next decision

The local archive is `playtests/artifacts/momentum-5d-328/`. The frozen Launch Bay save and both-at-one economy copy are byte-identical to 5c and 5b. Using the same JDK 21 unit test classpath, `tempo.py` compiled the timing copy, `probe.py` adapted the 5c controller driver, and `hint_changes.py` supplied the experimental resolver. `cues-match` reproduced all 216 5c records on every original field. `cues-zero` used normal refill. `fast-*` used the shorter opening. `final-*` repeated those 1,080 trials with the wording adjustment. `fixed-*` used the original 5b driver. These are repeated simulations on the same seeds. Run the [comparison](../../scripts/compare_warden_window.py) from the repository root.

```sh
python3 -B scripts/compare_warden_window.py playtests/artifacts/momentum-5d-328
```

**Discuss next.** Compare seed 29 at natural and matched entry conditions through Silent Shore, Vale and Silence before deciding prices. Preserve the 5b losses and separate stress timeouts. This pass did not rerun the campaign. If approved, ship the Loader, Security Post, Warden and cost explanations together with the prices in one later build. Recheck the original shield drill and the actual phone routes before the fresh demo. The directed review from Hank can continue on unchanged 328 by agreement.
