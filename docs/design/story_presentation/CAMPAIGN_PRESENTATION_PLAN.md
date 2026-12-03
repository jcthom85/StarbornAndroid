# Starborn campaign presentation plan

Design proposal for December 1, 2026. Keep the revised opening as the visual reference. Make **Airlane to the Spire** the first playable setpiece, within the existing **Liftoff** quest. Across the campaign, give players ownership of discoveries, choices and work that changes a room. Save illustrated shots for movements across large spaces, sudden changes, and reactions that gain force from a held frame.

## How to pick a format

| Format | Use when | What the player gets |
| --- | --- | --- |
| Room setpiece | The crew needs to act under pressure in a readable space | Familiar navigation and actions. A view, prop, person, exit or sound changes as the situation develops. A setpiece can fit in one room or span several connected rooms. |
| Investigation or puzzle | Understanding the evidence is the story beat | Inspect, compare or manipulate something. See the result in the room and use it to continue. |
| Dialogue or exploration | A conversation, discovery or companion's decision needs space | Approach, ask, listen, choose where appropriate, and revisit the result in the world. |
| Encounter | The player has a tactical problem with a story consequence | Make normal party and combat decisions. Frame the entrance or aftermath with a brief insert when it helps. |
| Illustrated cinematic | A shot controls information, conveys scale or lets an emotional beat register | Use the existing illustration, camera, sound and caption tools. Bring control back where the player can do something meaningful. |

Use the same room controls during a setpiece. Give each available action a readable verb and immediate feedback. A fixed destination can support meaningful exploration or contributions on the way. Offer another approach only when it gives different evidence, a different interaction or a visible local consequence. Advance urgent staging on player actions when players need time to read or orient themselves. Give essential cues in visible or written form alongside sound, motion and haptics.

