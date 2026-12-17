# Hold the Stars · From 8 to 9.5

**A production plan for the Android game, based on 1.3.196**

Contains full story spoilers. The examples below are proposed edits. All targets are playtest hypotheses. A review score is a judgment, never a guaranteed result.

## The game I would aim for

A mine mechanic learns to hear the difference between a working machine and a failing one. By the end, she can hear the difference between a person and a perfect reconstruction. Give the player the chance to learn that skill alongside her.

The strongest reason to recommend the game should be easy to describe after a week. “I noticed a tiny thing about someone, and hours later it changed what I could do for them.” The metal bird already proves the idea. Make that experience available to someone playing straight through, while keeping the best discoveries optional.

Three questions should guide the edit.

1. **What can I notice?** Let the world show a fact before the journal interprets it.
2. **What can I do with it?** Give me a chance to act on that knowledge, including in combat.
3. **Who remembers?** Let another person, a changed room or a familiar sound answer later.

Spend the next few builds proving that pattern in the opening, the Spire and the Source. Defer new regions, currencies, party members, romance systems, collectible sets and alternate final bosses. Preserve the portrait format, illustrated prose, six worlds, real-time combat with command selection, current core cast and diner ending.

## 1. First playable revision · Nova's bunk to the cutter surge

**Ship this internally before rewriting the rest of the campaign.** Compare it with 1.3.196 using different first-time players. Keep the existing quest and event IDs for saves. The thirteen tasks in Wake Up Call are useful for the engine. The player needs a smaller set of immediate intentions.

| Beat | Change on screen | What the player should understand |
|---|---|---|
| Prologue | Keep both gestures. Use the same handle silhouette when Orion is released. Let the signal finish sounding before the next caption. | I sent something out and sealed someone in. |
| Bunk | Keep the light switch as the first required action and the netting and bird optional. After the panel opens, leave the forged ticket visible in the room. Condense the explanatory popup to the one fact the art cannot tell us. | Management closed the fault while the wire was still live. |
| Pod Row and Lift Shaft | Give the west exit at the shaft a visible identifying detail from Jed's room, such as a lamp hanging on the jamb. Pin east and west controls to a stable vertical band and support the existing swipes. | I found Jed by reading the place. |
| Jed's bunk | Keep the breakfast choices. Replace three sequential item cards with one inspectable strip listing the coil, scrap and ration. Let Jed finish speaking. | He is giving up something of his own to look after me. |
| Scrap Yard | Let the diagnostic strip animate the cracked relay once. If skipped, keep the fight winnable and expose the clue through Inspect. Keep the first Prybar Pin and Arc Tether combination. | I can use a thing I noticed. Jed and Nova work well together. |
| Workshop | Open the repair directly from the bench with its parts selected. Keep manual assembly and Quick Craft. If already repaired in the field, recognize it and proceed without charging twice. | I fixed my tool. I know what Cryo Vent does. |
| Governor | Put the 12% shortfall and its cost on the rig. Give the factory test a small independent benefit, such as revealing the cutoff location during the safe sweep. Respect the direct bypass path. | The dangerous choice makes sense because of the quota. |
| Surge | Wait for the under-load signal before naming the cutoff in guidance. Show the physical breaker responding. Keep the action link as an equal input. Follow the reaction with a quiet beat before XP, AP and tutorials. | I remembered what Jed taught me and acted. Something underground answered. |

**Sample journal progression** in place of revealing the entire stage at once

- “Get the bunk door open.”
- “Find Jed before first cage.”
- “Get the cutter running at Jed’s bench.”
- “Test the cutter under load.”
- When the rig is under load, “Cut the power.”

Offer **Hint** beside the active objective. The first press gives a location or clue. A second explicit press gives exact directions or the solution. Keep optional leads visible, allow full directions as a persistent preference and preserve completed history. Do not hide simultaneous objectives behind one another. Keep future events out of the map, room footer, notifications, journal details and resume text as well.

**Writing example.** After showing the sparks die and the door slide open, try “Three repair requests. All closed. Jed’s name on the last one.” Let Jed be the first to say that someone signed for him. If the panel has already identified him, let the player ask about it without repeating the whole maintenance ticket.

**Acceptance checks**

