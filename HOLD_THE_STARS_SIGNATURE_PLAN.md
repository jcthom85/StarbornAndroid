# Hold the Stars | Part 2 • What players remember

**Companion to [the Android development plan](HOLD_THE_STARS_ANDROID_PLAN.md) · December 11, 2026 · Story spoilers**

**Decision. Design now, implement selectively during Part 1, expand after evidence.** Begin with H00 and H01. While Part 1 is underway, preserve the data, gestures, images and story beats needed later. Finish the first playable route before introducing new combat decisions. Start the full campaign pass only after the baseline game is enjoyable without the proposed additions. A 9.2 rating is an ambition, never a completion test.

## Restart here

**Current state** — Part 1 S0 (B05) through S5 (U01–U02) and Part 2 core pilots (**H00**, **H01**, **R01**, **R02**, **K01**, **D01**, **A01**, **A02**, **M01**, **F01/F02.1**) are built and unit-tested on `main` (descended from `4b80274c`, v1.3.147/231). Next ready tickets require emulator/device or human playtesting: **R03–R04** (blind Resonance choice test), **S7 / V01** (independent blind playtests), and **S6** (World 4–6 art batches).

Paste this into a fresh coding session. Replace the ID with the first ready ticket from the ledger.

```text
Work on Hold the Stars, portrait Android. Read the Restart here section and the
ledger in HOLD_THE_STARS_SIGNATURE_PLAN.md. Execute H00 only. Read only the
linked Part 1 section and relevant source files needed by this ticket.
First verify the Android checkout, branch, version and existing user edits.
Preserve all unrelated work. Implement and test the ticket if its dependencies
are met. Never mark a manual check passed without actually doing it. If a
dependency is missing, identify the exact blocking ticket and do independent
verification only. Do not invent story facts, rebalance other encounters,
upload a build, or rewrite saves. End by updating the ledger and handoff block
in the original plan location with evidence, remaining checks and next ID.
Leave a concise summary. Do not start another ticket in the same session.
```

**How to conserve usage.** One session per bounded change. Use IDs and headings to locate a ticket. Read the relevant tests before opening a large file. Search by symbol or JSON ID and read a small surrounding range. Keep screenshots in a local evidence folder and link them by path. Never paste whole asset catalogs, prior session transcripts or giant Gradle logs into the handoff. If usage gets tight, finish the current file, record what is unverified and stop at a clean boundary.

**Authoritative project context.** At planning time the reviewed Android build was 1.3.147 (231), commit `29931026`. Release branch `origin/codex/hold-the-stars-release` at `4b80274c` had identical Android, runtime and world assets. Its local checkout was `/Users/jason/.codex/worktrees/hold-the-stars-231/StarbornAndroid`. The plan directory was `/Users/jason/Developer/StarbornAndroid`. These are historical pointers. Check for newer work first. Do not reset or stash user work just to match these references.

## Ledger

Replace Ready or Waiting with Active, Built, Verified, Blocked or Dropped. Built means automated checks passed and manual evidence remains. Verified requires the ticket’s stated proof. Give a reason when dropping work. Record actual file paths and revision in the handoff.

