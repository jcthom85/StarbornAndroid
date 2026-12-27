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
| A | Sector 9 combat audit, 2→3 party scaling, and trio economy measurements | 1 (Planned) |
| B | *The Beast* apex hunt and three-hero partnership encounter | 1 (Planned) |
| C | Crash aftermath, Orion’s stasis threshold, Gh0st’s recruitment, and crew voices | 2 (Planned) |
| D | Interactive room art hotspots, environmental VFX, and visible world consequences | 3 (Planned) |
| E | Jungle/facility route pacing, cymatic/sluice/prism puzzle clarity, and zero-warning validators | 4 (Planned) |
| F | Signature story illustrations and the four-crew *Astra* airlane departure | 5 (Planned) |
| G | Three-hero combat HUD, narrow-phone targeting, and group dialogue hierarchy | 5–6 (Planned) |
| H | Sector 9 soundscape, cymatic motifs, silence, and tactile feedback *(Approval-gated)* | 6 (Planned) |
| I | Earned World 2 checkpoints, Maestro suites, and cross-platform regression | 7 (Planned) |
| J | Revisions based on observed beta playtest behavior | 7 (Planned) |

---

## Pass 1 · Scale combat from a duo to a three-person crew

**Critical · Large**

### A · Audit Sector 9 from earned World 1 exit saves

- [ ] Build `World2CombatAuditTest` starting from real earned World 1 completion states at `sector9_crash_site` (both the Level 4 main-route save with `8 AP` and the Level 5 completionist save with crafted rigs/mods and leftover consumables—never empty synthetic fixtures).
- [ ] Inventory every required, optional, and roaming Sector 9 encounter across `hub_3_sector9` and `hub_4_facility`, including all four `enemy_movement.json` patrols (`w2_wilds_hound_patrol`, `w2_facility_sentinel_patrol`, `w2_hall_acoustics_ambush`, `w2_conduit_junction_drone`). Record party size (`2` before `w2_mq03` stasis release vs. `3` with Orion), enemy patterns, available skills, AP progression (`+8 AP` across World 2 → `14 AP` by liftoff), Sentinel-3 shop gear, Cooking/Fishing/Tinkering loops, and rest stops (Chef David’s camp, Scout Kaelen’s cove, Hunter’s Blind, Distribution Manifold).
- [ ] Evaluate Orion’s recruitment kit (`w2_mq03`) in live trio fights: verify whether his core healing/support baseline (`Field Patch` / `orion_stasis_stitch`, cymatic control, Stability/Shield utility) makes adding a third turn-taker feel immediately distinct rather than simply diluting enemy pressure by 33%.
- [ ] Trace status pressure (Poison/Spore, Bleed, Optics Static/Blind, Stagger, Guard/Shield), elemental weaknesses, turn economy, and flat-DR scaling across `20` seeds per cell (basic attacks, 1.5s/3.0s delayed selection, defensive play, greedy skills, target priority, and coordinated trio play).
- [ ] Reconcile any data-backed tuning cleanly with `World2AuthoredContractTest` (preserving guaranteed crafting `extraDrops` at `sector9_stream_wetlands`, `sector9_wilds_thickets`, `sector9_wilds_nest`, `sector9_foyer_left_gallery`, `sector9_conduit_junction`, and `sector9_vents_gantry`, as well as the `sector9_hall_acoustics_lab` split encounter budget).

| Encounter | Decision to bring forward |
|---|---|
| Coastal / Stream `Mist Glider` & `Moss Borer` pair | How does World 1’s duo rhythm adapt to evasive coastal fauna and status attrition after the crash? |
| Wetlands & Thickets `Spore Spitter` / `Razor Vine` | When do Poison/Bleed cleansing, meal buffs, and target focus save medkits over a long jungle trek? |
| Wilds `Shard Hound` pack & roaming patrol | How do Nova and Zeke control fast pack flanking before Orion joins? |
| Sunken / Facility `Ruin Guardian` | How does heavy Aethel stone armor punish uncoordinated hits compared to Dominion riot frames? |
| Hall of Echoes `Sentinel Orb` + Acoustics Lab ambush | How does newly recruited Orion change target control, sustain, and multi-threat tempo in a 3-person party? |
| Canopy approach `Stalker Vine` elite check | Is the three-person build ready for high-vitality ambush pressure before Canopy Ridge? |
| Canopy Ridge `The Beast` | How do Nova, Zeke, and Orion protect marked prey and exploit acoustic/metallic openings together? |

