# Hold the Stars · World 2 polish plan

**Sector 9 · Full campaign · Spoilers from the crash site through the Spire descent**

World 1 taught Nova and Zeke how to take opposite sides of one job under industrial pressure. World 2 drops them into a living coast grown over dead Aethel stone, wakes an architect out of the prologue’s frost, and puts a third and fourth voice into the crew before lifting *The Astra* into the sub-Shield airlanes.

Keep the same standard established in [World 1](WORLD_1_POLISH_PLAN.md): after every major fight, puzzle, or story beat, ask **“What did the player do that made this matter to them?”**

## Creative decisions to preserve

- **Run every music, SFX, and audio-binding change past Jason before implementation.** Do not generate Suno tracks, ElevenLabs SFX, or alter room/cinematic audio bindings until the Milestone H audio plan is reviewed and approved. *The Great Frontier* master tracks (`gf_01_unpayable_debt` through `gf_10_shackles`) remain strictly immutable.
- **Give items through the ordinary item cards.** Keep crash salvage, camp favors, vault pickups, and quest payouts on the standard item-card flow. Do not introduce compact bundle popups or special kit overlays.
- **Preserve World 1 handoff saves, authored World 2 contracts, and Android/desktop parity.** Protect earned World 1 exit saves (`sector9_crash_site`), legacy World 2 save migrations in `World2RefinementTest`, and the baseline stat/reward guarantees in `World2AuthoredContractTest` (reconciling deliberately only where earned-save measurements prove a change improves play). Keep the user’s Pixel 8a untouched during automated development; run device suites on `Starborn_Encounter_Lab` until an in-place phone install is requested.
- **Keep Sector 9’s footprint stable.** Spend effort deepening the existing `93` rooms across `hub_3_sector9` (*Jungle Ruins*) and `hub_4_facility` (*Sector 9 Ruins*), the `10` authored quests (`w2_mq01`–`w2_mq05`, `w2_sq01`–`w2_sq05`), camp/cove/clinic favors, and *The Astra*’s existing five-room layout. Do not add extra compulsory fights, currencies, or ship rooms.

The checklist below tracks World 2 polish work. Dialogue, staging, and timing proposals are hypotheses to verify against earned campaign states on phone and desktop.

## Baseline & completed prerequisites (December 27, 2026)

- **World 1 exit baseline (`WORLD_1_POLISH_PLAN.md`)**: Milestones A through I are complete and certified on earned campaign checkpoints (`app/src/debug/assets/playtest/world1/manifest.json`), establishing the 4-tier scene-locked dialogue hierarchy, attributed Stability/Break telegraph language, diagnostic-first puzzle rules, and zero-warning content validation (`scripts/validate_world1_content.ps1`).
- ***The Great Frontier* VHS Screening Booth (`shared/.../ui/vhs/`)**: Completed and user-approved across Android and Desktop (`GreatFrontierCrtPlayer.kt`, `GreatFrontierFilmScenes.kt`, synced transport ducking, Theater Mode, and all 10 procedural Appalachian sci-fi CRT reels including Reel 08’s Blue Ridge sunset). Do not alter VHS screening UI or *The Great Frontier* audio cues; in World 2, simply verify physical tape pickup flow (`vhs_tape_03` / `vhs_tape_04`, etc.) through standard item cards.
- **Astra Recreation Deck & All 6 Playable Arcade Cabinets (`shared/.../ui/arcade/`)**: Completed across Android and Desktop (`AstraArcadeLounge.kt`, `ArcadeCabinetFrame.kt`, `SharedCabinets01To03.kt`, `SharedCabinets04To06.kt`, and all 6 rebalanced `gameRuntime` arcade engines). World 2’s cabinet—**Cabinet #02 *Canopy Hopper*** (`canopy_hopper`, repaired via `Sector-9 Optic Board`)—is already unified, river-log physics fixed, and rebalanced (`4,000 / 12,000 / 25,000`). During World 2 passes, preserve `shared/.../ui/arcade/` and verify only that finding and tinkering `Sector-9 Optic Board` in Sector 9 connects cleanly to the *Astra* restoration loop.
- **Milestone checkpoint rule**: Work milestones sequentially (`A → B → C → D → E → F → G`), running tests and recording concrete measurements, decisions, and remaining risks directly in this document at the end of **every** milestone before moving to the next. **Hard stop before Milestone H** so Jason can review and approve all music, SFX, and audio-binding proposals first.

## Development order

| Milestone | Deliverable | Pass |
|---|---|---|
| A | Sector 9 combat audit, 2→3 party scaling, and trio economy measurements | 1 (Verified in automation) |
| B | *The Beast* apex hunt and three-hero partnership encounter | 1 (Verified in automation) |
| C | Crash aftermath, Orion’s stasis threshold, Gh0st’s recruitment, and crew voices | 2 (Verified in automation) |
| D | Interactive room art hotspots, environmental VFX, and visible world consequences | 3 (Verified in automation) |
| E | Jungle/facility route pacing, cymatic/sluice/prism puzzle clarity, and zero-warning validators | 4 (Verified in automation) |
| F | Signature story illustrations and the four-crew *Astra* airlane departure | 5 (Verified in automation) |
| G | Three-hero combat HUD, narrow-phone targeting, and group dialogue hierarchy | 5–6 (Verified in automation) |
| H | Sector 9 soundscape, cymatic motifs, silence, and tactile feedback *(Approval-gated)* | 6 (Existing audio implemented, new effects awaiting review) |
| I | Earned World 2 checkpoints, Maestro suites, and cross-platform regression | 7 (Planned) |
| J | Revisions based on observed beta playtest behavior | 7 (Planned) |

---

## Pass 1 · Scale combat from a duo to a three-person crew

**Critical · Large**

### A · Audit Sector 9 from earned World 1 exit saves