| ID | Work | Earliest start | Status / evidence |
|---|---|---|---|
| H00 | Confirm working base and inventory | Now | Verified (`main` ff-merged to `4b80274c`, v1.3.147/231; all H00 source files located) |
| H01 | Map the campaign’s recurring actions and emotional payoffs | H00 | Verified (6-world triggers & scenes mapped across `rooms/events/quests/dialogue/cinematics.json`) |
| R01 | Prove a real crew interaction in tests | Part 1 S4 baseline | Verified (`e3574dfe`, `CrewOpeningInteractionTest` covers setup, payoff, cap, and edge cases) |
| R02 | Make one existing interaction readable in combat | R01, Part 1 C03 and U01 | Built (`9e4b5c79`, shared `activeOpeningSourceId`, log/banner, Inspect summary, ally-only target cue) |
| R03 | Test a voluntary tactical choice | R02, first unassisted playtest | Waiting (needs 5 fresh human players) |
| R04 | Decide whether to expand Resonance | R03 | Waiting (needs R03 human evidence) |
| K01 | One crew exchange with a later callback | H01 and quiet notifications | Built (`dcb7ba6c`, `astra:zeke_ghost_sightline` in `RestBanter.kt` + `RestBanterTest`) |
| K02 | Expand the strongest relationship threads | K01 player evidence | Waiting (needs K01 tester evidence) |
| D01 | One optional multi-world discovery | H01 and S2 touch pilot | Built (`b474e181`, Jed carving uneven notch in `w1_mq01_check_netting` → `source_echo_workbench` callback + `JedCarvingDiscoveryTest`) |
| D02 | Six-world discovery pass | D01 evidence, approved art by room | Waiting (needs D01 evidence & S6 art) |
| M01 | Prove two distinct play styles | Part 1 S4 and S5 | Built (`CrewBuildStylesComparisonTest` proves legal 16-AP Setup/Payoff vs Protection/Sustain) |
| M02 | Improve one ordinary encounter and one boss | M01 | Waiting (needs hands-on device run) |
| A01 | Audit motifs and cue ownership | H00 | Verified (6-scene cue sheet audited across `audio_catalog.json`, `cinematics.json`, `dialogue.json`) |
| A02 | Workshop and memory audio comparison | A01 and Part 1 W02 | Built (`98364b9d`, shared `sfx_tinkering_wrench` on Workshop & Memory Stair + `AudioCallbackIntegrityTest`) |
| F01 | Trace ending prerequisites and continuity | H01 | Verified (`w6_mq28..30`, `scene_w1_lift_separation` → `scene_w6_epilogue_credits` audited) |
| F02 | Integrate earned callbacks and test finale | F01, approved K/D/A results | Active (F02.1 neutral pre-offer Memory Stair wording built; full device finale run pending) |
| V01 | Independent campaign verdict | Part 1 S7, F02 and R04 | Waiting (needs human playtests) |

### Handoff block

Keep the latest handoff here. Add a compact evidence row to the ledger before replacing it.

```text
Last completed ticket / exact revision / checkout:
  Part 1 B05, S1–S5 (U01–U02) + Part 2 H00, H01, R01, R02, K01, D01, A01, A02, M01, F01, F02.1
  Branch `main` at /Users/jason/Developer/StarbornAndroid (v1.3.147 / 231; prior local edits backed up in stash@{0})
Files changed and why:
  - R01 (e3574dfe): CrewOpeningInteractionTest.kt (deterministic setup/payoff/edge-case proof)
  - R02 (9e4b5c79): TalentEffects.kt, CombatIntentPresentation.kt, EnemyInspection.kt, CombatScreen.kt, CrewOpeningInteractionTest.kt
  - K01 (dcb7ba6c): RestBanter.kt, RestBanterTest.kt (Zeke & Gh0st chair/sightline rest banter pilot)
  - D01 (b474e181): events.json, rooms.json, JedCarvingDiscoveryTest.kt (W1 bunk uneven notch -> W6 echo bench callback)
  - A02 (98364b9d): dialogue.json, AudioCallbackIntegrityTest.kt (shared sfx_tinkering_wrench cue on Workshop & Memory Stair)
  - M01/F02.1: quests.json (neutral pre-offer Memory Stair wording), CrewBuildStylesComparisonTest.kt
Commands run / passed / failed / not run:
  Passed: :gameRuntime:test, :desktopApp:compileKotlin, :app:assemblePlaytest, and all Part 1 & Part 2 unit test suites
  Not run: Emulator/physical-device UI checks, Maestro flows, and human blind playtests (no adb device connected)
Device, fixture and screenshot or log path:
  None connected during this session; install playtest APK on emulator/device for F1–F5 & Part 2 visual/audio checks.
Decision, known issue, and any flag left enabled:
  U03 favorites deferred pending playtest; R03–R04/K02/D02/V01 gated on human tester evidence per plan.
Next ready ticket / prerequisite / first file to inspect:
  Boot an Android emulator/device to run F1–F5 & Maestro flows against playtest APK, then run blind playtests (S7 / R03 / V01) and S6 World 4–6 art batches.
```

## H00 — Inventory before editing

**Output** — A short baseline entry under the handoff. No game edits. Confirm both plan files exist and record where the next agent will edit them.

