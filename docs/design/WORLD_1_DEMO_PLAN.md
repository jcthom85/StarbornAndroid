# Hold the Stars · World 1 demo plan

**Design proposal for The Mines** · Android first · Based on 1.3.213 (297), commit `820ca307` · Contains spoilers

## Current playable pass

This pass focuses on World 1 in the full game. Android and desktop continue through the crash into World 2. Standalone packaging and the ending screen are deferred. See the [phone checklist](../playtest/WORLD1_ACCEPTANCE_CHECKLIST.md) for the campaign path.

- **Breakfast and repair.** Jed gives one Cryo-Inductor, two Scrap Metal and one Ration Pack in three normal item cards. Starting gear stays equipped. The repair pays 80 credits, two Ration Packs and one medkit through the same card system. The lift also uses standard cards after the last radio line. The original event ID still protects older saves against repeat grants.
- **Opening.** The title uses a six-second cut of Nova’s theme. The lit bunk has a panel hotspot. The governor shows the shortfall on both routes. Skipping the factory sweep gives Nova and Jed a short exchange over the clean cut. The live switch remains untimed.
- **The colony.** The booth prints Nova’s disposal order before the choice. Optional routes leave visible changes in the yard, mess and checkpoint. The powered return board points to Side Shunt 4. Restoring the roll changes the shunt, board and Mira’s dialogue without a second payout.
- **The Fork.** The cutter and Fork use different line patterns. An optional hint follows the first mismatched dial, including when the player overshoots. Calibration tolerances stay the same.
- **The escape.** Combat hints check skill availability. A confirmed Stability break explains why Triple Burst stopped. The galleries answer Jed’s lamp. The existing campaign continues with Zeke at the wreck.
- **Still to evaluate.** Run the blind sessions below before deciding on boss timing, gear balance or a longer title. Check speaker and headphone mixing, touch placement on physical phones, older saves, alternate talent paths and accessibility. The proposed paired portrait, extra sound cues and hand-release art remain staging ideas. Store actions and campaign save transfer are outside this build.

The original design targets and proposed experiments follow. The baseline observations describe the earlier build.

## The experience worth building

A miner tries to get through a shift with all ten fingers. Her employer has already decided what her life is worth. By the time she leaves, two people have put their own lives in her hands.

**My biggest change would be to let the player experience the difference between working with Jed and working without him.** At the bench he steadies the housing while Nova fits the coil. In battle he holds an arm for her. At the lift the player finally sees a job she cannot help him finish. When Zeke takes the other side of the job, the player should recognize the partnership through what they do together.

The demo needs three moments someone can describe from memory.

1. **“I knew the cutter was unsafe. I pushed it anyway.”** The player understands what doing a safe job costs here.
2. **“I knew how to touch that thing because of what Jed taught me.”** The repair becomes the solution to an impossible problem.
3. **“I reached for Jed. Zeke was the one who answered.”** A lamp, a radio and the order of two attacks carry the relationship into the ending.

Keep the full arc through the crash. Spend the next pass on the 82 authored rooms across ten nodes, especially the few every player sees. The seven other records using World 1 backgrounds are lab and debug rooms. Freeze the room count, party roster, skill trees, boss phases and main quest count for this pass.

### Where I would spend the extra polish

| Standard | What would earn the comparison |
|---|---|
| The pressure I associate with *Citizen Sleeper* | A stranger who tries the safe sweep can explain the danger of the bypass and still understands why Nova does it. |
| The connection between battle and character I associate with *Undertale* | When the second pair wins, someone recognizes the role Jed used to play without a flashback explaining it. |
| The confidence in the player I associate with *CrossCode* | An unfamiliar person solves the last stage of the Fork and can teach someone else why the waves cancel. |

A high score is a matter of taste. These are experiences we can watch for. If the demo only gets one expensive new visual, choose the lights across the launch bay. If it only gets one systems change, give players uninterrupted time and clear feedback during the Warden’s first decision.

## Order of work

Each row is a separately reviewable change. The last column describes a reason to keep it. All times and playtest targets below are proposed starting points.

| Order | Change | Size | Evidence to keep it |
|---|---|---|---|
| 0 | Capture the current route and refresh test assumptions | Small | An unchanged build can be compared with the candidate from a fresh start. |
| 1 | Fix directions, required quest labels and interruption timing | Small–medium | A new player reaches Hank and the lift unaided. The repair scene ends without a checklist. |
| 2 | Recut the opener and stage the cutter decision | Medium | Players reach Nova sooner and can explain why they risked her hand. |
| 3 | Give Zeke a decision the player can remember, surface the lost shift and edit the descent | Medium | Players understand his risk without the detour. Those who explore get to change one detail in the colony. |
| 4 | Connect the Fork, lift, Warden and launch through play | Medium | Testers use a lesson from the workshop and notice who has the lamp. |
| 5 | Make the Warden reward intention at different input speeds | Medium–large | Players identify the threat and explain a response. Fast and deliberate play both work. |
| 6 · Deferred | Build the demo ending and verify recovery | Medium | The demo ends cleanly and the full campaign moves on normally. |
| 7 | Blind comparison, physical-phone pass and release decision | Two rounds | People voluntarily continue and can recall a specific action or relationship the next day. |

