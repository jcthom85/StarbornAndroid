# January 1 private beta readiness · December 30, 2026

**Historical check.** The [December 31 release record](CLOSED_ALPHA_328_2026-12-31.md) tracks the corrected candidate.

**Hold the 328 update for a focused save fix.** The release app can confirm a successful import and overwrite the restored autosave when reopened. The external backup remained usable. The in-place upgrade worked. Keep gameplay at [4s](TUNE_WORLD_CREW_2026-12-30.md) and retain the [5a comparison](ALLY_OPENING_2026-12-30.md). No gameplay, store settings, tester lists or existing device profiles changed. No upload, invitations or live feedback submission.

[Living roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Play Console](https://play.google.com/console/) → Hold the Stars → Closed testing → Alpha → Testers

## What testers can get

- On December 30 the Play Console showed **1.3.243 (327) — Jan Private Beta** active on closed Alpha, available to selected testers since December 29 at 5:22 PM as displayed. The selected Beta list has ten accounts. Eligibility alone says nothing about installs. This is an update decision. The Developer API also returned generated packages for 326 and 327. Its lookup for 328 returned no bundle at the time of the check.
- **1.3.244 (328)** is the local candidate for the revised combat. The repository still defaults to 327 and the [Gradle publisher](../../app/build.gradle.kts) defaults to internal. The [upload script](../../scripts/play_upload_check.py) and [listing script](../../scripts/play_store_listing.py) both point at the legacy package. Avoid those defaults. Select the exact app ID and closed Alpha track explicitly for any approved deployment.
- The active package is `com.junewiregames.holdthestars`. The Pixel’s existing 327 package has the local upload certificate, SHA-256 starting `0757ce5c`. Google's generated 327 uses `d5cff27b`. Treat sideload-to-Play as a separate migration. Preserve the old app and export a verified backup before considering any switch. Do not instruct players to uninstall or clear storage. The separate Playtest and legacy package names do not share app storage.
- The [web opt-in](https://play.google.com/apps/testing/com.junewiregames.holdthestars) and [Android listing](https://play.google.com/store/apps/details?id=com.junewiregames.holdthestars) are the links shown by the console. The in-game and console [feedback URL](https://starborn-beta-feedback.jasonthomas-dev.chatgpt.site/) matched. HTTP 200 returned the Hold the Stars feedback form. Delivery, tester sign-in and a Play-served 328 install remain unverified. Earlier invitation drafts use Starborn and placeholders.

## Release blocker · imported autosave replaced on cold launch

**Precondition.** An existing playable session and an archive from a different point in the game. No combat or active cinematic. In Load Game, choose Import Backup and confirm. Check the restored location. Terminate the app while still on the list, without loading a slot. Relaunch and inspect Continue and Load Game.

| Prior session | Import shown as successful | After force-stop and cold start |
|---|---|---|
| Level 12, New World diner | Real export from the local 327 test session, Level 1 Nova’s Bunk autosave and quicksave | Autosave reverted to diner. Quicksave stayed at the bunk and loaded successfully. |
| Level 1, Nova’s Bunk | Autosave-only test archive using the historical Source 198 diner payload | Autosave reverted to bunk. A fresh export confirmed the wrong room in the stored autosave. |
| Same bunk session, same diner archive | Immediately load the restored autosave before closing | Diner opened and remained on Continue after cold launch. |

The second export also showed the quicksave and four imported manual slots were byte-identical to their inputs. The original external archive still worked. This is a confirmed loss of the restored **in-app autosave** on this path. The first row used a backup exported through the app on a test device. No private tester profile was accessed. The same defect has not been established on the distributed 327 build.

**Likely mechanism.** [SaveLoadDialog](../../app/src/main/java/com/example/starborn/ui/components/SaveLoadDialog.kt#L141) imports the file and refreshes the list. [GameSessionPersistence](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/session/GameSessionPersistence.kt#L207) writes the imported slots separately from the persisted live session. [AppServices](../../app/src/main/java/com/example/starborn/di/AppServices.kt#L287) restores that session at startup and can schedule another automatic save. A playable but stale session passes the existing blank-state guard. Confirm the exact write in a regression test before choosing a fix.

**Proposed next pass, awaiting Jason.** Reproduce with two distinct rooms, preserve the imported save through two cold starts without forcing the player into it, then verify Continue loads the expected party, room, inventory, quest and unlock state. Cover autosave-only, mixed archives, manual-only, cancel, invalid input, pending write and the existing launch-to-wreck recovery tests. Verify a genuine subsequent action can still autosave and the live session cannot silently replace the imported one before selection. Repeat clean install, 327 upgrade, import and Play-delivery checks on the corrected build. Keep combat, progression, story and pricing unchanged.

## Candidate and checks

Local working tree on `codex/option-b-economy` over `0b439219873185eb1103a7f888e1a1e17c02ac74` with the pre-existing changes. Built with temporary Gradle version overrides. Preserve the exact artifact and version inputs. The normal build succeeded after disk space was freed. The final signed AAB matched the earlier bundle hash and the standard APK set matched the set tested on the emulator. Gradle reused up-to-date tasks.

```sh
./gradlew :app:bundleRelease :app:makeApkFromBundleForRelease \
  -Pstarborn.versionName=1.3.244 -Pstarborn.versionCode=328 \
  -PgrantBetaFounderUnlock=true -PenableFeedback=true -PenablePlaytestScenarios=false
```

- Signed bundle 1,438,017,276 bytes. SHA-256 `ce67141a4471b4b899fcad59bebbde1187570a1510a2057f9982848ca2c90ad0`. APK set SHA-256 `203c2c2c32e07bc1ad24711f271c450fd78b4050bfc67d08f8daf4835b86508d`. Local signing certificate matched local 327. The Java verifier reported a verified JAR with self-signed, timestamp and streaming manifest warnings. Google Play acceptance of 328 is pending.
- Release, debug off, Playtest and scenario browser off, feedback and Founder full access on. Store purchase flag remains at its existing true default. An imported World 6 diner slot opened directly with all four heroes and without a paywall. The earlier 327 build and the clean 328 build both reached New Game and Nova’s lit bunk. No billing transaction or cross-device entitlement recovery was exercised. Revisit the Founder flag before February.
- Verified bytes of 94 base and 1,730 world assets against source. Four extra macOS `.DS_Store` files are packaged in the install-time pack. Exclude them during packaging cleanup. No missing source assets. Tested the base, arm64, English, xxhdpi and world pack splits on a read-only API 37 emulator. All five installed hashes matched. Same installation timestamp across the 327 → 328 update. Quicksave loaded the lit bunk. Both release crash buffers were empty.
- **84/84 selected host tests passed.** Includes 15 campaign checks with the production controller, workshop routes, Warden and launch reload, both ledger outcomes, later alternate choices, main and completionist credits, older Source saves, access policy, migration, save persistence and catalogue checks. The end-to-end campaign results are automated. Neither device played the whole campaign by hand.
- **Pixel 8a**, API 37, 1080 × 2400, 420 dpi, font scale 1.0. Used isolated 1.3.244-playtest (328), suffix `.privatecheck328`. Initial group 17/18 passed including the Loader, launch, full-access and demo recovery checks. The large-text projector test timed out waiting for its label, then passed twice in isolation at 135%. Additional checks 2/3 passed. Both earned Nova kits loaded. The [first AP assertion](../../app/src/androidTest/java/com/example/starborn/NovaTutorialInstrumentedTest.kt#L182) still expected the longer guide text. The [4t diagnostic](NOVA_KIT_2026-12-30.md) had completed purchase, refund and reload with the displayed wording. Both temporary packages were removed. Local 327 and Playtest 324 remained installed. No new physical-device listening, performance or blind-player assessment.
- **Carry forward.** The earlier Saboteur use assertion, AP sheet omissions, clipped targeting text, two isolated [Silence timeouts](ALLY_OPENING_2026-12-30.md) and human recognition checks remain open. No new evidence of a mandatory combat progression block. Keep tuning separate from the save fix. The directed story playthrough remains paused at Hank.

## Proposed release sequence

1. Keep the existing group unchanged. Discuss the autosave issue and retest a corrected local candidate before publishing an update. Confirm version availability again before upload.
2. After separate approval, verify the signed package in closed Alpha. Check a real Play-to-Play update and a clean Play install with eligible accounts, the version on the title screen, Founder access, Continue and a cold restart. Record the result before further invitations. Back up any real save before testing.
3. If a blocker surfaces, pause further invitations and rollout where available. Preserve evidence and the last known good source and build. Correct forward with a higher unused version code and retest migration. Never rely on an in-place downgrade or clearing player storage.

**Suggested tester note for review only.** “Please check the version at the bottom of the Hold the Stars title screen. If you already have progress, keep your existing install and use Load Game → Export Backup before updating. Keep that file. If a save appears wrong, stop and tell us before starting over. Use Send Feedback to include the build, phone, room, last action and what happened. After playing, tell us about a combat choice you made and what you expected to happen.”

Local evidence in `playtests/artifacts/private-readiness-327/` includes the archived candidate, prior local bundle, split hashes, reports, build commands, Pixel results, backup archives and emulator captures. Compare `frames/replace-old.png` with `frames/after-replace-list.png`, then `frames/reverse-pre.png` with `frames/reverse-list.png`. The immediate-load control is in `frames/control-room.png` and `frames/control-after.png`.