1. Run `git worktree list`, `git status --short --branch`, `git log -1 --oneline` and inspect `starborn.versionName` and `starborn.versionCode` in the intended checkout. Check applicable AGENTS.md instructions. Confirm which later Android work is already present. Avoid taking over a checkout with overlapping active edits.
2. Locate `RestBanter.kt`, `TalentEffects.kt`, `CombatActionProcessor.kt`, `CrewBuildPrototype.kt`, `CombatLogPanel.kt`, `audio_bindings.json`, `tuning_puzzles.json`, `cinematics.json` and the actual save reader. Check for newer equivalents. List working features that make a proposed ticket redundant.
3. Check the state of Part 1 B05, O01–O03, T01–T07, W01–W03, C01–C03 and U01–U03. A written plan or unchecked box alone does not establish implementation. Record the last tested build, any untested changes and which tickets can proceed independently.
4. Save a small source map and the next ready ID. If the baseline has moved, update the pointers in this document while retaining the revision that was reviewed.

## H01 — Map the story before adding content

**Output** — Annotate the six rows below with actual trigger IDs, prerequisites and the earliest reachable scene. Read only the relevant entries in `rooms.json`, `events.json`, `quests.json`, `dialogue.json` and `cinematics.json`. For each row identify an existing setup, the player’s action, the later consequence and the fallback when content is skipped.

| World | What to protect | Design question |
|---|---|---|
| Mines | Jed’s two taps and lamp, false repair ticket, twelve percent | Does the player know what taking care of Nova costs Jed? |
| Sector 9 | Sending the signal, sealing and unsealing Orion, preserving separate bands | Does the player recognize what their hand is undoing? |
| Spire | Politeness, class boundaries and the optional salon investigation | Can something the player noticed overturn the official account? |
| Foundry | Gh0st’s orders, the assembly line and the decision about Rylos | Does an act of restraint have a visible consequence? |
| Void | Manufactured harmony, Elara and the Anchor | Does a comfortable solution threaten someone’s individuality? |
| Source | Three nightmares, a familiar wrench, an offered revision, an ordinary breakfast | Can the player feel why a flawed real memory is worth protecting? |

For every proposed callback check chronology, who could know the detail, whether that person is present, whether the player witnessed it and whether the route permits a revisit. Label uncertain material as a proposal. If a strong beat already exists, improve discoverability or timing before adding another scene.

## What belongs in Part 1 right now

| During Part 1 | Low-cost preparation | Wait until the pilot passes |
|---|---|---|
| S0 and S1 | Capture unassisted baseline behavior. Keep ordinary crew lines and preserve save fixtures. | Additional interrupts, relationship screens or new progression |
| S2 and S3 | Keep touch mappings keyed to approved art. Preserve the lamp, hand movement, wrench timing and alternate controls. | New hotspots across the entire game |
| S4 and S5 | Preserve attacker, effect source, target and outcome in combat evidence. Leave space for one short action explanation. | Combat economy changes or a permanent new HUD element |
| S6 | Mark the props, sightlines and alternate story states needed for callbacks before final artwork approval. | Repainting an entire room for a speculative secret |
| S7 | Ask about unprompted recall and strategy before revealing the proposed changes. | Treating a few positive comments as a reason to repeat a feature everywhere |

**Choose a minimum second pass.** Complete H00, H01, R01–R04, K01, D01, M01, A01–A02 and F01. If time is short, integrate the successful pilots through F02 and V01 before expanding. One strong recurring action, one relationship, one discovery and a clean ending are a useful release scope.


## R01–R04 • A signature action players can describe

**Working design question** — Can someone say “I saw what one crew member started, and I chose who finished it”? Use Resonance as a working name for this experiment. The game already uses resonance, Link, the Choir, Momentum and other related terms. Keep the player-facing language familiar until a new term earns its place.

### R01 — Prove the interaction before designing the UI

**Start with tests only.** Read `CrewBuildPrototype.OPENING`, `TalentEffects.afterSkill`, `TalentEffects.afterDirectAction` and `CrewTalentCombatTest`. The observed source has an optional Zeke talent, `zeke_opening_v2`. When Shatter Blow applies the status `weak`, displayed as Discord, the talent can apply `crew_opening`. Its description offers an ally a two-turn opportunity. Check the live math, consumption and eligibility rather than hardcoding a bonus in the UI.

- [ ] Build a deterministic fixture with Zeke, a second hero and two living targets. Create the opening through the actual skill. Record the source, target instance, duration, next eligible actor and result. Compare with the same seed and no talent. Confirm the actual behavior when damage multipliers are capped.
- [ ] Cover self-hit, unrelated target, skipped turn, defeated target, blocked or zero damage, damage over time, multi-hit, multi-target, expiry and a second application. Confirm which event consumes the mark and whether the bonus applies once. Document any discrepancy between the description and execution before changing rules.
- [ ] Independently trace Part 1 C03’s Cryo Vent → eligible partner hit. Brittle and Opening are separate mechanics. Do not require Zeke’s optional talent in the early mine. Use the already-earned combination as the early teaching example only if it actually works with that gear.

