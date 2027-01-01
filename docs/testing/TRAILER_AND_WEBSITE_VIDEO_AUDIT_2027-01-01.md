# Hold the Stars · Trailer and website video review

January 1, 2027 · Android 1.3.247 (331) · Review only

**Recommendation.** Keep the private beta running. Before promoting the public beta, replace the combat shots that teach players the old rules. Start by reviewing three short, unedited Android captures with Jason. Keep the story scenes, exploration, music timing and existing art. No footage, audio, captions, posters, downloads or Play settings changed during this review.

[Four examples side by side](../../playtests/artifacts/video-audit-2027-01-01/review.jpg) · [Play frames](../../playtests/artifacts/video-audit-2027-01-01/Play.jpg) · [Website frames](../../playtests/artifacts/video-audit-2027-01-01/trailer.jpg)

## What changed in the game

[Smoke Bomb](SMOKE_GUARD_LIVE_2026-12-30.md) upgrades Guard permanently. [Arc Tether and Hydraulic Kick](MOMENTUM_IMPLEMENTATION_2026-12-31.md) each require 1 Momentum. Cryo Vent requires 1, Blast Wave and System Crash require 2. Shatter Blow is still available at zero. Either crew member can set up the other. A skill can trigger a Crew Combo, but only an eligible damaging Basic Attack follow-up can earn the extra Momentum, once per action and subject to the cap. See [SkillEconomy](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/SkillEconomy.kt) and [TalentEffects](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/TalentEffects.kt).

## Google Play · 30 seconds, portrait