### B · Make *The Beast* an apex hunt and a trio partnership test

The Iron Warden was disciplined industrial armor with a mechanical shield lock. *The Beast* (`sector9_canopy_ridge`, `860 HP`, `340 Stability`) is a desperate, warped biological predator hunting by resonance across open stone and canopy roots.

- [ ] Establish a readable two-phase hunt rhythm (`BOSS_DESIGNS.md`, `HOLD_THE_STARS_FROM_8_TO_9_5.md`):
  - **Hunt Phase (100%–50% HP)**: Telegraph **Mark Prey** on a specific crew member → committed high-threat **Pounce / Rending Claw** → brief **Post-Lunge Recovery** window where Stability damage spikes.
  - **Frenzy Phase (< 50% HP)**: Shift unmistakably in posture, callout, and pacing into a committed **two-action rush** followed by a longer **Overextended Recovery** window that rewards surviving the surge cleanly.
- [ ] Wire the **spent-casings / metallic-resonance hesitation** beat so scouting Canopy Ridge’s physical clues (`spent casings`, Gh0st’s firing angle, acoustic sensitivity) gives the 3-person crew an earned tactical opening during the hunt—distinct from brute-force DPS and readable even with damage numbers hidden.
- [ ] Test `1.5s` and `3.0s` human reading delays across `20–30` seeds so slower readers can recognize **Marked Prey**, protect the targeted companion (Guard, Zeke’s stance/interception, Orion’s sustain/shielding, or Smoke/Evasion), and cash in the recovery break.
- [ ] Flow cleanly from victory into Gh0st’s Canopy Ridge standoff, the **Anchor drill** unlocking `nova_link`, and Gh0st’s transition onto the crew for `w2_mq05`.

| Crew response to Marked Prey / Frenzy | Intended result |
|---|---|
| Marked target Guards or receives Zeke/Orion protection before the lunge | Lunge damage is blunted without KO; crew enters the recovery window intact |
| Crew triggers metallic/acoustic disruption during the committed stalk | Beast hesitates, shedding Stability and exposing a clean trio punish window |
| Crew breaks Stability during Post-Lunge or Frenzy overextension | Committed rush collapses into an attributed Break with visible stagger |
| Party ignores the prey mark and trades greedily during Frenzy | Heavy, dangerous two-hit mauling that forces recovery decisions |

**Ready when** first-time players can tell *The Beast*’s hunt rhythm apart from the Iron Warden, explain how they protected marked prey, and feel Orion pull real weight in his first boss fight.

---

## Pass 2 · Carry the crash into Orion’s waking

**Critical · Medium**

- [ ] **Crash aftermath (`w2_mq01` · `sector9_crash_site` → `sector9_landing_stream`)**: Carry World 1’s emotional momentum across the pod hatch. Let Jed’s absence, the bruised quiet after the answering lamps, and Zeke’s shift from complicit insider to field partner register through short, physical actions (checking the cracked pod shell, the warm Chime, the first step into living wet air—never an exposition recap).
- [ ] **Temple Gate resonance (`w2_mq02`)**: Make the Chime’s pull toward the overgrown Aethel threshold feel physical and curious rather than bureaucratic quest routing.
- [ ] **Prologue recognition & Orion’s stasis release (`w2_mq03` · `sector9_stasis_chamber`)**:
  - Stage the release latch/handle as the unmistakable physical reverse of the prologue seal (frost cracking, pressure vent, silhouette behind glass).
  - Give Orion stillness at the open threshold: let him hesitate, test his weight on the floor, and choose between the rail and Zeke’s offered hand before speaking at length.
  - Keep the Stasis Chamber emotionally immediate; defer dense Aethel/Source technical orientation to the Bridge cradle once Orion has walked under his own power.
- [ ] **Canopy Ridge & Gh0st (`w2_mq04` → `w2_mq05`)**: Let Gh0st’s competence, dry threat calculus, and respect for what the Chime just did during the Anchor drill establish why a lone hunter boards *The Astra* with them.
- [ ] **Voice discipline across puzzles and favors**: Keep the four crew voices immediately distinguishable without speaker labels—**Nova** (practical mechanic, tactile), **Zeke** (access, procedure, dry corporate self-awareness), **Orion** (architectural cymatics, precise memory, quiet disorientation at how much time passed), and **Gh0st** (sightlines, survival economy, minimal words).

**Ready when** players connect Orion’s pod to the prologue without being told, remember his first step onto the floor, and hear four distinct people solving problems together by liftoff.

---

## Pass 3 · Reward looking at the coast and the ruins

