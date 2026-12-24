# World 1 · Milestone I technical run

**In progress, 23–24 December 2026.** Local macOS run with the Milestone I changes based on `584abec6`. Includes automated tests and a manual emulator investigation. No player session or listening results are included.

## Build and settings

- Current Pixel build, December 24 at 09:49:40 EST, 1.3.220-playtest (304), SHA-256 `4a01daaaaeccee871039cc05427a0f62dde2e4b54a5834e3940c0223dc301a0f`. The game was closed before replacement. Verified matching SHA-256 on the emulator and Pixel, with first install time unchanged. No automated play on the Pixel. See `bench-pixel-install.log`, `bench-pixel.digest` and `emu-bench.digest`.
- December 24 follow-up, 1.3.220-playtest (304), SHA-256 `3421c661f4953b60f64f553ff134955d50787b9e01ca3f3d1ed525226550ef57`. Installed on Pixel 8a at 08:32:15 EST while the game was closed. Verified unchanged first install time and matching APK digest. The phone was left closed. See `locker-pixel-install.log`.
- December 23 wrapping build, 1.3.220-playtest (304), SHA-256 `7c4e6cbd993d3fe4b2c14771e4f959f6ffd42c10f2c6590383ef817e829a8f1a`. Verified the installed APK on the Pixel 8a and emulator. In-place Pixel update on December 23 at 22:11 EST, with no data reset or automated play on the phone.
- Android 17 emulator, API 37, 1080 × 2400, font scale 1.0 unless noted. Window and transition scales 1.0. Animator scale unset. Audio output disabled. Maestro 2.11.0 uses a fresh playtest profile and default game settings, without a forced seed. Focused cases may load scenario saves.
- Local evidence under `playtests/artifacts/milestone-i/1.3.220-20261223/`. Maestro run IDs resolve under `playtests/artifacts/maestro/` and include device settings, hashes, JUnit and screenshots. Those directories are ignored by Git.

## Actions and observations

| Check | Observation | Evidence |
| --- | --- | --- |
| Opening text | Android passed 13 dialogue and campaign checks. The linked cargo netting remained tappable. The lit bunk keeps the projector and door panel labels together at normal and 135% font scale. | `wrap2-tests.log`, `wrapped-lit-bunk.png`, `wrapped-lit-bunk-large.png` |
| Desktop layout | Five focused checks passed. Narrow widths allow breaks inside long labels. Tested 16, 24 and 32 sp, explicit newlines, action offsets and a single final word. | `wraptests.log` |
| Opening smoke | Two consecutive passes from fresh profiles. Verify light, panel, west exit and breakfast choice. Verify one Cryo-Inductor, two Scrap Metal and one Ration Pack on three cards, then both equipped items before and after travel. Runs took 307 and 322 seconds. | `20261223-221522-da4e502a`, `20261223-222029-effb1506` |
| Opening recovery | Two consecutive passes. Open the door, save to slot 1, travel west, load, force-stop and relaunch. The open route survived both restores. Runs took 137 and 133 seconds. | `20261223-221039-5bc4949f`, `20261223-221308-1e5b4709` |
| Recipe boundaries | Both independent scenarios passed. Tinker → Quick Craft repaired the coil with exact ingredients and disabled the repair button with Scrap Metal 0/1. These post-opening inventory fixtures do not prove bench progression. | `20261223-223148-691798ca` |
| Room actions on legal routes | Nine route tests and eight discoverability tests passed. The route now checks the actual text and unlocked link before dispatching an interaction. Coverage includes the light and panel, both Loader orders, cutter options, side-quest actions, Fork, and launch console. | `route-links2.log` and XML in `next/` |
| Lost Shift reload | From the earned Side Shunt checkpoint, recovered the datapad, left for the junction, and read the pending lift call. Returned, saved and reloaded, restored the roll and reloaded again. The link retired, the board read “12 CLOCKED IN · LIFT NEVER SENT” and credits, XP, inventory and tracked quest stayed unchanged. | `productionWorld1RollLinksSurviveLeavingAndReloadWithoutPayingTwice` |
| Earlier follow-up | Legal main and completionist routes reached the crash site. Ten earned checkpoints matched. A large-text panel intercepted projector taps. The fix passed six focused checks at 135% after one cold setup timeout. | `candidate.md` distinguishes the preceding APKs from this wrapping build. |

