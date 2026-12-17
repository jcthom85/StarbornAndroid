# Hold the Stars · 9.5 revision progress

[Design plan and acceptance criteria](HOLD_THE_STARS_FROM_8_TO_9_5.md) · Starting point `3bd4f6f7`, Android 1.3.196 · 16 December 2026

## Resume here

Android **1.3.199 (283)** includes Phase E. The preceding 1.3.198 build is the compatibility baseline for the heist and the Source. Keep the original 1.3.196 opening fixtures and the 1.3.198 saves fixed.

**Internal Testing · 1.3.200 (284) · `38e2a853`** · Installed on Pixel 8a as an in-place playtest update. Google Play accepted and committed version 284 to Internal Testing. [Pixel review guide](PHASE_G_PIXEL_REVIEW.md) · [Phase G evidence](#g--journeys-and-release-review).

## A · baseline and reproducibility

- Reproduced the three original failures on the pre-change APK. The title fixture expected a text label on a gear icon, the menu expected Skills after it was renamed Abilities, and the finale waited for a continuously recomposing combat screen.
- The checks now use the gear’s accessibility label, the current menu label and controlled animation time. The finale and Avatar tests invoke the real banner reducer with queued recovery actions. Those old actions no longer occur in the authored rotations. The tests check presentation and Link’s actual healing targets. They make no claim about boss balance.
- [Six baseline saves](../../app/src/androidTest/assets/opening196/) are production-format slots earned by the campaign harness on 1.3.196. They belong to the test APK. Keep them fixed as a compatibility check. `OpeningRevisionInstrumentedTest` loads them via Android services, checks inventory, task history, journal surfaces and breaker availability, then reloads slot 1 to catch stale progress.

| Slot | Starting state | Expected on load |
| --- | --- | --- |
| 1 | Jed’s bunk after breakfast | One damaged coil, two scrap, a ration and no item modal |
| 2 | Yard, loader defeated without reading its strip | Route north is open |
| 3 | Early field repair in the yard | Functional coil retained, no second repair needed |
| 4 | Bench before governor choice | No cutoff instruction |
| 5 | Factory sweep, stepped back | Preview available, no commitment |
| 6 | Test under load | Cut the power, no countdown |

## B · Wake Up Call

| Beat | What changed | Emulator evidence |
| --- | --- | --- |
| Prologue and bunk | Preserved the two gesture directions. Orion’s release uses the stasis latch in reverse. The 1.181-second launch cue already has a 2.8-second caption-free step. The panel leaves a signed ticket in the room. Jed identifies the forgery. | [Seal](opening-9-5/after-latch.jpg) · [Release](opening-9-5/after-latch-1.jpg) · [Ticket](opening-9-5/after-ticket.jpg) |
| Guidance | The shared quest projection covers summaries, detail, progress banners and restored sessions. All thirteen engine tasks are retained. Active cards show current work, details preserve history and the loader options appear together in the yard. Hint leads to exact directions and an opt-in persistent preference. | [Old journal](opening-9-5/baseline-journal.jpg) · [New journal](opening-9-5/after-journal-new.jpg) · [History](opening-9-5/after-history.jpg) |
| Navigation and kit | Side exits share a stable height, clamped for the HUD. The west lamp marks Jed’s bunk. Breakfast choices and the optional carving remain. Three required item acknowledgments became zero. The strip opens inventory and fades after eight seconds. | [Lamp](opening-9-5/after-lamp.jpg) · [Old cards](opening-9-5/baseline-kit.jpg) · [Strip](opening-9-5/after-strip.jpg) |
| Loader | The strip marks the damaged relay on the loader sprite. With reduced effects the mark stays still. Inspect remains available during the partner commands. After Engage, tap Jed, Prybar Pin, Nova, Arc Tether. The target is validated again on press. Abilities and explicit targeting still work. | [Diagnostic](opening-9-5/after-diagnostic.jpg) · [Inspect available](opening-9-5/after-inspect-ready.jpg) · [Clue](opening-9-5/after-inspect-final.jpg) · [Pin](opening-9-5/after-pin.jpg) · [Tether](opening-9-5/after-arc.jpg) |
| Workshop | The bench opens the recipe with the coil and scrap selected. Manual assembly and Quick Craft remain. Crafting grants Cryo Vent. Fitting is gated to the workshop and uses the same event when bringing a field repair back. | [Selected parts](opening-9-5/after-prefill.jpg) · [Result](opening-9-5/after-result.jpg) |
| Governor and surge | The console shows the 12% shortfall and pay deduction once at the decision. A factory sweep shows where the lever is. Both choices lead to the same untimed control once under load. The room action and lever both cut power. The buried seal holds for an extra 1.8 seconds before completion. | [Live breaker](opening-9-5/after-breaker.jpg) · [Quiet beat](opening-9-5/after-quiet.jpg) |

The direct commands are deliberately limited to the single Faulted Loader and these two attacks. General favorite configuration, other enemy formations, partner animation work and the Warden prototype remain separate combat work. The activation rules live in `CombatController`. The journal rules live in `OpeningGuidance.kt`. The two clients share the quest projection, saved hint setting, kit strip, stasis latch and craft result. The lamp, relay animation and lever gesture are Android-specific.

### Breaker follow-up

Jed teaches the motion during the optional factory sweep. The live cue is “Nova! The red lever!” on both clients. The regular room stays unchanged. Android accepts a drag or tap directly on the handle in the illustrated close-up. The old touch outline, floating instruction and second handle are gone. At rest the edge and amber indicator catch the light. Their intensity stays constant with reduced motion or flashes disabled. The lights dim as you drag. The arm changes position across the cut between the two painted panels. Moving a separate cutout left a visible patch on the wall, so that experiment was removed. A partial pull releases without committing. A full pull, a tap on the handle and the accessible button all invoke the existing cutoff action. The mechanical cue now coincides with a brief blackout in the first reaction shot. Disabling flashes skips that dark interval.

Keep [the factory preview](opening-9-5/after-factory.jpg), [live prompt](opening-9-5/after-breaker.jpg), [partial pull](opening-9-5/after-held.jpg), [power off](opening-9-5/after-pull.jpg) and [145% text](opening-9-5/after-large-final.jpg) together when reviewing. The touch area and lamp in `RoomTouchHotspotLayer.kt` are registered to this particular illustration. Recheck the drag if the art or crop changes. The device tests start from the production-format under-load save.

### Opening follow-up · 17 December

- **Loader.** Reading [the strip](opening-9-5/after-diagnostic.jpg) before combat now puts Shock on the enemy panel immediately. Compare the [scouted briefing](opening-9-5/after-scouted.jpg) and [first command](opening-9-5/after-pin.jpg) with the [unscouted briefing](opening-9-5/after-unscouted.jpg) and [unknown affinity](opening-9-5/after-inspect-ready.jpg). [Inspect](opening-9-5/after-inspect-final.jpg) can teach Shock during combat without awarding the strip milestone. Both routes use the saved combat knowledge and preserve the current turn. The desktop enemy panel offers Inspect relay. The [jam](opening-9-5/after-jam.jpg) cues Nova. The Android command drawer no longer repeats the highlighted attack in a second instruction.
- **Solo loader fallback.** In sessions without Jed, players who skip scouting get a guided first Attack followed by a chance to inspect the relay. Scouting opens the commands immediately in the solo version. The normal Jed and Nova sequence still teaches the first combo. Disabling tutorials leaves players free to choose.
- **Repair.** [The bench](opening-9-5/after-prefill.jpg) opens ready to repair without showing Step 3 of 3. Changing a part brings the manual guide back. The [result](opening-9-5/after-result.jpg) still explains Brittle.
- **Shaft.** [The visible lamp](opening-9-5/after-lamp.jpg) is the fixture already painted on the west door. The Android shaft crop keeps the left edge visible. Both side exits now sit at 54% of the viewport where the HUD allows, above the light. The screen reader label still identifies Jed’s exit.
- **Governor.** [The cutter console](opening-9-5/after-direct-choice.jpg) owns the pay warning. The room prose no longer repeats it. “Push past the limit” matches the other choices.
- **Journal.** [The tracked card](opening-9-5/after-journal-new.jpg) and [quick view](opening-9-5/after-peek.jpg) lead with the active task. Other open tasks remain visible. Stage names and completed objectives remain in [history](opening-9-5/after-history.jpg) and the expanded desktop background.

Both partner paths reached victory on the emulator. The scouted path continued through the bench and governor decision. The unscouted path used Inspect before the first attack. Inspect also revealed Shock with tutorials off. The next playtest should check whether players notice the relay and later use what they learned on their own. The first combo still prescribes the two attacks.

## C · Memory and the Choir Lock · 17 December

- **Jed’s door.** The [workshop](memory-9-5/workshop.jpg) establishes the two taps and the lamp. Vale offers Nova another morning. Touch the latch as often as you like or [ask about tomorrow](memory-9-5/door.jpg). [Jed’s answer](memory-9-5/echo.jpg) repeats the same opening words, timing and wrench cue. The repeatable options never dim or acquire checkmarks. Stepping away preserves the choice. Only the original confirmation marks the refusal. Leaving immediately remains valid.
- **Astra.** Zeke and Orion’s [intake conversation](memory-9-5/intake.jpg) keeps its original five lines and is available from Quarters. Two uneven knocks return [beside the crew](memory-9-5/astra.jpg) after the false escape pod is refused. The pod and the Astra are separate ships. Both cues have a caption and two timed marks. Reduced effects show both marks immediately.
- **Optional discoveries.** The existing bunk flag `ms_w1_mq01_netting_checked` makes “Turn it over” available at Jed’s Echo Bench. The player has to turn the bird to discover what Nova’s thumb is looking for. No reward or dialogue follows. Watching Feed 04-B (`ms_w5_jed_feed_seen`) lets Nova repeat Jed’s thumb wipe and slow nod when lifting her lamp. Without the footage she simply steadies it. Both versions set the original bridge flag. No new save data or extra required step.
- **Choir Lock.** [A collision and a clipped answer](memory-9-5/collision.jpg) change the traces and readout before submission. [Four separate entries](memory-9-5/choir.jpg) sound in the order chosen. The explicit solution is behind Hint or H on desktop. The ending keeps the gestures, Elara’s last line, [the crossing](memory-9-5/crossing.jpg) and the diner. Step 11 keeps its save index and finishes the image automatically without the old four-voices explanation. Test the silence with players.
- **Scope.** This pass uses existing art. The full bridge interaction, additional ship conversations and other discovery callbacks remain in Phase E. The Warden and combat balance are unchanged by C.

### What to watch in playtests

Let players encounter the original workshop and ship scenes first. Ask what they tried at the door, what they expected and why they left. Record whether they recognized the repetition unprompted. Ask which voice was lost at the lock and how they made space. Repeat muted, with larger type and with keyboard controls. A week later ask which details came back to them without suggesting any. If the scenes need an explanation, revisit their setup before adding art or more dialogue.

## D · The Iron Warden · 17 December

The Launch Bay duo now sees Riot Shield, Triple Burst, gas, then recovery. Previously gas consumed the shield window and the two moves rarely lined up. The Warden starts the lock sooner after shielding and charges the burst from 20% instead of 68%. During that shielded lock the frame grounds Arc Tether’s Short and halves the pair’s Shock contribution to Stability damage. HP weakness, ordinary breaks, Guard, solo behavior and the Overclock rotation remain intact.

- **Protect the target.** Zeke uses [Shatter Blow](warden-9-5/seam.jpg), then Nova uses Arc Tether. [The vents discharge](warden-9-5/vent.jpg). Triple Burst is interrupted, the Warden owes a recovery turn and the new Opening closes. The shield stays.
- **Press the attack.** Nova uses [Arc Tether](warden-9-5/relay.jpg), then Zeke uses Shatter Blow. [The wedge](warden-9-5/wedge.jpg) leaves the shot queued with Discord’s existing 25% damage reduction. If Nova survives the shot she gains 45 percentage points on her turn meter. [The next damaging crew action](warden-9-5/gap.jpg) bypasses the shield once. Guard and zero damage preserve the gap. Losing the shield or entering Overclock clears it.
- **Read the warning.** Both [unscouted](warden-9-5/unscouted.jpg) and [scouted](warden-9-5/scouted.jpg) crews see the target and move order. Inspect explains the tradeoff. The existing intel lowers starting Stability by 15% and applies Brittle and an Opening at barrier loss and Overclock. The initial free mark expired before either character could use it in the sampled runs. On [short screens with 130% text](warden-9-5/compact-unscouted.jpg) the boss readout now sits beside the sprite. The [target warning](warden-9-5/compact-wedge.jpg) stays visible until the attack resolves in the single notice slot.
- **Implementation.** Start with `WardenLockOn.kt`, `CombatActionProcessor.kt`, `AuthoredEncounter.kt`, `EnemyPresentation.kt` and `CombatController.kt`. The preparation and wedge are encounter state. No gauge, new skill or save migration. Both clients use `CombatIntentPresentation.kt`, `AuthoredEncounterPanel.kt` and `WardenSignal.kt`.

### What changed in 144 fights

[Before](warden-9-5/before.csv) and [after](warden-9-5/after.csv) each contain six seeds × two scouting states × six policies. The campaign runner loads the World 1 launch-lift checkpoint, rests, travels, defeats the Dampener and saves in the bay without purchased nodes. Each replay reloads that slot and varies only the vent milestone, seed and policy. The same basic-attack and medkit fallback applies after the first lock. Late waits for 90% charge. Miss waits for the first burst to resolve. These are scripted responses with a 50 ms simulation step.

| First response | Mean damage before | Mean damage after | Crew actions after | Fights using medkits after |
|---|---:|---:|---:|---:|
| Attack | 228.0 | 209.0 | 13.2 | 1 of 12 |
| Guard the target | 228.0 | 153.3 | 13.5 | 0 |
| Stop the burst | 228.0 | 166.6 | 11.4 | 0 |
| Wedge the shield | 216.7 | 139.8 | 11.6 | 0 |
| Stop it late | 228.0 | 182.2 | 11.2 | 0 |
| Miss the window | 228.0 | 283.1 | 12.8 | 3 of 12 |

The CSV records crew actions, non-basic commands including heals (`overrides`), command opportunities during a preparation (`atRisk`), incoming damage, healing, knockouts, remaining supplies, both effects, burst count and the action sequence. The revised report also records damage from the first burst actually fired, if any, and the first damaging hit during the gap. The historical run predates the new effects and their assertions. The command sequences show where a policy could not act.

Both vent policies stopped the first burst in 12 of 12 fights. The wedge produced a follow-up through the shield in 10 of 12. Seed 101 broke Stability first in both scouting states. All 144 fights ended in victory with no knockouts. Guard remained useful and missing the warning sometimes cost supplies. The safer opening did not guarantee less total damage. Scouting averaged 187.4 incoming damage against 190.6 without it across the revised runs. The sample is small and action timing changes later rolls.

**Decision for the next pass.** Keep the prototype confined to the Warden. Observe the first unprompted response, whether the player knows which ally is threatened and whether low health or scouting changes their second attempt. Check whether players can exploit the gap at normal speed and whether the early scouting mark needs to move. If the order feels forced or one route wins every choice, retune or cut it before touching the Beast, Titan Walker or Silence.

## E · Decisions and callbacks · 17 December

| Where | What changed in 1.3.199 | What to try |
|---|---|---|
| Spire | Zeke assembles the route on return. The four-second window can clear the crew or the shift. | Leave the table, return, commit and reload. Try a bad bluff, inspect the cabinet and compare the workers’ response after publication. The Salon case remains optional. |
| Foundry | Gh0st decides how Nova can help. His choice returns at the springs and aboard ship. The transfer record changes either his question for Rylos or the later Titan Dock exchange. | Try both replies. Replay the [press cycle](phase-e/w4-press.jpg), miss each gap and recover in place. |
| Solarium and Anchor | The gardener asks for a timed interval. On the second pass the stop switch is gone. Elara sends the names before opening the lock. | Compare public, private and local replies. Orion introduces himself before Nova can speak. |
| Astra | A coat and steaming mugs signal an unheard conversation. Nova has new exchanges with Orion and Gh0st. | Check the table and Quarters after Worlds 3 and 4. Unheard pair scenes remain available across chapters. Chapter-specific private conversations still rotate. |
| Source | One interaction shows [four pieces](phase-e/w6-bridge-open.jpg), remembers [partial progress](phase-e/w6-bridge-three.jpg) and [joins the segments](phase-e/w6-bridge-complete.jpg) automatically. The staircase pairs a squeak with a scuffed footprint. | Try bracing or reaching for Zeke. Feed 04-B changes the lamp gesture. At the receiver south of the diner, the Spire slip lets Nova tune 87 kHz. Otherwise Elara tunes it. Both paths preserve the traveler and Nova’s reply. |

### Fixed saves



The main route in `productionWorld3CompletionistRoutesVerifyBothLedgerOutcomesAndReloads` supplied [three fixed saves](../../app/src/androidTest/assets/spire198/). The harness also completed the optional route with each ledger outcome from one earned arrival. Preserve the files when the content changes.

| Slot | Saved location | What must survive |
|---|---|---|
| 1 | Safehouse Roof, before taking disguises | Jax, patrols, guard and badges are done. The crew still needs the disguises. |
| 2 | The Static Safehouse, after the workstation | All six preparation tasks are done, including `hack_blueprints`. The table still needs a decision. |
| 3 | Laundry Service, after departure | All seven tasks are done. MQ13 is active. Keep the original Curator route for a player who left before the new choice existed. |

`SpireSaveCompatibilityTest` loaded 1, 2, 3 and 1 again on the Pixel 8a. It checks the room, available action, tasks, quest transition, XP and inventory. It also checks that no plan is assigned retroactively.

[Seven Source saves](../../app/src/androidTest/assets/source198/) cover zero, three and four placements before building, arrival across the bridge, the final tuning, the pending final note and the diner after skipping credits. The test copies the files before opening them. The pending ending pays 3,000 XP once. Replaying the credits leaves the balance unchanged.

### Phase E verification

The selected suites passed 189 app tests and 39 desktop tests. These include the main campaign to credits, both late completionist routes, both heist plans, worker responses, both repair branches, early and late transfer discoveries, all three family channels, all 24 anchor orders with and without the footage, and receiver variants. The completionist runner now checks for a returning Magma Drone after resting en route to the Crucible.

On the Pixel 8a, six isolated tests passed. Run `SpireSaveCompatibilityTest` and the following `DialogueReviewPlaybackTest` methods using the debug test APK. The screenshots above show the dialogue fixture over room art, without the exploration HUD.

- `pressFramesAllowReplayMistakeAndRecovery`
- `memoryLampAfterFeed` and `memoryLampWithoutFeed`
- `astraRattleCanBeRecoveredFromQuarters`
- `choirWrongEntryHintRetryAndEnding`

For the two fixture-driven host checks, run `LegalRouteCampaignRunnerTest.source198SavesResumeCrossingFinalNoteAndDinerWithoutDuplicateRewards` and `LegalRouteCampaignRunnerTest.dinerReceiverKeepsTravelersVoiceAndLastLineForEveryDiscoveryRoute`. The historical commands below describe earlier passes.

## F · Presentation and accessibility

17 December · Selected tests passed with 338 app, 67 desktop and six shared checks. The desktop replay verifies one uninterrupted farewell theme through Zeke’s call. Android checks ran on the API 37 emulator, including a final rerun of Titan, the two anchors, one-handed and keyboard targeting, drawer size and warning placement. Physical phone review remains open.

- [Crew comparison](phase-f/crew.jpg) across five uses per character. The largest issue was framing. At portrait width the Astra departure now [holds on Gh0st](phase-f/pan-crew-left.jpg), [crosses the crew](phase-f/pan-crew.jpg) and [settles on Zeke](phase-f/pan-crew-end.jpg). [Reduced motion](phase-f/still.jpg) shows the whole illustration. No repaint.
- [Glade exits](phase-f/glade.jpg) have an opaque backing. Checked the shaft lamp, footer and opening controls. [Repair](phase-f/repair-SYNTHESIZE.jpg), [inventory](phase-f/INVENTORY.jpg) and [crew](phase-f/STATS.jpg) at enlarged type. The actual craft checks the ability before and after unlocking. Locked empty mod slots stay hidden, with requirements in details and existing equipment preserved.
- [Earlier Titan](phase-f/titan-before.jpg) and [revised Titan](phase-f/titan-560h-font1.3.jpg) at 560 dp and 130% type. Five separate targets stay above [the open dock](phase-f/titan-dock-560.jpg). Tap the command portrait to reveal the roster on short portrait screens with three or more allies. Check [a disabled part](phase-f/titan-disabled-1.jpg), [windup](phase-f/warden-scouted.jpg), [interrupt](phase-f/warden-vent.jpg) and [both anchors](phase-f/silence-formation.jpg).
- Score review covered the Nova wordmark, Homestead, Nova’s farewell, the Source, Nova’s theme and the epilogue. Jed and the lift now share one continuous farewell cue. The crossing ducks the score for four footfalls. The last credit returns to the diner. [Next title visit](phase-f/title.jpg) shows Master Protocol on a completed 1.3.198 save.
- **Open listening check.** Run `python3 docs/design/phase-f/listening.py` with the dependencies in its header. Compare the six local renders under `build/phase-f-listening` at equal playback volume on speaker and headphones. Each pair uses −25 LUFS. A uses the scene bed and effect, B adds a quiet Nova phrase, cut short on the stair. These are offline studies. Keep the current production mix unless the motif helps without masking the taps, boot or saucer. Check the crossing and farewell in game with music off and with master mute too.

## G · Journeys and release review

17 December · Candidate verification passed 249 app and 67 desktop tests with six shared checks up to date. The run included the main route without the optional memory quests, both Source rescue and finale orders, and the earned World 2 route without optional fights. All ten refreshed World 1 checkpoints passed source verification. The campaign report records all 30 main quests, world-boundary reloads and zero assisted combat actions.

Independent sessions, one-week follow-up and the speaker/headphone review are outstanding. Record an anonymous session ID, cohort, build, device, accessibility options, stopping point, requests for help, unaided discoveries and verbatim feedback. Keep dropouts in the denominator. Do not use the spoiler guide for blind sessions.

The automated main campaign reached credits. Completionist coverage included Worlds 1 and 2, both ledger outcomes and reloads in World 3, and Worlds 4–6. Keep the old Source saves for the ending, receiver and repeat reward checks.

The earned boss comparison in `app/build/reports/player-choices/earned-boss-choices.txt` covers three seeds and four strategies per encounter. All 24 runs won without knockouts. Eight of twelve Titan runs recorded zero damage. Check whether unfamiliar players can identify what interrupted the salvo and whether ignoring it carries a meaningful cost. Avoid a global balance change from this sample.

1. Run the [first-time comparison](#first-time-player-comparison-still-needed) and the independent uninterrupted journeys in [section 8](HOLD_THE_STARS_FROM_8_TO_9_5.md). Record build, device, accessibility settings, stopping points, help requests and player wording. Keep delayed recall separate. Include players who stopped early.
2. Prioritize reproducible blockers, then repeated comprehension issues. Recheck changed scenes on compact portrait, large text, reduced motion, keyboard and touch. Verify old saves and a clean start on the same candidate. Reserve deeper review for progression, save compatibility or changes to combat rules.
3. Reassess after the one-week follow-up. Record candidate revision, test results and unresolved issues before release. The internal candidate is available. Public release remains open.

**Working evaluation** · Low to mid 8s. The strongest moments connect small observations to later choices. The largest uncertainty is whether players understand those connections and feel the stakes without guidance. Automated victories and attractive captures cannot establish that or support a precise ranking against another game.

## Verification

### Android visual pass · 1.3.198

The Pixel review sampled the title, rooms, combat, services, dialogue, the finale and credits. The campaign run through credits was automated. Fishing now measures the swipe area between its controls. The shop title has room to wrap and the response scroll button has its own space. At 720 dp with a two-row crew, combat uses the existing shared notice area and compact portraits. Warning and phase changes keep the Beast in place.

**Resolved in Phase F.** The earlier 560 dp capture showed undersized labels and a scrolling roster. The revised emulator check measures all five targets against both the roster and open dock, checks a 44 dp minimum target height and exercises each target. See [the revised layout](phase-f/titan-560h-font1.3.jpg).

### Phase D checkpoint

The selected suites passed 238 app, 54 desktop and six shared tests. Coverage includes the earned campaign through credits, the old solo route, crew mark replacement, guarding, zero damage, target loss, shield expiry, natural breaks and the comparison above. The 72 revised fights reproduced identically on the repeat run. To rerun just the comparison, use `./gradlew --offline :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.wardenLockOnComparison'` and open `app/build/reports/authored-encounters/warden.csv`.

All three Warden routes passed on the API 37 emulator. The phone test loads the lift fixture with the real item catalog, places the crew in the bay and taps portraits, abilities and the enemy. It controls combat time to check the warning and the follow-up. The short-screen retest verified the side-by-side readout at 130% text. These checks establish reachability and feedback. First-time reaction speed remains unmeasured.

For 1.3.197 use `:app:assemblePlaytest` for the Pixel and the signed `:app:bundleRelease` with default settings for Google Play internal testing. Keep Play scenario tools disabled as in 1.3.196. Use a disposable emulator for the instrumented tests.

### Phase C checkpoint

The selected host suites passed 207 app tests, 49 desktop tests and six shared tests. They cover the earned campaign through credits, the World 1 completionist route, both lamp variants with Nova in each of four positions and a restored session halfway and at the end, repeatable latch audio, lossless exits, keyboard hint and solution, retry, voice ordering and restoring a pending ending without a second reward.

All 27 selected Android checks passed together in 168.461 seconds. The two larger system text checks passed separately. After strengthening the crossing image check, the final capture test passed twice more independently.

On the API 37 emulator the new fixtures enter the real rooms with isolated quest states. The tests drive dialogue, choices, inspection and tuning through the controller. The screenshots show the room background and dialogue or the puzzle surface. They omit the surrounding exploration HUD. The [door at 130%](memory-9-5/door-130.jpg) and [Choir at 130%](memory-9-5/choir-130.jpg) were also checked with Android system text enlarged. Set the disposable emulator to 130% in Android settings and run the door and reduced-effects Choir methods below to repeat that pass. Restore the original scale afterward.

The Avatar and finale fixtures now wait out the entrance and phase notice before queuing a short-lived banner. The crossing capture keeps the outgoing frame during the dissolve and checks for the crew in both closing steps. These fixture corrections do not change combat or transition timings in the game.

The two recordings were checked separately. The workshop taps are 320 ms apart and the loose bolt knocks are 470 ms apart. The emulator ran without speaker output. Listen on device with music and sound effects enabled before signing off on the mix. Fresh-player recall, emotional impact and the silent ending remain unverified.

### Opening checkpoint

On 17 December all 18 selected Android instrumented checks passed together in 96.267 seconds. They include manual and prefilled repair at normal and enlarged text, the journal task on legacy saves, the west exit label and the three cutoff inputs. The two hub checks cover large text and returning to exploration. The earlier A/B run also verified the four original presentation checks separately.

The selected host regression suites passed 182 app tests and 21 desktop tests. They include saves and reloads, earning the kit, direct and factory paths, leaving the workshop and returning, the World 1 completionist route, and the production crew campaign through credits. The long routes run through the game logic on the host. The opening was also played on the emulator.

Manual playback covered the prologue, shaft, kit, fighting with and without scouting, Inspect, prefilled repair and field Quick Craft, factory preview and direct bypass, stepping away and returning, pulling the lever and using the alternate button at 145% system font scale. The 13 original task IDs and order match the baseline. The separate Spire, bridge and epilogue save matrices in the plan still belong with those later revisions.

The Android run used a disposable instance of Starborn_Encounter_Lab, API 37, 1080 × 2400. System audio output was disabled. Check the actual mix on speakers and headphones separately.


### Reproduce from the project root

Use the Android Studio JDK and set `ANDROID_SERIAL` to a disposable emulator. The scripts below assume the SDK platform tools are on PATH. Remove `--offline` on a machine that has not cached Gradle dependencies.

```sh
./gradlew --offline :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

checks=$(sed 's/^/com.example.starborn./' <<'CASES' | paste -sd, -
VisualIdentityPresentationTest#portraitTitleKeepsActionsBelowTheDockedAstra
VisualIdentityPresentationTest#completedDinerSaveRevealsMasterProtocolOnFreshTitle
VisualIdentityPresentationTest#galleryUsesTheAuthoredAstraDeparture
AuthoredEncounterPresentationTest#foundryTitanTargetsAndWarningStayReadableOnShortAndLargeTextScreens
AuthoredEncounterPresentationTest#silenceFormationKeepsTargetsReadableWhenAnAnchorFalls
MobileFieldMenuReviewTest#menuPagesAtNormalAndLargeText
FinalePresentationTest
OpeningRevisionInstrumentedTest
TinkeringWorkbenchInstrumentedTest
MobileFieldMenuReviewTest#repairGuideAndResultRemainReachableWithLargeText
ExplorationNavigationInstrumentedTest#footerNoticeKeepsMenuStableAndSouthExitClearAtBothPortraitHeights
NovaTutorialInstrumentedTest#serializedLegacySlotMigratesThroughAndroidServicesWithoutRepeatCredit
CinematicArtFramingTest#capturesPlayableCutterBreaker
CinematicArtFramingTest#tappingThePaintedGripCutsPower
CinematicArtFramingTest#benchPowerButtonWorksWithReducedEffects
CinematicArtFramingTest#stasisSealAndReleaseUseOppositeGestures
WardenLockOnInstrumentedTest
CombatFormationLayoutTest#samplerWarningRevealsInterruptHintWithoutMovingTheBattlefield
CombatFormationLayoutTest#abilitiesDrawerKeepsWardenSpriteSize
CombatFormationLayoutTest#phoneHudKeepsTheOriginalCommandsAndShowsKnownWeakness
CombatFormationLayoutTest#oneHandedAndKeyboardControlsChooseTheAllyForAMedkit
HubFieldMenuTest
CinematicArtFramingTest#capturesAuthoredStillsInPortrait
DialogueReviewPlaybackTest#memoryRefusalCanBeLeftAndReopened
DialogueReviewPlaybackTest#choirWrongEntryHintRetryAndEnding
DialogueReviewPlaybackTest#choirReducedEffectsAndLargeType
DialogueReviewPlaybackTest#memoryBenchKeepsBirdOptional
DialogueReviewPlaybackTest#memoryLampWithoutFeed
DialogueReviewPlaybackTest#memoryLampAfterFeed
DialogueReviewPlaybackTest#workshopEstablishesTheWrenchAndLamp
DialogueReviewPlaybackTest#astraRattleCanBeRecoveredFromQuarters
CASES
)
adb shell am instrument -w -e class "$checks" \
  com.junewiregames.starborn.prealpha.test/androidx.test.runner.AndroidJUnitRunner
```

```sh
./gradlew --offline :app:testDebugUnitTest \
  --tests '*LegalRouteCampaignRunnerTest.narrativeMainRoute*' \
  --tests '*LegalRouteCampaignRunnerTest.earnedSourceRoutes*' \
  --tests '*LegalRouteCampaignRunnerTest.authoredWorld2MainRoute*' \
  --tests '*LegalRouteCampaignRunnerTest.productionOpening*' \
  --tests '*LegalRouteCampaignRunnerTest.jedsKit*' --console=plain \
  --tests '*Opening*' --tests '*MineAlphaEncounterTest' \
  --tests '*CrewOpeningInteractionTest*' \
  --tests '*WorkshopGovernorChoiceTest' \
  --tests '*QuestRuntimeManagerTest' \
  --tests '*JedCarvingDiscoveryTest' \
  --tests '*ExplorationBossIntelTest' \
  --tests '*NarrativeRuntimeRulesTest' \
  --tests '*Cinematic*Test' \
  --tests '*Tinkering*' \
  --tests '*LegalRouteCampaignRunnerTest.productionCrewCampaignEarnsItsOpeningSuppliesAndReachesCredits' \
  --tests '*LegalRouteCampaignRunnerTest.productionWorld2Completionist*' \
  --tests '*LegalRouteCampaignRunnerTest.productionWorld3Completionist*' \
  --tests '*LegalRouteCampaignRunnerTest.productionWorlds456Completionist*' \
  --tests '*LegalRouteCampaignRunnerTest.earnedTitanAndSilence*' \
  --tests '*LegalRouteCampaignRunnerTest.source198*' \
  --tests '*LegalRouteCampaignRunnerTest.dinerReceiver*' \
  --tests '*NewGamePlusContractEnforcementTest' \
  --tests '*SprintP3StateAndRelicPuzzlesTest' \
  --tests '*Hub1CriticalFlowTest' \
  --tests '*WorldOneProgressionAuditTest' \
  --tests '*CraftingViewModelTest' \
  --tests '*RoomTouch*' \
  --tests '*CombatViewModelTest' \
  --tests '*HubAstraTravelTest' \
  --tests '*HubMapLayoutTest' \
  --tests '*LegalRouteCampaignRunnerTest.productionWorld1CompletionistRouteFinishesAllTenQuestsAndTheCartDetour' \
  --tests '*AudioCallbackIntegrityTest' \
  --tests '*Worlds456ReadinessRegressionTest' \
  --tests '*MemoryStairGuidanceTest' \
  --tests '*AstraDiscoverabilityStateTest' \
  --tests '*DialogueServiceTest' \
  --tests '*DialogueSessionUiStateTest' \
  --tests '*DialogueEventIntegrationTest' \
  --tests '*LegalRouteCampaignRunnerTest.wardenLockOnComparison*' \
  --tests '*LegalRouteCampaignRunnerTest.authoredWarden*' \
  --tests '*LegalRouteCampaignRunnerTest.productionWorld1PreservesAnOldSoloWarden*' \
  --tests '*AuthoredEncounterRuntimeTest' \
  --tests '*CombatIntentPresentationTest' \
  --tests '*PartThreeBalanceTest' \
  :desktopApp:test \
  --tests '*DesktopCombatFormationTest' \
  --tests '*AuthoredEncounterDesktopTest' \
  --tests '*Worlds456PublicInteractionTest' \
  --tests '*World6NavigationPublicTest' \
  --tests '*AstraFacilitiesTest' \
  --tests '*DesktopAstraCatchLogTest' \
  --tests '*World56CompletedControlsTest' \
  --tests '*World56WalkthroughReachabilityTest' \
  --tests '*DesktopSprintP1PuzzleTerminalTest.choicePuzzle*' \
  --tests '*DesktopOpeningAcceptanceTest' \
  --tests '*DesktopQuestPresentationTest' \
  --tests '*DesktopCombatFlowTest' \
  --tests '*DesktopAudioDriverPipelineTest' \
  --tests '*DesktopCinematicSnapshotTest' \
  --tests '*DesktopQuestQueueTest' --tests '*DesktopExplorationReturnTest' \
  :shared:jvmTest --continue
```

HTML reports are in `app/build/reports/tests/testDebugUnitTest/`, `desktopApp/build/reports/tests/test/` and `shared/build/reports/tests/jvmTest/`. Opening and cinematic captures are in the debug app’s external files directory. The dialogue and Choir fixtures save to the app cache. For example, use `adb exec-out run-as com.junewiregames.starborn.prealpha cat cache/w6-jeds-door.png > door.png`. This log keeps selected copies in [opening-9-5](opening-9-5/), [memory-9-5](memory-9-5/) and [warden-9-5](warden-9-5/). Avoid regenerating the historical baseline saves from the revised content.

### Manual checks on the emulator

1. Start a fresh game. Swipe up to send, pull down to seal, turn on the bunk light, then inspect the panel. Verify the door and bird remain visible. The bookmark should provide a clue, then precise directions. Turn on full directions and restart to check persistence.
2. Leave west, go south at Pod Row and west under the lamp. Let Jed finish, choose a breakfast reply and walk out. The strip must allow immediate movement. Return east, go south and west. Try the loader both with and without the strip. Inspect should show the Shock clue and leave Jed ready on close.
3. After combat, go north. Compare tapping the bench with Quick Craft in the yard before entering. Also leave during preparation, repair in the yard and return. The recipe consumes one damaged coil and one scrap once. The loader can add other loot. The result must explain Brittle.
4. Check [the quota and pay warning](opening-9-5/after-direct-choice.jpg). Try the [factory sweep](opening-9-5/after-factory.jpg), step back and return, then try direct bypass on a separate save. Only the live test allows the power cut. Test both [the lever](opening-9-5/after-pull.jpg) and the [button at 145% text](opening-9-5/after-large-final.jpg). Verify the buried seal appears before rewards.
5. Phase A captures include the [title](opening-9-5/after-title.jpg), [large text party screen](opening-9-5/after-1.3-skills-zeke.jpg), [Avatar cue](opening-9-5/after-recalibrating.jpg), [Silence cue](opening-9-5/after-gathering-silence.jpg), [Link menu](opening-9-5/after-link-menu.jpg) and [healing result](opening-9-5/after-link-result.jpg). Check the actual images after any timing change. Semantics can become available before the transition clears.

## First-time player comparison still needed

Use six unfamiliar players on 1.3.196 and six different people on the revision. Start from clean profiles. Say “Play until you would normally stop.” Give help only on request. Record navigation, dismissals, whether they saw the surprise in a menu, which partner opened the loader, repair confusion, governor choice and reaction to the live rig. Avoid mentioning optional discoveries in advance.

Use the plan’s first three acceptance signals. At least five of six should find Jed unaided and explain why. Median required dismissals before the live test should fall by a third. At least four of six should explain the partnership and use a later follow-up without prompting. Emulator passes alone cannot establish those outcomes.