The listing and press notes point to [the same YouTube video](https://www.youtube.com/watch?v=ChGNJOl9HtQ). The local review index in `output/Hold-the-Stars-Review-v4/Start.html` associates that URL with the Warden cut. Its file matches `output/Hold-the-Stars-Play-Score/Hold-the-Stars-Play-Warden.mp4` by SHA-256. Public title, date and duration are consistent. **Timecodes refer to that master.** The YouTube encode was not independently compared frame by frame. Confirm the opening on the public player before replacing it. The separate December 29 `Play-Preview.mp4` is an alternate cut with some older gameplay too.

| Seconds | Finding and recommendation |
| --- | --- |
| 0–4.23 | Highest priority. The Warden opener has the right pair, Nova and Zeke, but shows selectable Smoke Bomb and Arc Tether enabled and cast at 0/3. Open on the current lock-on, response and visible outcome. |
| 4.23–13.47 | Keep the crash site, Zeke, Mist Pools and Spire map. Older navigation styling is secondary. |
| 13.47–17.67 | Canopy shows the old zero-Momentum skill list and Opening feedback. Replace with a visible Crew Combo payoff. |
| 17.67–19.37 | Administrator shows the older portrait grid and combat interface. Use a brief new shot or spend this time on the preceding payoff. |
| 19.37–24.80 | Titan has older part bars and shows System Crash at 0/3 around 21.8. Show the connection between a warning, a targeted hit and its result. |
| 24.80–30 | Keep the launch and undated Android title. |

## [Website](https://junewiregames.com/) · 44.8-second landscape trailer

- **1.60–4.07.** The Warden faces Nova, Zeke, Orion and Gh0st at 2.4. A later run may explain it, but it gives the wrong impression of the first meeting. Reuse the two-person Warden shot. Keep the illustration that follows.
- **9.70–14.73.** The Canopy sequence spends most of its time in selection. The impact arrives around 14.5, just before the cut. Give the result time to register.
- **18.67–20.83.** Keep Mist Pools. **20.83–25.90.** Titan selection lingers on Anchor Cannon while the warning refers to Shield Projector. This can be legal play, but the cause and effect are hard to follow. Show a deliberate response and its outcome. Check the beast-cry caption against the sound when editing.
- Keep Zeke’s radio call, “Look for my light,” the pod escape, signal, Orion’s stasis, the Astra lift and the crew. The 39.6–44.8 end card fits the planned February beta and May release window. Revisit if dates change.
- **Phone readability.** At a 390 px viewport the player measured about 359 × 202 px. Portrait gameplay occupies roughly 100 px of width inside the blurred sides. Establish the full screen briefly, then frame the critical warning, target and impact more tightly. Review at actual phone size with sound off.

## Website feature clips

| Clip | Decision |
| --- | --- |
| `warden.mp4` · Combat · 15.5 s | Replace first. Its poster shows the four-person Warden, but the video shows Canopy and Titan. The page describes Zeke setting up Nova. The clip opens with Nova spending zero on Arc Tether, interrupting a heal by 2.17 s, followed by Zeke’s combo around 6.9. Both orders are legal. Match the page, poster and clip to one example. The interruption caption starts at 3.6, after the event. From 7.46 the Titan sequence selects Anchor Cannon during Shield Pulse, with Gh0st’s hit around 13.5. Reuse the clearer Titan response. |
| `common.mp4` · 11.8 s | Keep the scene. At 11.75 Nova’s line ends on “Eat first. The bridge ca”. Let it finish and hold briefly, or end on Orion’s complete line. |
| `master.mp4` · 14.8 s | At 5.96 the menu advertises 1.3.240 (324). Around 7–9 it jumps between a level-one save and endgame progression. The last Loader fight barely starts. Enter nearer the New Game+ choice and demonstrate what carries over, avoiding version numbers and unrelated saves. |
| `journey.mp4` · 14.4 s | Keep. Stream Bank, Tideglass Beach, Mist Pools, Crystalline Flats and Resonant Falls read clearly. |
| `training.mp4` · 8.6 s | Keep. Grounded Wire (+20% Stability) and Quiet Steps (+3 Speed) read correctly. The 42 to 41 AP counter slightly weakens the “first point” framing. Low priority. |

The trailer and Combat have English caption files. Retime both after any cuts. The other four features rely on screen text. Review meaningful audio for text equivalents before the next export.

## Creator downloads · 11 files

| Pack | Findings |
| --- | --- |
| Mines | `W1-Warden` and `Warden-SFX` share the same video stream. At 6.6 s Smoke Bomb is selectable, at 8.8 Arc Tether is free, and the older Brace presentation appears around 15–19. One capture covers both. `W1-Checkpoint` uses the old attack selector. Keep `Trade-Row`. |
| Sector-9 | Prioritize `W2-Beast`. Inspect around 11.6 s implies any damaging follow-up earns +1 Momentum. `W2-Canopy` shows the old menu around 9–13. `Mist-Pools-Glider` shows the older Cryo Vent and status presentation. Keep `Sector-9-Exploration` despite older navigation styling. |
| Spire | `W3-Administrator` and `W3-Mech` linger on old cards and zero-Momentum menus with little time for the outcome. Headshot is legal at zero, Venom Edge requires one. Refresh after the main trailers. |
| Cinema | Keep `Cinematics`. No dated combat interface. |

Only `Warden-SFX` has audio in the packs. It measures +2.6 dBTP near 1.89 s, a distortion risk. Check by ear and leave headroom on re-export. The Play and website sources measured between −2.8 and −1.7 dBTP. No general remix indicated by peaks alone. Correct the pack notes when repacking. Trade Row is 9 s at 680 × 1386, not the listed 12 s. Both Spire clips are 1080 × 2200. The blanket 648 × 1320 description misses these exceptions.

## Proposed next pass · awaiting Jason’s decision

1. Capture three unedited 331 examples on Android. Show Nova and Zeke facing the Warden with a clear stopped or weakened burst. At Canopy show Nova banking Momentum with a Basic Attack, Zeke using Shatter Blow, then Nova paying for Arc Tether and triggering Crew Combo. At Titan show a warning, response to the relevant part and result.
2. Compare the takes with the original frames at phone size. Check that the cost, impact and outcome read without sound. Review with Jason before editing.
3. If approved, reuse the takes across Play, the website trailer and Combat. Then address the common-room cut, New Game+ and creator packs. Verify captions, posters, audio, downloads and mobile playback before any publication.

## Coverage and limits

Reviewed the Play master, six website videos and eleven creator exports from local sources. Checked decoding, sampled frames, inspected key transitions and endings, and measured audio peaks. Compared local posters and captions. Local Chrome playback and seeking passed for all six embeds at 390 and 1440 px. Live checks confirmed successful responses, expected lengths and byte-range support for the six videos and four ZIPs. Both live caption files matched. These checks do not establish live playback on every device or audible mix quality. No listening pass performed.

Local evidence is under `playtests/artifacts/video-audit-2027-01-01/`, including `inventory`, `live.txt`, `playback-file.log`, `audio.txt` and the frame sheets. The inventory also includes the alternate Play preview and an unused Mist Pools file, excluded from the 18 reviewed distribution files.
