# Hold the Stars — Combat economy and Source Arts overhaul

**Decision handoff · Option B · Build 327 / 1.3.243 · main at 0b439219**

The selected direction is personal Momentum for powerful actions, permanent progression through six Architect Echoes, and a smaller Nova ability list. This document records the design and proposed implementation. Gameplay changes and validation are pending. Treat all new numbers and proc details as initial playtest values.

## What a player should experience

A hero can respond to a threat immediately. A weapon attack builds toward a stronger response. A well-timed attack on a teammate’s Opening gets there faster. Nova learns something permanent from each world, Zeke protects and disrupts, Orion restores HP, and Gh0st exploits precision and timing.

For example, Zeke creates an Opening with Shatter Blow. Nova fires her shotgun into the group, hits the marked enemy, and earns two pips. On her next turn she can spend both on Blast Wave or spend one on Construct and keep one. The player sees those choices before committing. Other crew members and enemies can act between those turns.

Keep the existing three personal pips, ATB, cooldowns and ability drawer. Avoid a new resource, a skill loadout screen, a mandatory party sequence or extra confirmation taps. Cooldown adjustments alone leave long rotations available. Equipping a single Echo adds preparation and makes previous story rewards compete for space.

Coordinate with sections 3–4 of the [demo and campaign plan](HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md). Keep its matched comparisons and cooperative play goals. This design changes the ordinary Momentum reward for skill follow-ups. Preserve the rest of the Opening interaction and the finale’s two-voice feedback.

## Build 327 baseline

The existing local report at `app/build/reports/crew-balance/results.json` contains 2,304 independent fights across three checkpoints. The figures below combine earned and prepared starts. Counts come from the report and corresponding action traces. The original deterministic replay is separate.

| Checkpoint | Fights | Skills | Basics | Items | Skill share | Wins |
|---|---:|---:|---:|---:|---:|---:|
| Early / Foundry | 768 | 14,177 | 4,157 | 116 | 76.8% | 768 |
| Middle / Ring | 768 | 11,857 | 895 | 568 | 89.0% | 764 |
| Late / Source | 768 | 13,627 | 2,469 | 73 | 84.3% | 768 |
| Total | 2,304 | 39,661 | 7,521 | 757 | 82.7% | 2,300 |

The prepared-only subset accounts for the earlier 82.4% skills and 17.3% Basics figures. No Guard commands occurred in the main comparison. The four defeats were three in Deep Tear and one in Orbital Security Hub. The report showed zero rejected commands and zero timeouts.

| Late actor | Skills | Basics | Items | Basic share of own actions |
|---|---:|---:|---:|---:|
| Nova | 5,057 | 19 | 24 | 0.4% |
| Gh0st | 5,324 | 11 | 35 | 0.2% |
| Zeke | 1,792 | 1,287 | 10 | 41.7% |
| Orion | 1,454 | 1,152 | 4 | 44.1% |

Nova and Gh0st took 64.8% of all late player actions and 76.2% of skill actions. Skills triggered 5,155 of 6,161 late Crew Combo events. A single AoE can trigger multiple events. Actual pips gained can be lower because of the cap.

**Interpretation.** The [simulation policy](../../app/src/test/java/com/example/starborn/domain/playtest/CrewBalanceExperiment.kt) usually chooses a positive-scoring damaging skill before considering a Basic. It specifically chooses Link for group healing and largely ignores Scan, Smoke Bomb and Construct. All four heroes used their starter weapons in these traces. These are scripted availability and pacing observations. Human preferences, comparative weapon value and optimal tactics need separate evidence.

### Why rotations dominate

