# Hold the Stars | Android development plan

**Working roadmap · December 11, 2026 · Portrait Android · Includes full campaign spoilers**

**Start here.** Build one uninterrupted stretch from New Game through Main Tunnel Alpha. Make the first half hour easier to play, give players an early tactical decision they can explain, and make a few important objects respond directly to touch. Test that stretch on phones before extending the changes across the campaign. Keep the remaining art work moving alongside it.

**Baseline.** Android 1.3.147 (231). The reviewed debug build came from `29931026`. The checked release branch `origin/codex/hold-the-stars-release` at `4b80274c` has the same Android, shared runtime and world asset sources. The main checkout was older and contained unrelated local edits. This document sits at the project root for convenience. Develop against the current descendant of the release work, reconcile any newer local changes first, and keep the user's existing edits intact.

**How to use this file.** Each checklist item is a build ticket. The first line of each section gives the result to ship. Keep a ticket open until its checks pass. Record the build, evidence and decision in the [build log](#build-log). All numbers labeled as targets or estimates are proposals. The baseline column separates the review observations from the proposed targets.

[Build order](#build-order) · [Success measures](#success-measures) · [Baseline](#s0-baseline-and-recovery) · [Opening](#s1-opening-and-notifications) · [Touch](#s2-portrait-interactions) · [Workshop](#s3-workshop-and-consequences) · [Combat](#s4-combat-decisions) · [Abilities](#s5-combat-interface) · [Art](#s6-world-art-and-campaign-polish) · [Playtests](#s7-blind-playtests) · [Verification](#verification-and-release) · [Code map](#code-map)

**[Part 2 · What players remember](HOLD_THE_STARS_SIGNATURE_PLAN.md)** covers the crew, discoveries, tactical mastery, sound, the finale and Resonance experiments. Read its restart instructions and H00–H01 now. Use the ledger to decide when each pilot is ready.

## Build order

| Order | Deliverable | Depends on | Exit decision |
|---|---|---|---|
| S0 | Reproducible baseline, save fixtures, stasis fix | Current Android source | Can we reproduce the review and detect a regression? |
| S1 | One kit handoff, quieter objectives, shorter onboarding | S0 | Does a new player get to play sooner and still know what to do? |
| S2 | Reusable direct-touch support and four small trials | S0, approved images for those trials | Do taps feel reliable without stealing travel gestures? |
| S3 | Factory setting, quota pressure and interactive cutoff | S1, S2 cutoff support | Does the player understand why Nova takes the risk? |
| S4 | Loader lesson and independent Main Tunnel Alpha encounter | S1, current combat baseline | Does anyone use information from the world to make a combat decision? |
| S5 | Compact skills, readable intent, optional favorites | S0 and current combat fixtures | Can players find and compare moves while keeping track of the threat? |
| S6 | World 4–6 art, room text, consequences and continuity | Start inventory now. Lock touch coordinates after art approval | Do later worlds meet the same standard in actual play? |
| S7 | Blind rounds, regression, release candidate | Baseline before changes, first revised round after S1–S5, final round after S6 | What do players do without help and remember the next day? |

**If working solo, use this sequence**

1. **First work session** Verify the release base. Make the five save fixtures in S0. Capture one baseline run. Write the failing stasis test. Start the art inventory and flag missing approvals.
2. **First playable build** Fix stasis and deliver S1. Stop after the handoff works by quick equip, manual review and deferral. Record one complete opening with each route.
3. **Second playable build** Deliver the bedside light, Pod Row, Ring Array and cutoff. Complete the workshop story pass. Hand this to two people as a usability check. Do not explain the touch targets.
4. **Third playable build** Deliver the two combat encounters and the compact ability list. Test both the early fight and a crowded party fight. Keep favorites separate so menu readability can be judged on its own.
5. **First formal comparison** Test through the mine with fresh players. Fix the two biggest observed problems and retest. Approve or stop the expansion of direct touch based on the evidence.
6. **Campaign builds** Finish each world as a complete unit of art, navigation, text and encounter verification. Run the full story on a real phone. Reserve a final build for fixes only.

**Keep the scope controlled.** Preserve swipe travel, readable text actions, the four-person crew, established combat rules, the canonical ending, existing save identities and the quiet character scenes. Defer new worlds, a combat rewrite, a universal hidden-object layer, extra currencies and a branching campaign. The first cut if time is tight is persistent favorites, followed by extra hotspots outside the four trials. Keep the save checks, accessibility alternatives and blind tests.

### Rough effort for scheduling

These are planning allowances for one developer familiar with the code, including focused tests. They exclude image production, waiting for testers, a full campaign playthrough and unknown asset corrections. Re-estimate after the first complete slice.

| Work | Developer days | What can move the estimate |
|---|---:|---|
| S0 | 1–3 | Stale automation or missing reproducible saves |
| S1 | 3–6 | Prompt order, equipment restore and shared client behavior |
| S2 | 3–6 | Cropping, gesture conflicts and alternate room states |
| S3 | 2–4 | Optional art, audio and replay handling |
| S4 | 3–6 | Encounter timing and balance across different loadouts |
| S5 | 3–6 | Large text, targeting, favorites and controller navigation |
| S6 integration and copy | 5–10 | Assumes finished images are available in batches |
| S7 facilitation and release checks | 3–5 | Excludes recruiting and fixes revealed by testing |

**Budget 15–31 developer days through S5, then 8–15 more for integration and formal testing.** Track illustration work separately. Count newly approved base plates, variants and revisions per working day for the first art batch. Forecast remaining art time from those actual rates. Do not set a release date from these allowances.

## Success measures

| Question | Review baseline | Proposed evidence of improvement |
|---|---|---|
| How long until the first decision? | No reliable clock measurement. The emulator was slow. | Measure active time from first controllable bunk frame through the first unguided choice. Report the prologue and loading time separately. |
| How much tapping does receiving gear take? | 11 taps on the guided path from first reward to the room, including five item dismissals. Later was available. | One explicit wear action, at most two taps total to return equipped to the room. Full manual review remains available. |
| Can I see where I arrived? | Progress banners covered the room name and clipped objectives. | Zero covered room titles, clipped mandatory instructions or stacked blocking notices on the scripted opening route. |
| Does the art invite a working action? | Taps on illustrated pods, cutoff and console did not perform their text actions. | Four trials work by direct touch and by labeled controls. No accidental action on the scripted swipe matrix. |
| Does the story land? | Jed leaves a choice to Nova, but a factory test was blocked. | Players can explain the quota shortfall, the danger and Jed’s objection in their own words. |
| Did the player learn a tactic? | The first hit broke Stability. The refund arrived on the killing blow. | An uncoached player can name or demonstrate a plan in the next encounter. Test at least one legal sequence where the refund changes a later turn. |
| Can I compare abilities? | One full card plus a title out of 16 on a seeded Nova at about 411 dp width. | Four fully actionable rows at the reference size and default text. Three at 360 × 800 dp. At larger text, reachable controls and complete labels take priority. |
| Does the session survive interruption? | Warm return preserved a line. Cold Continue restored the workshop, gear and XP. | Preserve those wins. Prove consistent recovery during kit receipt, cutoff, combat, stasis and quest handoff. |
| Is the game worth returning to? | Unknown. One evaluation cannot establish retention. | Record voluntary returns, unaided recall and exact moments of confusion. Use S7 for decision rules. |

## S0 Baseline and recovery

**Ship a repeatable test route and remove a misleading puzzle state before changing pacing.**

- [ ] **B01 · Confirm the source.** Record HEAD, branch, Android version, build type, dirty files, asset revision and package ID. Compare the current branch to `4b80274c` for `app`, `gameRuntime`, `shared` and `world_assets`. Recheck any renamed IDs in this plan. Do not reset, clean or overwrite the main checkout to match it.
- [ ] **B02 · Capture the routes below.** Use the isolated playtest application and fresh saves. Capture the reference screen at 720 × 1600, 280 dpi, plus a narrow physical Android phone when available. Record device, font scale, tutorial setting, equipment, save origin and scenario ID. Mark seeded fixtures visibly in notes.
- [ ] **B03 · Record the baseline before simplifying it.** Count taps, modal dismissals, repeated instructions, openings of the Journal, wrong taps, accidental travel and time spent waiting. Reuse `PlaytestTelemetry` where appropriate. Keep additional recording local to opted-in testing. A paper observation sheet is sufficient.
- [ ] **B04 · Repair the test harness.** Run the current flows before editing them. Separate an old selector or expected line from a broken gameplay transition. Some flows still expect the five cards, an older prologue and a direct path to Abilities. Replace brittle narrative text matches with semantic tags plus assertions about the resulting state.
- [ ] **B05 · Fix the stasis choice history.** Implement and verify the case below before reusing question UI elsewhere.

### Five reusable fixtures

| ID | How to reach it | Save or reproduce | Verify after resume |
|---|---|---|---|
| F1 | New Game, unskipped and skipped | Dark bunk, lit bunk and opened door | Correct light and exit states, no replayed grants |
| F2 | Normal route through Pod Row and Lift Shaft to Jed | Just before grant, after grant, one item equipped, both equipped | Each item once, no surprise equipment replacement, one next objective |
| F3 | Normal loader victory and bench repair | Before bypass, under load, immediately after cutoff | No lost repair, double payout, missing lever or repeated surge |
| F4 | Earned Main Tunnel Alpha, then separate Titan Walker scenario | Player decision, target selection, after one action, victory transition | Recovery follows the existing battle contract, no duplication or lost exit |
| F5 | World 2 Orion’s Awakening scenario and later a real campaign save | Wrong then right pressure answer, memory question, unsealing | Clean answers, one awakening, correct next objective |

Keep an untouched copy of an existing 1.3.147 save for upgrade tests. Never use a player's only save as a fixture. If a menu cannot save at an exact step, reproduce the step from the preceding checkpoint and interrupt the process there.

### B05 implementation

The Stasis Console is labeled “Conversation Topics.” Picking a wrong pressure answer gave it a check. Both memory answers then looked visited on first arrival. `DialogueSession` stores the option ID across the session. The three questions in `dialogue.json` reuse `correct` and `wrong`. The topic detector also treats a retry loop like a topic hub.

1. Write a regression against the real chain `w2_stasis_1` → wrong → retry → correct → `w2_stasis_2` → correct → `w2_stasis_3`. Capture the originating line ID **before** advancing. Track visits by the pair of originating line ID and option ID. Keep the event-facing option IDs unchanged.
2. Distinguish a puzzle from a conversation in the presentation model. Prefer an explicit optional choice style, defaulting to current behavior. If a schema change is excessive, start with a small tested mapping of the three line IDs. Never infer correctness from a checkmark.
3. Show “Pressure ring”, “Memory ring” and “Return ring” or a neutral “Choose a setting”. Suppress conversation history checks for puzzle answers. Keep the retry hint, diagram and Step away route. A supported input must still work after a wrong attempt.
4. Test two ordinary topic hubs that reuse option IDs, an exit, a repeated conversation, another retry puzzle, and the desktop renderer. A real visited topic stays marked on its own line. A new question opens unmarked. The final event fires once.

## S1 Opening and notifications

**Ship an opening where the player remembers the ticket, Jed and the dangerous machine.**

### Desired route

| Beat | Player action | Keep visible | Remove or defer |
|---|---|---|---|
| Signal and stasis | Swipe up, pull down, or use the labeled alternative if available | Full-height scene, face, gesture and short caption | Extra HUD and new tutorial text |
| Nova’s bunk | Turn on light and inspect panel | One highlighted verb, scorched wiring, three closed tickets | A banner repeating the action just completed |
| Pod Row and lift | Swipe or tap an exit, optionally inspect | Room name, route, interesting objects | Remaining task count, stacked reward notices |
| Jed’s bunk | Talk, receive kit, wear or inspect | Jed’s chair joke and the forged repair record | Five receipts and an immediate second lesson |
| Scrap Yard | Read the diagnostic or engage immediately | Threat, route and optional clue | A second explanation of the clue for readers |
| Workshop | Repair, ground, test and cut power | Wrench, lamp, quota and physical switch | Duplicate instructions and unrelated announcements |
| Shift Clearance | Follow the lead to Hank and Zeke | One destination and an available Journal | Forced ability build lesson during dialogue |
| Main Tunnel Alpha | Read a tell and choose a response | Threat, actor, cooldown and feedback | A prescribed sequence of menu presses |

### O01 — One kit, one decision

- [ ] Keep `w1_mq01_receive_starter_kit` as the sole source of the grant. It already issues one `give_reward`. `ExplorationController.handleReward` currently expands the items into a numbered sequence. Change presentation for this event only. Do not combine unrelated pickups based on timing.
- [ ] Pass an explicit reward presentation key from the event through the reward model, or use an existing source-event identifier if available. Inspect `ItemBatchGrantedPrompt` first. It currently carries a summary string. Use structured data for the kit preview and callback rather than parsing that summary. Preserve ordinary rewards, consumption notices and desktop fallback.
- [ ] Present the kit **after the last dialogue line**. One card contains two primary items and a materials summary. Use actual stat deltas from current equipment. No tap is required to reveal a material quantity. Provide three routes.
- [ ] **Wear Jed’s kit** uses the existing equipment validation and session writes for both empty slots. Check both items first. Resolve conflicts before writing. For partial or custom loadouts, offer to fill empty slots or review changes. Never silently replace a better item. Return to the room on success with a short confirmation.
- [ ] **Review gear** opens Party at Nova with the existing slot tutorial. Return to the same room. **Later** and Android Back close the card, retain the kit and leave a quiet Party cue. Preserve the option to challenge the loader without equipping.
- [ ] Reconcile `OpeningEquipmentGuide.MANUAL_KIT`, `OFFER`, `TUTORIAL`, `ms_w1_mq01_jed_talked` and `maybeOfferOpeningEquipment`. Allow one offer, complete the equipment tutorial only when both slots meet its condition, and never withhold granted items while waiting for an answer. Tutorials off can still use the kit without coaching.
- [ ] Test rapid double tap, interrupted grant, background and process death, manual equip, Later, one filled slot, an existing campaign and a subsequent non-kit pickup. Match inventory deltas at grant time to the authored reward. Assert no second XP, AP, credits or kit grant.

**Suggested card copy**

> **Jed’s shift kit**  
> Mining Pistol · Flux Liner  
> Cryo-Inductor ×1 · Scrap Metal ×2 · Ration Pack ×1  
> **Wear Jed’s kit** Review gear Later

Quantities above are the grant, not the player’s inventory totals. The loader can award additional scrap.

### O02 — Quiet progress during movement

- [ ] Classify messages by purpose. Immediate safety, a choice or required action can block. Routine progress gets one short line. Multiple item awards share one receipt. Milestones and optional training wait for a safe pause. Preserve the full task history, rewards and tracking in the Journal.
- [ ] Keep quest mutation in `QuestRuntimeManager`. Merge presentation updates by quest and stage only. Begin with a 400 ms grouping window. Drop stale intermediate progress when completion or failure supersedes it. Never merge different quests into the wrong heading or suppress a critical announcement.
- [ ] Reserve the header for room identity. Use the existing tracked-quest area or a small line above the bottom controls. Try “Find Jed west of the lift” and “Follow the yellow rail west.” Keep Menu and exit targets live. A tap opens the relevant quest. Announce the same information once to accessibility services.
- [ ] Extend banner deferral to active room setpieces, transitions and combat entry. Dismiss or revalidate already-visible progress when a setpiece starts. The cutoff screenshot showed an old governor update over the emergency. Resume only the newest relevant cue after the scene.
- [ ] Reduce the default room paragraph to the information needed now. Put atmosphere and inspections within reach. Let More expand without covering text. Ensure required actions appear in the initial view or in a visible action list at large text. Keep alternate language and accessibility labels independent of prose wrapping.

### O03 — Teach at the point of use

- [ ] Show movement guidance once after the door opens. If the player already moved successfully, skip the instruction. Keep both arrows and swipes.
- [ ] Let the workshop action open the current Tinker recipe with the correct base highlighted. Keep manual selection and the ordinary Tinker tab. Tell the player the repair unlocks Cryo Vent. Verify ingredients, recipe discovery and skill grant exactly once. Fix the mid-word wrap of “Cryo-Inductor” on narrow cards.
- [ ] Replace the forced post-workshop AP explanation with a visible Party badge and an optional “View abilities” action at the next safe pause. Explain the shared AP budget before the first spend. Do not spend points automatically.
- [ ] On Continue, provide the tracked next action through the existing quest control. A warm return should preserve the ongoing line or decision. A cold return should never place unrelated tutorials above an urgent action.

**S1 acceptance.** Run from a fresh save with default guidance, guidance off and the manual equipment path. Each reaches Shift Clearance and the mine. No duplicate card, covered mandatory text, invisible required action, lost tutorial completion or forced gear change. Compare tap counts and time at the same checkpoints.


## S2 Portrait interactions

**Ship four actions that feel as direct as the prologue. Keep every existing text and button route.**

### T01 — Choose the first four targets

| Location | Gesture and response | Existing action to reuse | Failure or fallback |
|---|---|---|---|
| `pit_nova_bunk` | Tap the lit switch to change the light. Brief local glow and existing click. | Current `bunk light` toggle, preserving on and off behavior | Dark mode retains the text link. If the visible panel is actually the door control, move the switch artwork or skip that target until it reads correctly. |
| `pit_L2_corridor` | Tap a visible sleeping pod to inspect names and repair tallies | Existing `sleeping pods` inspection | All approved pod regions resolve to one action. Avoid the travel arrows. |
| `sector9_stasis_ring_array` | Tap the physical console to open the current puzzle | `ring console` → `w2_mq03_align_complete` via its room action | The correct state, prerequisites, hints and completed behavior must match the text path. |
| `workshop_floor` under load | Pull the red lever down, or tap it for the accessible action | `Cut bench power` → `w1_mq01_cut_test_power` | Keep the labeled bottom button. The lever is inactive outside this state. |

- [ ] **T02 · Build a small, data-driven mapping.** Store room ID, resolved artwork path or variant, stable action key, normalized rectangle, interaction kind, label and optional hint. Use an existing stable action ID where possible. Give ambiguous generic objects an explicit non-display identifier before depending on them. Keep coordinates out of narrative prose. Use a separate presentation file if artists need to update areas independently.
- [ ] **T03 · Match the image transform.** Author rectangles in source image coordinates divided by image width and height. For centered crop, let `s = max(viewWidth / artWidth, viewHeight / artHeight)`. Project horizontal position as `(viewWidth - artWidth × s) / 2 + u × artWidth × s` and similarly for vertical position. Use the actual painter bounds, insets, alignment and any final scale. Disable hits during travel, arrival animation and outgoing backgrounds. If the art changes, cancel the gesture and resolve the new targets.
- [ ] **T04 · Share one action path.** Resolve the target against the currently available room actions at release. Invoke the same inspection, toggle, or action handler as the visible text or setpiece button. Avoid raw event dispatch from a coordinate. A blocked, hidden or already-consumed action cannot be resurrected by tapping its picture. Suppress a second activation until the first transition settles.
- [ ] **T05 · Resolve input conflicts.** UI controls, menus, text scrolling, enemies and exits win their own regions. A short tap within platform touch slop can inspect. Once the finger drags, cancel the tap candidate and preserve normal swipe travel, including swipes that start over a target. The existing travel threshold is 72 dp. Do not lower it globally. The lever uses exclusive vertical drag only while the room setpiece already suppresses travel. Cancel incomplete pulls cleanly.
- [ ] **T06 · Give feedback without a screen full of markers.** Use a restrained highlight on first arrival or brief touch-down feedback. Respect motion, flash and haptic settings. Keep one clear spoken action per object and avoid duplicate focus stops. Aim for at least 48 × 48 dp accessible touch areas. Where artwork is cropped, occluded or ambiguous, leave the labeled control available and suppress the unsafe image target.
- [ ] **T07 · Add a development overlay.** Show resolved image path, crop bounds, target bounds, action key and blocked reason. Flag overlaps with text, bottom controls, sprites and system insets. Make it easy to capture a screenshot for the artist. Exclude the overlay from ordinary release play.

**Acceptance matrix.** For each target, test center, near edges, just outside, a swipe that begins inside, a tap during entry, repeated tap, a menu covering the art, return after interruption and the alternative control. Test enabled and completed variants. Repeat at narrow, reference and tall layouts. Verify the same inventory, quest, dialogue, audio and inspection results for both routes. No action should depend on precise motor control.

**Expansion rule.** Add the door panel, loader strip, Astra console or Chime, and a World 3 clue only after the pilot works. Pick objects testers actually tried to touch. One good target in a room is worthwhile. Leave ambient decoration alone. No requirement to annotate all 445 rooms.

## S3 Workshop and consequences

**Ship an optional demonstration of the quota penalty and a clear point of commitment. Preserve Nova’s authorship of her decision.**

### W01 — Make the argument playable

The shipped sequence has a strong setup. Jed is worried about Nova’s hand. The company charges her for the twelve percent the safe setting leaves behind. A tap on “mining cutter” currently confirms the bypass immediately, and an attempt to test first returns a generic requirements message.

- [ ] Keep the repair and grounding requirements. Only after both are done, make the cutter open a short choice. Tapping “live cutter test” before the bypass should also reach that choice. Do not send a player who already repaired the part back to Tinker.
- [ ] Offer **Run a factory sweep**, **Let Nova push past the limit** and **Step back**. Show the safer result once in the room with a brief readout, then leave the controls available. Do not present staying safe as a permanent alternate ending if the plot requires the surge.
- [ ] Try the readout “Factory limit reached. Twelve percent of the seam remains. Shortfall charged to operator.” Nova could respond with “They took it out of my pay last time.” Treat the second line as proposed copy subject to continuity review. Keep the scene short. No extra currency deduction or repeated resource spending.
- [ ] Give Jed a small reaction if Nova ran the safe sweep. Later, let the terminal or Hank acknowledge the recorded test when appropriate. Reuse the current clearance outcome. Let players see that Dominion ignored the safe reading.
- [ ] Keep the quick route available to repeat players. Only the explicit commitment runs `w1_mq01_confirm_governor`. The existing task should complete exactly once. Use a new optional local flag such as `factory_sweep_seen` for the callback, default false. No new mandatory quest task.
- [ ] Preserve existing saves where the bypass was already confirmed before the liner was grounded. Show the remaining requirement and allow completion without a second choice. Saves after the surge must never fall back into the test.

### W02 — Make the cutoff a physical payoff

| State | Allowed behavior | Invariant |
|---|---|---|
| Repaired, ungrounded | Show the ground action with a precise reason | A sweep cannot start prematurely |
| Grounded, unconfirmed | Factory demonstration, commitment or exit | No surge, consumption or advancement on preview |
| Confirmed and grounded | Run the existing live test | `w1_mq01_cutter_surge` plays `scene_cutter_sweep` once |
| Under load | Direct lever or labeled button | `ms_w1_mq01_cutter_under_load` selects the illustrated variant and blocks travel |
| Cutoff accepted | Lock input and complete the scene | `w1_mq01_cut_test_power` clears under-load state and plays `scene_cutter_surge` |
| Fault logged | Jed’s handoff and Shift Clearance | `test_cutter` and `cutter_surge_complete` settle once, with one payout |

- [ ] Anchor the hit area to `images/cinematics/w1_cutter_surge_arc_v1_workshop.webp`. The under-load frame is a room variant with `CarbonRoomSetpieceControls`, not a regular cinematic prompt. Keep ordinary exploration gestures disabled there. Allow the current action button, keyboard and accessibility activation.
- [ ] Give the pull immediate visual response using a small track or handle overlay aligned with the illustration. Start with a short deliberate pull that fits the visible travel. On cancellation, return to the start. On success, play the existing scene. No countdown and no penalty for waiting.
- [ ] Do not allow a quest update to cover the emergency. Test interruption after the milestone clears but before the cinematic callback. Persist a recoverable pending step or reconstruct from saved state if this leaves a dead end. On replay or skip, guarantee one handoff.
- [ ] Preserve the lamp exchange. Audition two distinct wrench taps separated by a small pause at the workshop. Reuse the same sound and spacing at the Memory Stair, then let silence carry the beat. Keep a readable cue when sound is off. Check on phone speakers and headphones before trimming stage directions.

### W03 — Carry consequences into ordinary rooms

Give the player a concrete problem, let a familiar action change it, then let the room or a person reveal what changed. Track before and after by existing quest state. Avoid promising a choice when the only alternative is leaving a screen.

| Place | Keep or add | Proof |
|---|---|---|
| Mess Hall | Preserve Pam’s rag, onions and someone asking for seconds after the vent fix | Revisit before and after System Flush, including after a reload |
| Workshop and checkpoint | Factory result changes a line in the record or Jed’s reaction | Both routes reach Shift Clearance with the same progression and distinct acknowledgment |
| World 2 Ring Array | Separate signals preserve separate identities | A wrong answer teaches the principle. A correct answer releases Orion and never marks later answers in advance. |
| World 3 Skyline VIP Salon | Let evidence alter a suspect’s response and make the decisive contradiction reviewable | Validate clue order, an early accusation and the correct resolution without spoiling it in the tracker |
| World 4 Foundry | Show the effect of a chosen crew or worker action on a return visit | Pick one real quest flag after checking the route. Preserve access to Titan Dock. |
| World 5 Solarium | Echo a garden or power decision through the light, fruit or staff | Check the existing garden priority and mirror states first. Avoid a contradictory generic paragraph. |
| World 6 Break Room Exit | Let Zeke remember whether he used the exit or freed other workers | Confirm the branch on a real save before writing a diner callback. Keep reunion and credits reachable from both routes. |

**Acceptance.** Complete an uninterrupted New Game through the checkpoint on both workshop paths, then replay the in-progress fixtures. An unprompted player can explain why Nova risks the bypass. No extra mandatory explanation screens or permanent story branches are needed.


## S4 Combat decisions

**Ship two different lessons. The loader lets the player discover a useful relationship. The borers let them apply it without being told which button to press.**

### C01 — Establish what the game actually does

- [ ] Capture a normal, equipped loader fight and the same encounter with Later selected. Log starting HP, Stability, readiness order, damage, Momentum, cooldown before and after each action, break, interruption, enemy actions and victory timing. Compare room overrides, difficulty scaling and scenario initialization. The review showed 55 HP in combat, the room specifies 45 and the base enemy specifies 110. Treat these as different layers to trace before editing values.
- [ ] Preserve the existing rules first. Basic attacks build up to three Momentum. Damaging abilities consume it under the current rules. Weakness or Vantage can reduce the acting hero’s active cooldowns, including a snack cooldown. Confirm when reductions occur relative to ordinary cooldown ticks. Distinguish a status effect, a Stability Break and a weakness hit in copy and tests.
- [ ] Run controlled seeds covering ordinary damage, a critical hit, an early break, a finishing hit, a miss where legal and a status that fails to apply. Compare with and without tutorials. Never make an expected tutorial action mandatory after the target dies or becomes invalid.

### C02 — Faulted Loader

- [ ] Use `ms_w1_mq01_loader_inspected` to distinguish someone who read the strip. The inspected path acknowledges the clue and leaves legal commands available. The unread path gives one short tip when the first decision opens. Keep deeper step-by-step help on request. Ensure a tutorial-off save sees neither track.
- [ ] Separate coaching from turn ownership. In `CombatTutorialTracker` and `CombatController` verify that pausing, priming, resuming and clearing restrictions happen exactly once. Update the UI restrictions alongside the tutorial state. Do not break the separate Acoustic Bulwark training sequence.
- [ ] Try the tip “Attack builds Momentum. Spend it on an ability to hit harder.” On inspection, use the existing visual and short clue about the exposed relay. Describe interruption only if the relevant effect is guaranteed, otherwise explain the actual chance or condition.
- [ ] Show feedback about what actually happened. If the basic attack already broke Stability, highlight the opening. If a weakness shortened an active cooldown, name it and show the change. If it ended combat, prioritize the win. Do not require a tap to acknowledge a refund the player cannot use.
- [ ] Keep the starter encounter brief. Do not add HP solely to force another tutorial turn. Confirm a viable route using only the basic commands and starting inventory. No required consumable, rare drop or AP purchase.
- [ ] Verify both routes clear `workshop_yard`, unblock the workshop, reconcile the optional diagnostic task and award one victory. Replay after loss, exit and recovery. Preserve the option to revisit an inspection.

### C03 — Main Tunnel Alpha

**Use the existing encounter.** `enemy_movement.json` defines `w1_mine_alpha_borers`, a stationary pair in `mine_alpha` gated by `w1_mq03` with a five-second engagement delay. The room’s static enemy list is empty. Do not add a duplicate spawn. Check this on the earned route with Zeke, because a scenario named “First Combat” does not represent the actual opening loader.

1. **Clue.** Let a readable detail at Elevator Landing or the approach suggest cold and fractured plates. A possible line is “Where the coolant drips, the shells split along the seams.” Place it before the aggression countdown. Preserve a safe reading opportunity for anyone using larger text or a screen reader.
2. **Threat.** Give one borer a clear preparation beat and a named target. Try a readable setup for an existing action before authoring another ability. Stagger the second enemy’s pressure. Verify that at least one relevant crew member gets an actionable turn. A warning that resolves while every hero is unavailable teaches nothing.
3. **Discovery.** Echo Borers have Shock resistance (+50), Freeze Vantage (−50) and a Burn weakness (−100). Verify that Cryo Vent produces Vantage in the live encounter, triggers the cooldown reward and applies Brittle. Distinguish Vantage from a full weakness in the UI. Its listed cooldown is three. Confirm the actual bonus with an eligible physical hit by the crew member available in this fight. Avoid assuming a weapon’s damage type from its name.
4. **Payoff.** Let an observant player make the plates brittle and capitalize with the partner, or exploit a faster return of Cryo Vent. Show the actual next-ready state. Do not imply Cryo Vent automatically interrupts a telegraph. A break cancels or delays a move only if the existing runtime does so.
5. **Alternative.** Verify Guard, focused damage and recovery can survive the threat without the ideal combo. Missing the clue costs tempo rather than a forced retry. Keep both enemies separately targetable and their intent labels unambiguous.
6. **Counterfactual test.** In a test harness only, replay identical starting conditions and inputs with the refund enabled and suppressed. Identify the first turn where the legal action set differs. If both enemies always die first, move the payoff to the next suitable encounter or tune local ordering. Avoid increasing health across the roster.
7. **Aftermath.** One optional recap may connect action and result, such as “Brittle made Zeke’s hit stronger,” only when that happened. Prefer ordinary combat feedback over another blocking lesson.

**Combat release checks.** Compare at least 30 reproducible seeds per common loadout and approach as a regression screen, plus targeted edge cases. Record win/loss, turns, resources used, turn of first meaningful response and number of actions gained from cooldown refunds. Inspect the worst seeds individually. Those runs diagnose mechanics. Real players establish comprehension. Recheck the Warden, Titan Walker, Compliance Avatar and both final phases after any shared balance change.

## S5 Combat interface

**Ship a list a player can scan in one glance while the threatening enemy remains visible.**

### U01 — Compact list before extra features

- [ ] Start with `SkillsDialog.kt` and its call in `CombatScreen.kt`. The current inline drawer uses about 54% of height, bounded to 280–440 dp. Reclaim repeated help, descriptions and margins before enlarging the drawer. Keep one short ability in a friendly expanded format during the opening lesson if that tests better.
- [ ] Show actor, Momentum and current action state once. Use compact rows for learned skills. Include the name, meaningful element or purpose, target scope, and “Use” or a clear cooldown count. Show unavailability reasons on demand. Keep the existing detail view for scaling, status, power, costs, turn rules and tutorial explanations.
- [ ] Preserve one consistent action. A labeled Use control enters the current targeting path. Tapping the information area opens Details. No accidental casts from scrolling or closing Details. For a single target, keep the convenient lower-screen target action. Preserve inspection, cancellation, invalid-target recovery and the current rules for automatic targets.
- [ ] Preserve the player’s place by actor and stable skill ID. Return from Details or target cancellation to the same position when that actor can still act. On actor change, restore that actor’s own position. If conditions change during a decision, revalidate before committing.
- [ ] Use the combat model for all ready states. Resolve Momentum, weapon infusion, cooldown reductions, target count, status restrictions and tutorial locks from the same inputs as execution. Never show a predicted refund for a weakness that has not been discovered.
- [ ] Example layout below is illustrative. Status and numbers must come from the live actor.

```text
Titan Walker  ·  Cutting Strike → Gh0st
Stop the Cutting Arm        [Inspect]
             visible battlefield
────────────────────────────────────
Nova         Momentum ●○○     [Close]
Arc Tether     Shock   One       Use
Cryo Vent      Freeze  One    2 turns
Smoke Bomb     Support Self      Use
[Next move]    [Type]  [Scope]   Use
────────────────────────────────────
```

### U02 — Make incoming danger legible

- [ ] Preserve the Titan’s individual targetable parts and their correspondence to the sprite. Carry a compact current-intent strip into abilities, items and inspection. Show source, target and timing only when the model knows them. Remove resolved warnings immediately. Pausing or resuming must not replay a stale attack.
- [ ] Prefer the next actionable danger over old damage announcements. If multiple threats exist, show the next one plus a count and make the others inspectable. Do not let a reward or cooldown message hide the next threat.
- [ ] Keep labels distinct from bars, status chips and target rings. Check the four-person roster, especially Orion’s name beside status effects. Preserve the icon and text alongside color. Include an accessible label that reads the current turn, target and reason a command is unavailable.
- [ ] Test 1, 4, 7 and 16 abilities, repeated enemy types, all skills cooling down, a revived actor, target defeated while selecting, a disabled actor, four heroes and five targetable parts, long translations or labels, largest supported text and Android Back at each depth.

### U03 — Optional favorites

- [ ] First test the compact list without favorites. Add pinning only if repeated searches remain slow. Try up to three pins per hero through Details. Move pinned rows to the top without duplicating them. Never reorder a live list as cooldowns tick.
- [ ] If shipping, persist stable skill IDs per hero in the existing profile or save mechanism after deciding its intended scope. Default to empty, ignore stale IDs and exclude unlearned moves. Prevent test sessions from modifying normal saves. A new feature must not reorder established loadouts silently.

**Acceptance.** At 411 dp width, four comparable rows are visible without scrolling. Testers can find a named skill, explain a disabled one, inspect a boss part, change their mind and return to the same choice. In a separate timing exercise after the blind run, target a median under five seconds to select a familiar move from a 16-skill list on the second attempt. No wrong casts in the scripted interaction matrix.


## S6 World art and campaign polish

**Finish the image replacement without losing navigation, spatial continuity, character identity or legibility.** Follow the developer’s stated art scope. Worlds 1–3, the Astra and cinematics are the new visual standard. Worlds 4–6 are works in progress.

### A01 — Establish the inventory

| Area | Base room records in reviewed build | First action |
|---|---:|---|
| World 1 · The Mines | 89 | Freeze approved references. Check the dark bunk, pilot workshop art and surge variant. |
| World 2 · Sector 9 | 93 | Preserve crash geography, Temple Gate states and the stasis art. |
| World 3 · The Spire | 70 | Match the approved set to the actual shipped files before concluding anything about quality. |
| Astra | 5 | Check flight, dock, shutters, common-room and story overrides. |
| World 4 · The Foundry | 62 | Establish heat, machinery scale, worker traces and threat silhouettes. |
| World 5 · The Void | 61 | Separate peaceful surfaces from signs of control, vacancy and neglect. |
| World 6 · The Source | 65 | Reuse recognizable geography and props to make altered memories legible. |
| **Total** | **445** | **188 late-world base rooms to review, not necessarily 188 new commissions.** |

- [ ] Generate a manifest from `rooms.json` covering base images, description variants and runtime overrides. Cross-reference `cinematics.json`, related combat backgrounds, UI references and any desktop-specific counterparts. Record room ID, state condition, approved source, output path, file hash, pixel dimensions, bytes, focal point, exits, interactive objects, previous revision and approval status.
- [ ] Classify each entry as approved, in progress, needs revision, missing from package or pending verification. Distinguish room count from unique images, alternate art and already completed replacements. Check `source_new_world_homecoming.webp` separately from `source_new_world.webp`.
- [ ] **World 3 verification.** The sampled 1.3.147 room-art update changed World 1, World 2 and Astra files. The World 3 room directory had no delta against the earlier checkout. It may already be approved, use the same paths, or live in a newer art drop. Compare the artist-approved hashes or contact sheet to the packaged files and an Android capture. Do not commission another pass based on directory names.
- [ ] **Astra verification.** Trace `resolveRoomBackground(ui)`. In this revision the special bridge selection checks `images/rooms/astra/bridge.webp` while the base record points at `images/rooms/astra/upgraded/bridge.webp`. Exercise berth and flight changes with and without cinematic overrides. If intended states never appear, select by room and story state, preserve authored overrides, and use approved matching variants. Verify in Android before declaring a visual defect.
- [ ] Record the size and decode behavior of the current release and one warmed traversal before adding images. Compare a release-like build with the same device and route after each batch. Track installed bytes, cold load, peak memory, visible blank frames and worst room transitions. A debug APK’s size or emulator timing is not a store download or physical-device benchmark.

### A02 — Production sequence

**Approve six reference rooms per world first.** Review one neutral exploration frame, a busy frame with text and actors, and any combat or story override it uses. Then produce neighboring routes in batches of roughly 6–10 rooms. A batch is finished when its screenshots, navigation and state checks pass.

| World | Six proposed reference rooms | Artistic and gameplay checks |
|---|---|---|
| 4 | Obsidian Shelf, Cooling Springs, Conveyor Belt, Conditioning Chamber, The Forge, Titan Dock | Vary temperature and value. Preserve readable industrial routes and foreground depth. Leave clean silhouettes behind the separate Titan parts. Avoid a second painted-in boss. |
| 5 | Solarium, service shaft, Server Farm, Anchor Chamber, Throne Room, The Tear | Distinguish the executive fantasy from its cost. Make zero-gravity orientation understandable. Keep the mirror array, tank, control surfaces and service paths consistent with the prose. |
| 6 | The Campfire, Infinite Cubicle, Silent Shore, Jed’s Echo Bench, Memory Stair, New World | Reproduce specific remembered shapes, then change one meaningful thing. Keep the latch, familiar tool and diner recognizable. Save warmth and visual calm for the return. |

**Run the production loop**

1. Write a short room brief with the feeling, actual connections, important object, actor placement, story state and a reference to its neighboring rooms. Identify what the player should notice first.
2. Compare a contact sheet to approved World 1–3 and Astra frames. Match perspective, line weight, environmental scale, facial continuity, light direction and color hierarchy. Avoid important props behind the description panel or bottom buttons.
3. Preview at narrow, reference and tall portrait crops with actual overlays. Test the small map, MORE, locked exits, long description, four-person party, enemy nameplates, weather, lamps and a transition from each neighboring room. Verify walkable exits do not point into a visual wall.
4. Export to the project’s established Android format and dimensions using approved examples. Keep the originals outside the install-time payload. Check transparency where used, orientation, case-sensitive names, texture detail at phone size and decode memory. Use the desktop counterpart workflow where shared references require it.
5. Update the room record and touch mapping together. Verify that variant precedence and runtime background lookup still select the right file. Turn on the hotspot overlay and reject stale coordinates. Keep the prior approved asset revision recoverable in version control.
6. Build the Android package. Compare the expected asset list and hashes against the archive entries, including the world asset pack. If compression or transformation legitimately changes a file, compare decoded output too. Capture the actual room, not just the source image.
7. Check adjacency by walking the route forward and backward. Save and reload at a changed state. Approve the batch or return individual failures with a screenshot and exact reason.

**Copy pass per batch.** Read each room aloud over the new picture. Lead with a sensory fact, a relationship or something changed. Keep exits and action words accurate. Replace phrases that describe the designer’s intention. Foundry Last Gantry currently calls the location a “boss arena.” A draft replacement is “The last gantry bucks over Titan Dock. The release bolt rattles in its housing.” Retain the maintenance pod and the two real travel routes. Run explicit action checks after every rewrite. Check state variants too.

**Protect the ending.** Review early wrench taps, lift separation, the memory offer, the crew’s independent voices, holding the passage open, pulling Elara through and breakfast as one sequence. Check timing with sound on, muted, reduced motion, normal and instant text, skip and resume. Keep the ending’s quiet beats free of a routine reward banner. Verify credits, postgame access, the return to the title and existing New Game+ behavior.

## S7 Blind playtests

**Find out whether the changes help a real person play, understand and remember the game.** Run the quick two-person pilot separately. Keep the formal comparison fresh.

### P01 — Recruit and assign

- [ ] Start with ten new Android players. Split evenly between the recorded baseline and the candidate. Balance regular JRPG players and mobile-first players in each group, and note dominant hand, screen size, text preferences and relevant accessibility needs. Use different people for each version to avoid learned routes.
- [ ] Use the same difficulty, standard tutorial settings and equivalent save conditions. No debug shortcuts during first exposure. Use an isolated baseline package from the reviewed source. Confirm the startup, app version and artwork on screen. Keep participants unaware of the hypothesis.
- [ ] Obtain consent before recording a session. Use anonymous participant IDs. Keep observations local. Avoid personal notifications and unrelated screen content. Skip recording if declined. Never require uploading personal saves.
- [ ] If the first half hour ends before Main Tunnel Alpha, record the actual stopping point. Allow a natural continuation or a second session. Only afterward offer an identical earned checkpoint for a separate combat task. Keep assisted and natural-route results separate.

### P02 — Facilitator script

**Opening prompt** “Play as you normally would on your phone. You can stop when you want. I’m testing the game. If something is confusing, feel free to say what you expected.”

1. Let the first ten minutes run without coaching. Record the first image they tap, the first confused pause, their response to the kit and whether they read the diagnostic. Do not suggest a gesture, strategy or location.
2. If they ask for help, ask what they expect to happen first. After a genuine block, give the smallest hint that restores progress. Mark the attempt assisted and record the exact intervention. Never classify an assisted completion as independent.
3. After the workshop, ask “What was Nova trying to do? What did Jed want? What did you think would happen if you tried the other setting?” Record their words before explaining the story.
4. After the mine, ask “What decided that fight? What would you do differently?” Look for evidence of using a clue, responding to a threat, timing an ability, or coordinating two party members. Count successful alternatives.
5. Interrupt at a safe point. Have them return after a short delay. On a separate approved test save, cold-launch the game. Time from restored control to a correct next action. Record whether they know where to go within ten seconds.
6. Only after the uncoached route, run the crowded ability task in Titan Walker. Ask for a named ability, a part inspection, a target change and an explanation of the incoming threat. Repeat the skill search once. Record errors as well as time.
7. Ask “What would you tell a friend about this game?” and “Where did it feel like work?” The next day ask what they remember before naming scenes. Record whether they chose to reopen the game before contact. Do not send a gameplay reminder as part of that measure.

### P03 — Observation sheet

Copy this block for each participant.

```text
Participant / build / device / text size / usual games / handedness
Consent and capture method / tutorial preference / interruptions
Start / first control / light / ticket / Jed / kit exit / first combat
First choice without coaching / bench / Shift Clearance / mine / stop
Tap count from kit appearing through playable room
Wrong taps and location / grip changes / accidental movement
Time blocked / suspected reason / exact hint given
Loader diagnosis read? / first move / result / refund noticed?
What the player thought the factory setting meant
Mine plan / observed actions / response to warning / resources used
Warm return / cold return / seconds to next correct action
Titan task / move search 1 and 2 / errors / threat understood
Most memorable moment in their words / most tedious moment
Unprompted next-day memory / voluntary return / why they stopped
Issue severity / evidence / suggested smallest fix / retest build
```

### P04 — Decide what to keep

Ten players can expose usability problems. Five per build cannot establish reliable retention rates or commercial demand. Report counts with denominators and the actual observations. Use these as provisional product decisions.

| Candidate result | Decision |
|---|---|
| Any lost progress, duplicate payout, unavoidable dead end, crash or unreachable required action | Stop the affected rollout, reproduce, fix and retest all related fixtures. |
| At least 4 of 5 independently finish the gear handoff and understand the next destination | Keep the shorter route if it also reduces taps. If unsure, fix the missed cue before adding another tutorial. |
| At least 4 of 5 can explain why Nova takes the risk | Keep the scene. If they only recall a checklist, shorten the speech and make the cost clearer. |
| Players attempt direct touch and get the expected response | Expand selectively. If two people repeatedly miss the same object, revise framing or input before adding new targets. |
| At least 3 of 5 show or explain an independent tactic in the mine | Keep the encounter for a larger test. Otherwise identify whether the problem is information, timing, difficulty or feedback. |
| A smaller menu causes wrong casts, hidden cooldowns or obscured intent | Fix spacing, labels or confirmation before shipping favorites. |
| Players remember a relationship and an action the next day | Record exactly which moments worked and preserve them. If only the art sticks, investigate the stretch after the opening. |

Do a second round with five fresh players after corrections. Then arrange longer playthroughs across all six worlds with ordinary saves. Collect a voluntary stop point, a memorable character moment, confusing routes and the strategy used at each major boss. Have at least one complete uninterrupted-progression campaign and one carryover save route before making claims about balance or the finale.


## Verification and release

### Test matrix

| Configuration | Mandatory checks |
|---|---|
| Reference emulator, 720 × 1600, 280 dpi | Reproduce all five fixtures, compare before and after screenshots and tap counts |
| Narrow phone, approximately 360 × 800 dp | Smallest common layout, text wrapping, kit, More, lower controls, boss intent |
| Tall phone with cutout and gesture navigation | Touch bounds, top insets, swipe travel, system back gesture, last ability row |
| Larger screen and three-button navigation | Cropping, wasted space, button reach, left and right hand use |
| Lower-memory physical device and representative current phone | Cold launch, repeated room changes, background return, long fights, heat, battery trend and audio transitions |
| Default, 130% and 200% text where supported | Readable controls, scrolling, no hidden required actions, no forced reduction of user text size |
| TalkBack, reduced motion, muted sound, disabled haptics, tutorials off | All required paths accessible, feedback has a visible or spoken equivalent, no duplicate focus or required precise gestures |

Record device model, Android version, build, power mode, brightness, sound and test duration. Compare like with like. Use a repeatable 20-minute route for battery and heat observations. Collect loading and transition timings on physical devices over repeated runs. Investigate sustained regressions against the baseline before widening testing. Do not infer production performance from the debug emulator.

### Existing tests and suggested additions

| Change | Extend or run | New case to add |
|---|---|---|
| Stasis | `DialogueServiceTest`, `DialogueSessionUiStateTest`, `DialogueTapInstrumentedTest` | Reused answer IDs, retry, no inherited check, successful event once |
| Kit and guidance | `OpeningEquipmentGuideTest`, `UIPromptManagerTest`, `QuestPayoutIntegrityTest`, `NovaTutorialInstrumentedTest` | Single grant, all three routes, partial kit, Later then reload, interruption during equip |
| Progress and touch | `ExplicitActionReferenceTest`, `ExplicitActionLinkInstrumentedTest`, `ExplorationNavigationInstrumentedTest` | Banner hidden under emergency, projected bounds, tap and swipe exclusivity, parity with text |
| Workshop | `OpeningNarrativeMigrationTest`, `CinematicSkipInvariantTest`, `TinkeringWorkbenchInstrumentedTest` | Both setting paths, old saves, cutoff double activation and process death |
| Encounter | `OpeningCombatRuntimeTest`, `AuthoredEncounterRuntimeTest`, `CombatActionValidationTest` | Early break, crit, victory on a refund, no-restriction route, Vantage payoff and Guard alternative |
| Combat UI | `AbilityTargetLabelTest`, `CombatFormationLayoutTest`, `CombatHeaderLayoutTest`, `CombatStatusTimingDeviceTest` | 16-skill scan, large type, actor change, canceled selection, dead target, live intent |
| Art and resume | `World2RoomArtGameplayTest`, `CinematicArtFramingTest`, `RecoveryInstrumentedTest`, `FinalePresentationTest` | Extend the room capture pattern across Worlds 3–6, Astra, homecoming and every altered state |

Use these as starting points. Existing test names do not imply the new behavior is covered or that any suite currently passes.

### Commands from the release checkout

The following commands are for the implementation phase. The Gradle task graph was checked with a dry run. This does not run the tests. Adjust the local JDK 21 and Android SDK paths if different. Set ANDROID_HOME even when a separate checkout lacks local.properties. Prefer the isolated playtest application for device flows. Verify the selected device before installing. The project’s Maestro setup can reset test data. Keep ordinary play saves out of the test session.

```sh
git status --short --branch
git rev-parse HEAD
grep 'starborn.version' gradle.properties
export ANDROID_HOME="$HOME/Library/Android/sdk"
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew --offline :app:assembleDebug :app:assemblePlaytest :gameRuntime:test
./gradlew --offline :app:testDebugUnitTest \
  --tests '*DialogueServiceTest' --tests '*DialogueSessionUiStateTest' \
  --tests '*OpeningEquipmentGuideTest' --tests '*UIPromptManagerTest' \
  --tests '*OpeningNarrativeMigrationTest' --tests '*QuestPayoutIntegrityTest' \
  --tests '*ExplicitActionReferenceTest' --tests '*CinematicSkipInvariantTest'
./gradlew --offline :app:testDebugUnitTest \
  --tests '*OpeningCombatRuntimeTest' --tests '*AuthoredEncounterRuntimeTest' \
  --tests '*CombatActionValidationTest' --tests '*AbilityTargetLabelTest'
```

For a shared runtime change, compile the desktop app and run affected desktop tests too. Resolve any intentionally changed expectations by updating the behavior contract first. Avoid deleting a test just because the intended flow changed.

```sh
./gradlew --offline :desktopApp:compileKotlin
"$HOME/Library/Android/sdk/platform-tools/adb" devices -l
# Replace the example with the dedicated test emulator shown above.
TEST_DEVICE=emulator-5554
./scripts/setup-maestro.sh --install --device "$TEST_DEVICE"
./scripts/maestro.sh --suite smoke --device "$TEST_DEVICE"
./scripts/maestro.sh --suite focused --device "$TEST_DEVICE"
./scripts/maestro.sh --suite recovery --device "$TEST_DEVICE"
./scripts/maestro.sh --suite campaign --device "$TEST_DEVICE"
```

Use `playtests/maestro/suites.json` for actual suite scope. The campaign suite is not evidence of a full six-world manual completion. Re-record any content-hashed checkpoints affected by asset or data edits. Keep the normal, continuous route separate from seeded regression tests. Inspect the wrappers if the app ID changes. In the baseline, the isolated package is `com.junewiregames.starborn.prealpha.playtest`.

**Update these flows deliberately**

- `_shared/receive_starter_kit.yaml` currently expects five item cards. Split its new assertion from the quick, manual and deferred choices. Check the resulting inventory and next quest state.
- `opening_equipment.yaml` and `opening_equipment_later.yaml` should retain coverage of both paths. Add a quick-equip flow and a partial-save resume case.
- `fun_opening_mastery.yaml` should respect the real tutorial path, both inspected and unread. Use separate tests for guided and independent victories.
- `mainquest_wake_up_call.yaml` should cover the factory preview, fast path, labeled cutoff and drag. Run a continuous path to `mainquest_the_echo.yaml`.
- `mainquest_world2_puzzles_flow.yaml` should explicitly choose a wrong answer before recovery. Assert clean prompts on the next question.
- `combat_target_prompt.yaml`, `phase4_large_text_combat.yaml` and `combat_process_recovery.yaml` should cover the new list and current targeting contract. Add Titan-specific assertions for part selection and incoming intent.

### Release checklist

- [ ] Record revision and asset manifest. Confirm package, version, correct handwritten logo, takeoff title, icon and cinematic assets. Inspect the built bundle and test an actual release-like install with the world pack available.
- [ ] Re-run focused unit, UI, save migration, campaign and recovery checks. For each red result, note whether it is a product failure, stale test, fixture mismatch or infrastructure issue. Do not present an unverified route as green.
- [ ] Verify one clean Android campaign and one upgraded-save path. Check all six world transitions, Astra access and departure, optional quest revisit, a loss and retry, final bosses, credits, postgame and New Game+ entry. Keep the existing save and version identifiers compatible.
- [ ] Record evidence for the two smallest screens, the busiest boss, a return after interruption and the ending. Confirm raw art and final in-game framing with the artist.
- [ ] Close all reproducible progression, loss-of-save, duplicate-grant and required-control failures. Document remaining lesser issues and retest dates. Do not expand scope during the final regression pass.
- [ ] Keep independent commits for dialogue, reward presentation, objective presentation, touch mapping, workshop events, encounter changes, ability UI and each world’s assets. If a change fails, revert its presentation or route independently. Preserve support for saves already written by that build.
- [ ] Prepare an internal candidate first. Record tester findings and any stop decision before wider distribution. This plan does not perform a release or authorize a store upload.

## Code map

Paths below are relative to the release checkout. Use symbol names as the durable references. Line numbers will move.

| Key | Directory |
|---|---|
| A | `app/src/main/java/com/example/starborn` |
| G | `gameRuntime/src/main/kotlin/com/example/starborn` |
| S | `shared/src/androidJvmMain/kotlin/com/example/starborn` |
| D | `app/src/main/assets` |
| W | `world_assets/src/main/assets` |

| Work | Start here |
|---|---|
| Dialogue | `G/domain/dialogue/DialogueService.kt`, `G/feature/exploration/viewmodel/ExplorationController.kt` → `buildDialogueChoices`, `A/feature/exploration/ui/DialogueOverlay.kt`, `D/dialogue.json` |
| Kit | `G/domain/tutorial/OpeningEquipmentGuide.kt`, `G/domain/prompt/UIPrompt.kt`, `G/domain/prompt/UIPromptManager.kt`, `ExplorationController` → `handleReward`, `maybeOfferOpeningEquipment`, `equipWeapon`, `equipArmor`, `A/feature/exploration/ui/UIPromptOverlay.kt` |
| Objectives | `G/domain/quest/QuestRuntimeManager.kt`, `G/feature/exploration/presentation/ExplorationNoticePolicy.kt`, `A/ui/overlay/QuestBannerOverlay.kt`, `A/ui/overlay/ProgressToastOverlay.kt`, `A/feature/exploration/ui/QuestQuickPeek.kt` |
| Touch | `A/feature/exploration/ui/ExplorationScreen.kt` → `swipeGestureModifier`, `RoomDescriptionPanel`, `CarbonRoomSetpieceControls`, `G/feature/exploration/presentation/RoomPresentation.kt`, `G/feature/exploration/presentation/RoomSetpiecePresentation.kt`, `S/ui/cinematic/CarbonCinemaComponents.kt` |
| Workshop | `D/events.json`, `D/quests.json`, `D/rooms.json`, `D/cinematics.json`, `D/dialogue.json`, `A/feature/crafting/ui/TinkeringScreen.kt`, `G/domain/session/OpeningNarrativeMigration.kt` |
| Combat | `G/feature/combat/viewmodel/helpers/CombatTutorialTracker.kt`, `G/feature/combat/presentation/CombatTutorialCopy.kt`, `G/feature/combat/viewmodel/CombatController.kt`, `G/domain/combat/CombatActionProcessor.kt`, `G/domain/combat/ElementalAffinityRules.kt`, `D/enemy_movement.json`, `D/enemies.json`, `D/skills.json` |
| Combat UI | `A/ui/dialogs/SkillsDialog.kt`, `A/feature/combat/ui/CombatScreen.kt` and its `components/CommandPalette.kt`, `components/PendingTargetRequest.kt`, `components/RosterViews.kt` and `components/EnemyInspection.kt` |
| Art and audio | `W/images/rooms`, `W/images/cinematics`, `W/audio`, `D/audio_bindings.json`, `D/audio_catalog.json`, `A/ui/background/BackgroundPainters.kt` and `resolveRoomBackground` |
| Measurement | `G/domain/telemetry/PlaytestTelemetry.kt`, `playtests/maestro`, `app/src/test`, `app/src/androidTest`, `gameRuntime/src/test` |

## Build log

Duplicate rows as needed. A build can be useful even if it causes a change of direction.

| Date / revision | Ticket | Device or fixture | Before → after | Evidence path | Decision and next check |
|---|---|---|---|---|---|
| 2026-12-11 · 1.3.147 (231) | Baseline review | Portrait emulator, F1–F5 sampled | 11 guided kit taps, one full skill card of 16, inherited stasis checks | Hold-the-Stars-Android-review.html | Reproduce on physical hardware |
| 2026-12-11 · `da717833` | B05 | Unit + Desktop compile | Reused `correct`/`wrong` inherited checks → per-line visit tracking + puzzle choice headings (`Pressure`/`Memory`/`Return ring`) | `DialogueSessionUiStateTest` | Built (automated green); verify on device |
| 2026-12-11 · `464609f2` | O01–O03 | Unit + Desktop compile | 5 item receipts + top banner → 1 structured `StarterKitCardBanner`, bottom-anchored deferred banners, 2-line slot wrap | `OpeningEquipmentGuideTest`, `UIPromptManagerTest` | Built (automated green); run F1–F2 on device |
| 2026-12-11 · `dbdd2954` | T01–T07 | Unit + Desktop compile | Static art → centered-crop `RoomTouchHotspots`, 4 trial targets, conflict-free tap/swipe, pull-down cutoff lever + debug overlay | `RoomTouchHotspotsTest` | Built (automated green); test gesture matrix on device |
| 2026-12-11 · `432b467a` | W01–W03 | Unit | Immediate bypass → playable factory sweep vs push-past-limit choice (`ms_w1_factory_sweep_seen`), atomic cutoff milestone clear | `WorkshopGovernorChoiceTest`, `DialogueServiceTest` | Built (automated green); run F3 on device |
| 2026-12-11 · `96b57432` | C01–C03 | Unit + Desktop compile | Forced loader buttons + post-kill modal → inspected clue unlocks commands, post-kill clears tutorial, `mine_landing` coolant clue + Vantage/refund test | `MineAlphaEncounterTest`, `OpeningCombatRuntimeTest`, `AuthoredEncounterRuntimeTest` | Built (automated green); run F4 on device |
| 2026-12-11 · `03994b43` | U01–U02 | Unit + Desktop compile | 1 tall card of 16 → compact 1-line header + ~50dp `CompactAbilityRow` (4+ visible), per-actor scroll state, live `IncomingThreatStrip` | `CombatIntentPresentationTest`, `AbilityTargetLabelTest` | Built (automated green); test 16-skill scan on device (U03 favorites deferred) |
| | A01–A02 | | | | Pending (World 4–6 art inventory & batches) |
| | P01–P04 | | | | Pending (human blind playtests) |

**Final decision.** Ship when a first-time player can navigate, care about Nova’s situation, make a combat decision and resume later without coaching, and when the later campaign sustains that standard. If a test fails, fix the smallest demonstrated cause and replay the same situation before adding another system.

