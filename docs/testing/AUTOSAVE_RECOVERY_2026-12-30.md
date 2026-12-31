# Private beta · autosave recovery · December 30, 2026

[Living roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Original 328 failure and release context](PRIVATE_BETA_READINESS_2026-12-30.md)

## What failed

Restoring a backup at the title could look successful until the next launch. The game kept a second, private checkpoint for recovering an interrupted run. On startup a playable checkpoint could generate another autosave, replacing the imported one before the player chose a slot. The regression test on the original code read the World 2 wreck immediately after import and Nova’s Bunk on the **first restart**. The original release reproduction used real exported saves in both directions between the bunk and the World 6 diner.

## Scope and safeguards

- [The dialog](../../app/src/main/java/com/example/starborn/ui/components/SaveLoadDialog.kt) uses [the active campaign’s services](../../app/src/main/java/com/example/starborn/navigation/AppNavigation.kt) for import and export. The title, exploration and hub use the same path. An isolated playtest now backs up its own directory.
- [AppServices](../../app/src/main/java/com/example/starborn/di/AppServices.kt) subscribes before startup recovery. It serializes autosave imports with checkpoint writes, cancels a pending automatic write and ignores the pre-import snapshot. Import keeps the open game on screen. Selecting a different save or advancing the current session allows normal saves again. The 90-second interval and battle checkpoint rules are unchanged.
- [The archive reader](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/session/GameSessionPersistence.kt) validates the archive before writing. It writes included manual slots and quicksave first. Only an included autosave retires the previous live checkpoint, after the imported autosave is on disk. No change to protobuf fields, archive format, combat, progression, story, access or enemy values.
- [Continue](../../app/src/main/java/com/example/starborn/feature/mainmenu/ui/MainMenuScreen.kt) still picks the newest timestamp across all saves. When restoring an older autosave alongside a newer quicksave, choose the autosave explicitly in Load Game. Keeping the original timestamps preserves this ordering.

## Signed Android release · API 37 emulator

The test used a disposable, read-only instance. The Pixel’s installed profiles were untouched. Both versions used the local certificate. The 327 input was the archived release bundle. Temporary Gradle overrides kept the corrected candidate at **1.3.244 (328)** with Founder access and feedback enabled and scenarios off. No upload, store edits, invitations or feedback submission.

| Check | Result |
| --- | --- |
| 327 → 328 update | Started a new 327 game, switched on the light and made a quicksave. First installation time stayed 20:49:17 through the upgrade. Both slots exported with the bunk, Nova, two inventory entries and the opening quest. The original quicksave opened the lit bunk. |
| Clean 328 | New Game reached the dark bunk. Switched on the light, force-stopped and restarted. Continue returned to the lit room. Both clean and upgrade release crash buffers were empty. |
| Manual-only, invalid and cancelled | Four manual saves appeared. Both existing bunk saves remained. Malformed input was rejected and cancelling the diner import left the list unchanged. |
| Bunk → historical diner autosave only | Force-stopped on the restored list, cold-launched twice without selecting a slot and re-exported. All six payloads matched byte for byte. The December 30 quicksave stayed on Continue ahead of the December 17 autosave. Loading the autosave opened New World with all four heroes. The original payload retained 43 inventory entries, 153 milestones and 23 skills. |
| Diner → real 327 bunk export | Repeated the same two cold launches. Both imported payloads and all four untouched manual saves matched their inputs byte for byte. Continue showed the newer bunk autosave both times and opened the lit bunk. |
| Separate interruption check | After returning to the bunk, loaded the older World 6 manual slot, stopped the app in the diner and restarted. Continue, Load Game and the title after closing the list all showed the diner autosave. |

**Follow-up on Continue.** Once, after explicitly loading the older diner **autosave** and stopping the app in the diner, the first title card showed the bunk quicksave. Opening Load Game showed the diner autosave with a newly updated timestamp. The initial title read can precede the checkpoint write. This occurred after loading, outside the two pre-selection restart checks. The diner was still present. The manual-slot interruption check and a clean-install repeat with the older diner autosave both showed the correct room before and after opening Load Game. Do not assume that the initial card always tracks the latest disk update. Discuss a focused refresh check before publication. Preserve the newest-save rule.

**Build identity.** Corrected AAB 1,438,021,016 bytes, SHA-256 `2afaf591ea5d9cd4ffbacf4f0a8b83cc36911ad762d4aa7e6665bc4227fd6b5a`. APK set `12db7e3f1c190a1d64add8499cad17e9181bb014327f6cebf32cb1ee484614e6`. All five installed split hashes matched. Verified all 94 base and 1,730 world assets against source. Same four extra hidden macOS files as before. The earlier 328 beginning `ce67141a` is retained only to reproduce the failure.

## Automated checks

- **87/87 host tests** including the 84 readiness checks and three [archive tests](../../gameRuntime/src/test/kotlin/com/example/starborn/domain/session/SaveBackupArchiveTest.kt). The 15 campaign checks include both routes to credits, legacy saves and interruptions.
- **6/6 Android checks** on the emulator. Both [new tests](../../app/src/androidTest/java/com/example/starborn/AutosaveRecoveryInstrumentedTest.kt) passed twice. They cover two restarts, loading the autosave through the menu model, party, inventory, quests, unlocks, pending writes, subsequent automatic saves and recovery of newer live progress. All four [launch and wreck checks](../../app/src/androidTest/java/com/example/starborn/WorldOneCampaignInstrumentedTest.kt) passed, including retry, demo unlock and full access.
- An intermediate instrumentation startup timed out during compilation before any test ran. On the final source the pending-write test initially timed out waiting for a stream emission. The file already contained the expected room. The test now polls persisted state and uses the actual workshop yard ID. No release code changed for the reruns.
- Local evidence under `playtests/artifacts/autosave-recovery-328/` includes the corrected bundle, signed splits, `red-test.log`, `final-test.log`, `confirmation.log`, `wreck.log`, `ui-verified.txt`, both re-exports and screenshots. Compare `diner-recovered` and `diner-recovered-list` with `repeat-title`, `repeat-slots` and `repeat-after`.

## Limits and release decision

The fix protects confirmed imports. Writes to several files still happen in sequence. A process death or storage failure **during** a multi-slot write can leave a partial import. Keep the original external file and retry from it. This change cannot reconstruct an autosave already overwritten on an earlier build. There is no confirmed reproduction on the Play-served 327 build.

Keep the existing closed Alpha group unchanged pending Jason’s decision. Recheck the available version code and package before any approved upload. Test a Play-to-Play update and a fresh Play install, full access, backup, Continue after restart and feedback delivery before expanding. The local Pixel 8a installation and Play use different signatures. Keep the local profile and its backups intact.
