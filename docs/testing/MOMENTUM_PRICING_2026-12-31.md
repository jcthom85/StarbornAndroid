# Phase 5b · Nova’s first Momentum spend · December 31, 2026

**Keep 328 intact. Take Kick alone forward for review.** A one-Momentum minimum for Hydraulic Kick ended the long alternation and preserved both Warden responses. Requiring one for Arc Tether too blocked the unscouted Loader tutorial. The Kick-only candidate also exposed a loss at Silence when the script deliberately used Openings. Review that loss before changing the game.

[Living roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Phase 5a control](ALLY_OPENING_2026-12-30.md) · [Price rules](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/SkillEconomy.kt) · [Analysis](../../scripts/compare_momentum_prices.py)

## What changed in the tests

The control was the source tagged `v1.3.244-private-beta` at `a66a9c31`. Two copies of SkillEconomy compiled outside the project source sets ran only on the JVM test classpath. Move just Kick or both Kick and Tether from group zero to group one under Spend.ATTACK. A one-pip **minimum** still spends the whole bank. Damage, effects, cooldowns, healing, enemies, equipment, supply rules and every other value stayed fixed. No production edit, app install, Play submission or save migration.

We used the two [5a scripts](../../app/src/test/java/com/example/starborn/domain/playtest/AllyOpeningTrial.kt). Ordinary follows the existing priorities. Opening substitutes a Basic for a legal zero-pip attack against an ally’s marked target if nobody is preparing a move. Both use the same recovery and Guard rules. We checked the same progression, gear, purchases, rest stops, opponents and seeds. HP and supplies carried forward. Actual choices and subsequent rolls can diverge.

Sixteen seeds repeated across each cell. Original starts use seed 17 for the first nine fights. Varied starts use the campaign seed throughout. Each run reached all 27 encounters, including the planned retreat. Wins include all 30 main quests, credits and end-save reload. Failed finales remain in the totals. These are scripted comparisons with overlapping starts. There were no human sessions or phone checks.

## Continuous main campaign

| Start | Strategy | Minimum of one | Credits / 16 | Nova Basics / commands | Basic share | Crew actions | Items | Fights with a crew KO |
|---|---|---|---:|---:|---:|---:|---:|---:|
| Varied | Ordinary | Neither | 16 | 373 / 3,762 | 9.9% | 10,839 | 555 | 5 |
| Varied | Ordinary | Kick | 16 | 1,032 / 3,625 | 28.5% | 10,425 | 511 | 4 |
| Varied | Ordinary | Both | 15 | 1,594 / 3,500 | 45.5% | 9,980 | 549 | 9 |
| Varied | Opening | Neither | 16 | 780 / 3,387 | 23.0% | 9,712 | 458 | 1 |
| Varied | Opening | Kick | 15 | 1,099 / 3,434 | 32.0% | 9,804 | 470 | 4 |
| Varied | Opening | Both | 15 | 1,594 / 3,500 | 45.5% | 9,980 | 549 | 9 |
| Original | Ordinary | Neither | 16 | 380 / 3,736 | 10.2% | 10,780 | 558 | 5 |
| Original | Ordinary | Kick | 16 | 1,011 / 3,603 | 28.1% | 10,370 | 511 | 4 |
| Original | Ordinary | Both | 16 | 1,547 / 3,463 | 44.7% | 9,909 | 551 | 9 |
| Original | Opening | Neither | 16 | 760 / 3,379 | 22.5% | 9,677 | 452 | 1 |
| Original | Opening | Kick | 15 | 1,070 / 3,403 | 31.4% | 9,746 | 472 | 4 |
| Original | Opening | Both | 16 | 1,547 / 3,463 | 44.7% | 9,909 | 551 | 9 |

Both at one leaves no eligible zero-pip skill to replace. Its two strategies yielded identical traces. Count each loss once when reasoning about risk. A shorter defeat also reduces action totals. The control with deliberate Openings had the fewest KO fights and used the fewest items on both starts. Improving how we teach the current rules remains a credible alternative.

