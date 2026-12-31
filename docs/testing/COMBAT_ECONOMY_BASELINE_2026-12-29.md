# Hold the Stars · Before Option B · December 29, 2026

**Decision point.** Keep the phone playthrough at Hank before the badge. The Private Beta can move to allow the intended combat experience. Review the economy-only experiment with Jason next. All numbers below use the current gameplay rules. No participant sessions or new device runs took place.

## What matters for the first comparison

1. **Try to make a saved attack worth waiting for.** In 256 late earned tactical fights, Nova had fewer than two pips on 485 of 487 Blast Wave casts. Even the new script that looks for opportunities to build Momentum was below two on 345 of 461 casts. A two-pip minimum will change when players can interrupt a formation. Record the first legal cast, missed opportunities and enemy actions prevented. These counts describe current choices. They cannot predict how many casts will be lost once choices change.
2. **Measure whether a Basic sets up a decision.** The new script nearly reaches the proposed party Basic range on existing rules. Comparing the old script against the new one would credit the redesign for behavior the script produces by itself. Keep the same policies across builds. Measure how often the same character follows a Basic with a skill, the spend, and whether the result was useful.
3. **Keep Link active during the first comparison.** Skipping it can drive up supply use with almost no change in wins. Use the same recovery policy in both builds. Later test whether Orion and the new prevention tools replace enough of that recovery.
4. **Hold enemy stats steady.** Weapons already matter to skill damage. Check for double rewards from both stronger weapons and more frequent powered attacks before increasing any base damage.

## Matched fights

Each policy used 13 isolated encounters × four builds × 16 seeds. The 12 original scenes include Vale. Silence was added as a separate fight from the same late start. The actual sequential finale was also exercised on the legal campaign route. No carryover is assumed between isolated rows.

| Policy | Wins / 832 | Fights with KO | Mean crew actions | Mean enemy actions | Mean simulated seconds | Items |
|---|---:|---:|---:|---:|---:|---:|
| Basic only, lowest HP | 374 | 680 | 29.02 | 15.94 | 60.53 | 0 |
| Highest base power, lowest HP | 821 | 185 | 21.45 | 5.19 | 34.21 | 0 |
| Highest base power, highest max HP | 827 | 184 | 19.18 | 5.41 | 30.45 | 0 |
| Existing tactical | 828 | 88 | 24.99 | 6.56 | 39.93 | 717 |
| Momentum-aware tactical | 825 | 86 | 25.78 | 7.45 | 41.38 | 689 |

Means include defeats. A KO fight has at least one observed crew knockout. The power policies choose the largest available offensive base power, including area attacks, and fall back to Basic. Only the two tactical policies here choose heals or items. The new heuristic keeps tactical recovery, prioritizes live windups and ally Openings, and weighs weapon shape, charge time, remaining HP and the next pip benefit. It changes targeting as well as command choice. The unspent control won 207/208 tactical and 206/208 Momentum-aware. No claim of optimal play or human pacing.

### Same four late encounters on earned starts

| Actor | Tactical Basics | Momentum-aware Basics | Tactical skill casts spending 2–3 | Momentum-aware casts spending 2–3 |
|---|---:|---:|---:|---:|
| Nova | 13/1,894 (0.7%) | 359/1,952 (18.4%) | 36 | 269 |
| Zeke | 415/1,050 (39.5%) | 449/1,094 (41.0%) | 74 | 225 |
| Orion | 262/841 (31.2%) | 318/877 (36.3%) | 35 | 104 |
| Gh0st | 9/2,005 (0.4%) | 616/2,073 (29.7%) | 4 | 388 |
| Crew | 699/5,790 (12.1%) | 1,742/5,996 (29.1%) | 149 | 986 |

Both won 256/256. Mean crew actions rose from 22.62 to 23.42. Nova followed a Basic with a skill on her next command 6 versus 270 times. Gh0st did so 4 versus 412 times. Skills triggered 1,833/2,118 versus 759/2,060 per-target follow-ups. Estimated overflow was 94 versus 209 pips. Count each action once even if it consumes several marks. The [handoff](../design/COMBAT_ECONOMY_AND_SOURCE_ARTS_OVERHAUL.md) pooled three start/policy groups. Its overall proportions and this subset have different denominators.

### Ring recovery

The control withholds active Link from the test driver. No ability, enemy or character was altered. The tactical policy rarely uses Construct, so this does not measure the complete healing redesign.

| Start | Link choice | Wins | Fights with KO | Items | Link casts |
|---|---|---:|---:|---:|---:|
| Earned, Nova 1 HP | Available | 252/256 | 69 | 555 | 189 |
| Same | Skipped | 253/256 | 76 | 891 | 0 |
| Only Nova changed to 170 HP | Available | 256/256 | 7 | 128 | 274 |
| Same | Skipped | 256/256 | 13 | 311 | 0 |
| After shopping, rest and dock fight | Available | 192/192 | 0 | 14 | 18 |
| Same | Skipped | 192/192 | 0 | 13 | 0 |

The fresh production route also carried Nova at 1 HP after a Titan knockout. The 170 HP case is a deliberately constructed sensitivity check. The post-dock save was earned from the packaged middle checkpoint through public controls, saved and reloaded. It has 372/489/308/346 HP in Nova/Zeke/Orion/Gh0st order before build allocation and omits the cleared dock encounter. Compare within rows of the same start. Every pair where the tactical script never used Link produced identical command records with Link withheld.

