# Balance overhaul: Focus magazine, hybrid CE, stamina and profiles

As of: December 29, 2026. Decisions [452 to 455](../../plan/decisions/401-500.md).

1. [Start here](#1-start-here): state and scope
2. [Focus magazine](#2-focus-magazine): `2 -> 4 -> 6` cells and fixed cell prices
3. [Five-stage punch curve](#3-five-stage-punch-curve): vanilla tier mapping
4. [Hybrid cursed energy](#4-hybrid-cursed-energy): `CeCost` points and capacity shares
5. [Stamina and dodge relief](#5-stamina-and-dodge-relief): anti-choke rules
6. [Profile table](#6-profile-table): `BALANCED`, `CANON` and `HARDCORE` hooks
7. [Five-commit build plan](#7-five-commit-build-plan): order of implementation

Related: [Damage settings](damage-settings.md) · [Progression](progression.md) · [Energy skills](energy-skills.md)

## 1. Start here

**Designed and approved by the author on December 28 and 29, 2026.** In code: commit 1 of [section 7](#7-five-commit-build-plan), the Focus magazine, with the choices of row [467](../../plan/decisions/401-500.md), commit 2, the hybrid cursed energy, with those of row [477](../../plan/decisions/401-500.md), commit 3, the profiles and the punch curve, with those of row [478](../../plan/decisions/401-500.md), commit 4, stamina and dodge, with those of row [479](../../plan/decisions/401-500.md). Commit 5, the switch on F7 and the rows of the panel, needed no choice of its own.

| Item | Rule |
|---|---|
| Profiles built now | `BALANCED` (fair progression against vanilla Minecraft + Epic Fight) and `CANON` ("Flasher / Main Character" power fantasy; command alias `/sorcery config profile flasher`) |
| `HARDCORE` | Deferred to a later release (do not add to `BalanceProfile` enum yet), while all its multiplier hooks (`damageTakenFactor`, `blockCostFactor`, `guardBreakCeLossShare`, `timingWindowFactor`, `cooldownFactor`, `ceCapacity`) are built now |
| Existing TOML safety | Keep `DamageKey` base peak punch at `3.75` (`fistDamageBonus = 2.0`, `fistDamageMultiplier = 1.25`) so existing `epicfight_sorcery-server.toml` files do not double-scale; apply the 5-stage curve through new `profile.<id>.steps.punch*` keys and migrate old dodge/forbidden defaults through `OldConfigKeys` |

## 2. Focus magazine

**Replaces whole-bar Focus dumps with fixed-weight cartridges ("cells") so every cell keeps its full value at every stage, and strengthened specials never burn leftover Focus for nothing.**

1. **Magazine capacity (`maxCells`) by stage:**
   - `1. Lag`: **`2` cells** (`steps.focusCellsLag = 2`)
   - `2. Echo` and `3. Rhythm`: **`4` cells** (`steps.focusCellsEcho = 4`, `steps.focusCellsRhythm = 4`)
   - `4. Mastery` and `5. Black Flash`: **`6` cells** (`steps.focusCellsMastery = 6`)
   - Profile bonus (`profile.<id>.economy.extraFocusCells`, clamped to `1..8`): `BALANCED = 0` (`2 -> 4 -> 6`), `CANON = +2` (`4 -> 6 -> 8`).
   - HUD (`client/hud/FocusBlows`, `GateBars.markColumns`): always draws full bar width divided by `maxCells` cords.
2. **Earning 1 cell (same speed across all stages, scaled by `focusGainFactor`):**
   - Entering battle-mode stance (`battleModeCharge`): raises Focus to at least **`1.0` cell**.
   - Plain blow landed: **`0.24` cell** (`0.48` when mixing attack and defence within `6 s`).
   - Perfect dodge: **`0.48` cell** (`0.96` mixed).
   - Parry: **`0.60` cell** (`1.20` mixed).
   - First block after raising guard: **`0.16` cell** (`0.32` mixed).
   - Weapon hit: `weaponShare = 0.5x`; leak after `20 s` hold: `0.08` cell/s.
3. **Spending Focus cells (`MB4`):**

| Action with Focus (`MB4`) | Price in cells | From stage | Effect |
|---|---|---|---|
| **Strengthened ordinary punch (`Divergent Fist`)** | **1 cell** | `Lag` | Fist `1.0x` + delayed second impact **`1.0x`** (`1.25x` in `CANON`) = **`2.0x` total** + `0.8 s` stun *(free, `0` cells, in the Zone)* |
| **Timed Hit (tap at contact)** | **1 cell** | `Mastery` | Fist `1.0x` + instant energy **`1.75x`** (`2.0x` in `CANON`) = **`2.75x-3.0x` total** *(free in the Zone)* |
| **Strengthened sprint attack (`CE Rush`, step 6.2)** | **1 cell** | `Echo` | Single-target gap-closer reserved for decision 434 |
| **One paid Trickster leap (`Chase Leap`)** | **1 cell** | `Lag` | Each paid leap takes 1 cell instead of a third of the whole bar |
| **Special without new form / golem fallback (`A_LATE_IMPACT`)** | **1 cell** | `Mastery` | Applies `+1.0x` delayed second impact while preserving all remaining cells |
| **Charged weapon hit** | **2 cells** | `Lag` | Instant bonus (`chargedHitDamage * efficiency`) + `-2` durability; leaves extra cells untouched |
| **Medium / combo Focus specials & counter stances** *(Return Blow, Two-Hand Push, Axe Kick, Hammer, Side Sweep, Liver Blow, Rising Knee, Rising Uppercut, Air Kick, Spinning Top, Push Off + Long Rush, Brace / Counter)* | **2 cells** | `Mastery` | **`0` stamina.** Leaves `4` cells in a `6`-cell magazine for follow-ups |
| **Heavy Focus specials** *(Vanishing Sprint, Ground Wave, Onto the Head, Earthquake Drop, Far Stomp / Dive Whip, Long Leap, Vanishing Counter)* | **3 cells** | `Mastery` | **`0` stamina.** Half of the `Mastery` magazine |
| **Ultimate Focus special (`Final Blow` burst)** | **4 cells** | `Mastery` | **`0` stamina.** Leaves `2` cells in reserve at `Mastery` |
| **Safe late press after hit confirmation (`LatePress`)** | **`+1` cell** | `Mastery` | Replaces `2x` whole-bar drain and applies consistently across all four styles |

*(At a full Black Flash gauge, a delivering special still triggers a Black Flash for **`0` cells** spent once the base cell requirement is held, except the guaranteed second hook of `Liver Blow` per decision 411.)*

## 3. Five-stage punch curve

Peak plain punch in `DamageKey` remains `3.75` (`1.00x` at stage 5 of `BALANCED`). Physical damage of punches and specials scales by `profile.<id>.steps.punch*`:

| Stage | Cells (`BALANCED` / `CANON`) | Stamina (`BALANCED` / `CANON`) | Vanilla tier (`BALANCED`) | `BALANCED`: Punch `1x` | `BALANCED`: Focus `2x` | `BALANCED`: Timed `2.75x` | `CANON`: Punch / Focus `2.25x` / Timed `3.0x` |
|---|---|---|---|---|---|---|---|
| **1. `Lag`** | `2` / `4` | `15.0` / `20.0` | Stone / Leather *(sword 5.0)* | **`0.64x`** (`2.40`) | **`4.80`** | - | `3.75` / `8.44` / - |
| **2. `Echo`** | `4` / `6` | `16.0` / `21.0` | Stone / Leather + | **`0.72x`** (`2.70`) | **`5.40`** | - | `4.05` / `9.11` / - |
| **3. `Rhythm`** | `4` / `6` | `17.5` / `22.5` | Iron *(sword 6.0)* | **`0.80x`** (`3.00`) | **`6.00`** | - | `4.35` / `9.79` / - |
| **4. `Mastery`** | `6` / `8` | `19.0` / `24.0` | Diamond *(sword 7.0)* | **`0.91x`** (`3.41`) | **`6.82`** | **`9.38`** | `4.69` / `10.55` / **`14.07`** |
| **5. `Black Flash`** | `6` / `8` | `20.0` / `25.0` | Enchanted Netherite *(sword 11.0)* | **`1.00x`** (`3.75`) | **`7.50`** *(Zone `8.25`)* | **`10.31`** *(Zone `11.06`)* | `5.06` / `11.39` / **`15.18`** *(Zone `18+`)* |

*(Trickster's `secondImpact` multiplier in `DamageKey` lowers from `1.50` to **`1.25`**.)*

## 4. Hybrid cursed energy

`energy/focus/CeModel` (plain Java, no Minecraft imports) computes every skill price through **`CeCost(float points, float shareOfCapacity)`**:

`finalPrice = (points + shareOfCapacity * ceCapacity) * skillPriceFactor`

- **CE gain and reserve:**
  - *Flat points:* combat gain per damage point (`ceGainOnHitDealt = 0.75`, `ceGainOnHitTaken = 0.35` in `BALANCED`; `1.30 / 0.65` in `CANON`) and slow out-of-combat regen above reserve (`0.10 CE/s * ceRegenFactor`).
  - *Shares of `ceCapacity`:* out-of-combat `reserveShare = 0.30`, fast regen to reserve `regenToReserveShare = 0.015`/s (`20 s` from empty), and Zone entry burst `zoneEntryCeShare = +0.25` (`+0.50` in `CANON`).
- **CE skill prices (`MB5` and passives):**
  - *Flat points (`share = 0`):* `Cursed Sprint = 15`, `Cursed Dash Forward = 15`, `Cursed Side Dodge = 10`, `Cursed Jump = 10..25`, `Air Push = 10`, `Snap Bolt = 10`, `Ricochet = 10`, `Thorns = 2` (`thornsParryFactor = 2.5`), `Pierce = 1` per damage point, `Rubble = 30`, `CE Guard = 6.5 CE` per stamina saved, `Borrowed Time = 10 CE/s`, `Rebound = 20`, `Redirect = 25`.
  - *Hybrid (`points + share`):* `Break Free = 20 + 10%` (`30 CE` at 100 pool), `Outburst = 25 + 20%` (`45 CE` at 100 pool), `Rubble Big Chunk = 30 + 15%` (`45 CE` at 100 pool).
  - *Guard-break hook:* `guardBreakCeLossShare` (`0.0` in `BALANCED`/`CANON`, `0.20` ready for Hardcore).

## 5. Stamina and dodge relief

1. **Stage stamina growth (`epicfight:staminar`):** `15.0 -> 16.0 -> 17.5 -> 19.0 -> 20.0` across stages `1..5`, plus `profile.<id>.economy.extraStamina` (`0.0` in `BALANCED`, `+5.0` in `CANON` -> `20.0 -> 25.0`).
2. **Lowered dash and dodge defaults (`DefenseNumbers.defaultsOf`, `StyleConfig.foldingSecondStamina`, migrated via `OldConfigKeys`):**
   - `Base`: dash `2.0`, dodge `2.0 -> 1.5`
   - `Brawler`: dash `3.0 -> 2.5`, dodge `2.0 -> 1.5`
   - `Powerhouse`: dash `3.0 -> 2.5`, dodge **`4.0 -> 2.5`**
   - `Trickster`: dash `3.0 -> 2.0`, dodge **`4.0 -> 2.0`**, second-dodge multiplier `secondStamina` **`1.5x -> 1.25x`** (double dodge drops from `10.0` to `4.5` stamina)
3. **Ordinary specials without Focus (`SpecialPress.staminaFor`, scaled by armor weight and `specialStaminaFactor`):**
   - Light / Chase leaps / Back Kick / Side Sweep: **`1.5`** stamina
   - Medium / combo specials / counter stances: **`2.5`** stamina
   - Heavy / sprint specials: **`3.5`** stamina (`Final Blow` without Focus: **`4.0`**)
   - Zone specials without Focus: **`2.0`** stamina (`1.0` after Zone's `0.5x` discount)
   - **Soft start threshold (`special.minStaminaToStart = 1.0`):** any special may start if `stamina >= 1.0`, clamping remaining stamina to `0` so combos never jam mid-string.
4. **Energy and skill compensation:**
   - Focus-strengthened specials (`MB4`) cost **`0` stamina**; `CE Guard` (`MB5`) costs **`0` stamina**.
   - **Parry** restores **`+2.0` stamina** (`guard.parry.staminaRestore = 2.0`).
   - **Black Flash** refills **`100%` stamina**, and the **Zone** halves all stamina costs (`blackFlash.zone.staminaCostFactor = 0.5`).
   - Add `epicfight:technician` to default `skills.forbidden` (migrated via `OldConfigKeys`) so it cannot double-refund stamina alongside `Perfect Dodge`.

## 6. Profile table

| Key under `profile.<id>.*` | `BALANCED` | `CANON` (Flasher) | *(Future `HARDCORE` target)* |
|---|---|---|---|
| `steps.punchLag .. punchBlackFlash` | `0.64 / 0.72 / 0.80 / 0.91 / 1.00` | `1.00 / 1.08 / 1.16 / 1.25 / 1.35` | `0.60 / 0.68 / 0.76 / 0.86 / 0.95` |
| `steps.secondImpactPunchFactor` | `1.00` | `1.25` | `1.00` |
| `steps.timedHitEnergyFactor` | `1.75` | `2.00` | `1.85` |
| `economy.extraFocusCells` | `0` *(2 -> 4 -> 6)* | `+2` *(4 -> 6 -> 8)* | `-1` *(1 -> 3 -> 5)* |
| `economy.extraStamina` | `0.0` *(15 -> 20)* | `+5.0` *(20 -> 25)* | `-2.0` *(13 -> 18)* |
| `economy.specialStaminaFactor` | `1.00` | `0.60` | `1.25` |
| `economy.ceCapacity` | `100.0` | `140.0` | `50.0` |
| `economy.ceGainOnHitDealt / Taken` | `0.75 / 0.35` | `1.30 / 0.65` | `0.55 / 0.20` |
| `economy.ceRegenFactor` | `1.00` | `2.00` | `0.70` |
| `economy.focusGainFactor` | `1.00` | `1.65` | `0.85` |
| `economy.skillPriceFactor` | `1.00` | `0.55` | `1.25` |
| `economy.zoneEntryCeShare` | `0.25` | `0.50` | `0.15` |
| `damage.common.rubbleBlock / rubbleChunk` | `11.0 / 16.5` | `18.0 / 27.0` | `9.5 / 14.0` |
| `blackFlash.firstFlashTriesFactor` | `1.00` | `0.30` | `1.25` |
| `blackFlash.gaugePiecesToFull` | `14.0` | `7.0` | `16.0` |
| `blackFlash.gaugeLossFactor` | `1.10` | `0.45` | `1.60` |
| `blackFlash.strikeExtraHits` | `4.0` | `6.5` | `4.5` |
| `blackFlash.zoneDamageFactor / zoneDurationFactor` | `1.20 / 1.00` | `1.35 / 1.35` | `1.20 / 0.90` |
| `blackFlash.zoneNextFlashSeconds / zoneMaxFlashes` | `3.0 / 3` | `1.4 / 6` | `3.5 / 3` |
| `combat.damageTakenFactor` | `1.00` | `0.80` | `1.35` |
| `combat.blockCostFactor` | `1.00` | `0.65` | `1.65` |
| `combat.guardBreakCeLossShare` | `0.00` | `0.00` | `0.20` |
| `combat.timingWindowFactor` | `1.00` | `1.20` | `0.65` |
| `combat.cooldownFactor` | `1.00` | `0.60` | `1.20` |

## 7. Five-commit build plan

1. **Commit 1 — Focus Magazine (`2 -> 4 -> 6` cells) & cell-priced Focus specials:** `DivergentConfig`, `StyleLadderRules`, `DivergentFistRules`, `TimedHitRules`, `SpecialMove`, `SpecialCharge`, `StrengthenedForm`, `PressDecision`, `FocusGainRules`, `FocusBlows`, `GateBars`; unit tests + `TechniqueGameTests`.
2. **Commit 2 — Hybrid Cursed Energy (`CeCost` in `CeModel`):** `CeModelTest` first, then `CeModel`, `CeTuning`, `EnergySkillsConfig`, `EnergySkill`, `CeGuardRules`, `CeGuard`, Zone entry `+zoneEntryCeShare`, guard-break `guardBreakCeLossShare`.
3. **Commit 3 — `BalanceProfile` expansion (`BALANCED` + `CANON`) & 5-stage punch curve:** `BalanceProfile`, `BalanceConfig`, `OldConfigKeys`, `en_us.json`, `Reinforcement`, `FlashConfig`, `GuardConfig`, `PerfectDodgeConfig`, `TimedHitConfig`, `StyleConfig`, `SpecialConfig`; `BalanceProfileTest`, `SorceryConfigTest`, `DamageConfigGameTests`.
4. **Commit 4 — Stamina scaling, dodge cost relief & plain-special stamina:** `epicfight:staminar` stage modifier, `DefenseNumbers`, `StyleConfig.foldingSecondStamina`, `SpecialPress.staminaFor` / `hasStaminaFor` (`minStaminaToStart = 1.0`), `0` stamina on Focus forms, `+2.0` stamina on Parry, `100%` stamina on Black Flash (`0.5x` in Zone), `epicfight:technician` in `skills.forbidden`.
5. **Commit 5 — `F7` profile switcher, Test Panel rows, `flasher` command alias & docs:** `TestPanelSources`, `TestTools`, `MenuSigns`, `ConfigCommand`, `docs/plan/steps.md` row `8.1`, full Gradle build + GameTests + `check_repo.py`.
