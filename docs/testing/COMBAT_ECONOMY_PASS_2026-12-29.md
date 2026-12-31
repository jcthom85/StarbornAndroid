# Hold the Stars · Personal Momentum comparison · December 29, 2026

**Review with Jason before the next change.** Keep this economy as the comparison point. The crew uses weapons much more often and Gh0st now chains Basics into skills. Nova still cycles through zero-minimum attacks. The cost shows up in missed opportunities to interrupt and supplies consumed, especially at the Ring and in the finale. I would keep the two-pip Blast Wave for one more controlled comparison and hold both healing conversions until we agree on recovery.

[Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Frozen Build 327](COMBAT_ECONOMY_BASELINE_2026-12-29.md) · [Option B design](../design/COMBAT_ECONOMY_AND_SOURCE_ARTS_OVERHAUL.md)

## What changed

On `codex/option-b-economy`, starting at `0b439219` with the existing workshop changes. The Build 327 reference and original profiles remain separate. No changes to enemy stats, Agility, base cooldowns, progression, save format, story grants or Nova’s command list.

- [SkillEconomy](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/SkillEconomy.kt) sets a minimum for each command. Damaging skills spend the bank on commitment, including misses. One, two and three pips add 25%, 50% and 80% power. Two or three refund a turn of cooldown. At three a landed attack crits. Disruption Pulse spends exactly one. Free support, including Field Patch, retains the bank and gets no refund. Guard has no general payout.
- **Temporary choices.** Link and Construct remain available at zero with their existing active healing, scaling and bank consumption. Scan and Smoke Bomb remain active and keep the bank. Plasma Burst and Rend Round remain usable at zero and spend any stored pips. Signal Jammer, Pulse Grenade and Sunbeam require one. Guardian Covenant is free. Stasis and Tune World use the proposed minimums. No passive conversion, upgrade or Echo redesign yet.
- A Basic earns one even on a miss. Spread earns once, charge earns zero, discharge earns two. Switching away cancels a charge on a valid command. An ally’s Opening still grants +10% HP damage and +15% Stability damage. Only a damaging Basic earns the ordinary extra pip, once per command. Per-target events, replacement marks and accessory grants remain separate.
- CombatController and CombatActionProcessor check the command before spending or issuing feedback. Payment precedes effects and personal ticks, followed by weakness, Opening, accessory and weapon rewards. TalentEffects handles the extra pip. AccessoryPassives reports capped gains. The Android command bar, skill rows and details, desktop combat, shared power labels, Inspect and the Momentum lesson explain the change. No extra confirmation, resource or loadout menu.

## Same decisions under different rules

Each row uses 13 fights × four builds × 16 seeds, including isolated Silence. Arrows run from 327 to the retained candidate. Counts include defeats. Times are mean simulated seconds. A KO fight includes at least one crew knockout. These are scripted policies. They cannot establish whether the new choices feel good on a phone.

| Policy | Wins / 832 | KO fights | Items | Crew actions | Enemy actions | Seconds |
|---|---:|---:|---:|---:|---:|---:|
| Basic only | 374 → 374 | 680 → 680 | 0 | 29.02 → 29.02 | 15.94 → 15.94 | 60.53 → 60.53 |
| Highest power, lowest HP | 821 → 789 | 185 → 371 | 0 | 21.45 → 22.82 | 5.19 → 8.17 | 34.21 → 40.57 |
| Highest power, highest max HP | 827 → 790 | 184 → 299 | 0 | 19.18 → 19.84 | 5.41 → 7.73 | 30.45 → 34.26 |
| Tactical | 828 → 822 | 88 → 125 | 717 → 1,134 | 24.99 → 28.39 | 6.56 → 10.24 | 39.93 → 48.19 |
| Momentum-aware | 825 → 823 | 86 → 100 | 689 → 1,046 | 25.78 → 27.67 | 7.45 → 9.79 | 41.38 → 46.12 |

**Why keep the two temporary attacks at zero?** The first candidate required one for each. Across 832 tactical fights it won 819, used 1,211 items and took 56.25 seconds on average. Both protection and precision timed out against Silence at seed 17 under the unchanged 300-second limit. Late tactical Nova used Basics 18.5% of the time. Restoring the two zero minimums removed the timeouts and shortened fights, with a tradeoff in weapon use. This choice preserves the current kit for review. It does not settle how often Nova should attack after the upgrades.

### Did a Basic lead somewhere?

