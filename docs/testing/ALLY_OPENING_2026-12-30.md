# A Basic on an ally’s Opening · Phase 5a · December 30, 2026

**Keep the current build as the control.** Nova spent less time alternating Arc Tether and Hydraulic Kick and the party finished faster on every paired campaign. The Iron Warden shows why a player might still choose Tether. Both outcomes are worth preserving. No gameplay values changed.

[Living roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [4t review](NOVA_KIT_2026-12-30.md) · [4s control](TUNE_WORLD_CREW_2026-12-30.md) · [Earlier saving experiment](DELIBERATE_MOMENTUM_SAVING_2026-12-29.md)

## What changed in the test

Ordinary play means the historical campaign script. When Nova had zero Momentum, an ally had marked her usual target and no enemy was preparing an attack, the second script replaced an otherwise legal Tether or Kick with a Basic. No retargeting, advance knowledge of rolls or forced next skill. Same Guard policy, healing, shopping, rests, gear, skill purchases and other heroes’ priorities. The timing of Guard and later decisions could change. Supplies, HP, drops and credits carried forward naturally.

Each column below contains 16 main campaigns of 27 encounters, including the planned retreat. The original panel uses seed 17 for the first nine encounters. The varied panel starts with the campaign seed. The same 16 seeds recur across panels, with overlapping fights. Treat them as a repeat under different starting conditions. No human choices were measured.

| Across 16 campaigns | Original ordinary | Original Basic | Varied ordinary | Varied Basic |
|---|---:|---:|---:|---:|
| Credits, all 30 main quests, no assistance | 16 | 16 | 16 | 16 |
| Crew commands | 10,780 | 9,677 | 10,839 | 9,712 |
| Enemy commands | 2,754 | 2,396 | 2,794 | 2,453 |
| Mean simulated combat minutes per campaign | 17.99 | 16.20 | 18.19 | 16.35 |
| Damage logged against crew, including status ticks | 141,338 | 118,687 | 141,854 | 121,224 |
| Items used | 558 | 452 | 555 | 458 |
| Orion recovery commands | 165 | 135 | 182 | 150 |
| Fights with a crew KO | 5 | 1 | 5 | 1 |
| Interrupts / enemy preparations | 279 / 1,163 | 290 / 1,028 | 284 / 1,205 | 291 / 1,078 |
| Enemy turns lost to Short / Stun | 649 / 195 | 373 / 316 | 655 / 200 | 372 / 323 |
| Nova Basics / commands | 380 / 3,736 | 760 / 3,379 | 373 / 3,762 | 780 / 3,387 |
| Nova spends of two or more | 59 | 488 | 68 | 484 |
| Blast Wave / Stasis / Construct | 22 / 0 / 0 | 279 / 33 / 0 | 26 / 0 / 0 | 296 / 34 / 0 |

In both panels, all 16 pairs took fewer commands and less simulated time. Twelve spent fewer items, one tied and three spent more. Median savings were 8.5 and 6.5 items. The crew interrupted fewer attacks on five original and six varied seeds. Fewer warnings reduce the number available to interrupt. The one new KO fight in each panel came at Silence on seed 127. The previous five disappeared.

## Where the extra pip went

- Original runs produced 568 substitutions. **509** landed and earned two pips. The other 59 missed and earned one. Nova spent on her next command 449 times, including 228 Blast Waves. Before another Basic or battle end she spent 506 times.
- Varied runs produced 564 substitutions. **511** landed and earned two pips. The other 53 missed and earned one. Nova spent on her next command 427 times, including 240 Waves. She spent before another Basic or battle end 483 times.
- No remaining Nova action followed 58 and 76 substitutions respectively. A useful mark does not guarantee time to cash it in. Ordinary play also consumed marks and received the cooperation bonuses. Its 627 and 646 corresponding opportunities left Nova at zero. These counts diverge as fights change.
- In varied runs, Wave and Stasis were both available on 48 ordinary Nova decisions and 199 with the Opening strategy. In those 199 choices the script used Wave 78 times, Bolt 72 and Stasis 22. It healed with an item or Guarded on the remaining 27. The script never chooses Construct, even with 82 opportunities during warnings versus 39 before. A dedicated comparison would be needed to rank these skills.

### How much can the crew bypass Attack?

A completed ordinary Basic gives one pip. A damaging follow-up on an ally’s Opening earns an additional pip once. A charging weapon can take a turn to fire. Other starting and equipment rewards still apply. [Option B](../design/COMBAT_ECONOMY_AND_SOURCE_ARTS_OVERHAUL.md) kept selected attacks usable at zero. At higher Momentum these attacks drain the bank. [Current rules](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/SkillEconomy.kt) make a normal Basic available at zero. Tether adds Shock and possible Short. Kick strips Guard and shields.

| Varied campaigns | Basic share, ordinary → Opening | Fights with at least four personal commands and no Basic, ordinary → Opening |
|---|---:|---:|
| Nova | 9.9% → 23.0% | 185/357 → 21/364 |
| Zeke | 21.7% → 23.6% | 12/288 → 12/271 |
| Orion | 37.6% → 36.8% | 0/225 → 2/200 |
| Gh0st | 38.7% → 40.2% | 0/276 → 0/266 |

Only Nova’s policy changed. The crew’s overall share rose from 25.1% to 30.3% in varied runs. Nova still fell slightly below the tentative late 25–40% range in World 6 at 305/1,259 commands. Treat that range as a diagnostic. Neither script establishes what a person will choose.

**Access is the stronger concern.** In each ordinary panel Nova used at least four consecutive zero-pip Tethers or Kicks in 191 fights, up to 19 personal commands in a row. With the Opening strategy this fell to 101 and 75 fights, with a maximum of ten. In varied ordinary play only 316 of 2,531 zero-pip uses occurred during a warning. Tether recorded 93 immediate interruptions at zero and Kick ten. Their combined availability lets Nova bypass the intended rhythm even without an urgent threat.

**Check power separately.** Restricting the varied panel to the first changed action per fight with matching starting HP, recorded event prefix, target, source and available moves, zero-pip Tether did more immediate damage than the Basic on 84/123 comparisons. Average damage was 57.5 versus 48.3 including ten Basic misses. Kick won 40/79 at 55.0 versus 52.4 including seven Basic misses. Neither skill logged a miss at zero across these campaigns. The comparison measures the action’s immediate damage, before the Basic’s later spend and before valuing control. It cannot isolate the value of a stun, shield strip or extra action. The crew did better overall when it sometimes passed up both skills. I would test access before reducing damage. Also watch Wave’s large increase in use and whether it crowds out other spends.

## Where the trade matters

- **Iron Warden.** On seed 17 the ordinary route alternated Kick and Tether eight times at zero. Zeke’s mark instead let Nova build two on her third command and cast Wave on her fourth. Fight time stayed at 43.65 simulated seconds. Across the varied panel, Warden damage to the crew rose from 705 to 1,617 and items from nine to 17. On seed 67 both substituted Basics earned two and funded Wave. After Nova chose the first Basic over Tether, the Warden threw a gas grenade on the turn he lost to Short in the control. The crew took 414 damage including erosion versus 55, and used four items versus one. Later rolls diverged. Preserve both [shield lock orders](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/WardenLockOn.kt) in any cost trial.
- **Titan to Avatar.** In varied runs the Foundry used 139 → 107 items, including 68 → 60 at Titan. The crew entered the Avatar with 196 → 251 total supplies across the panel and spent 39 → 30. Mean combined party HP on arrival rose from 1,595 to 1,624. Seed 79 went against the trend. The crew arrived with eight → six supplies and spent one → five, leaving one. Both won. Keep the historical defeat without planned Guard visible.
- **Silent Shore, Vale and Silence.** Varied item counts were 47 → 47, 28 → 18 and 80 → 71. The crew reached Silence with more total stock, 148 → 243, and lower mean combined HP, 1,772 → 1,711. Interrupts there fell from 35 to 32 across 155 → 120 warnings. Five → two runs finished with no supplies. Varied seed 29 spent all six under both strategies and won. The older defeat under a different Guard choice still matters.

## Verification and limits

The ordinary control reproduced all 64 archived 4s campaign summaries and event files byte for byte. Both Basic panels repeated exactly across all 96 summaries, event files and command traces. Every campaign passed the end-save reload check. No continuous timeouts, assistance or unaccounted queued actors. Replays are excluded from totals.

**52 of 53 separate checks passed.** All 15 Crew Opening, ten economy and 27 combat runtime tests passed, including World 4 Orion. The isolated recovery test still failed its five-minute limit. Across 252 stress fights for seeds 41, 79 and 113 there were 226 wins, 24 Deep Tear defeats, two timeouts and zero rejected commands. The 24 defeats occurred in the earned and HP-only fixture groups. The two timeouts were isolated Silence with protection 41 using save-cast and unspent 79 using normal play. Protection 113 using save finished in 114.05 seconds this time. These separate fixtures retained the historical policies. They do not measure the new Opening strategy. Keep the failure open. The [two 4t failures](NOVA_KIT_2026-12-30.md) were outside the rerun.

No new full completionist campaign, distribution check, physical device, real beta save or blind session. The shared sheet and phone targeting issues remain open. No production, story, save or tuning changes. The directed route stays at Hank.

## Proposed decision

Keep 4s as the provisional private-beta candidate pending release checks. Ask testers what made them attack and what they expected next before mentioning Openings. For a later test-only pass, compare current prices with one pip for Kick alone and one pip for both. The Kick-only case tests whether breaking the alternating sequence is enough while retaining Tether for the Warden. Check the unscouted Loader, both Warden orders, zero-pip warning responses, Basic misses, the late supply margin, repeated Wave control and final fights. Keep damage, cooldowns, healing and enemies fixed. No price change or next pass has been approved.

## Reproduction

Use the [campaign runner](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt), [Opening trial](../../app/src/test/java/com/example/starborn/domain/playtest/AllyOpeningTrial.kt) and [comparison script](../../scripts/compare_ally_opening.py). Run from the repository root over `0b439219` with the existing Option B working changes. The local evidence folder is `playtests/artifacts/ally-opening-327/`. Its `checks.sh` records the separate fixture run. Compare to the archived 4s summaries and events. Use fresh output directories.

```sh
export LINK_CAMPAIGN=passive SMOKE_GUARD=upgrade
export CREW_BALANCE_SEEDS=3,17,29,41,53,67,79,97,101,113,127,139,151,163,179,191
out=app/build/reports/ally-opening-review
mkdir -p "$out"
for panel in baseline varied
do
  for policy in ordinary basic
  do
    ALLY_OPENING="$policy" CAMPAIGN_MISS_AUDIT="$panel" \
      ./gradlew :app:testDebugUnitTest --rerun --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison'
    cp -R "app/build/reports/ally-opening-$policy-$panel" "$out/$policy-$panel"
  done
done
python3 scripts/compare_ally_opening.py "$out" playtests/artifacts/tune-world-crew-327
```
