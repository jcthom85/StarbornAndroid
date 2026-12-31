# Hold the Stars · Workshop to Hank · December 29, 2026

**Result.** Both cutter routes passed through finding Hank in Search Bay. Stopped before showing the badge. One reproducible save guidance error was corrected and retested. No creative changes. This was a directed Pixel check by Codex, with no blind players.

## Setup and evidence

- [World 1 phone checklist](../playtest/WORLD1_ACCEPTANCE_CHECKLIST.md), workshop, navigation and partial persistence coverage. Pixel 8a, Android 17 (API 37), 1080 × 2400 at 420 dpi, font scale 1.0. Same device and settings as the [opening pass](WORLD1_OPENING_2026-12-29.md). Demo Lock, tutorials, shake, flashes, rumble and vignette on. Auto-advance, auto-brace, large buttons, high contrast and one-handed targeting off. Text 1×, audio 100%, environment FX full. No fixed seed, grants or skips.
- 1.3.243-playtest (327), `0b439219` with the prior demo handoff, route checks and Loader label changes. Temporary package `com.junewiregames.holdthestars.opening327`. Local and installed SHA-256 matched for each APK. Source diffs cover app, shared and gameRuntime.
- Local ignored evidence in `playtests/artifacts/workshop-327/`. Both corrected runs loaded Slot 1 from a byte copy of the opening pass’s scouted victory autosave after splitting breakfast. SHA-256 `fa4e109bc7e65b118a036c5f526559c0d87194ce278682d48b72857f83ba81be`. Yard start at level 1, 35 XP, 113/140 HP, 0 credits, 0 AP, Mining Pistol, Flux Liner, Arc Tether, Cryo-Inductor, three scrap and one ration.

| Snapshot | App APK SHA-256 | Source diff SHA-256 |
|---|---|---|
| Reproduction | `f93a9d13844f5547de44e9d9d98ee35876fbee47970cd686832dcc2227bde041` | `e98b68e16a2383405e29a7c2b6f5f4baa509dc0b927c8fe02058e8b55049612e` |
| Both retests | `a4231edcbe4166c9e686d2caffff2e9f1a1df5a8e4b56a5ced656b8a90e571b1` | `1116906ab07b47541331c42a43967c80776b8ecbb4b97398a26bb0f9a5e56e5f` |

## Reproduction and recovery

Load the earned yard autosave, go north through the open shutter and check Quest before and after repair. The victory event and milestone had persisted ahead of the queued task credit. The later live state had the credit. On reload, guidance still sent Nova to clear the defeated Loader, even after the bench repair. See `bench-quest`, `bench-quest-details`, `stale-after` and `old-quest2`. This was a game save defect with misleading progression guidance. A hard lock was not established.

The load migration restores the two tasks the victory event awards in either order when MQ01 is active and the victory event is recorded. It leaves rewards and the separate scouting milestone alone. The regression failed before the change and passed afterward, including repeated migration and pre-victory controls. Both phone retests now direct Nova to repair, then test under load. The broader ordering of queued updates and autosaves is unchanged. Check other boundaries independently.

All 63 focused host checks passed, including 14 opening migration, 27 session persistence, 16 adjacent Android module checks and six desktop exploration checks. See `red.xml` and `retest/`. No new Android instrumentation run in this pass.

## What happened on the corrected build

| Step | Expected and observed | Local screenshots or saves |
|---|---|---|
| Bench | The wrench taps and Nova cutting power establish familiarity. Four opening beats lead into a preselected recipe. Repair and Done converted the coil with one scrap, credited the strap automatically and unlocked Cryo Vent. Both runs chose “Power off. Then pull the lead.” The exchange makes lost pay and injury concrete. | `s-bench`, `d-bench`, `s-tasks`, `d-repaired`. Original recipe captures in `repair-ui` and `repair-result`. |
| Governor | The display links the 88% limit to a 12% shortfall. Both routes ultimately disable the safety stop. The sweep adds three lines and returns to the choice without repeating the sweep. Stepping back and reopening worked. The lever drag succeeded first try. | `s-governor`, `s-sweep`, `s-lever`, `s-again`, `s-step-back`, `s-pull` |
| Direct bypass | “You’ve done this before.” / “Every shift.” conveys how routine the danger has become. Verified the under-load autosave, force-stopped and used Continue. The lever returned and the Cut bench power button worked. | `d-governor`, `d-bypass`, `d-under-auto.pb`, `d-restored`, `d-cut` |
| Consequence and handoff | The glow and buried seal lead to Nova asking what is under the shop. Jed redirects to Hank and mentions Zeke before promising an answer tonight. Five dialogue beats finish before three separate cards, then completion and guidance. | `s-silence`, `s-echo`, `d-underground`, `s-directions`, `s-promise`, `d-credit`, `d-rations`, `d-medkit`, `s-full-history` |
| Finding Hank | Sweep went south, west, then north without consulting the Journal en route. Jed omits north, the only forward exit at the queue. Direct detoured west to Parts Loft without collecting anything. Guidance correctly changed to east, south, west and north. At the queue the crossed-out direction appears to include finding Hank a step early. The active north prompt is correct. | `s-queue`, `s-hank`, `d-loft`, `d-back`, `d-yard-guide`, `d-queue`, `d-hank` |

Both ended with 13/13 opening tasks, Shift Clearance tracked and `approach_admin_gate` credited. Each gained 50 XP, 2 AP, 80 credits, two rations and one medkit. Totals were 85 XP, 2 AP, 80 credits, three rations, one medkit, two scrap, functional coil and Cryo Vent with unchanged HP and equipment. A cold reload of the direct Search Bay quicksave preserved quests and inventory with no duplicate rewards (`d-hank-again`, `d-reloaded.txt`).

Use a copy of `earned/game_session_quicksave.pb` for the next agreed pass. SHA-256 `b00d2bfc9e8a75b5bed6134d023711665aabc26893f824c70efd2cad0c315ffc`. The sweep copy is `s-quicksave.pb`. The temporary package was removed after backup. Main and regular Playtest profiles were left alone.

**Interpretation.** Keep both routes and the last exchange intact pending discussion. Watch whether players expect the sweep to fix the shortfall, notice the fault after returning to the familiar lit workshop, and remember Hank or head east for Zeke. The promise has room before the cards. If the directions split attention repeatedly, test moving only the Zeke reminder first.

The yard-to-Hank captures span about 3m52s and 3m55s respectively, including capture pauses and a restart on direct. These are wall times, unsuitable for pacing comparisons. Badge rejection, later combat, uninterrupted launch, human listening, accessibility variants, blind recall and full acceptance remain open. See the [living roadmap](../design/HOLD_THE_STARS_DEMO_AND_CAMPAIGN_PLAN.md).
