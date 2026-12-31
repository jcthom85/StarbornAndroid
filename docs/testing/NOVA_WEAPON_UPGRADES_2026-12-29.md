# Nova’s permanent Basic Attack upgrades · December 29, 2026

**Review with Jason before Source Arts.** Keep the two upgrades provisionally. Nova uses her weapon more often, reaches Blast Wave more often and has fewer buttons. The largest costs are longer battles and a heavier supply burden at the Ring. One no-healing Silence run exceeded the existing limit. I recommend a short investigation with the current rules before changing recovery. The pass leaves the economy, Link, Construct, Orion, Smoke Bomb, enemy values and other Arts intact.

## What players get

- **Plasma Burst at level 8.** A damaging Basic that takes Nova from below two Momentum to two or more tries to apply Meltdown to one surviving enemy. An Opening or charged release counts. The selected enemy has priority, then the first eligible enemy in hit order. Dead and already burning enemies are skipped. A miss, charge start or resisted application cannot start the recharge. After success, two full Nova turns must pass. The check follows ordinary Opening rewards and precedes equipment bonuses. Standard Meltdown lasts three target turns, with each tick capped at 120 HP.
- **Rend Round at level 12.** I chose a conservative 15% increase to Basic HP damage per target already Broken or Staggered. Stagger and Staggered resolve to Stun. Breaking an enemy with this hit cannot benefit the same hit. No Bleed or extra Stability damage.
- Both use their existing earned IDs, independent of AP choices. The controller removes both commands and the processor rejects stale casts. Combat banners identify activations. Victory rewards label Attack upgrades and party details explain them. The personal recharge lives in the encounter. Save format, progression version, prices, one-time legacy credits and level grants are unchanged.

## Matched evidence

The primary control is the [economy-only build](COMBAT_ECONOMY_PASS_2026-12-29.md) with the two zero-minimum attacks. [Build 327](COMBAT_ECONOMY_BASELINE_2026-12-29.md) gives the earlier reference. The same four builds, 16 seeds, equipment, enemies, starting HP and [saving strategies](DELIBERATE_MOMENTUM_SAVING_2026-12-29.md) were used. The main sample has 256 fights per checkpoint plus 64 isolated Silence fights per policy. The earned late checkpoint is level 10 and has only Plasma Burst. Times are mean simulated seconds. KO counts are fights with at least one crew knockout. Policies choose legal actions under each kit, so the effect of removing commands is included.

| Momentum-aware crew | Build 327 | Economy alone | Upgrades |
|---|---:|---:|---:|
| Main wins / 832 | 825 | 823 | 822 |
| Main KO fights | 86 | 100 | 86 |
| Main items | 689 | 1,046 | 1,072 |
| Main seconds | 41.38 | 46.12 | 49.91 |
| Late Nova Basic share | 18.4% | 21.3% | 27.5% |
| Late items | 51 | 102 | 80 |
| Late seconds | 35.19 | 38.04 | 40.86 |
| Wounded Ring items | 529 | 758 | 827 |
| Isolated Silence seconds | 85.58 | 98.10 | 118.09 |

### Where the choice improved

| Late policy, 256 wins each | Nova Basics | Fights casting Blast Wave | Crew interrupts | KO fights | Items | Seconds |
|---|---:|---:|---:|---:|---:|---:|
| Tactical | 11.1 → 18.8% | 27 → 73 | 268 → 306 | 3 → 11 | 109 → 122 | 38.43 → 46.58 |
| Momentum-aware | 21.3 → 27.5% | 116 → 150 | 395 → 493 | 7 → 5 | 102 → 80 | 38.04 → 40.86 |
| One Basic to fund the next cast | 24.9 → 32.7% | 162 → 190 | 402 → 501 | 9 → 4 | 102 → 75 | 37.89 → 40.39 |

