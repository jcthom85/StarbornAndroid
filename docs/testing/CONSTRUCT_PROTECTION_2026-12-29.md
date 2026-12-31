# Construct before impact

December 29, 2026 · Option B · Review with Jason before changing Link

**Keep the protection version provisionally.** It can save a teammate, especially when Nova has one Momentum and a heavy attack is imminent. It also competes with interrupting the attack. Guard often reduces the next hit while letting more damage through over the entire fight. Keep the cost and duration for review. There is little evidence that increasing the Stability amount would help.

## What changed in the working build

The Anvil still grants `source_art_construct` in MQ19. It spends exactly one Momentum, retains the rest, and has a three-turn cooldown at every bank. It grants Guard to every living party member, including Nova, through the end of each recipient’s next personal turn. Each receives up to 15 Stability immediately. Existing longer Guard survives, without a second stack. The cast does no HP healing, damage or revival. The skill description, unlock lesson and action feedback reflect the change.

No balance edits to Link, Orion, other crew abilities, enemy definitions, statuses, gear or costs elsewhere. No change to the save format or unlock ID. At zero Momentum a rejected cast takes no turn. At three it keeps two without overcharge or a cooldown reduction.

## The deliberate comparison

The [Scan build](SCAN_PASSIVE_2026-12-29.md) with the old healing Construct is the immediate baseline. Historical combat policies did not use Construct. To see its effect, the [runner](../../app/src/test/java/com/example/starborn/domain/playtest/CrewBalanceExperiment.kt) makes one substitution per encounter at most, then resumes the same decisions about healing, attacking and items. The [observer](../../app/src/test/java/com/example/starborn/domain/playtest/ConstructTrial.kt) reads live damaging preparations on Nova’s turn. It cannot see the future turn order.

Each build has 1,680 replays over 336 starts and five plans. The primary comparison below uses 320 starts. Four builds and 16 seeds give 64 each for the wounded Ring, Nova restored to 170 HP, the frozen post-dock save and isolated Silence. The other 64 are main and optional campaign arrivals at Deep Tear and Silence. The extra 16 repeat main-route Silence with Zeke at 530 HP instead of 554. Keeping them separate avoids counting the same route twice.

The usual plan builds through Break at Deep Tear and uses Momentum-aware play in Silence. “First” casts at the first eligible damaging warning. “Banked” also requires at least one pip on the old build, matching the candidate’s availability. “Save” uses the prior deliberate saving policy. Its cast variant waits for a pip on both builds. In the new build first and banked produced identical commands. These are overlapping comparisons.

| Plan over 320 starts | Casts | Wins | KO fights | Items | Link uses | Orion recovery actions | Mean seconds |
|---|---:|---:|---:|---:|---:|---:|---:|
| Usual, no Construct, both builds | 0 | 311 | 43 | 527 | 346 | 421 | 71.27 |
| Old, first | 274 | 313 | 32 | 394 | 267 | 379 | 69.20 |
| Old, banked | 130 | 311 | 42 | 508 | 349 | 430 | 71.81 |
| New, first or banked | 130 | 311 | 44 | 514 | 374 | 445 | 72.48 |
| Save, no Construct, both builds | 0 | 310 | 38 | 500 | 384 | 411 | 70.22 |
| Save and cast, old | 171 | 310 | 37 | 462 | 357 | 415 | 70.39 |
| Save and cast, new | 171 | 310 | 41 | 484 | 381 | 437 | 70.94 |

Orion recovery counts Field Treatment, Field Patch and Nano Repair casts. Time is simulated and includes defeats. A KO fight contains at least one crew knockout. No commands were rejected and no deliberate trial exceeded 300 seconds.

**Access explained most of the loss.** Nova had zero Momentum on 230 of the old 274 first casts. On the new build only 44 could happen immediately and another 86 happened later. Holding the old cast for a pip accounts for 114 of the 120 additional items and both net losses. With timing matched, no outcomes changed. The old cast still restored 18,858 HP across those 130 uses. Replacing that heal while retaining excess Momentum cost six more items, 25 more Link uses and 15 more Orion recovery actions. This comparison includes changes to spending and cooldown as well as healing.

**Guard at impact.** Out of 130 casts, 100 were followed by damage from the original warning. In 89, Guard reduced at least one of those hits. It covered 143 of 175 damaging hits from those warnings. The engine credited 12,279 prevented damage on those hits and 12,575 across all covered hits. The remaining 30 casts had no recorded damaging hit from that warning. Those 30 could include interrupts or misses. The log does not establish that Guard expired too early in those cases. There was no pre-existing Guard on these recipients.

**Stability rarely had room to recover.** Only four casts restored any, for 75 points total. Deliberate saving produced 171 casts and 124 protected warnings, yet only three casts restored Stability. Guard also prevents incoming Stability damage while active. That is separate from the immediate restoration. A similar passive Link benefit needs measurement at the actual Opening trigger.

**Opportunity cost matters.** In 81 of the 130 casts, the usual plan would have used Blast Wave. Substituting Construct led to 69 fewer recorded interruptions across those fights and greater total incoming damage in 55 of them. For the 30 one-pip casts the crew took 2,833 less damage in aggregate. The saving strategy’s 84 one-pip casts instead took 4,021 more. The alternatives and starts differ. One pip alone does not make Construct the best move.

## Where to look during review