The smoke and recovery pairs use flow tree `407bfaeb58` and runner `cdfd1d37de`. The opening skips the intro. Neither elapsed time measures player pacing. Later changes to the campaign and crafting scripts are outside those two suites.

## Host verification and diagnostics

- All 45 runtime tests passed. Android instrumentation compiled. The follow-up Android host run passed 1,123 tests including both earned routes, an older solo Warden victory and an earned launch checkpoint through save and reload. One external player-save test skipped. See `links-full.log` and `links-counts.txt`.
- The first desktop run missed the defeat overlay. After the sixth action the test now waits up to five seconds for the knockout animation to finish. It still requires a visible defeat screen, no automatic departure and an explicit Regroup click. The isolated retest passed in `defeat-test.log` and the next full run passed the defeat case. That run had 370 passes, one external-save skip and a World 4 failure at `World4NavigationPublicTest.kt:104`. The phantom terminal conversation matched but its quest task was absent at assertion time. It passed in isolation (`w4-isolated.log`). The later run with the expanded route suite had 369 passes, one external-save skip and two failures. The World 2 ring array and World 3 evidence checks read the session before seeing the expected progression flags. Both and the World 4 terminal passed together with Maestro idle (`isolated-late.log`). The ring array failure also recurred with Maestro idle. A scene can close before its completion actions update the session. The three tests now allow up to five seconds for the required progression state. No runtime or quest content changed in this retest. The full desktop rerun passed 371 tests and skipped one external-save case (`links-desktop-waits.log`). Combined latest host results were 1,539 passes, two external-save skips and zero failures (`links-final-counts.txt`).
- The balance validator now accepts the Warden’s explicit zero-power self recovery. Mutating damage, owner, target or tag in isolated fixtures failed validation. The progression check recognizes the existing audio triggers and rejects a missing cue.
- Strict audio no longer demands retired tracks. With the missing window milestone supplied only in a temporary fixture, the audio check passed, then rejected a deliberate binding of the separate Jed workshop track. No playable audio or story data was changed for these checks.
- The room checker now honors explicit visibility rules. Six false alarms cleared, including the retired door panel. Removing that hide condition in a fixture restored the warning. Review the other 27 variant warnings individually. A static warning alone cannot prove an action is inaccessible.
- The first recipe attempt looked for the bench after the quest had already removed it (`20261223-222556-738f5473`). The second assumed a fixed Quick Craft label and missed the available-build count (`20261223-222904-15f360c9`). Both test instructions were corrected before the paired run.

## Campaign diagnostics

The fresh campaign `20261223-223414-9aff10f2` stopped on the Loader briefing. The separate continuation `20261223-223839-5720a153` confirmed Prybar Pin, Arc Tether, the 25% bonus, victory, the repair bench and the live cutter test. It waited for a retired completion dialog while the cutter cinematic was still waiting for input. Both attempts failed as end-to-end tests.

A second fresh run `20261223-225628-22ffa54f` passed the full opening and Shift Clearance chapters. It followed the Loader tutorial, won the fight, repaired the coil, used the live cutter, cut bench power and skipped the cutter scene. After Jed's directions it verified the 80-credit, two-ration and one-medkit cards in order. Nova reached Hank and Zeke and received The Echo. The run stopped at Security Post when the “Zeke is ready” hint paused combat before Nova could act.

The continuation `20261223-231451-d12667ad` dismissed the hint and reached Nova’s abilities. It failed looking for an obsolete skill ID. In `20261223-231610-3cd92bed` the script used the current Use Hydraulic Kick button, won the fight, verified Heavy Lifting under Journal → Completed → The Mines, and returned to the lobby without another Boggs turn-in. This was a resumed diagnostic. It does not certify a continuous campaign.

In the first focused run (`20261223-233656-9dd8b21a`) the shop kept the new quest card queued after Scrapper’s introduction. Closing his shop exposed the card. The second run (`20261223-233939-773053e0`) completed the cache and turn-in, then confirmed the permanent Scavenger’s Stash entry.