- [x] Build `World2CombatAuditTest` starting from real earned World 1 completion states at `sector9_crash_site` (both the Level 4 main-route save with `8 AP` and the Level 5 completionist save with crafted rigs/mods and leftover consumables—never empty synthetic fixtures).
- [x] Inventory every required, optional, and roaming Sector 9 encounter across `hub_3_sector9` and `hub_4_facility`, including all four `enemy_movement.json` patrols (`w2_wilds_hound_patrol`, `w2_facility_sentinel_patrol`, `w2_hall_acoustics_ambush`, `w2_conduit_junction_drone`). Record party size (`2` before `w2_mq03` stasis release vs. `3` with Orion), enemy patterns, available skills, AP progression (`+8 AP` across World 2 → `14 AP` by liftoff), Sentinel-3 shop gear, Cooking/Fishing/Tinkering loops, and rest stops (Chef David’s camp, Scout Kaelen’s cove, Hunter’s Blind, Distribution Manifold).
- [x] Evaluate Orion’s recruitment kit (`w2_mq03`) in live trio fights: verify whether his core healing/support baseline (`Field Patch` / `orion_stasis_stitch`, cymatic control, Stability/Shield utility) makes adding a third turn-taker feel immediately distinct rather than simply diluting enemy pressure by 33%.
- [x] Trace status pressure (Poison/Spore, Bleed, Optics Static/Blind, Stagger, Guard/Shield), elemental weaknesses, turn economy, and flat-DR scaling across `20` seeds per cell (basic attacks, 1.5s/3.0s delayed selection, defensive play, greedy skills, target priority, and coordinated trio play).
- [x] Reconcile any data-backed tuning cleanly with `World2AuthoredContractTest` (preserving guaranteed crafting `extraDrops` at `sector9_stream_wetlands`, `sector9_wilds_thickets`, `sector9_wilds_nest`, `sector9_foyer_left_gallery`, `sector9_conduit_junction`, and `sector9_vents_gantry`, as well as the `sector9_hall_acoustics_lab` split encounter budget).

| Encounter | Decision to bring forward |
|---|---|
| Coastal / Stream `Mist Glider` & `Moss Borer` pair | How does World 1’s duo rhythm adapt to evasive coastal fauna and status attrition after the crash? |
| Wetlands & Thickets `Spore Spitter` / `Razor Vine` | When do Poison/Bleed cleansing, meal buffs, and target focus save medkits over a long jungle trek? |
| Wilds `Shard Hound` pack & roaming patrol | How do Nova and Zeke control fast pack flanking before Orion joins? |
| Sunken / Facility `Ruin Guardian` | How does heavy Aethel stone armor punish uncoordinated hits compared to Dominion riot frames? |
| Hall of Echoes `Sentinel Orb` + Acoustics Lab ambush | How does newly recruited Orion change target control, sustain, and multi-threat tempo in a 3-person party? |
| Canopy approach `Stalker Vine` elite check | Is the three-person build ready for high-vitality ambush pressure before Canopy Ridge? |
| Canopy Ridge `The Beast` | How do Nova, Zeke, and Orion protect marked prey and exploit acoustic/metallic openings together? |

### Milestone A findings

**Provenance.** The debug manifest contains ten *earlier* checkpoints. Its last main quest file is at the lift. Ran the public launch from that file (level 5 at impact, standard suits), the production main route from New Game (level 4, 730 credits, 6 Medkits, 11 rations), and the World 1 combat audit’s extended loot and crafting route through the real Warden and launch (level 5, 971 credits, 13 Medkits, 17 rations, Brawler Rig, Armor Plating, Corrosive Rounds, Impact Node and slide rule). All three saved at the crash with 8 AP. No inventory injection. The earned Brawler build still wears the Flux Liner. No extra rig granted.

**Economy.** The observed AP ledger supersedes the estimate above. Crash / Hall / Orion / Ridge / hangar before boarding / Spire are 8 / 8 / 10 / 10 / 12 / 16 main and 8 / 8 / 10 / 12 / 14 / 18 with the Botanist reward. The four-point MQ05 payout lands on descent. Carry Arc Tether, Cryo Vent, Kick, Blast Wave, Smoke, Shatter and Bulwark forward. Orion brings Prism Lance and Field Patch without AP. Nano Repair is the level 4 unlock, Pulse is level 8. Sentinel Scraps stocks Halo Array, Driftweave Cloak, Ballistic Weave, painkillers, lure and ingredients. Tide fishing at Beach Pools feeds cooking (including carp stew). Camp, Hunter’s Blind, ridge plateau and manifold pair cooking with rest. The cove has a fire. Field Kit crafting still uses the six guaranteed sources. Fixed the stationary Conduit party’s missing Wiring Bundle in the movement catalog and checked it against the room. Kept the Lab’s single split XP, credits and drops.

**Simulation.** Each comparison used 9,300 controller fights, seeds 1–20 per cell, 50 ms ticks, tutorials off, immediate animation acknowledgments and delays before each ready portrait. Local CSVs in `build/reports/world2-combat-audit/{baseline,a}.csv` include basic, Guard with emergency kit, highest-power, lowest-HP focus and coordinated skill play. The report replays each formation at the indicated earned campaign stage, changing room and hub for the comparison. Optional fights do not cumulatively drain inventory. Patrols use their starting rooms and ambush initiative. The trio stage includes earned XP and HP differences as well as the new hero. Both matrices had 9,300 wins and zero crew KOs.

Mean incoming damage before healing. First two columns compare instant basic attacks before and after. Other columns use tuned balance. The first six locations precede the facility. The last four rows are the hound patrol, corridor Sentinel, Lab ambush and junction drone.

| Sector 9 room | Duo | Trio | Trio team | Trio basic 1.5 / 3 s | Geared trio basic 3 s |
|---|---:|---:|---:|---:|---:|
| stream_pools | 0.0 → 11.4 | 0.0 → 5.3 | 2.2 | 11.4 / 12.2 | 9.3 |
| stream_wetlands | 0.8 → 18.6 | 0.0 → 7.9 | 0.0 | 16.3 / 18.2 | 15.3 |
| stream_cave_depths | 2.5 → 15.4 | 1.2 → 9.4 | 0.0 | 17.8 / 21.6 | 9.2 |
| canopy | 6.2 → 18.6 | 5.6 → 16.6 | 0.0 | 18.7 / 21.2 | 12.0 |
| wilds_thickets | 0.0 → 0.0 | 0.0 → 0.0 | 0.0 | 0.0 / 0.0 | 0.0 |
| wilds_nest | 6.4 → 6.9 | 6.4 → 5.8 | 1.2 | 11.8 / 21.2 | 13.1 |
| foyer_left_gallery | 0.0 → 22.8 | 0.0 → 23.8 | 0.0 | 23.6 / 26.4 | 21.6 |
| vents_gantry | 0.8 → 17.4 | 0.5 → 15.2 | 9.4 | 24.1 / 20.6 | 15.4 |
| wilds_archway | 1.3 → 1.3 | 0.6 → 0.6 | 0.0 | 9.6 / 12.2 | 9.8 |
| foyer_vault_door | 5.5 → 15.3 | 4.2 → 15.2 | 14.2 | 18.9 / 20.6 | 15.9 |
| hall_acoustics_lab | 13.6 → 39.3 | 11.3 → 35.4 | 0.7 | 47.0 / 48.9 | 32.7 |
| conduit_junction | 5.5 → 15.3 | 4.2 → 15.2 | 14.2 | 18.9 / 20.6 | 15.9 |