| First eligible cast, old → new | Wins | KO fights | Items | Mean seconds |
|---|---:|---:|---:|---:|
| Deep Tear, Nova at 1 HP | 58 → 56 / 64 | 20 → 28 | 206 → 296 | 70.69 → 80.03 |
| Deep Tear, Nova at 170 HP | 63 → 63 / 64 | 7 → 11 | 102 → 119 | 65.78 → 67.85 |
| Deep Tear, frozen post-dock | 64 → 64 / 64 | 0 → 0 | 9 → 18 | 42.42 → 41.69 |
| Deep Tear, earned routes | 32 → 32 / 32 | 0 → 0 | 8 → 7 | 40.36 → 40.20 |
| Isolated Silence | 64 → 64 / 64 | 5 → 5 | 61 → 67 | 116.50 → 121.29 |
| Silence, earned routes | 32 → 32 / 32 | 0 → 0 | 8 → 7 | 60.83 → 62.87 |

- **Wounded Deep Tear.** All four changed outcomes were here. At zero pips the old cast healed 327–422 HP across the crew before Joint Execution. Protection and precision seed 151 and unspent 79 changed from wins to defeats. Protection 17 became a win. The new version matched the no-cast control on total wins here. This comparison describes the value of an emergency heal that the old scripted policy never used.
- **Deep Tear protection 29 at 170 HP.** Neither build offered a qualifying cast under the usual strategy. Both spent eight items, lost Nova and won at 114.90 seconds. Saving won without items in 52.40 seconds without casting. Do not credit Construct with that improvement.
- **Main Silence seed 17.** The usual plan used Breaker Bolt and lost Gh0st before winning at 82.40 seconds. With one pip, substituting Construct prevented 84 damage to Zeke during Silence’s attack. Nobody went down and the fight finished at 58.05 seconds. Both versions achieved this. With main-route Zeke reset to 530 HP, the new cast plan also won 16/16, using four items against the old six.
- **Recovery dependence.** On 64 actual campaign arrivals the first-cast comparison went from 16 to 14 items, but Link casts rose from 16 to 35. Orion recovery actions rose from 32 to 33 and Pulse from 18 to 22. All won. In isolated Silence, Link rose from 83 to 117. Removing that recovery now would change the comparison materially.

## Regression evidence

The [Scan results](SCAN_PASSIVE_2026-12-29.md) still apply to unchanged strategies. The 5,920 economy, 7,936 saving, 3,072 level-12, 2,864 focused and 192 held-HP records matched after excluding Construct’s availability from the command lists. The scripts cast it zero times there. Those overlapping panels are regression checks only. All 960 focused overlaps agreed. The 2,304 crew, 84 gear and 384 attrition rows and frozen post-dock state matched. Both routes reached credits without assistance and all 69 progression records matched.

The dedicated run passed 271 checks. The broader host run passed 284 of 286. The two failed assertions contain the same three isolated Silence timeouts at the original 300-second limit. Precision 101 with offense only appears in both. Break 53 with recovery but skipping Link and unspent 79 using Momentum-aware play without Link appear in the focused comparison. No new timeouts.

All 51 shared runtime checks and 21 selected desktop tests passed, including the Anvil scene and single reward. All 14 checks passed on the isolated read-only Android emulator, including the full-bank cost display, a single Use tap and the packaged living-party protection check. The regular Playtest APKs were rebuilt without installing them. No personal profile, original beta save, physical phone or blind-player session was used.

## Reproducing the comparison

Run the same test harness on the Scan and Construct builds with the same frozen post-dock input. Use separate report names. The [summary script](../../scripts/summarize_construct.py) checks inputs, payment, effect caps, pre-cast decisions, no-cast controls and individual win reversals. HP healing is measured from Nova’s own heal events to exclude separate end-of-turn recovery. Reported Guard prevention uses the engine’s logged reduction, not a prediction of the whole fight.

```sh
reports=app/build/reports/crew-balance-experiments
export CREW_BALANCE_DOCK_FIXTURE="$PWD/$reports/pre-b-327-v2/after-dock.json"
# Use construct-327-current on the old build and construct-327-guard on the candidate.
export CREW_BALANCE_REPORT=construct-327-guard
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.compareConstructBeforeImpact'
python3 scripts/summarize_construct.py "$reports/construct-327-current/construct.jsonl" "$reports/construct-327-guard/construct.jsonl"
```

The verified local archive `playtests/artifacts/construct-327/comparison.tar.gz` contains both deliberate panels, the comparison code, regression summaries, sources and verification logs. Its SHA-256 is `888998e39ba3f195d32c5632ce9365641bea73306ecb02f10960aa8e24848124`.

## Proposed next decision

Keep the one-pip rule, active Link, Orion and enemy values fixed for a recovery test before implementing passive Link. Compare the same strategies with Link available and skipped. During both, observe how often a teammate consumes Nova’s Opening, how much Stability each participant is missing at that moment and how often the proposed restoration could matter. Track both earned routes and the wounded, 170 HP, post-dock and isolated controls. Review the result before removing the last party heal from Nova. A skipped cast only estimates the cost of losing the heal. It cannot simulate the full passive.

For a later player check, ask players to explain why they would protect the crew instead of interrupting a windup. Watch whether they understand when each Guard expires and whether they can anticipate a reason to keep one pip. The scripted evidence cannot resolve those questions.
