# Hold the Stars | Control after a miss

December 30, 2026 · Phase 4m · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Phase 4l baseline](CONTROL_FEEDBACK_2026-12-30.md) · [Phase 4k diagnostics](CONTROL_RELIABILITY_2026-12-30.md)

**Recommendation for Jason.** Test a hit requirement for damaging hard control on both sides, one target at a time, in tests only. The clearest case is Silence Tide. Nova and Zeke could evade the damage and still lose access to their skills. Every affected cast in the main comparison also hit someone else. Checking whether the attack hit anyone would leave every one of these misses unchanged.

This was an observation pass. No combat rule, value, UI, asset or saved profile changed. No hit requirement or self-repair suppression was implemented. The 20% Link passive and Phase 4l protection warning remain in place.

## What changed for the player

On seed 113, Silent Shore cast Silence Tide at all four characters. Nova and Zeke each evaded the attack for zero damage. Orion took 287 and GH0ST took 115. All four received Silence. Nova used an item and a Basic Attack. Zeke used a Basic with two Momentum banked. His Shatter Blow, Overload Fists and Cover were affordable and off cooldown. The controller reported that status blocked his skills.

Across the 16 reference runs there were 15 arrivals at Silent Shore. Seven of those fights contained at least one missed target receiving Silence. Nine of 23 Tide casts had mixed results. Of 78 targets, 11 evaded damage and all 11 received Silence. Five were Nova in the Flux Liner (+4 evasion) and six were Zeke in the Surge Harness (+6). This is the equipment the driver actually wore. No equipment swap was tested, and the differences between characters do not estimate the value of an evasion point.

| What the miss did | Applications | Crew decisions under Silence | Basics | Items | Turn skips |
|---|---:|---:|---:|---:|---:|
| Started fresh Silence | 8 | 14 | 11 | 3 | 0 |
| Refreshed existing Silence | 3 | 5 | 4 | 1 | 0 |

- All 14 decisions in fresh windows had at least one owned, unconditional, unlimited skill that was affordable and off cooldown. Nova had Arc Tether available by cost and cooldown on her decisions, and Zeke had Shatter Blow on his. Five decisions had two or three Momentum. On seed 179 Nova even had both Stasis and Wave affordable during the second blocked decision.
- The three refreshes were all on Zeke on seed 29. An earlier hit had already imposed Silence. Count the five observations separately. Neither five additional blocked choices nor the supplies saved by a different rule can be inferred.
- Silence restricts abilities. No affected character lost an entire turn. There were 129 crew decisions under Silence from all sources in the campaign, including 115 at Silent Shore. Only 14 followed fresh applications on misses. The driver might still choose Basics or items with all skills available.

## Both sides across all six worlds

The Phase 4l comparison reproduced all 16 continuous main-route reports and 425 encounters, including carried HP, supplies, decisions and outcomes. The only excluded field was the report mode label. The earlier observer’s 1,032 ordinary late-route crew control contacts also matched for skill, target, requested and applied controls, damage and element. Credits stayed at 15/16. The unmodified campaign assertion still fails on seed 79 at the Compliance Avatar in Deep Tear. There were no retries.

| Direct damage attempts, counted per target | Crew | Crew misses | Enemies | Enemy misses |
|---|---:|---:|---:|---:|
| Basic Attacks | 2,658 | 191 | 63 | 3 |
| Skills without explicit hard control | 4,146 | 98 | 1,363 | 140 |
| Damaging hard control | 2,058 | 0 | 85 | 11 |
| Total | 8,862 | 289 | 1,511 | 154 |

The six worlds contributed 96, 48, 48, 48, 80 and 105 fights respectively. All observed hard control on misses came from World 6. The crew used Arc Tether, System Crash, Overload Fists and Blast Wave for 2,026 control casts. The ordinary driver never cast Stasis. The enemy made 30 damaging control casts, covering Silence Tide, Command of Silence and Erase the Voice. No missed Basic or other damaging skill applied hard control. The [forced misses in 4k](CONTROL_RELIABILITY_2026-12-30.md) remain relevant for less common skills and builds.