Small means a local content or presentation change. Medium includes multiple states, screens or clients. Large includes combat timing, persistence or a new interaction. If capacity is limited, cut the optional record correction and new artwork first. Preserve the playable full arc, clean guidance, readable combat and tested ending.

## 0 · Establish a trustworthy baseline

- [ ] Record an uninterrupted fresh Android run with audio and tutorials on. Also record a rushed run, a curious detour run and one resumed after a night away. Timestamp first input, bunk light, Jed, loader, cutter, disposal order, party formation, Fork, lift, Warden and crash. Count forced acknowledgments separately from dialogue advances and actual decisions.
- [ ] Use the [phone checklist](../playtest/WORLD1_ACCEPTANCE_CHECKLIST.md) and [route guide](../testing/WORLD1_PLAYTEST.md) for structure. Reconcile stale steps with the live game. New Game already equips the Mining Pistol and Flux Liner. Jed grants one damaged coil, two scrap and one ration. Normal Security Post victory opens the mine directly. Legacy recovery can still involve Boggs.
- [ ] Refresh stale automation before comparing builds. For example, the current opening Maestro flow expects old ticket text and manual starter equipment. Keep coverage for the current item grants, the loader with and without scouting, and a real guard break. Keep historical saves fixed. Generate fresh earned checkpoints separately when catalog hashes change.
- [ ] Preserve the [earlier revision evidence](HOLD_THE_STARS_9_5_PROGRESS.md). The current build restored guided commands and quest feedback. Keep the useful teaching, the themed notices, swipe dismissal, unread journal state, and the option to consult exact directions.

## 1 · Replace administrative friction with clear intentions

### What the player sees

| Point | New default | What remains available |
|---|---|---|
| First light | The room lights up. Sparks and the ticket draw attention to the panel. No confirmation that the light is on. | Quest and accessible status announce the next goal. |
| Door opens | Keep “Three repair requests. All closed. Jed’s name on the last one.” Show the movement tip once after dismissal. | The signed ticket stays in the room. |
| Shaft and bunk | One goal, “Find Jed before first cage.” Let the amber lamp guide the last turn. | An explicit route under Hint. No successive banners for reaching the shaft and finding the bunk. |
| Breakfast | Cryo-Inductor, Scrap Metal ×2 and Ration Pack use the ordinary item cards. | Inventory and journal history. |
| Loader | Keep the joint victory portrait and spoils. Let the disabled loader and Mira’s arrival show what changed. | Move the extra collapse narration into the yard description. |
| Repair | Keep the craft result. Show “Test the cutter under load” once when control returns. | Record the automatic strap and repair steps in the journal. |
| Surge aftermath | Let Jed finish. Pay out through the normal pickup cards and give the next direction. | The full task history stays in Details. |
| Fork and lift | Give the cinematic and conversation exclusive use of the screen. Defer notices to the next playable moment. | Preserve grants, objective history, tutorial access and journal indicators. |

**Pickup rule.** Keep the three standard item cards after breakfast. Show credits, rations and the medkit through the normal pickup flow after the repair. Preserve item art, counts, order and restart behavior. Quest progress can wait for the cards to close.

Use [OpeningGuidance.kt](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/quest/OpeningGuidance.kt) and quest presentation to separate what gets recorded from what needs a banner. Coalesce by current quest and scene. Retire a stale route notice on travel, retain claimable rewards, and keep a readable record of any suppressed payout. The existing presentation queue survives combat and hubs. Avoid globally flushing it. If a player leaves immediately, they must still get their items exactly once. Verify the first quest’s 80 credits, two rations and one medkit. A reward from the bench should never first appear at Hank’s counter.

### Prevent the first wrong turn

Use an in-world line from Jed, “Back through the shutter, kid. Hank’s on the far side of the yard.” Show these directions through the tracked goal or exact hint, evaluated from the current room.

| Player location | Direction |
|---|---|
| Jed’s Shutter | “South to the Scrap Yard. Cross west to the Shift Queue.” |
| Scrap Yard | “West to the Shift Queue, then north to Hank.” |
| Shift Queue | “North to the Search Bay.” |
| Search Bay | “Show Hank your badge.” Then “Zeke’s Booth is east.” |
| Loft, market or a detour | Route to the next reachable landmark using discovered exits. Avoid repeating directions that begin inside the workshop. |

**Heavy Lifting.** Keep the stable ID `w1_sq03`. In [QuestJournalGrouping.kt](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/presentation/QuestJournalGrouping.kt), treat it as required for presentation. Display “The Echo · Release the lift clamp” when tracked. Keep the optional Loading Dock practice visibly separate. Check quick peek, active lists, detail, completion history and both clients. Keep reward/AP classification untouched.