Four earned late encounters, 256 fights per policy. All 256 were won by each policy on both builds. A chain counts a Basic followed by a skill on that same hero’s next command. High spends count skills using two or three pips. Build 327 spend is inferred using the frozen rules.

| Hero | Tactical Basic share | Tactical chains | Tactical high spends | Momentum-aware Basic share | Momentum-aware chains | Momentum-aware high spends |
|---|---:|---:|---:|---:|---:|---:|
| Nova | 0.7 → 11.1% | 6 → 195 | 36 → 45 | 18.4 → 21.3% | 270 → 323 | 269 → 249 |
| Zeke | 39.5 → 32.6% | 86 → 245 | 74 → 137 | 41.0 → 44.1% | 246 → 276 | 225 → 176 |
| Orion | 31.2 → 34.0% | 44 → 93 | 35 → 46 | 36.3 → 39.2% | 120 → 114 | 104 → 66 |
| Gh0st | 0.4 → 33.4% | 4 → 612 | 4 → 287 | 29.7 → 43.8% | 412 → 594 | 388 → 410 |
| Crew | 12.1 → 26.0% | 140 → 1,145 | 149 → 515 | 29.1 → 35.8% | 1,048 → 1,307 | 986 → 901 |

Of the new tactical chains, Nova dealt direct damage on 174 of 195 follow-up skills and Gh0st on 612 of 612. Skills still consumed 1,599 of 2,287 tactical marks, down from 1,833 of 2,118. Count these per target. A single spread attack can trigger several marks. The Momentum-aware policy reached the crew’s 30–45% Basic range while spending at two or three **less often**. More weapon turns alone would be a misleading success criterion.

### Availability and timing

- Late tactical Blast Wave fell from 487 casts to 27. It was ever available in 44/256 fights and chosen in 27. Among fights with a chance to cast it, median first availability moved from Nova’s first command to her fifth. Interruptions logged on those casts fell from 110 to 4. The Momentum-aware policy reached it in 174 fights, used it in 116, and cast it 136 times, down from 461. Median first availability moved from command one to four. This difference is large enough to test deliberate banking before lowering the price.
- Tactical Cryo Vent was available in 187 fights, first available on Nova’s sixth command at the median, and cast twice. The Momentum-aware policy reached it in 228 fights, median fourth command, and used it once. Both scripts rarely chose it even at baseline. The low selection counts cannot establish how useful it feels to a player.
- Tactical Arc Tether spent stored pips on 5 of 585 late casts and Hydraulic Kick on 0 of 402. These scripts mostly used the fallback attacks at zero. Earlier tactical Nova used Basics on 0% of Foundry and 0.7% of Ring commands. Test an explicit plan to save for a known windup against the existing policies. Do not move the required counters behind a minimum.
- On late tactical Nova turns with an enemy preparing an action, Blast Wave was ready **4/365** times and chosen all four. Momentum blocked 355 and cooldown blocked six. Build 327 had 129/280 ready and 110 chosen. The Momentum-aware policy had 56/382 ready and 46 chosen on the candidate, compared with 142/263 ready and 118 chosen on 327. This counts decisions, including repeated turns within a single windup. It cannot tell us how many windups the player should interrupt. The main problem for Blast Wave in these runs was access.

## Where the crew pays for the change

Each checkpoint uses the same builds and seeds. Basic shares are percentages of each character’s commands, in **Nova / Zeke / Orion / Gh0st** order. Silence is a separate reset, outside the preceding four late fights.

| Policy and start | Basic shares on 327 | Basic shares on candidate | KO fights | Items | Mean seconds |
|---|---|---|---:|---:|---:|
| Tactical Foundry | 0 / 31.9 / 41.7 / 27.7 | 0 / 35.4 / 41.1 / 34.9 | 14 → 28 | 73 → 161 | 39.71 → 48.99 |
| Tactical Ring | 0 / 1.5 / 18.3 / 0 | 0.7 / 26.7 / 23.6 / 27.7 | 69 → 76 | 555 → 767 | 36.63 → 43.82 |
| Tactical late | 0.7 / 39.5 / 31.2 / 0.4 | 11.1 / 32.6 / 34 / 33.4 | 5 → 3 | 47 → 109 | 33.83 → 38.43 |
| Tactical Silence | 0 / 37.4 / 33.3 / 0 | 16.4 / 39.9 / 38.1 / 32.2 | 0 → 18 | 42 → 97 | 78.42 → 101.55 |
| Momentum-aware Foundry | 11.8 / 46 / 50.4 / 41.2 | 12.4 / 44.8 / 45.6 / 46.8 | 12 → 8 | 66 → 93 | 39.45 → 43.34 |
| Momentum-aware Ring | 18 / 26.9 / 22.7 / 21.5 | 15.2 / 34.5 / 24.9 / 34.6 | 68 → 73 | 529 → 758 | 38.47 → 43.97 |
| Momentum-aware late | 18.4 / 41 / 36.3 / 29.7 | 21.3 / 44.1 / 39.2 / 43.8 | 3 → 7 | 51 → 102 | 35.19 → 38.04 |
| Momentum-aware Silence | 17.2 / 41.1 / 42 / 26.3 | 24.6 / 46.3 / 45.3 / 40.3 | 3 → 12 | 43 → 93 | 85.58 → 98.10 |