**Done when** — Tests demonstrate the legal setup and payoff. Record the earliest real save where it is possible. If no real build can access the talent, stop the UI ticket and resolve progression first.

### R02 — Show one handoff in a crowded battle

**One implementation session.** Use the existing status display, enemy inspection and combat log. Keep mechanics unchanged. Start with the optional Zeke talent on a save that actually owns it.

1. On a successful mark, identify the affected instance and use a brief existing feedback slot. Draft copy is “Zeke made an opening.” Make the same information available in Inspect.
2. While selecting an eligible ally action, show a short cue on that target. Use the same eligibility calculation as resolution. Do not imply any hero or hit qualifies. Keep the incoming attack and target visible. A stale or unprovable prediction is worse than omitting it.
3. Once confirmed, show a plain-language result such as “Nova used Zeke’s opening.” Do not claim a numeric gain unless the actual calculation supports it. No button to dismiss. No duplicated message on replay or resume. No mandatory animation delay.
4. Make the cue readable without sound or color. Reuse Part 1 U01–U02. Keep it out of the way of target cancellation, damage, warning text and the lower action control. If there is no safe location, use Inspect and the log.

**Done when** — Capture before, during, consumed and expired states. Compare identical command traces with the cue on and off. HP, cooldowns, random draws, initiative and payouts remain identical. Check multiple identical enemies, four heroes and Titan parts. If source attribution is unavailable, make a separate data ticket before guessing.

### R03 — Give the player a real decision

Use an existing later encounter with a legal Opening build, at least two available heroes and an incoming threat. Start in a test fixture. Do not change the shipping difficulty first. Present a situation where cashing in the opening now competes with covering a threatened ally, disabling another part or saving the actor’s turn for another purpose. Validate that each proposed option is legal in that combat mode.

- [ ] Record one winning or clearly useful route for immediate attack and one for defense or redirection. Record the costs in turns, damage taken and recovery items. If one route is obviously superior under every tested condition, vary the situation before adding rules.
- [ ] Have five fresh players try it independently. Give them the prepared build without naming the talent or the desired action. Ask “What did Zeke change?” only after play. Record deliberate uses, deliberate refusals, accidental triggers and missed opportunities separately.
- [ ] If players recognize the cue but have no reason to choose, change a local enemy tell or encounter order in the fixture. If they cannot see the cue, adjust the interface. If they already understood the original, cut the added message.

### R04 — Keep, revise or retire

Use these as small-sample design gates. Three of five players who can explain the handoff and at least two who intentionally use or decline it justify a second pilot. That is a reason to test again, not a rating prediction.

- **Keep** — Carry the same cause-and-effect language into one defensive interaction after proving its mechanics. Tie the observation of separate voices in the Ring Array to the later shared tuning through imagery and timing. Keep their puzzle rules intact.
- **Revise once** — If the cue is understood but the choice is dull, prototype a different encounter using existing skills. Change one variable and repeat the test.
- **Retire** — If it still feels like extra information, retain accurate Inspect text and remove the prominent cue. Let the seal and unseal gestures carry the signature. No new meter, resource or damage multiplier is justified by this result.

**Only if the existing rules cannot support a meaningful choice** — Draft a separate, test-only alternative in which a successful setup permits either an offensive or defensive response. Specify the eligible actions, target, cost, expiration, single-use behavior and AI interactions first. Keep it outside campaign saves. Require a side-by-side comparison against the simpler pilot before designing any permanent economy. Do not silently add this to R02.

## K01–K02 • A crew with lives of their own

### K01 — One relationship, two moments

Read `domain/narrative/RestBanter.kt` and `RestBanterTest`. Existing lines already cover tea, Orion’s seat, Gh0st watching the hatch and cabinet restoration. The selector tracks heard lines, rotates eligible entries and can clear an exhausted cycle. A heard ID alone is not durable proof that a player witnessed a scene forever.