On the normal victory, show the westward route from Security Post through Customer Service and the lobby, then north at the elevator. Preserve the map reveal and descent. Rewrite recovery-only “Training’s logged” as “Clamp’s green. I never saw you.” Keep alternate eligibility and unlock triggers. Test a prior drill, a first visit, reload between fights and a player who never goes back to Boggs.

## 2 · Make the first ten minutes belong to Nova

### Title, prologue and bunk

**Prototype a six-second title coda.** Keep the breach, upward signal, answering point of light, downward seal and Orion’s face. At the stasis cut, carry a breath of silence into the stars. Bring the lettering up by 1.5 seconds, hold it legibly through 4.5, then dissolve to the bunk. Match the last gold point to the amber switch. The first input in the bunk should work the instant the switch becomes legible.

The current 29.2-second wordmark is scored to a musical crest around 20 seconds and has an 8.2-second fade. Recut the cue and fade together. Try carrying the tail quietly into the bunk, then make room for the electrical buzz. Keep the full arrangement for the menu or credits if it fits. Check [cinematics.json](../../app/src/main/assets/cinematics.json), the animated title in `ExplorationScreen.kt`, audio bindings and desktop behavior. Test natural finish, hold-to-skip, muted audio and return from background. If shortening it loses the emotional lift, compare a ten-second musical edit.

**Teach one visual rule.** The first lamp, cargo netting and lever already support touches in the art. Give the door control an equally recognizable placement and tap region using [RoomTouchHotspots.kt](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/presentation/RoomTouchHotspots.kt). Confirm the panel is visibly drawn in each crop before activating it. If it is off-screen, revise that patch of the illustration or anchor the action to the visible door edge. Preserve text links and the movement arrows. Test an actual tap where a stranger thinks the panel is. Leave the bird optional and protect its World 6 callback.

### Jed and the loader

Keep breakfast, the chair that bites and the diagnostic strip’s “SAFETY GOVERNOR BYPASSED.” Let this be the first evidence of what happens when somebody ignores the limit. Do not explain the parallel yet.

- **Scouted** — shorten the briefing to “Jed can pin the arm. The relay’s yours.” Keep Shock visible on the enemy panel.
- **Unscouted** — retain Inspect and a concise cue to find the exposed part. An inspection inside battle should preserve the turn and stay distinct from reading the strip.
- **First fight** — keep the real character, Abilities and target controls. One prompt per action. If the highlighted command already names the skill, use the banner to tell the player why. Preserve the two portraits and the victory line.
- **Next fight together** — at Security Post, teach Hydraulic Kick, then return control as soon as the shield falls. Give Zeke an opportunity to act freely. Offer a hint after an ineffective choice or on request. Never strand a player if the hit already killed the Bulwark.

### Make the cost of safe work visible at the governor

Preserve the safe sweep, the direct bypass and the option to step away. Both paths eventually lead to the surge. Be honest about Nova’s limited choices and let the route she takes change the conversation.

> **Factory sweep**\
> Seam recovered 88%\
> Shortfall charged to operator
>
> **Bypass governor · 87 kHz**\
> Safety stop disabled

Use a meter stopping just short of the quota mark. After a safe preview, leave the uncut section visible and let the player see Jed watching the dial. Suggested replacement lines follow.

> **Nova** “That last strip comes out of my pay.”\
> **Jed** “I know.”\
> *He moves his hand closer to the breaker.*

If Nova goes straight to bypass, try a different response.

> **Jed** “You’ve done this before.”\
> **Nova** “Every shift.”

Use the existing factory-sweep milestone. Let the safe version keep Jed’s instruction to pull the red lever. For a direct bypass, keep the red handle in frame and retain Jed’s live callout. The readout previews a payroll consequence, so leave the credit balance alone. Do not give a better reward for taking a risk. Keep the untimed lever, drag, tap and alternate button. The player has to cut the power. Let the machinery stop, leave the blue conduit alive, and give it the existing quiet beat. Preserve the option to repair in the yard, step away, reload under load and finish once.

**Why this matters.** The player just saw a machine with its safety governor bypassed. Now the colony is paying Nova to do the same thing. This is the scene I would put in the trailer.

## 3 · Make the colony worth leaving and worth missing

### Shift Clearance

Hank should still look away. Let the reader go red and let him refuse to read the file. Keep the printer gag. Zeke has been fixing little problems like this for years. Preserve Vale’s countersignature on the disposal order and Thorne’s pay freeze at Logistics for later continuity. Give the player one central thought per screen.

> **Zeke** “Mandatory retirement.”\
> *His thumb stops on the paper.*\
> **Zeke** “Disposition… recycle. Nova, don’t put your badge back in.”

