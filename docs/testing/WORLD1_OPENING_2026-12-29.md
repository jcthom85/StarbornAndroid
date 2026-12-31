# Hold the Stars · Pixel opening check · December 29, 2026

**Scope.** Codex ran New Game through the first Faulted Loader victory, then loaded the same pre-fight quicksave and won after reading the diagnostic strip. Both routes passed. This is one device check with known objectives. No blind players participated.

## Build and setup

- Pixel 8a, Android 17 (API 37), 1080 × 2400 at 420 dpi. Font scale 1.0, window and transition animations 1.0, animator duration unset.
- 1.3.243-playtest (327), `0b439219` with the uncommitted Android save/offer handoff, campaign instrumentation and route tests. A local Gradle init script replaced the playtest application ID suffix with `.opening327` for this run. Both app and test APKs used that package family. No project build configuration changed.
- Selected **Demo Lock** in title settings before New Game. Music, effects and voice 100%, environment FX full, text speed 1×. Tutorials, shake, flashes, rumble and room vignette on. Auto-advance, auto-brace, large buttons, high contrast and one-handed targeting off. No grants, scenarios or instant wins. No fixed random seed.
- Local evidence under `playtests/artifacts/resume-327/` includes the build script, source diffs, logs, screenshots and saves. These ignored files stay on the test machine. Local and installed app SHA-256 matched for each build.

| Snapshot | App APK SHA-256 | Source diff SHA-256 |
|---|---|---|
| Both live routes | `4ea576c60ed4becdb7fae4eef4ee37495e6ac93e2dde8f3dda9b02c6622c6648` | `87168526c1871d1df5217fa492b3570aea26d65dd88605c9a6e8b8e58d09c212` |
| Label fix and updated Android test | `9ec73922a4dd1a13f986c432bd86e409e746b9a052fbbee00b05a32362b46945` | `e98b68e16a2383405e29a7c2b6f5f4baa509dc0b927c8fe02058e8b55049612e` |

## What the screen told the player

| Step | Observation | Local evidence |
|---|---|---|
| Prologue | The date card established Sector 9 twenty years earlier. The arrows and verbs matched the upward signal launch and downward stasis seal. Both worked on the first attempt. The title played through to Nova’s bunk. | `intro1`, `intro3–7`, `intro11–13`, `bunk0` |
| Bunk | The only highlighted action in the dark was the light. Once lit, the sparking door panel and locked west exit indicated the problem. The ticket named Jed. The projector was left alone. | `bunk-lit`, `panel`, `move` |
| Finding Jed | Pod Row offered several exits. Opening Quest gave the south turn. The shaft named Jed’s bunk to the west. One tap at the former label position after it collapsed missed. Tapping the arrow worked. Watch for repeat misses before changing navigation. | `pod`, `quest`, `lift`, `jed2–3` |
| Breakfast | The conversation links being late to lost pay and a damaged cutter to injury. Chose to split breakfast. Cards showed one Cryo-Inductor, two Scrap Metal and one Ration Pack, in order. Nova had 140/140 HP, level 1, zero XP, Mining Pistol and Flux Liner equipped. | `breakfast4–5`, `pickup1–3`, `party` |
| Yard | Pit Landing echoed Jed’s yellow rail west. The exit said Scrap Yard. The room offered a red Loader target and a separate orange strip link. Quicksaved before touching either. | `landing`, `yard2`, `save1` |

## Does the strip make a visible difference?

| Observed cue | Enter directly | Read the strip first |
|---|---|---|
| Brief and first input | Brief suggests inspection. Engage highlights Jed. Selected him without inspecting. | The strip names the bypassed governor and Shock. The brief explains double Stability damage. Engage also highlights Jed. |
| Starting Stability | Full | Three quarters |
| After Prybar Pin | “Weak to Shock. Tap Nova.” | Same prompt |
| Nova’s Abilities | 0/3 Momentum | 1/3 Momentum, Overcharge and +25% on Arc Tether |
| First Break | Arc Tether left some Stability. Nova and Jed each used Attack before Break. | Arc Tether broke the Loader directly after Pin. |
| Victory | 35 XP, one Scrap Metal, Mira and north exit available | Same rewards and exit |

The strip advantage is visible across the two runs. Neither the strip nor the opening brief explicitly connects both starting bonuses to scouting. Inspect becomes available after choosing Jed. Record the first action after Engage and what players credit for Break before revising either brief. The scouted run also showed the Crew Combo banner after Jed followed Nova.

The direct run took about six minutes from New Game to victory. The second took about two minutes from cold-loading the yard quicksave to victory. Both include screen capture and review pauses. These times do not measure player pacing or comparative difficulty. The routes ended at the open shutter during Wake Up Call. See `direct1–15`, `loadyard`, `strip` and `scout1–13`.

The local `earned/` directory holds verified copies of the pre-fight quicksave and post-fight scouted live session and autosave. The quicksave SHA-256 is `7c86a75038056d25dbaffdab438a5a723d2db42b5341d0676accde8341d1459d`. The post-fight autosave SHA-256 is `fa4e109bc7e65b118a036c5f526559c0d87194ce278682d48b72857f83ba81be`. Use a dedicated package for future checks.

## Defect and retest

**Keep the spacing fix.** After Break, tap “Take your shot.” On both routes the meter covered the bottom of “Broken +25%” under the Loader. This reduced readability at the first free attack. The shared formation now lifts the label above a single enemy’s meter when necessary. Sprite position, hit regions, multi-enemy layouts, tutorial copy and combat rules are unchanged.

The original Android test stopped at an obsolete numeric Stability label. The active layout shows a labeled bar. The revised test checks the label, the actual decrease without Break, the handoff to Nova and the bonus bounds against the meter. The bounds assertion failed on the original APK and passed after the fix. Compare `regression.png` and `fixed.png`. The retest used the scouted instrumented fixture with one-handed targeting, flashes and shake suppressed. It did not repeat both complete live runs.

- 33 focused host checks passed after the fix, including 22 opening runtime tests, three Loader view-model tests and eight earned-route checks covering the opening, pickups, World 1 main and completionist routes and legacy Warden recovery.
- Three desktop combat flow checks passed. Desktop framing was not reviewed by eye.
- All five Pixel checks passed on the fixed build. These covered the Loader layout, delayed and failed saves with retry, pending launch with forced demo and simulated unlock, cold autosave-only recovery and full-access pending launch. The launch tests skip the scene.

After comparing all three earned files byte for byte with the Pixel, removed only the temporary app and its test package. The regular Playtest app remains on 1.3.240 (324). Rebuilt the normal playtest APK and test APK locally without installing either over an existing profile.

**Still open.** Uninterrupted Planetary Impact, full phone recovery and billing checks, human listening, accessibility variants, five blind starts and the rest of the [phone checklist](../playtest/WORLD1_ACCEPTANCE_CHECKLIST.md). No full acceptance runs claimed. See the [living roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) before another pass.
