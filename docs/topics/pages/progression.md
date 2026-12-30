# Progression: trunk, Point Well, reshuffle and Ancient Vows

As of: December 29, 2026. PR #115 is merged into `main` (`cce6eb79`). Decisions [456 and 459](../../plan/decisions/401-500.md).

1. [Start here](#1-start-here): state in short
2. [Five-stage trunk](#2-five-stage-trunk): gradual move unlocks and Focus cells
3. [Point Well and reshuffle](#3-point-well-and-reshuffle): three branches and XP rules
4. [Three-branch node matrix](#4-three-branch-node-matrix): 24 nodes across five stages
5. [Ancient Exploration Vows](#5-ancient-exploration-vows): six world-only Binding Vows
6. [What the game has today](#6-what-the-game-has-today): code in `main`

Related: [Energy skills](energy-skills.md) · [Balance overhaul](balance.md)

## 1. Start here

**In `main` today every Sorcerer starts with the full `Base` moveset and all enabled energy skills at once. The next progression replaces the earlier rigid "pick 1 of 2" draft with a five-stage Trunk, a free 3-branch Point Well (`1 -> 3 -> 5 -> 8 -> 10` points) with XP reshuffling, and six Exploration-Only Ancient Vows.**

| State | What |
|---|---|
| `main` (with #115) | Five steps `Lag` to `Black Flash`, all `Base` specials from `Lag`, all enabled energy skills open from the start |
| Written in [#117](https://github.com/NikKonakov/EF-Sorcery/pull/117), not played (rows 456, 468 to 470) | `Base` split between `Lag` and `Echo`, 3-branch Point Well (`10` points; `27` of the `29` nodes have code), draft preview & XP reshuffle (1st free) |
| Designed (rows 456, 459) | The other `2` nodes, the variations except `Redirect` and those of `Thorns`, `Pierce`, `Outburst`, `Break Free`, `Rebound`, `Borrowed Time` and `Ricochet`, and three of the six Ancient Vows (`Blind Sight`, `Overtime`, `Crushing Tide`) |
| Written, not played (row 483) | The slot, the scrolls and the vows `Still Core`, `Ash and Blood` and `Weightlessness` |

## 2. Five-stage trunk

**The five stages keep today's goals while smoothing the first minutes of play so a new Sorcerer is not buried under twenty controls at once.**

| Stage | Goal (fallback on 2-4: 60 combat min) | Automatic Trunk unlocks | Focus magazine (`BALANCED` / `CANON`) | Point Well (`CE` skills) |
|---|---|---|---|---|
| **1. `Lag`** | Eat a Cursed Relic, then kill a hostile mob up close at `<= 50%` HP | Basic punch series, block/parry (`Punish`, `Zone Attack`), dash/dodge, `Divergent Fist`, free `CE Guard`, free basic vertical `Cursed Jump` (`3-6` blocks), and **only 3 `Base` specials:** `Flying Kick` (run), `Axe Kick` (air), `Return Blow` (combo extender) | `2` / `4` cells | **`1` point** |
| **2. `Echo`** | `10` kills by the second impact | Remaining **3 `Base` specials** (`Two-Hand Push` standing, `Back Kick` side, `Answer Stance` sneak) open for the `Rhythm` quest | `4` / `6` cells | **`3` points** *(+2)* |
| **3. `Rhythm`** | `3` kills with each of `Base`'s specials | **Fighting style choice** (`Base / Brawler / Powerhouse / Trickster`, 1st free, later 1 Relic), early special cancels out of dodge/block, held weapon stays in hand | `4` / `6` cells | **`5` points** *(+2)* |
| **4. `Mastery`** | Kill a Cursed mob bare-handed without losing health | **Strengthened Focus specials** across all styles + **Timed Hit** | `6` / `8` cells | **`8` points** *(+3)* |
| **5. `Black Flash`** | `15-20` min combat barrier breakthrough + 1st Black Flash by rising chance (certain at try 40) | **Black Flash** gauge, **the Zone**, and **Zone Specials / Zone Exclusives** | `6` / `8` cells | **`10` points** *(+2)* |

- **Technical rule for `1. Lag`:** in `SpecialPress` / `SpecialRules`, while `step == StyleStep.LAG`, `moveAsked` permits only `FLYING_KICK`, `AXE_KICK` and `RETURN_BLOW`. Standing neutral shows a grayed-out `Flying Kick` icon until the player sprints, jumps, or lands a punch. `SpecialKills` starts counting only at `2. Echo` when all `Base` specials are active.

## 3. Point Well and reshuffle

1. **Archetype freedom:** Instead of forcing one pick per stage from fixed pairs, players receive a shared **Point Well** (`10` points at stage 5 out of `29` total nodes, about a third of the tree). A player can go all-in on Attack, build an unbreakable Defense + Mend tank, or max Mobility.
2. **Tier & branch-depth gate:**
   - Reaching stage `N` unlocks Tier `N` across all three branches.
   - Investing in Tiers `3..5` of a branch requires at least **`2` points** already placed in Tiers `1..2` of that same branch.
3. **Skill Variations:** Key nodes include a base form plus `1-3` switchable variations on the same input (detailed in [energy-skills.md](energy-skills.md)).
4. **Reshuffle rules (in the Sorcery Book, Trials / Tree tab):**
   - **Draft preview:** Moving points and toggling variations in the book is a free preview; XP is spent only when clicking **Confirm**.
   - **First reshuffle is free (`0 XP`):** Lets players freely rebuild their CE tree around the fighting style they pick at `3. Rhythm`.
   - **Anti-abuse check:** Confirm is enabled **strictly out of combat (`!inCombat`)** AND only when **no skill being removed is currently on cooldown**.
   - **XP price:** Subsequent reshuffles cost **`3` vanilla XP levels per moved point** (`2` XP levels per changed variation).

## 4. Three-branch node matrix

*(Free baseline at `1. Lag`: `Divergent Fist`, `CE Guard`, and vertical `Cursed Jump` `3-6` blocks.)*

| Stage (Well total) | Branch 1: Attack & Physics | Branch 2: Defense, Deception & Mend | Branch 3: Mobility & Flow |
|---|---|---|---|
| **1. `Lag`** *(1 pt)* | `Pierce` *(vars: `Crushing Touch`, `Phantom Reach`)* | `Thorns` *(vars: `Stored Pulse`, `Shock Slow`)*<br>`Break Free` *(vars: `Blast Escape`, `Phantom Slip`)* | `Cursed Sprint`<br>`Cursed Sense` |
| **2. `Echo`** *(3 pts)* | `Jump at Enemy` *(directional leap + air punch)*<br>`Living Bomb` *(AoE `Second Impact` on thrown foe)* | `Ricochet` *(vars: `Arrow Catch`, `Scatter`, `Redirect`)*<br>`Cursed Shroud` *(`-75%` blast/magic brace)*<br>`Cursed Presence` *(extinguishes creepers)* | `Cursed Dash Forward` *(`W + Alt`)*<br>`Surface Stride` *(fight on water / hop off lava)*<br>`Wall Vault` *(wall kick + air strike)* |
| **3. `Rhythm`** *(5 pts)* | `Cursed Bolt` *(vars: `Snap Bolt`, `Binding Chains`, `Tether Pull`)*<br>`Rubble` *(vars: `Shrapnel Kick`, `Raised Slab`)*<br>`Heavy Ground` *(anti-jump slow zone)* | `Outburst` *(vars: `Implosion`, `Instant Pulse`)*<br>`Reflex Circle / Warding Ring`<br>`Afterimage Feint` *(back-dodge decoy)* | `Cursed Side Dodges` *(`A/D + Alt`, `10 CE`)*<br>`Air Pushes x2`<br>`Energy Surge` *(`CE <-> Focus`)* |
| **4. `Mastery`** *(8 pts)* | `Rubble: Big Chunk` *(hyper-armor heavy slab)*<br>`Sky Hang` *(air-combo gravity hold)* | **`Cursed Mend` (Healing)** *(4 forms: Standard, Surge, Lingering, Mend Ally)* | `Air Master` *(3rd push / extended vector)*<br>`Risk Vow` *(No-Guard or `<35%` HP discount)* |
| **5. `Black Flash`** *(10 pts)* | `Rebound` *(vars: `Phantom Wall`, `Wall Crush`)* | `Borrowed Time` *(vars: `Any Blood Pays`, `Debtor's Fury`)* | *(Remaining points customize hybrid depth)* |

## 5. Ancient Exploration Vows

**Unlocked strictly through world exploration (ancient scrolls in structure loot + a backup on-site trial for looted servers; never bought with Well points and never traded with villagers).**

- **One active Vow slot:** A Sorcerer may collect all 6 Vows in the book, equip **at most 1 active Vow** at a time (or none), and switch it out of combat for `5` XP levels.
- **Binding Vow design:** Every Ancient Vow grants a rule-bending gift in exchange for a concrete drawback, so exploration unlocks wild build archetypes without mandatory power creep.

| Ancient Vow | Structure / Discovery (`1.21.1`) | Gift | Sacrifice (Trade-off) |
|---|---|---|---|
| **1. Vow of Blind Sight** | **Ancient City** center chests *(or surviving/defeating a Warden encounter)* | Darkness & Blindness immunity; moving foes/archers within `16` blocks emit sound rings through walls; **`+35%` Parry & Perfect Dodge window** (backstabs included) and **`+40%` counter damage** | Vision beyond `20` blocks fades into violet haze; **all ranged skills (`Rubble`, `Cursed Bolt`) are sealed** |
| **2. Vow of the Still Core** | **Trial Chamber** (`Ominous Vault`) | Out-of-combat `CE` reserve rises from **`30%` to `70%`**; `Focus` cells **never leak** out of combat | **`-50%` combat `CE` gain** from hits dealt and taken (tactical battery instead of brawl farming) |
| **3. Vow of Ash and Blood** | **Nether Bastion** treasure *(or Fortress trial)* | At `0 CE`, `MB5` skills still fire **by spending HP** (`1` heart per `15 CE`, down to `0.5` heart) with **`+30%` power** and `3 s` fire immunity | **`Cursed Mend` heals `-50%` less**, and natural food regeneration is disabled during active combat |
| **4. Vow of Weightlessness** | **End City** ship treasure | **`0` fall damage** from any height; **`+2` free `Air Pushes`**; all airborne attacks & specials deal **`+35%` damage** | On the ground, enemy blows knock you **`1.8x` farther** and block stamina breaks **`1.5x` faster** |
| **5. Vow of Overtime** | **Woodland Mansion** / solo melee **Raid** victory | In strict **1v1 duels** OR once a fight lasts **`45+ seconds`**, seal lifts: **`+30%` damage, guard break & Black Flash gauge gain** | Output capped at **`70%` during the first `15 s`** of any fight, and skills cost `+25%` when surrounded by `3+` enemies |
| **6. Vow of the Crushing Tide** | **Ocean Monument** (`Elder Guardian` kill) | Full land speed and all combos/specials **underwater** + Mining Fatigue immunity; on land, Focus blows **shatter shields in 1 hit** and break heavy hyper-armor | Dodge distance **`-25%`**, `Cursed Sprint` disabled, and heavy special miss endlag `+0.3 s` |

## 6. What the game has today

In `main` (`combat/fist/StyleLadder`, `core/data/StyleStep`, `energy/skills/EnergySkill`):
- Only `StyleStep` gates features today (`Rhythm` opens style choice and dodge-cancels; `Mastery` opens strengthened specials and timed hits; `Black Flash` opens gauge, Zone and Zone Specials).
- `EnergySkill.has` is already the single check for skill ownership; in #117 it asks the skill tree (`progress/tree/`), which is saved in `SorceryData` and shown to the own client through `SorceryView.Progress`.
