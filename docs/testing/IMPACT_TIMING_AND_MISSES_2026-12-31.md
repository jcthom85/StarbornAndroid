# Impact timing and misses · December 31, 2026

**Original observation. Leave Android hit timing alone.** The possible second Android impact in the [visual audit](COMBAT_VISUAL_AUDIT_2026-12-31.md) did not appear. Desktop does show a hit ring behind a miss. Android also cuts the end off the block label. Both are presentation issues. Gameplay, effects, art, saves and the release are unchanged. Phase 5g remains paused.

**Follow-up.** Jason approved the two presentation fixes. The [local retest](#local-retest) passed. The signed private beta remains unchanged.

## What appeared on screen

| Case | Evidence | Finding |
|---|---|---|
| Android Basic | [96 ms](evidence/impact_2026-12-31/basic-96-thumb.png) · [624 ms](evidence/impact_2026-12-31/basic-624-thumb.png) | Painted impact and travel path early. No second burst after the art fades. |
| Android Arc Tether | [96 ms](evidence/impact_2026-12-31/tether-96-thumb.png) · [624 ms](evidence/impact_2026-12-31/tether-624-thumb.png) | The zigzag travel path and painted hit overlap on arrival. The late frame is clear. |
| Android misses | [Enemy](evidence/impact_2026-12-31/miss-96-thumb.png) · [Nova](evidence/impact_2026-12-31/incomingMiss-192-thumb.png) · [Enemy with Shield](evidence/impact_2026-12-31/shieldMiss-96-thumb.png) | All three show MISS! without a new contact ring. The persistent shield remains visible. |
| Android blocked hits | [Enemy](evidence/impact_2026-12-31/block-336-thumb.png) · [Nova](evidence/impact_2026-12-31/incomingBlock-336-thumb.png) | The independent defense flash is visible. The label reads BLOCKE on both targets. |
| Android Hydraulic Kick removing Shield | [96 ms](evidence/impact_2026-12-31/kick-96-thumb.png) · [800 ms](evidence/impact_2026-12-31/kick-800-thumb.png) | The painted hit, shatter, break badge and damage label compete early. The label outlasts the hit, with no late contact ring. The controller emitted one Guard Break and one impact. |
| Android tick, incoming physical attack, two hits on one target, hit over a shield | [Controller output](evidence/impact_2026-12-31/events.txt) · [isolated layers](evidence/impact_2026-12-31/layers.csv) | No generic ring surfaced. The incoming Basic and damage tick still show damage feedback. The overlapping case delivered two impacts. |
| Desktop miss | [128 ms](evidence/impact_2026-12-31/desktop-128.png) · [240 ms](evidence/impact_2026-12-31/desktop-240.png) | A physical ring and four ticks appear behind MISS! for both target types. The ring ends while the text remains. Disabling flashes dims the ring. |

## Why the Android timing hypothesis changed

[CombatScreen](../../app/src/main/java/com/example/starborn/feature/combat/ui/CombatScreen.kt) removes the styled hit at 560 or 620 ms. Damage lasts 720 ms, or 1,800 ms on Guard Break. The gap is real. [CombatFxOverlay](../../app/src/main/java/com/example/starborn/feature/combat/ui/components/CombatFxCanvas.kt) can enter its generic branch in that gap. Its centered child gets alignment and a draw order, with no requested size. [ElementalImpactBurst](../../shared/src/androidJvmMain/kotlin/com/example/starborn/shared/combat/CombatElementVisuals.kt) skips drawing when the smaller dimension is zero.

- The [size probe](evidence/impact_2026-12-31/measure.txt) reproduced the call with a measurement callback. It measured **0 × 0**. The same renderer sized to its parent measured **315 × 315** and drew 6,371 nonblack pixels at 144 ms. The unmodified overlay's unstyled physical and burn tick cells stayed black across all 28 samples with numbers hidden.
- [Early grid](evidence/impact_2026-12-31/grid-144.png) and [late grid](evidence/impact_2026-12-31/grid-624.png) use three columns. Rows show Basic / Tether / Solar Beam, miss / block / burn tick, production-sized call / explicitly sized control / physical, then blank / two hits 55 ms apart / Guard Break label and hit. The separate shatter is present only in the full-screen Kick case.
- With plain numbers hidden, Basic and Tether had zero lit pixels from the 512 ms sample onward, the two-hit cell from 544 ms and Solar Beam from 560 ms. This includes samples every 16 ms from 544 through 736 ms. The Guard Break badge remained visible at 1,776 ms and was gone at 1,840 ms. These are sampled Compose times, not wall-clock performance measurements.
- **Do not size the Android burst globally as a cleanup.** Doing so could expose both the late burst and a false contact on misses. If a future design needs generic feedback for unstyled damage, decide it once per event and distinguish genuine damage, misses and defense explicitly.

## Desktop contact feedback

[DesktopCombatScreen](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopCombatScreen.kt) sends a hit cue with a non-null zero amount on a miss. [DesktopCombatHit](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopCombatFeedback.kt) requests the generic burst even without a hero style and gives it the full target area. The shared renderer falls back to physical geometry. This happens at the start of the event.

In the desktop grids the first row is the isolated miss, unstyled physical hit, block and reduced-flash miss. The second row shows labeled misses on an ally and enemy, defended damage and a blank control. The [pixel comparison](evidence/impact_2026-12-31/desktop-comparison.csv) found **zero differing pixels** between the isolated miss and physical hit in all nine samples. Both had 2,292 lit pixels at 128 ms and none at 240 ms. The shield on blocked damage was still visible at 320 ms. See [counts](evidence/impact_2026-12-31/desktop.csv).

The two existing 5f panels contained 384 and 403 misses targeting enemies, plus 180 and 204 targeting the party. These are logged opportunities only. The desktop and Android samples above establish what the tested renderers display.

## Android text

[Normal text](evidence/impact_2026-12-31/labels-1.0.png) shows BLOCKE. [130% text](evidence/impact_2026-12-31/labels-1.3.png) shows BLOCK and clips the right edge of IMMUNE. The text and outline use a fixed 112 dp width, 294 pixels here. [Layout results](evidence/impact_2026-12-31/labels.csv) flagged overflow for BLOCKED at both sizes and IMMUNE at 130%. MISS! also raised an overflow flag, although the entire word and punctuation were legible in both captures. Judge the actual frames alongside the flags.

## Scope and reproduction

- Used a disposable read-only API 37 emulator session, 1080 × 2400 at 420 dpi, and the existing isolated local playtest APK. The Pixel and its installs were untouched. No 5g scenarios ran. No fresh run of the signed Play build or human playtest is implied.
- The [Android probe](evidence/impact_2026-12-31/AndroidImpactObservation.kt) uses a synthetic isolated session and feeds 12 controlled log cases through the production controller and combat screen. It exercises rendering without asking the engine to resolve damage, spend resources or change real saves. The shielded positive hit is an overlay stress case. Full-screen sampling started after delivery of the batch. The precise 55 ms stagger is tested separately in the layer grid. The full-screen set has 109 sampled frames plus an idle reference. The linked phone previews are scaled down. The black-background grid isolates effects from scenery, camera and sprites.
- The [desktop probe](evidence/impact_2026-12-31/DesktopImpactObservation.kt) calls the production cue and bubble composables offscreen with representative inputs. Each 180 px cell is clipped to isolate adjacent effects. An initial unclipped control picked up spill from the neighboring shield. Only the isolated run is reported. [PixelCheck](evidence/impact_2026-12-31/PixelCheck.java) compares the two top-left cells directly.
- To reproduce, include the archived Kotlin files temporarily in the app Android test and desktop test source sets respectively. Run only AndroidImpactObservation on a disposable test installation and DesktopImpactObservation with the test JVM property `probe` pointing to an output directory. Run PixelCheck with the desktop output directory as its argument. Three Android observations and the desktop observation passed. The assertions check capture integrity. The recorded images and measurements establish the findings. Full output remains locally under `playtests/artifacts/impact-verification-328/`.

## Original proposal

Approve a small feedback correction separately. Suppress the desktop generic burst on misses while preserving MISS!, dodge motion, real hits and defense. Let Android BLOCKED and IMMUNE fit at normal and enlarged sizes. Recheck both targets, the reduced-flash setting and a real block. Leave Android hit durations, the generic burst size, art and all combat rules unchanged. Review the five Warden states separately before any replacement or resumption of 5g.

## Local retest

December 31 · Android first. Jason approved fitting BLOCKED and IMMUNE and removing the generic desktop miss ring. No change to gameplay values, animation timing, the Warden, or the signed Alpha bundle. Phase 5g remains paused.

### Android

[DamageNumberBubble](../../app/src/main/java/com/example/starborn/feature/combat/ui/components/CombatFxCanvas.kt) measures the full word and its outlines together. It allows the label to extend beyond a small target while keeping its horizontal drift within the screen. The font, scale animation, duration, shield flash and generic burst size stay unchanged.

| Label | Scale | Baseline → local width in pixels | Result |
|---|---|---|---|
| BLOCKED | 100% | 294 → 371 | Complete |
| BLOCKED | 130% | 294 → 410 | Complete |
| IMMUNE | 100% | 294 → 281 | Complete |
| IMMUNE | 130% | 294 → 310 | Complete |

Compare [normal before](evidence/impact_2026-12-31/labels-1.0.png) and [after](evidence/impact_fix_2026-12-31/labels-1.0.png), [enlarged before](evidence/impact_2026-12-31/labels-1.3.png) and [after](evidence/impact_fix_2026-12-31/labels-1.3.png). [Measurements](evidence/impact_fix_2026-12-31/labels.csv) show no overflow on either corrected word. The existing MISS! diagnostic flag remains while the visible word is complete. Full-screen frames confirm BLOCKED on [Welder Bot](evidence/impact_fix_2026-12-31/block-336-thumb.png) and [Nova](evidence/impact_fix_2026-12-31/incomingBlock-336-thumb.png).

- Five checks passed on an isolated API 37 emulator. The three archived Android probes were rerun with the compact portrait check and a [new regression test](../../app/src/androidTest/java/com/example/starborn/AuthoredEncounterPresentationTest.kt) at opposite screen edges, in 56 dp slots at 100% and 130% text.
- The [event log](evidence/impact_fix_2026-12-31/events.txt) from twelve controlled cases matched the baseline byte for byte. Across [28 timing samples](evidence/impact_fix_2026-12-31/layers.csv) each isolated layer was visible or blank at the same samples as before. Pixel counts can vary with text width and randomized movement. No late Android ring appeared. The underlying burst still measures zero. No Pixel operation, player save or 5g test was involved.

### Desktop

[DesktopCombatHit](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopCombatFeedback.kt) now skips the generic burst for zero-damage miss events. Compare [128 ms before](evidence/impact_2026-12-31/desktop-128.png) and [after](evidence/impact_fix_2026-12-31/desktop-128.png). The isolated miss and reduced-flash miss cells stayed blank in [all nine samples](evidence/impact_fix_2026-12-31/desktop.csv). The two labeled misses retained MISS!. The physical, blocked and defended cells each matched the baseline [pixel for pixel](evidence/impact_fix_2026-12-31/comparison.csv).

The archived desktop observation and three [clarity tests](../../desktopApp/src/test/kotlin/com/example/starborn/desktop/DesktopCombatClarityTest.kt) passed, covering ring suppression, the evader in Silence Tide and Guard Break after a second. The captures are controlled rendering checks. Desktop is outside the January 1 release.

### Release decision

Keep the [available Alpha 328](CLOSED_ALPHA_328_2026-12-31.md) for the private beta pending the Play phone check and invitation review. The tagged Android code still has the 112 dp label width. This cosmetic issue can wait for the next approved Android update. Shipping the entire local checkout would also change the Momentum requirements and tutorial content. No new submission was made. Discuss the Warden and resuming 5g separately.
