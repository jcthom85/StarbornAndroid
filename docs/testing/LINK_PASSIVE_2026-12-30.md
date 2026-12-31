# Hold the Stars | Playable Link

December 30, 2026 · Phase 4i · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [Continuous comparison](LINK_CAMPAIGN_2026-12-30.md) · [Focused prototype](LINK_PROTOTYPE_2026-12-29.md)

**Recommendation for Jason.** Keep Link at 20% for now. The playable version reproduced the approved prototype. The biggest cost is losing Nova’s party heal. Raising the percentage would help only when an enemy hits a protected partner in time. Of 1,712 eligible follow-ups across the matched completions, only 226 did so. I would check whether players recognize that moment and track supplies before changing the numbers. Discuss Stasis separately. No subsequent phase has started.

## What changed

Jason approved Link alone. The Bridge still grants `nova_link` at Orion’s World 2 Anchor Drill after the Beast. Ownership comes from the earned skill, independent of the Bridge item, level and AP. The passive appears in character details. Nova no longer has a Link command, party heal, Regen or associated Momentum spend. The [processor](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatActionProcessor.kt) rejects stale casts. No save format or progression version change. The original 15 Stability proposal remains in the [handoff](../design/COMBAT_ECONOMY_AND_SOURCE_ARTS_OVERHAUL.md) for history. Only 29 of 2,053 eligible actions had room for it in the [earlier comparison](LINK_RECOVERY_2026-12-29.md).

- A living teammate who consumes Nova’s Opening in a Crew Combo protects both partners if Nova is alive and combat continues. Read the source before the hit so a replacement Opening still works. Grant once per action, even across multiple enemies. Basic and skill follow-ups retain their prior Momentum rules.
- Each partner independently takes 20% less remaining HP damage from the next positive direct enemy hit, rounded to the nearest point after existing defenses. The [engine](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatEngine.kt) preserves Stability damage and checks KO after the reduction. A miss, zero damage, reflection or status tick does not consume protection. The window ends on use, that person’s next action, forced skip, KO or encounter end. Refreshes do not stack.
- The existing combo banner names Link. Portrait markers identify protected partners. The hit shows how much damage Link prevented. The existing Bridge sound and haptic cue fire on actual mitigation once per attack. No extra tap or meter. Construct, Orion, all other skills, combat economy, enemy values, shops, equipment and rewards stay fixed.

## Main campaign

Both passive runs reproduced all 16 first-attempt traces byte for byte. The [comparison script](../../scripts/compare_passive_link.py) checked the recorded gameplay against Phase 4h, including progression, equipment, commands, damage reductions, HP, inventory, credits, rest stops, quest results and simulated time. All 425 encounters matched. Compare the 16 first attempts first, then the 15 pairs that reached credits on both builds. The retry is excluded from both groups.

| Measure | Active Link | Passive Link |
|---|---:|---:|
| First attempts reaching credits | 16/16 | 15/16 |
| Combat items from unlock through Deep Tear, all 16 pairs | 254 | 275 |
| Median healing stock entering Deep Tear, all 16 pairs | 13.5 | 11.5 |
| Combat items from unlock through credits, 15 pairs | 405 | 440 |
| Orion recovery actions, 15 pairs | 111 | 150 |
| Disruption Pulse casts, 15 pairs | 192 | 185 |
| Encounters with a crew KO, 15 pairs | 8 | 4 |
| Median healing stock at credits, 15 pairs | 10 | 7 |
| Mean simulated combat time from unlock, 15 pairs | 13m 51s | 13m 46s |

**Where Link mattered.** In 270 encounters after unlock across matched completions, 144 saw a reduction. The same hits as 4h preserved 6,710 HP after accounting for overkill. Four would have knocked someone out at that moment. The prototype attributed 190 follow-ups to one protected hit, 36 to two and 1,486 to none. That attribution credits the first pending grant on overlaps. The production comparison checks target, log position and damage before and after each reduction. It does not assume that every marker saves HP or that those four hits explain the net KO difference.

**Where recovery tightened.** Seven paired runs spent more items, six fewer and two the same. Silence accounted for 16 of the 35 extra items and 15 of the 39 extra Orion recovery actions. The route bought the same supplies on completed runs, used 13 rest stops and never cast Construct. Its outcomes describe one automated strategy. They cannot estimate player win rates or show how much a player will buy.

**Seed 79 remains a failed first attempt.** The crew spent seven rations at Titan Walker versus four with active Link. Passive Link reached Deep Tear with three Medkit+ and no rations, spent all three and lost to the Compliance Avatar. A separate reload with the same earned state used seed 17 for the Avatar alone, won with one kit, resumed 79 and reached credits with no healing items. All 28 encounters in that separate trace matched 4h. The first-attempt assertion remains red.

## Focused comparison