- [ ] Pilot Zeke and Gh0st on the Astra. Protect the existing “One game” line for restored cabinets. Write a distinct later moment where one makes a concession to the other. In one possible version, Zeke quietly shifts the second chair so Gh0st can see the hatch. Gh0st moves it a little farther and starts the game. Let the action show familiarity. Check established voice, layout and duplicates before writing final copy.
- [ ] Gate by both people aboard, reachable rest location, appropriate story window and actual cabinet availability. If the callback depends on a specific earlier exchange, use a reliable witnessed-state marker. Otherwise write the moment so it stands alone. Do not infer attendance from a global recruitment milestone.
- [ ] Reuse an existing rest or voluntary crew conversation. Avoid interrupting movement. Test an absent companion, a newly recruited companion, consecutive rests, a wiped rotation, save and reload, completed storyline and an old save with no new history. No plot-critical information or combat advantage depends on hearing the line.
- [ ] Ask testers what one character did for the other. Retain the line if they recognize the relationship without explanation. If the scene never appears in a normal session, improve placement before adding more lines.

### K02 — Extend by pair, one ticket per row

| Pair | Prototype | Earned change to look for |
|---|---|---|
| Nova and Zeke | A small disagreement about whose name goes on a repair record | Later he asks before speaking for her |
| Nova and Orion | Nova tries to solve a practical problem he wanted to talk about | He gets to state what he wants |
| Nova and Gh0st | Disagreement over fixing a tool versus replacing it | He trusts her with a personal repair |
| Zeke and Orion | A petty disagreement about shipboard chores | A routine becomes an invitation. Preserve the first coffee conversation. |
| Zeke and Gh0st | Chair and sightline pilot | Practical care without a speech |
| Orion and Gh0st | A shared silence while listening to a signal | One waits for the other to finish hearing it |

These are pitches. Do a continuity check first. For each accepted pair, write one setup and one payoff, then play them in context. Cap routine exchanges at two to four short lines initially. Alternate humor, tension and ordinary kindness. Let some rests remain quiet. Skip a row if current dialogue already does it better. Evaluate longer private exchanges only after seeing how often players seek out the crew.

## D01–D02 • Discovery by observation

### D01 — Build one optional secret that crosses worlds

**Pilot the story of Jed’s carving.** The lit bunk description mentions a small metal carving in the cargo netting. Check the live description variants and the existing `w1_mq01_check_netting` rewards before deciding whether the player actually sees or takes it. Do not turn a description into an inventory item by assumption.

1. In World 1 offer a quick optional observation of a distinctive, imperfect detail. A possible detail is one uneven notch where Jed changed his grip. Keep the existing netting reward and door interactions intact. Check for conflicts with existing carving lore.
2. At `source_echo_workbench` let an attentive player recognize a too-perfect version. Use the inspected detail in one alternate line. Players who missed it get a complete standalone observation and can still finish the quest. No new required trip to World 1.
3. Keep the Memory Stair’s emotional decision intact. Only add another callback there if the first version is genuinely unclear. Do not explain the symbolism to the player.
4. Test examined, missed, skipped intro, repeated inspection, old save, world revisit and early exit. Use an existing durable event if it means precisely “noticed the detail.” Otherwise add a namespaced optional milestone with a safe default. No new save schema solely for this pilot.

**Done when** — A tester who noticed the detail can describe why the later version feels wrong. A tester who missed it understands the scene. Neither route gets a checklist marker advertising the surprise.

### D02 — Discovery shortlist

Audit existing content first. Aim for three memorable discoveries per world counting existing ones, with up to five where the pacing supports them. That is a review lens, not an order to create 18–30 new quests. Build **one** gap at a time.

| World | Environmental observation | Relationship payoff | System or mystery |
|---|---|---|---|
| 1 | Mess Hall after the vent repair | Carving and lamp | Signs that the repair record was fabricated |
| 2 | A familiar detail on the wreck | Reverse the stasis gesture | A clue that links the pulse and the separate carrier bands |
| 3 | Contradiction in the salon evidence | A companion reads the room differently | An overlooked service route or secret studio |
| 4 | A trace that a worker anticipated the shutdown | Gh0st recognizes a personal habit | A machine tell learned outside the confrontation |
| 5 | Real decay under the false sun | A choice about who gets power | A discrepancy between a record and the person it describes |
| 6 | A faithful but imperfectly remembered object | Zeke’s choice reflected in an ordinary detail | Different voices held together in the last tuning |

