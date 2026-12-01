# Tactile Living Panels — Carbon Cinematic System & Full-Game Rollout Plan

## 1. Philosophy & Core Problem Statement

*Starborn* is a tactile, grounded industrial-relic JRPG where the player's hands are constantly engaged—flipping switches in dark rooms, tuning frequencies, splicing circuits, and timing combat strikes.

Our previous illustrated cinematic approach fought that identity in four ways:
1. **Passive Stopwatch Lockout:** `IllustratedCinematicOverlay` locked out touch input (`cinematicInteractionModifier = Modifier`) while advancing frames on a fixed timer—rushing slower readers, stalling faster readers, and turning key story moments into passive video playback.
2. **Audio Stopwatch Fragility:** Non-looping cutscene tracks either ran out before the scene ended or forced jarring multi-track trailer stitching (`4` music switches in `52s`), breaking musical immersion.
3. **Trailer Bloat vs. In-World Immediacy:** Narrator preludes and post-title epilogues diluted mystery instead of dropping the player straight into physical stakes.
4. **Legacy "Neon" Chrome Mismatch:** `28.dp` rounded `#060B14` neon-glowing narration cards clashed with *Starborn*'s modern **Carbon** UI language (matte gunmetal, crisp industrial geometry, brushed brass and harmonic cyan accents).

### The New Paradigm: **Tactile Living Panels (Carbon Edition)**
Every illustrated cutscene in *Starborn* becomes an **interactive, breathing storyboard** powered by one shared multiplatform engine (`gameRuntime` + Android `ExplorationScreen` + Desktop `DesktopCinematicOverlay`):
- **You pace the story** on narrative and dialogue panels while the artwork stays perpetually alive with infinite micro-breathing drift, live particle/light layers, and subtle touch/pointer parallax.
- **One cohesive looping musical stem** underscores each cinematic (just like rooms and boss fights), never running out early regardless of reading speed.
- **1–2 physical "Tactile Climax Prompts"** at the emotional or mechanical peak of major cutscenes put the story's decisive action—launching the Sector 9 Chime, sealing Orion's stasis pod, steadying an arcing plasma cutter, unsealing that same pod 20 hours later, holding the final five-person circuit—directly under the player's thumb.
- ** Smash cuts stay auto-timed** ONLY where cinema demands wordless kinetic punctuation (the Beast slamming frosted stasis glass in dead silence, the `STARBORN` title drop, pod impacts).

---

## 2. System Architecture

```mermaid
flowchart LR
    JSON["cinematics.json\n(advance_mode, vfx, interaction)"] --> DS["CinematicAssetDataSource\n& CinematicModels"]
    DS --> Coord["CinematicCoordinator\n& CinematicPlaybackManager"]
    Coord --> State["CinematicUiState\n(Shared Multiplatform)"]
    State --> Android["IllustratedCinematicOverlay\n(Android Touch + Pixel Haptics)"]
    State --> Desktop["DesktopIllustratedCinematicOverlay\n(Mouse/Keyboard + Cursor Parallax)"]
    Android --> Audio["AudioRouter & AudioCuePlayer\n(Looping Stem + Hold Ducking)"]
    Desktop --> Audio
```

### Pillar 1: Hybrid Pacing (`CinematicAdvanceMode`) + Living Camera
| Mode | Behavior | Camera & Parallax | When Used |
| :--- | :--- | :--- | :--- |
| **`TAP`** | Typewriter reveals text at `UserSettings.textSpeed`. First tap completes reveal; next tap advances (`autoAdvanceDialogue` optionally advances `1.6s` post-reveal). | Smooth ease from `start` → `end` over `durationSeconds`, then seamless handoff into **infinite sinusoidal micro-drift** (`±0.6%` scale, `±3.5dp` float) + **live touch/cursor parallax** (`±6dp`). Never freezes. | Narration, subtitles, character dialogue, PA alerts. |
| **`INTERACT`** | Displays a Carbon tactile prompt at `(anchorX, anchorY)` while capturing press/hold anywhere on the canvas (excluding `HOLD TO SKIP`). Advances immediately upon `100%` completion. | Base micro-drift + **reactive tension zoom** (`+3.5%` scale & micro-tremor ramping with `holdProgress`). | 1–2 climax actions per major cutscene. |
| **`AUTO`** | Advances automatically after `durationSeconds` (with optional `fadeOutSeconds` tail dim). | Authored linear/eased move locked to `durationSeconds`. | Wordless smash cuts (`caption_style: "none"`), `TITLE_PLATE` headers, `STARBORN` title card, room wake-up fades. |