- [ ] A new player can find Jed without a spoken hint from the tester. Someone who wants exact guidance can get it immediately.
- [ ] Test the loader with and without the strip, crafting before and after bench arrival, both governor paths and reloads after each step.
- [ ] No active surface forecasts the surge. After it starts, the cutoff remains usable at large text size, without sound and without timed dexterity.
- [ ] Compare the number of dismissals between Jed's last line and free movement. Aim for zero required inventory acknowledgments. Keep the items retrievable in the menu.
- [ ] Leave the breakfast decision, bird, and later farewell branches intact. A tester who skipped the bird should never feel punished.

## 2. Make cooperation the combat decision players remember

The current rules already reward another character hitting an opened target with bonus HP and Stability damage and +1 Momentum. A follow-up can place a fresh mark. Gear changes the payoff. Players can inspect eligible allies. Keep all of that. The opportunity is to make choosing **who goes next** interesting before the player commits.

### First pass · cut the work of issuing a command

- After selecting a ready portrait, show a configurable favorite ability on the first command surface. Use an existing action slot only if it stays reachable. Preserve Attack, Guard, Items, full Abilities, Inspect, Retreat and accessibility controls.
- For an ordinary single-enemy skill, label the button with both action and sole legal target. A deliberate press executes if the target is still valid. Leave explicit confirmation available. Preserve target choice for multiple enemies, boss parts, allies, consumables, self-harm and target changes during animation.
- In the loader fight, aim for **Jed → Prybar Pin → Nova → Arc Tether** in four deliberate taps after the first explanation. The observed path took eight. Never auto-select a second character or fire a command because someone became ready.
- While an Opening exists, use its current marker and one line of contextual text. Show “Jed pinned the arm · Nova can follow up.” On success, join the portraits with a brief visual response, change the machine's pose and let the two ability sounds resolve together. Avoid another tutorial overlay.
- Preserve the combat clock's current pause behavior when moving between selection surfaces. Test cancellation, an enemy dying between selection and tap, cooldowns, one-handed controls, keyboard focus and the smallest supported display.

### Second pass · one encounter where partners matter

Prototype on the Warden, then decide whether to expand. Keep the existing shield, vent intelligence and Overclock. Use one existing enemy preparation window. No new gauge, skill tree or permanent pairing menu.

| When the Warden locks on | Player choice | Consequence to try |
|---|---|---|
| Zeke has opened the shield seam | Nova answers with Arc Tether | Redirect power to the vents and interrupt the burst. Close the seam early. |
| Nova has opened the relay | Zeke answers with Shatter Blow | Hold the shield open through the next ally attack. The burst still happens with reduced force. |
| Neither sequence is ready | Guard, break Stability or use existing abilities | Preserve conventional solutions, including old solo saves. |

Give the first response a visible vent discharge and the second a wedged shield. Borrow power from existing bonuses if needed. Start with temporary encounter rules. Avoid stacking another unconditional damage multiplier. If players always choose one option, change the tradeoff or cut it.

**How to expand if the prototype works**

- **The Beast** already rewards finding the spent casings. Make it visibly hesitate at the same metallic sound witnessed in the field. Let the player exploit that beat to protect a threatened ally or press the advantage. Preserve the existing scouting reward.
- **Titan Walker** already rewards thermal intelligence and breaking parts. Telegraph a missile volley at the same moment the cutting arm exposes its weak point. The safe route handles the volley. The aggressive route disables a future attack but leaves the current one to Guard. Use a readable warning and give the player a recovery turn.
- **Silence** already has Voice and Memory Anchors. Let two different allies answering an Opening restore a suppressed party member's musical phrase and shorten a specific command. Show the same information through a returning portrait accent and readable caption. Keep direct anchor targeting viable with depleted crews.

**Balance method.** In the existing 24-run comparison, all policies won, no one was knocked out, and eight of twelve Titan runs recorded zero incoming damage. The policies share a competent baseline and sometimes make zero overrides. This provides weak evidence about first-time difficulty. Add a basic-attack-heavy policy, a late response, a missed interrupt, and a typical low-investment build. Compare identical saves with and without scouting. Record actions, actual overrides, turns at risk, damage, healing, knockouts, and remaining supplies. Keep flawless wins possible. A missed read should force a change of plan, and a good recovery should be satisfying. Avoid raising HP just to lengthen fights.

