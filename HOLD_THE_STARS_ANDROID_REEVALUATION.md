# Hold the Stars · Android re-evaluation

11 December 2026 · Local main at `034d4be2` · 1.3.147 (231) · Contains World 6 spoilers

**My judgment is roughly 8.5/10 for the sections I played.** The first review was around 8. I would still hold off on a 9+ campaign verdict. The clearest improvement is how much the player gets to do in scenes that matter. The remaining question is whether players form that same attachment to the crew and make interesting decisions through the long stretch between Jed’s two benches.

[Open 25 screenshots from this build](/Users/jason/.codex/visualizations/2026/12/11/01a26719-bbf3-7623-9a9a-d6bc05aa0938/Hold-the-Stars-034d4be2.html) · [Android plan](HOLD_THE_STARS_ANDROID_PLAN.md) · [Signature plan](HOLD_THE_STARS_SIGNATURE_PLAN.md)

## What I’d show someone in thirty seconds

Cut from Jed pointing at the red lever in World 1 to Nova checking the joint at the Echo Bench. Early on, I pulled down because something was going wrong and Jed told me how to stop it. Much later, he asked how she would check her work. Nova knew the answer. I made the same motion, and this time she was alone when she said “It holds.”

That is the strongest argument I saw for this game belonging alongside the best indie JRPGs. It ties a character, a physical habit and the title together. It also gives the portrait version a reason to exist in its own right. The first pull is urgent. The second can take as long as the player needs. Preserve the silence and space around that line when testing the mix.

There’s a cost to explaining too much. On the Memory Stair, Vale offers Nova another ordinary day with Jed. She admits she wants it. Above them, the room already instructs me to refuse all three revisions. The game has written a moment worth hesitating over and then told me how to answer it.

## Replay results

| Moment | What happened on Android | Decision |
|---|---|---|
| Nova’s bunk and Pod Row | Direct taps on the lamp and sleeping pod worked. A swipe starting on the pod moved to the lift. The room title stayed clear. The next objective ended in “P…” and More sat over the end of the description. | Keep touch interactions. Fix the short objective and text overlap. |
| Jed’s starter kit | Five separate receipts, then the old equipment tutorial. I counted 11 taps through the guided return to the room, matching the previous run. The plan targets two or fewer on the quick route. | Fix the event handoff first. The intended quick route never appeared. |
| Faulted Loader | I inspected the diagnostic, chose Arc Tether first, took the loader from 55 HP to 13 and finished with Attack. The pre-fight panel repeated the clue. | Keep the freedom. Check if players use the clue on their own before shortening the explanation. |
| Jed’s Shutter | Trying the live test before confirming the bypass opened the governor choice. Running the factory sweep made the shortfall personal. “They took it out of my pay last time” explains Nova’s risk in one sentence. In a separate bench run, pushing past the limit and pulling the illustrated lever advanced the scene. | Keep this sequence. The displayed sweep is a demonstration. The player still has to commit to progress. Test how players interpret that. |
| Orion’s Awakening | I tapped the illustrated console, deliberately failed pressure, retried and completed all three rings. Each had its own heading and clean options. Android Home and return preserved the unseal prompt. Swiping up led to the open pod and a clear instruction to go west. | The original false checkmarks are fixed on this route. Preserve the explicit destination. |
| Titan Walker | Nova’s list now fits five complete moves at the original size, up from one. Scroll position survived closing and reopening. Zeke still had four full rows with a weapon tag and incoming warning. Inspect selected the correct part. | The list meets the reference target. Improve warning and status legibility before spending time on favorites. |
| Echo Bench and Memory Stair | The pull and “It holds” worked. The two wrench taps returned in the caption. I could step away from Jed’s door and reopen it. The room text gave away the outcome through the entire offer. | Preserve the scene and revise the instructions around it. |

## What I would give the implementation model next

Work in order. For each item, reproduce the problem on the current APK, make the smallest change, run the focused test, then replay the same route on Android. Record the commit and before/after captures. Treat these as four independent tasks.

### 1. Deliver the kit card on the actual new-game route · O01