### What changed for Nova

| Varied ordinary runs | Current | Kick only | Both |
|---|---:|---:|---:|
| At least four Nova commands and no Basic / eligible fights | 185 / 357 | 1 / 374 | 0 / 365 |
| Longest consecutive zero-pip Tether or Kick sequence | 19 | 1 | 0 |
| Basics followed by a spend on Nova’s next command | 295 | 803 | 1,232 |
| Missed Basics at zero that still earned one | 31 / 31 | 78 / 78 | 143 / 143 |
| Zero-pip Tethers or Kicks during warnings / all zero-pip uses | 316 / 2,531 | 188 / 1,171 | 0 / 0 |
| Immediate interrupts by those skills at zero against a preparing target | 103 | 102 | 0 |
| Crew interruptions / preparations | 284 / 1,205 | 302 / 1,119 | 306 / 1,250 |
| Tether / Kick casts at all prices | 1,365 / 1,284 | 1,217 / 324 | 284 / 343 |
| Blast Wave casts / fights with multiple Waves | 26 / 2 | 128 / 11 | 234 / 35 |
| Stasis casts | 0 | 9 | 42 |

Kick alone made a weapon attack useful without removing the instant counter. The script still used Tether often, including 983 zero-pip uses without a warning. In the last 12 fights of each varied ordinary run, Kick use fell from 626 to 19 across the panel. The script often buys Bolt and prioritizes it. Check whether people still value Kick against protection. Do not infer a need to buff its damage from these choices.

## Early access and teaching

**Loader.** The ordinary campaign scouts the relay and runs without guided input. Four opening route checks, including the direct bypass, passed at every price. The [guided Controller test](../../app/src/test/java/com/example/starborn/feature/combat/OpeningCombatRuntimeTest.kt) caught what those runs missed. After Jed’s Prybar Pin, the lesson requires Tether. Scouting starts Nova with one, and all 20 scouted starts per arm passed. Without scouting she has zero. Both at one made Tether unavailable in 20/20, with Attack disabled and no skip. Current and Kick-only passed all 20. This is a progression blocker in the prototype. Preserve the choice to go straight in.

**Momentum.** The [normal Jed lesson](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/presentation/CombatTutorialCopy.kt) teaches Shock and Stability. [Attack and Opening labels](../../app/src/main/java/com/example/starborn/feature/combat/ui/components/CommandPalette.kt) and the pips signal gains. The direct blocked-hit lesson belongs to the legacy workshop drill. The [Momentum & Burst card](../../app/src/main/assets/tutorial_scripts.json) triggers at [Server Airlock after MQ01](../../app/src/main/assets/events.json). The recorded main route reached the orbital dock without visiting the server_room node. The player can miss the explanation.

**Security Post.** The actual Lockdown Bulwark brief names Kick, then releases control. Nova began at zero on all 16 varied ordinary starts here. Current Nova opened with Kick every time, Kick-only Nova opened with Tether, and both-at-one Nova opened with Attack. All three cleared the encounter. The legacy drill also passed as its blocked Basic already funds Kick. A one-pip Kick needs a clear instruction at Security Post.

**Agreed direction, pending placement.** Use the first freely chosen Attack after the guided sequence to connect the button, the lit pip and an affordable ability. Suggested line for review — “Attack builds Momentum. Spend it on abilities.” Explain the scouting bonus where earned. Keep the later tier details. Check for an actual opportunity to act on both Loader routes. Avoid interrupting Jed or obscuring the Break reward. Test unaided understanding separately.

## Warden and the final stretch

