# Hold the Stars | Control reliability and the Anchor

December 30, 2026 · Phase 4k · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Phase 4j](STASIS_2026-12-30.md) · [Option B](../design/COMBAT_ECONOMY_AND_SOURCE_ARTS_OVERHAUL.md)

**Recommendation for Jason.** Make it clear when a target can be stopped before asking the player to spend Momentum. Keep Stasis at a two-pip minimum and one lost opportunity. Hold off on repair suppression. The Droid’s earliest repair after a saved Stasis came on its sixth subsequent action. A short block would miss it. A persistent block could turn the Anchor into a special rule for one optional enemy.

This was an observation pass. Link stays at 20%. Gameplay, UI, saves, balance and content remain unchanged. No suppression prototype was built.

## What the player can know

On an isolated Android emulator I staged the same two-pip decision against Ascended Vale twice, changing only the remaining boss protection from zero to two. The complete unmerged Compose accessibility trees for the two ability screens matched. Both offered an enabled Stasis with Freeze and Stun. The confirmation showed the target and HP, with no protection warning. The protected cast spent both pips and reduced HP from 3,110 to 3,068. Neither status landed. The action banner showed the overcharge bonus. This is a staged UI observation, with no claim about player comprehension.

The issue reaches beyond Stasis. The ordinary driver made 1,032 crew control attempts counted per target over the 121 main-route starts. In 123 the target survived under boss protection. These came from System Crash (51), Arc Tether (49) and Overload Fists (23). Damage and other effects can still justify these choices. Do not disable the whole skill.

On the first affordable Stasis policy, protection blocked three of 50 main-route casts. On seed 179 the Fractured Command warning was still pending after Nova spent two. On seed 29 the hint highlighted an Opening bonus. On the early saving policy, both Stasis and Wave spent three on protected Vale on seeds 41 and 151. The selected target hints gave no notice of protection. These are separate strategies with repeated starts.

## Matched control and identity

The [observer](../../app/src/test/java/com/example/starborn/domain/playtest/ControlAudit.kt) records the target before the command, status applications in that command and subsequent events. Neither targeting nor command selection reads the observer. All eight strategies combined yielded 7,800 crew skill contacts requesting hard control, including secondary targets. Of these, 516 killed the target, 932 left a protected survivor and 6,352 applied control. There were zero logged misses among these contacts. Stasis had 271 casts, with 257 applying both statuses, nine kills and five protected survivors. Application alone does not establish that another action was lost.

| Main route, same saved decision | Stasis | Blast Wave |
|---|---:|---:|
| Early casts | 119 | 119 |
| Focused target killed | 4 | 5 |
| Survived under protection | 2 | 2 |
| Preparing an action | 25 | 25 |
| Already recovering from interruption | 13 | 12 |
| Already under control | 11 | 11 |
| Already broken | 4 | 4 |
| None of the above | 60 | 60 |
| Additional enemies receiving control | 0 | 97 of 99 |

Rows from kills through “None of the above” classify each focused target once in order. Among the 60 remaining targets per skill, the first subsequent logged event for 33 was a Freeze or Stun skip in each group. Other events included overlapping crew control, expiry and scripted interruptions. Do not count an interruption, its recovery and two status icons as separate turns.

When deliberately waiting for damaging warnings, both skills still interrupted 75 of 80, killed four and triggered one phase change. Wave also applied control to 61 of 68 additional targets. It beat Stasis on focused damage on 100 of the 119 early casts and left 114 Openings. No matched early or warning target had positive status resistance, Guard or Brace. The Anchor’s distinct benefits in fixtures rarely have a chance to matter here. A timing hint would improve decisions but would leave that identity question open.

### Does the Droid justify a new rule?

The [Anchor Chamber](../../app/src/main/assets/rooms.json) calls Stasis the intended counter. The Hunter-Killer is optional. Each early policy made 15 comparison casts from 16 earned copies. All 15 in each group showed a Freeze or Stun skip first. In both groups the first actual enemy reply was Titan Stomp 13 times and a non-skill action twice. Neither included a repair.

Both groups logged 21 repairs in 12 fights. Counting queued Droid actions after the cast and excluding skipped opportunities, the first repair came between actions 6 and 19 for Stasis and 6 and 20 for Wave. Even the seven first-affordable Stasis casts had no repair among their next five enemy actions. These observations cannot predict a deliberately late cast. The Droid gives no qualifying windup for repair. The asset list assigns Nature Heal only to this enemy. Other enemies’ group healing is a different design question.

Saved Stasis still won 9/16 versus Wave’s 7/16 and spent 155 items versus 131 across all attempts. Stasis dealt 30 more focused damage in total over 15 casts. Treat the two extra wins as a reason to preserve this check. They do not demonstrate a unique repair counter or a player win rate.

## What the shared rules affect

The [catalogue diagnostics](../../app/src/test/java/com/example/starborn/domain/combat/ControlReliabilityTest.kt) use real skill and status definitions with durable synthetic targets. They cover explicit applications of a turn-skipping status or Silence, including aliases. Records in the catalogue do not imply every skill is currently obtainable. The tests record disputed behavior so a future fix can change it.

