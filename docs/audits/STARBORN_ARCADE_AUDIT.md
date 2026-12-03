# Starborn arcade audit

**3 December 2026 · Astra Recreation · baseline review and refreshes**

## Visual refresh and Simulation Deck

- **Canopy Hopper** gives the hopper a crouch, stretch, and landing shadow. Woven nests, notched pads, moss logs, and distinct predators make routes easier to scan. An amber pattern warns just before an eel goes live.
- **Spire Infiltrator** gives each sentinel a distinct silhouette and a visor that points along its movement. Vulnerable sentinels retain their shapes, with a hollow core for Overclock and a ring as it expires.
- **Slag Catcher** puts light and detail on the crucible rim. Catch effects originate at the contact point, a broken bucket has a broader burst, and venting opens two steam jets. Caught objects disappear when they enter the crucible.
- **Harmonic Pulse** gives each lane a waveform that grows with combo and tracks the chart clock. A successful tap rings only the lane that judged it. The wave stays still with reduced flashes, while lane and scoring feedback remain legible.
- **Simulation Deck** has separate room actions for **arcade cabinets** and **Great Frontier VHS**. The cabinet list uses each game’s marquee colors and keeps the prize dispenser and tokens together. The VHS action opens the original CRT and tape shelf directly.

The Android emulator verified both inline links, opened all six cabinets, and captured the four refreshed playfields after starting a run. The Android build, 36 unit checks across the arcade and Astra, and four desktop checks passed. Animation readability through long runs and hardware audio timing remain playtest items.

## Refresh delivered

| Cabinet | First refresh on Android and desktop |
|---|---|
| Deep Mine Asteroid Drill | Labeled Left, Right, Boost and Drill. A guide near the ground uses the landing rules to show alignment and safe speed. Boost and drilling have distinct sustained sounds. |
| Canopy Hopper | The arrows and Hop button get direct instructions. A quick press survives between simulation frames, and one direction can queue during a hop. |
| Spire Infiltrator | The first-run brief explains turning ahead of intersections. The gauge and vulnerable sentinels warn when Overclock has two seconds left. |
| Slag Catcher | The brief introduces drag and arrow steering. The heat readout sits beside Vent and prompts the player at 75%. |
| Orbital Defense 2000 | Every third sector introduces a dreadnought. Three charging cannon rings foreshadow its volley. An enemy breakup cue distinguishes a kill from the player laser. |
| Harmonic Pulse | Numbered pads line up under the lanes. Drawn notes and scoring use the same strike position, and short pad presses and chords are queued. |

All six briefs use larger, unnumbered text and the pause action is labeled Pause. Desktop pointer controls update independently so holding one action can coexist with a second.

The Android debug build, 33 arcade unit tests and two desktop cabinet checks passed. The Android emulator opened all six installed cabinets on the first tap from the Astra’s Recreation Lounge and captured each brief and control layout. The fixture uses a restored set of cabinets. A separate Canopy run accepted a Hop press, awarded ten points, and passed pause, resume and exit.

Physical playtesting is still needed for rhythm timing on speaker and Bluetooth, a first-time player’s successful Deep Mine extraction, and difficulty and token pacing across complete runs. The baseline below records the earlier findings and remaining playtest targets.

## Verdict

Keep the six cabinets and the repair-to-recreation loop. Each cabinet has a clear premise and artwork that links it to the world where it was found. Put the first polish pass into Deep Mine’s landing and feedback. Fix Harmonic Pulse’s visible strike alignment in the same first pass, then use a device check to tune the audio timing. Orbital Defense has the clearest case for a new gameplay beat.

## Cabinet assessments

| Cabinet | What the shipped game does | First refresh and acceptance check |
|---|---|---|
| **Deep Mine Asteroid Drill** | The loop is approach, brake, land, drill, refuel. Clean landings raise the multiplier and fissures reward precision. Crash text identifies a missed pad or hard impact. The engine writes a thrust event throughout held boost. Android plays the laser on each reported thrust frame and ignores the drilling event. | Give boost one sustained sound and drilling a distinct start, working texture and completion. Put alignment and descent-speed feedback close to the probe or pad. Verify that a new player can explain a crash and perform one landing and extraction unaided. |
| **Canopy Hopper** | Lanes, moving platforms, a hop, and five nests make a legible arcade goal. Failure messages distinguish hazards and occupied nests. | Check the predictive cues for sinking platforms, lane direction, and time pressure. Verify that quick swipes and directional presses produce the intended hops, and that a failed jump reads as a gameplay mistake. |
| **Spire Infiltrator** | The four sentinels use distinct steering logic. Overclock changes their state, lets the player turn the chase around and supports combo scoring. | Preserve the pursuit reversal. Test early turns at intersections and add a clear warning before Overclock expires if the current feedback is easy to miss. Test sentinel identity and warning state without relying on hue alone. |
| **Slag Catcher** | The paddle tracks a target with a speed cap. Safe catches build heat and multiplier, bombs cost buckets, and steam venting reduces heat. The old bucket-matching idea is not the current game. | Make the catch–heat–vent decision visible right where the player is aiming. Confirm wrist-length drags and reversals feel predictable and that players discover how to vent before their first overheat. |
| **Orbital Defense 2000** | Grid enemies peel into dives and a mystery ship rewards attention. Sector clears pay a bonus and replenish limited resources, but the next wave rebuilds the same six-by-three roster. | Prototype one new attack formation or a distinct flagship sector. Keep pilot and enemy fire visually and audibly distinguishable under sustained fire. Test whether players can anticipate the new pattern by the end of their first encounter with it. |
| **Harmonic Pulse** | A 124 BPM grid generates taps, denser subdivisions and later chords. The engine follows reported music position with drift correction and restarts the music between 42-second phases. Hit feedback uses existing SFX and haptics. | Fix the coordinate conversion first. Both renderers multiply note positions by the already-scaled strike height. A note judged perfect is drawn at 74% of the lane instead of on its 86% strike line. At round-one fall speed it reaches the visible line about 228 ms after the hit center, after the engine’s roughly 195 ms late-miss threshold. Then measure audible beat, visible strike and tap result together after starting, pausing, resuming and retrying. Compare speaker, wired if available, and Bluetooth. Use the result to decide whether to adjust chart offset, add calibration or change the hit window. Judge chord reliability separately from timing. |

