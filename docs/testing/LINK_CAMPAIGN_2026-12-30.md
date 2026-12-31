# Hold the Stars | Continuous main campaign with Link

December 30, 2026 · Phase 4h · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [20% prototype](LINK_PROTOTYPE_2026-12-29.md) · [Option B](../design/COMBAT_ECONOMY_AND_SOURCE_ARTS_OVERHAUL.md)

**Decision for Jason.** I recommend taking the 20% passive into the next playable build, subject to agreement. The main route can usually absorb the extra recovery cost with the same purchases. One prototype run lost at Deep Tear, and some runs on both sides ran out of healing items. Keep that risk visible in the campaign replay. Leave the percentage, Orion, Construct, enemies and shops alone while judging the experience on a phone. The game still has active Link.

## What carrying inventory changed

The previous comparison reset inventory to the original arrival at each encounter. Here each campaign starts at New Game. A single crew carries its HP, earned drops, purchases, credits, equipment and AP choices through the normal story, rest stops and save/reloads. Every completed run passed all 30 main quests, both final fights, tuning, credits and an ending save/reload. The route has 26 wins and one planned retreat from a Stalker Vine. No assisted actions or synthetic victories.

| First-attempt comparison | Active Link | 20% prototype |
|---|---:|---:|
| Campaigns reaching credits | 16/16 | 15/16 |
| Planned shop visits for supplies on completed routes | 2 | 2 |
| Extra purchases or rest detours | 0 | 0 |
| Median healing items entering Deep Tear, all 16 | 13.5 | 11.5 |
| Fewest healing items entering Deep Tear | 5 | 3 |
| Median healing items left at credits, 15 matched completions | 10 | 7 |
| Matched completions ending with none | 3/15 | 2/15 |

**The baseline route is well provisioned.** The driver uses 13 rest stops and buys six Medkit+ and one Orbital Glimmer Tonic before docking, then ten Medkit+ and two tonics after the Avatar. That costs 3,733 credits in total. The second purchase comes too late to rescue a loss at Deep Tear. Completed runs retained 4,392–4,572 credits across both versions. Sales vary with earned drops. The test checks affordability under the planned route. It does not establish how much a player would buy unaided.

Healing stock counts units of Ration Pack, Medkit, Medkit+ and Orbital Glimmer Tonic. Rations heal the party. Those units are not interchangeable. Combat use below excludes tonics used from exploration. On seed 29 both versions entered the final four encounters without a healing consumable and still won. Active Link also used a planned tonic in combat earlier on that seed.

## The one failed campaign

**Seed 79, World 5, Compliance Avatar.** Both crews entered Titan Walker with eight rations and no ordinary Medkits. Active Link used four rations and one Link cast there. The prototype used seven rations. After docking and fighting through the station, active Link entered Deep Tear with three rations and two Medkit+. The prototype arrived with three Medkit+ and no rations. GH0ST had 250 HP against 368 with active Link.

The active crew used its remaining five items, cast Link once and won with Nova and GH0ST down. The prototype used all three kits and lost the entire crew. The first-attempt prototype assertion remains failed. The histories differ in both HP and inventory, so this cannot isolate a single cause.

**Separate retry.** Replaying the route reproduced all 20 encounters through the loss. Reloading the earned pre-Avatar save restored exactly the same HP, inventory, crew and credits. For that fight alone I used the original route seed 17, then resumed 79. The crew won with one kit and no KO, made the scheduled second purchase, used seven Medkit+ in Silence and reached credits with zero healing items. This demonstrates a possible recovery under different combat rolls. It does not turn 15/16 into a clean sweep or establish how often a retry will work.

## Costs from the Link unlock

To keep the loss in view, the first table includes every pair from the first eligible encounter through the Avatar, including that failed attempt. The second compares the 15 pairs that completed both routes without a retry. Each completed route contains 18 encounters after the unlock.

| All 16 pairs through Deep Tear, 176 encounters per side | Active | Prototype |
|---|---:|---:|
| Combat items | 254 | 275 |
| Rations / Medkit / Medkit+ | 106 / 75 / 73 | 128 / 72 / 75 |
| Fights with any KO | 5 | 3 |
| Crew knockouts | 6 | 6 |
| Orion recovery actions | 78 | 90 |
| Disruption Pulse casts | 63 | 58 |

| 15 matched completions, 270 encounters per side | Active | Prototype |
|---|---:|---:|
| Combat items | 405 | 440 |
| Mean items per run | 27.0 | 29.3 |
| Rations / Medkit / Medkit+ / tonic | 137 / 70 / 197 / 1 | 157 / 68 / 215 / 0 |
| Fights with any KO | 8 | 4 |
| Crew knockouts | 10 | 5 |
| Orion recovery actions / turns | 111 / 1,382 | 150 / 1,375 |
| Disruption Pulse casts | 192 | 185 |
| Mean simulated combat time per run | 13m 51s | 13m 46s |