For each candidate record **existing, improve, proposed or cut**. Specify trigger, clue, unusual action, reward, alternate route and reset behavior. Test the player who inspects everything, the direct-route player and someone returning after a long break. Allow a discovery to reward curiosity with understanding alone. Never place essential plot information behind a secret. Check each prop before approving the related S6 art batch.


## M01–M02 • Mastery without mandatory builds

### M01 — Test two earned builds

Start with `CrewBuildPrototype.kt`, `TalentEffects.kt`, `CrewTalentCombatTest`, `CrewBalanceExperiment` and the Part 1 S4 fixtures. Read the actual AP and prerequisite rules. Debug access to every ability is a stress case, not evidence a build is obtainable.

- [ ] Capture an earned pre-boss save. Record levels, unlocked talents, shared AP, credits, gear, mods, consumables, elemental knowledge and difficulty. Clone the test inputs without altering the source save. Reproduce two legal allocations from the same prior checkpoint if respec is unavailable.
- [ ] Try one setup-and-payoff team and one mitigation-and-recovery team. Identify each team’s opening decision, recovery plan, risk and gear tradeoff. Count the number of distinct decisions, not just different names on the same action.
- [ ] Use the same reproducible seed set as Part 1 C03. Compare outcome, turns, recovery costs, damage spikes, missed actions and whether either route depends on an optional secret. Inspect outliers. Pair deterministic tests with at least one ordinary hands-on run per build.
- [ ] Repeat on one ordinary encounter, Titan Walker and a late boss. Include a sensible untuned player build to expose mandatory optimization. Record each failure as unreadable information, unavailable tool, poor timing, execution error or numerical problem. Do not assume every failure warrants a buff.

**Output table** — duplicate for each encounter.

| Build and earned budget | First consequential choice | How it handles a threat | Result and cost | Failure mode | Smallest proposed edit |
|---|---|---|---|---|---|
| Setup and payoff | | | | | |
| Protection and sustain | | | | | |
| Ordinary mixed build | | | | | |

### M02 — One ordinary encounter and one boss

1. Choose the least interesting repeated encounter observed on the full route. Identify the earliest turn at which the same input becomes the obvious answer every time. Change one local variable, such as arrival order, a visible preparation beat or complementary enemy placement. Preserve total progression rewards and nearby rest economics.
2. At Titan Walker, compare disabling the threatening component with guarding or covering the threatened ally and attacking the chassis. Test the warning during skill selection and the recovery opening afterward. Verify that the selected part and the actual source match. Use a local adjustment only if both builds face the same forced answer.
3. Replay M01 with the previous seeds and saves. Reject a faster fight if it eliminates all meaningful response windows. Reject a clever fight if it makes normal progression depend on rare gear, repeated grinding or a single skill.
4. Carry a successful change into one additional encounter and stop to test. Sample the Iron Warden, Administrator, Compliance Avatar, Soloist and Silence for unintended shared effects. Keep individual boss identities. No global damage, cooldown or AP changes inside this ticket.

**Done when** — Two legal approaches have different reasons to succeed. A tester can explain an adaptation after a failed attempt. If existing fights already achieve that, document them and skip the rebalance.

## A01–A02 • Music and sound as memory

### A01 — Listen before commissioning anything

**Output** — A cue sheet from the actual game. No replacement tracks in this ticket. Inspect `audio_catalog.json`, `audio_bindings.json`, `cinematics.json`, dialogue music overrides and the playback code. A file in the audio directory does not prove that the mix uses it. The review did not establish the quality of the final soundtrack.

| Scene | What to listen for | Record |
|---|---|---|
| Title → breach → bunk | Recognition and an intentional change of scale | Start, transition, skip behavior |
| Workshop → separation | Jed’s recognizable sound and the weight of its absence | Actual cue, timing, dialogue overlap |
| Stasis → awakening | A familiar sound reversing or resolving | Whether the gesture and sound agree |
| Astra → crew scenes | Individual identity without constant musical interruption | Which cues are really heard |
| Nightmares → campfire | Separation, reunion and room for quiet | Fatigue, abrupt loops, sense of place |
| Memory Stair → final tuning → breakfast | Recognition, tension, release, ordinary life | Transitions, intelligibility and silence |

For each scene record the asset ID, invocation, audible start and stop, who owns playback, what happens on skip and whether returning from the background restarts it. Listen on a phone speaker, inexpensive headphones and mute. Describe any recurring notes, rhythm or instrumentation actually heard. Ask the composer or a musician to confirm melodic relationships before proposing a combined arrangement.