## 3. The campaign edit · one memorable decision per world

### The Mines · make the job personal

Use the workshop revision above. At the checkpoint, let Zeke recognize a signature or a ticket number we saw in the bunk. Keep the joke with the badge. Trim any subsequent speech that repeats a direction already visible on the map. After the lift shutters close, leave Zeke's light in the frame and his short apology intact. Defer routine rewards and progression prompts until the next deliberate input. Keep the ration, invoice and hum callbacks mutually exclusive.

**Cut first** · Excess item confirmations, repeated explanations of a fault already shown, and forced return trips for a conversation that could happen at the apparatus. Keep the physical trip back to a person when the meeting changes the relationship.

### Sector 9 · turn the prologue into recognition

At the stasis chamber, frame the handle from the opening at the same angle, including the frost, shape and distinctive sound. After pressure and memory bands are stabilized, let the player try the reverse gesture before the instruction appears. Bring the instruction in after a short pause or immediately with assisted controls. Include a tap alternative. If they recognize the device, they should feel that they freed Orion themselves.

Let Orion decide what to do with the open door for a moment. Hold on an empty corridor. He tests the floor with his shoe. Zeke offers a hand. Orion takes the hand or the rail. Move the next piece of technical exposition to the Bridge cradle.

The existing hangar hatch already returns to the pod and back. Make the returning hatch visible in the art and map. Walk the stasis loop with a new player before adding any other shortcut. When someone returns through unchanged rooms, collapse previously read descriptions to a line with an expand control. Always show new variants, NPCs, hazards and available actions. Never silently move past a new encounter.

### The Spire · let the player own the heist

The planning table currently commits a prepared service route or lets us leave. Keep the badges, laundry disguises, patrol timing and destination. Replace the final confirmation with a choice of what Zeke should do with a single four-second access window.

| Plan | Benefit | Human cost | Implementation limit |
|---|---|---|---|
| Clear the crew | Temporarily replace the registry scan, allowing Orion to walk through under a borrowed name. | The original laundry shift stays on the access record. A worker has to explain the mismatch. | Alternate registry lines and an optional exchange at the laundry cabinet. |
| Clear the laundry shift | Erase the workers' record first. | Nova must speak for the crew at the registry. Orion may dislike the cover story she chooses. | Use the existing Curator scene with two cover responses. A failed bluff routes through a recoverable check. |

Signal those risks before the choice. Keep the same service chute, Archive and roof. Reserve “Still preparing” as an exit. Use one mutually exclusive saved state and an authored response from Orion at the table afterward. Let a later ledger publication change what the workers can prove. Avoid a perfect solution that gives both rewards on replay. Respect players who never took the ledger quest.

**Remove a chore to pay for the choice.** Have the workstation assemble the plan as the last piece arrives. Retire the separate blueprint confirmation only after checking the seven existing objectives, legacy saves and both sides of the service gate. Leave the existing murder mystery optional.

### The Foundry · give Gh0st a boundary

Keep the conveyor, conditioning chamber and Rylos resolution. On the belt, show a cycle of lamps and pistons. Offer three recognizable positions in that cycle as selectable still frames, plus replay and a text description. Let the player choose the gap. Replace the long reply that describes the entire correct maneuver. A mistake should demonstrate the moving hazard and reset the attempt without replaying the full conversation.

After the Project Phantom record, Nova starts to repair something on Gh0st's gear without asking. He stops her. Her instinct to fix things has crossed a line. Let the player put the tool down or ask where he wants help. Gh0st decides whether the repair proceeds. Carry that choice into the Cooling Springs, with no lost loot or combat penalty.

If the player read the Foundry ledger, give Gh0st a specific question for Rylos about the transfer. Leave the decision about the shot with Gh0st. The ledger complicates his understanding without clearing Rylos of responsibility. Cut an equivalent amount of repeated villain explanation.

### The Void · make Vale's offer work once

At the Solarium, let a worker deliberately request one short, painless interval in Harmony. Establish a prior agreement to stop it after the artificial sun crosses a mark. The worker is grateful. On the next cycle the **stop control has disappeared**. Let the player try the same control. A quiet change to that interaction makes the horror comprehensible before Vale explains himself.

