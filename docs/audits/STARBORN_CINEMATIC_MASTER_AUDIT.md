# Starborn cinematic master audit

**2 December 2026 · Android and desktop · baseline `a28efd7b`, updated after the World 1 editorial pass**

**Story verdict.** Starborn tells the crew’s story well when people reveal themselves through a specific act. Jed has already tried jamming the lever with a wrench. Nova tells a panicking Zeke where to hook his arm. Much later, Zeke steadies her saucer with one finger. Those details make the relationships intelligible across worlds. The weaker scenes give the caption all the work at the very instant the player most needs to see or hear what changed. The largest payoff at risk is the failed grasp in World 5 and the successful rescue in World 6. World 1 now gives two of those consequences their own pictures. The revised Cargo Lift carries Jed’s harmonica from the goodbye into Nova’s unanswered call and Zeke’s reply.

## Storytelling by world

| World | What the player can take away | Where the scene loses them / first editorial change |
|---|---|---|
| 1 · The mines | Jed has tried jamming the lever with a wrench. When Nova calls him from the lift, the player understands exactly why he stayed. In the pod she does for Zeke what Jed just did for her. | The new cut gives the severed seal, the Harmony receiver and the unanswered radio distinct moments. Ask a first-time player who answered the radio, who detected the Fork and why the pod would not turn. |
| 2 · Sector 9 | Opening the pod reverses the action the player took to seal it in the prologue. Gh0st lowering his rifle and later offering his hand turns trust into something visible. | Anchor Drill spends four taps getting from truce to danger. Keep “The rifle stays off our backs.” Give the empty command channel and the offered hand one clear picture before the player synchronizes the current. The bridge’s choice of reading the guidance or asking Orion earns more player involvement than another swipe would. |
| 3 · The Spire | The Lens reading Nova back is an effective reversal. The change from cool vault light to the red security grid makes its consequence immediate. | The flight asks players to track a security curtain and a separate planetary Shield. A blue grid and the reused sunlit cockpit muddy that distinction. Show the intact Shield above the breached curtain, darken the view outside the cockpit, and shorten Zeke’s line to leave room for relief after the crossing. |
| 4 · The Foundry | “Leave it. There’s a way out behind you” gives Gh0st a convincing way to spare someone without forgiving him. The later coup pays off Vale’s borrowed authority from the Spire. | End the dock scene on the lowered blade and open hatch. The last sentence explains a decision we already understand. For the coup, put the ownership change on the flight display when the seal sounds. Two talking faces alone ask the player to do too much work with the register dialogue. |
| 5 · The Ring | Elara and Gh0st meeting hands at the glass makes the cable and the rescue personal. Vale’s “One voice. A solo” gives his ambition a memorable sound. | Vale’s finished rift is visible before he tears space. Save that image for the blast. Later the caption claims four hands hold while the insert shows two hands apart. Let the hold visibly catch for an instant, then break under an external force. The player should understand why a successful input still ends in loss. |
| 6 · The Source | “I can hear you. Keep talking” is the line to build the ending around. After a campaign about networks and voices, Nova can still hear Zeke. The diner gives that loss an everyday consequence. | “Five protocol signatures,” “manual bus,” “regional corridor” and “root access” arrive amid the rescue. Keep the one term the player needs for Nova’s decision. Move the rest earlier or show it on the failing instrument. Stay with her hand and face when the connection dies. Withhold the crossing wide until Gh0st has caught Elara. Let a small rattle draw the eye to Zeke steadying the saucer in the coda. |

**Where input earns its place.** Keep the prologue seal / World 2 unseal pair, the pod brace, and the W6 bench pull. Each gesture has a physical verb, a visible object and a consequence. The three similar upward swipes for launch or flight risk becoming a generic continue button. In *Through the Curtain*, for example, Orion says “Three. Two. Now.” in a single line and the swipe waits for input. If the count matters, deliver the calls as timed beats and let the ship cross on the player’s cue, with a forgiving window and an accessible advance. At Titan Dock, let the player witness Gh0st choosing mercy. A timed button press there would distract from whose decision it is.

**Where sound earns its place.** A radio with no reply, a hand losing contact, a saucer rattling and a voice heard after the Source goes quiet are four different sounds with four different jobs. In the revised lift, one shutter separates them, a carrier opens on the player’s tap, and a different squelch introduces Zeke. The same score continues underneath. The diner has a score but no step effect for the saucer. Audition a single small ceramic rattle against that score before adding another line. In the finale, try pulling the network texture away at the instant Nova lets go, then give Zeke’s line room before Nova’s theme enters. Final cue levels and the length of those spaces need a listening pass at player pace.

