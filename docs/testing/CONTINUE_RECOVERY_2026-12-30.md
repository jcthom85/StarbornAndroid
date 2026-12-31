# Continue and startup recovery · December 30, 2026

[Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Original Continue check](CONTINUE_TITLE_2026-12-30.md) · [Earlier import fix](AUTOSAVE_RECOVERY_2026-12-30.md)

## Why this mattered

The first title read could finish before the recovered autosave. In the isolated reproduction, the disk already held the level 12 diner, but Continue offered and opened a level 1 bunk quicksave. Restarting then made the bunk the autosave. The prior signed release showed a stale card once. The wrong-room tap was confirmed only in the isolated test.

## What changed

- [AppServices](../../app/src/main/java/com/example/starborn/di/AppServices.kt) completes startup recovery, including the initial automatic write for a playable live session, before reporting the result to the menu. Blank sessions still leave restored slots alone. A successful write records the existing throttle fingerprint.
- [MainMenuViewModel](../../app/src/main/java/com/example/starborn/feature/mainmenu/MainMenuViewModel.kt) serializes slot reads. Continue uses the newest saved timestamp, preserving the existing tie order of quicksave, autosave and then numbered slots. A failed recovery or incomplete read withholds Continue while readable slots remain available through Load Game.
- [The title](../../app/src/main/java/com/example/starborn/feature/mainmenu/ui/MainMenuScreen.kt) retains the save the player saw. Before entering the world it checks the latest list again. A changed choice refreshes the card and requires a new tap. An unchanged choice restores the verified snapshot directly. Explicit Load Game choices stay independent of Continue.
- No changes to gameplay values, story, archive format, save schema or the automatic save interval. This does not repair a previously overwritten save. Preserve external backups.

## Verification

### Signed local Android candidate

1.3.244 (328), built with the [same temporary Gradle overrides](PRIVATE_BETA_READINESS_2026-12-30.md) as the two earlier candidates. The new AAB is 1,438,022,110 bytes. Its SHA-256 is `9e02a9ef0bd75b06b0ab2c0ab301c28a86aec0bdf52735fba70adc1aa4fd2644`. The APK set is `e14d3e34a0278cfdd4a2a6254cc1b1cab95182bd309b54e7c281f02f80ab8636`. Keep the two superseded 328 artifacts beginning `ce67141a` and `2afaf591` for comparison only. All 94 base and 1,730 world assets matched source. The four previously noted macOS files remain.

- **In-place upgrade.** Installed the archived local 327 on a disposable Android 37 emulator, started a new game, lit the bunk and made a quicksave. Upgraded with the matching local certificate. The install time stayed 21:23:15. The export retained both saves, the opening quest and inventory. The 327 quicksave opened the lit room.
- **Before selecting a save.** Imported the older diner autosave and four numbered slots, leaving the newer bunk quicksave intact. Stopped the app on the restore screen and launched twice. Continue correctly offered the bunk quicksave each time. A new export matched the expected six payloads byte for byte.
- **After selecting a save.** Explicitly loaded the diner and stopped there. The next title offered the recovered diner autosave. Tapping Continue without opening Load Game returned to the diner.
- **Reverse restore.** A second interruption still showed the diner. Imported the earlier 327 bunk autosave and quicksave. After two new process starts, the exported autosave, quicksave and all four untouched numbered saves matched the expected bytes. The first screenshot caught the title animation. The second showed the bunk autosave. Continue opened the lit room.
- **Clean install.** Reinstalled the five matching signed splits on the disposable emulator. The empty title showed New Game and Load Game. Started a new game, lit the bunk and force-stopped. Continue reopened the lit room. The upgrade and fresh-install crash buffers were empty.

**Startup timing remains open.** Several Android launch commands timed out on the heavily loaded host. Activity logs confirmed separate processes and first frames, with the upgraded build taking about 15–46 seconds across runs. The first upgrade check used 1080 × 2400 at 420 dpi. Subsequent emulator checks used 540 × 1200 at 210 dpi to reduce rendering load. The first upgrade export was read while still empty. Waiting for the write to finish yielded the valid two-slot archive. These checks establish save behavior. Verify startup responsiveness on a physical phone before treating it as cleared.

### Automated checks

- **88 selected app host tests passed** across the initial run and a targeted menu rerun. The 15 campaign checks include main and completionist routes, earlier saves and interruption recovery. Three shared archive checks were up to date and reused from the prior run on unchanged archive code.
- All four new [menu tests](../../app/src/test/java/com/example/starborn/feature/mainmenu/MainMenuSaveSlotsTest.kt) passed on the first run. They cover waiting for delayed recovery, a simulated unsuccessful recovery with manual access, changed selection, second tap, empty saves, ties and same-slot changes. The original slot-list test initially received null from an unstubbed mock. Set its recovery result to success and reran all five menu tests successfully. No release code changed for that rerun.
- **8/8 Android instrumentation checks passed** on the disposable emulator. Four [save tests](../../app/src/androidTest/java/com/example/starborn/AutosaveRecoveryInstrumentedTest.kt) cover a changed choice requiring a second tap, two direct Continue starts, an import across two title starts and a pending write followed by ordinary play and interruption. Four [launch checks](../../app/src/androidTest/java/com/example/starborn/WorldOneCampaignInstrumentedTest.kt) cover the autosave-only wreck, retry before unlock, full campaign recovery and preserving progress through the demo unlock without a repeated launch.

### Original startup inputs

Retested the original failure scenario twice in the isolated Playtest package using the same starting files. In both runs recovery made the level 12 New World diner autosave newer than the level 1 bunk quicksave. The title showed the diner, a direct Continue tap opened it, and a force-stop and restart left the diner on the card. The quicksave remained identical to the input at the first title in each run.

The recovered autosave, live session after the tap, autosave after the tap and next launch’s autosave all retained the room, level, four party members, XP, credits and every original milestone. The screenshots and decoded save comparisons are under `playtests/artifacts/continue-recovery-328/`. These two runs cover the previously observed failure sequence. They cannot rule out every possible startup race.

## Release decision

Hold signed 328 locally for Jason’s review. Recommend a short, isolated Pixel 8a cold-start and Continue check before an upload decision, preserving both installed copies and their saves. A Play-delivered upgrade remains unverified. No upload, tester contact or gameplay changes.
