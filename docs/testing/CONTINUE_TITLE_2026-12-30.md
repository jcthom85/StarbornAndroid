# Continue after interrupted play · December 30, 2026

**Hold local 328 for discussion.** Continue can offer an older save even after recovery has written newer progress. In an isolated Android test, tapping the stale card loaded the older room. The next launch made it the autosave. No changes to production, gameplay, distribution or the Pixel’s saves.

[Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Autosave recovery](AUTOSAVE_RECOVERY_2026-12-30.md)

## Evidence

- **Signed local 1.3.244 (328).** Used the five matching release splits from the corrected bundle beginning `2afaf591` on a disposable API 37 emulator. Imported the six-slot export from the previous pass. Loaded the December 17 level 12 New World autosave alongside a newer December 30 level 1 bunk quicksave, stopped in the diner and relaunched. Continue showed the diner on both readings and opened it directly. The prior release pass caught a stale title but opened Load Game before tapping. The wrong-room tap has not been established on signed 328 or the distributed 327.
- **Isolated Playtest, built from the same working source with the default 1.3.243-playtest label.** With the app stopped, populated the test directory with the same six exported payloads. Copied the diner autosave into the separate live checkpoint to model interrupted play. Read the files independently without opening Load Game. This controls the startup inputs. It does not measure how frequently real players will encounter this.
- **Direct tap.** At 21:15:04.757 the recovered diner autosave was newer than the 20:50:54.374 bunk quicksave and all four manual saves. The settled title still offered the bunk. The diner file matched byte for byte immediately before the tap. Continue opened the bunk and the live file moved there. The diner remained in autosave immediately after the tap. After force-stop and relaunch the autosave was the bunk at 21:15:48.650. A separate diner manual save and external archive existed in this test. A player might have neither.
- **Repeat with the same inputs.** The title already showed the diner before opening Load Game. The list and refreshed card agreed. Continue opened the diner and the live checkpoint confirmed all four heroes. This confirms the mismatch is intermittent. It does not prove that opening Load Game always corrects a stale card.

Local evidence in `playtests/artifacts/continue-title-328/` includes the signed run (`one-continue.png`), stale card (`settled1.png`), resulting room (`clicked1.png`), next launch (`next1.png`), comparison (`opened2.png`, `clicked2.png`) and decoded save inputs and outputs.

## Why it matters

[Startup recovery](../../app/src/main/java/com/example/starborn/di/AppServices.kt#L289) and [the menu’s first slot read](../../app/src/main/java/com/example/starborn/feature/mainmenu/MainMenuViewModel.kt#L51) can finish in either order. [Opening Load Game](../../app/src/main/java/com/example/starborn/feature/mainmenu/ui/MainMenuScreen.kt#L340) requests another read. [Continue](../../app/src/main/java/com/example/starborn/feature/mainmenu/ui/MainMenuScreen.kt#L558) picks the newest timestamp in its cached list and passes that slot number to the loader. A late recovery write can leave the card out of date. This is distinct from the earlier import overwrite before the player selected any save.

## Proposed next pass, pending Jason

Keep the existing newest-save rule, including ties and intentionally newer quick or manual saves. Coordinate the initial title read with recovery, then recheck the displayed slot and timestamp on tap. If the choice has changed, show the updated card and wait for the player to confirm it. Do not silently load a different slot. Keep Load Game available if recovery fails.

Test both read/write orders, a delayed or failed write, a genuinely newer quicksave and manual save, no saves, and a direct tap before opening Load Game. Verify the room and persisted files again after interruption. Repeat the prior two-restart imports, upgrade, clean install and wreck tests before reviewing a replacement candidate. No publishing approval.