**Decisions.** Mist, spore and stone tells now start early enough to finish. Guardian ward → aligned strike → exposed joints went from zero to 20 strikes on basic duo play and zero on coordinated play (21.4 vs 13.1 seconds). Shock controls stone but resists on hounds and moss and fails on orbs. Frost punishes mist and moss. Focusing the sheltered Spitter first cuts Canopy duo damage from 18.6 to zero. Hounds retain staggered pounce and bite starts. Thorn Coil now bleeds if ignored (20/20 after a deliberate 12-second wait, 30.8 damage vs zero on prompt attacks). Spores and Static Burst use Discord. No Poison or Blind appeared. Across non-boss fights Discord applications rose from 1,244 to 1,760 and Stun from 15 to 382. Guard and Shield registered 929 and 498 times.

**Orion.** Doubled Prism Lance Stability damage against a charging iris or aligned relic. Field Patch heals and shields. Lab trio basic / Guard / focus / team / greedy damage was 35.4 / 10.8 / 29.1 / 0.7 / 0. Team used 20 patches and healed 23 HP per fight on average. Spending 6 AP through Safe Exposure gave identical Lab timing and damage in the additional controller check. Main flat DR is 5/9/8 vs geared 9/18/8. Do not raise the whole region’s HP. The damage gap and little need for consumables warrant a blind long-route check. The Ridge remains vulnerable to skill chains. Before B, main basic damage was 87.1 / 120.45 / 170.5 at 0 / 1.5 / 3 s, team 0 / 2.95 / 18.85. Frenzy claw and pounce fired only 12 and 8 times in 20 instant basic fights.

**Checkpoint.** 45 runtime and 43 selected app tests passed, including route and migration checks. Five app checks passed again with the added Conduit contract and 1,560 targeted fights. Desktop passed 23 with one skip.

### B · Make *The Beast* an apex hunt and a trio partnership test

The Iron Warden was disciplined industrial armor with a mechanical shield lock. *The Beast* (`sector9_canopy_ridge`, `860 HP`, `340 Stability`) is a desperate, warped biological predator hunting by resonance across open stone and canopy roots.

- [x] Establish a readable two-phase hunt rhythm (`BOSS_DESIGNS.md`, `HOLD_THE_STARS_FROM_8_TO_9_5.md`):
  - **Hunt Phase (100%–50% HP)**: Telegraph **Mark Prey** on a specific crew member → committed high-threat **Pounce / Rending Claw** → brief **Post-Lunge Recovery** window where Stability damage spikes.
  - **Frenzy Phase (< 50% HP)**: Shift unmistakably in posture, callout, and pacing into a committed **two-action rush** followed by a longer **Overextended Recovery** window that rewards surviving the surge cleanly.
- [x] Wire the **spent-casings / metallic-resonance hesitation** beat so scouting Canopy Ridge’s physical clues (`spent casings`, Gh0st’s firing angle, acoustic sensitivity) gives the 3-person crew an earned tactical opening during the hunt—distinct from brute-force DPS and readable even with damage numbers hidden.
- [x] Test `1.5s` and `3.0s` human reading delays across `20–30` seeds so slower readers can recognize **Marked Prey**, protect the targeted companion (Guard, Zeke’s stance/interception, Orion’s sustain/shielding, or Smoke/Evasion), and cash in the recovery break.
- [x] Flow cleanly from victory into Gh0st’s Canopy Ridge standoff, the **Anchor drill** unlocking `nova_link`, and Gh0st’s transition onto the crew for `w2_mq05`.

| Crew response to Marked Prey / Frenzy | Intended result |
|---|---|
| Marked target Guards or receives Zeke/Orion protection before the lunge | Lunge damage is blunted without KO; crew enters the recovery window intact |
| Crew triggers metallic/acoustic disruption during the committed stalk | Beast hesitates, shedding Stability and exposing a clean trio punish window |
| Crew breaks Stability during Post-Lunge or Frenzy overextension | Committed rush collapses into an attributed Break with visible stagger |
| Party ignores the prey mark and trades greedily during Frenzy | Heavy, dangerous two-hit mauling that forces recovery decisions |

**Ready when** first-time players can tell *The Beast*’s hunt rhythm apart from the Iron Warden, explain how they protected marked prey, and feel Orion pull real weight in his first boss fight.

### Milestone B findings

Kept 860 HP, 340 Stability, one body and one payout. Marked Prey shows the victim and advances their gauge to at least 94%. Guard, shield or break the commitment. Short and Stun no longer silently cancel an already committed attack. Below half health, the stance drops, the roar costs a turn and both numbered blows aim at the same survivor. An interrupted claw cancels the second hit. Post-Lunge and Overextended Recovery double Stability damage, with 55% and 100% of a gauge respectively to exploit it. The shared status card names recovery and the breaker.

Study brass at Hunter’s Blind or on the Ridge before choosing Face the Beast. Both paths use the existing observation milestone. The Bridge record retains its 20% opening trim. Only the physical clue adds one metallic hesitation, another 85 Stability off the first mark (floor 1), and a windup starting at 4% instead of 32%. No new inventory entitlement. The test inspects the actual action before replaying the scouted branch.

**Timing study.** 1,980 fights, 20 seeds per cell on three earned arrivals. Basic, greedy and team use no consumables. Guard allows an emergency Medkit below 45%. The first three-second main trial cost basic players 18 KOs and Guard players 22 kits. Lowered lunge / claw / pounce power from 180 / 135 / 160 to 165 / 125 / 145 and lengthened the response windows. Local raw reports are `b_first.csv` and `b.csv`.