Put the Compliance stamp, Vale’s name and the liability calculation on the form where they can be read. If the form needs new art, use the existing dialogue surface for the stamped line first. Cut the three answers down to fit ordinary phone text. Retain their choice IDs, milestone triggers, music and pod callbacks.

| Attitude | Proposed answer | Payoff to retain |
|---|---|---|
| Protect him | “Breathe. Say I reached through and hit Enter.” | The glass makes her alibi ridiculous. He helps anyway. |
| Challenge him | “How many of these have you stamped, Zeke?” | “Too many.” The lost shift later gives this a number. |
| Make him laugh | “Blame the wiring. They forged the repairs.” | For fifteen minutes Nova is an infrastructure fault. |

On returning control, show one immediate goal. Let Zeke supply the reason to move and the journal carry the turns. The player should be able to say what he just risked before he puts on the Shock Fists.

### Optional work with visible consequences

| Route | Exact edit | Keep optional |
|---|---|---|
| Scavenger’s Stash | On the next crossing of the yard, foreground the existing changed state in the first sentence. Use Mira or the environment once. Keep early cache discovery and hand-in. | No forced return through the yard. |
| System Flush | Establish Pam’s wet rag and the disinfectant before the repair. Afterward, let the sound of cooking and a clear grille lead. Test whether a returning player notices without a “world changed” banner. | No extra turn-in after Doc. |
| Protocol Override | Echo the isolated-output symbol or wording on the emergency ordnance rack at Checkpoint B. Let Zeke recognize the spoof when it works. | Ordinary checkpoint combat and supplies remain viable. |
| Cart vault | Show the switch position, intended impact and actual new west passage consistently. Use the diagram’s vent shape again in Warden Inspect. | No mandatory detour for intel. |
| The Lost Shift | Give the player a reason to turn around at the breaker and a way to acknowledge the missing crew. | No compulsory read, backtrack or extra combat. |

### The Lost Shift is the one side story I would expand

Mira already mentions Side Shunt 4. On the main route that instruction can be forgotten by the time the power comes back. The quest itself starts inside the powered shunt. Give curiosity a second chance.

1. On the first successful breaker activation, keep the conveyor’s heavy treads. After the noise settles, flash a return lamp **behind** Nova. “On the dead board, one line comes back. 4-C · LIFT REQUEST PENDING.” Use a single dry relay click. Make the line readable without sound. Repeated power events must not replay the reveal.
2. For players who inspect, offer “South to Main Tunnel Alpha, then east.” Keep the conveyor route obvious. Returning to Alpha after clearing the borers should show the lit side passage and remove any stale description of two circling creatures.
3. Preserve the log and the admission “I stamped all twelve before lunch because my queue was backing up.” Cut the final slogan. Let the last sentence be “Twelve families.” Leave room for the player to form an opinion.
4. **Prototype one optional action on the datapad.** Zeke turns it toward Nova. “I can put their names back on the local board.” Offer **Restore the roll** beside the ordinary exit. Make a local copy and leave the original evidence intact. No morality score or speech follows.
5. When restored, the junction reads “4-C · 12 CLOCKED IN · LIFT NEVER SENT.” If the player returns to Mira, she reads a name before the existing response. The correction cannot guarantee compensation or rescue. Keep the same XP, item and quest outcome either way. Keep the pad available after leaving if the player deferred.

**Implementation boundary.** Keep `w1_sq05_read_datapad` as the sole owner of rewards. Give the optional local correction a separate persisted flag and room presentation, independent of the existing completed interaction gate. No new inventory item. On existing completed saves, offer the optional action on a revisit. If this adds too much writing or QA, ship steps 1–3. This is the first feature to prototype with plain text.

### Edit the descent like a sequence of shots

Keep the pressure patrol and existing topology. On the direct route from Cavern Junction to the Heart there are nine moves. From the threshold onward the change in each room should be perceptible before opening any menu.

| Room | Give this room one job |
|---|---|
| Conveyor → Sifter → Shoring | Let approaching treads inform the decision to move, fight or rest. Keep a visual threat cue. Fade the industrial bed at Shoring. |
| Threshold | Dominion tape ends at a clean seam. Retain one description of the seam across arrival text and room prose. |
| Slope | Pull the eye down to a solitary pillar. Give the direction change a clear landmark. |
| Antechamber | The work light dies. Leave one line of prose and let the darkness do the rest. |
| Geometric Gap | Show a physical impossibility. “The drill bit lies worn flat. The stone beneath it hasn’t a scratch.” |
| Silent Walkway | Remove footsteps here only. Let Nova notice the cutter vibrating in her hand. Keep exits and accessibility cues available. |
| The Heart | Put the workshop’s gold trace beside the unfamiliar cyan one. The player should recognize their equipment before reading instructions. |

## 4 · Let Nova work without Jed

### Counter-tuning and the Fork