The inventory follows the live quest and event order. Each row gives the story need and proposed treatment. Scene IDs identify the current assets behind those recommendations. The project has 30 main quests, 32 side quests and 22 illustrated entries, including the bunk fade. Supporting references are the [quest catalog](../../../app/src/main/assets/quests.json), [event catalog](../../../app/src/main/assets/events.json), [cinematic catalog](../../../app/src/main/assets/cinematics.json), [Master Story](../../story/Starborn_Master_Story.md) and [cinematic art direction](CINEMATIC_SHOT_AUDIT.md#cinematic-art-direction).

## Prologue and World 1 • Mining Colony

| Beat | Story need | Recommended treatment |
| --- | --- | --- |
| **The Signal** · `intro_prologue` | Plant the Chime, establish why someone would seal himself in stasis and give the Beast strike time to land. | **Keep the illustrated prologue.** The launch and seal are two direct actions with visible results. Let the sealed pod go quiet, then show the strike and title. |
| **Wake Up Call** · `w1_mq01` · `new_game_fade_in` | Put Nova in her own body, under quota pressure, with a first task she can do herself. | **Room reveal.** Fade into the dark bunk and hand control over to the light switch. Let the bunk, the fault and Jed introduce ordinary life through exploration and work. |
| **Live Cutter Test** · `w1_mq01` · `scene_cutter_surge` | Make Nova's deliberate bypass and the cutter waking something underground feel causally linked. | **Workshop setpiece.** Use the existing bypass and test. Let the player cut power and see the bench die while the conduit keeps humming. A brief insert below the workshop can show the seal cracking. |
| **Shift Clearance** · `w1_mq02` | Show what a liability flag does and make Zeke's first intervention concrete. | **Checkpoint dialogue and terminal action.** The player sees a denial, gets Zeke's help, and uses the existing spoof to reopen access. Let the gate and the record show the difference. |
| **The Echo, logistics and descent** · `w1_mq03` | Show Nova being sent into danger and make the mine feel like a working system. | **Exploration, machinery and encounters.** Boggs gives the assignment. Start the power and elevator through ordinary controls. Let the deep-mine lighting and the encounter route carry the descent. |
| **Calibration Handshake** · `w1_mq03` · `scene_relic_sync` | Connect the Fork's feedback, Nova's learned safety practices and the cost of surviving contact. | **Playable Echo Chamber.** Keep the existing clue and tuning work. Show the ground strip taking the discharge and a brief insert of the mark. Return control with the room changed and the alarm starting. |
| **Red Alert** · `w1_mq04` | Turn Nova's discovery into an immediate escape and make Zeke's assistance a choice with consequences. | **Changed escape route.** Use shutters, comms and existing encounters to change familiar rooms. Let Zeke's voice lead Nova toward a real exit. |
| **The Cargo Lift** · `w1_mq04` · `scene_w1_lift_separation` | Make Jed's choice, the Chime handoff and the closing distance clear. | **Short separation insert.** Let Jed hold the mechanism and the shutters split them. Give control back at the radio. Jed's silence and Zeke's reply carry the exit. |
| **The Launch, access and the Warden** · `w1_mq05` | Pay off the disposal order and let Nova and Zeke earn a way off the colony. | **Encounter and pod-bay actions.** Let the Warden fight carry the confrontation. Splice the Chime into authorization and use the pod's own power at the console. |
| **Planetary Impact** · `w1_mq05` · `scene_launch_crash` | Show the paired beacon taking over navigation, the Shield rejecting the pod and Nova helping Zeke through the crash. | **Cargo-pod setpiece bookended by short inserts.** Let the player check the locked console and help Zeke brace. Show the Shield hit and canopy impact in a few shots. Return control in the wreck. |

## World 2 • Sector 9

| Beat | Story need | Recommended treatment |
| --- | --- | --- |
| **A Strange Coast** · `w2_mq01` | Make survival and checking on Zeke the first concern after impact. | **Playable wreck and shoreline.** Use the existing check, salvage and stabilization actions. Weather and the damaged pod show what happened. |
| **The Signal, Sanctuary threshold** · `w2_mq02` | Pay off the Chime as recognition and open a route the crew can see. | **Room exploration and gate action.** Follow the distress signal, use the Chime, and let the gate react. Reveal the Sanctuary with a short sound or lighting change. |
| **Sleeping Giant, investigation** · `w2_mq03` | Let the player reconstruct the site and earn the stasis release. | **Connected rooms and puzzle.** Keep the murals, chamber inspection, coolant and ring alignment as the clues and work that lead to the release. |
| **Twenty Years** · `w2_mq03` · `scene_w2_orion_awakening` | Pay off the prologue and make Orion's return feel disorienting and human. | **Short payoff after the alignment.** Match the sealed pod from the opening, show it thaw and open, then hand control back for the first conversation and Bridge recovery. Make the existing alignment the action that opens the pod. |
| **The Hunter, Canopy Ridge** · `w2_mq04` | Show the Source Lock pausing Gh0st and let his later protection of the crew be his own choice. | **Dialogue into encounter.** Keep the confrontation and explicit choice to face the Beast. Frame the pause and Gh0st turning to protect the crew with a brief reaction before the fight. |
| **Anchor Drill** · `w2_mq04` · `scene_anchor_drill` | Teach the player what willing cooperation does and let each companion contribute. | **Nearby drill setpiece.** Let the player see Zeke's ground lead, wait for Gh0st to offer his hand and acknowledge Orion's signal. Nova then opens the connection and the room shows the load stabilizing. |
| **Liftoff, repair the Astra** · `w2_mq05` | Make the ship an earned home and explain what actually brings it online. | **Repair across the existing ship and approach.** Restore the Bridge and power, then let players see restored lights, crew stations and access. The Chime authenticates Orion. Ship current supplies power. |
| **Astra bridge, Airlane to the Spire** · `w2_mq05` · `scene_w2_astra_departure` | Let the crew enjoy liftoff, then act together when guidance forces a low approach. | **First playable setpiece.** Brief exterior liftoff, playable bridge, failure visible in the viewport and console, then descend below the streetlights. Brief landing payoff and handoff in the Spire sewers. It belongs inside **Liftoff**. |

## World 3 • The Spire

| Beat | Story need | Recommended treatment |
| --- | --- | --- |
| **Under the Radar** · `w3_mq11` | Establish the city from beneath it and give the new crew shelter they earned. | **Sewer navigation and encounter, then a safehouse breather.** Let the player clear the landing route, find the apartment and see Zeke and Orion make it usable. |
| **The Plan** · `w3_mq12` | Make the heist emerge from favors, labor routes and intelligence the player gathered. | **City investigation and a playable planning table.** Let the crew place useful evidence and connect it to a route. Give optional details through conversation. |
| **Social Engineering** · `w3_mq13` | Let the player feel the class barrier and put Zeke's procedure knowledge to work. | **Playable entry and dialogue.** Use credentials, role-play and existing sensor controls. Change who challenges Nova and which door opens when the plan works. |
| **The Lens, Archive and Prism Gallery** · `w3_mq14` | Give the heist a physical problem and let the Lens show Nova something she can use later. | **Investigation and spatial puzzle.** Use the Gallery's actual light paths and doors. On claiming the Lens, add a brief view of the phase seam and return to the room as the alarm starts. |
| **Burn Notice, orders and lockdown** · `w3_mq14`–`w3_mq15` · `scene_w3_lens_heist` | Show Thorne starting containment, Vale exceeding his authority and Nova's crew losing their route in real time. | **Live escape setpiece with in-room dialogue.** Show shutters, drone rails and route changes as commands arrive. Let the player get to the roof and face the Administrator. Stage the brief seizure of authority here as a local overreach. |
| **Through the Curtain** · `w3_mq15` · `scene_w3_foundry_flight` | Pay off the Lens and distinguish the internal curtain from the outer planetary Shield. | **Ship action, then travel insert.** The player's seam scan gives the Astra a route. Show the ship threading it with the outer Shield still above, then put the player on the Foundry shelf. |

## World 4 • The Foundry

| Beat | Story need | Recommended treatment |
| --- | --- | --- |
| **Into the Fire** · `w4_mq16` | Make the injured Astra and the Foundry's heat explain why the crew needs a new engine. | **Read the landscape and operate the cooling route.** Slag, shut vents and changed machinery carry the first danger. Give the ship a short arrival reveal at the shelf. |
| **Project Phantom and Cooling Springs** · `w4_mq17` | Let the player discover how Dominion made Gh0st, then give him time to respond as a person. | **Terminal investigation and companion dialogue.** Let players inspect the neural map record and the handwritten correction. Hold on Gh0st briefly if the moment needs it. The springs give the crew room to speak and regroup. |
| **The Assembly** · `w4_mq18` | Let production conditions and the people affected become visible through the route. | **Factory-floor setpiece.** Use conveyors, prototypes and the overload action. Show a stopped line and changed access as consequences. |
| **The First Shape** · `w4_mq19` · `scene_w4_anvil_forged` | Show why the Anvil responds to Nova and why her first Construct fails. | **Forge machinery and a short payoff.** Connect the existing access work to one readable cradle action. Show unstable input taking shape and failing, then return control on the forge floor. |
| **Rylos and At Titan Dock** · `w4_mq20` · `scene_w4_rylos_spared` | Let Gh0st face the person who claims to own him and make his own decision to spare Rylos. | **Dialogue and encounter, then a short character insert.** Frame the dropped sidearm, open hatch and lowered blade. Return for a crew reaction or the next escape action. |
| **Steal the Heart** · `w4_mq20` | Make the engine theft change the factory and show the material cost of escape. | **Engine and arrays extraction setpiece.** Steal them through existing actions. Change lighting, pressure and routes as the machinery loses its load. Put worker consequences in traversable space. |
| **Beyond the Shield, the coup and Ring approach** · `w4_mq20` · `scene_w4_outer_shield` | Pay off the stolen equipment and show Vale taking command away from Thorne. | **Short exterior Shield crossing with a bridge transmission.** Show the engine and arrays doing their jobs. Let the crew hear the revocation and see Ring routes lock. Give control back at Executive Dock. The command transfer is a full coup here. |

## World 5 • Orbital Ring and the Tear

| Beat | Story need | Recommended treatment |
| --- | --- | --- |
| **Docking Procedure** · `w5_mq21` | Make the Ring feel hostile and the damaged approach matter after landing. | **Encounter and airlock setpiece.** Keep the fighter pressure, forced docking and airlock work playable. A brief shot can orient the player at the damaged dock. |
| **Zero G, Solarium and mainframe** · `w5_mq22` | Reveal the gap between the Ring's polished facade and the people inside Harmony. Show what Vale took from Thorne and what she can still do. | **Environmental reveal and terminal dialogue.** Traverse the Solarium and shaft, use the mainframe and learn from what has been rewritten. Give Thorne one concrete action that opens a route or exposes her records. |
| **The Core Approach** · `w5_mq23` | Make Vale's control tangible and earn access to Elara. | **Firewall route and encounter.** Let the player see which doors and controls the firewall affects. The Hard-Light Guardian provides the physical climax. |
| **The Living CPU** · `w5_mq24` | Show Elara helping from inside the system and give her reunion with Gh0st space. | **Playable chamber arrival and portrait conversation.** Let the door opening show Elara's agency. Keep the tank visible and close enough to inspect while the two speak. |
| **One Breath** · `w5_mq24` · `scene_w5_anchor_stasis` | Make releasing the Anchor feel dangerous and let Elara's intervention redirect the crew. | **Room action into a brief freeze insert.** The player releases the Anchor. Show the Hunter-Killer arrested mid-lunge and let Gh0st see Elara through the glass. Give control back to follow her cable. |
| **The Soloist** · `w5_mq25` · `scene_w5_soloist_breach` | Show what Vale is willing to do and why the crew's current plan fails against him. | **Throne Room dialogue and brief transformation into the avatar encounter.** Stage Vale's break with Thorne and his use of the system once across the dialogue and illustration. Hand back control for the fight. |
| **Across the Tear** · `w5_mq25` · `scene_w5_cross_the_tear` | Let the crew choose to follow Elara and make their separation feel physical. | **Playable threshold into a short crossing.** Use the existing enter action as the commitment. Hold on the grip breaking. Return control at the isolated blue fire where Nova can look for the crew. |

## World 6 • The Source and the return

| Beat | Story need | Recommended treatment |
| --- | --- | --- |
| **Fractured Minds, Zeke's Performance Review Loop** · `w6_mq26` | Let Zeke reject the job that defines his worth. | **Playable office nightmare and encounter.** Keep the Manager Projection fight. Afterward, let Zeke quit and show the review loop losing its hold on the room. |
| **Fractured Minds, Gh0st's Kill-Suite Loop** · `w6_mq26` | Let Gh0st end a repeated order and set down the weapon himself. | **Playable war nightmare and encounter.** Keep the Echoes fight. Show Gh0st crush the override key, then give the player a chance to talk to him about what the loop kept repeating. |
| **Fractured Minds, Orion's Silent Shore** · `w6_mq26` | Let Orion find that his people can still answer and choose to keep walking with the living. | **Shore exploration and encounter.** Keep the fight at Tide-Well. Give the Chorus reply a brief sound and caption beat across the water. Let Orion's next conversation carry his decision. |
| **Back at the Fire** · `w6_mq26` · `scene_w6_song_fire_reunion` | Let the player feel relief, see the crew together and understand their next move. | **A quiet room with an ensemble beat.** Let the player approach the fire and check in. Hold briefly on the reunited group before the existing onward handoff. |
| **The Echo of the Mines** · `w6_mq27` | Make Nova's old work and coercion recognizable in a changed place. | **Playable distorted route.** Use familiar mine geography, the manager and the elevator so recognition and escape happen through play. |
| **The Crossing and campfire promise** · `w6_mq28` | Show that the crew can build a way together and wants something worth returning to. | **Playable memory bridge and quiet dialogue.** Let the path change as the crew builds it. Give the promise room during a deliberate stop, then return to the ascent. |
| **Memory Stair, Jed's door** · `w6_mq29` | Make Vale's offer appealing by letting Nova hear someone she genuinely misses. | **Approach and dialogue.** Start with Jed doing something ordinary behind the door. Give Nova time to answer. After the refusal, let the player hear the door go quiet. |
| **Memory Stair, the cargo pod** · `w6_mq29` | Show what a safe departure would have cost Nova and Zeke, including never reaching Orion. | **Walk around the intact pod and talk.** Give Orion a chance to answer for himself. Let the real wreck return when the offer is refused. |
| **Memory Stair, Foundry catwalk** · `w6_mq29` | Let Gh0st reject a version of his past that asks him to look away. | **Playable view of the line and dialogue.** Show what Vale's revision removes. Gh0st makes his own decision, then shows it through his actions on the catwalk. |
| **Spire of Thought** · `w6_mq29` | Make the three refusals change what the crew can do on the climb. | **Exploration into encounters.** Preserve each memory's outcome and the last ascent gate. Let the shadow and memory guard fights carry the climb once the route opens. |
| **The Center, confronting Vale** · `w6_mq30` | Give Vale a concrete offer and let Nova answer with something the player has lived through. | **Dialogue at the arena threshold.** Draw on a Memory Stair event and give Nova the existing chance to respond. Make the player carry the argument into the fight. |
| **The Silence Rises** · `w6_mq30` · `scene_w6_silence_rises` | Reveal the new threat and create a readable opening before the next fight. | **Short transformation insert.** Show Vale reforming through the two anchors. Return to the arena preparation and the existing next-phase encounter. |
| **The Final Note** · `w6_mq30` · `scene_w6_final_note` | Pay off the crew's practiced roles and make Nova releasing control an act the player understands. | **Playable shared tuning focus.** Let the player see each crew member hold a distinct part of the circuit and deliberately release root access as the corridor opens. Use sound, input feedback and a held shot for Nova's Source burnout. Give Gh0st catching Elara a short character insert, then carry the crew through the crossing and existing completion handoff. |
| **Return to the Colony** · `scene_w6_epilogue_credits` | Make the regional opening and the ordinary work of repair concrete. | **Playable return through familiar space.** Give the player changed routines and a few optional reactions tied to outcomes they earned. |
| **A Long Story and credits** · `scene_w6_epilogue_credits` | End with the crew in ordinary life and let the emotional aftermath breathe. | **A chosen conversation at the diner, then a closing shot and credits.** Let the player decide whom to sit with. Keep the arrival and replay paths distinct so replay can revisit the authored ending without granting quest progress again. |

The ending treatment uses the existing regional corridor and Source burnout. Preserve Nova's identity and memories. Thorne's loss of power, the opening of the corridor and the wider Dominion's survival should all remain readable in their respective scenes. [Memory Stair sequence](MEMORY_STAIR_SEQUENCE.md) · [Thorne and Vale campaign plan](../THORNE_VALE_CAMPAIGN_PLAN.md)

## Side quests and repeatable moments

The standard is the same for optional stories. A strong discovery or personal decision can earn a short insert. Routine delivery and rewards can use change in the room, a brief conversation, or feedback from the system the player just used. Heavy Lifting is filed as a side quest and serves as required Logistics certification.

| Quest | Story or gameplay need | Recommended treatment |
| --- | --- | --- |
| **The Scavenger's Stash** · `w1_sq01` | Give Scrapper's worry a physical cause the player can find. | Explore the cache and bring the result back to Scrapper. |
| **System Flush** · `w1_sq02` | Make the med-bay neglect and the repair observable. | Operate the vents and show airflow or room ambience recovering. |
| **Heavy Lifting** · `w1_sq03` | Show why Logistics will grant certification. | Keep the shield-break training encounter and a concise clearance update. |
| **Protocol Override** · `w1_sq04` · `scene_sq04_hack` | Let the player recognize the rebel spoof and see it succeed. | Show the result in the Server Room terminal and the access state it changes. |
| **The Lost Shift** · `w1_sq05` · `scene_sq05_datapad` | Give missing workers a voice and make the cover-up personal. | Keep an optional read of the last log at the collapse. Let the room and dead comms supply a pause afterward. |
| **Botanist** · `w2_sq01` | Reward close attention to the local ecology. | Keep scans in exploration and give Zeke a useful observation when the catalog is complete. |
| **Lost Patrol** · `w2_sq02` | Let evidence tell the player what happened to the patrol. | Follow the distress signatures through the actual rooms and find the last trace in place. |
| **Tideglass Day** · `w2_sq03` | Show a local material changing through practical work with Orion. | Gather on the shore and craft at the bench. Show the result in the material and dialogue. |
| **Ancient Echoes** · `w2_sq04` | Make the repaired murals reward curiosity about the Sanctuary. | Return the crystals and change the chamber's light and readable imagery. |
| **Stolen Tech** · `w2_sq05` | Make slipping through the vents and defeating surveillance the story of the theft. | Keep the route, scanner rhythm and transmitter recovery as the setpiece. |
| **Neon Fix** · `w3_sq11` | Let a small repair matter to Jax and The Static. | Fix the sign and show the changed exterior and Jax's reaction. |
| **Cold Case** · `w3_sq12` | Give Gh0st a personal reason to pursue the Elara records. | Read the database together and give his reaction a private exchange in the room. |
| **Night Market Run** · `w3_sq13` | Show the market's neighborhood life under patrol pressure. | Keep the repair route and patrols. Restore the lanterns in the running room. |
| **Corporate Espionage** · `w3_sq14` | Make concealing and extracting the ledger the point of the trip. | Keep lounge infiltration and ledger discovery playable. |
| **Prototype Testing** · `w3_sq15` | Let the player understand the prototype through evidence and use. | Read the test records, calibrate and display a clear result. |
| **Murder in the Skyline Salon** · `w3_sq16` | Pay off two independent deductions and show what exposure costs. | Let the player present evidence through dialogue. Show the confession, security response and optional Lyra follow-up in the salon. |
| **Sabotage** · `w4_sq16` | Let the player see what their work did to Dominion supplies. | Use the route and crate actions, then show visible stock loss and nearby reactions. |
| **Lost Worker** · `w4_sq17` | Put a person at the other end of the maintenance route. | Search the lava tubes and give the rescue a conversation in place. |
| **The Scrap Heap** · `w4_sq18` | Make salvaging the remains of machines materially useful. | Keep the terrain and salvage decisions and make the payoff readable in inventory or at the bench. |
| **Quality Control** · `w4_sq19` | Give the sentient rejected units a voice and show what the player's response does. | Keep the resolution in dialogue and let the units' later behavior or room state show the outcome. |
| **Overclocked** · `w4_sq20` | Make the hazard program something the player can read and change. | Map and calibrate actual hazards. Show the forge react to a successful change. |
| **The Scrapper's Crucible** · `w4_sq_crucible` | Let the trials demonstrate earned mastery. | Keep the waves and Pitmaster framing. Use brief in-room callouts and a clear end-of-trial acknowledgment. |
| **Employee of the Month** · `w5_sq21` | Let Thorne's private logs expose the business case for Harmony. | Put the evidence at the console and let a companion respond to a concrete record. |
| **Solar Maintenance** · `w5_sq22` | Show the artificial quality of the executive paradise through repair. | Let players change the false sun and see the Solarium lighting respond. |
| **Vacuum Seal** · `w5_sq23` | Pay off the physical damage from docking. | Keep the seal repair in the damaged space and let the air and noise settle on completion. |
| **Ghost in the Shell** · `w5_sq24` | Put erased defensive code back into use. | Recover it through navigation and give clear system feedback about what was restored. |
| **Admin Privileges** · `w5_sq25` | Turn old authority into a practical tool against the Ring. | Use the credentials on a live security system and show its immediate response. |
| **Jed's Echo** · `w6_sq26` · `scene_w6_jed_echo_lesson` | Let a practical check carry Nova's last exchange with Jed. | Check the switch and tug the repaired lead at the old bench. Hold briefly on the empty place beside Nova afterward. |
| **The HR Record** · `w6_sq27` | Let Zeke choose to stop being defined by his employee file. | Keep the branching terminal actions and show the consequence in the review loop, the backups or the other worker records. |
| **Elara's Song** · `w6_sq28` | Let the player encounter Elara's voice as something personal. | Recover the recording and offer a quiet listening moment with caption access. |
| **The Aethel Grave** · `w6_sq29` | Make remembrance specific to the people held in the Architect systems. | Let the player approach, read names and listen to Orion before the place returns to quiet. |
| **The Final Scavenge** · `w6_sq30` | Make the impossible Astra fragment an unsettling discovery. | Let the player find and inspect it in the environment. A short reveal can place the fragment in view as the room changes around it. |

Use compact in-world feedback for the lock and enemy blocks, defeat tip, and collector cards. Introduce Ollie through the road encounter and dialogue. Power restoration should show the lights and route change. The Market Plaza and Town Square greeting cards can use arrival framing or a named guide if enabled. Keep the camera and effects demos as authoring and test fixtures. Regular Astra boarding, hub returns, crafting and optional conversations can use quick room transitions and short feedback so repeat visits remain responsive.

## First prototype • Astra bridge

Use the existing `astra_bridge` and `w2_mq05_confirm_departure` route. Keep **Liftoff** as the owning quest. Use placeholder shots and the established room art initially so the sequence can be played before commissioning additional illustrations. The [Airlane storyboard](WORLD2_TO_WORLD3_STORYBOARD.md) supplies geography and crew blocking for the two exterior shots and the bridge reactions.

1. Launch from the normal bridge console. A brief exterior lift gives the player time to enjoy what they repaired.
2. Return to the bridge with the crew at their stations. A warning and a view through the viewport show guidance pulling the Astra off its lane.
3. Let Nova check the guidance display or ask Orion to identify the lower service route. Give each interaction its own useful information. Show Zeke at the manual bus and Gh0st keeping the crew steady. Put **Take us down** at the console once the route is legible.
4. Commit the descent through that console. Show the city rising past the ship and cut to the low landing. Restore normal exploration at `spire_sewers_landing` with rain, visible damage and the existing start of **Under the Radar**.

Play the whole route on Android and desktop. Check that a player can explain why guidance failed, what they did, and why the crew landed below the city. Review control visibility, captions, foreground and resume, leaving or reloading during the bridge state, and a legacy save around departure. Keep progression, warp and rewards under one completion path. Skipping an illustrated shot should carry the player to the next playable beat. A completed milestone should still restore the completed state.

Once the bridge works in context, use **Twenty Years** to test the short payoff pattern, then **Live Cutter Test** or **Anchor Drill** to test the same room changing under the player's hands. Leave **The Final Note** until the earlier setpieces establish the crew roles it pays off.

## Android playtest checkpoints

From the title screen, open **Playtest Tools**, choose **Playtest Scenarios**, and search for **Setpiece**. Launching one of these checkpoints opens an isolated test session with the scene's prerequisites prepared.

| Checkpoint | Start just before | Continue afterward |
| --- | --- | --- |
| **Setpiece / Astra Bridge** | Open the nav console while docked and confirm departure. | Check guidance or ask Orion, take the low route, and keep exploring from the Sewer Landing Pad. |
| **Setpiece / Orion's Awakening** | Solve the ring console with the four inspections already complete. | Go west, speak with Orion, and recover the Bridge. |
| **Setpiece / Live Cutter Test** | Start the prepared test in Jed's workshop. Cut bench power when it surges. | Finish Jed's conversation and leave for Transit Checkpoint under Shift Clearance. |

The cutter's physical sequence carries the story. Nova confirms the bypass, the live test feeds a buried conduit, and the conduit stays lit after the bench loses power. The fault log names Nova and explains the clearance problem Jed raises afterward.