- The one-Basic plan reached two on 299/309 deliberate attempts, including 216 from zero. Plasma triggered 362 times in 239 fights. Under Momentum-aware play it triggered 324 times in 226 fights. Blast Wave was ready during 62/455 windup decisions versus 56/382 before. More casts across longer fights did little for the fraction of threats where it was ready. Keep its price at two pending review.
- Late Momentum-aware party actions were 38.8% Basics and 60.0% skills. Nova, Zeke, Orion and Gh0st used Basics on 27.5%, 45.8%, 40.0% and 45.3% of their actions. Tactical party Basics reached 29.7%. Tactical Nova still favored skills, particularly at the Ring where she used Basics on only 2.4% of turns.
- On 32 tactical launcher starts matched by fight, fire commands rose from three to six, yet charge attempts rose from 30 to 73. Arc Tether now accounted for 54 of 63 cancellations. The quiet-turn finish strategy fired 31 times and took 37.10 seconds versus 42.19 for tactical play. Emergency cancellation remains useful. Removing Plasma alone did not solve this behavior.

### Where the cost rose

- **Ring.** Momentum-aware wins fell from 247 to 246/256, with 69 more items. Deep Tear alone accounted for 39. On protection seed 179, Nova began at 1 HP and healed with Link. The old script cast Plasma twice. With upgrades she alternated Tether and Kick, never built Momentum and the party lost after seven rations. At 170 starting HP the crew won 255/256 using 257 items. From the frozen post-dock save they won 192/192 using 26 items versus 25 before. These are different starting conditions and the dock itself is excluded from the last group.
- **Recovery risk.** Withholding Link in the tactical driver on the wounded start moved wins from 245 to 239, KO fights from 77 to 95 and items from 800 to 1,330. The post-dock comparison stayed at 192 wins, with items rising from 41 to 50. This tests skipping the cast with today's tools. The proposed passive and party protection are still untested.
- **Silence.** All six saving-panel strategies won all 64 cases each, including unspent seed 113. Momentum-aware KO fights fell from 12 to one, but fights lasted about 20 seconds longer. The aggressive lowest-HP script, which forbids healing and items, timed out on precision seed 101. The old kit won at 96.55 seconds. At 300 seconds only Nova remained, on 258 HP. She spent single pips and never triggered Plasma. The enemy used Recover 23 times. A separate diagnostic reproduced all 98 decisions and ended in defeat at 319.10 seconds. The same seed won with Momentum-aware play at 116.25 seconds and with the one-Basic plan at 127.45. The original five-minute assertion still fails.
- **Other policies.** Basic-only wins rose from 374 to 407/832. Strongest offense targeting lowest HP fell from 789 to 751 and highest max HP from 790 to 725. Tactical wins fell from 822 to 821, items rose from 1,134 to 1,186 and seconds from 48.19 to 55.95. Shortening the command list reduced immediate area damage. Scripts that rarely build Momentum struggle to replace it.

## Is Rend Round worth the level?

A separate experiment used exploration XP to reach level 12 on a copy of the late checkpoint. Each set used the same party, HP, purchases and gear with both IDs, either ID or neither. The two builds each ran 3,072 fights. All 768 paired cases with neither ID matched on every common field. These are controlled fixtures. The newly earned campaign traces below establish when players actually receive the upgrades.

| Level-12 Momentum-aware set | Nova Basics | Wave casts | KO fights | Items | Seconds |
|---|---:|---:|---:|---:|---:|
| Both old commands | 14.8% | 79 | 0 | 79 | 28.84 |
| Neither upgrade | 26.9% | 117 | 3 | 87 | 34.85 |
| Plasma alone | 26.6% | 109 | 4 | 80 | 32.59 |
| Rend alone | 26.9% | 117 | 3 | 88 | 34.80 |
| Both upgrades | 26.6% | 109 | 4 | 80 | 32.53 |

All five sets won 256/256. Nearly all the increase in Basic use came from removing the competing commands. Plasma recovered about 2.3 seconds per fight. Adding Rend to Plasma helped on 80 hits in 80 fights and saved just 0.06 seconds on average. The scripts did not deliberately seek out Rend opportunities. Main-route Nova first carried Rend into Silence, while the optional route had six encounters with it. Test its visibility and intentional use before increasing its damage or moving the unlock.

