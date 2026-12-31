# Tune World and the crew · Phase 4s · December 30, 2026

**Decision for review.** Keep the four portraits and the new ability description. The cast recalls the part each character played in the finale without adding another step to a turn. The ending and all gameplay values remain intact. Phase 4t is still proposed.

## What the player sees

The [ability details](../../app/src/main/assets/skills.json#L1449) now read

> Nova’s Source connection is gone. The crew’s four voices still carry the song of the six Echoes through the Choir circuit.

The [cast](../../shared/src/androidJvmMain/kotlin/com/example/starborn/shared/combat/TuneWorldChoir.kt) shows **Orion · Gh0st · Nova · Zeke** together, each in their own color. The order follows the solved Choir phrase. Nova fills the third beat and Zeke answers. “Four Voices” replaces the solo attribution in the Android cut-in. The actor remains Nova, and the ability list still shows Source damage, all enemies and Stun. The portraits recall the song even when a crew member is down or absent.

- On [Android](../../app/src/main/java/com/example/starborn/feature/combat/ui/components/CombatTacticalChrome.kt), the existing max-overcharge presentation keeps its timing, reduced-motion behavior and flash settings. The ordinary action banner and interrupt or break priorities are unchanged.
- On [desktop](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopCombatScreen.kt), a short static version appears after a successful cast. It lasts 465 ms without pausing the simulation or changing input focus.
- The existing harmonic cue plays as before. I chose a visual reminder over playing the entire 880 ms puzzle phrase on top of the combat sounds. “Four Voices” describes the crew’s role. No recorded vocals were added.

## Compared with [4r](TUNE_WORLD_2026-12-30.md)

| Earned route using the same planned Guard | Credits | Matched fights | Identical campaign summaries, events and ending traces |
|---|---:|---:|---:|
| Original | 16/16 | 432 | 48/48 |
| Varied | 16/16 | 432 | 48/48 |

All 96 files matched byte for byte. Both seed-17 save copies matched after excluding only protobuf field 20, the save timestamp. Comparing the skill data found only the description changed. The ending scripts and runtime were untouched.

The Key still arrives at the reunion. Neither boss requires Tune World. A wrong phrase permits retry. A correct one queues the final note. Completing the scene grants the Art and 3,000 XP once, before credits. Diner reload, photo replay and the NG+ starting state matched 4r.

At Canopy Root Step, three Basics still funded a one-tap cast. It spent three Momentum, left a cooldown of five and dealt 240–325 critical damage plus Stun against the resistant Sentinel. The final controller banner still showed ten interrupts, four Stability Breaks and two Tune Worlds across the 16 paired seeds. The two panels repeated the same postgame results. The earlier defeats with different Guard choices remain open.

## Verification and limits

- The two campaign tests and the 17 selected 4r regression checks passed. These include the seven historical Source fixtures, desktop ending resumes, puzzle behavior, two-target effects and audio routing. The campaign runner measures the underlying simulation. It does not render the new art.
- [Android](../../app/src/androidTest/java/com/example/starborn/TuneWorldObservationTest.kt) used a separate package and a copy of the earned seed-17 save on the API 37 emulator. At zero Momentum the details show the revised text. At three, Use still makes a single cast and leaves zero. Normal and 135% text captures show the four voices. The original three finale and puzzle checks also passed.
- A separate 320 dp, 135% text, reduced-motion test exposed a clipped title and portraits arriving late in a cold render. The narrow version now uses “MAX” and smaller type. Android warms the existing combat portraits while Nova can choose the Art and resolves any uncached portrait at cast time. A screenshot and the visible ends of all three lines confirm the full text fits. The same check switches to Blast Wave and verifies its ordinary title and subtitle.
- [Desktop](../../desktopApp/src/test/kotlin/com/example/starborn/desktop/TuneWorldDesktopTest.kt) used a staged solo Nova with three Basic Attacks and a Warped Sentinel at 1280 × 720. The first attempt missed the offscreen Use button. Scrolling by list index made the click reproducible. The banner appears after use, the bank empties and the banner clears. The fixture’s room and party are deliberate test inputs.
- No human listening or recognition test, physical phone, actual January beta save or full NG+ replay. A still frame cannot tell us whether someone recognizes the four beats in under half a second. In the player round, ask who powered the attack and whether Nova’s Source connection returned before explaining the intent.

## Reproduction

Use the [4r run instructions](TUNE_WORLD_2026-12-30.md#evidence-and-reproduction) with the same 16 seeds and Guard policy. Compare each panel directory, including the ending traces, directly with the matching 4r directory. The original 4r comparator separately verifies the underlying 4q controls. Run the desktop check with `./gradlew :desktopApp:test --tests '*TuneWorldDesktopTest'`. For Android, stage the earned slot-2 copy in the isolated package as in 4r and run `TuneWorldObservationTest`. The narrow layout test runs without a save.

Local evidence in `playtests/artifacts/tune-world-crew-327/` includes `compare.py`, both panels, slot copies, logs, source snapshots and a verified archive. Review `frames/details.png`, `frames/cast.png`, `frames/cast-large.png`, `frames/narrow.png` and `frames/desktop.png` alongside the action logs.

**Next discussion.** Keep this presentation and move to the proposed 4t whole-kit review? No further change to the Art or phase 4t work has been authorized.
