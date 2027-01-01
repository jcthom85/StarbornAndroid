# Combat visual audit · December 31, 2026

**[Android 331 follow-up](ANDROID_EFFECTS_AND_BETA_FEEDBACK_2026-12-31.md).** The nine travel effects and two Firewall indicators now use painted textures. The old generic status ring, extra ground ring and zero-size burst have been removed on Android. The inventory below records the original build.

**[Android 330 follow-up](CLOSED_ALPHA_330_2026-12-31.md).** The approved pass replaced the five Warden drawings on Android, removed a second fracture across the boss and checked all 28 previously uncovered enemies in staged formations. The scripted phone pass is complete. The findings below describe the earlier build.

**Original finding.** The Iron Warden has five purpose-built drawings over his armor. The painted Shield, Short and Opening can all be working correctly with those drawings still on top. The strongest concern is how many independent cues compete for the same space. Outside the Warden, the first thing to verify is whether an Android hit can read twice or a miss can look like contact.

**Follow-up · December 31.** [Impact verification](IMPACT_TIMING_AND_MISSES_2026-12-31.md) resolved the timing question below. The Android generic burst measured 0 × 0 and produced no second ring. Desktop misses showed a physical ring. Android blocked labels clipped. The original code observations below are retained for context.

## What was checked

- Reviewed Android, shared and desktop combat rendering, action dispatch, both sides of combat, portrait and alternate formations, boss states, shields, status mapping, damage, defeat and presentation settings. Compared the relevant code with the private beta tag `v1.3.244-private-beta`. The Warden layer dates to December 22 (`479c337b`). The late December status, Opening and hit-art work (`b709fea4`, `873605f3`, `59956762`) addressed different layers. The Warden drawing and Android hit timing predate 5f.
- Rechecked the [original 328 bundle](CLOSED_ALPHA_328_2026-12-31.md) at `playtests/artifacts/continue-recovery-328/fixed328.aab`. Its SHA-256 matches the recorded `9e02a9ef…aa4fd2644`. All **13 hit and 22 status/Opening PNGs** match current source bytes in the bundle and the local debug and isolated playtest APKs. This establishes packaging. A particular device can still fail to load a texture.
- Examined existing Pixel frames for all five Warden states, compact Warden and Loader Break, plus the earlier Smoke Guard frame. Used older [Titan](../design/phase-f/titan-disabled-1.jpg), [Silence](../design/phase-f/silence-formation.jpg), [Beast](evidence/world2_authored_combat_2026-11-13/beast-phone-font1.3.png) and [desktop Titan](evidence/authored_combat_world1_2026-11-12/desktop-titan-portrait.png) captures for layout context only. They predate the current effects. No fresh encounter, phone operation or motion capture was part of this audit.
- [Coverage by enemy](COMBAT_VISUAL_COVERAGE_2026-12-31.csv) inventories all **70 production definitions** in `enemies.json`, including 9 bosses, 62 enemies with authored rules and 55 with windups. The 445 room records reference 59 distinct IDs through enemies or parties. Events add Beast, Crucible Champion and First Choir. The remaining eight are a reserve, a partner, four Titan parts and two Silence anchors. Development-only combat prototypes are outside this count. A definition or room reference alone does not prove live reachability.
- Cross-checked the two existing [5f campaign panels](MOMENTUM_IMPLEMENTATION_2026-12-31.md) in `playtests/artifacts/momentum-5f-328/{baseline,varied}/build/reports/ally-opening-ordinary-*/events-*.json`. Each has 16 seeds × 27 encounters. The CSV counts presence in each encounter's enemy roster once per base ID, stripping the suffix beginning with `#`. Both panels contain the same **42 of 70** IDs. The other 28, including Crucible Champion and First Choir, have static coverage only in this comparison. A reserve may never enter. These 864 records establish encounter coverage only.

## The Iron Warden

The [shared Warden renderer][warden] chooses one state at a time for a living Warden during combat. [Android][roster] and [desktop][field] place it over ordinary condition art. It has no image-loading gate. The prior phone captures are under `playtests/artifacts/momentum-5g-pixel/frames/`.

| Existing frame | Drawing visible over the boss | Information to preserve |
|---|---|---|
| `warden-seam.png` | Amber clamps around a bright vertical strip | Zeke holds the seam for Nova |
| `warden-relay.png` | Two cyan zigzags and bright terminals | Nova marked the relay for Zeke |
| `warden-vent.png` | Three rising streams across the chest | Burst stopped and armor exposed |
| `warden-wedge.png` | Outlined plates and a long amber wedge | Burst still coming at reduced strength |
| `warden-gap.png` | Split plates and a gold diamond | Next attack has an open gap |

In the seam and wedge frames the blue shield rim, purple arcs, red Opening arrows and center drawing are visible together. In the relay frame white hit tint further washes out the armor. The compact wedge shrinks these cues into a very small silhouette. The frame confirms the combination of layers. It cannot establish how long the white tint lasts. Zeke’s illustrated insert, the small signal icon, the text prompts and accessibility descriptions are separate. Keep the distinction between a weakened burst and a stopped burst even if the art changes.