Give Elara one initiative unconnected to opening another door. For example, while the crew argues about the Anchor, she spends her first free channel sending the names of occupied seats to their families. If the Spire ledger was published, the laundry network answers the first call. If used privately, a single anonymous relay responds. If missed, the local receiver works. Keep immediate quest progress identical.

**Cut first** · Repeated instructions to follow the cable or coolant route once the player has successfully used it. Allow a clean stretch from Gh0st asking where to put his hands through Elara's answer. Don't interrupt it with a pickup.

### The Source · give memory a physical consequence

Replace the list of four named anchors and a fifth confirmation at Memory Bridge with one continuous interaction. Keep the existing four independent completion flags, flexible order, rescue requirements and traversal destination.

1. Show a broken rail, a patch of blue, roots and a dark workbench. Each is available as art, text and a labeled accessible control.
2. The player chooses which place to steady first. On the rail, for example, let Nova brace it or reach for Zeke. If she braces it alone, it shifts and he reaches back. If she asks first, he steadies it from the far side. Both succeed. The order and response belong to the player.
3. Keep the existing personal lines. Let each piece remain on screen and add a distinct sound. On the fourth placement, the bridge visibly holds. Replace the extra “build” command with crossing east. Run the existing build event exactly once as soon as the fourth piece is in place. Reloading after placement four must also work.
4. Keep the squeaking boot exchange. Later, before a companion comes into view on the stair, let the player hear the squeak and see a matching scuffed footprint. Skip the explanatory caption.

At Jed's door, let the player **stay**. Vale offers another morning. If the player touches the latch, Jed repeats his familiar exchange with exactly the same two wrench taps. A second touch produces the same taps and timing. The option to leave is always there. Let Nova ask a new question. The recording repeats instead of answering. Then let the player walk away. Keep “I want to. That’s what scares me.” Give the silent or hard-of-hearing player an equally exact visual repetition. Do not add a bad ending or penalize grief.

At the Choir Lock, keep the empty third measure. Remove “open interval” and “shared breath” from the initial prompt because they nearly name the correct buttons. Try “Find a way for Nova to come in without covering anyone else.” Let each selection immediately change the preview. A crowded measure masks a voice and visibly overlaps its trace. A clipped phrase cuts off Zeke's answer. Offer current explicit clues through Hint. Preserve the ending gestures and the diner. **Test cutting the final explanatory narration about four voices** after the player has just put those voices together.

## 4. Make the ship worth coming home to

The Astra already has private talks, chapter table scenes and five registered pair exchanges. Make those easier to encounter before writing more. Let one audible kettle click, a lit kitchen or a coat on a hook signal a changed common room. Provide text equivalents. Let the player leave immediately and recover missed exchanges from Quarters. Check chapter rollover before promising that older private talks remain available.

Keep the existing intake scene and add two short exchanges. Keep the new scenes optional and under about eight lines apiece. Give each a physical detail that changes later.

| Scene | What happens | Later evidence |
|---|---|---|
| Orion and Zeke after Sector 9 | Keep the exchange verbatim. Give the loose bolt a quiet, irregular double knock and a visible vibration as they listen. | After rejecting the false pod, let the familiar Astra rattle return as Orion steps back beside his crew. The original escape pod is a different vessel. |
| Nova and Orion after the Spire | Orion asks what Nova would have said at the registry if the Curator had asked his name twice. Let her answer poorly. | He introduces himself before Nova can speak for him in a later encounter. |
| Nova and Gh0st after the Foundry | Nova leaves the tool on the table. Gh0st pushes the casing toward her, or asks her to hold the lamp while he fixes it. | At the Anchor, Gh0st asks Elara where to put his hands. Leave that line alone. |

**A rule for dialogue edits.** Hide speaker names during a table read. Jed notices workmanship. Zeke notices who might get blamed. Orion notices something ordinary that everyone else has stopped hearing. Gh0st notices exits and who controls them. Nova reaches for the tool before asking permission. If any of the five could say a line, revise it or put the information in the room.

## 5. Pay off discoveries the game already saves