| Route and response | Delay (ms) | Wins | Mean HP lost before healing | KOs | Kits | Complete rushes | Recovery breaks |
|---|---:|---:|---:|---:|---:|---:|---:|
| main ridge basic | 0 | 20 | 199.2 | 0 | 0 | 15 | 38 |
| main ridge basic | 1500 | 20 | 304.4 | 2 | 0 | 22 | 20 |
| main ridge basic | 3000 | 20 | 438.8 | 11 | 0 | 44 | 52 |
| main ridge guard | 0 | 20 | 22.6 | 0 | 0 | 28 | 38 |
| main ridge guard | 1500 | 20 | 37.6 | 0 | 0 | 47 | 61 |
| main ridge guard | 3000 | 20 | 140.4 | 0 | 1 | 74 | 78 |
| main ridge team | 0 | 20 | 77.2 | 0 | 0 | 7 | 15 |
| main ridge team | 1500 | 20 | 86.2 | 0 | 0 | 4 | 24 |
| main ridge team | 3000 | 20 | 225.1 | 0 | 0 | 13 | 27 |
| main ridge greedy | 0 | 20 | 68.7 | 0 | 0 | 6 | 18 |
| main ridge greedy | 1500 | 20 | 77.9 | 0 | 0 | 0 | 28 |
| main ridge greedy | 3000 | 20 | 132.6 | 0 | 0 | 3 | 14 |
| main ridge protect | 0 | 20 | 2.1 | 0 | 0 | 8 | 27 |
| main ridge protect | 1500 | 20 | 12.9 | 0 | 0 | 12 | 46 |
| main ridge protect | 3000 | 20 | 94.7 | 0 | 0 | 19 | 53 |
| main ridge controller | 0 | 20 | 75.7 | 0 | 0 | 7 | 14 |
| main ridge controller | 1500 | 20 | 88.2 | 0 | 0 | 5 | 22 |
| main ridge controller | 3000 | 20 | 225.1 | 0 | 0 | 14 | 28 |
| main scouted basic | 0 | 20 | 144.6 | 1 | 0 | 15 | 35 |
| main scouted basic | 1500 | 20 | 209.8 | 1 | 0 | 20 | 34 |
| main scouted basic | 3000 | 20 | 394.7 | 9 | 0 | 40 | 49 |
| main scouted guard | 0 | 20 | 22.9 | 0 | 0 | 27 | 37 |
| main scouted guard | 1500 | 20 | 31.4 | 0 | 0 | 41 | 44 |
| main scouted guard | 3000 | 20 | 92.7 | 0 | 0 | 70 | 71 |
| main scouted team | 0 | 20 | 27.4 | 0 | 0 | 6 | 2 |
| main scouted team | 1500 | 20 | 86.8 | 0 | 0 | 7 | 9 |
| main scouted team | 3000 | 20 | 126.0 | 0 | 0 | 5 | 38 |
| main scouted protect | 0 | 20 | 5.6 | 0 | 0 | 14 | 7 |
| main scouted protect | 1500 | 20 | 16.6 | 0 | 0 | 9 | 29 |
| main scouted protect | 3000 | 20 | 35.9 | 0 | 0 | 6 | 34 |
| manifest ridge basic | 3000 | 20 | 438.8 | 11 | 0 | 44 | 52 |
| manifest ridge team | 3000 | 20 | 225.1 | 0 | 0 | 13 | 27 |
| geared ridge basic | 3000 | 20 | 241.4 | 0 | 0 | 22 | 39 |
| geared ridge team | 3000 | 20 | 131.9 | 0 | 0 | 5 | 14 |

Protect combines marked Guard with the team skill policy, including Field Patch (18 casts over the 20 unscouted 3 s runs). At 3 s, Protect won 20/20 without KOs or kits, took 94.7 damage vs 438.8 for basic and 35.9 with brass. The clue triggered once in every scouted fight. The six-AP controller build and ordinary team can still take more damage than greedy skills. Faster geared teams sometimes kill before the full rush. Observe that tradeoff before increasing pressure.

**Checkpoint.** 45 runtime, 60 app, 8 desktop checks and Android instrumentation compilation passed. Nine app checks passed again with Protect, paired-target, once-only hesitation and Guard assertions. Tested the public confrontation, victory, Source Resin, Anchor, Link, four-person roster and old retry states. Still ask a new player to identify the second target and the recovery opportunity with damage numbers off.


---

## Pass 2 · Carry the crash into Orion’s waking

**Critical · Medium**

- [x] **Crash aftermath (`w2_mq01` · `sector9_crash_site` → `sector9_landing_stream`)**: Carry World 1’s emotional momentum across the pod hatch. Let Jed’s absence, the bruised quiet after the answering lamps, and Zeke’s shift from complicit insider to field partner register through short, physical actions (checking the cracked pod shell, the warm Chime, the first step into living wet air—never an exposition recap).
- [x] **Temple Gate resonance (`w2_mq02`)**: Make the Chime’s pull toward the overgrown Aethel threshold feel physical and curious rather than bureaucratic quest routing.
- [x] **Prologue recognition & Orion’s stasis release (`w2_mq03` · `sector9_stasis_chamber`)**:
  - Stage the release latch/handle as the unmistakable physical reverse of the prologue seal (frost cracking, pressure vent, silhouette behind glass).
  - Give Orion stillness at the open threshold: let him hesitate, test his weight on the floor, and choose between the rail and Zeke’s offered hand before speaking at length.
  - Keep the Stasis Chamber emotionally immediate; defer dense Aethel/Source technical orientation to the Bridge cradle once Orion has walked under his own power.
- [x] **Canopy Ridge & Gh0st (`w2_mq04` → `w2_mq05`)**: Let Gh0st’s competence, dry threat calculus, and respect for what the Chime just did during the Anchor drill establish why a lone hunter boards *The Astra* with them.
- [x] **Voice discipline across puzzles and favors**: Keep the four crew voices immediately distinguishable without speaker labels—**Nova** (practical mechanic, tactile), **Zeke** (access, procedure, dry corporate self-awareness), **Orion** (architectural cymatics, precise memory, quiet disorientation at how much time passed), and **Gh0st** (sightlines, survival economy, minimal words).

**Ready when** players connect Orion’s pod to the prologue without being told, remember his first step onto the floor, and hear four distinct people solving problems together by liftoff.

### Milestone C findings