- Powered skills can fire at zero, then automatically spend the whole bank when charged. Cooldowns tick on personal turns. Weakness or Vantage reduces active cooldowns again, including the just-used ability. Two or more pips also reduce its cooldown.
- An ally can consume an Opening with a skill, gain Momentum per marked target and leave a replacement mark. Equipment can add more. A two-action charged weapon currently earns just one pip on release.
- Basics roll accuracy and use Strength, weapon damage and variance minus half Defense. Skills use their scaling stat, weapon damage, percentage power and Focus potency. Most skills have fewer accuracy checks. Both paths still resolve affinities and other mitigation. Untyped skills can inherit weapon elements and damaging skills can apply weapon payloads.
- Nova and Gh0st gain one Agility per level. Speed also reflects base Agility, equipment, talents and meals. Hold growth, damage formulas, general cooldowns, weakness rewards and Build 327’s party-size Break escalation steady in the first pass. Isolate later tuning.

## Six Echoes and Nova’s kit

Use the [six Echoes canon](../story/NARRATIVE_CANON_MIGRATION_HANDOFF.md#46-architects-aethel-and-the-six-echoes), [event callbacks](../../app/src/main/assets/events.json) and [quest order](../../app/src/main/assets/quests.json). Each Echo grants a lasting capability. Keep these ownership IDs and the existing order of story rewards.

| World and Echo | Acquisition and ID | Proposed combat effect |
|---|---|---|
| 1 · Tuning Fork | MQ03 Fork handshake, `nova_blast_wave` | **Blast Wave · 2 pips.** Formation-wide damage, Guard Break and Stun. |
| 2 · Bridge | Recover in MQ03. Learn `nova_link` after the Beast and Orion’s MQ04 Anchor Drill. | **Link · passive.** When a teammate consumes Nova’s Opening, restore 15 Stability to Nova and that teammate once per action. Show the connection and retain the distinctive cue. |
| 3 · Lens | MQ14 Lens pickup, `source_art_scan` | **Scan · passive.** Nova’s first successful Basic against each enemy in a fight reveals its elemental weaknesses and attempts Discord. Display discoveries in Inspect. |
| 4 · Anvil | MQ19 Anvil pickup, `source_art_construct` | **Construct · 1 fixed pip.** Give living allies one turn of Guard and restore Stability. Start by testing 15 each. Remove direct HP healing. |
| 5 · Anchor | MQ24 Anchor pickup, `source_art_stasis` | **Stasis · 2 pips.** Focused hard control against a dangerous target. Respect immunity and control recovery. Verify how Freeze and Stun overlap. |
| 6 · Key | Acquire `key_relic` in MQ26. Earn `source_art_tune_world` in MQ30 after both Vale forms fall. | **Tune World · 3 pips.** Postgame crew-powered Source finisher. Preserve the final tuning interaction, credits and postgame unlock. |

The Chime and optional Bridge calibration record are separate from the six Echoes. Installing the Bridge consumes its inventory item. Use earned skill ownership for Link. The World 2 Anchor Drill is distinct from the World 5 Anchor.

Correct Tune World’s “four relics” text to distinguish six Echoes and four crew voices. Nova’s personal Source connection burns out permanently. Describe postgame Arts through the crew’s circuit and preserve access to earned powers. Keep normal progression, postgame and NG+ behavior distinct from debug fixtures that pre-grant skills.

### Nova’s commands and upgrades

The [level-10 checkpoint](../../app/src/main/assets/playtest/crew_late.json) contains ten Nova actives before AP. Both branches can add two, level 12 adds Rend Round, and the ending adds Tune World. With every unlock that is 14 current commands. Target at most **eight during the campaign and nine after the ending**.

| Existing ID | Role after the change |
|---|---|
| `nova_arc_tether` | Keep Shock, Opening and Loader/Warden interactions. |
| `nova_hydraulic_kick` | Keep immediate single-target Guard Break and the training route. |
| `nova_cryo_vent` | Keep Brittle and the Controlled Vent upgrade. Brittle increases incoming physical damage by 50%. Stasis supplies hard control. |
| `nova_breaker_bolt` | Keep the Saboteur AP reward for focused Stability damage. |
| `nova_scatter_charge` | Keep the Improviser AP reward for economical area damage. |
| `nova_smoke_bomb` · level 4 | Upgrade Nova’s Guard with temporary Evasion. Start with +15 for two personal turns. Retire the standalone command and its old special case. |
| `nova_plasma_burst` · level 8 | Upgrade Basic Attack. Trial Meltdown on one struck enemy when a completed attack crosses from below two pips to at least two. Limit repeat triggers. |
| `nova_rend_round` · level 12 | Upgrade Basic Attack against Broken or Staggered targets. Test a modest damage bonus or Bleed before combining them. |
| `nova_pulse_grenade`, `scrap_shot`, `nova_cheap_shot`, `slide_kick` | No regular grant found. Exclude from playable lists and unlock-all presentation. Retain legacy ID resolution. |

For Plasma Burst, start with a two-personal-turn recharge and one deterministic target. Include Opening gains in the crossing check. A miss cannot apply Meltdown even when Momentum increases. Check percentage-based ticks against bosses and avoid duplicate weapon statuses. For Rend Round, check vulnerability before the hit and normalize the Stagger alias. Neither upgrade should require a specific AP branch.

**Protect Orion’s role.** Construct currently heals 230 base HP per ally plus Guard. Link heals 145 plus Regen. Both scale with Focus and Momentum. Remove both sources of Nova healing. Preserve Orion’s Field Patch, Field Treatment, Triage, Aftercare, Nano Repair and Lifeline Focus interactions. Preserve Zeke’s immediate Cover and emergency Last Line. If attrition becomes too harsh, measure Orion’s recovery opportunities and tune his kit first.

## Personal Momentum rules

The table gives the **minimum to cast**. Keep the bank at 0–3. Label zero-minimum attacks as usable at zero because they still spend stored Momentum. Show the actual spend before confirming a target.

| Hero | 0 minimum | 1 minimum | 2 minimum | 3 minimum |
|---|---|---|---|---|
| Nova | Arc Tether, Hydraulic Kick | Cryo Vent, Breaker Bolt, Scatter Charge, Construct | Blast Wave, Stasis | Tune World |
| Zeke | Shatter Blow, Cover, Bulwark Stance | Overload Fists | Quake Slam | — |
| Orion | Prism Lance, Field Patch, Field Treatment, Nano Repair | Disruption Pulse | Stasis Field | — |
| Gh0st | Headshot, Intercept, Harden | Venom Edge, Disarm, Phase Counter | System Crash, Shadow Flurry | — |

- **Damaging skills** spend all current pips on a valid cast. Keep normal power at zero, +25% at one, +50% and one turn off cooldown at two, +80% with the same refund and guaranteed critical damage on landed hits at three. A miss still spends. Keep cooldowns and usage caps independent of affordability.
- **Free support** preserves stored Momentum. **Paid utility** spends its stated cost only, initially one for Construct and Disruption Pulse. No implied damage multiplier, critical or refund for these actions. Field Patch currently drains Momentum despite its custom heal ignoring the multiplier. Fix the behavior and preview together.
- Explicitly classify other reachable skills, including Guardian Covenant, Signal Jammer, Sunbeam and any legacy unlocks. Preserve guest Jed, enemy rules and existing debug behavior. Check all story-required counters and opening turns before settling thresholds.
- **Completed Basic** earns one pip, including ordinary misses. Spread earns one per command. Charging earns zero. A one-turn charged weapon earns two on discharge. Preserve cancellation on a valid switch. Guard has no general gain.
- **Crew Combo** keeps +10% HP damage and +15% Stability damage on eligible follow-ups. Only a Basic that damages an ally-marked target earns the ordinary extra pip, at most once per action. Resolve each eligible mark, preserve replacement marks, and retain per-target events for accessories, Link and Silence. Skills can still make and consume Openings.
- Keep preemptive initiative, boss intel, gear and mod rewards separate and capped. Check Harmonic Resonator Codex, Astral Weave, break/crit gains and max-spend effects. Cap the bank after each award. Log actual gains and avoid granting ordinary follow-up pips for items, ticks or reflections.

Watch the interaction between minimum spend and guaranteed power. At two pips Blast Wave always gets at least +50% and a refund. At three, Tune World’s current 300 power receives both +80% and a guaranteed critical on hit. Measure damage, action denial and repeated casts before changing base power.

## Implementation map

Paths below use [the runtime package](../../gameRuntime/src/main/kotlin/com/example/starborn), [Android package](../../app/src/main/java/com/example/starborn) and [assets](../../app/src/main/assets) as roots. Suggested helper names can follow existing conventions.

1. **One shared decision.** Define skill requirements, spend policy, active/passive presentation and Echo association in domain data. A pure `SkillEconomy` calculation should return availability, reason, spend, remaining bank, effective cooldown and actual bonuses for the specific action. Use the same rules in UI, controller, processor and simulation. Avoid inferring cost from positive base power or a Source Art tag. The six current records have mixed types.
2. **Resolve ownership.** Combine character defaults, `unlockedSkills`, core grants and purchased nodes through `WorldAssetDataSource`, `CrewBuildPrototype`, `NovaBuildPrototype` and `CombatController.skillsForPlayer`. Resolve upgrades before filtering commands. Check both JSON and Kotlin-defined skills. Keep enemy and guest lookups isolated.
3. **Validate before mutating.** In `CombatController` and `CombatActionProcessor`, recheck ownership, action type, cooldown, Jammed, uses, target legality, Last Line and Momentum before commitment. Rejected input must leave turn, tutorial, weapon charge, counters, bank and cues untouched. Preserve legitimate forced skips. Charge once per accepted action, then apply effects, personal ticks, weakness rewards, follow-ups and equipment in a documented order. Remove any second bank reset that could erase a new reward.
4. **Resolve Echo effects.** Use `TalentEffects.afterDirectAction` and structured hit/Opening events. Track per-action payouts separately from per-target marks. Keep Scan keyed to enemy instance for this battle, including reinforcements. Persist discovered weaknesses by enemy definition through the existing session API. Discovery must work even if Discord is resisted. The current controller listens specifically for Scan’s status application. Replace that dependency. Cover death, immunity, duplicate targets, missed hits and capped Stability.
5. **Preserve adjacent mechanics.** Review `CombatEngine`, `CombatElements`, `ModPassives`, `AccessoryPassives`, `WeaponPassives`, `WardenLockOn`, `PartyCombatStats` and `LevelStatGrowth`. Keep existing Break escalation, Brittle, Cryo Bypass, Guard banking, payloads and charged splash targeting. Test both orders of the Warden lock and the first-round Loader with and without scouting.
6. **Show the result.** Update `SkillsDialog.kt`, `CommandPalette.kt`, `CombatScreen.kt`, shared/desktop equivalents, `AbilityPowerLabel`, `CombatClarity` and `CombatIntentPresentation`. Replace the hardcoded six-ID presentation list and Link healing copy. Use the shared decision for compact rows, details, badges, Inspect, counter suggestions, banners, cut-ins, sound and accessibility semantics.

### Phone and story presentation

Keep Attack and Abilities in their current positions. Show “Attack All +1”, “Charge”, “Fire +2” and conditional Opening gains. Preview “Need 1 more Momentum” where it helps. Keep unavailable abilities inspectable. Distinguish cooldown, blocked status and insufficient charge. Avoid promising extra pips at cap or guaranteed hits. Use text alongside icons.

Within Nova’s existing drawer, show up to five Techniques and a separate compact Source Arts section. Keep Link and Scan visible in character details with brief activation feedback. Check small phones, landscape, large touch targets, 135% text, high contrast, screen reader labels, controller navigation and desktop parity.

Review `skills.json`, `progression.json`, `events.json`, `quests.json`, `tutorial_scripts.json`, `rooms.json`, `milestones.json`, item descriptions, AP text and relevant cinematic copy. Preserve callback ordering. Revise `combat_momentum`, `source_art_unlock`, `link_unlock`, `scan_unlock`, `construct_unlock` and `stasis_unlock`. Keep the physical ground and separate voices in the Anchor Drill. Update the room hint promising Link healing. Reuse existing cues where appropriate.

## January 1 Private Beta and existing saves

Prefer a derived change to earned abilities. Keep current IDs, AP prices, purchases, quest tasks, milestones, tutorial completion and progression version 1. Preserve `LegacyCrewProgression`’s version-0 defaults, frozen credit table and one-time adoption behavior. Existing owners of Smoke Bomb, Plasma Burst, Rend Round, Link and Scan should see their new benefits immediately, with no repurchase or duplicated rewards. Explain changed abilities briefly to returning players.

- Check `GameBootstrap`, `ExplorationXpAwarder` and combat victory unlock summaries. Handle level jumps and recruitment. Report an upgrade as an upgrade. Avoid granting missing story Arts solely from level, world or inventory.
- Check `OpeningNarrativeMigration` around the Fork, Bridge recovery, pending drill, completed drill and installed Bridge. Verify MQ26 before and after acquisition and MQ30 before and after final tuning. Repeated loading must be idempotent.
- Test copies of representative legacy, Build 327 and actual beta saves when available. Exercise autosaves, manual saves, quicksaves, pending battles, nested battle checkpoints, retry and NG+. Preserve the game’s established restart/resume semantics. Check AP, HP, inventory, equipment, discovered weaknesses, story state and ability ownership. Never overwrite player originals.
- Keep transient proc state scoped to the encounter. If a live battle is restored, preserve the relevant once-per-fight state. If the game restarts a battle from its checkpoint, reset it consistently. Document any remaining untested save cohort.

## Delivery and verification

Work through the phases in order. Inspect current branch, local diffs and concurrent work before editing. At audit time the legal-route runner, opening migration, app services and several tests already had local changes. Reconcile with current files and preserve unrelated work. Keep before/after reports separate because the experiment reuses its output path.

### 1 · Establish comparisons before changing gameplay

- [ ] Reproduce the existing 16-seed experiment, three invested builds plus unspent, earned and prepared starts, deterministic replay and three-fight attrition run. Record revision, current local changes, settings, seeds, fixtures and pre-existing failures.
- [ ] Preserve the existing tactical and aggressive policies. Add the campaign plan’s Basic-only, strongest offense against lowest HP and strongest offense against highest max HP comparisons. Add a Momentum-aware tactical policy that weighs weapon shape, expected damage, next-turn access, urgent counters and recovery. Keep policy names and legal fallback behavior explicit.
- [ ] Log per-actor command counts, Guard separately, eligible and blocked skills, Momentum gains by source, overflow, spend tiers, consecutive skills, Opening consumption, charge starts/releases/cancellations, damage, Stability, effective healing, KOs, enemy actions, items, timeouts and rejections. Count commands once even for AoE.
- [ ] Extend `compareLateGear` with single, spread, charged and elemental/modded comparisons. Separate forced opening demonstrations from freely chosen attacks. Distinguish equipment fixtures from legally earned gear.

### 2 · Introduce the economy

- [ ] Implement shared rules, builder gains, combo pacing, defensive exceptions and previews. Keep Nova’s current moves available for this isolated comparison. Define temporary behavior for abilities being converted in phase 3.
- [ ] Test 0–3 pips, exact costs, insufficient funds, caps, refunds, weakness stacking, status blocks, rejected actions, missed hits, multi-target attacks, weapon charge and independent accessory procs. Verify support preserves pips and that preview matches resolution.
- [ ] Compare the same seeds, builds and encounters. Record any opening, timing or difficulty regression before changing Nova’s kit.

### 3 · Evolve Nova and protect recovery

- [ ] Implement Echo passives, Construct, level upgrades, orphan filtering, drawer grouping, narrative copy and save compatibility. Update the legal and tactical drivers to use Orion, items and prevention where they previously requested an active Link heal. Preserve the old policy results as historical controls.
- [ ] Replace obsolete active Scan and immediate party-healing assertions with coverage of the new effects. Keep living-ally targeting, enemy exclusion, no revival, timing, accessible selection and weakness discovery checks.
- [ ] Review `CrewOpeningInteractionTest`, `CrewTalentCombatTest`, `NovaTalentCombatTest`, `ModPassivesCombatTest`, `CombatViewModelTest`, `OpeningCombatRuntimeTest`, migration tests, hub flows, `CombatStatusTimingDeviceTest`, `AbilityRowInstrumentedTest` and `FinalePresentationTest`. Verify both AP paths without changing historical purchases.

### 4 · Verify the campaign and tune from evidence

- [ ] Run legal main and completionist paths through all six worlds, with world-boundary reload parity, all 30 main quests, credits and zero assisted combat actions. Check the Guard drill, Loader, Warden, Beast, Anvil, Anchor, Titan components, Ring attrition and both final phases separately and continuously.
- [ ] Preserve existing encounter assertions, including enemy opportunities against spread weapons, Vale’s Accusation, interruptible windups and Lifeline Focus rescue. Check missed interrupts and repeated area hits. Avoid weakening encounter tests to accommodate a regression.
- [ ] Compare against phases 1 and 2. Tune one cause at a time. Give priority to Orion’s recovery, advanced ability power and weapon cadence. Revisit Agility, Defense or enemy tuning only with separate paired evidence.
- [ ] Report changed files, tests actually run, baseline and candidate measurements by checkpoint and actor, save samples exercised, user-facing changes, remaining regressions and unverified device or beta scenarios.

### Suggested commands from the repo root

The [legal-route runner](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt) hosts the experiment. Confirm task names on the implementation branch. Run focused comparisons first and archive their outputs before broader jobs overwrite them.

```sh
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.crewBuildsAcrossSeedsProduceComparableCombatEvidence' --rerun-tasks
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.compareLateWeaponsAndArmorInWorldsFiveAndSix' --tests '*LegalRouteCampaignRunnerTest.earnedTitanAndSilenceCompareCombatChoicesFromIdenticalSaves'
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest.productionCrewCampaignEarnsItsOpeningSuppliesAndReachesCredits'
./gradlew :app:testDebugUnitTest --tests '*LegalRouteCampaignRunnerTest'
./gradlew :gameRuntime:test :app:testDebugUnitTest :desktopApp:test :app:compileDebugAndroidTestKotlin
```

Compilation alone leaves on-device behavior unverified. Run targeted Android instrumentation in an isolated test environment and check the desktop presentation. Record any infrastructure blockers separately from gameplay failures.

### Decision criteria

| Measure | Build 327 late baseline | Initial playtest target |
|---|---:|---:|
| Basic share | 15.3% | 30–45% |
| Skill share | 84.3% | 50–65% |
| Nova Basic share | 0.4% | 25–40% |
| Gh0st Basic share | 0.2% | 25–40% |
| Main-campaign Nova commands | Up to 13 | 6–8 with late progression |
| Rejected automated commands / timeouts | 0 / 0 | 0 / 0 |

Use the action ranges to investigate behavior. Never force a policy to satisfy a quota. Compare duration, KOs, healing, enemy actions, interruptions and item use on matched seeds, including unspent builds and wounded starts. Test whether players can explain why they chose Attack, recognize an Opening and use a new Echo without extra setup. A simulation cannot establish that the phone controls feel good.

**Completion requires** reliable legal progression, correct resource accounting, preserved saves for the cohorts tested, and visible tactical reasons to use weapons and abilities. Report missing evidence explicitly. This handoff records no completed implementation or passing test run.