Use these as variants of existing actions. Avoid a relationship score, checklist, flashing secret badge or a requirement to replay for the “real” ending.

| Existing evidence | Proposed payoff | If missed |
|---|---|---|
| Bunk bird · `ms_w1_mq01_netting_checked` | Keep the conditional perfect bird at Jed's Echo Bench. Offer “Turn it over.” Nova's thumb searches for the notch. Leave it silent. | Existing crooked file marks tell the story. |
| Spire receipt · `ms_w3_jed_mail_slip_found` | Remove the sentence that explains what Jed had been doing. At the diner receiver, let Nova set 87 kHz by hand. Call sign 04-B finally gets an answer from a living traveler. | Elara tunes the receiver. Keep the same last line. |
| Elara transfer · `ms_w4_elara_ledger_seen` | Give Gh0st the Rylos question if the record was read in time. If found later, vary the Titan Dock talk instead. | Keep Gh0st's existing motive and outcome. |
| Surveillance footage · `ms_w5_jed_feed_seen` | During the Memory Bridge lamp interaction, let Nova wipe the oil away with her thumb in the exact gesture Jed made. | Nova lifts the lamp normally. |
| Public or private ledger · `ms_w3_blackmail_unlocked` or `ms_w3_ledger_weaponized` | Carry the worker network into Elara's transmission. Retain the existing local receipts and rewards. | The local channel answers. |

Keep the normal route emotionally complete. Test all-off, all-on, each individual flag, each ledger outcome and old saves with no new flags. If several optional observations coincide, pick one foreground action and let the others remain environmental.

## 6. Art, music and the last layer of finish

| Area | Specific edit | Review it this way |
|---|---|---|
| Character identity | Put each crew member's dialogue portrait, battle portrait, victory crop and two cinematic close-ups on one sheet. Lock face shape, hair silhouette, costume details, proportions within each format and accent color. Repaint the worst mismatches first. | Start with the Astra departure. At portrait width, make sure Gh0st gets a readable moment before the shot settles on Zeke. Check the entire pan before reframing. |
| Room navigation | Give exits consistent edge positions and opaque contrast behind the small arrow. Reserve space for large text. Align visible clues with the described object, especially Jed’s rail, the cutoff and the netting. | Test against bright and dark backgrounds at default and large sizes. A new player should be able to name the available exits without tapping. |
| Crafting and rewards | Use “Coil repaired” as the success heading. Put “Functional Cryo-Inductor” in regular wrapping text beneath the icon. Show the newly available ability only once it is actually unlocked. Hide empty locked mod rows until the first relevant unlock, with requirements available in details. | Retest the actual craft, inventory and party screens together. No split “Induct / or,” no string ellipsis on an essential instruction, no redundant confirmation. |
| Combat readability | Keep high-detail art in the upper field. Reserve one line for the urgent enemy action, the current target marker and only actionable status badges. Put definitions and passive arithmetic in Inspect. | Capture a live windup, an interrupt, a broken Titan part and a two-anchor fight after entrance animations settle. Check a short phone and large type. |
| Sound | Inventory the current score for recurring phrases. Try one short phrase from the existing title or Nova theme on the workshop bench, as a missing voice on the stair, and under diner room tone. Let Jed's taps, the loose bolt and four footsteps remain distinct sound effects. | Compare the existing mix and revision at equal loudness on a phone speaker and headphones. Test with music off and all sound off. Keep the quieter version if the music tells people how to feel before the acting does. |
| Ending | After the last input, let an ordinary sound arrive first. Protect the eggs, spoons, receiver and open diner. Move the Master Protocol unlock announcement to the next title visit. | A player can sit with the scene, skip credits safely and still discover the unlock. Resume and verify the reward once. |

**Editing budget.** For each required new conversation, remove or compress a required explanation elsewhere in the same chapter. Aim to hold mandatory reading time steady. Keep the optional slow interactions for people who linger. Preserve silly downtime, fishing and arcade play. Defer expansion until testers show which activities they actively seek out.

## 7. Build order and decisions

These are working estimates for one experienced full-time developer using current assets, with access to art and music editing. They exclude recruiting delays, new recording, outsourcing and platform certification. Re-estimate after the first playable revision. The units below are focused development days.