- **First shield lock.** The standard [Warden comparison](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt) failed the vent assertion with both at one. The approach includes a Dampener fight, so we also froze the control’s earned Launch Bay save and reused it under all three prices. Six seeds × two intel states × six plans per price. Current and Kick-only produced identical 72-row results. Zeke first vented 12/12, including another 12/12 on the late plan. Nova first wedged 10/12, with two Stability breaks. With both at one Nova had zero for every attempted first-lock Tether. No vents or wedges occurred. All 72 battles still ended in victory under the fallback actions.
- **Continuous Warden cost.** In varied ordinary campaigns the three prices consumed 9 / 19 / 33 items at the Warden. Incoming damage was 705 / 2,100 / 3,296. Keeping a response legal does not mean the script takes it. On seed 17 Kick alone opened with Tether, then Attack, then Kick. The current script used Kick then Tether.
- **Titan to Avatar.** Varied ordinary Titan items were 68 / 76 / 58. The crew reached the Avatar with 196 / 224 / 224 supplies in aggregate. On seed 79 the current and Kick-only ordinary crews left the Avatar with seven and 13 supplies. Under the Opening policy they left with one and 11. All won. Keep the older loss under different Guard rules separate.
- **Seed 29.** Every failed main campaign lost to Silence. With Kick alone the Opening strategy lost on both starts. With both at one the varied start lost under both identical strategies. Each loss reached Silent Shore with 14 supplies and spent all 14. Vale took out Orion on the Kick-only path and Orion plus Gh0st on the both-at-one path. On the varied start the current Opening crew brought 19 to Silent Shore, spent ten and reached Silence with six. Kick-only ordinary brought 17, spent ten and reached Silence with four. Both won and used all their remaining stock. These traces show where the margin disappeared. They do not isolate whether the deciding factor was earlier inventory, the fight itself or the later choices.

## Verification and reproduction

The 12 cells contain 192 runs and 5,184 encounters before repeats. The 64 current campaigns matched all 192 archived 5a summaries, events and command traces byte for byte. Repeated all 64 Kick-only runs and 32 both-at-one ordinary runs. All 288 repeated files matched, including losses. Both-at-one Opening also matched its ordinary counterpart. Original failing assertions remain recorded.

The 11 focused checks per rule included both tutorial fixtures, solo Loader, tutorials off, the shield drill, Admin briefing, four opening paths and Warden. Current and Kick-only passed all 11. Both at one failed the two Jed tests and Warden. Additional observation copies recorded each blocked command and continued the seed sweep separately from those assertions.

The separate 252-fight recovery stress checks per rule used the 5a dock and arrival fixtures on seeds 41, 79 and 113. All rejected-command counts were zero. Current reproduced the archived file exactly. Current / Kick only / both gave 226 / 229 / 231 wins, 24 / 20 / 20 Deep Tear defeats and 2 / 3 / 1 five-minute Silence timeouts. The timeout assertion remains open for every rule. Kick-only timeouts were protection and precision with save-cast, and unspent with first, all seed 113. The setup also traversed main and optional routes to credits for each price. The isolated fights are separate from the continuous totals and have different tactics.

Local evidence lives under `playtests/artifacts/pricing-328/`. The control panel names, seed list and Gradle command follow [5a reproduction](ALLY_OPENING_2026-12-30.md#reproduction). Use a fresh output directory. Local `price.init.gradle` captures the test classpath, `compile.py` builds the two isolated copies, and `start.sh` runs the cells. For each extra rule prepend only its classes to the debug unit test classpath. Record even failed runs. Save `passive`, `events` and `commands` JSON under `<arm>/<policy>-<panel>/`. Use the same input for the repeat folders specified in the analyzer. Focus, probe, fixed and stress folders preserve the additional checks. Run the audit from the repository root with assertions enabled.

```sh
python3 -B scripts/compare_momentum_prices.py playtests/artifacts/pricing-328 playtests/artifacts/ally-opening-327
```

**Discuss next.** Hold the playable build. Compare current and Kick-only at matching seed 29 entry conditions through Silent Shore, Vale and Silence, retaining natural arrivals as controls. Check the Security Post instruction and Warden response cost. Decide whether to change Kick or teach the existing rules first. No new price, tutorial edit or follow-up experiment is approved by these results.