**Critical · Large**

- [ ] Unlock phone/desktop interactive art inspection for World 2: expand `canInspectArt` in `ExplorationScreen.kt` beyond the `images/rooms/world_1/` prefix so any room with active `RoomTouchHotspots` exposes the title chevron to hide prose and inspect the plate cleanly.
- [ ] Audit portrait and widescreen compositions across Sector 9’s `91/93` upgraded plates (and check the remaining `2` non-upgraded paths) to wire direct-touch hotspots with dual-composition coordinates, accessible labels, and full text-action parity.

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

- [ ] Review environmental VFX across all `93` rooms (`37` currently active): reinforce the spatial gradient from sunlit salt spray and drifting jungle spores into bioluminescent tideglass, dead dry Aethel stone, cold Stasis frost, and warm restored *Astra* deck lighting—honoring reduced-motion and flash-disable settings.
- [ ] Verify visible post-quest world consequences: drained sunken passage, repaired Tidewatch water system (`Clinician Megan`), lively camp (`Chef David` & `Penny`), cleared patrol/scout routes (`Kaelen`, `Lost Patrol`), Botanist specimens, and *The Astra*’s physical power-up sequence across Hangar and Bridge.

**Ready when** players discover clues directly on the room plates, notice at least two permanent changes they caused in Sector 9, and can still finish every quest using text links alone.

---

## Pass 4 · Tighten the jungle/facility loop and clear every validator

**High · Medium**

- [ ] **Zero-warning World 2 validator suite**:
  - Fix all **3 active `validate_room_presence.ps1` duplicate-NPC bugs** in Sector 9:
    1. `after:ms_w2_mq01_complete`: `zeke` simultaneously active in `sector9_landing_stream` and `sector9_stasis_chamber`.
    2. `after:ms_w2_mq03_complete`: `zeke` simultaneously active in `sector9_hangar_bay` and `sector9_stasis_chamber`.
    3. `after:ms_w2_beast_defeated`: `gh0st` simultaneously active in `orbital_executive_dock` and `sector9_canopy_ridge`.
  - Fix `sector9_temple_gate`’s duplicate `description_variants` entry flagged by `validate_narrative_prose.ps1`.
  - Build `scripts/validate_world2_content.ps1` (`-StrictArt -StrictAudio -StrictInlineActions`) modeled on `validate_world1_content.ps1`, verifying that all `93` Sector 9 rooms and every milestone/state description variant resolve every visible `[action:...]` noun cleanly with `0` warnings.
- [ ] **Navigation & backtracking audit**: Time an uninterrupted World 1 exit → *Astra* liftoff run and a completionist detour run. Verify that shortcuts (such as the Hangar-to-Crash maintenance hatch and hub-node transitions between `hub_3_sector9` and `hub_4_facility`) read unmistakably in prose, minimap, and direction indicators (`NEARBY_THREAT` travel preserved).
- [ ] **Diagnostic-first puzzle pass (`SOURCE_LANGUAGE_AND_PUZZLE_REFINEMENT_PLAN.md`)**:
  - Review the Sluice wheel, Bioluminescent Prism optics (`prism_optics`), Stasis Ring alignment, Anchor drill (`nova_link`), and Source Gate four-part bypass (horn, cup, pressure, breakers).
  - Ensure default puzzle text describes observable physical behavior first, puts explicit solution nudges behind optional Hints, preserves non-color and keyboard/accessibility controls, and rewards completion with a physical room state change.
- [ ] **Interruption hygiene**: Audit tutorials (Cooking, Fishing, `nova_link`, 3-party formation), quest banners, level-ups, and item cards around Orion’s waking, *The Beast* victory, and *The Astra* bridge sequence so system popups never step on quiet story beats.

**Ready when** every World 2 validator reports `0` warnings, players navigate the 93-room coast-to-facility loop without dead-end confusion, and puzzles read as physical ancient machinery rather than abstract UI riddles.

---

## Pass 5 · Give the trio, the ship, and the departure room on screen

**High · Medium to large**

### F · Signature frames and the sub-Shield airlane departure

- [ ] Evaluate and storyboard candidate World 2 signature illustrations (portrait + widescreen pairs) where a dedicated frame lands harder than standard room art + busts:
  1. **Orion at the frosted stasis threshold** (hand on the unsealed pod rim, testing his first step out of the prologue).
  2. **Canopy Ridge standoff** (Gh0st’s sightline / *The Beast* emerging above the canopy mist, or the Chime-Anchor resonance link).
  3. ***The Astra* breaking canopy cover into the sub-Shield airlane**.