Keep the current three steps, targets and tolerances for the first pass. The visual match should work even for somebody who forgot the numbers. Memory should make it satisfying and faster.

- **Pulse.** Label the moving gold trace with the same cutter marking used at the bench. Let the player line up the peaks. Once locked, echo the workshop readout at 87 kHz.
- **Cooling.** Match heights and bring back the 68% cold-loop mark. Preserve the forgiving lock range. Keep it untimed. The Android panel supplies its own instructions. Update the catalog fallback to “Steady the cutter. Quiet the return.” so any client using it avoids implying a countdown.
- **Ground.** Let the player watch the combined trace flatten at opposition. Change “Engage handshake” to **Hold phase**. Reserve the grounding slide for the next shot.
- **Assistance.** Keep the existing instructions and numeric controls available. Distinguish traces with line pattern and labels as well as color. Add a contextual hint after two missed reversals or on request, such as “The gold peaks are closer together. Lower the sweep.” Derive the direction from actual values. Test the full panel muted with motion reduced.
- **Resolution.** Let “I held my breath. That second beat kept going” land before the Harmony cut. Preserve the spent coil, Fork, skill, changed room and escape triggers on completion. Briefly show “Blast Wave · Breaks Guard across the group” when the player next has control. Put cooldown and Stun details in Abilities. Avoid two unlock notices for one ability.

Keep the [signal model](../../shared/src/commonMain/kotlin/com/example/starborn/shared/puzzle/CounterTuneSignal.kt) and [panel](../../shared/src/commonMain/kotlin/com/example/starborn/shared/puzzle/CounterTunePanel.kt) in agreement. Validate leaving on each step, reload, direct solution, entering the tolerance band from either side and finishing the cinematic by skip.

### Escape, the lift and the first battle without Jed in reach

**Give each encounter a different question.** In Alpha, show why Shock is a poor default against burrowing enemies and let the repaired cutter’s Cryo Vent matter. At the Cargo Lift, frame the Bulwark and buoy together so Blast Wave is an attractive answer. At Checkpoint B, emphasize the support drone’s imminent action so a precise Shock hit competes with another area attack. Preserve the option to use the same effective tool twice. Measure whether people can explain their target. Keep the service recess for recovery.

**Make room for the farewell.** Preserve the failed wedge, spare wrench exchange, three breakfast callbacks, three farewells and the handoff of Jed’s lamp to Zeke. Keep “Go, Nova. Let me get you this far.” Give the shutters their own sound, then let the player decide when to hold the radio. Keep “I’m here. Look for my light.” The lamp should be visible before Zeke’s next line. Test the lantern’s actual crop on short and tall screens.

Do not run a quest recap, supply card, Level Up panel or AP tutorial over the weight of that exchange. The scene completion still grants the Chime and supplies and opens the route. Present the next goal as a short direction when control returns. Verify skip, close and resume before the radio, after the reply and before the next fight. Avoid a fake “save Jed” choice or any confirmation of his fate.

**Give the Warden’s threat a witness.** He says the people watching must see what happens when somebody walks out. After the hatch opens, have Zeke raise Jed’s lamp. One tiny amber light answers across the bay. Then two more. Keep the lamps still in reduced-motion mode and describe them in the room text. No speech, achievement or extra quest. The purpose is to show that other workers witnessed an escape. Place this on the hatch opening or launch path so entering the Pod Core directly also works. Use a static background variant first. Cut the effect if players mistake it for enemy fire or think Jed has signaled his survival.

## 5 · Turn the Iron Warden into a test of partnership

### What the current fight tells us

The existing fight has two skill orders, a persistent target warning, contextual hints, Inspect, mechanical diagrams and rewards for prior scouting. Keep them. The open question is whether a new player can see the consequence of their action before the next event competes for attention.

In the review, one earned main-route save at level 4 with starter gear, unspent AP, no vent intel and no healing produced the following controller results. Each group reused seeds 1–30. The script waited before selecting a ready character and then chose Attack immediately.

| Wait | Wins | Runs with a knockout | Runs where Triple Burst fired | Mean incoming damage |
|---|---:|---:|---:|---:|
| Immediate | 30/30 | 0 | 2/30 | 190 |
| 0.75 seconds | 30/30 | 2 | 24/30 | 262 |
| 1.5 seconds | 28/30 | 6 | 29/30 | 332 |
| 3 seconds | 27/30 | 5 | 30/30 | 319 |

With medkits below 35% health the same basic attack policy won every timing group. In a separate immediate-input comparison without healing, vent attempts averaged 116 damage taken and wedge attempts 110. The expected effects triggered 28 and 26 times respectively. These are automated observations from one starting state. A missing shot could mean successful disruption, a phase transition or another cause. Establish which before tuning.

### What the new timing runs show

The timing test now plays both routes from a fresh start, takes a save at the Warden and restores it before each fight. It runs seeds 1 through 30, waiting before selecting a ready portrait. The figures below use basic attacks with no healing. Each row covers 30 fights per route.

