# Starborn cinematic shot audit

## Cinematic art direction

Use grounded, painterly science-fiction illustration for new and revised Starborn cinematics. The new-game cold open is the reference. Its eleven beats use eight story panels and the title wordmark. After the stasis lock, the scene spends seven seconds across two shots with the score and room ambience fading out before the Beast strikes.

- Start with shipped room art for the scene's world. Match the architecture, materials and practical light sources. Sector 9 uses worn blue steel, amber work lights and small cyan instrument lights. Other locations should draw their palettes from their own rooms.
- Use the shipped portraits and sprites to match hair, clothing, silhouette and distinctive details. Render people with natural proportions, expressions and poses. Use framing, hands and props to show what a character is doing.
- Show one clear action per shot and carry room geography and prop design across cuts. Give machinery weight, seams and fittings. Keep Source light and motion tied to a visible object or story event.
- Keep the relevant action legible in the tall Android crop and the desktop frame. Leave room for captions and action controls. Text lives in the cinematic overlay.
- Use readable, named actions for player-paced beats. Reserve timed holds for visual events, including silence and reaction shots. Verify the result in motion with subtitles, effects and reduced-motion settings.

Look at the [Chime loading shot](../../../world_assets/src/main/assets/images/cinematics/intro_v3_03_chime_load.webp) for character staging and the [sealed pod close-up](../../../world_assets/src/main/assets/images/cinematics/intro_v3_07_stasis_stillness.webp) for lighting and material treatment. The in-game [Sector 9 observation room](../../../world_assets/src/main/assets/images/rooms/world_2/stasis_observation.webp) and [stasis chamber](../../../world_assets/src/main/assets/images/rooms/world_2/stasis_chamber.webp) are the source references for both.

## Campaign shot review

I reviewed the 12 other illustrated story scenes against their current art, timing, dialogue, and event handoffs. Counts are for distinct image files. A black frame and a new crop of existing art do not count as additional images. Durations are the authored totals before player advancement. This was a shot and source review. Timing and composition proposals still need playback on a phone.

| Scene | Images / beats | What to do |
| --- | --- | --- |
| **The Cargo Lift** | 1 / 3 | Add one shot across the growing gap: Jed at the lever, Nova on the moving car. Cut to black on the shutters and let Zeke’s voice bring the player forward. Keep its short duration. |
| **Planetary Impact** | 3 / 7 | Show the Shield filling the viewport, then Nova catching Zeke’s arm or guiding him toward the frame. The empty pod can establish the cabin. Give the impact a clear cause and play the storm over the dark transition. Keep the crash site for arrival. |
| **Airlane to the Spire** | 4 / 9 | Pick up the existing storyboard with three images: the ship rising over Sector 9, a crewed bridge, and a high-to-low view of the Spire approach. The current approach image is at street level and the bridge is empty. Use one bridge composition with room to frame the crew as they brace. Keep the rain and sewers arrival. |
| **Through the Curtain** | 3 / 5 | A single exterior of the Astra passing through the seam would make the maneuver legible. Show the outer Shield still above it. Reuse the crewed bridge and keep the Foundry landing room. |
| **At Titan Dock** | 1 / 3 | Use the dock as the wide, then cut to one tighter frame with Rylos’s dropped sidearm, the open hatch, and Gh0st lowering his blade. Let the spare choice register before anyone speaks again. |
| **Beyond the Shield** | 3 / 4 | Establish the stolen engine and arrays through action, then show the Ring changing hands. The final shot currently promises a transmission. The actual coup follows in portrait dialogue after arrival. Use that exchange in the cinematic with a single bridge or flight-display image showing the Foundry and Ring seals change, followed by Gh0st’s reaction. Give the dialogue one home and verify the arrival handoff. |
| **One Breath** | 1 / 5 | The same Anchor Chamber room image runs for all five beats, about 21 seconds. Use the room for geography, then show the Hunter-Killer arrested mid-lunge with coolant suspended, and finally show Gh0st facing Elara through the tank. Let the freeze register before his line. The reunion immediately before this is a separate three-line portrait conversation. Preserve its trigger and give the release of the Anchor its own image sequence. |
| **Across the Tear** | 2 / 6 | Keep the chamber as the wide. Add a close view of Elara’s fingers slipping past Gh0st’s, then let the cut to black and the fire establish that the crew has been separated. Frame the hands so they stay visible around the captions. |
| **Back at the Fire** | 1 / 4 | Hold the quiet. One optional crew tableau showing Zeke offering the glove and the four shadows would serve the scene. An additional series of angles would add little. |
| **The Silence Rises** | 2 / 3 | Show Vale breaking apart and the two anchors pulling his next form together in one dedicated image. Reuse the arena for the return to preparation. The existing arena and column art establish the space. |
| **The Final Note** | 2 / 17 | The circuit image holds for eight beats and the crossing image for nine, nearly 94 seconds total. Keep both wides, add one shot of Nova opening her hand as Zeke grounds the circuit, and add a shot of Gh0st catching Elara’s hand. Let Nova register the quiet after losing her Source connection before the rescue moves forward. Trim narration wherever the new shot communicates the same action. |
| **A Long Story** | 2 / 17 | The Colony and diner are already distinct, purposeful settings. Give the diner one close shot of Zeke steadying Nova’s saucer. Keep the rest of the exchange on the group, with the outside repair work as its own beat. |

## Production order

1. **One Breath and Across the Tear.** Commission two images for the freeze and its aftermath, then the slipping hands at the Tear. The hands motif can pay off when Gh0st catches Elara in the finale. Match the established crew, Hunter-Killer sprite, tank, fittings, and lighting. In Anchor Chamber, Elara remains physically tethered to the tank.
2. **Beyond the Shield.** Bring the existing coup exchange into the departure. World 3 shows Vale stretching delegated authority. This scene shows that he has taken command from Thorne. Verify the current arrival copy and any references before moving the exchange.
3. **The Final Note and A Long Story.** Add the circuit insert, Elara’s hand, and the saucer. Let the crew’s actions carry the payoff and keep the authored ending state and path to credits.
4. **Airlane to the Spire and the remaining scenes.** Produce the crewed bridge early in this batch so the flight scenes can share it. Prioritize new scenes for events that change a relationship or the player’s understanding. Use the playable Archive reveal as the setup for the coup and consider a short Project Phantom scene once the existing shots are in place.

Review each batch at natural speed and by tapping ahead, using tall Android framing. Check whether the action reads before the caption, whether portrait dialogue covers hands or faces, and whether the scene hands off to the correct room or quest on completion, skip, and reload.

[Current cinematic catalog](../../../app/src/main/assets/cinematics.json) · [Airlane storyboard](WORLD2_TO_WORLD3_STORYBOARD.md) · [Story review checkpoints](../../playtest/dialogue_quest_audit/04_STORY_REVIEW_CHECKPOINTS.md)