## Other fights with special treatment

[RefinedFormation][formation] draws behind and sometimes in front of the sprites on Android’s phone formation and desktop’s authored formation. The wider Android roster can take a separate composite path for Titan and Silence. Check both layouts before assuming a backdrop is universal. The following are code findings. No second boss uses the Warden’s five drawings.

| Encounter | Extra presentation | What to check in motion |
|---|---|---|
| The Source Beast | Gold recovery light | Recovery versus an ordinary hit or a mark |
| Administrator | Shared shelter and exposure art plus Interdictor reserves. No unique central drawing found | Reinforcement arrival, overlapping shields and multiple defeats |
| Titan Walker | Four fixed gold struts in the backdrop | They have no individual living-part check. Look for stray lines as the battery, arm, cannon and projector fall |
| Crucible Champion | Phase furnace glow behind and in front of the figure | Check orange light against burn and critical hits. Include the optional event |
| Compliance Avatar | Dashed cyan arc to the living Directive Conductor | Check that the arc disappears with the partner and still reads through a ward |
| The Ascended · Soloist | Violet concentric halo and light | Contrast against Source attacks and cosmic defeat |
| The Ascended · Silence | Halo changes with phase. Dashed links depend independently on Voice and Memory | Remove anchors in both orders. Check the surviving link, then neither |
| The First Choir | Cyan halo, extra phase halo, vertical lines and floor ovals | Include the postgame fight. Separate the formation from Tune World’s crew portraits |

These range from subtle light to essential target relationships. Titan’s fixed lines warrant a check. There is no frame evidence here that they visibly float. Outside bosses, **Firewall Construct** is the clearest exception to the status-art pass.

## Effects shared across fights

| Layer | When the player can see it | Assessment |
|---|---|---|
| Persistent conditions and Opening | [Condition mapping and drawing][status] covers 39 of 41 catalog IDs. All 215 skill records were checked for status applications. The same two frequency IDs are the only unmapped catalog applications. Aliases share art, Aftercare reuses Regen and Opening has its own image. | Painted silhouettes still use animated glow, flecks and transitions. Ordinary conditions generally get two slots, one while Broken, with barrier priority. Opening, boss states, hits and Break can sit outside that limit. |
| Firewall frequencies and runtime buffs | `ring_frequency_shock` and `ring_frequency_burn` use waveform and weakness text. [Android][fx] can add a generic ring for unmapped applications. Each campaign panel logged 20 Shock and 9 Burn shifts. Runtime defense and evasion buffs also appear in logs. [Smoke Guard][controller] suppresses its two duplicate buff cues. | Keep the waveform and explicit vulnerability. Check the added ring separately. Logged applications do not establish how many flashes appeared. |
| Android direct hits | [Hit styles][fx] select an image by skill, then supported element when a skill ID exists, then actor including Jed. A loaded hit uses painted art. A missing painter can draw a small fallback circle. | The missing-painter circle is separate from the normal generic burst below. |
| Generic elemental impacts | [Controller][controller] requests styled hits for positive direct Basic or Skill damage from the actor. Other damage can still produce an impact. [Burst][element] draws thermal sparks, lightning, ice, acid droplets, Source rings or kinetic ticks if the target has no active styled hit on Android. | Check enemy Basics and unstyled physical skills, status ticks, reactions, misses, blocks and hits on allies. A miss can reach the default ring. See timing below. |
| Projectile and floor | Nine Android styles draw a separate path when centers are known and motion allows. Shock Arc draws lightning, Orion Jewel and Source Resonance draw ribbons. Laser, Cryo, Thermal, Solar, Acid and Precision draw other traveling effects. Enemy hits can also light the floor. | A painted impact can coexist with a drawn Arc Tether. Preserve direction and target tracking. |
| Guard, Brace, Link and blocked damage | [DefendedShieldFlashOverlay][warden] draws a brief hexagonal shield and sparks on prevented damage or a block, independent of the persistent barrier. | Check stacked protection on either side, especially a blocked hit with a generic ring. |
| Stability and Guard Break | [Break renderer][break] draws the Broken field and orbiting stars, a shockwave, shards and a badge. A new Stability break and a player guard-breaking skill removing the last applicable blocking status are distinct events. | Check Loader, Heavy Lifting, Security Post and Warden. Retain the difference between losing protection and losing a turn. |
| Smoke Bomb, healing and warnings | Android adds gradient smoke to upgraded Guard when flashes are enabled. Support tint, telegraph pulses, weakness and critical accents, hit tint, recoil, shake, floating numbers and break accents also use code. | Keep Smoke Bomb legible as smoke. Separate transient feedback from persistent status art. Preserve warning targets and timing. |
| Defeats | [Shared defeat effects][ko] combine sprite movement with bursts, cracks, dissolve bands, rings and embers. Bosses run about 1.95 s with industrial, organic, cyber or cosmic variants. Other current tiers, including elite parts and the hazard, take the standard path. Allies can use the standard effect. | Check a crew KO, several simultaneous enemies, a detachable part and each boss family. The separate miniboss branch has no exact production tier match. |
| Desktop | [Combat cues][desktop] can combine an elemental burst with [procedural hero signatures][hero] for Nova, Zeke, Orion and Gh0st or generic melee, ranged and cast strokes. There is also a legacy Ollie branch. Status flashes and dots can accompany mapped statuses. Healing crosses, support, warning and defeat cues remain. | Desktop shares painted conditions and Opening. Its attack path does not use Android’s 13 hit sprites. Review separately, including Jed and enemy attacks. |