| Sequence | Measured shape | Player action and consequence |
|---|---|---|
| Crash | 4 lines, 46 words | Answer the roll call, free the warm Chime, tape the elbow. Zeke takes the weight on two. Six normal salvage grants remain. |
| Gate | Two physical responses | Turn the Chime, watch grit follow it, seat the key and walk east under the moving counterweights. |
| Stasis | 3 shots, 10.45 authored seconds including an input hold, then 10 lines, 134 words | The downward thumb streak ends at the upward release. The last 4.9 s stay caption-free. On returning from the rings, read the stranger’s first step and choice of Zeke’s hand. He names himself on line three. Walk to the separate cradle to learn the cost of linking. |
| Ridge | 6 lines, 74 words, then an 8-step drill after victory | The hunter clears his weapon, offers an open hand and chooses first watch after feeling the link release. Recruitment and Link remain on completion. |

28 dialogue records changed, including optional botany, patrol, transmitter and provision lines. Compared nested cue fields with the baseline. No changes. The first discoverability run exposed missing moss and an over-broad casing action. Restored the noun and limited the new clue to the live Beast objective, including migrated partial saves. Check with new players whether the hand movement registers before they tap Talk and whether they hear the difference between a roll call and an order.

**Checkpoint.** 58 app tests and 19 desktop tests passed, one external-save skip.


---

## Pass 3 · Reward looking at the coast and the ruins

**Critical · Large**

- [x] Unlock phone/desktop interactive art inspection for World 2: expand `canInspectArt` in `ExplorationScreen.kt` beyond the `images/rooms/world_1/` prefix so any room with active `RoomTouchHotspots` exposes the title chevron to hide prose and inspect the plate cleanly.
- [x] Audit portrait and widescreen compositions across Sector 9’s `91/93` upgraded plates (and check the remaining `2` non-upgraded paths) to wire direct-touch hotspots with dual-composition coordinates, accessible labels, and full text-action parity.

| Location | Interactive art details to prototype and verify |
|---|---|
| Crash Site & Landing Stream | Split pod hatch, smoldering thruster trench, Chime cradle, first coastal waterline |
| Sunken Passage & Sluice | Sluice handwheel, water-level gauge, drained Aethel vault seal |
| Tideglass Beach, Camp & Research Station | David’s cookfire & Penny, Kaelen’s cove lookout, Megan’s Tidewatch intake filter, bioluminescent prism housing |
| Temple Gate & Lock Chamber | Cymatic relief lock, resonant stone lintel, Sentinel-3 chassis counter |
| Hall of Echoes & Murals | Three Aethel cymatic murals, cracked acoustic conduits, coolant manifold valves |
| Stasis Chamber & Ring Array | Concentric stasis rings (existing hotspot), frosted pod latch/release handle, floor frost threshold |
| Canopy Ridge | Spent rifle casings, claw-scored stone, Anchor rig focal point |
| Source Gate & *Astra* Hangar/Bridge | Horn resonator, stone cup, pressure plate, breaker array, *Astra* power conduits, Bridge relic cradle |

- [x] Review environmental VFX across all `93` rooms (`37` currently active): reinforce the spatial gradient from sunlit salt spray and drifting jungle spores into bioluminescent tideglass, dead dry Aethel stone, cold Stasis frost, and warm restored *Astra* deck lighting—honoring reduced-motion and flash-disable settings.
- [x] Verify visible post-quest world consequences: drained sunken passage, repaired Tidewatch water system (`Clinician Megan`), lively camp (`Chef David` & `Penny`), cleared patrol/scout routes (`Kaelen`, `Lost Patrol`), Botanist specimens, and *The Astra*’s physical power-up sequence across Hangar and Bridge.

**Ready when** players discover clues directly on the room plates, notice at least two permanent changes they caused in Sector 9, and can still finish every quest using text links alone.

### Milestone D findings

| Check | Before | After |
|---|---:|---:|
| Sector 9 portrait / wide plate pairs reviewed | 91 upgraded + 2 revised landing scenes | 93 / 93 plus the Bridge |
| Sector 9 targets with paired bounds | 0 | 49 across 32 rooms, plus 1 on the Bridge |
| Explicit effects / inherited weather / intentionally still | 37 / 24 / 32 | 58 / 15 / 20 |

- Portrait plates are 1088 × 1920. The wide art uses independent 16:9 compositions. The phone title toggles prose, large desktop layouts can hide both side panels and compact desktop keeps its Room and Status drawers. The same visible action dispatches from either composition and from text. The table above is a list of locations to investigate. Multiple murals lead to one reading, the Source pressure control is a gauge at the valve, and the chamber cradle is distinct from the pod. No new puzzle gates.
- The spent brass is drawn on the shelf while the clue is live. The falls shelter is behind the water on portrait and off to the right on wide. Check discovery of the shelter and the outer sluice wheel on extra-tall phones during player observation. Bounds and labels do not measure discoverability.
- The resolver test covers both compositions, reduced effects, effects off and flash suppression in 94 spaces. Frost retires on waking. Amber light follows installation through boarding. The drains still respond to the wheel, which remains reversible. Megan’s canteens, Penny’s pawprints, Kaelen’s lookout stakes and patrol names, and the clipped specimen tags persist via existing flags.
- Passed 25 runtime, 53 app and 8 desktop tests, including 15 gameplay captures in DesktopWorld2RoomArtGameplayTest. Automated checks cover authored actions and sample state changes. A full human touch playthrough remains outstanding.


---

## Pass 4 · Tighten the jungle/facility loop and clear every validator

**High · Medium**

- [x] **Zero-warning World 2 validator suite**:
  - Fix all **3 active `validate_room_presence.ps1` duplicate-NPC bugs** in Sector 9:
    1. `after:ms_w2_mq01_complete`: `zeke` simultaneously active in `sector9_landing_stream` and `sector9_stasis_chamber`.
    2. `after:ms_w2_mq03_complete`: `zeke` simultaneously active in `sector9_hangar_bay` and `sector9_stasis_chamber`.
    3. `after:ms_w2_beast_defeated`: `gh0st` simultaneously active in `orbital_executive_dock` and `sector9_canopy_ridge`.
  - Fix `sector9_temple_gate`’s duplicate `description_variants` entry flagged by `validate_narrative_prose.ps1`.
  - Build `scripts/validate_world2_content.ps1` (`-StrictArt -StrictAudio -StrictInlineActions`) modeled on `validate_world1_content.ps1`, verifying that all `93` Sector 9 rooms and every milestone/state description variant resolve every visible `[action:...]` noun cleanly with `0` warnings.
