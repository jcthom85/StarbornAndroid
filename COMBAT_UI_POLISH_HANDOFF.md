# Combat UI + Victory & Defeat Polish — CODEX Implementation Handoff

> **Do NOT commit this handoff file.** Delete or leave untracked when committing.

## Context & Approved Visual Reference
- **Repo:** `/Users/jason/Developer/StarbornAndroid` (`main` @ `18d4f3d4`, Release `1.3.179`, clean working tree)
- **Approved interactive HTML mockup:**
  `/Users/jason/.gemini/antigravity/brain/6a082145-4e11-474e-b48f-372489d00592/combat_ui_redesign_mockup.html`
  - **Command Dock approved layout:** **`★ Hybrid (Hero 2 + Bust/HP)`** (default tab `opt-E` in the mockup).
  - **Victory · Spoils:** tab `v-spoils` (using existing cropped `OutcomePartyPortraits` framing inside the new midnight-indigo + sunset-gold sheet + real item icons).
  - **Victory · Level Up!:** tab `v-levelup` (signature-tinted per-character cards with frameless transparent busts, `Lv X → Lv Y` badge, golden new-ability chips).
  - **Defeat:** tab `v-defeat` (crimson-indigo glass sheet, existing `OutcomePartyPortraits(victory = false)`, left-accented Tactical Note, CTA button labeled **`Regroup`**).
- **Important non-regression:** Do **NOT** touch or remove enemy stability/stagger bars in `RosterViews.kt` (`EnemyStatusLabel`). Enemy HUDs stay intact.

---

## Design Language (Match Recently Shipped Field Menu / Main Menu / Exploration UI)
- **Shared surfaces & palette:**
  - Midnight-indigo glass card: vertical gradient `#0D1829` → `#070E18` (Victory / Command Dock), `#1B1116` → `#0E090C` (Defeat).
  - Accents: Starlight Cream `#FDF3D7`, Sunset Gold `#EBB95C`, Thruster Sky-Blue `#7BD3FF`, Coral `#F19A92` / `#FF6B6B`, Emerald `#34D399`, Amber `#FBBF24`.
  - Character signature colors — reuse `FieldMenuDesign.signatureColor(characterId)` from:
    `shared/src/commonMain/kotlin/com/example/starborn/feature/exploration/ui/menu/FieldMenuDesign.kt`
    (`nova` `#67E8F9`, `zeke` `#FBBF24`, `orion` `#34D399`, `gh0st` `#C084FC`).
- **Typography:**
  - Display / headings / numbers: `CombatNameFont` (`Oxanium`)
  - Body / labels: `MaterialTheme.typography` (`Source Sans 3`) with `fontFeatureSettings = "tnum"` on numeric readouts.

---

## Detailed Implementation Spec

### 1. Combat Command Dock — `app/src/main/java/com/example/starborn/feature/combat/ui/components/CommandPalette.kt`
Upgrade `CommandPalette` to the approved **`★ Hybrid (Hero 2 + Utility 4 + Bust/HP Header)`**:

