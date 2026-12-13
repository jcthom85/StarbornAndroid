# Hold the Stars · Combat status art direction

**Design proposal · December 12, 2026**

Make conditions visible on the actor. A crew member’s face can react. An enemy can flinch, vent, or frost over. The thing the player learns is the condition’s shape, color, and motion. Those stay consistent regardless of who receives it.

This specifies presentation. The status engine continues to determine whether an effect lands, what it does, and when it ends. The existing tap-to-inspect list stays available.

## What stays the same on both sides

- **Shape and behavior carry the meaning.** Freeze forms angular crystals that hold still. Burn rises in pointed embers. Short breaks into jagged, interrupted arcs. A player should be able to identify them in grayscale on a still frame.
- **Palette belongs to the effect.** Use the same highlight color on the cue and its icon. The values below are starting accents. Give pale marks a dark edge on bright scenes and preserve the local lighting on the actor. Avoid full-face or full-sprite color washes.
- **Scale and attachment may differ.** Place effects around a crew portrait’s inner edge so the face stays readable. On enemies, anchor them to the sprite, contact point, or joint. On a tiny enemy or boss part, use a complete local symbol and echo it beside its name. Keep the same outline and color when the effect has to shrink.
- **Motion explains the change.** On application, give a short one-shot cue. During the effect, keep a stable mark. Play a tick cue only when the mechanic produces a tick. Refreshing the effect updates the detail readout without repeating the original face reaction. A resisted attempt can show “Resisted” where the game confirms resistance. It leaves no active mark.
- **Keep each visual lane distinct.** The outer crew ring still means readiness or targeting. Enemy target brackets still mean selection. Attack warnings still name the source and target. Effects use the actor or part and the adjacent status icons.

## Visual dictionary

Each row gives one shared visual identity. Variants within a family keep its palette and silhouette, then add a detail when the gameplay difference matters. Inspect retains the actual effect name and rule. The IDs in the last column describe the current authored catalog, including encounter-specific states.

| Family | Shared motif and palette | Different materials and important variants | Current IDs |
|---|---|---|---|
| **Freeze** | Faceted ice grows inward and locks. Ice blue `#AEEAFF`, near-white tips. | Frost on the portrait edge. Ice plates lock around an enemy joint or across a small creature’s feet. | `freeze` |
| **Short** | A broken zigzag arc, with two quick separated sparks on application and a fixed fork afterward. Electric lilac `#BBA2FF`. | Arc beside a face or along a seam. Same broken rhythm on either side. This is a lost action, so avoid reusing it for a generic Shock hit. | `short` |
| **Stun / Stagger** | An uneven starburst and a short jolt. Pale gold `#FFE08A`. | Stun gets a suspended star. Stagger gets the same fractured star leaned to one side. Full-sprite recoil is optional where animation supports it. | `stun`, `stagger` |
| **Skill lock** | A segmented signal pinches shut. Plum `#DB91E8`. | Jammed gets a broken connector. Silenced gets a crossed waveform. A fixed symbol communicates blocked skills without implying a skipped turn. | `jammed`, `silence` |
| **Meltdown** | Pointed embers rise. Hot orange `#FF873F`, amber tips. | Embers skim the portrait edge or rise off the affected hull plate. The flare happens when damage ticks. Keep the flame readable in the orange Foundry with a dark base. | `meltdown` |
| **Erosion / Corrosion** | A pitted droplet and small etching marks. Acid lime `#C4DD69`. | Erosion can gain one more etched notch as it ramps, if current potency is available. Corrosion keeps a steady mark. Crew and enemies share the droplet even when its texture differs. | `erosion`, `corrosion` |
| **Bleeding** | A heavy downward drop with a short broken trail. Carmine `#EF6D89`. | Keep it emblematic and non-graphic. Machines use the same mark only if the runtime actually gives them Bleeding. | `bleed` |
| **Brittle** | Fixed branching cracks with two separated edges. Icy white `#DCECF7`. | Cracks can sit on the target’s silhouette or a part seam. The open crack shape distinguishes it from the solid ice crystal and immobilization of Freeze. | `brittle` |
| **Exposed / Marked** | Two open brackets around a gap. Rose-red `#F18282`. | Exposed uses a split seam or open vent. Marked adds a center point. Tether and cable variants can add a short line or chain. Crew Opening uses two staggered chevrons and keeps the source/eligible ally readout in Inspect. Keep these smaller and inside the target-selection brackets. | `exposed`, `marked`, `radiators_exposed`, `sector9_exposed`, `spire_exposed`, `ring_link_exposed`, `ring_gravity_tether`, `ring_detention_mark`, `source_review_mark`, `source_exposed`, `foundry_magnetic_mark`, `foundry_opening`, `crew_opening` |
| **Reduced output / accuracy** | A fraying or obscured symbol. Slate lavender `#ADA8DD`. | Discord and Cable Drag use a fractured downward stroke. Blind and Optics Static use an interrupted eye. Confused uses split directional marks. Do not suggest friendly fire or randomized actions unless the rules change to support it. | `weak`, `blind`, `dazzled`, `confuse`, `ring_capture_drag` |
| **Protection** | A curved shield settles briefly and leaves an anchored arc. Aqua `#75E6D4`. | Guard and Braced use a low arc. Sustained barriers use a shield outline. Invulnerable uses a closed double outline. Mirror Guard adds an outward return stroke. Carapace, root, memory, and metal surfaces can texture the arc while retaining its outline. | `guard`, `defend`, `braced`, `shield`, `invulnerable`, `sector9_carapace`, `sector9_root_shelter`, `spire_shelter`, `foundry_titan_barrier`, `ring_guard`, `ring_command_ward`, `source_echo_shelter` |
| **Regeneration** | A round plus and a short upward pulse on an actual healing tick. Mint `#9CE8A6`. | Same plus on crew, creatures, and machines. Shields use the arc, so mint and aqua never need to be distinguished by color alone. | `regen` |
| **Overdrive / boost** | Solid upward chevrons. Warm yellow `#FFCE78`. | Overdrive can briefly flare at application. Volley Alignment aligns two chevrons. Ordinary stat buffs favor the existing stat icons with a consistent up/down distinction in the detail view. **Charged** routes through the attack warning since it telegraphs an action. | `overdrive`, `ring_alignment`, `charged`, runtime stat modifiers |
| **Frequency shifts** | Two fixed waveforms distinguish the Ring’s modes. Amber `#FFB766` for Burn weakness and Shock resistance. Blue `#82C4FF` for Shock weakness and Burn resistance. | Put the weakness and resistance on the current affinity readout. No flame or sparks sitting on the actor, since a frequency shift changes affinities. | `ring_frequency_shock`, `ring_frequency_burn` |