| Order | Work | Estimate | Decision before moving on |
|---|---|---:|---|
| A | Capture the baseline, confirm save fixtures, repair three unreliable presentation checks | 3–5 | Can the team reproduce the opening and capture a settled screen repeatedly? |
| B | Revised bunk through surge, task visibility, kit, craft result, exits and fewer taps | 7–12 | Do fresh players reach the surprise with less help and fewer interruptions? |
| C | Jed's door, rattle, two optional memory callbacks and Choir preview with existing art | 5–9 | Can players recognize the false memory and explain their action? Test with context before commissioning artwork. |
| D | Warden prototype, scouting feedback, comparative balance runs and targeted expansion | 8–15 | Are there two credible responses? Expand only if the second path changes real decisions. |
| E | Spire decision, Foundry, Solarium, Astra exchanges, other callbacks and bridge | 12–22 | Did players remember consequences without needing a summary? Remove weak additions. |
| F | Selected redraws, navigation consistency, audio returns, accessibility and regression | 8–15 | Is the game legible and stable across supported sizes and input methods? |
| G | Full journeys, revision and release candidate | 6–12 | Do independent finishers want to tell someone about a particular thing they did? |

**Total working range · 49–90 development days**, approximately 10–18 full-time workweeks before external delays. Revisit this estimate after the first tests. If only 15 days are available, spend three on baseline and capture reliability, eight on the opening, and four on a text-and-sound prototype of Jed's door. Leave the new heist and combat rules for the next decision.

**If the schedule slips**, cut in this order. Extra boss variations first, new heist branching second, additional redraws third. Protect the opening, saved-game continuity, dialogue clarity, optional discoveries, fast controls and ending. If the new heist costs too much, retain one route and let the player choose whose name stays in the access log, with a later worker response.

## 8. How to find out whether the game improved

Start with six unfamiliar players on the baseline and six different players on the revision. Include people who enjoy traditional RPGs, narrative games and mobile adventures. These are small diagnostic cohorts. Look for repeated behavior, then validate with a fresh group. Give players a clean start, say only “Play until you would normally stop,” and offer help on request. Ask about decisions after the session. Never mention the bird, the door, the ration or a target score beforehand.

| Question | Proposed initial acceptance signal | If it misses |
|---|---|---|
| Can they begin unaided? | At least five of six reach Jed and can explain why Nova needs him. | Fix exits, object cues and wording before adding tutorial steps. |
| Does the opening breathe? | Median required dismissals before the cutter test fall by a third. No one learns the impending event from a menu. | Remove duplicate rewards and check every quest surface. Separate reading time from navigation time. |
| Is teamwork understood? | Four of six can explain whose action opened the loader and who exploited it. They use a follow-up later without a forced prompt. | Improve the cause-and-effect cue before adding more rules. |
| Is the heist a decision? | Players can name whom their plan put at risk and encounter the consequence. Different players defend different plans. | Clarify the stakes or replace the branch with one stronger scene. |
| Is curiosity rewarded? | A week later, at least half of finishers independently describe a small early observation that mattered later. | Move one setup onto the main route. Keep the optional payoff unmarked. |
| Is the finale playable without guessing? | Players can tell which voice was covered and what they changed to make room. Muted and assisted players can reach the same conclusion. | Make the traces and timing clearer before adding text. |
| Does the crew matter? | Finishers describe distinct habits of two companions and can name a scene they sought out voluntarily. | Improve access to existing scenes and edit voice before increasing word count. |

For later scenes use earned checkpoints for usability, then recruit a separate group for full uninterrupted campaign runs. Invite dropouts back for a short exit interview. Keep their stopping points in the results. Ask finishers again after a week.

- What did you tell a friend about the game?
- When did you last change your mind about a person?
- What did you figure out before the game told you?
- Which stretch would you skip on a replay?
- What would you miss if it were removed?

The best evidence is a player describing a decision in their own words and another player telling a different version. If feedback centers on the volume of content, resist adding more until a particular moment stands out.

## 9. Implementation map and regression checklist

Paths are relative to the project root. Keep gameplay rules shared and allow Android and desktop to present them in ways suited to their inputs.

