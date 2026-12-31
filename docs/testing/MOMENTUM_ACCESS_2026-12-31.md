# Phase 5c · Can Nova earn her first counter?

December 31, 2026 · Tests only · [5b comparison](MOMENTUM_PRICING_2026-12-31.md) · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md)

**The two tutorials work at one. The Iron Warden still loses a choice.** Keep both skills at one as a candidate. Keep 328 unchanged while we decide how to preserve the Warden’s two responses and investigate the separate supply loss.

## What changed in the test

Used the same isolated [SkillEconomy](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/SkillEconomy.kt) variants as 5b on tagged 328. One is the minimum for Arc Tether and Hydraulic Kick. Each still spends the entire bank. No free pip, encounter exception, damage, cooldown, enemy, turn speed, healing or inventory change.

In a copy of the [tutorial tracker](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/viewmodel/helpers/CombatTutorialTracker.kt), route only the unscouted Jed handoff through the existing Attack and explanation steps. In a copy of the [text](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/presentation/CombatTutorialCopy.kt), name the pip earned from Attack or scouting and explain Attack before Kick. At the Warden change only the commands and when we choose them. These are scripted JVM controller runs. We have no evidence yet about unaided discovery, reading speed or taps on a phone.

## First lessons

| Encounter | 5b at one for both | 5c at one for both |
| --- | --- | --- |
| Faulted Loader with Jed, direct | 20/20 stuck at a mandatory, unaffordable Tether | Pin → Nova Attack → Tether. All 20 isolated lessons completed. All 20 geared starts broke Stability on Tether. |
| Faulted Loader with Jed, scouted | 20/20 passed | Pin → Tether. Kept the scouting reward and skipped the extra Attack. All 20 isolated and 20 geared starts broke Stability on Tether. |
| Heavy Lifting shield drill | Passed | The blocked Basic still funded Kick. Protection fell and the lesson completed. |
| Security Post | All 16 varied ordinary openings used Attack. The brief still named Kick without explaining the price. | Attack → Kick removed Guard and shield on 80/80 starts. The brief releases the controls. No forced sequence. |

**Why the Loader looked inconsistent.** We reproduced the [isolated setup](../../app/src/test/java/com/example/starborn/feature/combat/OpeningCombatRuntimeTest.kt) and separately played from a new game with the Mining Pistol and Flux Liner equipped after Jed’s handoff. In the isolated direct lesson Tether left 1–5 Stability on all 20 seeds. The controls opened, the remaining Stability was shown and ordinary attacks triggered the Break lesson. On the actual geared route all 40 guided Loaders survived Tether, broke immediately and showed the success step. Distinguish a delayed Break from an input lock. Avoid promising that one Tether will always break the Loader. No reason here to reduce Stability.

**Route coverage.** Seeds 1–20 × inspect or bypass × guidance on or off. Played through the workshop to the Lockdown Bulwark with Zeke. With guidance off the ordinary script handled the Loader. At the Post all 80 began with zero, earned one and spent it on Kick. Guard and shield were both still present before Kick. Twelve Basics did zero damage. Replays logged those as misses and confirmed the pip. All 80 saved and reloaded at the Post with Kick unlocked and tutorial records matching the setting.

Repeated the same 80 with Attack target cancellation on the direct lesson and Tether menu dismissal and target cancellation on both guided routes. The Loader and Post results matched. Repeated again with Zeke attacking between Nova’s Attack and Kick. All 80 still stripped both effects and reloaded. These repeats use the same seeds. Five existing controller checks also passed, covering the old drill, ending during a lesson, solo Loader, scouting without guidance and the Post brief.

**Teaching.** The direct lesson can connect the action and the lit pip immediately. The scouted lesson should explain why Nova starts ready and how she can earn another pip. Test a line such as “Scouting gave Nova 1 Momentum. Attack builds more.” Keep the Post instruction short and avoid implying that a damaging hit is required. The later Server Airlock explanation remains missable.

## Iron Warden

Reused the exact earned Launch Bay save from 5b. Six seeds (17, 41, 73, 101, 137, 193) with and without intel give 12 fights per cell. The current and Kick-only 5b files matched across 72 fights. Replayed Kick-only as the zero-Tether control. All 36 immediate comparisons matched 5b on every original field.