## Verification and reproducibility

- The 5,920 economy inputs matched. There were 162,518 recorded decisions, zero bank discrepancies, zero rejected commands and one timeout. The 7,936 saving fights matched their starts and overlapping controls, with zero rejections or timeouts. The early saving rows matched the prior build on all common fields. The added Meltdown tick field includes all sources. No tick exceeded 120 in the main Momentum-aware sample.
- The independent tactical panel won 2,290/2,304 versus 2,292. All 128 three-fight chains finished, using 79 items versus 58 and recording eight KO fights versus four. Late gear pairs stayed at 82/84 wins. Both Titan targeting plans won 64/64. The Warden timing and lock CSVs matched the economy control byte for byte.
- The seed-17 legal main campaign cleared 30 main quests, world-boundary reloads and credits with zero assistance. Deep Tear still used four Medkit+ and neither final phase had a KO. Separate main and optional progression traces reached credits without assistance. They checked ownership against the combatant and absence from selectable commands across 27 and 42 encounters. Both routes ended with ten Nova commands before the ending reward. Plasma was first observed in combat at the Foundry on main and the archive vault on optional.
- The broad Android host run passed 270/271 with the bounded fight failure above. A later focused run passed 266/266. The separate progression, gear and focused run passed 47/47. These overlap. Shared runtime passed 51/51 and desktop combat and victory passed 20/20. The isolated emulator passed 12/12 including one-tap spread attacks, upgrade ownership, status timing, Link and Loader. Standard Playtest APKs were rebuilt. No personal profile or Pixel install. Phone readability, human tactical preference and real January 1 beta saves remain unverified.
- Constructed tests covered both progression versions, reloading, nested battle rollback, manual/auto/quick saves, one-time AP credit, NG+, ownership without purchases, level thresholds and a level jump. Tests also cover misses, stale commands, aliases, multiple marks, resistance, duplicate burn, charging, boss ticks and pre-hit vulnerability. No schema migration was added.

Local evidence under `playtests/artifacts/upgrades-327/` includes `matched.tar.gz`, SHA-256 `0dec6229c7da7be4c015313b11d20576d03dde48d86c5f998a73353db8b0e063`. It contains the active control, matched reports, route traces, additional diagnostic harness and source snapshots. Preserve the [earlier baseline](COMBAT_ECONOMY_BASELINE_2026-12-29.md) and the [saving archive](DELIBERATE_MOMENTUM_SAVING_2026-12-29.md) separately.

Run from the project root with a fresh report directory and the frozen fixture. The economy assertion currently reports the timeout after writing the rows. Run the audits even if it fails.

```sh
reports=app/build/reports/crew-balance-experiments
export CREW_BALANCE_REPORT=upgrade-review
export CREW_BALANCE_DOCK_FIXTURE="$PWD/$reports/pre-b-327-v2/after-dock.json"
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.compareCombatEconomyFromEarnedStarts' \
  --tests '*LegalRouteCampaignRunnerTest.compareDeliberateMomentumSaving' \
  --tests '*LegalRouteCampaignRunnerTest.compareNovaWeaponUpgrades' \
  --tests '*LegalRouteCampaignRunnerTest.earnedRoutesTraceUnlocksAndEquipmentBeforeCombat'
dir="$reports/$CREW_BALANCE_REPORT"
python3 scripts/summarize_momentum_saving.py "$dir/saving.jsonl" "$dir/economy.jsonl" "$dir/saving.csv"
python3 scripts/summarize_nova_upgrades.py playtests/artifacts/upgrades-327/before/upgrades.jsonl "$dir/upgrades.jsonl"
```

**Proposed next decision.** Review the two upgrades together. I recommend an unchanged-rules test of a player trying to recover from losing teammates in Silence and a player building toward an area attack in Deep Tear. Compare with the same starts, record whether the opportunity is visible and retain the timeout as a release check. Agree any changes separately before Source Arts.
