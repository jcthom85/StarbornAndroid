# Hold the Stars · World 1 polish plan

**The Mines · Full campaign · Spoilers through the World 2 landing**

World 1’s strongest scenes give the player a job to do with someone they care about. At the bench, Jed holds the housing while Nova fits the coil. At the lift, he holds the brake alone. By the time the Warden targets the crew, the player should know how to take the other side of a job with Zeke.

Use that relationship as the standard for the next pass. The question after a scene is “What did the player do that made this matter to them?”

## Creative decisions to preserve

- **Nova and Jed share Nova’s theme by design.** Jed has too little screen time for a separate melody to build the emotional weight his sacrifice deserves. Time spent with Nova gives the player time to grow attached to the music they share. At the lift, the familiar melody carries those memories into his farewell. Keep the melody recognizable through changes in arrangement, instrumentation and silence. Do not introduce a separate Jed theme.
- **Give items through the ordinary item cards.** At breakfast, keep one Cryo-Inductor, two Scrap Metal and one Ration Pack as three normal pickups. Keep the workshop and lift payouts on the same system. No special kit or compact rewards popup.
- **Polish the main campaign through the crash.** Preserve the transition to World 2 on Android and desktop and protect existing saves. Standalone demo production comes later. The old BurgQuest demo has no bearing on this work.
- **Keep the chapter’s scope stable.** Spend the effort on existing encounters, rooms and relationships. Avoid extra compulsory fights, major systems, currencies, party members and tutorial sequences.

The checklist below tracks future work. Dialogue, staging and timing suggestions are experiments. Check them against the playable build and later story before treating them as final.

## Development order

| Milestone | Deliverable | Pass |
|---|---|---|
| A | Combat audit, balance measurements and encounter redesign | 1 (Complete) |
| B | Iron Warden partnership encounter | 1 (Complete) |
| C | Nova’s ambition, Jed’s farewell and Zeke’s complicity | 2 (In progress) |
| D | Environmental interaction and visible consequences | 3 (In progress) |
| E | Logistics pacing, descent and Fork | 4 (Implemented, first-time playtest pending) |
| F | Signature illustrations and the answering lamps | 5 (Complete · first-time recall check in I) |
| G | Interface hierarchy and physical feedback | 5–6 (Complete · first-time observation in I) |
| H | Music, sound design and emotional timing | 6 (Engineering complete · listening and device feel pending in I) |
| I | Campaign regression and blind playtests | 7 (Automated regression complete · phone listening & blind sessions open) |
| J | Revisions based on observed player behavior | 7 |

A and B are complete. The C and D prototypes reached Internal testing in 1.3.215 (299) and 1.3.216 (300) respectively. Build 1.3.217 (301) brought E, the revised Loader lesson and the defeated-enemy fix to Internal testing, 1.3.218 (302) added the five Milestone F illustrations and answering lamps, and 1.3.219 (303) brings the Milestone G interface, four-tier dialogue and transition pass to the Pixel 8a playtest build. Phone audio, discovery and player recall still need observation.

## Pass 1 · Make every fight ask a different question

**Critical · Large**

### A · Audit the entire chapter

- [x] Inventory every required, optional and roaming encounter. Record party state, enemy behavior, available skills, talent paths, gear, healing supply and opportunities to rest.
- [x] Trace damage, Stability, Guard, elemental effects, statuses, cooldowns, costs, action timing and interruptions. Check how clearly the player can see cause and effect.
- [x] Compare earned main-route and completionist saves. Include unspent AP, both initial talent choices, sensible alternative equipment, fast and deliberate inputs, and runs with and without healing.
- [x] Compare basic attacks, defensive play, targeted abilities and coordinated play. Record battle duration, actions, damage taken, knockouts, items, retries and whether the intended mechanic mattered.
- [x] Tune one related group of variables at a time. Keep basic attacks useful. Check whether thoughtful choices make a visible difference before making enemies tougher.

| Encounter | Decision to bring forward |
|---|---|
| Faulted Loader | How does exploiting a weakness break Stability, and what can I do while the target is Broken? |
| Security Post Bulwark | How can I get through Guard? |
| Echo Borers | What do their behavior and elemental responses tell me to try? |
| Riot Control Post | Can I use what I learned under greater pressure for optional supplies? |
| Pressure Hauler | Is my build ready for a substantial optional challenge? |
| Cargo Lift | When does Blast Wave justify hitting the whole group? |
| Launch Checkpoint | Which threat needs to go down first? |
| Iron Warden | How can Nova and Zeke protect each other, and in which order should they act? |

#### Milestone A audit findings, measurements and tuning (completed)

Automated multi-seed simulation harness: `World1CombatAuditTest` (14 earned campaign checkpoints from `GameBootstrap.newGame`, 20 seeds per cell across basic, delayed-input, defensive, greedy-skill, target-priority, and coordinated policies, plus 0-AP, Saboteur, Improviser, Protector, Disruptor, and completionist geared loadouts).

##### 1. Chapter inventory & economy baseline
- **Progression & AP budget**: Main route reaches `Lv 4` (`6 AP` before Iron Warden from `w1_mq01`, `w1_sq03`, `w1_mq03`; `8 AP` entering World 2 after `w1_mq05`), unlocking `Arc Tether` (start), `Cryo Vent` (`w1_mq01`), `Hydraulic Kick` (`w1_sq03`), `Blast Wave` (`w1_mq03`), plus Lv 4 `Smoke Bomb` (Nova) and `Bulwark Stance` (Zeke). Completionist route reaches `Lv 5` before Iron Warden with the same `6 AP` pre-Warden / `8 AP` post-Warden budget, `SCOUTED` riot-frame vent intel (`ms_w1_warden_vent_intel`), and crafted/looted gear (`Arc-Welder Rig`, `Brawler Rig`, `Corrosive Rounds`, `Impact Node`, `Recoil Dampener`, `Armor Plating Mk I`, `Papaw's Marine Slide Rule`, `Stability Gyro`, `Focus Conduit`, `Precision Sight`, `Starbar Crunch`).
- **Sustain & shop boundary**: Players accumulate `7–13 Medkits`, `12–15 Ration Packs`, and `505–746 Credits` by Launch Bay, with repeatable free rest stops at `mine_shoring` (completionist) and `launch_lift` (pre- and post-farewell). Both World 1 merchants (`General Store` and `Scrapper's Contraband`) live in Homestead Trade Row (`hub_1_homestead`); once Nova crosses into Logistics (`w1_mq02`), Field Kit Tinkering is the sole equipment customization path for the remainder of World 1.