The [processor](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatActionProcessor.kt) only tests skill accuracy in certain circumstances, including Headshot, impaired accuracy and boosted evasion against a mobile target. The crew’s 98 other skill misses were Headshots. The status pass can still visit the original targets after damage misses. Weapon payloads use a separate list of struck targets. No weapon with an on-hit status was equipped in these replays.

**Why keep the proposed change narrow?** The reference logs also contained 24 other status applications to missed targets, including 17 encounter marks, four Erosion, two Meltdown and one Discord. A blanket change to every status would affect encounter scripting and damage over time. A per-target check should use the explicit miss result, preserve the other targets and leave status-only skills, elemental affinity, ordinary resistance, boss protection, Guard Break and scripted exceptions alone.

## Separate opening-seed check

Phase 4l used combat seed 17 in the first nine fights of every run. All nine-fight traces were identical across those 16 starts. To check how much that mattered, I also repeated the same continuous route with each run’s assigned seed from the workshop onward. This yielded 16 distinct opening traces. The seeds and later encounters overlap the main comparison. Do not combine these results as independent trials.

| Observation | Exact baseline | Varied opening |
|---|---:|---:|
| Fights | 425 | 432 |
| Crew control misses / targets | 0 / 2,058 | 0 / 2,117 |
| Enemy control misses / targets | 11 / 85 | 9 / 86 |
| Fresh Silences on misses / blocked decisions | 8 / 14 | 7 / 12 |
| Refreshes on misses / observed decisions | 3 / 5 | 2 / 4 |
| Credits | 15 / 16 | 15 / 16 |
| Failed first attempt | Seed 79 · Compliance Avatar | Seed 29 · Ascended God |

Silence Tide again applied Silence to all nine missed targets. Six casts were mixed. In a seventh, Zeke was the only target and evaded damage, yet Silence refreshed while he held three Momentum. The varied seed 29 spent 15 items at Silent Shore versus 12 in the reference and later arrived at the last fight with Orion at 51 HP. The reference arrived with Orion at 328 HP. The opening rolls and subsequent resources differed. The defeat cannot be attributed to the miss rule. Preserve both failures as checks on future changes.

## Decision before Phase 4n

I recommend a **test-only paired comparison** of the current rule and a per-target hit requirement for damaging Short, Stun, Freeze and Silence. First compare identical earned Silent Shore arrivals, including seeds 29, 113 and 179. Check split hits, full evades, zero damage without a miss, non-damaging control and forced misses on both sides. Then compare both continuous panels for recovery choices, supplies, timeouts, late knockouts and the two failed seeds. Track shifts in random rolls when a status roll is skipped. Keep the playable rules intact until we review the evidence. No next phase is approved.

## Verification and reproduction

The [test observer](../../app/src/test/java/com/example/starborn/domain/playtest/CampaignMissAudit.kt) records command availability before the driver chooses and reads the ordered battle log after each encounter. The [analysis](../../scripts/summarize_control_misses.py) matches damage and status by command and victim, checks every logged miss, excludes reflection and periodic damage, and stops following a status at expiry, replacement, KO or battle end. It checks the committed commands against the blocked decisions. The 322 selected JVM regression checks passed separately. Both campaign tasks report the retained first-attempt defeats above. No phone or personal save was needed.

Run with JDK 21 from the repository root. Keep the two campaign outputs separate. Run the comparison after both expected assertion failures.

```sh
out=playtests/artifacts/control-misses-327
for study in baseline varied
do
  LINK_CAMPAIGN=passive CAMPAIGN_MISS_AUDIT="$study" \
    CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191 \
    ./gradlew :app:testDebugUnitTest --rerun --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison'
  mkdir -p "$out/$study"
  cp app/build/reports/control-misses-"$study"/*.json "$out/$study/"
done
python3 scripts/summarize_control_misses.py "$out" playtests/artifacts/control-feedback-327/panel
```

The local archive at `playtests/artifacts/control-misses-327/comparison.tar.gz` contains the two report sets, per-miss cases, commands, logs, test sources and regression XML.
