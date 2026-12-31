# Tune World · phase 4r · December 30, 2026

**Recommendation for discussion.** Keep the ending, unlock timing, combat values and earned access. Correct “four relics” in the ability details if approved. The finale has six Echoes and four people. The postgame cast should remind players that the crew carries the harmony after Nova loses her personal Source connection. No game data, production code, story text or player profiles changed in this pass.

## What happens on an earned route

I used the [playable Smoke Bomb comparison](SMOKE_GUARD_LIVE_2026-12-30.md) with one planned Guard when indicated. Each run starts a new game, carries supplies through six worlds and completes 30 main quests. The runner stepped through the final note and epilogue instead of skipping them. It still skips earlier scenes where the existing route does. A separate copy of the completed save enters postgame, so that experiment cannot affect the campaign comparison.

| Against 4q | Credits without assistance | Encounters | Campaign summaries and event files identical byte for byte |
|---|---:|---:|---:|
| Original openings | 16/16 | 432 | 32/32 |
| Varied openings | 16/16 | 432 | 32/32 |

These are paired seeds. The return walk and cast matched across the two panels for every seed. Count those observations once. The original decisions without the planned Guard still have the 4q defeats at the Avatar on seed 79 and the varied finale on seed 29. Neither defeat was retested or resolved here.

| Checkpoint | Observed result |
|---|---|
| MQ26 reunion | The crew receives one Key. Nova has no Tune World combat command. |
| MQ30 Soloist, interlude save and reload, Silence | No Tune World in either fight. The final tuning interaction becomes available after Silence and the aftermath. |
| Incorrect entry | The collision leaves the puzzle open. No quest credit, XP or Art. Retry is available. |
| Correct entry | Beat III, Open Fifth, Shared Breath queues the final note. The reward is still pending. |
| Final note closes | The Key and tuning tasks complete, the game-complete milestone lands, Nova learns Tune World and the party earns 3,000 XP. Seed 17 goes from 34,267 to 37,267. Credits are pending. |
| Credits, diner reload and photo replay | Credits register once. The Art and one Key remain. Replaying the beach gives no additional XP. |
| NG+ starting state only | Back at Nova’s bunk with the Art and Key retained and ending milestones reset. No full NG+ replay here. |

**Protect this distinction.** The player completes the story by finding Nova’s place in the Choir. There is no need to save three Momentum, equip a skill or use a special attack against the final boss. The [debug builder](../../app/src/main/java/com/example/starborn/debug/DebugCampaignFixtureBuilder.kt) pre-grants the Art in World 6. The debug scenario’s instruction to execute a Source Art can mislead a tester. Use the earned route to judge timing. An inventory Key surviving the ending is a continuity question for its description. It does not establish that Nova retains root authority. Preserve the item and saves.

## The four voices and the postgame cast

The [canon handoff](../story/NARRATIVE_CANON_MIGRATION_HANDOFF.md) §§4.6 and 4.12 identifies the six Echoes and the permanent cost. In the puzzle, Orion, Gh0st, Nova and Zeke each have a beat. An early entry covers Gh0st and cuts off Zeke’s answer. In the gap, Nova harmonizes with Orion and Zeke answers. Android screens showed the difference at normal size and with larger text and reduced effects. The shared phrase schedules four pitches of one resonance sample over 880 ms. The emulator ran without audio and the staged puzzle check uses a callback without audio. Recognition by ear remains untested.

After resting at the diner, the route passed through the Center, Spire Arena and Memory Fragments without a fight. At Canopy Root Step an optional Warped Sentinel was present. The other crew members guarded when ready to give Nova time to act. This measures access under deliberate conditions. It cannot tell us how often players would naturally use the reward.