- [x] **Navigation & backtracking audit**: Time an uninterrupted World 1 exit → *Astra* liftoff run and a completionist detour run. Verify that shortcuts (such as the Hangar-to-Crash maintenance hatch and hub-node transitions between `hub_3_sector9` and `hub_4_facility`) read unmistakably in prose, minimap, and direction indicators (`NEARBY_THREAT` travel preserved).
- [x] **Diagnostic-first puzzle pass (`SOURCE_LANGUAGE_AND_PUZZLE_REFINEMENT_PLAN.md`)**:
  - Review the Sluice wheel, Bioluminescent Prism optics (`prism_optics`), Stasis Ring alignment, Anchor drill (`nova_link`), and Source Gate four-part bypass (horn, cup, pressure, breakers).
  - Ensure default puzzle text describes observable physical behavior first, puts explicit solution nudges behind optional Hints, preserves non-color and keyboard/accessibility controls, and rewards completion with a physical room state change.
- [x] **Interruption hygiene**: Audit tutorials (Cooking, Fishing, `nova_link`, 3-party formation), quest banners, level-ups, and item cards around Orion’s waking, *The Beast* victory, and *The Astra* bridge sequence so system popups never step on quiet story beats.

**Ready when** every World 2 validator reports `0` warnings, players navigate the 93-room coast-to-facility loop without dead-end confusion, and puzzles read as physical ancient machinery rather than abstract UI riddles.

### Milestone E findings

| Uninterrupted crash → powered hangar | Walks | Unique walked rooms | Node crossings | Scripted room actions | Simulated time |
|---|---:|---:|---:|---:|---:|
| Main, Lv4 | 78 | 35 | 19 | 23 | 59.4 s |
| Manifest launch, Lv5 | 78 | 35 | 19 | 23 | 57.7 s |
| Geared, ten quests + tapes and cabinet | 207 | 56 | 43 | 43 | 52.4 s |

- The harness clocks combat while walking, story advances and puzzle input are immediate. Counts stop at the powered cradle. Two more moves and four actions cover boarding through touchdown. The geared party wins faster despite 129 extra moves. Do not use virtual seconds as a human chapter duration. The next observation should time the optional return loop from Stasis to the Ridge (129 moves between those stages on the long route). See `build/reports/world2-combat-audit/*-pacing.csv`.
- The runner checks the live room link, current minimap path and cross-node exit on each measured leg, including the coast/facility boundary. The guarded scout is locked until combat clears. Nearby threat still changes the indicator without blocking movement. The maintenance hatch now names both ends. Turbine access goes through Stasis and Coolant Lines, so hub reachability includes those reciprocal cross-node links.
- The geared run salvaged one board from the waterlogged console, spent it with two scrap and one wiring bundle at the standard bench, installed Canopy Hopper and verified consumption of the crafted core. Both tape pickups credited one copy. Existing item cards, lounge and booth code are unchanged.
- Stasis diagrams, pressure maps, ground lead, drowned console and prism adjustments are optional help. The Anchor remains a consent scene granting Link on completion. No new modal tutorial or extra puzzle was inserted. Prism diagnostics report position, spread and saturation. The step buttons, keyboard, dial units and capture tolerances remain intact. Cooking and fishing keep their activity triggers. The notice policy tests hold prompts, narration and level presentation through dialogue and all four crew scenes. Both clients defer quest overlays while scenes are active.
- Zeke moves from the stream to Stasis at the gate and to the hangar on installation. Gh0st reaches the orbital dock after World 4. The global presence sweep also required cataloguing the existing Spire safehouse flag and ending both later regional assignments before the epilogue. Gate-open state and milestone saves retain distinct descriptions.
- Strict art, audio and inline validation passed on 93 rooms, 10 nodes, 68 variants, 655 flag combinations and 142 cue references. A disposable copy with a broken noun and missing plate failed as expected. Strict World 1 passed on 82 rooms. Presence passed on 445 rooms and 50 NPCs. The repository-wide prose tool still fails outside this pass (173 errors, 132 warnings, down from 195 and 157 on cb667cec). No new diagnostic lines or remaining Sector 9 flags. Keep those other chapters in their own review.
- Test checkpoint passed 2 runtime, 89 app and 23 desktop tests with 1 desktop skip. The combat rerun used the Ridge subset. No device install.


---

## Pass 5 · Give the trio, the ship, and the departure room on screen

**High · Medium to large**

### F · Signature frames and the sub-Shield airlane departure

- [x] Evaluate and storyboard candidate World 2 signature illustrations (portrait + widescreen pairs) where a dedicated frame lands harder than standard room art + busts:
  1. **Orion at the frosted stasis threshold** (hand on the unsealed pod rim, testing his first step out of the prologue).
  2. **Canopy Ridge standoff** (Gh0st’s sightline / *The Beast* emerging above the canopy mist, or the Chime-Anchor resonance link).
  3. ***The Astra* breaking canopy cover into the sub-Shield airlane**.
- [x] Expand `scene_w2_astra_departure` and `scene_w2_astra_descent` (`cinematics.json`, currently 2 steps each) using `docs/design/story_presentation/WORLD2_TO_WORLD3_STORYBOARD.md`: give all four crewmates (`Nova`, `Zeke`, `Orion`, `Gh0st`) an active job during liftoff, sub-Shield interference, and the controlled rough set-down into `spire_sewers_landing`.

### Milestone F findings

| Sequence | Shots before → after | Authored hold and reading time | Crew work |
|---|---:|---:|---|
| Above the canopy | 2 → 5 | 20.2 s | Zeke disconnects hangar power. Nova takes the yoke and recognizes the stream. Orion locates the airlane beneath the Shield. Gh0st catches the Spire sweep pulling them up and cuts reception. |
| Below the towers | 2 → 7 | 24.2 s | Gh0st secures Orion, who calls the gap. Zeke grounds the bus. Nova spends the last burn on a rough low landing. A 1.4 s approach hold leads to touchdown and a crew check. |