[Inventory](#inventory-and-evidence) · [Shared engine](#shared-cinematic-engine) · [World 1 benchmark](#world-1--mining-colony-and-prologue) · [Archive films](#great-frontier--ten-optional-films-on-the-astra) · [Issue register](#issue-register-and-acceptance-checks) · [Playtest record](#playtest-record-to-maintain)

## Inventory and evidence

| Material | Coverage |
|---|---|
| Main cinematic catalog | **60 distinct IDs, 187 beats**. The 24 illustrated-format entries comprise 23 illustrated story scenes and one special room fade. The 36 card entries comprise two World 1 side stories, nine utility/story/test entries and 25 location/showcase cards. Every ID has an assessment or entry below. |
| Illustrated story scenes | Opening and W1 **6**, W2 **4**, W3 **2**, W4 **3**, W5 **3**, W6 **5**. Across 138 beats there are 104 tap advances, 19 timed advances and 15 gestures. All 23 permit scene skip. The 682.55 seconds of authored durations describe camera moves and timers. A playthrough can run shorter or longer. |
| In-world cinema | **10 Great Frontier films**, separately authored in the Astra archive. The two playable room sequences, Sector 9 gate reveal, scripted travel and area-entry overlays are included where they affect continuity or control. Ordinary NPC conversations are covered at their handoffs to these sequences. |
| Source and assets | Inspected current text, event gates and nested completion actions, both renderers and every distinct story illustration as a full source frame, including the wordmark. All 59 distinct step image paths resolve. All 87 distinct explicit image/portrait paths resolve. All 61 distinct playable catalog audio IDs resolve to a catalog entry and an on-disk asset. The additional music values `silence` and `stop` are commands. All 52 cinematic calls nested or direct in events.json resolve to 51 catalog IDs. Explicit voice cues in catalog steps total zero. |
| Runtime evidence | With the existing built runtime and current catalog, 60 ordinary coordinator completions and 60 immediate coordinator skips invoked their callback once in isolation. A separate queued-follow-up probe failed on both paths. Two existing desktop snapshot tests passed in a temporary directory, including the new-game exploration route, input interception, gesture accessibility actions, audio command dispatch, timed beats and bunk arrival. Inspected the corresponding 1024×768 breach, stasis and title stills. Audio-file durations below were measured from the media. |
| Desktop progression checks | Six additional focused tests passed with disposable saves and recording audio. W2 covered Orion recruitment, the drill on reload, and the Astra bridge route via Orion into the sewers. W4 covered full advance and skip through the coup to Executive Dock, including the incoming room score and absence of duplicate arrival dialogue. W6 resumed a pending finale in a fresh runtime, reached the new world with both completion flags, awarded 3,000 XP once and retained that state across another reload. The W6 test had no unrelated scene queued. [W2 tests](../../desktopApp/src/test/kotlin/com/example/starborn/desktop/World2NarrativeDepartureTest.kt#L54) · [W4 tests](../../desktopApp/src/test/kotlin/com/example/starborn/desktop/Worlds456PublicInteractionTest.kt#L230) · [W6 test](../../desktopApp/src/test/kotlin/com/example/starborn/desktop/Worlds456PublicInteractionTest.kt#L325) |
| World 1 revision checks | Eleven Android-side JVM checks passed for authored media, music and World 1 progression. Four desktop playback and workshop tests passed. On an Android 37 emulator, the actual calibration puzzle opened the Fork scene, and the launch-console route through Zeke’s conversation and cinematic completion reached the Sector 9 crash site with World 2 tracked. In the Android screening room the seal and red receiver stayed visible above the original location captions on a 1080 × 2400 display. A real touch drag grounded the circuit and advanced to the discharge. [Launch route test](../../app/src/androidTest/java/com/example/starborn/LaunchConsoleInstrumentedTest.kt#L25) · [Counter-tuning test](../../app/src/androidTest/java/com/example/starborn/NarrativeSystemsInstrumentedTest.kt#L128) |
| Beast hit and caption follow-up | Measured the outgoing music gain in the Android emulator’s screening room. It fell from about −5 dB through −12, −19, −32 and −66 dB to silence before the logo cue. Inspected the workshop and Harmony cutaways in their narration boxes and Nova’s radio call in her portrait dialogue box. The desktop campaign test observed a 3,800 ms stop at the Beast hit and then the title entry. All six focused asset and playback checks passed. |
| Open verification | Automated desktop playback used a recording audio driver and a controlled clock. Source frames show staging before platform cropping and overlays. Speaker balance, musical phrasing, felt pauses, haptics, enlarged captions and the untested campaign handoffs still require the indicated playtests. |

The design review asks whether a first-time viewer can establish the space, identify the cause of each change, read the character's response and understand the next playable action. It also asks whether the framing, sound and input reinforce that same beat at normal and accelerated pace.

The scene headers link to the catalog and event owner. Counts give beats, distinct authored images and nominal duration. The beat strip reads left to right with **T** for tap, **A** for timed and **I** for interaction. Priorities reflect player impact. P1 covers progression, accessibility or a central dramatic payoff. P2 covers perceptible pacing, continuity and presentation. P3 covers polish or audit tooling.

## Shared cinematic engine

**Dispatch and recovery.** The parser accepts silent visual beats with an explicit empty text field. Omitted text and line drop a step. Lookup indexes by ID, so duplicate IDs would replace earlier entries. The current catalog has unique IDs and a nonempty step list for every scene. The event runner continues through sibling actions while a scene is playing. Only work nested under `on_complete` waits. Sixteen cinematic calls have a nonempty completion block. Their pending scene IDs persist in the save, and recovery looks for a unique matching action and restarts that scene from beat one. Earlier grants are outside the replay. Presentation-only scenes such as the cargo lift, Orion's awakening and Rylos at the hatch can be interrupted after the story flag has advanced without this replay protection. Use the event owner in each assessment when testing. [Parser](../../gameRuntime/src/main/kotlin/com/example/starborn/data/assets/CinematicAssetDataSource.kt#L46) · [Dispatch](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/event/EventManager.kt#L276) · [Recovery](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/event/EventManager.kt#L19) · [Save serialization](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/session/GameSessionPersistence.kt#L554)

**P1 · A queued scene can erase the credits callback.** Reproduced in the coordinator. Start Final Note, queue another valid scene, and start Epilogue from Final Note's completion, as the authored finale does. Both full advance and immediate skip produced only the finale and queued-scene callbacks. The coordinator clears the active slot, calls completion, then unconditionally promotes the queue head, overwriting the epilogue installed by completion. In the authored chain, game completion and warp occur first. Credits-seen and quest untracking belong to the lost callback. An ordinary playthrough with a competing trigger is still unverified. Serialize starts across callback execution, specify ordering, and verify all three callbacks fire once, after both advance and skip. Test save/reload between game-complete and credits-seen. [Coordinator](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/cinematic/CinematicCoordinator.kt#L100) · [Ending chain](../../app/src/main/assets/events.json#L10694)

**P1 · Android has two versions of the same player state.** Exploration maps gesture, advance mode, VFX, tail fade and music cue into the illustrated overlay. Combat builds its own partial copy, omitting those fields, and its host supplies advance alone. The overlay's default skip action is empty. An illustrated tap scene rendered there falls back to timed steps and can display a skip control that does nothing. At Titan Dock and The Silence Rises originate in encounter victory events. Capture the last combat frame through the first exploration frame to establish which host actually presents them. Route both through the shared mapper and wire skip wherever it is displayed. [Combat mapper](../../app/src/main/java/com/example/starborn/feature/combat/ui/CombatScreen.kt#L263) · [Combat host](../../app/src/main/java/com/example/starborn/feature/combat/ui/CombatScreen.kt#L1637) · [Default skip](../../app/src/main/java/com/example/starborn/feature/exploration/ui/ExplorationScreen.kt#L8719) · [Exploration mapper](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/viewmodel/helpers/CinematicPlaybackManager.kt#L57)

**Time and reading.** A per-step latch protects against a simultaneous advance and timer. On illustrated tap beats the first tap can reveal text and the next advances. Gesture completion can advance while the corresponding caption is still printing. With optional automatic dialogue enabled, most tap scenes wait 1.6 seconds after reveal. Intro tap beats use the authored duration. Timed beats have their own clock. Android gates that clock on RESUMED, but its optional tap timer lacks the same lifecycle guard. Desktop gates both on foreground. Resume can restart an interrupted timed wait. Verify with a long line, prologue title, backgrounding mid-fade, and a returning reader. The shared illustrated narration uses 12 ms per character, subtitles 14 ms where typed, and Android standard card narration 28 ms. Treat these as reveal speeds, not sufficient reading time. [Advance guard](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/cinematic/CinematicAdvance.kt#L9) · [Android timers](../../app/src/main/java/com/example/starborn/feature/exploration/ui/ExplorationScreen.kt#L9216) · [Desktop timers](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopCinematicOverlay.kt#L445) · [Narration](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/cinematic/CarbonCinemaComponents.kt#L1456)

**Composition, camera and accessibility.** On Android the frame crops to fill, with a 1.06 minimum bleed factor for ordinary art. Desktop keeps a fitted portrait center and blurred, reflected side extensions. The bottom caption and centered gesture control compete with foreground hands. Successive beats using the same file inherit its on-screen transform and suppress the dissolve, even if the JSON says cut or fade. On distinct files a normal dissolve lasts 520 ms. Restrained drift can guide attention, but it cannot reveal a changed pose that the illustration never depicts. Both platforms can suppress camera translations, breathing and shake while the authored scale move remains. Android also reads system reduced motion. Check slow zoom, particle motion, blackout and flashes independently. [Android framing](../../app/src/main/java/com/example/starborn/feature/exploration/ui/ExplorationScreen.kt#L9286) · [Desktop frame](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopPortraitBackdrop.kt#L51) · [Shared effects](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/cinematic/CarbonCinemaComponents.kt#L162)

**Sound also directs the camera.** Score commands go through the exploration audio router, with room music restored at exit. Step effects use the UI audio layer. Specific cue names independently trigger flash, roll, shake and haptics. Changing Foley can therefore alter the camera. The Foundry landing scrape inherits a shield-deflection jolt and the descent inherits launch thrust. Preloading images cannot guarantee that an unready frame is visible when its cue fires. Compare cold and warm playback before changing cue delays. Also test silent music, hold duck/release, early skip, next room and successive scenes. A score-stop command addresses music only. Ambient, one-shot tails and dialogue murmurs can remain audible. [Music ownership](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/viewmodel/ExplorationController.kt#L2443) · [Audio routing](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/audio/AudioRouter.kt#L361) · [Android impulse mapping](../../app/src/main/java/com/example/starborn/feature/exploration/ui/ExplorationScreen.kt#L9613) · [Desktop impulse mapping](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopCinematicOverlay.kt#L872)

**Interaction and handback.** Gestures enact fixed outcomes. Directional drag, hold and tap can make a physical action meaningful without adding a branch. Players can release or retry and the accessibility action completes the prompt. Hold-to-skip takes about 0.62 seconds and exposes a semantic click. Five short scenes request the shared exit curtain. It closes over 360 ms, commits after a black frame, then reveals over 480 ms. A sequence of tiny scenes can consequently feel longer than its scene timings suggest. On the two room setpieces, check that at least one eligible control is visible when normal navigation is suppressed. On fast touch and keyboard input verify that an action completes once and never activates the room control underneath. [Prompt](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/cinematic/CarbonCinemaComponents.kt#L664) · [Skip](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/cinematic/CarbonCinemaComponents.kt#L1651) · [Exit](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/cinematic/CarbonCinematicExit.kt#L35) · [Room controls](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/presentation/RoomSetpiecePresentation.kt#L9)

## World 1 · Mining Colony and prologue

The benchmark is the legibility of a changing relationship or physical state. The player sees the intact door before it buckles, hears an unanswered radio before Zeke makes contact, and sees both occupants brace before the canopy breaks. Keep a readable silhouette at phone size, let one sound identify the turning point and return control with a clear next action. The current revision puts the launch and crash sounds on their matching pictures. Its two new illustrations occupy moments where the original cut depended entirely on narration.


### The Signal · Twenty Years Earlier

11 beats · 9 images · 65.2 s · `ATIATIAAAAA`. [`intro_prologue`](../../app/src/main/assets/cinematics.json#L676) · [New-game bootstrap](../../app/src/main/java/com/example/starborn/di/AppServices.kt#L477)

The intact and buckled doors match in angle. The player can see a containment failure before the warning has finished reading. The gloved cylinder, upward launch and pod seal turn an abstract signal into two actions. The answer image is an empty observation window, so the answering sound must communicate distance and agency. The pod close-up and hand against glass are a well-earned reversal. The 2 s lock and 5 s stillness contain no dialogue. The authored score now drops to 65% for the lock and 55% for the stillness, and the glass impact starts a 3.8-second music fade across the picture closing to black. Both the campaign and screening room read the fade from this shot. The existing 1.6-second black beat separates it from the piano entrance. The stroke of the logo and planetary horizon read in the desktop captures. The wordmark occupies 29.2 s, with a 6.5 s entrance and 8.2 s tail against a 28.74 s music file. The director approved the full wordmark hold as a breather before Nova’s bunk. Check whether one-handed players can launch and seal while reading the speaker’s line. [Breached door](../../world_assets/src/main/assets/images/cinematics/intro_v3_02_door_buckling.webp) · [Stasis close-up](../../world_assets/src/main/assets/images/cinematics/intro_v4_07_stasis_stillness.png)

### New Game Fade In

1 beat · 0 images · 4 s · room reveal. [`new_game_fade_in`](../../app/src/main/assets/cinematics.json#L260) · [new_game_spawn_player_and_fade](../../app/src/main/assets/events.json#L411)

The four-second image-free reveal is a separate controller fade into Nova's bunk. The asset specifies no wake cue. The cut from cosmic scale to a room the player can examine works if the darkness reads as a bunk with the lights off. Check the first available action, the room's actual score and absence of a one-frame room flash after both watching and skipping the title. [Special renderer](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/viewmodel/ExplorationController.kt#L1252)

### Cutter Sweep

1 beat · 1 image · 4.4 s · `T`. [`scene_cutter_sweep`](../../app/src/main/assets/cinematics.json#L863) · [w1_mq01_cutter_surge](../../app/src/main/assets/events.json#L987)

A strip of steel dropping to the bench and a steady coolant needle give the player two concrete signs of a successful cut. The orange work light leads the eye to Nova's hands. The cutter sound runs 3.33 s against a player-paced beat. Rapid advance can carry it into the event's plasma arc. The completion sets cutter-under-load and hands control to **Cut bench power**. Keep this short and test that the player notices the control change before reaching for another cinematic tap.

### Live Cutter Test

3 beats · 2 images · 10.4 s · `ATT`. [`scene_cutter_surge`](../../app/src/main/assets/cinematics.json#L886) · [w1_mq01_cut_test_power](../../app/src/main/assets/events.json#L1052)

The result of cutting power is surprising and specific. A dark bench still conducts blue light, then the cut underground reveals the old seal. The first 1.5 s arc lowers the existing score. A new insert shows cyan light escaping the broken metal seal. The caption gives only its location, “Beneath the workshop,” and the distant rumble connects it to the work above. [Broken seal](../../world_assets/src/main/assets/images/cinematics/w1_buried_seal_v1.webp) A phone at low brightness may lose the lit line next to Jed. Check the line before reading Nova's caption, then the rumble tail against the return to Jed's dialogue. Verify the cutoff clears, grants occur once and Shift Clearance starts even on a skip.

### Calibration Handshake

6 beats · 4 images · 28.5 s · `TITTTA`. [`scene_relic_sync`](../../app/src/main/assets/cinematics.json#L394) · [w1_mq03_touch_relic](../../app/src/main/assets/events.json#L2460)

Nova is caught in the live cradle when the slide prompt appears. The player grounds the circuit, then sees the discharge run into the floor. Her next line, “I held my breath. That second beat kept going,” makes the anomaly personal. The Fork rises. A timed cut to a red Harmony monitor repeats the two notes first heard with Nova. The monitor’s response lets the player know something Nova cannot yet see. Test whether a first-time viewer connects the two sounds on a phone and can identify the receiver while its narration box is up. [Harmony receiver](../../world_assets/src/main/assets/images/cinematics/w1_harmony_receiver_v1.webp)

### The Cargo Lift

4 beats · 3 images · 18.3 s · `TIAT`. [`scene_w1_lift_separation`](../../app/src/main/assets/cinematics.json#L1751) · [w1_mq04_complete](../../app/src/main/assets/events.json#L2809)

The reported dropout came from an explicit score stop on a panel that waited for input. Jed’s looping acoustic theme now starts in the seven-line goodbye and carries across the widening gap. Nova grips the rail as Jed slips out of sight. The shutters close once, on the cut to her radio. The music lowers under **Tap to call Jed**. Activating it opens the carrier and puts “Jed? Come in.” on the same picture. It stays there for 2.5 seconds. Zeke’s squelch and lantern arrive together, and the score lifts under “Nova. I’m still here. Follow my light.” Nova’s call uses the opening cinematic’s portrait dialogue box. The two mine cutaways also use its framed narration style. [Goodbye](../../app/src/main/assets/dialogue.json#L192) · [Radio and lantern](../../app/src/main/assets/cinematics.json#L1771)

**Verification.** A desktop route test starts with Jed at the Cargo Lift, follows the full conversation, holds at the radio for 12 seconds of presentation time, activates the prompt, verifies that the audio driver receives the carrier and reply in order, then advances into the next quest. It checks that the single looping music playback receives no stop through Zeke’s reply. The 87.25-second cue has a 25.382–68.228-second loop inside the recorded phrase. Listen on a physical phone and headphones for whether the harmonica masks the carrier or the squelch crowds his first word. A first-time player should be able to say who Nova called and who answered. Check recovery after closing the game on the radio beat. [Playback regression](../../desktopApp/src/test/kotlin/com/example/starborn/desktop/DesktopCinematicSnapshotTest.kt#L105)

### Planetary Impact

7 beats · 5 images · 33.6 s · `TTTTITA`. [`scene_launch_crash`](../../app/src/main/assets/cinematics.json#L506) · [w1_mq05_use_nav_console](../../app/src/main/assets/events.json#L3159)

The capacitors supply thrust and the Chime sets the course. The new shield line identifies the pod as the object spinning toward Sector 9. Zeke tries the stick. Nova gives him something he can still do, “Hook your arm through the frame. I’m here.” The hold belongs to that instruction. The next shot keeps their arms together, with rain on the hull. A 3.8-second wordless canopy impact closes the scene. The shield flash is confined to contact. The combat arc and repeated emergency effects no longer compete with Nova’s reassurance. The cinematic owns launch and impact, so the quest callback no longer repeats either cue. Android instrumentation advanced through the scene and confirmed the Sector 9 crash site and tracked World 2 quest. Verify the quick-skip audio handoff and the rain on a small speaker. [Launch event](../../app/src/main/assets/events.json#L3159)

### Protocol Decryption

3 beats · text cards · reader-paced. [`scene_sq04_hack`](../../app/src/main/assets/cinematics.json#L633) · [w1_sq04_compile_spoof](../../app/src/main/assets/events.json#L16377)

Three player-paced cards make the unplugged cable, Chorus signature and removable key intelligible. Boot and success cues bookend the work. A short “KEY COPIED. NO TRANSMISSION.” confirms success as Nova pockets the only copy shown. Test whether players remember the name Chorus after dismissing the reward. The override is set before playback and payout is a sibling action. Check that its notice leaves the reveal visible.

### The Last Shift Logs

4 beats · text cards · reader-paced. [`scene_sq05_datapad`](../../app/src/main/assets/cinematics.json#L653) · [w1_sq05_read_datapad](../../app/src/main/assets/events.json#L3451)

The battery warning motivates reading now. The miners' first-person shift logs and Nova trying the dead power key make a stronger memorial than a generic lore reward. Shorter first-person entries keep the knocks between drills, the counted waves and “We didn’t abandon the shift.” Four text-only cards leave pacing with the reader. The one opening datapad cue makes the last silence possible. Test enlarged text on the two long quoted cards and the instant a quest/item notice arrives. Delay that presentation if it spoils the last failed keypress.

## World 2 · Sector 9 and the Astra


### Twenty Years

2 beats · 2 images · 11 s · `IA`. [`scene_w2_orion_awakening`](../../app/src/main/assets/cinematics.json#L1621) · [w2_mq03_apply_alignment](../../app/src/main/assets/events.json#L16686)

Swiping up reverses the prologue's seal. A blue full-height chamber gives way to a close view of Orion bracing at the lip with someone reaching in. This is a reunion the art can tell without a line. The release cue is attached to gesture completion, followed by a 6.8 s wordless auto hold under the Sector 9 theme. Verify players recognize Orion, identify the helper and feel the weight of his first breath before the room returns. The awake milestone precedes the scene.

### Anchor Drill

10 beats · 3 images · 46.2 s · `TTTTTTTITT`. [`scene_anchor_drill`](../../app/src/main/assets/cinematics.json#L937) · [w2_mq04_anchor_drill](../../app/src/main/assets/events.json#L4198)

Gh0st agreeing to lower the rifle earns his later offer of a hand. In contrast to World 1's solo grounding, the player now divides current between four people. Four truce beats hold one group frame, then four crisis beats hold another. In the crisis picture the crew is already clustered around Nova before Orion calls them in. The arc marks the mistake and bowl resonance lands on the steady circuit. Try a tighter view of the open hand at the moment of consent and trim the intervening command if the picture does that work. Check whether a first-time player can explain why Gh0st joins before the Link tutorial appears.

### Airlane to the Spire

2 beats · 2 images · 11.4 s · `AT`. [`scene_w2_astra_departure`](../../app/src/main/assets/cinematics.json#L1667) · [w2_mq05_confirm_departure](../../app/src/main/assets/events.json#L17002)

The bright ship climbing from green terrain and the crewed cockpit earn Zeke's “She's holding.” The launch sound and his theme establish pride before forced guidance takes it away. The film deliberately hands control back to the bridge. Players may inspect guidance or ask Orion, then commit to the same low route. Preserve that opportunity to investigate. Play each path through the alarm on handback and check whether the changed controls make the threat clear. [Bridge sequence](../../app/src/main/assets/events.json#L17057)

### Below the Streetlights

2 beats · 2 images · 10.6 s · `AT`. [`scene_w2_astra_descent`](../../app/src/main/assets/cinematics.json#L1707) · [w2_mq05_commit_descent](../../app/src/main/assets/events.json#L17136)

The exterior approaches a purple vertical city, then cuts to a parked ship on a wet floor. “Keep the lights off” is an economical reason to play quietly. The theme drops in gain and the touchdown has its own 2.64 s cue. The approach, however, calls the same launch sound and thrust motion as the departure. Check whether the audience reads descent with the sound on and the image alone. Preserve the separate touchdown, lower the approach impulse if it implies a second takeoff, and verify both in-flight flags clear on arrival at the sewers.

## World 3 · The Spire


### Burn Notice

4 beats · 2 images · 19 s · `ITTT`. [`scene_w3_lens_heist`](../../app/src/main/assets/cinematics.json#L1833) · [w3_mq14_take_lens](../../app/src/main/assets/events.json#L6052)

The radial light around Nova in the vault cuts to a red shutter grid with the crew small in frame. The change of scale tells us who controls the building. Sliding to take the Lens, hearing it resonate and discovering that it reads Nova back is a good three-part reveal. The lockdown changes both the cue and the score. The alert strip, strobe and all-caps security line are three competing alarms. Verify the roof objective is readable with flashes disabled and the next dialogue adds the delegation of power that matters for World 4. Thorne's follow-up already grants Vale recovery access. Keep that political detail there. [Follow-up](../../app/src/main/assets/dialogue.json#L1451)

### Through the Curtain

6 beats · 3 images · 25.6 s · `TITTTT`. [`scene_w3_foundry_flight`](../../app/src/main/assets/cinematics.json#L1909) · [w3_mq15_launch_astra](../../app/src/main/assets/events.json#L6419)

The exterior already shows the Astra crossing a red fissure in a blue grid. Alternating bridge and exterior makes Orion's count playable. Both the intact planetary Shield and the local curtain use a blue grid, and the reused World 2 cockpit still has bright green scenery outside. First ask players which barrier they crossed. If they cannot tell, alter the window backing or silhouette of the local curtain before adding another wide shot. The switch from Zeke's theme to Foundry music marks a genuine change of world. The final strut scrape borrows the deflection sound and jolt, followed by a launch-style travel animation. Audition from “She's through” until the player can move on volcanic glass. A ship that has landed should feel settled when the destination appears.

## World 4 · The Foundry


### The First Shape

4 beats · 1 image · 18.4 s · `ITTT`. [`scene_w4_anvil_forged`](../../app/src/main/assets/cinematics.json#L2020) · [w4_mq19_take_anvil](../../app/src/main/assets/events.json#L7631)

A close working triangle between Nova, Gh0st and the light above the forge echoes the World 1 bench. Holding to bend Source, then failing after one breath, teaches a constraint through action. The lattice remains visible in the same illustration and effect tags after the text says it fractures. The anchor chime, plasma arc and distant hydraulic rumble do provide three distinct beats. Give the fracture a visibly different state before the Walker is heard. The event also dispatches a message summarizing the cooled construct and approaching Walker immediately after starting the scene. Check its visibility/timing and remove repeated explanation where players have already seen the consequence.

### At Titan Dock

4 beats · 1 image · 17.4 s · `TTTT`. [`scene_w4_rylos_spared`](../../app/src/main/assets/cinematics.json#L2101) · [w4_mq20_defeat_titan_walker](../../app/src/main/assets/events.json#L7747)

The crew faces the wrecked Titan in a wide with a cyan blade low in frame. Gh0st's refusal to kill Rylos pays off the World 2 truce. It is a scripted character decision on victory, with no spare/kill choice. The hatch sound and Gh0st theme announce it, but four manual beats show the same stance. The last narration explains his independence after his line and gesture already express it. Hold on a lowered weapon or open escape route and test ending on his action. Check the combat-to-exploration host and whether enlarged portraits obscure the sidearm.

### Beyond the Shield

9 beats · 5 images · 46.45 s · `TTITTATTT`. [`scene_w4_outer_shield`](../../app/src/main/assets/cinematics.json#L2173) · [w4_mq20_escape_launch](../../app/src/main/assets/events.json#L7877)

The empty cradle, bridge and upward-moving Astra make the breach legible. Vale's transfer of control then unfolds across five beats on a display dominated by two faces and a bright dividing line. A 0.75 s wordless beat and the 3.56 s register-seal cue give the coup punctuation, and Gh0st hears Thorne disappear from the orders. Rapid taps can desynchronize the seal from its dramatic line. Test whether viewers can identify Vale as the new authority from the display and sound before Gh0st explains it. The old dialogue exchange still exists as scripted-only text. The dock arrival event advances the approach and announces fighters. The arrival event does not invoke the old chain. Both desktop route checks reached the dock without a second dialogue. Check the additional launch-style transition into the dock. [Retained dialogue](../../app/src/main/assets/dialogue.json#L1682) · [Arrival](../../app/src/main/assets/events.json#L8034)

## World 5 · The Orbital Ring


### One Breath

5 beats · 3 images · 21.5 s · `TTATT`. [`scene_w5_anchor_stasis`](../../app/src/main/assets/cinematics.json#L2339) · [w5_mq24_take_anchor](../../app/src/main/assets/events.json#L8954)

The aggressive diagonal of the lunge gives way to Nova's outstretched hand and a suspended machine in blue light. The three-second caption-free lock lets viewers register what the Anchor does. The close two-shot of Gh0st and Elara with hands at the glass then changes the question from combat to rescue. Score stops on Gh0st's question. The cable cue runs 4.01 s on Elara's route instruction. Keep the freeze and two-shot. Test whether the physical tether and destination are intelligible with captions covering their lower arms, and whether an early tap lets the cable ring across the reward.

### The Soloist

4 beats · 1 image · 19.4 s · `TTTT`. [`scene_w5_soloist_breach`](../../app/src/main/assets/cinematics.json#L2432) · [w5_mq25_soloist](../../app/src/main/assets/events.json#L9054)

Vale silhouetted under a violet vortex is a strong portrait of power concentrated in one voice. The grid-coil cue under his raised hand, Vale's theme and the later void blast give the line about a solo a sonic shape. The rift is already visible behind him on beat one. Reframing that finished image cannot show his act *causing* it. Test a pre-fracture state followed by the current illustration on the blast. Let Nova's cable observation return the stakes to Elara. The witness flag advances before playback, so verify that a reload leaves an intelligible route away from the throne.

### Across the Tear

6 beats · 3 images · 25.2 s · `TTATIT`. [`scene_w5_cross_the_tear`](../../app/src/main/assets/cinematics.json#L2504) · [w5_mq25_enter_tear](../../app/src/main/assets/events.json#L9141)

The violet diagonal of the wide cuts to two **separated** hands. The final blue-fire image repeats Nova's outstretched arm in empty space. This is a strong visual rhyme. The same separated-hand insert also plays under “four hands hold,” and a successful 1.45 s hold advances to separation. Wording the prompt as an attempt, or showing a brief successful grip before it breaks, would preserve the loss without implying player failure. The void blast marks the wordless insert, silence accompanies the hold, and the lone-wake cue runs 3.39 s at the fire. Test if the later Source travel effect repeats an arrival the audience just witnessed. Preserve the wake shot and use it to set up the finale's eventual catch. [Separated hands](../../world_assets/src/main/assets/images/cinematics/w5_tear_hands_v2.webp) · [Nova at the fire](../../world_assets/src/main/assets/images/cinematics/w5_tear_nova_wakes_v1.webp)

## World 6 · The Source


### Back at the Fire

4 beats · 1 image · 17 s · `TTTT`. [`scene_w6_song_fire_reunion`](../../app/src/main/assets/cinematics.json#L2608) · [w6_mq26_reassemble](../../app/src/main/assets/events.json#L9448)

Three approaches are described while all four characters are already visible around the blue fire in daylight. The 4.07 s footsteps cue gives arrivals direction in time. Zeke's extra glove makes care concrete. Give the footsteps an empty edge of frame before revealing the group or start on Nova's shaking hand and widen to the existing tableau. Check a fast tap with and without haptics so the last arrival does not land under the next line. The Key reward, next quest and warp to the Echo Mines follow completion. Let the player recognize the reunion before the next journey begins.

### At the Bench

5 beats · 2 images · 23 s · `TTITT`. [`scene_w6_jed_echo_lesson`](../../app/src/main/assets/cinematics.json#L2741) · [w6_sq26_hear_lesson](../../app/src/main/assets/events.json#L9951)

The workshop returns as an intimate test. Pulling the lead is both a practical lesson and a way of reaching for Jed. A two-person warm bench frame gives way to Nova alone. The wrench, Jed theme and success cue can close the mechanical action. Let the disappearance land before the success sound overwhelms it. “It holds” can now refer to both the joint and what Jed taught her. Test that double meaning before trimming it. Check that the fingers and switch survive the prompt, and the optional lesson milestone records once.

### The Silence Rises

3 beats · 2 images · 14 s · `TTT`. [`scene_w6_silence_rises`](../../app/src/main/assets/cinematics.json#L2685) · [w6_mq30_defeat_vale](../../app/src/main/assets/events.json#L10568)

The dark kneeling figure against white light cuts to an upright form towering above four silhouettes. The visuals distinguish phases at a glance. “The sound goes with it” calls for a subjective loss of hearing, yet the same step stops the score and plays a distant rumble. The next starts the final boss track with a void blast. Record that transition out of actual victory audio and decide how much residual low end the line can bear. Nova's gear reminder hands the player agency between fights. Preserve time to prepare and check the Android combat host before adjusting the reading speed.

### The Final Note

19 beats · 2 images · 101.7 s · `TTTTTITTTTTTTTTITTT`. [`scene_w6_final_note`](../../app/src/main/assets/cinematics.json#L1126) · [w6_mq30_tune_world](../../app/src/main/assets/events.json#L10656)

The crew keeping access open for other people turns the recurring grounding exercise into an ethical choice. Nova's order to release root access and her later “I can hear you” distinguish loss of power from loss of human contact. There are eight circuit beats then eleven crossing beats. The second image shows figures **from behind, already moving toward the light** while the text is still on the floor with Zeke, searching for Elara and pulling her clear. The visible group has four figures. The catch and the promised fifth silhouette never appear in this shot. Persistent harmonic effects and warm flecks carry across Nova's loss of connection. The boss track, stability shatter, Nova's theme and Elara's song already mark changes in perspective. Prioritize two inserts showing Nova's open hand losing its light, then Gh0st catching the hand that slipped in World 5. Stay on Nova through the quiet before revealing the crossing wide. Test if players can say what Nova gave up and who returned, without rereading nineteen captions. Run both gestures, both skips and the queued callback case. [Circuit artwork](../../world_assets/src/main/assets/images/cinematics/w6_ending_circuit_v1.webp) · [Crossing artwork](../../world_assets/src/main/assets/images/cinematics/w6_ending_crossing_v1.webp)

### A Long Story

17 beats · 2 images · 94.3 s · `TTTTTTTTTTTTTTTAA`. [`scene_w6_epilogue_credits`](../../app/src/main/assets/cinematics.json#L1405) · [w6_mq30_tune_world](../../app/src/main/assets/events.json#L10656) · [w6_replay_epilogue](../../app/src/main/assets/events.json#L11884)

Morning street and diner establish a credible life after the quest. Nova's tremor makes the cost permanent, and Zeke steadying a saucer is the emotional answer to the pod brace. The diner wide already includes the four around the table. It serves dialogue, but the wide does little to direct attention to the photograph, trembling cup or steadying finger. Let the sound of a saucer or ladder motivate the cut outside, and test one insert at the finger before commissioning other art. Fifteen player-paced story beats lead to two timed text cards on black. “STAR BORN” uses a different spelling and the default narration style, and the thank-you fades over its final 1.2 s. The credits cue file runs 150.02 s against 6.9 s of timed cards before room-music restoration. Audition that first musical phrase in context. Give it a deliberate ending and use the established title treatment. Confirm credits-seen and untracking on the first viewing, and that replay grants nothing.

## Great Frontier · ten optional films on the Astra

The ten tapes pair a looping score with procedural CRT imagery. Inserting a tape gives 0.36 seconds of blue screen and 0.42 seconds of tracking snow. During playback the green triangle blinks beside a stationary PLAY SP readout. The archive now omits the reel captions, crew quotations, pickup locations and recovery total. Close and Eject both restore room music. Check reopening the deck, switching tapes and expanding the picture. Disable Flashes suppresses lightning and holds the tracking snow steady while keeping the CRT presentation. Test both settings in compact and expanded playback. [Catalog](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/presentation/AstraCatalog.kt#L70) · [Playback indicator](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/vhs/GreatFrontierCrtPlayer.kt#L254) · [Visual motifs](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/vhs/GreatFrontierCrtPlayer.kt#L482) · [Playback and eject](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/viewmodel/ExplorationController.kt#L2076)

| Pickup world / tape | Media length | Individual assessment and playback question |
|---|---:|---|
| W1 · 01 Unpayable Debt | 4:49  Twin amber suns establish the frontier setting. Check whether their silhouettes remain readable through the scanlines. |
| W1 · 02 Memories of Another Life | 5:38  The haze leaves space for the music. Listen for whether its change of mood registers late in the track. |
| W2 · 03 Showdown in the Rain | 5:11  Slanted rain and lightning set up the standoff. Test the flashes in compact and expanded playback. |
| W2 · 04 The Road at Night | 4:12  The moving perspective grid gives the road a vanishing point. Compare its speed with the soundtrack. |
| W3 · 05 The Black City | 2:51  Neon windows establish a skyline. A single lit penthouse could give the eye somewhere to settle. |
| W3 · 06 Refuge | 6:00  A warm window now gives the shelter a distinct silhouette behind bands of mist. |
| W4 · 07 Reclamation | 3:38  Rising forge sparks give the music an industrial setting. Check their motion against its percussive accents. |
| W4 · 08 The End of the Beginning | 6:02  A curving planet gives tape eight scale. Look for a visual or musical detail that connects it to an earlier reel. |
| W5 · 09 Reconciliation | 5:42  Two mirrored sets of ripples give the reel a distinct image. Test their motion against the score. |
| W6 · 10 Shackles | 2:59  The horizon shares tape eight’s drawing. Check whether the music gives the final tape a distinct resolution and whether eject restores the room score. |


## Other catalog entries

The nine utility/story/test entries precede the 25 location and demonstration cards. Those 25 each contain one text-only narration step. Their event room names are absent from the main rooms.json. The two caption-studio events target the same room, so enabling that legacy room could queue both. A description of an effect is insufficient to validate the renderer. The lock and enemy hints are mapped separately by the exploration controller. [Blocked prompts](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/viewmodel/ExplorationController.kt#L6643)

| ID and catalog source | Event owner or route | Assessment |
|---|---|---|
| [`cinematic_narrative_test`](../../app/src/main/assets/cinematics.json#L3) | No events.json call | The pressure underfoot gives Nova a reason to speak. The third beat describes the same rising sound again. Useful as a three-card narration-to-speaker test. No event owner found. |
| [`scene_encounter_defeat_tip`](../../app/src/main/assets/cinematics.json#L22) | [event_tutorial_encounter_defeat](../../app/src/main/assets/events.json#L2167) | Offers a next action after defeat. The second card lists gear, supplies, weaknesses, Snacks and timing at a vulnerable moment. Put one immediately actionable suggestion first. Check that the one-time hint leaves retry available. |
| [`scene_blocked_lock`](../../app/src/main/assets/cinematics.json#L36) | Blocked-direction hint | Optional navigation hint. The current locked-direction prompt can already show the required item. Compare the two in sequence and lead with the actual local gate. |
| [`scene_blocked_enemy`](../../app/src/main/assets/cinematics.json#L50) | Blocked-direction hint | Enemy presence gives the block a physical cause. Verify the suggested pre-emptive strike is available from the affected exit and that dismissing the hint restores directional control. |
| [`ollie_intro_scene`](../../app/src/main/assets/cinematics.json#L64) | No events.json call | Two personable lines give Nova a reason to hurry. Both use the same Ollie portrait. Controller special handling and a legacy save mention it. No current event dispatch found. Check reachability before spending on art. |
| [`scene_mine_restore`](../../app/src/main/assets/cinematics.json#L84) | No events.json call | Lights turning on row by row, Nova steadying her palm, a reboot cue and deep-mine music make a small industrial payoff. No current catalog event points here. Confirm the live generator sequence before scheduling a recording. |
| [`scene_collect_display`](../../app/src/main/assets/cinematics.json#L100) | No events.json call | Ellie packs the shattered display. The crate distinguishes a handoff from a reward, but the card relies on context for who keeps it. Fallback exists. No event dispatch found. |
| [`scene_collect_grinder`](../../app/src/main/assets/cinematics.json#L110) | No events.json call | Maddie entrusting her grinder gives the repair a personal stake. A single acknowledgment suits it. Check actual ownership if restoring this legacy route. |
| [`scene_collect_projector`](../../app/src/main/assets/cinematics.json#L120) | No events.json call | Kasey’s reluctance adds character to the lens handoff. If this route returns, show the inventory change without a second modal. |
| [`camera_gallery_demo`](../../app/src/main/assets/cinematics.json#L130) | [enter_camera_gallery](../../app/src/main/assets/events.json#L68) | Names three angles on one static narration beat. A calibration viewer cannot compare angles from this card. |
| [`camera_test`](../../app/src/main/assets/cinematics.json#L140) | [trigger_camera_test_in_tysons_room](../../app/src/main/assets/events.json#L1876) | Describes lock, drift and settle. To validate drift, use a real moving scene with fixed landmarks. |
| [`caption_cycle`](../../app/src/main/assets/cinematics.json#L150) | [enter_caption_studio](../../app/src/main/assets/events.json#L82) | One string cannot exercise caption cycling. The caption-studio entry also triggers the next card. |
| [`caption_demo`](../../app/src/main/assets/cinematics.json#L160) | [enter_caption_studio_single](../../app/src/main/assets/events.json#L96) | Claims a readable hold but has no timed step. Measure the actual alert strip in the prologue. |
| [`cinematic_text_demo`](../../app/src/main/assets/cinematics.json#L170) | [enter_cinematic_text_hall](../../app/src/main/assets/events.json#L110) | The system-log simile is flavor. The definition exercises a standard narration card. |
| [`color_filter_demo`](../../app/src/main/assets/cinematics.json#L180) | [enter_color_filter_room](../../app/src/main/assets/events.json#L124) | Names red and blue grades. Verify a real grade or flash against the same source frame. |
| [`fade_demo`](../../app/src/main/assets/cinematics.json#L190) | [enter_fade_room](../../app/src/main/assets/events.json#L138) | Describes a fade to a hum. It declares neither a panel fade nor the hum. |
| [`flash_demo`](../../app/src/main/assets/cinematics.json#L200) | [enter_flash_room](../../app/src/main/assets/events.json#L152) | Describes a white flare. Test a real impulse cue and the disabled-flashes path. |
| [`flashback_demo`](../../app/src/main/assets/cinematics.json#L210) | [enter_flashback_room](../../app/src/main/assets/events.json#L166) | Evokes a fractured memory without a change of time or image. Treat as copy-only. |
| [`letterbox_demo`](../../app/src/main/assets/cinematics.json#L220) | [enter_letterbox_room](../../app/src/main/assets/events.json#L180) | Promises a narrowing frame. No authored framing operation occurs in this entry. |
| [`market_plaza_intro`](../../app/src/main/assets/cinematics.json#L230) | [enter_market_plaza_intro](../../app/src/main/assets/events.json#L194) | Trade Row’s heat and quiet deals efficiently suggest a place. Milestone-gated legacy room cue. Only retain in a reachable market. |
| [`master_showcase`](../../app/src/main/assets/cinematics.json#L240) | [trigger_vfx_showcase_in_shop](../../app/src/main/assets/events.json#L1890) | Claims stacked motion, filters and captions. No such layers are declared on the step. |
| [`narration_demo`](../../app/src/main/assets/cinematics.json#L250) | [enter_narration_theatre](../../app/src/main/assets/events.json#L214) | A quiet-detail line exercises the narration card. Adequate for measuring text reveal. |
| [`pan_only_demo`](../../app/src/main/assets/cinematics.json#L274) | [enter_pan_room](../../app/src/main/assets/events.json#L228) | The damage is described but no image pans. Use the vault or pod camera to test a pan. |
| [`particles_demo`](../../app/src/main/assets/cinematics.json#L284) | [enter_particles_bay_demo](../../app/src/main/assets/events.json#L242) | Dust and sparks are described. Use actual breach-sparks artwork to judge density. |
| [`ring_demo`](../../app/src/main/assets/cinematics.json#L294) | [enter_ring_room](../../app/src/main/assets/events.json#L256) | The sound-wave metaphor is readable. Ring timing and intensity require a real harmonic-rings shot. |
| [`shake_demo`](../../app/src/main/assets/cinematics.json#L304) | [enter_shake_room](../../app/src/main/assets/events.json#L270) | Reports a jolt without a cue-linked impact. Use the shield rejection to measure shake. |
| [`speed_lines_demo`](../../app/src/main/assets/cinematics.json#L314) | [enter_speed_lines_room](../../app/src/main/assets/events.json#L284) | The launch-rail line suggests speed. The real Astra liftoff supplies streaks and an audio impulse. |
| [`tilt_demo`](../../app/src/main/assets/cinematics.json#L324) | [enter_tilt_suite](../../app/src/main/assets/events.json#L298) | Names a sideways horizon. Test the actual dizzy roll at the canopy impact. |
| [`town_square_intro`](../../app/src/main/assets/cinematics.json#L334) | [enter_town_square_intro](../../app/src/main/assets/events.json#L312) | Boots, vendors and machinery give a civic soundscape in text. No matching sound is attached. Milestone-gated legacy entry. |
| [`vfx_stage_demo`](../../app/src/main/assets/cinematics.json#L344) | [enter_vfx_stage_showcase](../../app/src/main/assets/events.json#L332) | One line about effects blooming. It does not exercise the effects canvas. |
| [`vignette_demo`](../../app/src/main/assets/cinematics.json#L354) | [enter_vignette_room](../../app/src/main/assets/events.json#L346) | Describes an edge darkening without a target or vignette instruction. Compare an actual blackout. |
| [`wipe_demo`](../../app/src/main/assets/cinematics.json#L364) | [enter_wipe_lab_demo](../../app/src/main/assets/events.json#L360) | Describes a hard wipe. Use a scripted lift or airlock for a rendered transition test. |
| [`zoom_only_demo`](../../app/src/main/assets/cinematics.json#L374) | [enter_zoom_room](../../app/src/main/assets/events.json#L388) | A tightening view is plausible storytelling language, but no image or scale endpoints are present. |
| [`zoom_pan_demo`](../../app/src/main/assets/cinematics.json#L384) | [enter_zoom_lounge](../../app/src/main/assets/events.json#L374) | The final calibration card describes two motions. Use a scene with explicit scale and translation for this check. |


## Adjacent playable and transition sequences

- **Workshop cutoff and Astra bridge.** These room presentations replace ordinary exploration controls with the authored actions. The workshop gives the player responsibility between the successful sweep and the surge. The bridge offers two ways to understand the forced heading, then one commitment to descend. Test a reload between each pair of films and both information paths. A player should regain an eligible action and recognize the return to control. [Room presentations](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/presentation/RoomSetpiecePresentation.kt#L9)
- **Sector 9 temple gate.** The room's closed-to-open change plays a 2.4 s reveal with the gate cue at activation. Reduced motion and loading an already open gate avoid replaying it. Keep notices out of the changing silhouette. Verify the sound onset, open-state art and onward action on first opening, then reload. [Gate reveal](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/exploration/TempleGatePresentation.kt#L15) · [Event](../../app/src/main/assets/events.json#L3819)
- **Travel and area cards.** Nine reusable styles cover passage, lift, Astra boarding, airlock, Foundry, launch, Source, memory lift and singularity. They run 0.58–2.90 s, or at most 0.65 s under reduced motion. Departure audio precedes the midpoint room reveal and some styles add an arrival cue. First-visit area cards add another layer. Record the whole handback in W3→4, W4→5 and W5→6. If the ship seems to take off again or Nova seems to arrive at the fire twice, omit or shorten the redundant transition at that handoff. [Styles](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/exploration/viewmodel/ExplorationUiState.kt#L133) · [Travel timing](../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/exploration/ScriptedTravelOverlay.kt#L28) · [Area overlay](../../app/src/main/java/com/example/starborn/feature/exploration/ui/AreaEntryOverlay.kt#L51)

## Issue register and acceptance checks

| Order | Priority and evidence | Next action | Acceptance check |
|---|---|---|---|
| 1 | **P1 · Cargo Lift dropout fixed in the authored sequence** | Verify the revised score-to-radio balance on speakers and headphones. | Desktop playback holds at the radio for 12 seconds without a stop or restart. Human listeners should hear the unanswered call and Zeke’s entrance distinctly. |
| 2 | **P1 · Reproduced** · completion starts a scene while another waits | Give the coordinator one owner of promotion and cover callback-started chains. | All three scenes get exactly one completion on advance and skip. In a campaign save, game-complete, new-world arrival, credits-seen and untracking occur once and in order. |
| 3 | **P1 · Source** · Android combat omits playback fields and supplies a no-op skip | Unify state mapping and skip handling. Observe a real boss victory during navigation. | Rylos and Silence Rises have their tap pacing, effects and functional skip on every host that displays them. |
| 4 | **P1 · Source** · the CRT rain reel bypasses the game's flash preference | Pass the flash/motion preferences to the archive and adapt tracking and lightning. | An affected player can watch the rain reel with strobing disabled while retaining its storm identity. |
| 5 | **P1 · Artwork** · the W5 grasp and W6 rescue lack matching physical states | Board the slipping grip, Source loss and caught hand as a sequence. Prototype the diner saucer insert. | A fresh viewer identifies who was lost, who retrieved her, and Nova's lasting cost at phone size. |
| 6 | **P2 · Duplicate launch and crash triggers removed** | Listen across the World 1 handoff. Review reused thrust/deflect cues in later flights. | One takeoff, shield contact and impact on a full watch, with a clean room handback on early skip. |
| 7 | **P2 · Source and media** · credits timing and title spelling | Audition the credits through the room handback. Reconcile “STAR BORN” with the approved opening wordmark. | Credits remain readable and the final musical phrase resolves. |
| 8 | **P2 · Source and artwork** · fixed artwork anticipates the action in Anvil, Soloist and Reunion | Test a before/after state, targeted reveal or motivated crop at the decisive line. | Viewers describe the fracture, rift and arrival in their intended order before reading explanatory narration. |
| 9 | **P2 · Source** · reload, optional tap timers and immediate sibling rewards can interrupt story | Exercise W1 logs, Anvil, both bridge paths and the W6 ending under interruption. Clarify which optional scenes should restart. | No lost required reward or repeated grant. Return exposes the correct objective, image, controls and music. |
| 10 | **Resolved · Repeating VHS captions and crew quotations removed** | Inspect compact and expanded playback. | The picture stays clear of commentary and the blinking play icon leaves the speed label stationary. |
| 11 | **P3 · Source** · screening-room World 2 list omits Astra Descent | Cutter Sweep is now in the World 1 reel on both platforms. Astra Descent still falls through to Other. | Each world reel includes its entire illustrated arc in order. Check cinematics with earned progression in addition to screening playback. [Android list](../../app/src/main/java/com/example/starborn/feature/mainmenu/MainMenuViewModel.kt#L361) · [Desktop list](../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopMainMenuScreen.kt#L70) |

## Playtest record to maintain

Use the existing setpiece checkpoints for earned triggers and the screening room for a quick visual comparison. The latter manually advances a local step index and routes score separately, so a successful preview cannot certify rewards, dialogue, room restoration or the live room mix. The existing skip-parity unit test compares selected fields from two fresh stores, using an action payload across events with gates. Equal untouched stores can pass that comparison. Require a witnessed scene start and a specific changed end state. [Checkpoint list](../../gameRuntime/src/main/kotlin/com/example/starborn/debug/DebugSetpieceScenarios.kt#L20) · [Preview player](../../app/src/main/java/com/example/starborn/feature/mainmenu/ui/MainMenuScreen.kt#L888) · [Skip parity test](../../app/src/test/java/com/example/starborn/domain/cinematic/CinematicSkipInvariantTest.kt#L191)

| Run | Record | Pass condition |
|---|---|---|
| Normal speed, fast tap, slow reader | Tall Android and desktop wide. Default and enlarged text. Capture encounter start, caption reveal, input prompt, first frame after input and return of control. | Eyes, hands and the changed object remain legible. The reader can finish the last line, especially the timed Harmony monitor location and Nova’s unanswered call. |
| Input and comfort | Touch, keyboard, accessible semantic activation, interrupted hold, background/resume, optional auto dialogue, flash/shake/haptics off. Include the W2 empty-caption unseal and VHS rain. | No double advance, missed step, unavoidable flashing, hidden control or accidental input to the destination. |
| Listening | Record speakers and headphones at default mix, then music-only and effects-only where possible. Note cue onset and tail relative to frame, gesture, line and next room. | Distinguish the answering signal, failed radio call, three arriving groups, score cut and emotional theme change. Confirm early skips do not leave a stale track or duplicate hit. |
| Completion and collision | Use a disposable save. For each linked event compare watch, skip, quit/reload during playback and re-entry. Prioritize the nested finale, W1 rewards, bridge branches and victory scenes. | Compare milestone, party, room, inventory/XP, active quest, pending scene, available controls and credits state against the event's explicit completion contract. |
| First-view comprehension | Ask what changed, who acted, and what the player expects to do next. Record the player's words before showing the scene again. | Distinguish local curtain from planetary Shield, Vale from Rylos, Elara's tether from her release, and losing Source access from losing hearing. |

**Current sign-off.** The catalog, source-frame review, media checks and 120 isolated coordinator completion/skip cases are recorded above. The World 1 revision passed 11 Android-side JVM checks, four desktop tests and two Android emulator route tests. The revised Cargo Lift has a desktop regression check covering the wait and reply. The new mine shots and the grounding gesture were also inspected on the portrait Android renderer. The six previously recorded later-world desktop route checks remain baseline evidence. Physical speaker/headphone listening, first-viewer comprehension, enlarged-text framing, interruptions and the remaining campaign handoffs are open.
