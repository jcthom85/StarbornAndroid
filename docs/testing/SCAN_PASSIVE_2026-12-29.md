# Scan as a permanent Lens passive

December 29, 2026 · Option B · Review with Jason before Construct

**Recommendation.** Retain the passive for the next comparison. Building Momentum through Attack now reveals useful information without adding a turn. The most important risk is how automatic single-target Discord changes the choice to protect the whole crew.

## What changed

- MQ14 still awards `source_art_scan`. Existing owners get the passive immediately. Nova’s first damaging Basic against each enemy instance in a fight reveals its current Weakness and Vantage elements in Inspect. The normal discovery path still works. Knowledge persists by enemy definition, including across checkpoint reloads. The attempt resets each encounter.
- Each survivor gets one Discord attempt using the existing resistance rules and two-turn, 25% outgoing damage reduction. Existing Discord can refresh without stacking. A kill or resisted Discord still teaches the weakness. A miss, immune hit or charge-up leaves the attempt available. A spread or charged release can scan several targets with one cue and banner. Reinforcements get their own attempt.
- The old cast is hidden and rejected. The unlock lesson and party details describe the passive. The banner names Discord only when applied, including on targets without weaknesses. Android and desktop Inspect use live affinity tiers. A critical hit can already do one point against an immune affinity. Scan excludes it. Damage rules remain unchanged.
- No change to Momentum, Plasma Burst, Rend Round, healing, enemy data, progression version, save format or story callbacks. Link and Construct retain their current healing.

## What the Lens actually added

In 832 Momentum-aware fights Nova triggered Scan in **629**. In **231**, it showed at least one element the crew had neither recorded before the action nor discovered from the hit itself. In **224**, a later crew decision came while that target was still alive. In **138**, the crew later dealt matching weakness or Vantage damage to the same enemy instance. The script does not read the new knowledge when choosing a command. These are opportunities and observed hits. A player test must establish whether the information changes decisions.

| Strategy over the same 832 starts | Scan activated | New information | Later crew decision | Later matching hit |
|---|---:|---:|---:|---:|
| Tactical | 345 | 38 | 38 | 30 |
| Momentum-aware | 629 | 231 | 224 | 138 |
| Deliberate saving | 762 | 364 | 359 | 256 |

Across those 629 Momentum-aware fights, 917 enemies were scanned. The hit killed 51 and all 866 survivors received Discord. Resistance is covered by controlled tests. Only 471 of the 917 had a vulnerability to show. In isolated Silence, none of the 178 scanned targets had one. This prompted the explicit Discord feedback. The best early player check is the Titan dock, where 45 of 64 fights had a new discovery with time to act and 38 had a matching follow-up.

## Compare like for like

The [upgrade pass](NOVA_WEAPON_UPGRADES_2026-12-29.md) and [focused pass](DEEP_TEAR_SILENCE_AND_REND_2026-12-29.md) are the immediate controls. [Frozen 327](COMBAT_ECONOMY_BASELINE_2026-12-29.md) predates the economy and weapon changes. Each main policy uses 13 encounters, four builds and 16 seeds. Times are simulated means including losses. KO counts are fights with at least one crew knockout.

| Momentum-aware main comparison | Frozen 327 | Before passive Scan | With passive Scan |
|---|---:|---:|---:|
| Wins | 825 | 822 | 822 |
| KO fights | 86 | 86 | 86 |
| Items used | 689 | 1,072 | 1,072 |
| Seconds | 41.38 | 49.91 | 49.88 |
| Isolated Silence seconds | 85.58 | 118.09 | 117.46 |

- **5,920 economy replays.** Wins rose from 5,244 to 5,273. Forty losses became wins and 11 wins became losses. All 51 changes came from Basic-only or offense-first policies. Basic-only improved from 407 to 419 wins in 832, with seven reversals against the crew. Tactical stayed at 821. The previous scripts never chose active Scan, so this comparison cannot tell us the value of a human choosing to cast it early.
- **7,936 saving replays.** No individual win or loss flipped. KO fights fell from 671 to 658 and items from 8,361 to 8,331. Deliberate saving held 823/832 main wins while items fell from 1,062 to 1,047.
- **3,072 synthetic level-12 replays.** All won in both versions. KO fights fell from 26 to eight and items from 1,092 to 975. These repeat the same encounters with different upgrade ownership. Keep separate from earned routes.

## Where Discord changed a decision