That second run stopped at System Flush. With both Siren Skimmers alive, the vent patch was disabled. The isolated rerun `20261223-234946-f2d8808a` verified the disabled state, won the fight, patched the vent and verified completion after turn-in. On returning, the defeated enemies were absent (`returned-vents.png`).

In `20261224-000243-1a879791` Protocol Override and the cart vault passed. The combined run failed on the datapad scene and menu controls. The isolated pair `20261224-071617-8b9600df` then passed. The Lost Shift used the cinematic skip, verified the journal entry and restored the roll. The restore link disappeared and the board read “Twelve names glow”. The menu check exercised map zoom, centering, fit, the legend, Settings and Quick Save, then returned to the bunk. These are individual scenario results.

The structure validator checks quest titles, ability names, item names, rooms and literal action links against the current content. Isolated copies with one bad value in each category were rejected. This does not verify that a named button is on screen at the right time.

The complete focused suite on the wrapping build passed in 40m 25s (`20261224-071951-9239de12`, flow tree `e512adb0e3`). All five side quests, the cart vault, both crafting cases and the menu sweep ran from their own starting states. The repeat `20261224-080016-8869cb4c` stopped during System Flush. The emulator and test process were gone when checked and no completed report existed. Count the attempt as interrupted.

## December 24 follow-up

- **Refueling Bay during Red Alert.** From the earned post-Fork save, travel north to Launch Access, east to the gantry and south to Refueling Bay. The locker action was present but the active description had no target for it (`locker-first.xml`). Naming the emergency flight locker in that variant restored the link. A real route awarded two Medkits and a Pulse Grenade and persisted them through save and reload. Loose ground items are separate. The original wrapping APK still has this defect.
- **Drill and milestone effects.** Both production platforms supply a callback to apply milestone effects. The route and combat audit harnesses used the default empty callback. Both now apply the same skill, area and exit unlocks. The main and completionist routes require Hydraulic Kick immediately after speaking with Boggs, before Security Post. Regenerating all ten saves added the missing skill only to the Server Room save. This corrects the test setup. No live player save migration is needed.
- **Progression references.** Registered nine already-used World 1 flags without adding effects or toast cues. Removed four ignored dialogue tokens for Hydraulic Kick. The existing milestone grants the skill. The validator recognizes a merchant introduction in the bound shop when the merchant actually speaks there. A route test found Shopkeep’s greeting and enabled Trade option. Strict progression passed with 145 events, 156 dialogue lines and no warnings. An isolated fixture with a renamed speaker and a missing locker milestone failed both checks (`progression.msXM39/negative.log`).
- **Optional rewards.** Protocol Override paid one Circuit Board and 110 XP. Security Checkpoint B granted two Pulse Grenades and one Medkit once. Reusing the checkpoint after reload yielded no extra items. After the vault breach, the munitions cache gave one Impact Node, Scrap Metal and Power Cell each. Leaving, saving, reloading and returning kept the route open and the cache unavailable. See `progression-pass.xml`.
- **Lockdown recovery.** From the earned Red Alert checkpoint, engaged the sweep at Launch Access, attacked with Nova and wrote an in-combat autosave. The save contained the armed encounter and battle-entry health and inventory. Restoring it, retreating, then winning both the sweep and lift encounters cleared each room. After reload and a round trip neither fight returned. Resting at the lift intentionally repopulated the ordinary patrol to the south while leaving the lift cleared. See `sweep-pass.xml`. This controller test initiates combat by engagement. Android backgrounding, force-stop during battle and real-time auto-engagement are separate checks.

The December 24 follow-up passed the full runtime suite (45), Android host suite (1,128 plus one external-save skip), Android instrumentation compilation and desktop suite (371 plus one external-save skip). See `post-host.log`, `post-counts.txt` and `post-host/`. The targeted desktop rerun removed both World 1 room exclusions and checked 956 conditions including the active Red Alert locker (`desktop-locker.log`). All 23 Android instrumentation cases passed on the follow-up emulator build, including dialogue taps, World 1 campaign interactions and lockdown combat return (`post-instrumentation.log`). The lockdown UI test uses instant wins to check the transition. The host test exercises actual combat. The enlarged Android test tapped the inline locker and checked both quantities (`locker-device.log`, `locker-large.png`). That UI test opens the earned state directly in Refueling Bay. The controller test covers getting there.