The event puts `presentation` beside `type` on the action. The model declares it on `EventReward`. The conversion starts with the nested reward and copies XP, credits, AP and items. The controller checks the resulting reward for `starter_kit`. This explains why the card code exists while the real event still displays five receipts.

- Put the presentation key inside the event’s nested `reward` object and retain the single existing item grant. Exercise the production parser and conversion with the real event. Verify that the controller receives the key, produces one kit prompt and preserves the item quantities.
- Update the Maestro helper that currently waits for the old receipt sequence. Play from New Game through Jed. Verify quick equip in at most two taps, manual review, Later, Back, one occupied slot, an interrupted grant and a subsequent ordinary pickup. Verify each item arrives once.

Start with [events.json](app/src/main/assets/events.json#L13285), [EventModels.kt](gameRuntime/src/main/kotlin/com/example/starborn/domain/model/EventModels.kt#L139), [EventManager.kt](gameRuntime/src/main/kotlin/com/example/starborn/domain/event/EventManager.kt#L651), [ExplorationController.kt](gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/viewmodel/ExplorationController.kt#L1822) and the [Maestro helper](playtests/maestro/_shared/receive_starter_kit.yaml).

### 2. Let the player hear the offer first · F02.1

The revised quest task says “face.” The room description and locked east exit still say to refuse, and the quest summary says to reject. The room instruction was visible before I touched the door and while Nova’s hand was on the latch.

- Start the MQ29 scenario before any offer. Use neutral directions in the room, Journal and early exit message. Suggested room copy — “Jed’s door, the cargo pod wreckage and a Foundry catwalk surround the stair. The way east is shut.” Preserve the interactive text markers, grave and other exits.
- Revisit after stepping away, after one decision, after all three and after reloading. Give a clear next action at each stage. Keep the exit requirements and story outcomes intact.

See [room description](app/src/main/assets/rooms.json#L12383), [east exit](app/src/main/assets/rooms.json#L12465) and [quest summary and task](app/src/main/assets/quests.json#L2723).

### 3. Verify that players can actually find Jed’s bird · D01

With the bunk lit, I couldn’t trigger the discovery from the netting text or artwork. The action has `hide_inline` enabled and I found no corresponding touch target in the pilot registry. An alternate route could exist. The Echo Bench checkpoint omits the discovery milestone, so it demonstrates only the default scene.

- Demonstrate an ordinary route from the lit bunk. If none works, expose an optional inspection through the existing room action and an accessible control. Preserve the pleasure of finding it without a quest marker.
- Use one save that found the uneven notch and one that skipped it. Confirm the milestone survives reload and only the first sees the too-perfect wings in World 6. The existing content test checks both texts. Add coverage for reaching the action through the player interface.

See [bunk action](app/src/main/assets/rooms.json#L626), [inline filter](gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/presentation/RoomPresentation.kt#L232), [touch targets](gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/presentation/RoomTouchHotspots.kt), [echo variant](app/src/main/assets/rooms.json#L12037) and [discovery test](app/src/test/java/com/example/starborn/domain/narrative/JedCarvingDiscoveryTest.kt).

### 4. Keep the important words visible · O02 and U02

- On the field, Anchor Shot clearly targets Gh0st. In Zeke’s Abilities drawer, the source repeats and the target becomes “G…”. Inspect opens Anchor Cannon, obscuring the warning. Give source and target priority, for example “Anchor Cannon → Gh0st”. Put any longer description in Inspect. Check the warning in Items too.
- Reserve space for crew names. A green status badge covered part of Orion’s name and multiple badges covered Nova’s. Test a full party with several effects, a long name, a live threat and a resolved threat.
- Give the destination priority over completed-task history in the bottom banner. Try “Leave the bunk west” where appropriate. Allocate a separate line for More. Retest at the reference width, 360 dp and enlarged text.

Start with [SkillsDialog.kt](app/src/main/java/com/example/starborn/ui/dialogs/SkillsDialog.kt#L679) and [CombatScreen.kt](app/src/main/java/com/example/starborn/feature/combat/ui/CombatScreen.kt#L1494).

## How to make the next verdict credible

**First, repeat the fixes on two physical Android phones.** Include one narrow screen and one typical tall screen. Run one unskipped opening and one skipped opening, try one-handed play, increase text size and check warm return and cold Continue. Repeat the kit, bench, combat and stasis interruptions from F1–F5 on disposable saves. Check for duplicate grants, blocked movement and a clear destination after recovery. Listen on phone speakers and headphones, then test muted. Record whether Jed’s taps are audible and whether the caption works on its own.

**Then run a blind comparison.** Use ten fresh players, five per build, balanced for mobile-first and JRPG experience. Assign each person one version. Use the reviewed baseline and the corrected candidate with matched difficulty and tutorial settings. Identify builds by commit because the displayed versions match. Collect consent before recording. Keep the plans, scoring goal and desired discoveries out of the briefing.

> Play as you usually would on your phone. Stop whenever you feel like stopping. If something surprises you, feel free to say what you expected.

Leave the first ten minutes uncoached. Record first taps, time lost, help, gear taps, first voluntary action and where they stop. After the workshop ask what Nova wanted, what Jed wanted and what the factory setting cost. After the mine ask what decided the fight. Record actual stopping points even if players never reach the mine. Use checkpoints for separate tasks only after natural play.

| Question | Small-sample decision from the plans |
|---|---|
| Can they get equipped and orient themselves? | At least 4/5 candidate players finish independently and know where to go. Also compare tap counts. |
| Does Nova’s decision make sense? | At least 4/5 explain the risk in their own words. Record whether they ran the sweep. |
| Do ordinary fights reward thought? | At least 3/5 demonstrate or explain an independent mine tactic. Compare the two earned builds in the same ordinary fight and boss. Record turns, resources, losses and recovery. |
| Does crew coordination change a decision? | In a later encounter with Zeke’s talent available, at least 3/5 explain the handoff and at least 2/5 deliberately use or decline it. Observe before naming the mechanic. |
| Is portrait play comfortable? | Ask players to find a named move twice, identify the threatened ally, inspect the source and switch targets. Count mistakes, grip changes and search time. Check for correct navigation within ten seconds of returning. |

**The next day**, ask “What stuck with you?” and “What would you show a friend?” before naming a character. Record voluntary reopening before contact and why anyone stopped. A player who remembers the lever because Jed was trying to keep Nova safe tells us more than a player who remembers a swipe. Use the observation sheet in [Part 1, S7](HOLD_THE_STARS_ANDROID_PLAN.md#s7-blind-playtests). Report counts and quotes. Five people per version can reveal friction and guide another round with five fresh players.

**For a 9+ judgment**, follow ordinary saves through all six worlds, including a clean campaign and a carryover route. Ask where fights became routine, which two crew members players wanted to spend time with, which discovery felt personal and what they think the title means after breakfast. Include people who stopped. Compare the strongest moments with the hours between them. I would move into 9 territory if players keep finding reasons to change tactics, seek out the crew and remember the ending in terms of what they did and what it cost. A clean interface alone would leave the largest question open. [Part 2 verdict prompts](HOLD_THE_STARS_SIGNATURE_PLAN.md#v01--independent-verdict)

## Scope and confidence

I built the Android debug APK and checked the packaged rooms, events, dialogue and quests against the local checkout. The focused test reports contained 113 app tests and 45 runtime tests with zero failures, errors or skips. The runtime task reused its up-to-date results. These checks missed the real starter-kit presentation failure.

I used a 720 × 1600 Android emulator at 280 dpi. I skipped the intro and followed the normal opening through the factory sweep. After the emulator session ended, I used separate checkpoints for the bench commitment and cutoff, Titan Walker, Orion’s Awakening, Jed’s Echo Lesson and MQ29. The walkthrough was informed by the earlier review. I excluded the in-progress World 4–6 room artwork from the score and evaluated current cinematics.

The score is a personal estimate for this sample. A physical-phone comfort and audio pass, an earned Main Tunnel Alpha run, a full Titan victory, both crew builds in play, the Astra banter in context, the optional bird route, continuous campaign pacing, credits and independent player reactions remain open. The two plans explicitly reserve several expansion decisions for that evidence.