All ten tactical losses were at the Ring, nine at Deep Tear and one at the security hub. All 64 isolated tactical Silence fights were wins on both builds. Eighteen now included a knockout. Treat that as a warning before removing healing, even with the successful campaign route.

### Weapons and Titan

- In 32 protection-build tactical fights per loadout across Memory Fragments and Vale, all six Nova loadouts won every fight. Mean crew actions rose from 23.1 to 25.4 for the Mining Pistol, 21.8 to 23.5 for the Laser Blaster, 19.9 to 22.2 for the Plasma Shotgun, 18.3 to 21.1 for the Rocket Launcher, and 16.8 to 20.0 for Shift Breaker both with and without Corrosive Rounds. Only the first two are owned in the reference save. No clear mod advantage in this sample.
- Rocket Launcher started 30 tactical charges and fired three. The driver cancelled 26, including 22 to use Plasma Burst, with one left unfinished. The Momentum-aware policy fired 19 of 33, cancelling ten. A discharge now earns two pips, yet the scripts often abandon the shot. Check again when Plasma Burst changes. Keep cancellation available to let players respond to danger.
- Titan chassis and reactive policies each still won 64/64. Chassis focus went from 23.09 to 27.25 crew actions and zero to seven KO fights. Reactive component focus went from 25.23 to 32.00 actions and one to three KO fights. The reactive policy recorded 257 interruptions versus 87 for chassis focus. Neither script landed a multi-target attack on this candidate. Revisit the speed and safety tradeoff after Nova changes. Leave Titan armor alone.

### Recovery with Link still active

Withholding Link in the driver isolates the active heal as used by this policy. It leaves Construct and other commands available. The driver rarely uses Construct. The experiment cannot predict what future prevention will replace.

| Start and choice | Wins | KO fights | Items | Link casts |
|---|---:|---:|---:|---:|
| Earned, Nova 1 HP | 252 → 246 / 256 | 69 → 76 | 555 → 767 | 189 → 220 |
| Same, skip Link | 253 → 245 / 256 | 76 → 85 | 891 → 1,150 | 0 |
| Only Nova changed to 170 HP | 256 → 253 / 256 | 7 → 20 | 128 → 272 | 274 → 285 |
| Same, skip Link | 256 → 254 / 256 | 13 → 33 | 311 → 609 | 0 |
| Frozen 327 post-dock | 192 → 192 / 192 | 0 → 2 | 14 → 38 | 18 → 31 |
| Same, skip Link | 192 → 192 / 192 | 0 → 2 | 13 → 42 | 0 |

The candidate’s newly earned post-dock save has 334/489/294/346 HP against the frozen 372/489/308/346, two more Medkit+ and one more Power Cell. The matched table uses the frozen save on both builds. Separately, the new save produced 192/192 wins both ways, one versus two KO fights and 38 versus 45 items. The post-dock start omits the cleared encounter.

### Campaign and historical checks

- The legal main run completed all 30 quests, world-boundary reloads, Vale, Silence and credits with zero assisted actions. On seed 17, Nova ended Titan at 277 HP with no KO instead of 1 HP after a KO. The 1 HP start remains a stress case. The fresh route used four Medkit+ at Deep Tear, up from one, then finished both final phases without a knockout. This is one continuous route.
- Warden timing starts are earned anew on each build. Main-route Basic with healing disabled fell from 118 to 117 wins in 120. The additional loss was seed 3 with a three-second delay. The main save carried six medkits versus seven before. All three other groups still won 120/120. All 72 lock tests won. Vent stopped the burst in 12/12 and Attack let it fire in 12/12. The reverse-order plan triggered the wedge in 10/12 on both builds. Do not attribute route differences solely to the boss.
- Historical fights went from 2,300 to 2,292 wins out of 2,304. On the **same pooled 768 late fights used by the handoff**, Basics rose from 15.3% to 27.7% and skills fell from 84.3% to 71.3%. Nova went 0.4 → 11.5%, Zeke 41.7 → 31.5%, Orion 44.1 → 44.2% and Gh0st 0.2 → 33.0% Basic. Both sets of 128 prepared three-fight sequences finished, with 21 → 58 items. The 84 gear tests went from 83 wins to 82. Focus-durable seed 67 now loses at the security hub as well as Deep Tear.