### A possible second impact on Android

[CombatScreen][screen] retains each damage record for 720 ms, or 1,800 ms on Guard Break. The styled hit is removed after 500 ms plus 60 ms, or 560 ms plus 60 ms for Blade Flurry, Solar Beam and Source Resonance. [CombatFxOverlay][fx] checks whether the **target’s current list** of hit art is empty for every damage record. It does not remember which damage record already had art.

For an isolated hit this leaves **100–160 ms** in which the generic burst can begin after the image has faded. Guard Break leaves **1,180–1,240 ms** available for a burst that normally lasts 240 or 310 ms. Another hit on that target can also suppress an unrelated burst. Frame scheduling and target removal matter. The code allows a second burst. Its visibility still needs frame-by-frame verification. The two panels recorded 564 and 607 misses respectively, so contact feedback on misses deserves a deliberate check.

### Keep separate from replacement art

- The fallback condition silhouettes and Opening fallback remain available when textures are unavailable. The legacy shield field requires a shield ID with no condition mapping. All five IDs it checks are mapped. Neither fallback explains the five Warden states.
- Selection ripples, shadows, ground marks, target corners, threat diamonds, readiness and phase meters, damage labels, timed prompts, elemental and frequency glyphs, Overcharge accents, retreat and outcome UI provide feedback or navigation. Keep their meaning, legibility and accessibility. No reason surfaced to redraw every geometric UI element.
- Room environmental effects, active-character light, desktop stage motes and transition shutters or waveforms sit outside the hit and condition paths. Android’s standalone `BattleStageBackdrop` has no active call site in this checkout. The phone screen supplies its own lighting. Preserve reduced motion, disabled flashes, high contrast and hidden-number modes in any follow-up.

## Recommended decision

1. **First, confirm contact feedback without changing it.** Capture a normal Basic, Arc Tether, a miss, a block, a tick, a multi-hit and a Guard Break through the end of each damage label on both sides where applicable. Compare a clean target and a shielded target. Decide whether any repeated flash needs a timing fix before commissioning more hit art.
2. **Make the Warden the first art discussion.** Compare all five states at identical normal and compact sizes with Shield, Short and Opening active. Favor a single readable change to the existing shield per state. Preserve both response orders, the insert, prompts and accessible descriptions. Avoid five more full-size competing layers.
3. **Then assess shared effects by visibility.** Prioritize Break and prevented damage, then smoke, projectiles and defeat families. Spot-check every boss row above, Firewall and the alternate layouts. Keep useful links and subtle light unless captures show a problem. Scope desktop parity separately.

No replacement, timing change, new test run, 5g restart or release action was authorized by this audit. Return to the [living roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) for the decision.

[warden]: ../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/combat/WardenBattlefieldVisuals.kt
[roster]: ../../app/src/main/java/com/example/starborn/feature/combat/ui/components/RosterViews.kt
[field]: ../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopBattlefield.kt
[formation]: ../../shared/src/androidJvmMain/kotlin/com/example/starborn/ui/combat/RefinedFormation.kt
[status]: ../../shared/src/androidJvmMain/kotlin/com/example/starborn/shared/combat/CombatStatusVisuals.kt
[fx]: ../../app/src/main/java/com/example/starborn/feature/combat/ui/components/CombatFxCanvas.kt
[controller]: ../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/viewmodel/CombatController.kt
[element]: ../../shared/src/androidJvmMain/kotlin/com/example/starborn/shared/combat/CombatElementVisuals.kt
[break]: ../../shared/src/androidJvmMain/kotlin/com/example/starborn/shared/combat/StabilityBreakEffects.kt
[ko]: ../../shared/src/androidJvmMain/kotlin/com/example/starborn/shared/combat/CombatDeathVisuals.kt
[desktop]: ../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopCombatFeedback.kt
[hero]: ../../desktopApp/src/main/kotlin/com/example/starborn/desktop/ui/DesktopHeroAttackFx.kt
[screen]: ../../app/src/main/java/com/example/starborn/feature/combat/ui/CombatScreen.kt
