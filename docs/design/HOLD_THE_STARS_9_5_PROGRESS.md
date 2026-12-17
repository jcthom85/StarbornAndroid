# Hold the Stars · 9.5 revision progress

[Design plan and acceptance criteria](HOLD_THE_STARS_FROM_8_TO_9_5.md) · Starting point `3bd4f6f7`, Android 1.3.196 · 16 December 2026

## Resume here

A and B cover capture reliability and the playable opening through the workshop surge. Changes are in the working tree. Keep the new files alongside the tracked edits, especially the device test fixtures. The next design decision is the first-time player comparison below. Phase C starts with Jed’s door and the rattle. No later campaign rewrites or combat balance changes were attempted.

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
| Loader | The strip shows a one-shot relay scan or a static diagram with reduced effects. Inspect remains available during the partner commands. After Engage, tap Jed, Prybar Pin, Nova, Arc Tether. The target is validated again on press. Abilities and explicit targeting still work. | [Diagnostic](opening-9-5/after-diagnostic.jpg) · [Inspect available](opening-9-5/after-inspect-ready.jpg) · [Clue](opening-9-5/after-inspect-final.jpg) · [Pin](opening-9-5/after-pin.jpg) · [Tether](opening-9-5/after-arc.jpg) |
| Workshop | The bench opens the recipe with the coil and scrap selected. Manual assembly and Quick Craft remain. Crafting grants Cryo Vent. Fitting is gated to the workshop and uses the same event when bringing a field repair back. | [Selected parts](opening-9-5/after-prefill.jpg) · [Result](opening-9-5/after-result.jpg) |
| Governor and surge | The rig shows the 12% shortfall and pay deduction. A factory sweep shows where the lever is. Both choices lead to the same untimed control once under load. The room action and lever both cut power. The buried seal holds for an extra 1.8 seconds before completion. | [Live breaker](opening-9-5/after-breaker.jpg) · [Quiet beat](opening-9-5/after-quiet.jpg) |

The direct commands are deliberately limited to the single Faulted Loader and these two attacks. General favorite configuration, other enemy formations, partner animation work and the Warden prototype remain separate combat work. The activation rules live in `CombatController`. The journal rules live in `OpeningGuidance.kt`. The two clients share the quest projection, saved hint setting, kit strip, stasis latch and craft result. The lamp, relay animation and lever gesture are Android-specific.

### Breaker follow-up

Jed teaches the motion during the optional factory sweep. The live cue is “Nova! The red lever!” on both clients. The regular room stays unchanged. Android accepts a drag or tap directly on the handle in the illustrated close-up. The old touch outline, floating instruction and second handle are gone. At rest the edge and amber indicator catch the light. Their intensity stays constant with reduced motion or flashes disabled. The lights dim as you drag. The arm changes position across the cut between the two painted panels. Moving a separate cutout left a visible patch on the wall, so that experiment was removed. A partial pull releases without committing. A full pull, a tap on the handle and the accessible button all invoke the existing cutoff action. The mechanical cue now coincides with a brief blackout in the first reaction shot. Disabling flashes skips that dark interval.

Keep [the factory preview](opening-9-5/after-factory.jpg), [live prompt](opening-9-5/after-breaker.jpg), [partial pull](opening-9-5/after-held.jpg), [power off](opening-9-5/after-pull.jpg) and [145% text](opening-9-5/after-large-final.jpg) together when reviewing. The touch area and lamp in `RoomTouchHotspotLayer.kt` are registered to this particular illustration. Recheck the drag if the art or crop changes. The device tests start from the production-format under-load save.

### Opening review · still open

These are design observations from the emulator and script review. They have not been tested with unfamiliar players.

1. **The loader gives away its own clue.** Even without reading the strip, the briefing names Shock. [Inspect](opening-9-5/after-inspect-final.jpg) tells the player to discover affinities while its description spells out the weakness. The [command](opening-9-5/after-arc.jpg) and the instruction above it repeat each other. Keep the first partner combo. Have the strip or Inspect mark Shock in the affinity panel, let Jed call out the jam, and reserve the explicit answer for help or a pause. The [diagnostic](opening-9-5/after-diagnostic.jpg) should show the actual damaged relay in context.
2. **The repair tutorial starts at the end.** Entering from the bench shows [NEW Tutorial, Step 3 of 3](opening-9-5/after-prefill.jpg). Hide that card on the prefilled route. Keep the assembly guide for manual work and retain the [Brittle result](opening-9-5/after-result.jpg).
3. **The shaft lamp reads as a notification.** The [small square](opening-9-5/after-lamp.jpg) follows the navigation arrow. Put a recognizable amber fixture on the west jamb and echo it above Jed’s desk. Keep the accessible exit label.
4. **The governor repeats itself.** The [room and console](opening-9-5/after-direct-choice.jpg) both explain the 12% penalty at once. Keep the readout on the rig and give the choice a shorter action label such as “Push past the limit.”
5. **The journal heading lags behind the task.** [Report to Jed](opening-9-5/after-journal-new.jpg) remains prominent after receiving his kit. Lead with the current task and keep the stage title in [history](opening-9-5/after-history.jpg).