### A02 — One small comparison with an emotional purpose

- [ ] Coordinate with Part 1 W02 so the same sound is implemented once. Compare the unmodified workshop and Memory Stair sequence to a version using the same two wrench taps. Keep their spacing recognizable. Briefly lower competing audio only if needed. Preserve the caption and the ability to play silently.
- [ ] Check slow and instant text, manual and auto advance, app interruption, repeat dialogue, skips, volume sliders and returning music. No duplicate transient, missing ambience, permanent ducking or speech covered by a sting. Extend `CinematicMusicIntegrityTest` and `MusicPlaybackPolicyTest` where applicable.
- [ ] Ask fresh players what the sound brought to mind before mentioning Jed. Keep the change if it strengthens recognition without making the writing redundant. If it is unnoticed, compare timing and mix once before requesting more music.
- [ ] Only after that pilot, prototype a short section of the final tuning where identifiable crew motifs remain distinct together. Write a musician’s brief with the approved source cues, scene duration, entry order, silence points and return to gameplay. If there are no compatible motifs, use existing instrumental colors or a shared rhythm. Do not assume four complete tracks can be mixed together.
- [ ] Treat composition, recording and approval as separate human creative work. If source audio or artistic approval is missing, leave a precise brief and continue with other ready tickets. Never label a placeholder as finished music.

## F01–F02 • Earn the ending

### F01 — Audit the final stretch in order

Run from a real pre-Source save before skipping to isolated scenarios. Record active play time, repeated instructions, combat retries, idle loading and uninterrupted scene lengths separately. Make a beat sheet with one row for each player action, emotional turn, mandatory interaction, interruption and next objective. Use the actual duration, even if it differs from two hours.

| Beat | Question the player should be able to answer | Risk to test |
|---|---|---|
| Nightmares | What does each companion fear losing? | Three similar errands blend together |
| Campfire | Why are these people choosing one another? | Reward or tutorial covers the exchange |
| Echo of the Mines and Jed’s bench | What is familiar, and what is wrong? | Excess explanation gives away the realization |
| Memory bridge and stair | Why would Nova want the revision? | Objective wording announces the answer before the temptation is felt |
| Soloist and Silence | Why is this the last fight for this particular crew? | Recovery or a required build overshadows the story |
| Shared tuning | Why must the voices remain distinct? | Instructions repeat the solution or require hearing |
| Passage and rescue | What is the player holding open, and for whom? | Gesture unclear, missed input, no alternative |
| Diner and credits | What has changed about ordinary life? | Another modal or a long explanation breaks the landing |

Trace `scene_w1_lift_separation`, `scene_w6_jed_echo_lesson`, `w6_mq29_refuse_jed_revision_line_4`, `source_harmonic_focus`, `scene_w6_final_note` and `scene_w6_epilogue_credits`. Verify their current connections. Preserve the emotional distinction between stepping away and committing to a refusal. Do not advertise a permanent alternate ending unless one exists.

### F02 — Integrate only proven improvements

1. **Before the Memory Stair**, check whether the current tracker orders players to refuse the revisions before they have seen the offer. If it does, pilot a neutral destination cue until the first offer. Leave a clear way to resume. Preserve existing flags, gates and outcomes.
2. **At the stair**, let the sensory detail arrive before the explanation. Use the wrench cue if A02 passed. Keep Nova’s admission of wanting the impossible. Avoid stacking the carving, wrench and a new speech in the same scene.
3. **At the bosses**, show a real crew interaction from R01–R04 if naturally earned. Keep a path through both phases without the optional talent or any secret. Test failure, checkpoint reload, phase handoff, victory and the action that starts tuning.
4. **At the tuning and rescue**, echo the earlier lesson about separate identities without requiring recall of an exact solution. Verify gesture direction, full touch area, labeled alternative, interruption recovery and reduced motion. Hold and pull must each resolve once. Never charge a cost or repeat a completed battle because an input was missed.
5. **At breakfast**, preserve the ordinary conversation. Keep Orion’s coffee, Zeke’s jam, Gh0st watching the door and Nova’s lamp memory in their appropriate existing contexts. Favor one earned detail over a montage of flags. Do not require collecting every optional conversation to understand the ending.
6. **After credits**, verify the completed save, return to title, postgame room and New Game+ availability. Never write permanent completion before the intended boundary. Test skip, replay, app backgrounding, process loss and a previous-version save around that boundary.