- [ ] Expand `scene_w2_astra_departure` and `scene_w2_astra_descent` (`cinematics.json`, currently 2 steps each) using `docs/design/story_presentation/WORLD2_TO_WORLD3_STORYBOARD.md`: give all four crewmates (`Nova`, `Zeke`, `Orion`, `Gh0st`) an active job during liftoff, sub-Shield interference, and the controlled rough set-down into `spire_sewers_landing`.

### G · Three-hero interface hierarchy and physical transitions

- [ ] Audit **3-hero combat staging** (`Nova + Zeke + Orion`) on narrow phones (`100%` and `135%` font scale) and desktop (`< 840 dp` compact targeting bar and widescreen): portrait spacing, ATB readiness readability, ally-target selection for Orion’s heals/support, `nova_link` feedback, and 4-enemy jungle formations.
- [ ] Verify **4-tier scene-locked dialogue** across World 2’s 3-speaker and 4-speaker group conversations (`Nova` right, active speaker left, zero mid-scene layout jumping) vs. intimate 2-speaker moments (Nova/Zeke at the crash, Orion/Zeke or Nova/Orion at Stasis, Nova/Gh0st at Canopy Ridge).

**Ready when** three-hero combat and four-person dialogue stay uncluttered on a narrow phone at `135%` text scale and *The Astra*’s liftoff feels like a true chapter finale earned by a full crew.

---

## Pass 6 · Let the sound separate living jungle from sleeping stone

**High · Medium · Strictly Approval-Gated**

> **Gate:** Present the complete Milestone H audio proposal—every musical cue, motif callback, ElevenLabs SFX candidate, ducking curve, and room binding—to Jason and wait for explicit approval before modifying any audio file or binding.

- [ ] **Audit existing World 2 cue bindings** from `sector9_crash_site` through `astra_bridge` and `spire_sewers_landing`: coastal surf/wind, jungle canopy life, Tideglass resonance, silent Aethel masonry, `amb_w2_stasis_chamber`, combat tracks, *The Beast* boss theme, and *Astra* bridge/common-room beds.
- [ ] **Design & pitch harmonic continuity**:
  - How the 87 kHz Fork / Chime lock from World 1 answers Temple Gate and the three cymatic murals.
  - How Orion’s stasis unseal uses silence, frost crack, and ambient ducking so his waking breath lands cleanly before score enters.
  - How *The Beast*’s acoustic hunt mark, metallic-casing hesitation, and Frenzy transition communicate tactically through sound + haptics even without looking at text labels.
  - How *The Astra*’s dormant hull hum warms into full drive spool during `w2_mq05` liftoff and sub-Shield airlane turbulence.
- [ ] **Touch & gamepad pass**: Audit footsteps (sand, wet stone, jungle brush, Aethel tile, ship deck grates), sluice wheel crank resistance, prism rotation clicks, stasis latch release, and `nova_link` resonance haptics across Android and desktop controller rumble.

**Ready when** the approved mix makes the border between wild coast, dead ruin, and waking ship unmistakable by ear, while remaining completely playable muted.

---

## Pass 7 · Certify end-to-end and prepare for beta observation

**Essential · Ongoing**

- [ ] Export deterministic **earned World 2 checkpoints** (`app/src/debug/assets/playtest/world2/manifest.json`) generated from a continuous legal playthrough starting from the earned World 1 exit save through `spire_sewers_landing` (crash site, Temple Gate, pre-Stasis, post-Orion Hall of Echoes, pre-Beast Canopy Ridge, Source Gate, *Astra* liftoff).
- [ ] Author and certify **World 2 Maestro device suites** (`w2_campaign`, `w2_focused` covering side quests/favors/sluice/prism, and `w2_recovery`) on `Starborn_Encounter_Lab` (`emulator-5554`) with two consecutive passes on a frozen APK hash, matching World 1 Milestone I’s standard.
- [ ] Run full cross-platform verification: `:gameRuntime:test`, `:app:testDebugUnitTest`, `:desktopApp:test`, `:app:lintDebug`, `World2AuthoredContractTest`, `World2RefinementTest`, and `validate_world2_content.ps1` (`0` errors, `0` warnings).
- [ ] Prepare a concise **World 2 Beta Observation Sheet** mirroring `WORLD1_BLIND_SESSION.md` (measuring unaided recall of Orion’s prologue connection, *The Beast*’s prey-mark mechanic, puzzle hint usage, and crew dynamics).