### Pillar 2: Cohesive Looping Scores & Dynamic Hold Ducking
- **One Looping Stem Per Scene:** Primary cutscene scores are authored in `audio_catalog.json` with `"loop": true` (and optional `loop_start_ms` / `loop_end_ms`), routed through `AudioRouter` so room audio hands off cleanly when the scene ends or is skipped.
- **Progressive Hold Ducking (`duckMusicOnHold: true`):** During moments like sealing Orion's stasis pod, holding your thumb progressively attenuates active `MUSIC` and `AMBIENT` layers (`1.0f → 0.14f`) in real time—physically muffling the world as frost closes over the glass, and snapping back cleanly if you release early.
- **Dedicated Smash Stingers:** Reserved strictly for fixed `AUTO` punctuation (`music_intro_title_sting`, `sfx_intro_beast_strike`, `music_cue: "silence"`).

### Pillar 3: Data-Driven Tactile Climax Prompts (`CinematicInteraction`)
Defined directly in `cinematics.json` so any scene across Worlds 1–6 becomes physically interactive in ~6 lines of JSON without custom room state machines:

```json
"interaction": {
  "kind": "hold",
  "prompt": "HOLD TO SEAL STASIS",
  "hold_seconds": 1.45,
  "anchor_x": 0.50,
  "anchor_y": 0.68,
  "accent_hex": "#7FE6FF",
  "effect_style": "cryo_frost",
  "start_audio_cue": "sfx_intro_stasis_seal",
  "complete_audio_cue": "sfx_intro_stasis_lock",
  "duck_music_on_hold": true
}
```

#### Tactile Mechanics & Accessibility
- **Forgiving Full-Canvas Engagement:** Visually anchored at `(anchorX, anchorY)` over the artwork's focal mechanism, while pressing/holding *anywhere* on the screen (or holding `Space` / `Enter` / Mouse Left on Desktop) drives the reticle—keeping the player's eyes on the art rather than hunting a small button.
- **Decay Rather Than Harsh Reset:** Releasing a `HOLD` early smoothly decays charge at `2.2x` speed instead of snapping to `0%`, feeling mechanical and forgiving.
- **Pixel 8a Haptic Choreography (`Haptics.kt`):**
  - `Haptics.chargeTick(context, progress)`: Accelerating micro-detents (`135ms → 50ms` cadence, `45 → 215` amplitude) as tension builds.
  - `Haptics.lockIn(context)`: Crisp double-detent latch waveform on `100%` completion.
  - `Haptics.heavyImpact(context)`: Deep shockwave pulse on `AUTO` smash impacts (`sfx_intro_beast_strike`, `sfx_crash_impact`), honoring `UserSettings.disableHaptics`.
- **Reusable `CinematicInteractionEffect` Shaders/Canvas Styles:**
  1. `BRASS_CONDUIT` — Warm brass & cyan harmonic rings converging inward + upward conduit charge bloom.
  2. `CRYO_FROST` — Crystalline ice vignette creeping inward from screen edges + thickening cyan mist + audio muffle.
  3. `CRYO_THAW` — Inverse of `CRYO_FROST` (World 2 `scene_w2_orion_awakening`): warm amber-cyan resonance cracking 20 years of frost outward from center!
  4. `ARC_STEADY` — Erratic cyan/amber plasma arc jitter aligning into a stable phase-locked circle.
  5. `BRACE_IMPACT` — Crimson warning brackets clamping inward into locked amber structural braces.
  6. `FORGE_STRIKE` — Molten gold-and-cyan Construct lattice igniting from the center outward.
  7. `SOURCE_CHORD` — Five protocol harmonic rings converging into a single luminous white-cyan key.
- **Accessibility:** Screen readers / Switch Access expose a standard `Semantics` `onClick` action (`contentDescription = prompt`) that completes the interaction in a single activation; `disableScreenshake`, `disableFlashes`, `disableHaptics`, `highContrastMode`, and `largeTouchTargets` are honored on both platforms.