## Shared presentation and rewards

- **P1 · Harmonic Pulse strike line.** Convert normalized note and strike-line positions using the same viewport height on Android and desktop. Add a rendering check that a note at the engine’s target time centers on the ring, then verify that an on-beat tap earns the expected rating. Fix this before adjusting BPM or hit windows.

- **P1 · Standardize the first run.** Each cabinet already has a how-to panel and a pause/results flow. Check which instructions survive first contact with the controls. Preserve each cabinet’s visual identity and use Deep Mine to establish the standard for Start, pause, restart, result and return to the Astra.
- **P1 · Give sounds a job.** In Deep Mine, the landing, drilling and refuel should be distinguishable while the player watches the probe. In Harmonic Pulse, test whether the hit cue confirms the timing or obscures the underlying beat. Inspect event duplication and rapid playback under held input.
- **P2 · Show a useful goal in Recreation.** Surface the score for the next medal and reward next to the personal best. The desktop cabinet directory lists medal thresholds, while the Android Recreation card mostly shows high score and earned tier initials. The display, results and reward service should use the same threshold source.
- **P2 · Tune the reward loop with real runs.** Live thresholds for Slag Catcher are **5,000 / 15,000 / 30,000** versus the old specification’s **7,500 / 20,000 / 40,000**. Orbital Defense is **7,500 / 20,000 / 40,000** versus **10,000 / 30,000 / 60,000**. The desktop directory agrees with current code for both. Keep these values during initial testing. Record three blind attempts and three coached attempts per cabinet, time to first bronze, reason for ending the run and tokens earned per minute. Compare mastery rewards with the repeatable token path at the prize dispenser.
- **P2 · Confirm the surrounding loop.** Check discover → repair → installed → first launch on earned campaign saves, then score → claim → reload → prize redemption. Test pause, back, app backgrounding and return to room music. Exercise minimum and enlarged touch targets, reduced flashes and haptics off. Test keyboard and controller separately wherever they are supported.

## Evidence and limits

- Reviewed the six shared engines, Android screens, desktop cabinet directory, score and reward service, original specification and all six shipped backdrops. The main play areas in the backdrop art leave room for sprites and hazards. Readability of those moving overlays requires gameplay evidence.
- 31 engine and service checks and two desktop cabinet directory checks passed. They cover deterministic behavior, reward handling and entry UI. They do not measure first-player skill, input latency or music timing.
- Offline analysis of the Harmonic Pulse track found a strong pulse near the authored 124 BPM over the opening 40 seconds. That supports the tempo choice. It cannot establish beat-zero alignment or speaker and Bluetooth output latency.
- Android Recreation launch and start-screen capture passed for the first five cabinets with a disposable save at 1080 × 2400. The script’s generic scroll selector matched three nodes before reaching the sixth card. Harmonic Pulse did open and run separately from the Android debug launcher. Recreation-to-Harmonic on this build still needs a targeted rerun.
- Deep Mine and Harmonic Pulse were started, paused, resumed and taken to their no-input results through the Android interface. Deep Mine reported “MISSED THE ORE PAD” with a zero score and restarted from its initial flight state. Harmonic ran through harmony collapse, displayed a zero-score result and offered retry. These runs check presentation and transitions. They do not establish successful landing, actual touch timing, scores or the difficulty curve.
- The Pixel 8a was disconnected. The emulator had audio output disabled. Physical touch and output timing, the four remaining active-play routes, and earned campaign unlocks remain open.

## Code references

- [Original design and medal targets](../design/arcade_games_specification.md)
- [Shared arcade thresholds and payouts](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/arcade/domain/ArcadeService.kt#L52)
- [Deep Mine landing classifier](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/arcade/games/deepmine/DeepMineEngine.kt#L236) and [Android audio dispatch](../../app/src/main/java/com/example/starborn/feature/arcade/ui/DeepMineArcadeScreen.kt#L91)
- [Canopy Hopper hop and landing rules](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/arcade/games/canopyhopper/CanopyHopperEngine.kt#L136)
- [Spire sentinels](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/arcade/games/spireinfiltrator/SpireInfiltratorEngine.kt#L270)
- [Slag movement and venting](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/arcade/games/slagcatcher/SlagCatcherEngine.kt#L116)
- [Orbital wave formation](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/arcade/games/orbitaldefense/OrbitalDefenseEngine.kt#L127)
- [Harmonic chart generation](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/arcade/games/harmonicpulse/HarmonicPulseEngine.kt#L115) and [Android note rendering](../../app/src/main/java/com/example/starborn/feature/arcade/ui/HarmonicPulseArcadeScreen.kt#L447) and [desktop note rendering](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/arcade/HarmonicPulseArcadeScreen.kt#L394)