| Probe | Progression 0 | Progression 1 |
|---|---|---|
| Forced blind miss, control still applied | 10/10 crew, 21/21 enemy | 10/10 crew, 21/21 enemy |
| Two protected boss turns remaining, control applied | 10/10 crew | 0/10 crew |
| 100% status resistance, control applied | 10/10 crew, 22/22 enemy | 0/10 crew, 0/22 enemy |
| Mixed Wave, one hit and one evade | Both stunned | Both stunned |
| 50 shock resistance, Short blocked | All eight Short skills | All eight Short skills |

- **Scope.** Crew records are Arc Tether, Overload Fists, Orion’s Stasis Field, System Crash, Blast Wave, Signal Jammer, Pulse Grenade, Slide Kick, Stasis and Tune World. Enemy records include Titan Stomp, Compliance Beam and Command of Silence. Roar of the Source has no damage roll and accounts for the extra enemy resistance case. Preserve such status-only actions.
- **Why versions differ.** The [processor](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatActionProcessor.kt) can omit the source of a legacy status. The [engine](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatEngine.kt) then lacks the hostile relationship used for protection, resistance and Brace. Shock’s Short filter runs separately. The [restored controller check](../../app/src/test/java/com/example/starborn/feature/combat/OpeningCombatRuntimeTest.kt) also reproduced the difference on the Compliance Avatar at one and two turns. Standalone boss protection begins on control expiry and counts down on the boss’s turn ends. This differs from authored recovery after interruption.
- **Miss versus immunity.** Damage can log a miss while the status pass still visits that target. At synthetic 100% freeze-element resistance, raw damage was zero but the hit logged one HP, no immunity flag and both statuses. Status resistance is separate. A rule based only on positive damage could mishandle immunity and non-damaging abilities.
- **The two statuses do different work.** In 64 paired synthetic seeds at 50% status resistance, Stasis applied both 18 times, Stun alone 27, Freeze alone six and neither 13. Wave applied Stun 24 times. These are sample counts. Separate rolls can help Stasis land at least one. Brace stopped Wave’s Stun while Freeze still worked. Stun can qualify a target for Rend where Freeze alone cannot. Keep both for now. They expire together and normally deny one opportunity.

## Proposed sequence for discussion

1. **First, pre-spend feedback only.** Show deterministic protection on the affected target where the player decides, such as “Recovering · control blocked”. Keep damage, Openings and valid group targets available. Avoid adding a tap. Ensure the warning matches the active rules, including version 0. Check the existing two-pip preview, three-turn effective cooldown and four-turn base description together.
2. **Then isolate any rules change.** I favor the same boss protection on both progression versions and a hit requirement per target for damaging hard control on both sides. Evaluate these separately, including enemy misses, multi-target skills, Stun versus Brace, Short, Warden and Beast exceptions, returning profiles and early combat. A blanket source change could alter unrelated debuffs. Recheck the supply margin and seed 79 before accepting either change.
3. **Keep the Anchor question open.** Test whether players can identify a reason to choose focused Stasis over Wave. If repair timing still looks promising, first observe late casts using visible cues without changing gameplay. No new meter, duration increase, boss bypass or repair prototype is recommended now.

## Evidence and reproduction

All 16 continuous reports and 425 encounters matched 4j. Credits stayed at 15/16. The campaign test still reports seed 79’s first-attempt Deep Tear defeat as a failure. All 1,096 isolated results matched every original field. The [comparison](../../scripts/summarize_control_reliability.py) also checks the 4j controls against playable Link. All 321 selected JVM checks and the [Android check](../../app/src/androidTest/java/com/example/starborn/StasisControlDeviceTest.kt) passed separately. No personal or January 1 returning profile was opened. The emulator used a separate application ID. Standard Playtest APK outputs were rebuilt without installation.

Use JDK 21 and the archived 4i and 4j panels. Preserve the campaign failure. Save the separate regression XML before running another Gradle test task. The local archive at `playtests/artifacts/control-reliability-327/comparison.tar.gz` includes the selection in `verify.sh`, raw reports, diagnostic XML, test sources, Android frames and logs.

```sh
out=playtests/artifacts/control-reliability-327
mkdir -p "$out/panel" "$out/regression"
./gradlew :app:testDebugUnitTest --rerun --tests '*ControlReliabilityTest'
cp app/build/test-results/testDebugUnitTest/*ControlReliabilityTest.xml "$out/regression/"
CONTROL_AUDIT=1 STASIS_PANEL=1 CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191 \
  ./gradlew :app:testDebugUnitTest --rerun --tests '*LegalRouteCampaignRunnerTest.compareStasisFromLinkCampaign'
cp app/build/reports/link-campaign/stasis-reference-*.json app/build/reports/control-audit/*.jsonl "$out/panel/"
python3 scripts/summarize_control_reliability.py "$out" playtests/artifacts/stasis-327/panel playtests/artifacts/link-passive-327/panel
```