| Work | Existing entry points | Regression coverage to retain or extend |
|---|---|---|
| Journal | `app/src/main/assets/quests.json`, `QuestRuntimeManager.kt`, `ExplorationController.kt` functions `buildQuestDetail`, `toUiSummary` and `buildQuestSummariesFromSession`, plus `DesktopQuestPresentation.kt` | Use one visibility decision for active objectives, stage detail and fallback saves. Extend the existing unknown-occupant journal test and `DesktopQuestPresentationTest`. Completion logic must still see all tasks. |
| First quest | `events.json` entries `w1_mq01_receive_starter_kit`, `w1_mq01_cutter_surge` and `w1_mq01_cut_test_power` | Use `ms_w1_mq01_cutter_under_load` for the cutoff prompt. Keep completion tied to the actual action. Exercise both loader paths and `OpeningNarrativeMigrationTest`. |
| Combat | `TalentEffects.kt`, `ExplorationBossIntel.kt`, `CombatIntentPresentation.kt`, `CommandPalette.kt`, `PendingTargetRequest.kt`, `CombatScreen.kt` | Extend `CrewOpeningInteractionTest`, `ExplorationBossIntelTest`, `OpeningCombatRuntimeTest` and `DesktopCombatFlowTest`. Include replacing a mark, zero damage, one remaining enemy, guard, late target changes and legacy solo saves. |
| Story | `rooms.json`, `events.json`, `dialogue.json`, `cinematics.json`, `AstraFacilities.kt` | Extend `AstraFacilitiesTest`, `AstraDiscoverabilityStateTest`, `MemoryStairGuidanceTest` and `Worlds456ReadinessRegressionTest`. Simulate any bridge order, quitting halfway, and restoring after the final placement. |
| Choir | `tuning_puzzles.json`, `ChoicePuzzlePanel.kt`, `ExplorationScreen.kt`, `DesktopTuningPuzzleDialog.kt` | Extend `Worlds456PublicInteractionTest`. Check wrong measure, retry, reduced effects, silent play, keyboard operation and single completion. |
| Full route | `LegalRouteCampaignRunnerTest.kt` | Rerun `productionCrewCampaignEarnsItsOpeningSuppliesAndReachesCredits`, `earnedTitanAndSilenceCompareCombatChoicesFromIdenticalSaves`, main-only and completionist paths. Keep earned inventories, world-boundary save parity and zero assisted victories. |

### Saves to make before changing any quest

- **Workshop** · Save after collecting the kit, after crafting early, after the factory sweep and while the cutoff is live. Confirm inventory counts, the current cue and continuing control. Treat task visibility as presentation data only.
- **Spire** · Save before the last preparation item, after completing the blueprint and after departure. On entering the safehouse with every part, call the same existing blueprint completion path once. Keep its task flag, since the planning table checks it. For players already upstairs with no new choice recorded, retain the original Curator path. Never assign them a choice silently.
- **Bridge** · Save with zero, three and four anchors and after crossing. The east exit currently checks `bridge_built` in room state. Trigger `w6_mq28_build_bridge` after the fourth anchor and when restoring an active quest with all four flags and an unfinished build task. Keep the lock until the event sets room state. If an old save already completed the task, restore the missing room flag if needed without repeating rewards. Update the lock message, quest copy, and route tests together.
- **Epilogue** · Save before tuning, during the final sequence where supported, after skipping credits, and after returning to the diner. Verify that scene replay, autosave recovery and a fresh title launch cannot double the XP or lose Master Protocol.

Before taking automated screenshots as proof, use the Settings icon's accessibility description or stable tag in `VisualIdentityPresentationTest`. Reproduce the Compose idle timeouts in `MobileFieldMenuReviewTest` and `FinalePresentationTest`. Determine whether live effects, a state loop or the test clock is responsible. Wait on a meaningful settled state and verify the actual controls by hand. Do not remove assertions to make a run green.

**Evidence boundary.** The original review included hands-on Android play through the first fight, autosave and crafting, selected device captures, separate audio samples, a source review across the campaign and automated campaign and boss runs. It did not include a complete human playthrough or an in-game audio mix review. This document proposes experiments and implementation work. None of the proposed changes or playtest outcomes should be treated as shipped or measured.
