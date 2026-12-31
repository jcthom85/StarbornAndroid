# Hold the Stars | Control protection before spending Momentum

December 30, 2026 · Phase 4l · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Phase 4k baseline](CONTROL_RELIABILITY_2026-12-30.md) · [Stasis comparison](STASIS_2026-12-30.md)

**Recommendation for Jason.** Keep the warning and leave the combat rules alone for now. A protected target can still take damage, lose Stability or yield an Opening bonus. Players can make that trade without an extra tap. Keep Stasis at a two-pip minimum and one lost opportunity, and Link at 20%. No repair suppression was prototyped.

## What players see

- **Before choosing.** A protected boss gives Stasis the line “Recovering · Freeze & Stun blocked”. A skill that only stuns says “Stun blocked”. The [shared presentation rule](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/presentation/CombatIntentPresentation.kt) checks explicit enemy statuses, including aliases. It covers all ten crew control records from 4k, including Short and Silence. It ignores dead targets, unrelated skills, ordinary recovery after an interruption and speculative resistance rolls.
- **Mixed groups.** The ability list names the protected enemy before an area skill can fire. The direct targeting prompt names protected enemies before the tap. The one-handed bar follows the highlighted target. Cycling to an unprotected enemy clears the warning. Existing damage, cost, targeting, cooldown and tactical hints stay available.
- **Android.** The warning appears in the [ability drawer and inline details](../../app/src/main/java/com/example/starborn/ui/dialogs/SkillsDialog.kt) and [targeting UI](../../app/src/main/java/com/example/starborn/feature/combat/ui/CombatScreen.kt). The compact Use and one-handed confirm buttons carry the warning in accessibility state descriptions. No additional dialog or confirmation was added.
- **Desktop.** The [skill list and targeting prompts](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopCombatScreen.kt) use the same rule for clicks and number keys. The desktop regression suite ran. Direct screenshots of protected targets were taken on Android only.

## Comparison with Phase 4k

The original policy never reads the warning to pick an action. All original campaign and isolated trace fields matched, including damage, cooldowns, supplies, command order, status events, tactical hints and subsequent Droid actions. The separate campaign assertion still fails for the known first-attempt defeat at Deep Tear on seed 79. No retry was substituted.

| Measure | Phase 4k | Phase 4l |
|---|---:|---:|
| Continuous campaigns reaching credits | 15/16 | 15/16 |
| Campaign encounters | 425 | 425 |
| Isolated encounters resolved | 1,096 | 1,096 |
| Crew control attempts counted per target | 7,800 | 7,800 |
| Protected survivors | 932 | 932 |
| Protected lethal hits | 25 | 25 |
| Early Stasis / Wave wins against the optional Droid | 9 / 7 | 9 / 7 |

The [observer](../../app/src/test/java/com/example/starborn/domain/playtest/ControlAudit.kt) evaluates the preview against each pre-command snapshot. The warning identified all 957 protected contacts and none of the other 6,843. This includes 420 Arc Tether, 349 System Crash, 181 Overload Fists, five Stasis and two Blast Wave contacts. A lethal hit cannot be known at selection time. There were 416 protected contacts with a separate tactical hint. The original 123 protected survivors under the ordinary main-route policy are included. These are repeated scripted decisions across eight strategies. The counts establish coverage, not how often players would read or act on the warning.

## Phone and save checks

The [emulator tests](../../app/src/androidTest/java/com/example/starborn/StasisControlDeviceTest.kt) used a separate package, isolated storage and staged fights. The current profile showed the warning at two and one remaining boss turns, cleared it at zero and restored it when protection returned. The protected cast spent two Momentum, dealt damage and applied neither status. Device damage varies with unseeded rolls. The seeded comparison above is the damage control.

In a mixed test formation, cycling from Vale to the Hunter-Killer cleared the warning. Stasis then hit only the Droid and applied both statuses. Blast Wave spent once, damaged both and stunned only the Droid. Direct tapping retained its existing commitment point. These formations isolate target selection and do not alter authored encounters.

At 150% text the initial layout clipped the confirmation button even though a semantics click worked. The warning now uses the drawer space above the fixed dock. A screenshot confirmed a full 48 dp button on the tested emulator. The test also checks the visible label, a minimum height of 40 dp and a touch click. The expanded panel can overlap part of the underlying enemy readout while aiming. The target panel repeats the name and HP. No player comprehension, TalkBack listening or physical Pixel test is claimed.

**Important qualification to 4k.** Directly restoring a raw version 0 state in the test harness still bypassed protection and correctly showed no warning. A separate synthetic version 0 quicksave went through [Android’s normal load path](../../app/src/main/java/com/example/starborn/di/AppServices.kt). It [migrated to version 1](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/session/LegacyCrewProgression.kt), retained Stasis, displayed the warning and spent two Momentum without applying either status. The normal slot, autosave and import paths also call the migration in code. Only the quicksave was exercised end to end here. This reduces the case for changing raw version 0 combat. Keep actual January 1 saves on the release checklist. No personal profile was opened.

## Next discussion

The open question is whether damaging attacks that miss should still apply hard control to that target. The 4k forced misses exposed the issue on both sides. None of the observed 7,800 crew contacts missed. Enemy attacks and earlier encounters are outside that count. I recommend measuring those first, with special attention to mixed hit/evade results, equipment evasion and whether a miss removes an actual turn. Preserve status-only abilities and encounter exceptions. Discuss scope before any rule change. Keep the optional Droid separate and hold repair suppression.

## Verification and reproduction

All 322 selected Android JVM checks, 51 shared runtime tests, 33 selected desktop tests and 19 Android emulator checks passed. The emulator total includes 18 UI and runtime checks plus the separate quicksave check. Standard Playtest APK outputs were rebuilt without installing them. The only reported campaign failure is the retained seed 79 defeat.

With JDK 21 and the archived 4j and 4k panels, run the campaign separately from the passing checks. Retain the expected failure and then run the [comparison](../../scripts/check_control_feedback.py).

```sh
CONTROL_AUDIT=1 STASIS_PANEL=1 CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191 \
  ./gradlew :app:testDebugUnitTest --rerun --tests '*LegalRouteCampaignRunnerTest.compareStasisFromLinkCampaign'
out=playtests/artifacts/control-feedback-327
mkdir -p "$out/panel"
cp app/build/reports/link-campaign/stasis-reference-*.json app/build/reports/control-audit/*.jsonl "$out/panel/"
python3 scripts/check_control_feedback.py "$out/panel" playtests/artifacts/control-reliability-327/panel playtests/artifacts/stasis-327/panel
```

Local evidence in `playtests/artifacts/control-feedback-327/comparison.tar.gz` includes the panel, XML, Android screenshots and semantics, build and test logs, source snapshots and the change from 4k. Preserve the 4k archive as the comparison point.