1. **Shell & Signature Top Hairline:**
   - Midnight-indigo glass `Surface` (`RoundedCornerShape(20.dp)`), border tinted with `signatureColor(actor.id)` (`~45%` alpha, stronger in `highContrastMode`), plus a `2.5.dp` top gradient hairline glowing in `signatureColor(actor.id)` (like the mockup's `.cmd-glow`).
   - Remove the old corner `CommandPaletteMarkers` overlay from `CommandPalette` if it clashes with the sleek hairline (keep `CommandPaletteMarkers` function itself since `CombatStageBackdrop.kt` and `EnemyInspection.kt` still use it).

2. **Header Row (Frameless Bust + Live Color-Reactive HP Bar + Inspect):**
   - Replace the grey rounded square behind the portrait with a **frameless transparent character bust** (`46.dp`) sitting over a soft radial `signatureColor(actor.id)` glow.
   - Right of the bust:
     - Top line: `titleCaseName(actor.name)` (`CombatNameFont`, `15.5.sp`, white) + right-aligned `HP $currentHp / $maxHp` (`tnum`, colored by HP ratio).
     - Bottom bar: **Replace the always-100%-full `AtbBar` with a real color-reactive HP bar** (`5.dp` height, rounded pill track):
       - `> 55%`: Emerald `#34D399`
       - `31%..55%`: Amber `#FBBF24`
       - `<= 30%`: Coral `#FF6B6B`
   - Right button:
     - Normal mode: pill-shaped `Inspect` button (`RoundedCornerShape(999.dp)`), preserving `.maestroTag("combat-command-inspect")`.
     - Target mode (`isTargetMode`): pill-shaped `✕ Cancel` button calling `onCancelTarget`.

3. **Target Mode Banner:**
   - Keep `TargetInstructionBadge` styled with a `4.dp` left `signatureColor` accent bar on a tinted midnight-indigo card (matching `.target-banner` in the mockup).

4. **Command Buttons — Hero 2 + Utility 4 (Calm Monochrome Slate so Overcharge Pops!):**
   - **NO 6-color rainbow buttons!** Keep non-overcharged tiles in calm monochrome slate so **Overcharge (`+25% / +50% / MAX`)** is the unmistakable visual highlight.
   - **Primary Row (2 equal-width hero buttons, `56–58.dp` height, `64.dp` if `largeTouchTargets`):**
     - Left: **`Attack`** (or **`Attack All`** when `attackTargetsAll`) — horizontal icon + `CombatNameFont` label, subtle warm cream border (`#FDF3D7` @ 26%).
     - Right: **`Abilities`** — horizontal icon + `CombatNameFont` label; when `momentum > 0` (`isOvercharged`), glow with `signatureColor` (or Gold `#FFD700` at `momentum >= 3` / `MAX`) + floating top-right pill badge (`+25%`, `+50%`, `MAX`).
   - **Utility Rail (4 equal-width compact pills underneath, `44–46.dp` height, `54.dp` if `largeTouchTargets`):**
     - **`Guard`** · **`Items`** · **`Snack`** (`snackLabel`, with cooldown badge when `snackCooldown > 0`) · **`Retreat`** (`retreatLabel`)
     - Vertical compact icon (`15–16.dp`) + label (`11.sp`), quieter dark slate fill (`#0E1623` @ 90%), muted white/slate label & icon, dimmed to `0.42f` when disabled.
   - **Keep existing press-scale spring + haptic `Haptics.microTick` behavior** on all 6 buttons.
   - **CRITICAL Maestro/Compose test tags (MUST preserve exact tags):**
     - `combat-command-inspect`
     - `combat-command-${label.lowercase()}` (so `"Attack"` → `combat-command-attack`, `"Abilities"` → `combat-command-abilities`, `"Guard"` → `combat-command-guard`, `"Items"` → `combat-command-items`, `"Snack"` → `combat-command-snack`, `"Retreat"` → `combat-command-retreat`).
     - Note: `CombatFormationLayoutTest.kt` and `AuthoredEncounterPresentationTest.kt` assert on these tags!

---

### 2. Victory Dialog (Spoils & Level Up) — `app/src/main/java/com/example/starborn/feature/combat/ui/components/VictorySpoilsDialog.kt` & `CombatScreen.kt`

1. **Pass `party: List<Player>` and an item icon resolver into `VictoryDialog` from `CombatScreen.kt:1944`:**
   - `CombatScreen.kt` already has `playerParty` in scope and `viewModel` for item lookup (use `rememberItemIconPainter` from `app/src/main/java/com/example/starborn/feature/exploration/ui/components/GearSelectionDialogs.kt` or look up `Item` via `viewModel` to get its `icon` / `id` / `type`).
   - Keep default parameter values if helpful so existing callers/previews don't break.

2. **Shared Sheet Chrome:**
   - Midnight-indigo glass `Surface` (`#0D1829` → `#070E18`), `RoundedCornerShape(22.dp)`, Sunset Gold border (`#EBB95C` @ 44%), `3.dp` top sky-blue → gold hairline gradient (`#7BD3FF` → `#EBB95C`).
   - Centered header: gold uppercase eyebrow (`★ BATTLE REWARDS` / `✦ PROGRESSION`, or `Vale’s Transformation` when `transformation`) + `CombatNameFont` Starlight Cream title (`Victory!` / `Spoils Recovered` / `Level Up!`, or `The Silence Rises` when `transformation`).
   - Gold gradient primary CTA button (`RoundedCornerShape(14.dp)`, `48–50.dp` height, dark text `#191206`, `CombatNameFont`), preserving `.maestroTag("combat-spoils-continue")` and existing `buttonLabel` logic (`"Next"` if `SPOILS && payload.levelUps.isNotEmpty()`, `"Return to The Center"` if `transformation`, else `"Continue"`).

3. **Victory · Spoils Content (`VictoryDialogStage.SPOILS`):**
   - **Party Portraits Strip:** Reuse existing **`OutcomePartyPortraits(party, victory = true, accentColor = SunsetGold)`** from `CombatFxCanvas.kt:1325`! (User specifically asked to keep the cropped zoomed `_cool.png` rounded portrait card framing "like we do them now" inside the new design.)
   - **3-Column Reward Stat Ribbon** (only show non-zero stats in a single horizontal row):
     - `+${payload.rewardXp}` (`XP`, Sky-Blue `#7BD3FF`)
     - `+${payload.rewardAp}` (`AP`, Sunset Gold `#EBB95C`)
     - `+${payload.rewardCredits}` (`Credits`, Starlight Cream `#FDF3D7`)
   - **Spoils Recovered Loot List:**
     - Uppercase muted kicker (`SPOILS RECOVERED`), scrollable `LazyColumn` of dark glass rows (`RoundedCornerShape(13.dp)`), each with:
       - `38.dp` dark icon tile (`#060B12`, subtle gold border) rendering the real item icon (`rememberItemIconPainter`)
       - Item display name (`itemNameResolver(entry.key)`)
       - Gold pill quantity badge (`×${entry.value}`)
   - Preserve `"No spoils collected."` fallback when both resources and items are empty.

4. **Victory · Level Up Content (`VictoryDialogStage.LEVEL_UPS`):**
   - Scrollable `LazyColumn` of per-character hero cards (`RoundedCornerShape(16.dp)`):
     - Tinted with `val sig = FieldMenuDesign.signatureColor(summary.characterId)`: subtle radial glow behind the portrait + `sig`-tinted border.
     - **Frameless transparent character bust** (`60–64.dp`, prefer `portraitById[summary.characterId]` / `images/characters/${id}_portrait.png` rather than square `_cool.png` so there's no square box).
     - Character name (`CombatNameFont`, `17.sp`, white) + `Lv ${summary.previousLevel} → Lv ${summary.newLevel}` pill badge (check `LevelUpSummary` fields — fall back to `LEVEL ${summary.newLevel}` if no `previousLevel`) + AP gain if available.
     - Unlocked abilities rendered as golden pill chips (`✦ ${skill.name}` or `${skill.name}`) in a horizontal `LazyRow` / flow row.

---

### 3. Defeat Dialog — `app/src/main/java/com/example/starborn/feature/combat/ui/components/CombatDefeatDialog.kt` & `CombatDefeatPresentation.kt`

1. **Button label change requested by user:**
   - In `gameRuntime/src/main/kotlin/com/example/starborn/feature/combat/presentation/CombatDefeatPresentation.kt:28`:
     Change `continueLabel = if (returnsToCheckpoint) "Return to checkpoint" else "Continue"`
     → `continueLabel = if (returnsToCheckpoint) "Return to checkpoint" else "Regroup"`
   - Update unit test expectation in `app/src/test/java/com/example/starborn/feature/combat/CombatIntentPresentationTest.kt:97` from `"Continue"` to `"Regroup"`.

2. **Visual Polish in `CombatDefeatDialog.kt`:**
   - Keep all existing animation (`scrim`, `card`, `reducedMotion`), `DialogProperties`, `FocusRequester`, gamepad `Key.ButtonA` handling, `semantics { paneTitle = "Defeated"; heading() }`, and test tags (`testTag("combat-defeat")`, `testTag("combat-defeat-continue")`).
   - Upgrade card chrome to match mockup `v-defeat`:
     - Deep crimson-indigo glass (`#1B1116` → `#0E090C`), `RoundedCornerShape(22.dp)`, coral border (`accent` @ 44%), `3.dp` top coral hairline gradient (`transparent → #F19A92 → transparent`).
     - Centered header: uppercase coral eyebrow (`SQUAD DOWN`) + `CombatNameFont` Starlight Cream title (`Defeated`).
     - Existing `OutcomePartyPortraits(party, victory = false, accentColor = accent)` (cropped `_down.png` portrait cards).
     - Centered recovery message (`presentation.recovery`).
     - If `presentation.tip != null`, render inside a **left-accented Tactical Note box** (`3.5.dp` coral left bar, subtle crimson tint, uppercase `TACTICAL NOTE` kicker + tip text).
     - Styled coral-gradient primary CTA button (`RoundedCornerShape(14.dp)`, `48.dp` height, `CombatNameFont` bold) showing `presentation.continueLabel` (`"Regroup"` or `"Return to checkpoint"`).

---

## Verification Checklist
Before finishing, run with:
```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="/Users/jason/Library/Android/sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
```
1. `./gradlew :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :desktopApp:compileKotlin`
2. `./gradlew :app:testDebugUnitTest --tests "com.example.starborn.feature.combat.*"`
3. Confirm no infinite unguarded animations block Compose test idle sync (`CombatDefeatInstrumentedTest`, `CombatFormationLayoutTest`, `AuthoredEncounterPresentationTest`).
4. **Do NOT use an Android emulator** and **do NOT commit `COMBAT_UI_POLISH_HANDOFF.md`** or any pre-existing untracked files (`branding/`, `HOLD_THE_STARS_*.md`, `sites/`, etc.).