- The first cut timed at 46.8 seconds. The revised total is 44.4 seconds before tap delays and the playable guidance stop. Launch still returns to the bridge with guidance compromised. The player can read the display or ask Orion, then commit. Only the completed descent owns the warp, quest finish and next quest start. No second landing recap.
- Reused existing art. The shots below are candidates for paired illustrations, in priority order. Keep captions off the plates. Check the same hands and sightlines in both crops.

| Candidate | Portrait | Widescreen |
|---|---|---|
| First step | Align the thawed thumb streak with Orion’s hand on the raised latch. Hold the first boot over the frost line. | Leave the open shell behind him, with Zeke’s offered sleeve just within reach and space ahead for that step. |
| Ridge | Follow the rifle barrel past Nova’s bracer to the three brass rounds caught in the scores. Let the mist break at the top. | Put Gh0st at one edge lowering his barrel as the canopy heaves behind him. Keep the other three outside the muzzle line. |
| Airlane | Follow the hull up past the split canopy with the stream still visible underneath and the Shield above. | Let the ship bank toward the low, dark gap. The Shield stays continuous above the coast, the searchlights high beyond the bow. |

- First-step art has the strongest case for new work. The existing launch and Anchor plates already carry the other two moments. Review the actual reading pace and the shift back to playable guidance before commissioning more art.
- Passed 40 app and 13 desktop tests with one desktop skip. Verified all four speakers in each sequence, all shot paths, ordered cues, the original touchdown gain and no premature handoff during step-through. A per-record comparison against HEAD found the same ordered audio fields, including all 173 cinematic entries.

### G · Three-hero interface hierarchy and physical transitions

- [x] Audit **3-hero combat staging** (`Nova + Zeke + Orion`) on narrow phones (`100%` and `135%` font scale) and desktop (`< 840 dp` compact targeting bar and widescreen): portrait spacing, ATB readiness readability, ally-target selection for Orion’s heals/support, `nova_link` feedback, and 4-enemy jungle formations.
- [x] Verify **4-tier scene-locked dialogue** across World 2’s 3-speaker and 4-speaker group conversations (`Nova` right, active speaker left, zero mid-scene layout jumping) vs. intimate 2-speaker moments (Nova/Zeke at the crash, Orion/Zeke or Nova/Orion at Stasis, Nova/Gh0st at Canopy Ridge).

**Ready when** three-hero combat and four-person dialogue stay uncluttered on a narrow phone at `135%` text scale and *The Astra*’s liftoff feels like a true chapter finale earned by a full crew.

### Milestone G findings

| Surface | Font scales | Combat frames | Dialogue frames | Total |
|---|---|---:|---:|---:|
| Starborn_Encounter_Lab, 900 × 1890 px at 420 dpi, about 343 × 720 dp | Android system 100% / 135% | 16 | 50 | 66 |
| Desktop compact, 768 × 720 dp | Compose 100% / 135% | 8 | 50 | 58 |
| Desktop wide, 1280 × 720 dp | Compose 100% / 135% | 8 | 50 | 58 |

- `World2PhoneFramesTest` and `World2DesktopFramesTest` originally captured 182 PNGs in the root and desktop module `build/reports/world2-g` directories. Dialogue uses the real scene planner and art on a neutral field. The 23 story lines span crash, post-Stasis, post-Beast watch, three-speaker awakening and four-speaker supper. Two controls cover the routine console hint and the existing World 1 reader illustration. The latter suppresses both portraits. World 2 signature art remains proposed.
- Nova holds the right. The other active speakers hold the left. Groups keep a single close-up. The intimate phone layout now shows a smaller, dim listener opposite the speaker. The Ridge watch gets a reply from Nova. The speaker top stayed within the two-pixel tolerance inside every tested scene. Text reserves space for later lines. This trades some empty space on short replies for a stable reading position.
- The combat fixture pauses production controllers at half health with Nova and Orion ready, Zeke at 65% ATB, and four different jungle threats. This is a deliberate layout stress case. A and B use earned campaigns for balance. Both clients selected Zeke with Field Patch, verified his HP increased, switched to Nova and verified Link healed Orion. The phone cycles allies and confirms by name. Desktop can click a figure directly. Link shows regeneration on the crew.
- **Refined C follow-up.** Android portrait combat now uses overlapping ranks, independent tap areas, red HP and amber ATB beams, and a single focused readout. The crew stays on one row with larger portraits. Demo, guided tutorial, landscape and tablet screens retain their existing Android layouts. Desktop uses the same formation and boss placements with its own command panels. Connected parts share the core’s turn. The Conductor and deployed drones have independent ATB.
- On the 900 × 1890 emulator, the four-enemy formation held its bounds through targeting and Link at both text scales. The test checks that staggered ranks overlap, the elite is larger, and the tap regions stay separate. The widths below include transparent sprite margins. The earlier four-enemy layout measured 240 px at 100% and 175 px at 135%.

| Sprite in the production combat UI | 100% text | 135% text |
|---|---:|---:|
| Mixed group, Stalker-Vine | 535 px | 448 px |
| Mixed group, Spore-Spitter and Razor-Vine | 442 px each | 370 px each |
| Mixed group, Shard-Hound | 476 px | 399 px |
| Solo standard, Spore-Spitter | 521 px | 436 px |
| Solo elite, Stalker-Vine | 650 px | 544 px |
| Solo boss, The Source Beast | 797 px | 648 px |
| Solo boss, The First Choir | 775 px | 630 px |