##### 2. Baseline defects & balance gaps identified
1. **Faulted Loader (`workshop_yard`)**: Stale solo-Nova `enemy_instances` overrides (`55 Max HP, 18 Stability`) in `rooms.json` clobbered `EnemyPresentation`'s duo Guest-Jed scaling. Jed's `Prybar Pin` + Nova's `Arc Tether` killed the Loader in two hits (`0.0` enemy turns, `0.0` damage), skipping the `"Opening Exploited!"` tutorial payoff modal and producing `0.0%` combat difference between unscouted (`01a`) and relay-scouted (`01b`) runs.
2. **Guard-Break encounters (`admin_security`, `mine_checkpoint`, `launch_lift`)**: `Acoustic Bulwark` entered combat with `statusEffects = []` and `Speed 8` (`0.20–0.60` ATB). On coordinated play, `E.Guard = 0.00` and `G.Brk = 0.00` across all three encounters: the Bulwark died in `3.1` actions (`0.0` damage) at Security Post before ever raising `Barrier Field`, contradicting the tutorial prompt, never firing `GUARD BROKEN!`, and giving `Blast Wave` zero barriers to break at Cargo Lift.
3. **Med-Bay Siren Skimmers (`medbay_vents`)**: Dual `Speed 21` Skimmers outsped solo Lv 2 Nova (`Speed 19`), resisted Physical (`+50`), and cycled 2-turn `Sonic Shriek` (`Optics Static` + `Discord`) and `Volatile Swell` (`Shield`), dragging basic-attack runs to `117.9s` (`33.6` enemy actions) and coordinated runs to `48.3s` (longer than The Iron Warden boss).
4. **Echo Borers (`mine_alpha`, `launch_access`)**: Aggressive/Striker AI weights scored `Gnaw` above `Burrow` on every turn (`0.00` `Burrow` uses across 280 baseline fights), and Shock-insulated (`+50` Shock) Borers could still be 100% turn-skipped by `Arc Tether`'s `Short` status, allowing blind Shock/skill spam to outperform `Cryo Vent` (`Brittle`) + Physical follow-ups.
5. **Mid-chapter flat-DR cliff & Pressure Hauler (`mine_conveyor`)**: Legacy `STR 3–6` non-boss stats against `Flux Liner` (`DR 5`) and `Surge Harness` (`DR 9`) dealt `1–3` HP per hit (`0.0–9.6` total damage per encounter, including `0.0` damage and `0.0` turns from the elite optional `Pressure Hauler`), rendering `Guard`, `Discord`, `Protector` talents, and healing items irrelevant until a sudden 30x damage cliff at The Iron Warden (`STR 24`, `184–341` damage).
6. **Level-4 `Smoke Bomb` (`nova_smoke_bomb`)**: `CombatActionProcessor.applySkillSpecialCases` returned `handled = true` after applying `+15` Evasion, dropping its authored `status_applications: ["shield"]` (`25%` incoming damage reduction).

