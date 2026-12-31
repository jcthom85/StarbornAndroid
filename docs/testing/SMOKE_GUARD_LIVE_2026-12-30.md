# Phase 4q · Playable Smoke Bomb

December 30, 2026 · [Living roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [4o playable reference](CONTROL_HIT_2026-12-30.md) · [4p experiment](SMOKE_GUARD_2026-12-30.md)

**Decision.** Jason approved converting Smoke Bomb as tested, including the loss of the standalone shield. He also asked that it make sense as a smoke bomb. Nova now drops smoke around herself when she Guards. Guard absorbs part of a hit that lands. Smoke helps an attack miss her entirely. That can also spare her the damaging attack’s hard control under the 4o rule. She can still be hit. Enemies keep their accuracy against her teammates.

## What changed

- The [catalogue](../../app/src/main/assets/skills.json) retains `nova_smoke_bomb` as a permanent passive. The level-four reward says “Smoke Bomb · Guard upgrade”. The description in Nova’s details explains how to use it. The tested late route has seven commands instead of eight. This is an earned route, without every optional purchase.
- The [processor](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatActionProcessor.kt) applies +15 Evasion for two of Nova’s own turns on her own Guard, including during Silence. Guard retains its +20 defense and two turns of protection. Repeating refreshes the bonus. No standalone command, Shielded grant, cooldown, extra tap or new Momentum reward. The Kinetic Bracelet still grants its existing point. Construct and other actors’ Guards do not create smoke.
- The [shared controller](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/viewmodel/CombatController.kt) uses the existing smoke sound instead of playing two cues. One banner identifies the action and its benefit. The Android portrait gets a brief plume without pausing combat. Reduced motion and disabled flashes suppress the plume. The status details retain the separate defense and evasion values. Desktop uses the shared banner, cue and status feedback.
- The unlock, AP tree costs and requirements, save format and progression version are unchanged. The older tree omits active-command metadata for passive records. This also corrects how that tree describes Plasma Burst. Pickpocket Master and Shadow Escape still require Smoke Bomb. No other gameplay values changed.

## Comparisons

Each row uses the same 16 seeds. The original reuses seed 17 for the opening nine fights. The varied panel uses each assigned seed from the start. The two panels overlap. Each result carries HP, loot and supplies forward.

| Campaign | Credits | Encounters | Combat items | Crew KOs | Nova decisions under Silence |
|---|---:|---:|---:|---:|---:|
| Original · 4o choices, 4p unused, 4q unused | 15/16 | 425 | 514 | 8 | 26 |
| Original · 4p and 4q Guard once | 16/16 | 432 | 558 | 5 | 60 |
| Varied · 4o choices, 4p unused, 4q unused | 15/16 | 432 | 507 | 14 | 28 |
| Varied · 4p and 4q Guard once | 16/16 | 432 | 555 | 5 | 56 |

**Against 4o.** Keeping the existing decisions reproduced the original seed 79 Compliance Avatar defeat and the varied seed 29 Ascended God defeat. Both all-credits assertions remain red. The only differences from 4o were removal of the command from 345 / 352 encounter lists and 26 / 28 otherwise affordable lists during Silence. The same combat events, HP and supplies confirm that the upgrade did nothing until Nova chose Guard.

**Against 4p.** All 128 continuous reports and event files matched byte for byte, including the two campaigns using Guard. The runner uses the real catalogue and processor, with the 4p mock removed. The same defensive strategy responded once at the first eligible warning, Silence or HP at or below 75%, after recovery priorities. All defensive campaigns finished unassisted. Ordinary Guard in 4p also cleared both panels and used 11 / 7 fewer items. The strategy explains the extra clears. Retain the 4p caution about trading away interrupts at Silent Shore.

| Isolated replay from an earned arrival | Original | Varied |
|---|---:|---:|
| Reference starts checked | 329 | 336 |
| One upgraded Guard, wins / eligible starts | 190/190 | 202/202 |
| Repeat upgraded Guard, wins / eligible starts | 189/190 | 201/202 |

Across 1,449 isolated replays, all 784 single and repeated Guard records matched the prototype exactly. The 665 original decisions matched after removing the retired command from blocked lists. Both repeated-defense losses are the same seed 79 Avatar fight. The single defense left Nova free to follow up with Arc Tether. This remains a timing choice.


## Verification

- [Guard fixtures](../../app/src/test/java/com/example/starborn/domain/combat/SmokeGuardTest.kt) exercise ownership, stale command rejection, all Momentum balances, a teammate’s Guard, Construct, repeated use, personal expiry, accessories and a missed Tide while Silenced. The [runtime tests](../../app/src/test/java/com/example/starborn/feature/combat/OpeningCombatRuntimeTest.kt) cover crossing level four through victory, skipping over it through exploration XP, AP retention and restored ownership. The old World 4 assertion expected an active command. It now checks the retained talent and the shorter list.
- The [older AP tree test](../../desktopApp/src/test/kotlin/com/example/starborn/desktop/DesktopSkillTreeIntegrationTest.kt) checks both dependent nodes with and without Smoke Bomb. The [device checks](../../app/src/androidTest/java/com/example/starborn/SmokeGuardDeviceTest.kt) stage the decision on an isolated Android emulator, reload each quicksave twice and tap the real Guard button. The fixtures use level three before unlock, level four after unlock and an older version-0 owner migrated to version 1. The older fixture also uses 135% type, high contrast, large touch targets and disabled flashes.
- The first large-text screenshot showed the actor and detail clipped by the fixed notice area. Putting “Smoke Bomb” on the first line and “Guard · +15 Evasion · 2 turns” below kept both lines inside the notice. A second large-text capture exposed a duplicate popup over the status icons when flashes were disabled. Suppress that popup and keep a single banner. At normal settings the plume stays within Nova’s portrait. The command still takes one tap.
- All 333 selected JVM checks passed after correcting the World 4 assertion. Both older defensive test drivers now choose Guard when they would have tried the retired skill. In two additional passing audits, all 60 Foundry fights won and 3,575 of 3,580 World 1 fights won. The five delayed-input Iron Warden losses match the December 29 audit by build, policy and seed. All 240 World 1 defensive runs won. These checks are separate from the 4o and 4p panels.
- All 51 shared runtime checks passed. The first desktop run passed 37 of 38. One snack test could not load a generated enemy AI class during an overlapping rebuild. A fresh runtime build and separate rerun passed that class’s four tests plus the four tree and migration checks. A Kotlin incremental cache failure required a full runtime compile. Android packaging rejected a Compose early return, which was replaced by an explicit branch. The regular Playtest APK and isolated instrumentation build both assembled. The three Guard tests passed on the final isolated build. Twenty related Android regressions passed before the duplicate-popup cleanup.
- These are automated and staged checks. No player save was overwritten. Actual January 1 saves, physical-device feel, sound quality and unaided recognition remain open. The campaign comparison used the real processor and controller. Later visual changes affected the banner and portrait only.

## Reproduce the comparison

The [runner](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt) now uses the [same decisions](../../app/src/test/java/com/example/starborn/domain/playtest/SmokeGuardTrial.kt) with the playable rules. For the old active command and the original mock, retain the source snapshots in the 4p archive. Run from the repository root with both prior evidence directories available. Inspect the two expected failures before accepting the comparison.

```sh
export LINK_CAMPAIGN=passive
export CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191
out=$(mktemp -d)
for panel in baseline varied
do
  for mode in idle upgrade
  do
    CAMPAIGN_MISS_AUDIT=$panel SMOKE_GUARD=$mode ./gradlew :app:testDebugUnitTest --rerun --console=plain \
      --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison' || echo "Check $mode-$panel"
    cp app/build/test-results/testDebugUnitTest/*LegalRouteCampaignRunnerTest.xml "$out/$mode-$panel.xml"
    cp -R "app/build/reports/smoke-$mode-$panel" "$out/$mode-$panel"
  done
done
python3 -B scripts/compare_smoke_guard_live.py "$out" playtests/artifacts/smoke-guard-327 playtests/artifacts/control-hit-327
```

Local evidence including screenshots, raw campaign traces, test logs, [comparison script](../../scripts/compare_smoke_guard_live.py), source snapshots and checksums is archived at `playtests/artifacts/smoke-guard-live-327/comparison.tar.gz`.

## Review with Jason

I recommend keeping the tested values. The main benefit is one understandable defensive action that works during Silence and removes a command from the drawer. A second Guard still costs an offensive turn. For a possible 4r, agree first on an observation-only pass through Tune World’s unlock, the four voices, credits and postgame reload. No subsequent phase has started.