- `World2PhoneFramesTest.fieldEncounters` covers all nine boss layouts, a reserve deployment, and three phase transitions. These are staged presentation fixtures. The First Choir uses its own transparent combat art in both clients. Review the output in `build/reports/world2-g/{1.0,1.35}`. Physical phone playtesting remains open.
- The Beast holds its bounds through the transition from Marked Prey to Frenzy. The warning test verifies the complete move name and guard instruction at 100%, 130% and 135% text. The 12 phone regression cases passed. After adjusting warning spacing, the Beast, sampler hint and known-weakness HUD cases passed again. Targeted reruns also passed 30 Android unit cases and five desktop combat cases.
- The earlier Android pass covered seven formation tests. Refined C places Titan’s four linked controls around the chassis and reserves a dedicated core meter. The emulator was reset to 1080 × 2400 and 100% text, then closed. No physical phone install. The desktop Warden opening timed out once under concurrent load and passed both its isolated and full reruns. The stream-bank test now checks both route words without depending on capitalization.
- The shared runtime passed 45 tests. Android passed 1,142 with one intentional skip requiring an explicit player save. The final 10,540-fight matrix reproduced the main-route coordinated three-second result of 94.65 versus 35.85 incoming damage across 20 seeds per branch. Both branches finished without KOs or kit use. Strict World 1, World 2 and presence checks passed again. Audio fields matched the baseline across all edited catalogs.
- The full desktop suite passed 375 tests and skipped the external-save case. All eight World2Part2PersistenceTest cases then passed together with a disposable copy of a production completionist save at Beach Pools, before gathering. The test now waits for actual schematic learning before it crafts and checks for premature credit. No player save was changed. The Android skip is a separate late-game player slot 10 → 21 test.
- The cross-world checks caught two issues. Three painted services need matching prose links while other rest and cooking stops keep plain text. DesktopRestStandardsTest now verifies both sets and still checks rewards and discovery. Zeke must appear with just the safehouse flag in older Spire saves. The presence validator now orders that flag inside MQ11 instead of requiring an extra launch flag on the apartment. Worlds36ProgressionSafetyTest passed and the global presence sweep remained clean.
- The combined Gradle run passed all five requested tasks. After the last Android sizing change, both font-scale capture runs, Android test compilation and lint passed again. Lint reports 0 errors, 365 warnings and 11 hints across the app. The separate global prose audit still includes six pre-existing Astra length diagnostics. Neither Sector 9 nor either in-flight Bridge variant has a remaining prose diagnostic.
- The 135% review sheets are `phone-1.35.jpg`, `story-1.35.jpg`, `desktop-compact-1.35.jpg` and `desktop-wide-1.35.jpg` in `build/reports/world2-g`. The 100% sheets use `1.0`. These are local build outputs. Stop here for Jason’s review before H.


---

## Pass 6 · Let the sound separate living jungle from sleeping stone

**High · Medium · Strictly Approval-Gated**

> **Gate:** Present the complete Milestone H audio proposal—every musical cue, motif callback, ElevenLabs SFX candidate, ducking curve, and room binding—to Jason and wait for explicit approval before modifying any audio file or binding.

- [x] **Audit existing World 2 cue bindings** from `sector9_crash_site` through `astra_bridge` and `spire_sewers_landing`: coastal surf/wind, jungle canopy life, Tideglass resonance, silent Aethel masonry, `amb_w2_stasis_chamber`, combat tracks, *The Beast* boss theme, and *Astra* bridge/common-room beds.
- [x] **Design & pitch harmonic continuity**:
  - How the 87 kHz Fork / Chime lock from World 1 answers Temple Gate and the three cymatic murals.
  - How Orion’s stasis unseal uses silence, frost crack, and ambient ducking so his waking breath lands cleanly before score enters.
  - How *The Beast*’s acoustic hunt mark, metallic-casing hesitation, and Frenzy transition communicate tactically through sound + haptics even without looking at text labels.
  - How *The Astra*’s dormant hull hum warms into full drive spool during `w2_mq05` liftoff and sub-Shield airlane turbulence.
- [x] **Touch & gamepad pass**: Audit footsteps (sand, wet stone, jungle brush, Aethel tile, ship deck grates), sluice wheel crank resistance, prism rotation clicks, stasis latch release, and `nova_link` resonance haptics across Android and desktop controller rumble.

### Milestone H progress · December 28, 2026

- Jason approved the mix using existing audio and a separate audition of new effects. The game still uses the packaged recordings. All 34 ElevenLabs takes remain outside the game pending selection. The first round has two options each for the four Beast cues, drive, airframe buffet, headland wind and sluice, plus three each for sand, wet stone, tile and deck. The second round adds two alternatives each for Frenzy, drive and wind. The audition recommends D for Frenzy, D with a quiet layer of C for drive and C for wind.
- The room mix covers 93 Sector 9 rooms, five ship rooms and the sewer landing. Each has one or two ambient layers and a surface for footsteps. A shared 0.45 ambience trim prevents jumps when the score drops out. The strict World 2 check passed across 10 nodes, 68 variants, 655 states and 150 cues with zero warnings or errors.
- The gate and murals recall the World 1 Fork and Chime. Orion’s latch fades out by 660 ms, leaving 300 ms before his first breath. Sanctuary enters at 3,430 ms. The Beast has separate mark, hesitation, Frenzy and attack signals. Boarding closes the ramp, launch belongs to liftoff and the wet tunnel gets 1,200 ms before the Spire score.
- Automation passed 51 shared runtime tests, 1,142 Android unit tests and 376 desktop tests. One Android and one desktop test were skipped. After adjusting Android fade handling, 46 focused Android tests passed again. The 10,540-fight World 2 matrix completed.
- Still open are take selection, integration of approved effects and a listening and vibration check on phone speakers, headphones and a physical gamepad. Verify the same decisions are readable with sound muted.

**Ready when** the approved mix makes the border between wild coast, dead ruin, and waking ship unmistakable by ear, while remaining completely playable muted.

---

## Pass 7 · Certify end-to-end and prepare for beta observation

**Essential · Ongoing**

- [ ] Export deterministic **earned World 2 checkpoints** (`app/src/debug/assets/playtest/world2/manifest.json`) generated from a continuous legal playthrough starting from the earned World 1 exit save through `spire_sewers_landing` (crash site, Temple Gate, pre-Stasis, post-Orion Hall of Echoes, pre-Beast Canopy Ridge, Source Gate, *Astra* liftoff).
- [ ] Author and certify **World 2 Maestro device suites** (`w2_campaign`, `w2_focused` covering side quests/favors/sluice/prism, and `w2_recovery`) on `Starborn_Encounter_Lab` (`emulator-5554`) with two consecutive passes on a frozen APK hash, matching World 1 Milestone I’s standard.
- [ ] Run full cross-platform verification: `:gameRuntime:test`, `:app:testDebugUnitTest`, `:desktopApp:test`, `:app:lintDebug`, `World2AuthoredContractTest`, `World2RefinementTest`, and `validate_world2_content.ps1` (`0` errors, `0` warnings).
- [ ] Prepare a concise **World 2 Beta Observation Sheet** mirroring `WORLD1_BLIND_SESSION.md` (measuring unaided recall of Orion’s prologue connection, *The Beast*’s prey-mark mechanic, puzzle hint usage, and crew dynamics).