### Ambush, lift and datapad investigation

On the Pixel-matched `3421c661` emulator, began at earned Red Alert, traveled north twice and let the Maintenance Access sweep initiate combat. Nova and Zeke won without assistance. Both enemies and the hostile indicator disappeared and the room stayed clear beyond the five-second aggression delay (`maintenance-access-cleared.png`, `maintenance-access-wait.png`). At the lift, won without resting. The Bulwark and Buoy disappeared and the north gate still required Jed (`cargo-lift-cleared.png`). Chose the callback to the bench rule, held the radio and reached Zeke’s reply (`lift-reply.png`). This was a manual emulator diagnostic with audio disabled. The campaign flow now expects the ambush, checks the two clears, selects a farewell and advances the radio replies. Those flow edits still need a fresh campaign.

The wrapping APK repeat `20261224-080921-88665e48` completed Stash, Flush, certification and Protocol Override. Android reported an input timeout during The Lost Shift. The restore link was visible behind the system dialog. The main-thread trace in `anr-dropbox.txt` showed XP changes synchronously rebuilding the crafting menu and normalizing tool names under the cinematic skip handler. Two emulators were active at the time. Retain the failure.

For follow-up build `4a01daaa`, the crafting observer combines inventory and session changes and yields before refreshing. Quantity checks read one catalog key at a time. Only a recipe requiring a tool checks tool names and aliases. The regression test loads the same earned Side Shunt save, attaches a crafting controller and checks the reward, XP, quest and restoration action. On emulator-5554 with a single emulator running, the synchronous skip callback took 1,574 / 1,820 / 1,482 ms on `3421c661` and 16 / 10 / 12 ms on `4a01daaa` (`bench-before-*.log` and `bench-after-*.log`). The callback measurement excludes subsequent frames and deferred work.

### Freeze-fix verification on `4a01daaa`

- Host totals were 45 runtime, 1,129 Android and 371 desktop passes, two external-save skips and zero failures (`bench-host.log`, `bench-counts.txt`). All 24 Android instrumentation checks passed (`bench-instrumentation.log`). Ten earned states matched. Strict art, audio and progression passed. Inline warnings are tracked separately.
- The Lost Shift and both crafting cases passed together (`20261224-085606-62ce8981`). There was a long host pause during The Lost Shift. Use this result to confirm the reward, journal, roll restoration and crafting controls only. Do not use its duration as pacing evidence or count the three cases as a named suite.
- Two consecutive recovery passes (`20261224-094009-8e53ba07`, `20261224-094226-54845b82`) verified the saved opening route after travel, load and cold restart.
- Smoke passed once (`20261224-094449-b0d7e92b`). The repeat (`20261224-095014-b85d42b5`) was interrupted when testing paused. It remains incomplete.

## Outstanding validation

The earlier combined validation run failed. The subsequent host test pass does not clear these separate checks. See `wrap-validators.log` and `counts-wrap-final.txt`. All 30 DataIntegrityTest cases passed in the Android host suite. The separate runAssetIntegrity task depends on the failing asset checks and did not run.

| Gate | Follow-up |
| --- | --- |
| World 1 room variants | After the locker repair there were 26 warnings in `inline-strict.log`. Review visibility and description selection before changing room text. The junction board is inserted by the runtime and covered by the route test. |
| Wider game | Review room presence, enemy sprite bounds and narrative prose findings by world. |
| Automation | The selector scan still flags 77 strings, all outside the 52 files used by the supported suites. The map label check combines the actual room title with the current-location suffix. Changing either in a fixture failed the check. The structural check passed for 136 flows with 314 references and 52 supported dependencies. Nine runner tests passed. |
| Android lint | Three restricted API errors around keyboard dispatch in MainActivity. |

## Open acceptance

Require two consecutive passes per named suite on a frozen build. Keep phone checks, human listening, touch feedback, route comprehension, next-day recall and the unprompted choice to continue separate from automation. See the [phone checklist](../playtest/WORLD1_ACCEPTANCE_CHECKLIST.md).