### Pillar 4: Carbon Matte Visual Language & Data-Driven `vfx`
- **Carbon Chrome (`CarbonCinemaDesign`):**
  - Retires `RoundedCornerShape(28.dp)` `#060B14` neon bubble cards across Android and Desktop.
  - Uses matte gunmetal obsidian (`#0A0E14`, `94%` alpha), graphite inner bevels (`#131B24`), crisp `6.dp`–`8.dp` industrial corners, `1.dp` steel borders (`#263646`), and precision corner ticks in brushed brass (`#FFC857`) or harmonic cyan (`#7FE6FF`).
  - Upgrades **`HOLD TO SKIP`** into a Carbon capsule with a **live fill progress bar** (`650ms` press-and-hold) so players see immediate feedback when skipping.
- **Data-Driven `vfx` Presets on `CinematicStep`:**
  - Comma-separated `"vfx"` tags in `cinematics.json`:
    - `ash_snow` (drifting pale ash/snow motes — loved on Sector 9's vault door)
    - `breach_sparks` (falling amber/cyan welding sparks)
    - `emergency_strobe` (crimson bulkhead alarm pulse + subtle telemetry scanlines)
    - `launch_streaks` (high-velocity vertical cyan/white conduit streaks)
    - `harmonic_rings` (expanding concentric cyan sky/observatory ripples)
    - `cryo_frost` (breathing cryogenic mist & edge frost)
    - `cutter_arc` | `conduit_glow` | `relic_discharge` | `relic_halo`
    - `shield_glare` | `storm_alarm` | `spire_strobe` | `foundry_magma`
    - `anvil_lattice` | `dock_embers` | `void_tear` | `campfire_warmth` | `silence_radiance`

---

## 3. Domain & JSON Schema Additions

### `CinematicModels.kt` (`:gameRuntime`)
- `enum class CinematicAdvanceMode { DEFAULT, AUTO, TAP, INTERACT }`
- `enum class CinematicInteractionKind { TAP, HOLD }`
- `enum class CinematicInteractionEffect { HARMONIC_CHARGE, BRASS_CONDUIT, CRYO_FROST, CRYO_THAW, ARC_STEADY, BRACE_IMPACT, FORGE_STRIKE, SOURCE_CHORD }`
- `data class CinematicInteraction(...)`
- Added to `CinematicStep` & `CinematicStepUi` (with backward-compatible defaults so existing tests and callers compile untouched):
  - `val advanceMode: CinematicAdvanceMode = CinematicAdvanceMode.DEFAULT`
  - `val vfx: List<String> = emptyList()`
  - `val interaction: CinematicInteraction? = null`

---

## 4. Phase 1 Blueprint — Engine + `intro_prologue` Gold-Standard Vertical Slice

> [!IMPORTANT]
> Phase 1 strips out all narrator prelude and post-title epilogue bloat. `intro_prologue` opens **immediately** on the `SECTOR 9 // TWENTY YEARS EARLIER` vault door with drifting snow/ash motes, runs on **one** seamless looping tension score (`music_intro_sector9_loop`), puts **two** physical `HOLD` interactions under the player's thumb, and cuts from the `STARBORN` title card straight into the muffled shift buzzer of Nova's dark bunk.

### Custom Audio Assets Generated for Phase 1
1. **`music_intro_sector9_loop.mp3`** (`MUSIC`, `loop: true`, ~`36s`): Dark, hypnotic, urgent hybrid sci-fi tension pulse in D minor—deep sub-bass heartbeat, taut clockwork percussion, bowed low cello ostinato, and haunting brass-chime overtones engineered for seamless looping.
2. **`sfx_intro_chime_charge.mp3`** (`UI`, ~`2.0s`): Rising brass-and-quartz harmonic capacitor whine triggered as the player presses and holds to launch the Chime.
3. Existing balanced cues retained & gain-matched: `amb_intro_containment_pressure`, `sfx_intro_door_buckle`, `sfx_intro_door_collapse`, `sfx_intro_chime_launch`, `sfx_intro_chorus_answer`, `sfx_intro_stasis_seal`, `sfx_intro_stasis_lock`, `sfx_intro_beast_strike`, `music_intro_title_sting`, `sfx_intro_wake_hum`.

### Beat-by-Beat `intro_prologue` Choreography (9 Steps + Bunk Wake)

| # | Panel Asset | Mode | Caption / Prompt | VFX & Audio Choreography |
| :- | :--- | :--- | :--- | :--- |
| **1** | `intro_v2_01_breach_hall.webp` | `AUTO` (`3.8s`) | `TITLE_PLATE`: **`SECTOR 9 // TWENTY YEARS EARLIER`** | `vfx: "ash_snow,breach_sparks"`. Starts `music_intro_sector9_loop` (`loop: true`) + `amb_intro_containment_pressure`. Vault doors bow inward as pale ash/snow & sparks drift down. |
| **2** | `intro_v2_02_door_buckling.webp` | `TAP` | `ALERT_STRIP` (`SECTOR 9 // LAB PA`): *"CONTAINMENT BREACH — INNER SEAL FAILING"* | Smash cut. `vfx: "emergency_strobe,breach_sparks"`. `sfx_intro_door_buckle` drives 5 escalating impact shakes; frame breathes with touch parallax until player taps `▸`. |
| **3** | `intro_v2_03_chime_load.webp` | **`INTERACT`** (`HOLD` `1.25s`) | `SUBTITLE` (`????`): *"Send the signal. Don't let them take it."*<br>**Prompt:** `HOLD TO LAUNCH SIGNAL` (`BRASS_CONDUIT`) | `vfx: "breach_sparks"`. `sfx_intro_door_collapse` on entry. Holding triggers `sfx_intro_chime_charge`, accelerating Pixel haptics, and converging brass/cyan rings into the launch breech. |
| **4** | `intro_v2_04_chime_launch.webp` | `AUTO` (`2.8s`) | `NONE` (Kinetic Payoff) | Instant smash cut on `100%` lock-in! `vfx: "launch_streaks"`, `sfx_intro_chime_launch`. Brass Chime rockets up the vertical launch shaft. |
| **5** | `intro_v2_05_chorus_answer.webp` | `TAP` | `SUBTITLE`: *"Far away in the dark, something answers."* | Dissolve to observatory dome. `vfx: "harmonic_rings"`, `sfx_intro_chorus_answer`. Analog needles spike while cyan sky ripples expand infinitely until player taps `▸`. |
| **6** | `intro_v2_06_stasis_seal.webp` | **`INTERACT`** (`HOLD` `1.45s`) | `SUBTITLE` (`????`): *"Cut the sound. Seal me in."*<br>**Prompt:** `HOLD TO SEAL STASIS` (`CRYO_FROST`) | `vfx: "cryo_frost"`. Holding creeps crystalline frost inward under your thumb, ticks heavy cryo haptics, and **progressively muffles `music_intro_sector9_loop` & ambience (`1.0f → 0.14f`)** until `sfx_intro_stasis_lock` snaps shut! |
| **7** | `intro_v2_07_beast_strike.webp` | `AUTO` (`3.0s`) | `NONE` (Climax Smash Cut) | Instant cut in `music_cue: "silence"`. Monstrous claw shatters against frosted stasis glass (`sfx_intro_beast_strike` + `Haptics.heavyImpact` + white impact flash). |
| **8** | *(Black Frame)* | `AUTO` (`0.75s`) | `NONE` | Hard cut to pitch black silence—letting the impact reverberate. |
| **9** | `intro_title_wordmark.webp` | `AUTO` (`5.0s`) | `NONE` (`AnimatedStarbornTitleCard`) | `music_intro_title_sting`. Cosmic starfield & anamorphic flare bloom behind `STARBORN`, fading smoothly to black over final `1.5s`. |
| **→** | `new_game_fade_in` | `AUTO` (`4.0s`) | Room Wake (`colony_quarters`) | `sfx_intro_wake_hum` muffled shift buzzer as Nova's dark bunk fades in; player immediately taps `[Turn on the light]`. |

---

## 5. Phase 2 Rollout Matrix — Adapting All 20 Remaining Illustrated Cinematics

Once Phase 1 is verified on the Pixel 8a, Phase 2 sweeps every remaining `"presentation": "illustrated"` scene in `cinematics.json` onto **Hybrid Pacing (`TAP` + `AUTO`)**, **Looping Music Stems**, **Data-Driven `vfx`**, **Carbon Framing**, and **Tactile Climax Interactions** on peak story scenes:

| World | Scene ID | Steps | Looping Music Stem | Explicit `vfx` Presets | Tactile Climax Interaction (`INTERACT`) |
| :--- | :--- | :-: | :--- | :--- | :--- |
| **W1** | `scene_cutter_surge` | 6 | `music_cinematic_cutter_surge` (loop) | `cutter_arc`, `conduit_glow`, `breach_sparks` | **`HOLD TO STEADY CUTTER`** (`ARC_STEADY`) on `w1_cutter_surge_arc_v1.webp` when Jed shouts *"Kill it, Nova!"* |
| **W1** | `scene_relic_sync` | 5 | `music_orion_theme` (loop) | `relic_discharge`, `relic_halo`, `harmonic_rings` | **`HOLD TO GROUND CIRCUIT`** (`ARC_STEADY`) as the Flux Liner dumps discharge into stone (`w1_relic_sync_discharge_v1.webp`). |
| **W1** | `scene_w1_lift_separation` | 3 | Room stem → `silence` + `stinger_motif_jed` | `ash_snow`, `emergency_strobe` | **`TAP TO KEY RADIO`** (`TAP` prompt) after blast shutters slam shut between Nova and Jed. |
| **W1→2** | `scene_launch_crash` | 7 | `music_crash_flight` (loop) | `launch_streaks`, `shield_glare`, `storm_alarm` | **`HOLD TO BRACE FOR IMPACT`** (`BRACE_IMPACT`) on `w1_pod_brace_storm_v1.png` (*"Hook your arm through the frame"*). |
| **W2** | `scene_w2_orion_awakening` | 4 | `music_orion_theme` (loop) | `cryo_frost`, `harmonic_rings` | **`HOLD TO UNSEAL STASIS`** (`CRYO_THAW`) on `w2_orion_stasis_unseal_v1.png`—**physically undoing the player's opening `intro_prologue` seal!** |
| **W2** | `scene_anchor_drill` | 10 | `music_w2_ancient_gateway` (loop) | `relic_discharge`, `conduit_glow`, `harmonic_rings` | **`HOLD TO SHARE THE CURRENT`** (`SOURCE_CHORD`) as Orion, Zeke, and Gh0st steady Nova's hand (`w2_anchor_drill_buckle_v1.webp`). |
| **W2→3** | `scene_w2_astra_departure` | 9 | `music_zeke_theme` (loop) → `silence` | `launch_streaks`, `spire_strobe` | **`HOLD MANUAL BUS`** (`BRACE_IMPACT`) as Spire interference pulls the Astra off the lane (`w2_astra_bridge_crew_v1.png`). |
| **W3** | `scene_w3_lens_heist` | 4 | `music_w3_archive_stealth` → `music_w3_boss_administrator` (loop) | `relic_halo`, `spire_strobe`, `emergency_strobe` | **`HOLD TO CLAIM THE LENS`** (`HARMONIC_CHARGE`) on `w3_lens_vault_claim_v1.png` before Spire lockdown slams shut. |
| **W3→4** | `scene_w3_foundry_flight` | 6 | `music_zeke_theme` → `music_w4_foundry_explore` (loop) | `spire_strobe`, `breach_sparks`, `foundry_magma` | **`TAP ON ORION'S COUNT`** (`TAP`: *"PUNCH THROUGH SEAM"*) on `"Three. Two. Now."` |
| **W4** | `scene_w4_anvil_forged` | 4 | `music_nova_theme` (loop) | `anvil_lattice`, `foundry_magma`, `breach_sparks` | **`HOLD TO BEND THE SOURCE`** (`FORGE_STRIKE`) on `w4_anvil_construct_v1.png` to hold the first Construct shape for one breath. |
| **W4** | `scene_w4_rylos_spared` | 4 | `music_gh0st_theme` (loop) | `dock_embers`, `ash_snow` | Pure `TAP` character drama (no forced action widget—lets Gh0st's quiet restraint breathe). |
| **W4→5** | `scene_w4_outer_shield` | 9 | `music_zeke_theme` → `music_vale_theme` (loop) | `shield_glare`, `launch_streaks`, `spire_strobe` | **`HOLD TO BREACH OUTER SHIELD`** (`BRASS_CONDUIT`) driving the Deep-Core Engine through the planetary array (`w4_outer_shield_breach_v1.png`). |
| **W5** | `scene_w5_anchor_stasis` | 5 | Room stem → `silence` + `stinger_motif_elara` | `cryo_frost`, `void_tear` | `TAP` dialogue + `AUTO` `3.0s` stasis-lock lunge smash cut (`w5_stasis_lunge_v2.webp`). |
| **W5** | `scene_w5_soloist_breach` | 4 | `music_vale_theme` (loop) | `void_tear`, `emergency_strobe` | `TAP` villain monologue + violent zero-G glass shatter (`sfx_combat_enemy_void_blast`). |
| **W5→6** | `scene_w5_cross_the_tear` | 6 | `music_vale_theme` → `silence` (`duckMusicOnHold`) | `void_tear`, `campfire_warmth` | **`HOLD ONTO ELARA`** (`SOURCE_CHORD`, `duckMusicOnHold: true`) on `w5_tear_hands_v2.webp` before the grip breaks into silence. |
| **W6** | `scene_w6_jed_echo_lesson` | 5 | `music_jed_theme` (loop) | `campfire_warmth` | **`HOLD TO TEST THE JOINT`** (`BRASS_CONDUIT`, gentle warm gold) on *"Power off. Then pull the lead."* (`w6_jed_echo_bench_v1.webp`). |
| **W6** | `scene_w6_song_fire_reunion` | 4 | `music_nova_theme` / `stinger_motif_source` | `campfire_warmth`, `harmonic_rings` | Pure `TAP` quiet reunion around the blue fire. |
| **W6** | `scene_w6_silence_rises` | 3 | `silence` → `music_w6_boss_final` (loop) | `silence_radiance`, `void_tear` | Crisp pre-phase-2 boss transition (`TAP` + `AUTO` ascension reveal). |
| **W6** | `scene_w6_final_note` | 19 | `music_w6_boss_final` → `music_nova_theme` → `music_elaras_song` (looping stems) | `void_tear`, `harmonic_rings`, `campfire_warmth` | **2 Finale Interactions:**<br>1. **`HOLD THE FIVE-PART CIRCUIT`** (`SOURCE_CHORD`) on `w6_ending_circuit_v1.webp`<br>2. **`REACH FOR ELARA`** (`HARMONIC_CHARGE`) on `w6_ending_crossing_v1.webp`. |
| **W6** | `scene_w6_epilogue_credits` | 17 | `music_epilogue` → `music_credits_ending` (loop) | `campfire_warmth` | Relaxed `TAP` epilogue at Zeke's diner + `AUTO` animated `STARBORN` credits card. |

*(Note: Non-illustrated `CARD` scenes also inherit the new Carbon matte narration slate automatically so `CARD` and `ILLUSTRATED` scenes share 100% visual cohesion.)*

---

## 6. Verification & Acceptance Criteria

1. **Automated Unit & Asset Integrity Suite:**
   - `:gameRuntime:test` — `CinematicModelsTest` & parser coverage for `advance_mode`, `vfx`, and `interaction`.
   - `:app:testDebugUnitTest` — Updated `IntroCinematicAssetIntegrityTest`, `CinematicMusicIntegrityTest` (verifying looping stem metadata), `CinematicSkipInvariantTest` (skipping mid-`TAP` or mid-`HOLD` restores ducked audio and completes cleanly), and `LateGameLandmarksAndCinematicsTest`.
   - `:desktopApp:verifyGameAssetParity` & `:desktopApp:test` — Full Android/Desktop asset parity and updated `DesktopCinematicSnapshotTest` exercising `TAP` and `HOLD` completion on Desktop.
2. **On-Device Pixel 8a (`46121JEKB11849`) Verification:**
   - Verify 60fps Canvas VFX, touch parallax, accelerating X-axis haptic ticks during `HOLD TO LAUNCH SIGNAL` and `HOLD TO SEAL STASIS`, real-time underwater audio muffling on stasis seal, dead-silent Beast Strike smash cut, `STARBORN` title sting, and seamless wake-up into Nova's dark bunk.