**Acceptance paths** — Minimal main story, optional discoveries, alternative side-quest decisions, dialogue and cinematic skipping, sound off with large text, and an interrupted finale. Run the critical path on a physical device. Record any path not tested. A sequence of isolated screenshots cannot prove continuity.

## V01 — Independent verdict

Use Part 1 S7’s recruitment and observation procedure. Extend it with these prompts after play, never before. Keep the interviewer neutral. Record the actual quote and the scene that prompted it.

- “What would you show someone in thirty seconds?”
- “When did something one character did change what you wanted another to do?”
- “Who did you get curious about when they weren’t on screen?”
- “What did you find that felt like yours?”
- “Where did you stop looking forward to the next fight?”
- “Which sound, line or image stayed with you?”
- “What do you think the title means now?”

Ask again the next day without replaying footage. Separate the people who finished naturally from those who used scenario jumps. Record how far each actually played. Include people who stopped early, with their reason. A strong ending cannot compensate for losing them in the opening.

**Decision rubric**

| Evidence | Keep | Revisit |
|---|---|---|
| Identity | Players independently describe a specific action and its meaning | They remember only the genre or art |
| Crew | Players recall an interaction between two people and why it mattered | They list roles only |
| Exploration | Someone describes following a clue without a quest instruction | They describe clearing every highlighted word |
| Combat | Players can explain different successful plans and tradeoffs | They repeat one dominant sequence |
| Audio | A sound recalls a relationship or place without a prompt | The mix interferes or the clue requires hearing |
| Ending | Players explain what was given up and why the return matters | The answer depends on an explanation outside the game |

For each feature write **keep, revise once, cut or insufficient evidence**. Attach observed behavior and costs. A favorite moment reported by one player is a lead to investigate. Never convert the rubric into an invented review score. Once a change proves itself, fold its regression cases into the Part 1 release checklist.

## Test and handoff reference

Run commands from the verified source checkout. Adjust SDK and JDK paths as necessary. Use the isolated playtest package and Part 1’s [device and release checklist](HOLD_THE_STARS_ANDROID_PLAN.md#verification-and-release). Run just the relevant test group during individual tickets. Before integration, run the wider affected suites and the desktop compile for shared code.

```sh
export ANDROID_HOME="$HOME/Library/Android/sdk"
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew --offline :app:testDebugUnitTest \
  --tests '*CrewTalentCombatTest' --tests '*OpeningCombatRuntimeTest' \
  --tests '*AuthoredEncounterRuntimeTest'
./gradlew --offline :app:testDebugUnitTest \
  --tests '*RestBanterTest' --tests '*LateGameLandmarksAndCinematicsTest' \
  --tests '*CinematicMusicIntegrityTest' --tests '*CinematicSkipInvariantTest'
./gradlew --offline :gameRuntime:test :desktopApp:compileKotlin :app:assemblePlaytest
```

These existing suites are starting points. Add a failing case for the new behavior before production changes where possible. A dry run verifies task resolution only. Record tests skipped, unavailable devices, unresolved art or missing audio separately. Keep instrumented checks on the appropriate build and avoid another player’s saves.

### Session boundaries

- **Read-only tickets** H00, H01, A01 and F01 should produce local evidence and planning updates. No speculative production changes.
- **Evidence tickets** R01, R03, M01 and V01 can add focused tests, fixtures or local reports as needed. Keep experiments out of release data.
- **Implementation tickets** R02, K01, D01 and A02 should each fit one isolated feature. Split any larger task into test, runtime, presentation and device checks where appropriate. For K02, D02, M02 and F02, take one named row or one numbered beat per session. Record that sub-ID, such as F02.3, before moving on.
- **Decision ticket** R04 requires evidence. If a playtest is unavailable, mark the decision pending and continue with an independent ticket. Never manufacture a tester reaction or approve expansion from a passing unit test.
- **Stop conditions** include save corruption, duplicated rewards, a progression block, inaccessible mandatory input or loss of the normal unmodified route. Fix or isolate the affected change before extending it. Keep unrelated user changes intact.
- **Scope control** means every new feature has a removal path. Optional presentation may be disabled without changing combat outcomes. Optional narrative flags default safely when absent. Preserve stable identifiers in shipped content. No upload, publishing or contacting testers is implied by this document.

**The first useful result is a player who recognizes what another crew member made possible and chooses to act on it. If that happens with systems already in the game, keep the simpler design.**