- Starting at zero, three Basic Attacks built the bank. The command reported 3, 2 and 1 more Momentum needed, then enabled at 3. It took one Use tap and no target selection. The bank went to zero and the cooldown showed 5 after the max-spend reduction from 6.
- All 16 paired seeds hit the single resistant Sentinel for 240–325 critical Source damage and applied Stun. It survived each first cast. A separate two-target test with Nova alone damaged and stunned both targets. Crew participation has no living-party requirement. Repeated casts, other resistances and optimal play remain unmeasured. This is insufficient evidence for a balance change.
- On the Android emulator the earned seed-17 save showed eight ability rows on that build. This route lacked Scatter Charge. It cannot certify the maximum with both AP branches. The live tap produced a named **Tune World** banner featuring Nova and a 310-damage hit with Stun. The controller’s last banner in the campaign probes was Attack Interrupted 10 times, Stability Break four times and Tune World twice. That final state alone would undercount visible casts.
- The [ability description](../../app/src/main/assets/skills.json#L1449) on the emulator still says “the crew’s four relics.” The [Android effect](../../app/src/main/java/com/example/starborn/feature/combat/ui/components/CombatFxCanvas.kt#L263) shares Source resonance with other skills. The [audio resolver](../../gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatAbilityAudioResolver.kt#L36) shares the harmonic cue with Construct and System Crash. The banner emphasizes Nova. A player could reasonably wonder how she is still doing this.

## Proposed decision, pending Jason

1. **4s · Tune World clarity.** Correct the skill description to distinguish six Echoes from four crew voices and preserve Nova’s loss. Consider one short reminder of the Choir inside the existing cast if the text alone is insufficient. Preserve interrupt warnings, reduced effects, timing and single-tap use. Leave the finale, party requirements, Key ownership and combat values alone.
2. **4t · Review Nova’s whole kit.** Check the [Option B](../design/COMBAT_ECONOMY_AND_SOURCE_ARTS_OVERHAUL.md) ceiling of eight campaign commands and nine postgame across both AP branches. Check all six grants, active and passive visibility, level jumps and returning-save copies. Decide whether Stasis can stand as delivered. Escalate concrete blockers before phase 5. Keep self-repair suppression on hold.

These are two proposed passes to finish phase 4. Neither is authorized. Human recognition, listening, repeated-cast balance and campaign pressure belong in the broader checks. The directed phone route remains paused at Hank.

## Evidence and reproduction

Two campaign tests passed. Seventeen additional automated checks passed across the app, shared code, runtime and desktop. These included the seven historical Source fixtures, Choir logic, two-target effects, audio mapping and desktop restarts with the final note or credits pending. Five distinct Android emulator checks passed, including two with an isolated copy of the earned save. The first attempts at the combat capture stalled on Compose timing and scrolling. A controlled clock and scrolling to the earned row allowed both checks to finish twice. Regular Playtest app and test packages were rebuilt afterward. No physical phone, human listening, blind session, actual January beta save or full Android campaign was tested.

Run from the repository root with the archived 4q controls available.

```sh
set -e
export LINK_CAMPAIGN=passive SMOKE_GUARD=upgrade TUNE_WORLD_AUDIT=1
export CREW_BALANCE_SEEDS=17,3,29,41,53,67,79,97,101,113,127,139,151,163,179,191
out=$(mktemp -d)
for panel in baseline varied; do
  CAMPAIGN_MISS_AUDIT=$panel ./gradlew :app:testDebugUnitTest --rerun --console=plain \
    --tests '*LegalRouteCampaignRunnerTest.continuousMainLinkComparison'
  cp -R "app/build/reports/tune-world-$panel" "$out/$panel"
done
python3 -B scripts/compare_tune_world.py "$out" playtests/artifacts/smoke-guard-live-327
```

The [runner](../../app/src/test/java/com/example/starborn/domain/playtest/LegalRouteCampaignRunnerTest.kt) writes seed-17 diner and Sentinel copies to `app/build/reports/tune-world-device`. The [Android checks](../../app/src/androidTest/java/com/example/starborn/TuneWorldObservationTest.kt) require the second copy in the isolated test package’s `files/tune-world-device` directory. They skip without it. The combat screen uses the restored party and a fresh instance of the same encounter. Its random rolls are independent of the campaign runner.

Local evidence in `playtests/artifacts/tune-world-327/` includes both panels, ending traces, slots, checks, frames, logs, scripts, source snapshots, SHA256SUMS and comparison.tar.gz. See `frames/details.png`, `frames/ready.png`, `frames/cast.png` and `frames/actions.txt` together.