| Wait | Main route first lock broken | Main route wins | Completionist first lock broken | Completionist wins |
|---|---:|---:|---:|---:|
| Immediate | 30 | 30 | 30 | 30 |
| 0.75 s | 22 | 30 | 22 | 30 |
| 1.50 s | 16 | 28 | 23 | 30 |
| 3.00 s | 3 | 27 | 4 | 30 |

Every remaining first lock in these groups fired. Later locks can still fire after an early break. With medkits below 35% health both routes won every timing group. The timing test covers 480 fights. The separate 72-fight comparison covers six command plans with and without scouting. All twelve planned vents stopped the shot. Ten of twelve reverse orders left a burst to face. Two broke Stability first.

**Decision.** Explain the break and retain the current numbers. Check whether a first-time player knows why the shot disappeared and whether slower players discover Guard or healing. The clock measures command delays. It cannot tell us whether the player noticed Zeke.

Run `LegalRouteCampaignRunnerTest.wardenTimingAndHealingFromEarnedLaunchSave` and `wardenLockOnComparison` to reproduce the tables. The reports are `warden-timing.csv` and `warden.csv` under `app/build/reports/authored-encounters`. The first-lock classification uses preparation, combat log and break state. The command count measures actions selected while that lock was present.

### Three experiments, in order

**A · Make outcomes legible with current balance.** During the first shielded lock, put the actual target and attack first in the existing notice. Use the existing mark-aware second line. When both skills are available, lead with “Zeke first stops the burst. Nova first opens a gap.” Keep the skill names accessible in the drawer and Inspect. Only offer the pair when both are alive, usable and can act in time. Otherwise name the available defense. Never hide the target behind a perk tip.

| Outcome | Readable result | Response in the art or audio |
|---|---|---|
| Zeke’s Shatter Blow → Nova’s Arc Tether | “Burst stopped. Shield held.” | Existing vent diagram, pressure release, targeting tone cuts out. |
| Nova’s Arc Tether → Zeke’s Shatter Blow | “Weaker burst. One hit through.” | Existing wedge diagram. Mark the shield seam until consumed or invalidated. |
| Stability reaches zero before the shot | “Stability broken. Burst interrupted.” | Only if the combat log confirms cancellation. Give ordinary attacks credit when earned. |
| Guard | Show actual damage prevented for the targeted actor. | Retain impact and the protected portrait. |
| Overclock cancels a preparation | Show the phase change and loss of protection. | Retire the old target and combo tip immediately. |

For the first successful coordinated response, reuse the small paired portrait treatment from the loader victory, in the existing feedback slot after the urgent signal clears. Jed’s fight said he pinned the arm so Nova could hit the relay. This time let Zeke say “I’ve got it. Go.” Cut the line if there is no safe place for it. Keep the mechanical outcome legible in reduced motion.

**B · Make time available to think.** Teach once in the earlier duo fight that selecting a ready portrait pauses the gauges while choosing a command. First check whether testers understand that without extra copy. If fewer than six of eight see who is targeted, prototype a single 0.8-second first-lock reading interval that pauses both teams’ gauges. Accept an immediate tap and end that interval on selection. Use the existing pause ownership and never advance the lock during inspection, backgrounding or a blocked tutorial. Test it independently from damage tuning. This is a readability experiment, not a fix for fast players interrupting attacks.

**C · Tune only after logging why shots disappear.** If rapid basic hits consistently erase the decision through incidental Stability breaks and players cannot explain why, test a local 0.8 multiplier to basic-attack Stability damage only during the first active shielded duo lock. Preserve HP damage, criticals, all skills, intel, Guard and every other encounter. If failures are primarily phase changes, drop the multiplier experiment. Instead test beginning the visible target warning at shield deployment once a valid target is committed. Never display a speculative target. Keep a clever early break satisfying. Never force the gun to fire or grant temporary invulnerability.

**Decision rule.** Prefer A alone if players understand the fight. Keep B only if it improves target recognition. Keep C only if it produces more intentional responses without penalizing ordinary slow play. Compare identical seeds and gear. Flag any new wipe on a previously reliable Guard or combo route for review. Do not tune to a fixed loss rate.

### Balance test matrix

- [ ] Add an enduring test variant beside `LegalRouteCampaignRunnerTest.wardenLockOnComparison`. Capture the main route immediately before the encounter. Compare it to the earned completionist save, then both starter talent paths, unspent AP, scouted and unscouted. Keep a separate legacy solo victory recovery test.
- [ ] Compare Attack, Guard, vent, wedge, late input and missing the first window. For timing comparisons, vary only ready-to-selection delay. Repeat with healing off and on. Log each preparation, target, actual action opportunities, cancellation reason, remaining HP, crew KOs, recovery turns, items used, wedge consumption and total turns.
- [ ] Run `WardenLockOnInstrumentedTest` and extend it to cover a cooldown, a premature ordinary break, a stale mark, large text and reduced motion. Verify the current diagram remains visible when the drawer opens and that a weaker burst still fires when it should.
- [ ] Check active combat on a physical phone with a thumb, sound off and normal reading time. Simulated input delays do not model attention, Android frame pacing or a player learning the controls.