Live approaches now carry different stock into all four earned arrivals and different Orion HP into main Silence. I retained those traces separately and froze only the original HP and inventory at each arrival from the 4g reports. The comparison checks starting crew HP, inventory, enemies, purchases, unspent AP, gear, mods, Nova level and Rend ownership. All 1,344 fights across four policies, including 882 protected hits, matched 4g. The comparator accounts for Link leaving the active skill lists and the interceptor’s private hit metadata. No rejected commands.

The following uses the first affordable damaging warning for Construct, at most once. The 320 primary starts include the 64 earned arrivals plus controlled and wounded starts. The Zeke 530 HP repeat stays separate.

| Measure | Active Link | Passive, same arrivals | Passive, live arrivals |
|---|---:|---:|---:|
| Victories on earned arrivals | 64/64 | 64/64 | 64/64 |
| Earned fights with a KO | 0 | 0 | 0 |
| Medkit+ used on earned arrivals | 14 | 33 | 30 |
| Orion recovery actions on earned arrivals | 33 | 73 | 63 |
| Primary victories | 311/320 | 304/320 | 304/320 |
| Primary fights with a KO | 44 | 63 | 63 |
| Primary combat items | 514 | 856 | 853 |
| Primary Orion recovery actions | 445 | 722 | 712 |

**Limits.** Three isolated Silence fights again crossed 300 seconds. These were protection 41 with save-cast, protection 113 with save and unspent 79 with normal play. They remain failures of the bounded test outside the first-warning comparison. The worse results on stressed starts are a reason to preserve supply checks during the campaign replay. Faster simulated completions among surviving pairs cannot establish a general difficulty improvement.

## Verification and reproduction

- **Android.** 309 selected JVM checks passed. The separate retry run passed 66 checks with overlap. All 15 instrumented tests passed on the read-only Starborn Encounter Lab emulator in `com.junewiregames.holdthestars.link327`. I rebuilt the regular Playtest APKs without installing them. The regular profiles, Hank save and Pixel were untouched.
- **Shared runtime and desktop.** All 51 shared checks and 33 targeted desktop checks passed, including combat, World 2 formation at two widths and text scales, the Anchor Drill and Nova progression. I stopped an initial unfiltered desktop run after a missing controller class during a concurrent rebuild. The affected targeting test passed on the targeted rerun. The complete desktop suite was not run to completion.
- **Phone presentation.** In a staged World 2 encounter, Orion answered Nova’s Opening. Both portraits showed LINK and the banner named the combo. A 50-point hit left Nova at 49/178 from 89/178, the banner reported ten prevented and Orion stayed protected. The staged test exercises the real processor and controller with a forced hit. Screenshots in the archive are `frames/link-pair.png` and `frames/link-impact.png`. This verifies the display at normal text scale. The emulator ran without audio. Timing, sound, vibration and whether an unaided player understands the cue still need human assessment.
- **Saves.** Tested the story grant, old quest migration, both progression versions with and without earned passives, repeated restores, AP and purchase preservation, stale commands and campaign ending reloads. No original January 1 binary was loaded. The later compatibility pass still needs genuine returning profiles, pending and installed Bridge cases, all save slots, retries and NG+.

Local evidence is in `playtests/artifacts/link-passive-327/comparison.tar.gz`. Keep the Phase 4g and 4h archives alongside it. They preserve the old active and test-only drivers. Current comparison runs use the production processor throughout. Do not apply the prototype wrapper again.

From the repository root with JDK 21 and the preserved Build 327 reports available, run the blocks separately. The first-attempt and bounded checks intentionally retain the original assertions, so each reports the failures above. Copy the reports before changing build or running a different comparison.

```sh
out="$PWD/playtests/artifacts/link-passive-327"
reports="$PWD/app/build/reports/crew-balance-experiments"
mkdir -p "$out/panel"
LINK_CAMPAIGN=passive CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191 \
  ./gradlew :app:testDebugUnitTest --rerun --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison'
cp app/build/reports/link-campaign/passive-*.json "$out/panel/"
LINK_CAMPAIGN=passive CREW_BALANCE_SEEDS=79 LINK_CAMPAIGN_AVATAR_RETRY=17 \
  ./gradlew :app:testDebugUnitTest --rerun --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison'
cp app/build/reports/link-campaign/passive-79-retry-17.json "$out/"
```

```sh
export CREW_BALANCE_DOCK_FIXTURE="$reports/pre-b-327-v2/after-dock.json"
export CREW_BALANCE_REPORT=link-passive-327 CREW_BALANCE_LINK_PROTECTION=1
unset LINK_ARRIVALS
./gradlew :app:testDebugUnitTest --rerun --tests '*LegalRouteCampaignRunnerTest.comparePassiveLinkFromEarnedStarts'
cp "$reports/link-passive-327/passive.jsonl" "$out/natural.jsonl"
python3 scripts/compare_passive_link.py --freeze-arrivals
LINK_ARRIVALS="$out/arrivals" ./gradlew :app:testDebugUnitTest --rerun \
  --tests '*LegalRouteCampaignRunnerTest.comparePassiveLinkFromEarnedStarts'
python3 scripts/compare_passive_link.py
```