### Weapons, Titan and Warden

- **Weapons.** Only Nova's loadout varied on the protection build at Memory Fragments and Vale, 32 fights per policy per weapon. With no forced Basic, tactical wins stayed at 32/32. Crew actions averaged 23.1 with the Mining Pistol, 21.8 with the owned Laser Blaster, 19.9 with the Plasma Shotgun, 18.3 with the Rocket Launcher and 16.8 with the Shift Breaker both with and without Corrosive Rounds. The shotgun, launcher and both Shift Breaker variants are equipment fixtures. Only two rockets fired across the 32 tactical fights. Across all three weapon policies, 192 charges started, 179 fired and no command switched away during charge. A separate unit check covers Guard cancellation and restarting the charge. The older forced spread demonstration is separate.
- **Titan.** Same offense selection, 64/64 wins each. Chassis priority averaged 23.09 actions and zero KO fights. Targeting a preparing component first averaged 25.23 and one KO fight. Interruptions rose from 54 to 94. Chassis priority still produced 128 multi-target hits with 21 interruptions on those actions. Recheck after pricing Blast Wave.
- **Warden.** Both earned routes and four delays reproduced 118/120 main and 120/120 completionist wins without healing on Basic. Across 12 paired lock tests, the vent stopped the first burst every time. Attack let it fire every time. The 480 timing rows and 72 lock rows are separate.

## Verification and reuse

- Build 1.3.243 (327), `0b439219873185eb1103a7f888e1a1e17c02ac74` with the [workshop pass](WORLD1_WORKSHOP_2026-12-29.md) working changes. Frozen normal Playtest APK SHA-256 `35680ea21e2e6e1ac98f44d0f28770736c912a72af509422a01f76a1fe00433c`. This is the local standard package. The isolated Pixel build has its own hash. No install or existing profile changes.
- Local ignored directory `playtests/artifacts/pre-option-b-327/` contains the APK, source patch, fixture copies, prior evidence, run commands, harness sources, hashes, checks and campaign logs. The authoritative new archive is `pre-b-327-v2.tar.gz`, SHA-256 `2733836e2374d722a5c0f3578205c53cf6ef4ceb85fe95473ef26429e46f3afc`. Discard the first exploratory offense results. That driver missed implicit area tags on Blast Wave. The corrected Titan comparison includes 270 Blast Wave casts.
- The original 2,304 fights and 384 attrition fights reproduced byte for byte before and after extending the tests. All 128 prepared three-fight sequences finished. The previous 84-row gear file had different starting HP. The fresh reruns matched one another, with a defeat at Deep Tear, focus-durable, seed 67. Use those new rows for gear regression.
- The extension has 5,920 unique rows, 370 complete sets of 16 seeds. This includes the 4,160 main comparisons, 128 Titan, 1,152 additional recovery and 480 additional weapon cases. Its 768 overlapping tactical records match the original field for field. Do not add the two report totals together. Five exact policy replays are excluded. All 135,256 queued player commands reconciled with the recorded banks. No rejections or timeouts. No Guard commands in these scripts. The per-command trace includes eligibility, reasons, timestamps, charge state, misses, damage, net Stability loss, effective direct healing and per-target follow-ups. `spend327`, `basic327` and `overflow327` use the historical positive-power rule and these loadouts. Use actual resolved spend and gains on the new economy. Preserve the raw before/after observations.
- All 148 focused host checks passed across two suites (54 campaign and persistence, 94 comparison and combat). The second full run reproduced the extended report, the post-dock snapshot and all three historical comparison files byte for byte against the fresh run. Extended JSONL SHA-256 `7c753f0d6dab3088b76e4ef421de7123a691326a9f32f97e975cb74b932353ca`.
- Fresh automated campaign through all 30 main quests and credits, world-boundary reloads and zero assisted combat actions. Other checks covered earned equipment, both bosses, crew adoption, nested rollback, NG+, persistence and opening migration. Version 1 copies include the opening and Hank saves and 16 historical repository slots. Version 0 was exercised with constructed migration tests only. No real version 0 or January 1 beta sample was available in the examined fixtures. Full candidate compatibility, blind starts, accessibility, mobile pacing and the uninterrupted demo remain open.
- Run from the root with a fresh report name and the default shipping tempo, reactive Cover and 16 seeds. Output goes to `app/build/reports/crew-balance-experiments/<name>/`. Archive before reuse. Compare on checkpoint, start, room, policy, build and seed. Check identical inputs, especially the newly earned post-dock save, before attributing differences.

```sh
CREW_BALANCE_REPORT=pre-b-recheck ./gradlew :app:testDebugUnitTest \
  --tests '*LegalRouteCampaignRunnerTest.compareCombatEconomyFromEarnedStarts' \
  --tests '*LegalRouteCampaignRunnerTest.crewBuildsAcrossSeedsProduceComparableCombatEvidence' \
  --tests '*LegalRouteCampaignRunnerTest.compareLateWeaponsAndArmorInWorldsFiveAndSix'
```

Return to [Resume in Codex](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) before planning further work.