Start in [CombatIntentPresentation.kt](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/presentation/CombatIntentPresentation.kt), [WardenLockOn.kt](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/WardenLockOn.kt), `CombatController.kt`, `CombatActionProcessor.kt` and `WardenSignal.kt`. Separate presentation changes from combat-rule commits. Recheck desktop whenever a shared rule changes.

### Progression and supplies

The main and completionist tests both reached the crash with eight AP. The main-route boss snapshot had seven medkits and fourteen rations. These figures justify a spending test before any economy change. Leave the first tuning build’s item counts, drop rates, costs and AP intact.

Keep the existing [Nova progression tutorial](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/tutorial/NovaProgressionTutorial.kt). Condense the first decision to “Grounded Wire · Arc Tether deals 20% more Stability damage” and “Quiet Steps · +3 Speed.” Keep “Save AP” obvious and avoid implying exclusive branches or guaranteed first action. Let the existing first-use feedback show up outside urgent enemy warnings. Ask a player what changed. If bought perks are invisible, improve attribution before increasing power. If no one spends healing items, compare a smaller duplicate ration pickup at Checkpoint B, provided the detour and no-shop paths still recover. Avoid reducing healing and strengthening the Warden in the same test.

### Art, sound and phone finish

Use a single visual reference sheet with Nova, Jed and Zeke in their room portraits, battle portraits and cinematic close-ups. Check hair, clothing, gloves, apparent age, lamp shape, cutter grip and Chime scale side by side. The highest priority cuts are the workshop portrait to the live lever, the lift to the lantern reunion, and the pod to the wreck. Fix a discontinuity where the eye lands first. Keep the existing portrait style and distinguish the mechanical title type from the quieter dialogue typography.

| Transition | Sound direction | Muted or reduced-effects equivalent |
|---|---|---|
| Lab to bunk | Let the last note give way to the bedside switch and electrical fault. | The switch catches amber light. A steady arc marks the panel. |
| Workshop cutoff | Remove motor and fan together. Leave a low return under the next line. | The handle stays down while the conduit stays blue. |
| Ticket to disposal file | Repeat the badge reader’s sound once at the form, then cut the office chatter. | Hold the red status long enough to read, with the word “Rejected.” |
| Lift to radio | Let the shutters finish before the radio carrier. Check the farewell track for an accidental restart across dialogue and cinematic cues. | Show the carrier connected and Zeke’s lamp in the next shot. |
| Warden to pod | Let the threat tone end with the encounter. Give the workers’ lamps space before the launch theme. | Static lights remain visible without flashing. |
| Crash to water | End the impact tail before Zeke asks for Nova. Test intelligibility at low phone volume. | Retain the cockpit heading and waterline in frame. |

Capture the baseline and candidate at default text, 130% and 145%, with enlarged targets and the system bars present. Check the booth’s third answer, overlapping room links, the lever and its alternative, Fork controls, boss target, end card and save errors. Record cold launch, room loads and return from combat on a lower-end phone as well as the reference phone. Investigate blank frames, lost inputs and large hitches before adding more effects. The previous review did not audition the mix or measure physical-phone performance.

## 6 · Future standalone demo ending (deferred)

### Final sequence

1. **After the Warden.** Keep victory legible, open the hatch and let the workers answer the lamp. Make the second Zeke interaction feel physically different. At the hatch the two lift together. At the controls, Nova has to let go.
2. **The Chime.** Keep “I’ve got it, Nova. You can let go.” Hold on Nova’s hand. Use the existing player advance on “Give me a second” as the release. A small change in the image on that tap is enough. Never require a timed release. Let the booth reply return in Zeke’s voice. Preserve the existing splicing trigger and manual launch.
3. **Crash.** Keep the heading that ignores Zeke’s steering, the damaged stabilizer and the hold to brace together. Let the sound narrow to the cabin on impact, then cut to water. Use the prologue’s Sector 9 typography for the place name. Avoid a lore explanation.
4. **One last input.** Reveal the crash site. Let the player tap Zeke and hear the existing four lines from `zeke_w2_crash_1` through `_4`. His “You saw that, right?” and Nova’s “I saw” are the resolution. On the console, repeat the opening signal image once. Leave its sender unknown.
5. **End card.** Hold the wreck and glow-water as the background. “Hold the Stars” and “End of demo” are enough. Offer a verified platform action if one exists, plus Return to title and Replay ending. Avoid revealing the other worlds or advertising unsupported save transfer. Let the player dismiss immediately.

### Keep demo behavior separate from the campaign