## Verification

The final breaker build passed its three focused Android tests in 18.43 seconds. They cover cancellation followed by a full pull, tapping the grip and pressing the button with reduced effects. Both governor routes were reviewed on the emulator during this follow-up, including the button at 145% text after the factory sweep. The direct bypass was played before the last lighting simplification. The live interaction is shared.

The earlier A/B build passed all 16 selected Android instrumented checks together in 88.2 seconds. The reproduction list below includes the two new tests. The original four presentation checks also passed separately. Reviewed the captured banner frames twice to confirm the combat transition had cleared. The hub tests now exercise a long destination description, the combined title and objective shortcut, and navigation under the controlled test clock. The legacy gear test verifies one inventory copy of each equipped starter item across two loads.

The selected host regression suites passed 176 app tests and 15 desktop tests. They include saves and reloads, earning the kit, direct and factory paths, leaving the workshop and returning, the World 1 completionist route, and the production crew campaign through credits. The long routes run through the game logic on the host. The opening was also played on the emulator.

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
HubFieldMenuTest
CASES
)
adb shell am instrument -w -e class "$checks" \
  com.junewiregames.starborn.prealpha.test/androidx.test.runner.AndroidJUnitRunner
```

```sh
./gradlew --offline :app:testDebugUnitTest \
  --tests '*LegalRouteCampaignRunnerTest.productionOpening*' \
  --tests '*LegalRouteCampaignRunnerTest.jedsKit*' --console=plain \
  --tests '*Opening*' \
  --tests '*CrewOpeningInteractionTest*' \
  --tests '*WorkshopGovernorChoiceTest' \
  --tests '*QuestRuntimeManagerTest' \
  --tests '*JedCarvingDiscoveryTest' \
  --tests '*ExplorationBossIntelTest' \
  --tests '*NarrativeRuntimeRulesTest' \
  --tests '*Cinematic*Test' \
  --tests '*Tinkering*' \
  --tests '*LegalRouteCampaignRunnerTest.productionCrewCampaignEarnsItsOpeningSuppliesAndReachesCredits' \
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
  :desktopApp:test \
  --tests '*DesktopOpeningAcceptanceTest' \
  --tests '*DesktopQuestPresentationTest' \
  --tests '*DesktopCombatFlowTest' \
  --tests '*DesktopQuestQueueTest' --continue
```

The HTML test reports are in `app/build/reports/tests/testDebugUnitTest/` and `desktopApp/build/reports/tests/test/`. The emulator writes screenshots under the debug app’s external files directory. This log keeps selected copies in [opening-9-5](opening-9-5/). Avoid regenerating the historical baseline saves from the revised content.

### Manual checks on the emulator

1. Start a fresh game. Swipe up to send, pull down to seal, turn on the bunk light, then inspect the panel. Verify the door and bird remain visible. The bookmark should provide a clue, then precise directions. Turn on full directions and restart to check persistence.
2. Leave west, go south at Pod Row and west under the lamp. Let Jed finish, choose a breakfast reply and walk out. The strip must allow immediate movement. Return east, go south and west. Try the loader both with and without the strip. Inspect should show the Shock clue and leave Jed ready on close.
3. After combat, go north. Compare tapping the bench with Quick Craft in the yard before entering. Also leave during preparation, repair in the yard and return. The recipe consumes one damaged coil and one scrap once. The loader can add other loot. The result must explain Brittle.
4. Check [the quota and pay warning](opening-9-5/after-direct-choice.jpg). Try the [factory sweep](opening-9-5/after-factory.jpg), step back and return, then try direct bypass on a separate save. Only the live test allows the power cut. Test both [the lever](opening-9-5/after-pull.jpg) and the [button at 145% text](opening-9-5/after-large-final.jpg). Verify the buried seal appears before rewards.
5. Phase A captures include the [title](opening-9-5/after-title.jpg), [large text party screen](opening-9-5/after-1.3-skills-zeke.jpg), [Avatar cue](opening-9-5/after-recalibrating.jpg), [Silence cue](opening-9-5/after-gathering-silence.jpg), [Link menu](opening-9-5/after-link-menu.jpg) and [healing result](opening-9-5/after-link-result.jpg). Check the actual images after any timing change. Semantics can become available before the transition clears.

## First-time player comparison still needed

Use six unfamiliar players on 1.3.196 and six different people on the revision. Start from clean profiles. Say “Play until you would normally stop.” Give help only on request. Record navigation, dismissals, whether they saw the surprise in a menu, which partner opened the loader, repair confusion, governor choice and reaction to the live rig. Avoid mentioning optional discoveries in advance.

Use the plan’s first three acceptance signals. At least five of six should find Jed unaided and explain why. Median required dismissals before the live test should fall by a third. At least four of six should explain the partnership and use a later follow-up without prompting. Emulator passes alone cannot establish those outcomes.