## Evidence and limits

- The retained matrix has 5,920 unique comparisons, 370 complete sets of 16 seeds and 145,243 commands. No rejected commands, unresolved fights or unexplained bank changes. All starting HP, weapons, mods, builds, unspent AP and enemies matched 327. The 768 overlapping tactical records match the historical-format run of the candidate. Do not add them to the independent count. The driver retains the prior priorities. It now lets the controller resolve automatic targets, including party-wide Nano Repair, instead of supplying a self-only list there.
- CrewDecision records observed starting and ending banks, hit/heal logs, command types and follow-up events. The audit reconstructs payment and capped Basic and ordinary Opening gains and checks them against the observed ending bank. These loadouts do not cover every independent equipment trigger. Focused tests exercise extra rewards, Last Line, multipliers, blocked and missed commands, charge switching and spread. The scripts made no Guard choices in the extended matrix.
- The eight legal-route and comparison tests passed. All other 259 selected app host tests passed on rerun after correcting two Scan tests to use the production single-enemy targeting field. All 51 runtime tests passed. The desktop combat selection passed on rerun after a timeout waiting for the defeat screen. The timeout remains a potential intermittent issue. No wait limit was extended.
- All 12 focused Android tests passed on the isolated API 37 emulator. Coverage includes the Loader opening through Break, one-tap spread attacks, Vale’s opening, ability costs and inspection, double text on the status row, active Link and owner-turn recovery. The paused-clock Loader check now captures the rendered frame before asserting the weakness prompt. The normal Playtest APK also built successfully. No install on the Pixel or changes to the player profiles. Full accessibility, touch pacing, physical-device play, both complete routes and new-player understanding remain open.
- Constructed migration, persistence, reload and progression tests do not establish compatibility with a real version 0 or January 1 Private Beta copy. Neither was available. No existing player save was migrated by this pass.

### Repeat the comparison

Local evidence is under `playtests/artifacts/economy-327/`. The three archives are the one-pip trial (`a`), the zero-minimum trial with the newly earned post-dock start (`b`) and the final `matched` run. The directory also holds tests, screenshots, scripts, source snapshot and checksums. Keep the frozen Build 327 archive separate. The final JSONL SHA-256 is `81137113e02808b66f2bba46d158be19ce738f13336e583ae296037f4bd3529b`. The standard candidate APK SHA-256 is `5870a22a184ea0feb97a589ebef5c288283cc1cabf6a16d22a76ddd709fd44c5`. Use the hash to distinguish it from the frozen APK of the same version.

From the repository root, use a fresh report name and the frozen after-dock file, restored from the baseline archive if needed. The optional fixture changes only the post-dock comparison. The harness still earns and reloads its own save and writes it separately.

```sh
export CREW_BALANCE_REPORT=economy-327-review
export CREW_BALANCE_DOCK_FIXTURE="$PWD/app/build/reports/crew-balance-experiments/pre-b-327-v2/after-dock.json"
./gradlew :app:testDebugUnitTest \
  --tests '*LegalRouteCampaignRunnerTest.compareCombatEconomyFromEarnedStarts' \
  --tests '*LegalRouteCampaignRunnerTest.crewBuildsAcrossSeedsProduceComparableCombatEvidence' \
  --tests '*LegalRouteCampaignRunnerTest.compareLateWeaponsAndArmorInWorldsFiveAndSix'
```

## Decision to make together

I recommend one small test before changing Nova. Keep the economy and healing frozen. Add a separate strategy that banks deliberately for a predictable windup and finishes a launcher charge unless an urgent response intervenes. Keep the original strategies as controls. Compare the first usable turn, actual interruptions, damage taken, healing and items in the same fights. If saving works but demands foreknowledge, discuss how players can anticipate the choice. If saving still costs too much, compare one pricing change at a time. Hold Source Arts and any balance changes until Jason agrees.