The current game completes `w1_mq05`, warps to `sector9_crash_site`, and activates `w2_mq01`. Preserve that sequence. Introduce an explicit World 1 demo build or session setting, default off. Keep it independent of debug tools and the normal campaign. Scope the demo stop to this setting. Use an isolated save namespace while transfer policy is undecided.

| State | Demo behavior | Recovery check |
|---|---|---|
| Launch pending | Preserve current cinematic completion ownership. | Skip, kill or resume without a second Chime use, XP grant or warp. |
| Crash reached, `check_on_zeke` incomplete | Allow Zeke, settings, saving and exit. Suppress later quest popups, travel, map shortcuts and console activation. | Reload at the wreck. If the conversation is interrupted, offer it again. |
| Zeke checked | Save the completed state after his last line has closed. Offer the end card. | Reload returns to the card. Replay is presentation only. A failed save offers retry and preserves the prior good save. |
| Full build | Normal World 2 travel, console and quest progression. | Verify a fresh campaign, a restored prelaunch save, and a post-crash save. No demo controls appear. |

Guard progression in the route/action layer as well as the UI. Never infer demo mode from the crash room alone. If transfer is later supported, resume at the correct console objective with both characters and the same inventory. Verify transfer before promising it.

## 7 · Make the release decision with strangers

**Round one.** Recruit eight unfamiliar players. Give four the baseline and four the first revision, split by phone habits and story-RPG familiarity. Say only “Play until you’d normally stop.” Let them quit. Watch the first wrong turn, where the phone gets put down, which messages are skipped, what they inspect without prompting and whether they return. Record help requests. Save questions until a natural break. Four per group can expose misunderstandings. Treat conversion rates as unknown.

**Round two.** Give eight different people the best candidate. Include a small phone, enlarged type, reduced motion and at least two muted runs. Offer a natural break after the workshop. Offer actual additional play at the end using a separate full-build session if available. Count voluntary behavior separately from stated interest. Ask again the following day without showing pictures.

| Question asked after play | Working target for eight fresh starts |
|---|---|
| “Why did you use the unsafe setting?” | At least six mention the quota or pay without being given those words. |
| “Where did you lose the route?” | At least seven reach Hank unaided. No repeated misunderstanding of the lift clamp. |
| “What was Zeke risking?” | At least six can name a personal cost. At least three find Side Shunt 4 without being sent there by the tester. |
| “How did you quiet the Fork?” | At least six solve unaided and at least four connect a step to the workshop. |
| “What did the Warden try to do? How did you respond?” | At least six can name a target or threat and explain one deliberate response. |
| “What would you tell a friend happened?” | At least five remember a specific action, relationship or image the next day. Listen for the lever, spare, lamp or shaking hands. |
| “Would you like to stop here or keep playing?” | At least five actually choose more play when it is available. Record how many reached the offer. |

Use these as editorial thresholds. Count early exits, distinguish “never reached” from “couldn’t solve,” and keep raw observations beside every count. If players remember Jed but cannot explain why Nova bypassed the limit, edit the console. If they remember a long tutorial but no one remembers the victory, cut interruptions. If the Warden is easy and people can explain how they outplayed him, keep the win.

**Release checks.** No known progression dead ends, duplicate grants, lost saves, stuck combat input or escape past the demo cutoff. Run both production controller routes, refreshed smoke/campaign/focused/recovery flows on the isolated playtest app, and demo-specific stop/resume cases. Test the loudest combat, quietest dialogue and prologue-to-bunk transition on speaker and headphones. Verify one-handed controls, screen reader labels, scaled text, color-independent puzzle cues and interruption recovery. Run desktop smoke checks for shared changes. Record omissions explicitly. A passing route does not resolve an unreadable phone screen.

## First development session

**First pass in the working tree.** Breakfast and the workshop use normal pickups. Shift Clearance follows the current room. Heavy Lifting keeps its original save ID and now appears as main story on Android. The [workshop and launch storyboard](WORLD_1_STORYBOARD.md) shows what is playable and what remains a proposal. Preserve the original plan above as the baseline for comparison.

**Evidence so far.** An Android emulator run from New Game with the prologue skipped reached Zeke via the scouted loader, direct bypass and a deliberate detour into the loft. The safe sweep was checked separately from an earlier save. The main and completionist controller routes reached the crash site. The physical phone, sound, uninterrupted recordings and blind-player checks are still open.

1. Capture the unchanged workshop-to-Hank flow and the first Warden warning.
2. Fix the first south turn and the required clamp label. Add route and journal assertions.
3. Keep normal pickups, journal history and return-from-combat tests.
4. Play from New Game through Zeke without touching a debug shortcut. Count interruptions and compare the two recordings.
5. Storyboard the governor and the answering lamps against existing art. Use temporary stills before commissioning any replacements.

**Stop adding work when the chapter delivers its promise.** I want a player to see Zeke’s light, understand why it matters, and reach for the next scene without a prompt.
