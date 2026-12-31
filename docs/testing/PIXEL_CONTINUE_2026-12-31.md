# Pixel 8a startup and Continue · December 31, 2026

[Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Continue fix and emulator results](CONTINUE_RECOVERY_2026-12-30.md)

## Scope and safeguards

Jason approved a physical check after the loaded emulator took 15–46 seconds to display the game. Use a separate package to protect the phone’s local 327 and Playtest 324.

- Pixel 8a, Android API 37, 1080 × 2400 at 420 dpi, connected over USB. Test data comes from the temporary installation alone.
- Local signed release build 1.3.244 (328), suffix `.pixelcontinue328`, installed with replacement disabled. The generated release configuration differed only in application ID. Founder access and feedback were on and scenarios off. The local signing certificate matched the candidate.
- Verified the original candidate SHA-256 beginning `9e02a9ef`. The isolated bundle begins `4f6a834d`. All 94 base and 1,734 world asset entries matched byte for byte, including four previously noted macOS files. The manifests, compiled resources, one DEX file and baseline profile differed. Only the original candidate is under consideration for release.
- Timed cold process launches with Android’s `am start -W`. Its total time measures the first displayed frame. Timed screenshots separately from the host launch or input command. They show what was visible by each sample, with USB and capture overhead. These are observations on one phone.

## Results

| Cold launch | First frame | Observation |
| --- | ---: | --- |
| New install | 2.640 s | The first sampled frame was dark. The title faded in and offered New Game and Load Game. No phantom Continue. |
| First interruption | 2.260 s | The autosave card was fading in at the sample started 8.66 s after launch and clearly visible at the 11.09 s sample. Continue restored the lit bunk. |
| Skip the title | 2.238 s | A tap during the logo brought up the full card at the sample started 4.89 s after launch. Continue restored the lit bunk. |
| Skip and immediately Continue | 2.267 s | Skip input finished at 4.04 s and the single Continue input at 4.81 s. The sample started at 6.52 s showed the lit bunk. |
| Ordinary title, earlier tap | 2.264 s | A single Continue input completed at 10.56 s without skipping. The sample started at 12.29 s showed the lit bunk. |

Created a quicksave in the dark bunk and confirmed the success message. Switched on the light, verified the updated description and Pod Row exit, and force-stopped the test app. Repeated the interruption after each of the first three returns. **Four of four direct Continue attempts restored the light and the exit** without opening Load Game. Android recorded five distinct processes and five successful cold launches. The four intervening exits were deliberate force-stops. No launch timeout, crash or ANR appeared in the captured events.

The four returning launches reached their first frame in 2.238–2.267 seconds. The [title animation](../../app/src/main/java/com/example/starborn/feature/mainmenu/ui/MainMenuScreen.kt) starts fading in the controls after 5.85 seconds of title time and enables them at 35% of a 3.2-second fade. Skipping the animation made a successful Continue possible much earlier. This explains much of the visible wait. The test does not isolate the cost of recovery or establish the earliest possible tap.

## Cleanup and decision

Removed only the temporary package. The two existing packages had identical app IDs, versions, code paths, first-install and update times before and after. Neither existing copy was launched, updated, cleared or used as a source of saves. Their private save files were left alone. No device settings changed. Local timing logs, before and after inventories and screenshots are under `playtests/artifacts/pixel-continue-328/`.

**Recommend reviewing the original local 328 for closed Alpha with Jason.** The emulator timeout did not recur here. Keep the title timing and gameplay as they are for the private test. Watch whether new testers discover the skip and whether the wait feels excessive. The previous level 12 conflict test remains emulator evidence. A clean Play install and a Play-delivered 327 → 328 upgrade still need separate verification on an approved track with a compatible signing key. Protect the locally signed Pixel installation. No publishing or tester contact.