| First Triple Burst warning, immediate commands | 5b current or Kick only | 5b both at one, original commands | 5c both at one, Nova attacks first |
| --- | --- | --- | --- |
| Shatter Blow → Arc Tether stops the burst | 12/12 | 0/12 | 12/12 |
| Arc Tether → Shatter Blow weakens it and opens the shield | 10 wedges, 2 Stability breaks | 0 wedges | 0 wedges, 12 bursts fired |
| Start the stopping sequence at 90% enemy gauge | 12/12 | 0/12 | 12/12 |

**Why order matters.** Nova’s Attack earns one. Zeke’s Shatter Blow [holds the shield open](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/WardenLockOn.kt) and [readies Nova](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/viewmodel/CombatController.kt) for Tether. That explains the extra Nova turn in 5b. If Nova attacks and then waits to Tether before Zeke acts, her highest sampled gauge during the immediate first warning is only 79.3%. She has the pip and lacks the turn. This result concerns the first warning from this save.

| Simulated wait before each ready portrait | 0 | 0.75 s | 1.5 s | 2 s | 2.5 s | 3 s |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Bursts stopped, zero-Tether control | 12 | 12 | 12 | 12 | 12 | 8 |
| Bursts stopped, both at one with Attack | 12 | 12 | 12 | 12 | 0 | 0 |
| Reverse wedges, control | 10 | 10 | 10 | 10 | 10 | 10 |
| Reverse wedges, both at one with Attack | 0 | 0 | 0 | 0 | 0 | 0 |
| Late stops, either rule per 12 | 12 | 0 | 0 | 0 | 0 | 0 |

The clock advanced in 50 ms steps before selecting each required ready actor. No menu held open. The late plan waited until at least 90% before starting. These samples bracket the available time. They do not establish an exact cutoff.

**Hint mismatch.** The [incoming threat resolver](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/presentation/CombatIntentPresentation.kt) first offered “Guard or break Stability”. After Attack it offered “Shatter Blow → Arc Tether stops it · Reverse weakens it”. The prompt hides the viable setup, then offers an unavailable order. The first warning should point to Nova Attack → Shatter Blow → Arc Tether from zero. Only offer the reverse when Nova can actually lead with Tether.

All 432 fights ended in victory with fallback attacks and healing. In the 12 immediate stopping trials, whole-fight damage taken totaled 1,421 / 2,781 / 2,353 in table order. Reverse trials totaled 959 / 2,238 / 3,166. Later actions and rolls diverge. Winning and stopping the first burst answer different questions. Preserve the separate 5b continuous Warden cost of 9 / 19 / 33 items for current / Kick only / both.

## Recommendation for discussion

Keep the two minimums together for one focused Warden test. Try giving Nova room for a normal Attack before the first warning and test both orders with realistic input delays, including a player who already spent the pip. Compare against this timing table and the zero-Tether control. Preserve the existing fallback and avoid a free resource grant. If the extra time makes the fight trivial or still loses the reverse, retain Kick-only as the simpler fallback.

Before pricing approval, compare the natural and matched seed 29 arrivals through Silent Shore, Vale and Silence. The losing 5b routes spent all 14 remaining supplies at Silent Shore. This pass did not rerun the continuous campaigns or resolve the earlier stress timeouts. The directed review can resume from the saved Hank checkpoint on unchanged 328 separately. Agree on the next work first.

## Verification

Local evidence is under `playtests/artifacts/momentum-5c-328/`. The [campaign runner](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt) and JUnit fixtures were copied into that directory. Test classes precede the existing debug unit test classpath. Each run has a separate output directory. The Launch Bay SHA-256 is `629d22b4d850258257e8420afa5f098337ed5276b6670187a65aa87194348344`.

For a rerun preserve the original logs. Use the 5b classpath and frozen save with JDK 21 in a fresh workspace. Run local `compile.py`, then `check-loader.sh loader`, `check-early.sh earned`, `check-partner.sh`, `warden.py` and `check-timing.sh`. The archived four-delay Warden trial under `warden/` matched all 144 corresponding rows in the final six-delay trial. Audit the saved results from the repository root with the [comparison script](../../scripts/compare_momentum_access.py).

```sh
python3 -B scripts/compare_momentum_access.py playtests/artifacts/momentum-5c-328 playtests/artifacts/pricing-328
```