##### 3. Implemented changes & before/after measurements (20 seeds per cell, `0 AP` default gear unless noted)
- **Group 1 (Opening & Med-Bay)**: Restored duo `Faulted Loader` stats (`175 Max HP, 120 Stability, STR 10, SPD 12`, `0.62` opening ATB) and wired `ms_w1_mq01_loader_inspected` into `ExplorationBossIntel` (`SCOUTED: SPLIT RELAY STRIP` — `Exposed` 2 turns, `-25%` Stability, Nova `+1 Momentum`). Trimmed solo `medbay_vents` `Siren Skimmer` (`46 Max HP, 22 Stability, SPD 18`) and `sonic_shriek` (`72` power, `3`-turn cooldown).
- **Group 2 (Active barriers & Guard Break)**: Seeded initial active barriers on World 1 `Acoustic Bulwark` (`Guard` + `Shield`, 2 turns) in `admin_security`, `mine_checkpoint`, and `launch_lift` (plus initial `Shield` on `launch_lift`'s `Resonance Buoy`), and tuned duo Bulwark stats/opening ATB so unstripped barriers punish passive play without softlocking basic attacks.
- **Group 3 (Echo Borer behavior & Shock insulation)**: Added `AuthoredEnemyPattern` (`burrow -> gnaw -> gnaw`, staggered offset, `echo_borer#1` starting burrowed in `mine_alpha`), gated `burrow` on `self_not_brittle` so `Cryo Vent` freezes claws above ground, and prevented hostile `Short` application against enemies with `Shock >= 50` insulation.
- **Group 4 (Target priority, elite build check & `Smoke Bomb`)**: Restored `Smoke Bomb`'s `Shielded` + `+15` Evasion self-application; tuned duo `Resonance Buoy`, `Dominion Dampener`, and roaming `Pressure Hauler` (`520 Max HP, 180 Stability, STR 18, SPD 13, 35% status resist`, `0.88` opening `Slide Slam` into accelerated `0.72` ATB `Hydraulic Overheat` follow-up).

| Encounter & comparison | Baseline (Dur / P.Act / DmgIn / Key) | Tuned (Dur / P.Act / DmgIn / Key) | Tactical question verified |
|---|---|---|---|
| **Faulted Loader** (`BASIC_NO_HEAL`: Unscouted → Scouted) | `28.1s / 8.2 / 2.6` → `28.1s / 8.2 / 2.6` (`0%` delta) | `29.4s / 8.2 / 40.7` → `19.9s / 6.1 / 23.1` (`-43%` DmgIn) | Relay inspection visibly cuts actions & damage |
| **Faulted Loader** (`COORDINATED`: Unscouted → Scouted) | `15.3s / 5.2 / 0.0` → `15.3s / 5.2 / 0.0` (dies mid-tutorial) | `15.4s / 5.2 / 1.2` → `13.0s / 4.0 / 0.0` (Turn-1 Break) | Preserves tutorial payoff + rewards scouting |
| **Security Post Bulwark** (`BASIC_NO_HEAL` vs `COORDINATED`) | `14.1s / 5.0 / 0.3` vs `7.6s / 3.1 / 0.0` (`0.00` G.Brk) | `50.2s / 15.7 / 41.9` vs `20.0s / 6.8 / 7.4` (`1.80` G.Brk) | `Hydraulic Kick` strips active Guard (`-82%` DmgIn) |
| **Med-Bay Skimmers** (`BASIC_NO_HEAL` vs `COORDINATED`) | `117.9s / 20.8 / 18.3` vs `48.3s / 9.1 / 6.3` | `62.6s / 11.6 / 6.8` vs `22.1s / 4.6 / 2.0` | `Cryo Vent` drops flyers fast without 2m slog |
| **Echo Borers** (`BASIC` vs `GREEDY` vs `COORDINATED`) | `35.5s / 7.3` vs `29.0s / 4.5` vs `26.8s / 3.1` (`0.00` Burrow) | `47.0s / 52.7` vs `36.7s / 31.2` vs `30.7s / 29.6` (`2.55` Burrow) | Freeze locks `Burrow`; Physical punishes `Brittle` |
| **Riot Control Post** (`BASIC_DELAY_1500` vs `COORDINATED` vs `Geared`) | `47.9s / 11.8` (`0` KO) vs `20.5s / 1.7` vs `27.8s / 4.6` | `51.6s / 86.7` (`4` KOs) vs `33.8s / 45.8` (`0` KO) vs `33.4s / 37.0` | Real optional pressure; Guard Break + gear shine |
| **Pressure Hauler** (`BASIC` vs `0-AP COORD` vs `Geared COORD`) | `19.3s / 1.6` vs `14.9s / 0.0` vs `20.2s / 0.0` (`0.0` E.Act) | `44.8s / 106.5` vs `24.4s / 30.2` vs `22.4s / 21.8` | Elite check rewards `4 AP` investment & mods |
| **Cargo Lift** (`NO_BLAST` single-target vs `COORDINATED` `Blast Wave`) | `22.3s / 7.2 / 7.9` (`0.00` G.Brk) vs `17.3s / 5.9 / 1.2` | `28.6s / 9.1 / 33.7` vs `20.1s / 6.6 / 24.9` (`2.25` G.Brk) | `Blast Wave` shatters dual shields & stuns group |
| **Launch Checkpoint** (`FOCUS_DAMPENER_FIRST` vs `COORDINATED`) | `20.7s / 7.0 / 8.6` vs `17.3s / 6.1 / 2.1` | `22.5s / 7.4 / 36.9` vs `20.8s / 6.9 / 24.1` (`19.3` Saboteur) | Dropping fast Buoy first cuts blind/weak & damage |
| **Iron Warden** (`0-AP`: `BASIC 0ms` / `1.5s` / `3.0s` vs `VENT` / `WEDGE`) | `20/20` (`184`) / `19/20` (`324`) / `17/20` (`341`) vs `126` / `131` | `20/20` (`184`) / `19/20` (`323`) / `16/20` (`335`) vs `126` / `125` | Baseline preserved; confirms Milestone B timing gap |

##### 4. Remaining concerns & recommendations for Milestone B and later passes
- **Iron Warden opening decision window (Milestone B priority)**: On the earned main-route save (`Lv 4`, `0 AP` spent), zero-delay `BASIC_NO_HEAL` still out-races the first lock (`20/20` wins, `184.0` DmgIn, `0.05` bursts/fight), whereas realistic reading/selection delays (`1.5s` and `3.0s` before tapping a ready portrait) drop basic-attack win rates to `19/20` (`7` KOs, `1.40` bursts/fight) and `16/20` (`13` KOs, `2.15` bursts/fight). Conversely, deliberate partnership responses—`WARDEN_VENT` (`Zeke Shatter Blow -> Nova Arc Tether`, `126.0` DmgIn, `18/20` vents) and `WARDEN_WEDGE` (`Nova Arc Tether -> Zeke Shatter Blow`, `124.9` DmgIn, `17/20` wedges)—cut damage by `~32%` below zero-delay basic attacks and `~49%` below `WARDEN_MISS` (`243.2` DmgIn), while completionist `SCOUTED` intel + geared builds reduce incoming damage to `37.5–55.4`. Milestone B should focus directly on giving slower readers a protected first-lock window and unmistakable non-numeric feedback for Vent, Wedge, Guard, and Stability Break.
- **Zeke Shock infusion vs. `Brittle` Physical follow-ups**: Because Zeke's `Shock Fists` infuse untyped `Shatter Blow` with Shock (`ModLoadoutCombatTest` & `WardenLockOn` contract, later customizable via World 2+ `Cryo Bypass`), Nova herself is the Physical `Brittle` cash-in partner in World 1 (`Hydraulic Kick`, `Breaker Bolt`, `Scatter Charge`, `Mining Pistol`) while Zeke provides `Discord` mitigation and `Zeke's Opening`. Keep this role split intact so `WardenLockOn` Shock grounding is unaffected.
- **Consumable stockpile & Logistics merchant cutoff (Pass 4 review)**: Even with smoother mid-chapter enemy pressure (`20–55` incoming damage per encounter), free rest stops around `launch_lift` allow players to carry `7–13 Medkits`, `12–15 Ration Packs`, and `505–746` unspent Credits into the World 2 crash. During Pass 4's pickup pacing audit, verify whether `launch_checkpoint`'s extra ground consumables are still needed on top of the post-farewell rest stop or should be conserved as Sector 9 crash-site cushion.

#### Loader tutorial follow-up during Milestone E

Jed’s Prybar Pin boosts Nova’s hit. Arc Tether exploits the Shock weakness for double Stability damage. The enemy card labels the bar, then shows **Broken +25%** while the bonus applies. Inspection shows zero Stability during recovery. The victory recap attributes the Momentum gain to Jed’s opening.

The old lesson declared success after Arc Tether even if the Loader still had Stability. The new lesson waits for a real break. The crew charges normally while the Loader waits. Once a crew member is ready, the player has 3.2 seconds of protected decision time. Opening a command menu still pauses combat. The first direct attack in that window cannot randomly miss. An action ends the protection, including a choice to guard. Tutorials-off combat keeps its ordinary timing and hit rolls.

| Production assets, seeds 1–20 | Stability before Pin | After Pin | After Arc Tether | Bonus hit after a 3-second wait |
|---|---|---|---|---|
| Relay inspected | 90 | 67 | Broken in 20/20 | 20/20 |
| Relay skipped | 120 | 102 | 33 left in 20/20 | 20/20 after finishing the break with basic attacks |

`OpeningCombatRuntimeTest.loaderTutorialShowsTheBreakAndLeavesAnActionForThePlayer` uses a level-one fixture, real combat rules and scripted input. These results measure the opportunity to act. Ask first-time players which hit broke the Loader and why their next move mattered.

### B · Make the Warden a test of partnership

The [previous timing study](WORLD_1_DEMO_PLAN.md#what-the-new-timing-runs-show) found that immediate basic attacks without healing broke the first lock and won 30 of 30 main-route fights. With a three-second delay before character selection, the same strategy broke only three first locks and still won 27 fights. These are controller results from specific earned states. Use them to test whether players can win without understanding the attack.

- [x] Give the first target warning room to register. Test a protected opening decision before the active clock resumes. Check targeting, skill availability and the view with the action drawer open.
- [x] Make the outcomes below recognizable through motion, sound and the enemy’s visible state. A player should be able to tell what happened even with damage numbers hidden.

| Response | Intended result |
|---|---|
| Zeke uses Shatter Blow, then Nova uses Arc Tether | Vents discharge, Triple Burst stops and the Warden is exposed |
| Nova acts first with Arc Tether, then Zeke uses Shatter Blow | A weaker burst and a brief opening through the shield |
| The target defends | Substantially reduced damage |
| Another strategy breaks Stability in time | A clearly attributed interruption |
| The party ignores the warning | A meaningful, recoverable hit |

- [x] Stage Zeke holding the mechanism open. Try “Nova! I’ve got it!” Give the player the next action. Let the workshop parallel land without an explanatory flashback.
- [x] Review attack impacts, hit timing, sound sync, reactions, breaks, numbers, knockouts and victory transitions across the chapter.

**Ready when** deliberate play has a measurable advantage, slower players can respond, several strategies work and first-time players can explain why they won.

#### Milestone B status (Complete)

The first shield lock waits for a ready portrait before its 3.2-second protection starts. Committing an action ends the hold. For an eligible pair, the first ready portrait also sets a minimum on the slower partner’s gauge so both can be ready within three seconds. This prevents desktop auto-selection from opening Nova’s menu and freezing a late Zeke. Manual selection stays available. A deterministic test uses 79.99% and 40% starting gauges and checks that the Warden stays at 20% until both are ready. Zeke’s Shock Fists now count as grounded Shock during the lock, so an ordinary attack no longer gets an unintended fourfold Stability bonus. In the 30 immediate main-route fights, all 30 first bursts fired and the party still won every fight.

Zeke holds the seam and calls “Nova! I’ve got it!” Nova moves to the front with a full gauge. The player still chooses her action. Vent cancels the burst and exposes the Warden with the shield still up. Wedge weakens the burst and leaves a gap. Both skill drawers keep the relevant response visible. The workshop parallel plays out through the controls.

##### What caused the regression

The comparison used the same 20 main-route seeds for each change. ATB is the combat turn gauge. Damage is mean incoming damage per fight, including losses, before subtracting any healing.

| Change from the code at handoff | Vent damage | Wedge damage |
|---|---:|---:|
| No change, 0.82 gauge floor and two turns of Exposed | 121.5 | 120.0 |
| Remove only the floor | 188.1 | 198.1 |
| Shorten only Exposed to one turn | 107.4 | 120.0 |
| Reconstruct the earlier run with neither edit | 198.2 | 198.1 |

The reported damage near 198 matches the version before the last two edits. Keep the 0.82 floor after Vent and Wedge. Keep two turns of Exposed so recovery can consume one and still leave a usable opening. Neither individual change moved three-second basic wins above 4/20.

The audit advances the production controller in 50 ms steps. The first shield lock stayed at 0.20 through the three-second selection delay. Disabling the hold also gave 4/20 wins. Restoring Zeke’s old basic attack gave 17/20 wins at the cost of 19 accidental first breaks. With the unintended break fixed, the crew repeatedly took gas while choosing a portrait. Starting only the later burst at 0.20 gave 8/20 wins. Starting only gas at 0.50 gave 19/20.

In the Launch Bay with Zeke, gas and unshielded burst preparations now start at 0.50 instead of 0.68. The shield lock still starts at 0.20. This gives players half a gauge to respond later in the fight without changing damage, health, saves or other encounters.

##### Main route · 20 seeds per strategy

`World1CombatAuditTest` with `W1_AUDIT_TAG=milestone_b`, earned level 4 save, no AP spent. Cells give wins and mean damage. Basic attacks here use no healing. Immediate response and missed-warning policies allow emergency healing, so the comparable healing-enabled attack control is 20/20 at 200.9 damage in the final run.

| Strategy | Milestone A | Reported at handoff | Final |
|---|---:|---:|---:|
| Basic, immediate | 20/20 · 184.0 | 20/20 · 183.5 | 20/20 · 176.6 |
| Basic, 1.5 s | 19/20 · 322.5 | 18/20 · 351.1 | 19/20 · 265.7 |
| Basic, 3 s | 16/20 · 334.6 | 4/20 · 438.8 | 19/20 · 206.6 |
| Guard | 20/20 · 149.3 | 20/20 · 150.3 | 20/20 · 140.2 |
| Vent | 20/20 · 126.0 | 20/20 · 198.2 | 20/20 · 100.1 |
| Wedge | 20/20 · 124.9 | 20/20 · 198.1 | 20/20 · 113.6 |
| Ignore | 20/20 · 243.2 | 20/20 · 272.5 | 20/20 · 270.3 |

**Three seconds before every ready portrait, no healing**

| Strategy | Wins | Mean damage | Crew KOs |
|---|---:|---:|---:|
| Basic | 19/20 | 206.6 | 2 (35 at handoff) |
| Vent | 20/20 | 142.6 | 0 |
| Wedge | 19/20 | 229.4 | 2 |
| Guard | 20/20 | 198.6 | 0 |

Delayed Vent cut damage by 31% against the same-delay control. Eighteen first locks vented and two broke through Stability. Guard also prevented every KO. Delayed Wedge is less forgiving. Taking a weaker shot to get an opening can still cost more over the whole fight than attacking. The audit now checks for slow wins, deliberate interrupts and the damage advantage of immediate responses.

**Completionist exception.** With the fully equipped `comp_geared_built` build, basic attacks broke 18/20 first locks immediately and 20/20 at 1.5 seconds. All five strategies won 20/20. Mean damage was 22.6 for immediate attacks, 14.0 for Vent and 15.9 for Wedge. This is a reward for preparation, but these players may miss the partnership beat. Include a fully equipped player in the blind test before deciding whether the fight needs more pressure.

##### Independent timing check · 30 seeds per condition

`LegalRouteCampaignRunnerTest.wardenTimingAndHealingFromEarnedLaunchSave` used earned launch saves. Main-route basic attacks without healing are shown below.

| Delay | Handoff wins → final | Mean damage before → after | Crew KOs before → after | Final first bursts fired |
|---|---:|---:|---:|---:|
| Immediate | 30 → 30 | 167.6 → 162.2 | 0 → 0 | 30 |
| 750 ms | 30 → 30 | 244.9 → 139.2 | 3 → 0 | 30 |
| 1.5 s | 28 → 30 | 352.8 → 243.7 | 7 → 2 | 29 |
| 3 s | 13 → 29 | 432.8 → 199.4 | 41 → 3 | 29 |

All healing-enabled and completionist conditions won 30/30. The full matrix covers 480 fights. Timing changes turn order, so damage need not rise steadily with delay. In the separate 72-fight scouted and unscouted comparison, every strategy won. All 12 planned and 12 late Vents cancelled. Ten Wedges weakened the shot and two locks broke first. In the six scouted seeds, Vent and attacks took essentially equal total damage (179.3 and 179.2). The cancellation is reliable here, the overall damage advantage varies by build and seed.

The full audit covers 3,580 fights at 14 checkpoints. The root scratch folder `build/reports/world1-combat-audit/` contains `milestone_b-fights.csv`, `milestone_b-summary.md`, `warden-timing.csv`, `warden.csv` and the `b_handoff-*` comparisons. The encounter captures live in `desktopApp/build/reports/authored-encounters/`.

**Verification.** The runtime suite passed 45 tests, the selected app suites passed 316 and the full desktop suite passed 357. Two additional tests require external player saves and were skipped, one on each platform. Android instrumentation compiled and all three Warden cases passed on the emulator. The review archive `build/reports/world1-combat-audit/Warden-review.zip` includes the tables, raw comparisons and captures.

##### Readability and remaining playtest work

With damage numbers off, the desktop captures distinguish all five outcomes. Vent clears the target and shows cyan discharge and Exposed. Wedge keeps the target, shows the gold wedge, then the gap. Guard shows a blue shield and GUARDED. A cracked shell and STABILITY BROKEN identify the other interruption. An undefended burst shows BURST HIT on the target without the shield. The compact drawer covers part of the boss, but keeps the threat and response hints readable. The Android emulator also passed the scouted Vent, unscouted Wedge and compact 1.3× text cases. With numbers enabled, the compact hit briefly overlaps the wedge. The gold gap remains visible afterward.

The shared impact timing follows the 360 ms skill wind-up. Triple Burst uses three recoil and sound beats. Guard and Stability breaks have separate labels and sounds, and the killing blow stays visible into victory. Still check live audio sync, KO readability and brief impact labels on a small phone with first-time players. Ask them to explain the two orders unaided. A 3.5-second exploratory basic-attack run won only 7/20, so the three-second result does not establish accessibility at longer delays.

**Carry into C.** Check Nova’s ambition against later lore before committing to the optional projector. Let the player recognize the workshop partnership at the Warden without a flashback. Preserve the spare, farewell, ordinary item grants and shared Jed/Nova melody. Test whether “Hold to transmit” leaves room for Zeke’s answer and whether the emotional beat works for players who missed the bunk scene.

## Pass 2 · Give Nova something ordinary to lose

**Critical · Medium**

- [x] Check the campaign lore for what Nova has seen beyond the shield and what she wants before the Fork. Give her one specific ambition that exists independently of the escape.
- [x] Prototype an optional homemade star projector in her bunk. Seven lights crawl across the ceiling. An eighth flickers out. Let the exchange with Jed feel like an old argument.

> **Jed** — Get that eighth star working yet?
>
> **Nova** — Seven’s a constellation.
>
> **Jed** — Seven’s a wiring problem.

- [ ] Give Nova a glimpse of the real sky through the Shield before the controls fail. Compare silence with “There are so many.” Check whether players who missed the projector understand the moment.
- [x] Preserve the breakfast callbacks, spare, bent wrench, lamp and “Go, Nova. Let me get you this far.” Test moving the fallback line into an ordinary farewell path. Trim surrounding dialogue if the scene starts to feel crowded.

> I kept fixing that cutter so you’d come home. Now get somewhere they can’t send you back.

- [ ] Compare “Hold to call Zeke” with “Hold to transmit.” Let the player hear static before Zeke answers with “I’m here. Look for my light.” Preserve a clear interaction cue and accessible alternatives.
- [x] Give Zeke one quiet moment after recruitment when he recognizes another disposal review. Let his hesitation establish complicity. Keep the twelve families and the full confession available through The Lost Shift.

**Ready when** players can describe Nova’s dream, what leaving costs her and why Zeke is personally invested in helping her.

### Milestone C status (in progress)

- **Nova’s plan.** She’s saving for a projector lens so she can put the whole night sky on the Mess Hall ceiling. Half a shift’s lost pay costs her the lens. Everyone hears that at breakfast, even if they go straight to the door. Inspecting the soup tin in the lit bunk adds the three-line argument with Jed. The new flag `ms_w1_projector_seen` only gates that exchange. The interaction is repeatable and gives no items or quest credit.
- **Continuity.** Jed’s line about the real stars and Kasey’s lesson about constellations support the idea. Leave open exactly what Nova has seen. The pod hits the planetary Shield in World 1. World 3 still distinguishes the local security curtain from the Shield, and the breach comes in World 4. Give Nova a glimpse **through** it between rail launch and Zeke losing control.
- **Farewell.** Choosing to tear their sky down gets Jed’s cutter line in place of his old reply. No extra tap at the brake. Saves without a breakfast choice get a memory of hearing the cutter on the stairs. Preserve all three breakfast callbacks, ordinary pickups and the shared theme.
- **Zeke.** When Nova confronts Boggs, a second disposal review comes up. Recruited Zeke recognizes his stamp. Leave the number of families and the reason he signed the slips to *The Lost Shift*.
- **At launch.** The same pattern returns with the eighth light intact. The playable version gives it 2.6 seconds, fades the music down and cuts back to the controls without asking for input. In the desktop comparison, “There are so many.” draws attention to the dialogue box just as the pattern becomes visible. Keep that version in the screenshot test for comparison.
- **At the lift.** “Hold to call Zeke” tells the player who to expect before they hear static. “Hold to transmit” names the action and leaves Zeke’s answer open. Try the latter with the same 0.8-second hold, carrier cue and accessible activation. Check for hesitation and listen for the gap before “I’m here. Look for my light.” on a phone speaker.

**Checked in the prototype.** All 72 targeted app tests passed, including the three campaign routes, both breakfast paths, the legacy farewell and cinematic skip checks. All 20 targeted desktop tests passed. After the final widescreen crop and cut, the nine desktop sky and consistency checks passed again. Both Android emulator tests passed, including the short tap versus hold, reunion, normal item cards, launch, brace and World 2 handoff. Desktop captures are under `desktopApp/build/reports/desktop/screenshots/` as `nova-projector.png`, `nova-sky-silent.png` and `nova-sky-spoken.png`. Live phone audio and first-time reactions remain open.

**Next check with new players.** Record who found the projector and who took the direct route. Ask what Nova was saving for, what leaving cost her and what they think Zeke did before joining her. Ask what they remember seeing on the way up before mentioning the stars. If only the projector group understands the launch shot, revisit the staging before adding a line.

## Pass 3 · Reward looking at the world

**Critical · Large**

- [x] Audit existing art interactions before adding hotspots. Retain highlighted text, keyboard access and accessible labels. Prioritize details that reward observation or change a decision.

| Place | Interaction to check or prototype |
|---|---|
| Nova’s and Jed’s bunks | Lamp, panel, projector, tools and old repair records |
| Workshop Yard and Jed’s Shutter | Damaged relay, physical cutter controls and power lever |
| Search Bay and Zeke’s Booth | Badge reader and printed disposal order |
| Security Post and Cavern Junction | Clamp, breaker and track diverter |
| Side Shunt 4 and the Heart | Crew datapad and the Fork itself |
| Cargo Lift, Pod Bay and Pod Core | Bent wrench, brake, gallery lamps and Chime socket |

- [x] Add a few restrained signs of life where they clarify the setting. Try a passing cage, welding light, struggling fan, steam, worker silhouette or changed warning display. Check reduced motion.
- [x] Reward visual clues such as a damaged panel, a cable connecting two machines or a shift photograph that gains meaning later. Some discoveries can simply change what the player understands.
- [x] Revisit completed quests in the world. Check the Scrapper’s operation, restored ventilation and mess, released clamp, Protocol Override’s promised benefit, and the restored roll and Mira’s response. Test a subtle connection between the roll and one answering lamp while keeping the main ending complete for everyone.

**Ready when** players find something through the art, remember a change they caused and can still complete the route using text alone.

### Milestone D status (in progress)

**Artwork audit.** Compared portrait and widescreen artwork in 17 rooms. Android already supported the bunk light, door panel, cargo netting, two pod stacks and the emergency lever. Desktop only used the lever. The two compositions shift objects relative to the frame. In the current prototype, 24 tap regions across 15 rooms use separate coordinates for each composition. The pull-down lever remains a separate interaction during the surge. Text and the actions menu use the same available room actions as the artwork.

| Place | What to try |
|---|---|
| Bunks and Pod Row | Switch on the light. Try the violet tin on the drawers, the netting and the door panel. Read how Jed adjusted the cutter grip as Nova grew. Inspect the tool case or either row of pods. |
| Scrap Yard and Jed’s Shutter | Read the cyan diagnostic display before the loader fight. The work surface becomes the governor control after repair. Use the side console for the test. Only the cutoff lever should respond during the surge. |
| Search Bay and Zeke’s Booth | Read the warning under the middle scanner. Follow the cable east after Hank rejects Nova’s badge. Check the pressure marks on the sheet left in the printer after Zeke intervenes. |
| Security Post and Cavern Junction | Check the clamp before and after release. The scanner stops and the monitor jaws open, changing both shape and color. Try the junction breaker and diverter independently. |
| Side Shunt 4 and the Heart | Check the illuminated datapad, then the local board after learning about 4-C. Try the Fork directly. The existing roll correction and Mira response remain optional. |
| Cargo Lift through Pod Core | Inspect the bent wrench at the manual brake. Look for the ordnance rack if Protocol Override succeeded. Inspect the hatch, then the socket after Zeke makes the splice. Only the navigation console launches the pod. |

**Consequences.** Scrapper’s counter opens up after the cache job. Keep the existing ventilation effects, Pam’s rag and the smell of onions. Protocol Override reveals the connection to the rack and leaves it visibly empty in the room description after one payout. Restoring the roll adds a strip marked 4-C at the first answering lamp, with matching prose and an accessible description. Both routes keep all three replies. The scene uses the existing save flags.

**Phone framing.** In rooms with interactive art, tap the chevron beside the title to hide the text and interaction chips. Tap it again to restore them. Arrival and changed prose restore the links automatically. The bunk crop now keeps the violet tin in frame, with the netting target on the upper shelf. After the Warden, Zeke’s Talk button moves to the center so the left lamp stays visible. Both right-hand lamps keep their spacing on tall phones.

**Gallery prototype.** The runway darkens and three silhouettes raise warm lanterns over the gallery rails. The ordinary and 4-C versions use the same timing and a still version for reduced motion. In F, check whether the scene deserves a dedicated full-frame illustration, especially Zeke holding Jed’s lamp beside the pod.

**Verification.** 79 app tests, 17 desktop tests and 7 Android emulator checks passed. Swiping west across the projector reached Pod Row without firing the inspection. Desktop mouse input and the keyboard chooser both open the projector. The Android emulator exercised the title toggle, artwork tap, accessible action, both versions of the lamps, lift radio and World 2 handoff. The link audit checked 953 conditions and all ten earned checkpoints match the room data. See `app/build/reports/world1-room-art/` for full Android captures and `desktopApp/build/reports/desktop/screenshots/mine-*.png` for the static comparisons.

**Still to observe.** Watch a first-time player use a narrow phone without pointing out the artwork. Record which discoveries they make, which changed room they remember and whether a travel swipe ever triggers an inspection. Repeat using text and keyboard controls. Check the lamp against the final gallery illustration in F.

## Pass 4 · Tighten the route and trust the player

**High · Medium**

- [x] Record an uninterrupted New Game with tutorials on, then a curious detour and a resumed run. Time decisions, reading, travel and forced acknowledgments separately.

| Initial pacing target | Beat |
|---|---|
| 0–1 minute | Prologue and signal |
| 1–3 minutes | Nova’s bunk, personality and fault |
| 3–5 minutes | Breakfast, Jed and the cutter |
| 5–8 minutes | First meaningful fight |
| 8–12 minutes | Repair and governor decision |

Use these as hypotheses. Preserve room to read and explore.

- [x] Carry the disposal order into Logistics through a changed scanner, a denied privilege, a Compliance announcement or Boggs’ behavior. Cut repeated instructions. Each mandatory stop should add pressure or reveal something.
- [x] Shape the descent from recognizable industry through failing machinery and concealed evidence into rock that resembles architecture, then the impossible chamber. Coordinate light, sound, descriptions and enemies.
- [x] At the Fork, let the default diagnostic describe what the waves are doing. Put explicit directions behind the available hint. Preserve tolerances, non-color cues, fine controls and recovery. Reward cancellation with a clear audiovisual release.
- [x] Audit quest reminders, tutorials, unlocks, victory screens and pickups around urgent scenes. Let the radio exchange and reunion finish before ordinary item cards appear.

**Ready when** new players can reach Hank and the lift unaided, explain the quota risk, describe why the waves cancel and feel the urgency survive the trip through Logistics.

### Milestone E status (implemented, observation pending)

**Opening baseline.** A tutorials-on emulator run of build 300 followed New Game through the governor decision, took a detour to Jed’s chair and resumed from a quicksave. This predates the revised Loader tutorial. The local recording is `app/build/reports/world1-pacing/opening-300.mp4`. Use `taps-seconds.txt` for elapsed times because the silent video compresses pauses. These are observed input intervals, including time spent operating the emulator. They do not measure how fast a new player reads.

| Activity | Elapsed from New Game | Observation |
|---|---|---|
| Opening and reading | 0:00–1:10 | Signal at 0:26 and seal at 0:48. The bunk appears around 1:10. |
| Travel and exploration | 1:28–1:41 | A closet detour precedes Jed’s bunk. The route from breakfast to the yard takes another five seconds at 2:42–2:47. |
| Dialogue and choice | 1:45–2:30 | Breakfast choice appears at 2:08. The split ration decision takes 14 seconds. |
| Required acknowledgments | 2:30–2:38 | Three ordinary pickups take eight seconds. Keep each on its own card. |
| Combat and inspection | 2:57–4:41 | Engage at 3:02. The old guide ends at 3:38 with HP left. An overflowed inspection close control costs about 20 seconds. The close button now stays visible. |
| Repair and decision | 4:46–6:12 | Repair confirmed at 5:17. The governor choice appears at 6:01 with 11 seconds to the first selection. |
| Detour and resume | 6:31–7:25 | Step away, inspect the chair, save at 6:43, restart, continue at 7:05 and reopen the console at 7:07. Pull the lever at 7:25. |

This familiar route reached combat and repair earlier than the initial targets. Keep the shorter path until blind runs show where players want more room. Avoid adding mandatory pauses to meet a stopwatch target.

**Logistics and descent.** Nova’s badge gives one tone instead of two. Compliance gets a copy of the disposal order and Boggs puts the frozen pay and the lift clamp in the same conversation. The return roster omits Nova, though the badge still calls the lift. The room text and journal carry the route once Zeke releases the clamp. Tracks and failing equipment lead past the survey marks, the cut stone and the inverted shadow. Machinery gives way to dripping water and the facility ambience. The south shutter at the Fork foreshadows the actual loss of access to the upper mine.

**Fork.** Compare spacing, height and phase. The traces use different line styles and the diagnostic describes what the player can see. Show hint or H gives a direction. The final return flattens, the motion stops and the resonance cue plays once on entering tolerance. The same tolerances and fine controls apply with reduced motion. On desktop, Enter keeps working after the focused hint disables.

**Interruption and supply audit.** Removed the extra clamp reminder, the Heavy Lifting completion popup and a repeated cutter narration. The launch radio and reunion finish before the ordinary Ghost Signal Cell, Medkit and two-Ration-Pack cards. Keep the optional Medkit and Ration Pack at Launch Checkpoint for now. The earned completionist save already has five Medkits and thirteen Ration Packs at the lift. The seed-17 main route used neither in the checkpoint or Warden fight. Check whether wounded players who skip the recess need those supplies before removing them. The Fork closes the way back to the shops.

**Verification.** The final pass covered 45 runtime tests, 218 app tests, 37 desktop tests and 16 Android emulator tests. A further desktop UI test played Jed’s Pin and Nova’s Arc Tether, then confirmed Attack and Items were available while the Loader still showed Broken +25%. All passed. The campaign route reached credits with saves and reloads. All ten earned World 1 checkpoints match the updated assets. Android captures for the Loader and Fork are under `app/build/reports/world1-pacing/` in this workspace.

**Still to observe.** On phone and desktop, let first-time players find Hank and the lift without directions. Ask why the shift’s pay is at risk and why the signal went quiet. Record hint use, whether they noticed the return route close, and whether any interruption displaced the radio exchange. Verify the descent mix and the cancellation cue on a physical phone.

## Pass 5 · Give the strongest moments room on screen

**High · Medium to large**

- [x] Draft the [Milestone F storyboard](WORLD_1_STORYBOARD.md#3--milestone-f-illustration-plan) before commissioning. The ten illustrations cover five moments with separate portrait and landscape compositions. Reuse the silent sky reveal and the constellation shared with the projector.
- [x] Review the first two illustrations in the Pod Bay against the playable sequence.
- [x] Test the projector, breakfast with Jed, Zeke facing the disposal order and Zeke holding the Warden’s shield seam. Keep a shot only if the action reads better in play.
- [x] In the Pod Bay, let the warnings die away. Zeke lifts Jed’s lamp. One worker answers across the void, then two more. Separate their warm light from the runway lighting and show distant human silhouettes. Let the image register before restoring the normal interface. Keep a static reduced-motion version and an accessible description.

**Ready when** players notice the lights without prompting and understand who answered and why the Warden wanted witnesses.

### Milestone F status (implemented, observation pending)

**First return to the Pod Bay.** The [approved portrait and wide shots](WORLD_1_STORYBOARD.md#approved-pair--the-workers-answer) show Zeke raising Jed’s lamp. The game lights the left lantern at 0.65 seconds, the other two at 1.20 seconds and holds the final frame for 1.40 seconds. With reduced motion or flashes disabled, all three answers appear together for 2.40 seconds. Tap or click to return early. The optional 4-C strip and accessible description follow the existing roll flag. The original room and its steady lights return after the illustration. Saves with `lamps_answered` skip the reveal. A solo recovery still needs only the ordinary room.

**The other four scenes.** The [phone and desktop illustrations](WORLD_1_STORYBOARD.md#in-game-art-for-the-other-four-scenes) appear at the existing story beats. The optional tin inspection keeps seven moving lights and the eighth flicker. The silent sky shot is unchanged. At breakfast, the ration stays visible above the replies on phone and beside them on desktop. The replies still lead to the ordinary item cards. Let the player read the disposal order before cutting to Zeke at the reader. Return to the usual dialogue layout for the decision.

**Iron Warden.** Both versions use the third drawing of Zeke bracing the piston. His forearm tapers into the gauntlet with the same simple shading as at the lift. The inset appears on the first seam hold, hides during targeting and clears when the hold ends. It adds no pause, action or hit target. The five outcome signals still carry the combat information.

**Verification.** 51 app unit tests, 17 desktop tests and 13 Android emulator tests passed. Both renderers sampled the lanterns before, during and after the replies. The desktop checks covered the four breakfast options at 960 × 540, the order cut and a narrow battlefield with damage numbers hidden. The emulator covered the exit swipe during the reveal, the three ordinary item cards and clearing the inset during targeting. One emulator run timed out waiting for the projector hotspot in the bunk. It passed alone and in the full rerun with the same 15-second limit. Watch for a recurrence.

**Captures.** See `app/build/reports/world1-room-art/` and `app/build/reports/world1-art/` for phone views. Desktop story and combat frames are in `desktopApp/build/reports/desktop/screenshots/` and `desktopApp/build/reports/authored-encounters/`.

**Still to observe.** Ask first-time players who saw them leave and why the Warden wanted them there. Check whether they read the raised lights as an answer before the room description returns. With damage numbers hidden, watch whether they act on Zeke’s opening in time. Remove the inset if it costs players their turn.

### Milestone G · Interface and transitions

- [x] Review room panel size, portrait placement, opacity, text links, minimap, enemy intent, targeting, ability selection, empty space and transitions on phone and desktop.
- [x] Use responsive portraits for conversation, restrained camera motion for discovery, sharp cuts for danger, longer holds for intimacy and a deliberate release after victory.

### Milestone G status (implemented, observation pending)

**Combat targeting and battlefield space.** Narrow desktop battlefields (`< 840 dp`) now collapse the `280 dp` right-hand command drawer during target selection and replace it with a compact top targeting bar (`combat-compact-targeting-bar`) carrying the action instruction, active target, incoming enemy threat summary and cancel control, leaving four-enemy formations unobstructed. Wide desktop battlefields use a slimmer targeting card inside the drawer while keeping incoming threats visible. Selected enemies use dark-backed gold corner reticles with mid-edge ticks and a single-line `SELECTED TARGET` badge; narrow bottom key legends switch to compact keycaps (`Tab`, `Enter`, `Esc`, `L`) below `600 dp`, and target cycling uses restrained micro-tick haptics and softened controller rumble.

**Exploration hierarchy.** Room narrative cards on phone and desktop use denser dark backing and tighter padding so text links remain legible over bright plates without wasting vertical space. The original G build collapsed a single room into a Map button. The Milestone I follow-up keeps the map canvas at its normal size in the lit bunk. Opening the door reveals a route in place. Desktop `Quest Updated` banners constrain their width to the center art column in three-panel mode and clear the top bar in narrow mode.

**Four-tier scene-locked dialogue.** Conversations lock their presentation tier at session start so layouts never jump mid-scene. Character lines keep the floating bare-rim speaker header (mirrored for right-side speakers), reserving monospace `▸ TERMINAL` and `▸ RADIO` eyebrows for consoles and radio transmissions. Routine topic hubs, shops, puzzles, radio calls and single-line barks use one anchored compact bust; group story scenes with three or more speakers use a single active close-up from Line 1 (`Nova` right, others left); intimate two-speaker story scenes stage both portraits on desktop (`>= 620 dp`, silent listener dimmed with ambient rim blending and compact scaling when choices expand or height drops below `620 dp`) and alternating close-ups on phone (`146 dp`, scaling to `134 dp` at `>= 1.25x` font scale); Milestone F signature illustrations suppress duplicate portraits.

**Transitions, parallax and hotspot readiness.** Room steps use conservative directional parallax (`11%` desktop, `8.5%` incoming / `22%` outgoing phone) that zeros cleanly under reduced motion, disabled screenshake or disabled flashes. Combat entry uses a sharper `420 ms` danger cut (`240 ms` flash-suppressed), and post-knockout victory holds for `400 ms` after lunge return before releasing over `310–320 ms`. Phone room art hotspots fall back immediately to `LocalConfiguration` pixel dimensions on frame 1 so `pit_nova_bunk`’s star projector hotspot never lags initial layout measurement.

**Verification and captures.** `:gameRuntime:test`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin` and the 55-test `:desktopApp:test` UI/parity suite passed. Visual captures are in `desktopApp/build/reports/milestone-g/` (`dialogue-intimate-dual.png`, `dialogue-four-crew-single.png`, `narrow-combat-targeting-collapsed.png`, `exploration-map-pill-and-quest-clearance.png`) and `desktopApp/build/reports/desktop/screenshots/`.

**Still to observe.** Watch first-time phone players in `1.3.219` at `100%` and `135%` system font scale across breakfast, the workshop, four-enemy mine fights and the Pod Bay to confirm portrait shifts, compact map discovery and target cycling read effortlessly without mis-taps.

## Pass 6 · Let the sound carry the relationship

**High · Medium**

### One shared theme for Nova and Jed

**Nova’s theme is Jed’s theme.** Hearing it with Nova builds familiarity even when Jed is absent. His sacrifice is the payoff for that accumulated listening time. Preserve the shared melodic identity in every arrangement.

- [ ] Listen continuously from the title through breakfast, workshop, lift, lamps and escape. Note when the melody registers without prompting.
- [ ] Review the restored full title recording (`music_intro_nova_wordmark`), Nova’s theme (`music_nova_theme`), the bench and the farewell together at ordinary listening volume.
- [ ] Collect unprompted reactions after the lift and Pod Bay before asking what the music brought to mind.

### Resonance, silence and touch

- [x] Trace the cue bindings from bunk to cutter, disconnected workshop, mine, missing shift, Fork, Chime and pod.
- [x] Review movement, object taps, menus, pickups, equipment, puzzle controls, levers, combat selection, critical hits, breaks and signature abilities in code on both platforms.
- [ ] Listen for a recognizable hum across locations. Audition the pauses at the printer, wave cancellation, bent wrench, shutters, radio static and first answering lamp.
- [ ] On the Pixel 8a, compare speaker and headphones, then test muted play, resume, reduced motion and disabled haptics. Check loops, transitions, tactile strength and cue clarity during the loudest combat. Compare with a physical gamepad on desktop.

**Ready when** the farewell feels musically familiar, the hum is recognizable across locations and key interactions remain clear with sound off. These judgments belong to Milestone I.

### Milestone H status

**Score and assets.** Nova and Jed keep one melody. The approved Suno Take A files for `music_nova_bench_intimate` and `music_nova_farewell` match the local masters. The two separate Jed tracks (`music_jed_theme` and `music_w1_jed_workshop`) occur only in the audio catalog among the game’s content JSON files. Breakfast scoring is unchanged. The bench cue is on `jed_w1_mq01_repair_done_1`. The farewell begins at `jed_w1_mq04_sacrifice_5` and continues into the lift. The same farewell asset is also referenced in World 6.

The 13 ElevenLabs files match the recommended processed takes in `audio_studio/takes/milestone_h/manifest.json` byte for byte. The [audition board](../../tools/milestone_h_audition_board.html) uses the packaged copies for the selected effects and ambience. Alternate takes and raw recordings require the local audio studio archive. No new takes were generated during verification.

**What the runtime does**

- The projector uses `sfx_w1_projector_tin_tap`. The cutter plays the seam cue under load and during the surge. The actual power-cut event sets `ms_w1_mq01_cutter_surge`, confirmed by the critical-flow tests. The workshop then uses `amb_w1_workshop_disconnected` and suppresses Homestead music until Zeke’s override.
- The mine layers in `amb_w1_mine_seam_hum`. Restoring the roll plays `sfx_w1_roll_tag_restore`. The printer cue accompanies the Logistics fade before the disposal form. The Dominion Compliance profile records the existing male fallback on both platforms.
- The Fork uses the normal `echo_heart` room binding. The unreachable room override was removed. The catalog gain for `amb_w2_stasis_chamber` is 0.22. Cancellation plays `sfx_w1_wave_cancel_null` and ducks music and ambience to 0.04 and 0.05 for up to two seconds, restoring on early dismissal. The parsed sync scene uses `amb_w1_fork_87khz_lock` and omits Orion’s theme. The Chime and navigation console reuse the harmonic lock. The crash score is configured to play once.
- The wrench strain accompanies Jed’s brake line. The training victory releases the lift clamp. The farewell stops the alarm. The lift scene parser reads `duck_music_on_hold`. Both renderers defer to the authored 0.14 radio-step gain so pressing or cancelling cannot raise the music over the carrier. The controller issues 0.52 on Zeke’s reply.
- In the post-Warden bay a blank override also suppresses weather and tag fallbacks. The first lamp reply is scheduled at 650 ms on the left and the second at 1,200 ms on the right. Reduced motion uses one reply. The reveal returns to `amb_bunkroom_hum` without restarting the escape score or alarm. Dismissing during image loading records the dismissal before restoring room sound.

**Touch review.** Ordinary movement follows the material footstep. Room actions distinguish inspection, locked targets, levers and the cutter cutoff. Menu actions tick, equipment clicks and pickups confirm. The Fork has separate dial, lock and cancellation responses. Combat keeps target selection, critical impacts and break feedback on their existing events. Support skills now confirm with the displayed effect. The driver handles flagged cues once at dispatch, so SFX volume and the haptics switch work independently. The desktop gamepad also checks the saved vibration preference and window focus. These changes add no flash or camera shake.

**Verification for 1.3.220 (304)**

- Pushed the score and timing work in `89a8e6b2` and the touch pass in `080e41aa`. Reinstalled the latter with `:app:installPlaytest` on the Pixel 8a. Android reported `1.3.220-playtest` and version code 304. The installed APK matched the local build by SHA-256. All 15 new or replaced cues in the playtest APK and desktop asset archive matched the source files.
- The final full run passed `:gameRuntime:test` (45), `:app:compileDebugAndroidTestKotlin`, `:app:testDebugUnitTest` (1,122 passed, one skipped) and `:desktopApp:test` (369 passed, one skipped). Both skipped tests require external player saves. The desktop room-return tests passed three consecutive runs after combat actions were moved to the UI thread in the test harness. The gamepad test used a mock backend and checked mute, disabled haptics and focus loss.
- Fourteen instrumented tests passed on an Android emulator. They covered cue lookup and opening the packaged files, score resume and restart, the radio hold, Fork cancellation, both lamp variants and an early exit, Warden responses and compact warning, portrait motion and launching the pod.
- The separate completionist run finished all ten quests and the cart detour at `sector9_crash_site` with zero assisted actions. Imported and checked all ten earned checkpoints. Maestro structure passed for 133 flows and 309 references. No Maestro device run was performed.
- Physical listening and tactile evaluation remain open. In particular, check whether the farewell recalls the bench, whether static leaves Zeke intelligible, and whether the first lamp reads clearly on a small speaker. Collect unaided reactions first.

## Pass 7 · Observe, revise and verify

**Essential · Ongoing**

### Milestone I status

Use the [blind session sheet](../playtest/WORLD1_BLIND_SESSION.md) for each player. Record the build separately. The five Pixel 8a builds display 1.3.220-playtest (304). The initial APK (`5aae0617`) had the short title and single-room Map button. The December 23 update at 22:11 EST (`7c4e6cbd`) restored the 29.2-second title with its original recording and 2.5-second tap option, kept the minimap visible and reserved the dialogue arrow’s space throughout reveal. The December 24 update at 08:32 EST (`3421c661`) also restored the Red Alert locker link and corrected the Server Room test save. The December 24 update at 09:49 EST (`4a01daaa`) also addresses the freeze during The Lost Shift. The December 26 update at 10:29 EST (`2a40da8d`) adds the Milestone I navigation, hotspot z-order, room-variant and lint fixes certified across the eight-run Maestro batch. Each update was installed in place and verified against the APK hash.

Room descriptions keep the existing type and colors. Multiword links stay together when they fit, and a single word on the last line can borrow a word without adding a line. Check taps and scrolling at ordinary and enlarged sizes. Watch for text moving when the last letter appears or a player taps to finish dialogue.

**Technical evidence.** See the [December run record](../testing/WORLD1_MILESTONE_I.md). Both legal host routes reached World 2. The campaign tests now mirror the milestone rewards used on both platforms. Ten earned checkpoints matched, including Hydraulic Kick before Security Post. Reload tests covered the lost shift board, the cart breach and cache, the Protocol Override rack, and retreat followed by victories at Launch Access and the lift. Resting repopulates the ordinary patrol to the south.

On the wrapping APK, opening and cold recovery passed twice each. The focused suite passed once. A later run exposed a freeze while skipping The Lost Shift. A fresh emulator campaign reached The Echo after both opening quests. A separate continuation confirmed the Security Post victory and Heavy Lifting journal entry. The Red Alert locker fix passed an enlarged-text Android tap and a desktop link check.

On the freeze fix (`4a01daaa`), all 24 Android instrumented checks passed. The Lost Shift and both crafting cases passed together. Recovery passed twice and smoke passed once before the repeat was paused.

On the December 25–26 frozen technical-gate build (`2a40da8ddf9ed05b039366385e909eac92ff1baa3156f2ec2c5db86d434ecef0`, `1.3.220-playtest` / `304`), we resolved two remaining cross-layer navigation defects uncovered by full-campaign UI runs—unclickable `NEARBY_THREAT` exits on Android and desktop when an active threat occupies an adjacent room, and `echo_heart`’s artwork hotspot layer occluding `travel-north` on Android—along with four World 1 room-variant action mismatches in `rooms.json`, a desktop stasis-cinematic test race, and the three `RestrictedApi` lint errors in `MainActivity`. Host suites passed `1,547` tests with `0` failures (`45` runtime, `1,130` Android unit + `1` external-save skip, `372` desktop + `1` external-save skip), `:app:lintDebug` passed with `0` errors, all strict World 1 content/audio/progression/balance/movement/emote/selector validators passed with `0` warnings, `26/26` Android instrumented checks passed on `emulator-5554`, and all four named Maestro suites completed two consecutive clean passes on the same frozen APK (`2a40da8d…`) and flow tree (`a1e40e69…`): `campaign` (`20261225-203338-a4f0fd21`, `20261225-221851-e9db8bda`), `focused` (`20261226-003908-40e16c3a`, `20261226-012610-1c10bfdb`), `smoke` (`20261226-002400-e9105df4`, `20261226-003132-5e29818e`) and `recovery` (`20261226-001727-ddbf335e`, `20261226-002049-288ca136`), followed by verified in-place installation on the Pixel 8a at 10:29 EST on December 26. Physical phone listening/haptics checks and blind player sessions remain open.

### Player sessions

Recruit at least ten unfamiliar players across two rounds, mixing experienced RPG players with narrative-game players. Observe without coaching. Record where help became necessary, where players left and which optional scenes they actually saw. Revise between rounds.

Start with unaided recall. Use these prompts afterward, avoiding spoilers for missed discoveries.

| Ask | Listen for |
|---|---|
| What did Nova want before her shift went wrong? | A personal ambition |
| Why push the cutter past its limit? | A link between safety and wages |
| What do you think of Zeke? | An opinion about his choices |
| What happened to the missing shift? | The workers and consequences, if discovered |
| How did you quiet the Fork? | An explanation of the waves |
| Why couldn’t Jed come along? | The brake and the cost of letting go |
| How did you beat the Warden? | An intentional decision and its effect |
| What did the lights mean? | Workers witnessed the escape |
| What stayed with you? | A specific moment, checked again the next day |

Offer a genuine opportunity to stop or continue into World 2. Record what players choose and how many reached the offer. Separate observed behavior from stated enthusiasm.

- [x] Verify fresh main and completionist paths, alternate orders, older saves, cold starts, combat recovery and the World 2 handoff. Check Android and desktop after shared changes.
- [ ] Run the [phone checklist](../playtest/WORLD1_ACCEPTANCE_CHECKLIST.md) and [route guide](../testing/WORLD1_PLAYTEST.md). Capture results in the [run template](../testing/run-template.md).
- [ ] Prioritize repeated friction and misunderstood moments. Retest with fresh players. Keep changes that improve understanding, satisfaction or emotional recall.

See the [earlier campaign plan and evidence](WORLD_1_DEMO_PLAN.md) and [workshop and launch storyboard](WORLD_1_STORYBOARD.md) for the starting point.