Orion recovery counts Field Patch, Field Treatment and Nano Repair. His recovery share rose from 8.0% to 10.9%. The prototype spent more items on seven paired runs, fewer on six and the same on two. The median paired change was zero, with a range of ten fewer to 15 more. The average hides that spread. Lower KO counts among successful runs are encouraging, but exclude the failed campaign.

**Where pressure appeared.** Across all 16 pairs, the Administrator went from 42 to 51 items, Welder Bot from 37 to 47, and Titan Walker from 73 to 83. The Avatar itself went from 46 to 39, including the loss. Lower use there can reflect a smaller supply on arrival. Across the 15 completed pairs, Silence alone went from 61 to 77 items, including 30 to 45 Medkit+. Orion used 15 versus 30 recovery actions there and Pulse stayed close at 39 versus 38.

**What the Bridge did.** Across those 15 completed pairs, active Link was cast 41 times. Protection reduced 262 direct hits in 144 of 270 encounters, preserving 6,710 HP at the moment of impact after capping overkill. Four otherwise lethal hits left someone alive at that instant. These are distinct benefits. Later targeting and item decisions can change the outcome.

## Original route and limits

The active seed 17 route reproduced all 27 archived progression rows. Both versions reached credits. The prototype first reduced damage during Heavy Mech. At the Administrator it used two rations and a Medkit against one ration. It entered Silence with five Medkit+ on both sides, alongside different stocks of rations and ordinary kits. It finished with five rations and three Medkit+ against ten rations, one Medkit and four Medkit+ for active Link. After unlock, Orion’s recovery actions rose from five to eleven and both used Pulse 12 times. GH0ST went down in Endless War Echo on active Link only.

The [campaign driver](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt) retains the historical route’s choices on both sides. It considers consumables below 65% HP, favors party healing when multiple allies are injured and prioritizes Pulse in late fights. It never chose Construct. The [isolated experiment](LINK_PROTOTYPE_2026-12-29.md) used a 40% item threshold and tested deliberate Construct timing. Its 64 earned fights came from two routes and only two encounters. Preserve those observations separately, including the three historical five-minute timeouts. No claim about phone readability, human tactics, alternate builds, unplanned shopping or save migration follows from this run.

## Verification and reproduction

The [ledger](../../app/src/test/java/com/example/starborn/domain/playtest/LinkCampaignTrace.kt) observes the existing controller. It activates the [same test wrapper](../../app/src/test/java/com/example/starborn/domain/playtest/LinkProtectionPrototype.kt) only after earned ownership. The active command stays in production and the test driver declines it on the prototype side. The rule remains 20% less HP damage from each partner’s next direct enemy hit before their own next turn, with no stacking. No other gameplay values changed.

The nine encounters before ownership use the archived seed and match within each pair. The 16 previously used seeds vary combat from the first eligible encounter onward, with the same seed for each encounter on that route. They test one scripted path, not 16 human play styles. The [audit](../../scripts/summarize_link_campaign.py) checks matching gear and choices, earned unlock timing, purchases, item deductions, hit arithmetic, end conditions and the retry. All 32 first-attempt trace files reproduced byte for byte on a second run. The active panel passed. The prototype panel reported only the seed 79 defeat both times. The separate retry and regression suite passed 62/62 checks.

```sh
export CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191
for mode in active prototype; do
  LINK_CAMPAIGN="$mode" ./gradlew :app:testDebugUnitTest --rerun \
    --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison'
done
LINK_CAMPAIGN=prototype CREW_BALANCE_SEEDS=79 LINK_CAMPAIGN_AVATAR_RETRY=17 \
  ./gradlew :app:testDebugUnitTest --rerun --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison' \
  --tests '*LinkProtectionPrototypeTest' --tests '*SkillEconomyTest' --tests '*CrewOpeningInteractionTest' \
  --tests '*CrewTalentCombatTest' --tests '*OpeningCombatRuntimeTest'
runs=app/build/reports/link-campaign
python3 scripts/summarize_link_campaign.py "$runs" playtests/artifacts/link-prototype-327/earned-progression.json \
  results.csv --retry "$runs/prototype-79-retry-17.json"
```

The local archive at `playtests/artifacts/link-campaign-327/comparison.tar.gz` includes the paired traces, retry, scripts, hashes, logs, per-seed CSV and source snapshots.

**Pending agreement.** Convert Link alone at the tested value, preserve Bridge ownership, make successful mitigation legible, and verify returning saves and the passive’s cue on device. Keep the existing economy and all other kits fixed. Revisit the Titan-to-Avatar supply margin and Silence in the planned campaign playthrough. No implementation or tuning is authorized by these findings.