The [existing combat script](../../app/src/test/java/com/example/starborn/domain/playtest/CrewBalanceExperiment.kt) prioritizes Orion’s Disruption Pulse when at least two enemies lack Discord and their combined HP exceeds 100. In a pair, scanning one enemy can leave the other uncovered. On the main Momentum-aware panel, Pulse casts fell from 107 to 98. On the deliberate saving panel across all policies they fell from 796 to 701.

**Deep Tear.** With Nova restored to 170 HP, protection seed 29, the first seven commands matched. Nova applied Discord to the Directive Conductor on command six. On command eight Orion chose Prism Lance against the Conductor instead of Pulse against both enemies. The crew won both times. The second run cost eight items, Nova went down and elapsed time rose from 56.85 to 114.90 seconds. This identifies the first different decision. It does not establish that the player should always use Pulse.

| Deep Tear, building through Break | Wins before → after | KO fights | Items | Mean seconds |
|---|---:|---:|---:|---:|
| Wounded, Nova at 1 HP | 56 → 56 | 27 → 27 | 315 → 304 | 80.64 → 80.01 |
| Only Nova restored to 170 | 63 → 63 | 9 → 13 | 108 → 119 | 64.69 → 67.31 |
| Frozen post-dock | 64 → 64 | 0 → 0 | 20 → 18 | 42.33 → 41.54 |
| Two earned campaign routes | 32 → 32 | 0 → 0 | 8 → 7 | 39.75 → 39.70 |

**Silence.** On the main route Zeke arrived with 554 HP, previously 530. The other recorded inputs matched. Across 2,864 focused replays the actual arrivals produced two extra wins, both main-route seed 163 under different offense scripts. Replacing just the 192 main-route Silence rows with copies at 530 HP removed both gains. Keep the two views separate. At matched HP all individual outcomes held, including 2,722 wins. KO fights rose from 533 to 546 while items fell from 4,313 to 4,295.

- With Momentum-aware play, the two earned routes won 32/32 either way. At matched HP, items fell from 11 to nine and KO fights rose from zero to one. Gh0st went down on main seed 17. Skipping Link at matched HP cost 29 items and two KO fights. This tests the choice to skip a cast, not a replacement ability.
- In isolated Silence, Momentum-aware play won all 64 with one more KO fight and one fewer item. Without Link, wins held at 62/64 while KO fights rose from 11 to 13 and items from 141 to 148.
- **Two bounded tests still fail.** The broad matrix and focused replay share offense-only precision 101. The focused replay also retains Break 53 with recovery but no Link and unspent 79 with Momentum-aware play but no Link. All three crossed 300 seconds as before. No new timeouts or rejected commands.

## Verification and follow-up

The panels overlap. Do not total them as independent fights. All 960 overlapping focused traces matched the current controls. The two earned routes reached credits unaided. Removing Scan from the prior active list at 44 stops made all 69 progression records identical. The runner also checks passive ownership against the earned unlock. The broader crew comparison held 2,290/2,304 wins, gear held 82/84 and all 128 three-fight sequences finished.

The broad host run reported three failed tests out of 284. Two were the bounded comparisons above. The lethal-hit fixture gave a 1 HP drone bonus HP from Vitality. Setting that fixture’s Vitality to zero exercised the actual killing blow. All 261 selected host checks passed on rerun, including resistance, final blow, ownership, migration and save reload. All 51 shared runtime and 30 selected desktop checks passed, including Lens playback and reload. Twelve checks passed on a read-only Android emulator using an isolated package. The final Discord banner wording was then checked on the host and the regular Playtest packages rebuilt without installing them. No physical phone, blind-player session or original January 1 beta save was tested.

Use [the Scan comparison](../../scripts/summarize_scan.py) with the upgrade, prior focused and new report directories in that order. The new report is `app/build/reports/crew-balance-experiments/scan-327-final`. The local archive `playtests/artifacts/scan-327/comparison.tar.gz` includes raw observations, command, scripts, test sources and checks. SHA-256 is `01fe23ad0aa5abc7543603f494d3a1a80ebac37a822872d8e2ccd257d1e910c6`. The first interrupted build is excluded.

**Decision for Jason.** Keep passive Scan as the control. Before changing Construct, agree how to compare the current healing cast with the proposed protection cast before a telegraphed hit. Replay both choices on identical starts, including Deep Tear protection 29 and Silence main 17. Record who was covered when the hit landed, damage prevented, Stability restored, Pulse use, Orion’s recovery actions, items, KOs and time. Keep Link, Orion, enemies and all other economy rules fixed. The existing scripts rarely select Construct, so an unchanged-policy replay alone cannot answer the design question.
