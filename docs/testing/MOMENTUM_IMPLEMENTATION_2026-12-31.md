# Phase 5f · Nova’s first Momentum spend

December 31, 2026 · [Roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md) · [5e supply baseline](SEED_29_SUPPLY_2026-12-31.md) · [5d Warden](WARDEN_WINDOW_2026-12-31.md) · [5c lessons](MOMENTUM_ACCESS_2026-12-31.md)

**Keep the package together for phone review.** The local implementation reproduced 5e. The two biggest uncertainties are whether a new player understands the first spend and whether there is enough time to act on the Warden’s warning. No phone session, release, testing invitation or phase 5g work took place.

## What changed

- [Arc Tether and Hydraulic Kick](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/SkillEconomy.kt) require at least one Momentum and spend the whole bank. Attack remains available at zero. A rejected cast preserves the turn. The existing power, cooldown and critical tiers apply.
- [The Loader lesson](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/presentation/CombatTutorialCopy.kt) checks Nova’s bank after Jed’s Pin. At zero she builds with Attack, then spends on Tether. Scouting explains the starting pip and goes straight to Tether. Heavy Lifting explains why a blocked hit pays. The Security Post brief suggests Attack then Kick and releases control.
- [The first Launch Bay Riot Shield with Zeke](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/viewmodel/CombatController.kt) lets the Warden refill normally. Once Nova acts, the gauge rises to 88% if lower. Waiting still lets the Warden act. Later shields keep their previous timing. No turn, hit or pip was granted for the boss.
- [Warnings](../../gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/presentation/CombatIntentPresentation.kt) use readiness, costs and remaining time. Inspect repeats the current advice. Desktop leaves Zeke available during the setup. The 65% cutoff for offering both orders is a display rule. It never blocks a legal command.
- The sheet includes AP purchases and minimums. Target selection shows the actual spend alongside existing protection warnings. Compact Android rows put target scope before element, allow a second line and name Brittle and Stun. The later Momentum card keeps the tier explanation.
- No change to enemy stats, supplies, healing, other ability prices, Cryo Vent’s Opening, progression grants, save schema or the submitted 328. The changes are local over the private-beta tag.

## Ordinary campaign comparison

Both starts used the [production campaign runner](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt), 16 seeds each, 27 encounters per run. All **96 summary, event and command files** matched 5e byte for byte. The original panel repeats the opening seed for nine encounters. Its zero Warden spend represents one repeated start.

| Start | Credits | Nova Basics / commands | Tether / Kick | Warden items | Total combat items | Fights with a KO | Entered Silence empty |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Varied, 5e and 5f | 16/16 | 1,619 / 3,541 | 287 / 347 | 26 | 529 | 9 | 2 |
| Original, 5e and 5f | 16/16 | 1,565 / 3,446 | 276 / 353 | 0 | 509 | 7 | 0 |

All 1,263 Tether and Kick casts began with at least one and spent the recorded bank. On the varied start Nova’s Basic share rose from [9.9% on ordinary 328](MOMENTUM_PRICING_2026-12-31.md) to 45.7%. This measures scripted choices. It cannot establish enjoyment or comprehension.

**The margin is uneven.** Varied 328 spent 555 items overall, nine at the Warden and had five fights with a KO. The new crew spends fewer overall but more at the Warden. Varied 29 and 79 still arrived at Silence empty and won with Orion and Gh0st down respectively. Retain the Titan KO on 151. Keep the 5b defeats, separate timeout cases and 5e tonic and bridge-rest alternatives visible. The ordinary comparison does not replace deliberate Opening, completionist or stress coverage.

## Lessons, warnings and saves

- All 40 isolated Loader records matched 5c. The unscouted fixture still needs a follow-up for its last 1–5 Stability. The scouted fixture breaks on Tether. In two 80-route runs from new games, every guided Loader record, Security Post record and reload matched 5c. These cover both paths, guidance on and off, cancellations, reselection and Zeke intervening. The blocked-hit drill also passed.
- All 1,080 Warden rows matched 5d on the same earned save, including hints. There were 216 each for earning first, waiting, Guard and a partner Basic, plus 72 each for Kick, Cryo alone and Cryo followed by Shatter. At each delay through two seconds, Zeke first stopped 12/12 bursts. Nova first yielded seven wedges with a follow-up hit and five Stability Breaks. At 2.5 seconds the stop worked 8/12 and the reverse failed 12/12. The separate live approach test now checks the intel-assisted Break explicitly.
- The [desktop save and drawer check](../../desktopApp/src/test/kotlin/com/example/starborn/desktop/NovaKitDesktopTest.kt) passed on 17 historical and Hank copies, 16 earned checkpoints, eight purchase variants and one legacy case. All 42 were stable on repeat load. The postgame sheet showed all nine active commands and five passives. Both AP skills and the two starters showed one as the minimum. The original profiles and installed apps were untouched. A real returning-player upgrade remains a separate check.
- Updated zero-bank fixtures to fund both sides of talent, damage and weapon comparisons. Retained their effect assertions. The new zero-bank rejection test checks the same combat state and the positive cases check full spend at one, two and three.

## Verification and next decision

Local evidence is in `playtests/artifacts/momentum-5f-328/`. The Android debug APK assembled. All 93 focused Android host tests and nine desktop tests passed. A separate regression run passed 181 checks including 70 save, session and menu checks. These suites overlap. Both campaign panels matched again on a second run. The JDK 21 runs used the compiled game. The comparison drivers added observation and inputs only. No 5b price classes, 5c lesson replacements or 5d timing overlays were loaded. The desktop suite was rerun after an overlapping rebuild replaced its runtime JAR.

For the two ordinary panels run `LegalRouteCampaignRunnerTest.continuousMainLinkComparison` with `LINK_CAMPAIGN=passive`, `SMOKE_GUARD=upgrade`, `ALLY_OPENING=ordinary`, `CREW_BALANCE_SEEDS=3,17,29,41,53,67,79,97,101,113,127,139,151,163,179,191` and each of `CAMPAIGN_MISS_AUDIT=baseline` and `varied`. Compare each corresponding `ally-opening-ordinary-*` directory against 5e’s `panel-fast-ordinary-*`. Keep the original archives separate.

**Discuss 5g first.** Prioritize unaided use on the two Loader routes, the first voluntary spend, both shield lessons, targeting with large text and one hand, then both Warden orders and the visible gauge jump. Use a separate package and copies. Keep the directed Hank checkpoint, blind starts and any release change separate.