## Crew acting and expressions

Use existing portraits first. The game already selects gasping for some immobilizations and damage, happy for some support effects, and confident for readiness or protection. Design the condition cues alongside those reactions so a recipient still feels like Nova, Zeke, Orion, or Gh0st.

| Moment | Direction |
|---|---|
| Short or Stun lands | A quick startled or pained response. If the actor loses control, hold a tense pose until control returns. |
| Freeze takes hold | A braced expression that settles with the ice. Use a steady expression after the first beat. |
| Meltdown, Erosion, or Bleeding lands | Brief recoil or a grimace. Let the face recover while the condition remains visible. A tick can show the motif and damage number without resetting the pose. |
| Meaningful protection or recovery lands | A brief composed or relieved look if it fits that crew member. For everyday buffs, the icon is enough. |
| Actor performs an action | Let the attack or support animation play when the engine allows it. Keep the active condition mark attached through the action. |
| KO, victory, or no matching art | KO and victory retain their existing poses. Use the usual portrait plus the shared shape if a reaction is missing. |

A permanent frightened face would make ailments feel interchangeable. Prefer startled for a sudden hit, strained for lost control, and determined for a character fighting through it. Keep unrelated positive effects out of the expression while a severe negative condition is active.

## Enemies, elites, and bosses

- **Ordinary enemies.** Use sprite-local effects and the existing status readout. For repeats, such as two identical creatures, only the affected instance gets the mark. Resist and immune feedback should appear on the target that actually resisted.
- **Elites.** Use the same motifs at the same relative scale. Where a status creates a real tactical window, include its name in the enemy readout so players can act on it amid the effects. Reserve elaborate motion for application or a major change.
- **Multipart bosses.** Bind the treatment and its icon to the affected part. Keep the effect visible if the player cycles targets and remove it if that part is destroyed. If an effect applies to the chassis, show it on the chassis and its row. Use a shared glow across the assembly only for an effect that applies across the assembly.
- **Native boss states.** An exposed vent can actually look open. A mirror can visibly catch the light. Keep their shared vulnerable or protective motif in the readout, with the exact mechanical distinction in Inspect. A scripted windup uses the warning lane even when the animation also lights up the part.

## Stacking, motion, and readability

Show **one dominant persistent treatment per target**. Prioritize actual action loss, then a time-sensitive prevention or payoff opportunity, then damaging or weakening effects, then routine boosts. A warning only wins attention within the attack warning lane. If two effects have the same priority, keep the current treatment until it expires or stops qualifying. Never cycle effects by time alone.

Allow one secondary static mark when two states materially change the next decision, such as Burn behind a shield or Exposed during a short opening. Put the remaining icons in the existing strip and use a count for overflow. The tap-to-inspect list shows names, remaining turns, stats, and source where relevant. Exact information must remain available when the portrait, part, or status row is covered by a temporary panel and after that panel closes.

Reduced motion retains the static shape and priority but skips looping motion and tint changes. Combat Flashes off keeps effects local, with no luminance flash. Never use rapid blinking or global tint to signal a condition. Design the pale and dark treatments against Titan’s Foundry background and a bright Sector 9 backdrop, then disable color as a final check.

## First art pass and approval scene

1. Design **Freeze, Short, Meltdown, and Shield** first. For each, draw one shared glyph and show it on an 80 dp crew portrait, a small enemy, and a Titan part. Reuse the same highlight swatch. Add one still application frame and one still persistent frame.
2. Use a **Titan Walker comparison scene**. Nova is affected by Meltdown and Shield. For the Missile Battery, show Freeze only if a legal setup confirms it can apply. If the battery resists Freeze, show the resistance response and use a susceptible regular enemy for the cross-side Freeze comparison. The Cutting Arm should have its own live warning. Use a separate short capture for Short if all four effects make the first screen too busy.
3. Review at 360 and 411 dp portrait widths, with all four crew members visible. Repeat with One-handed targeting open, motion reduced, flashes off, and color removed. Use the current combat framing and keep the enlarged crew portraits.
4. Give a fresh player five seconds, then ask which target is impaired, what is protecting Nova, and where the next attack comes from. Have them open Inspect and find exact names and durations. Call it ready to extend when players recognize the same effect across sides and can distinguish it from a warning without a legend. Rework the shape or placement first if they miss it.

### References in the project

- [Authored status catalog](app/src/main/assets/statuses.json)
- [Crew expressions and enemy-part layout](app/src/main/java/com/example/starborn/feature/combat/ui/components/RosterViews.kt)
- [Current status icons and Inspect details](app/src/main/java/com/example/starborn/feature/combat/ui/components/StatusEffectsRow.kt)
