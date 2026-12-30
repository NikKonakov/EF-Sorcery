# Skills of cursed energy: built skills, variations and new designs

As of: December 29, 2026. PR #115 is merged into `main` (`cce6eb79`). Decisions [454, 457 and 458](../../plan/decisions/401-500.md).

1. [Start here](#1-start-here): state in short
2. [In main today](#2-in-main-today): the eleven skills from PR #115
3. [Core reworks](#3-core-reworks): split dashes, Reflex Circle, Cursed Mend and Cursed Bolt
4. [Critique fixes and variations](#4-critique-fixes-and-variations): upgrading the PR #115 skills
5. [Eleven new skills](#5-eleven-new-skills): survival gap-fillers and sandbox physics
6. [Where the code is](#6-where-the-code-is): packages and tests

Related: [Progression](progression.md) · [Balance overhaul](balance.md)

## 1. Start here

**The skill key (`MB5`), `CE Guard`, and eleven cursed-energy skills are in `main` through [#115](https://github.com/NikKonakov/EF-Sorcery/pull/115). The next design splits `QuickLegs` into three nodes, adds `Reflex Circle`, `Cursed Mend` (4 forms) and `Cursed Bolt` (`Binding Chains`), fixes low-impact edge cases on existing skills via switchable Variations, and adds eleven sandbox/combat skills.**

| State | What |
|---|---|
| `main` (#115) | Skill key (`MB5`), `CE Guard`, 11 skills (`Rebound`, `Borrowed Time`, `Redirect` off by default), book page, cooldown icons, F7 switches |
| Written in #117, not played (row 468) | A Sorcerer has the skills he chose in the skill tree ([progression.md](progression.md)). `Quick Legs` is three skills: `Cursed Sprint`, `Cursed Dash` and `Cursed Side Dodges`. `Rebound`, `Borrowed Time` and `Redirect` can be chosen |
| Written in #117, not played (row 471) | The baseline fixes of section 4 for `Thorns`, `Pierce`, `Ricochet`, `Rubble`, `Outburst`, `Break Free`, `Rebound` and `Borrowed Time`. The variations that are built: the next two rows and `Redirect` |
| Written in #117, not played (row 472) | `Stored Pulse`, `Shock Slow`, `Crushing Touch` and `Phantom Reach` |
| Written in #117, not played (row 473) | `Implosion`, `Instant Pulse`, `Blast Escape` and `Phantom Slip` |
| Written in #117, not played (row 474) | `Phantom Wall`, `Wall Crush`, `Any Blood Pays` and `Debtor's Fury` |
| Written in #117, not played (row 475) | `Arrow Catch`, `Scatter` and the hyper-armor of `Big Chunk` |
| Written in #117, not played (row 476) | `Reflex Circle` / `Warding Ring` |
| Written in #117, not played (row 480) | `Energy Surge` with `Surge back`, `Cursed Presence`, `Cursed Shroud` and `Cursed Sense` |
| Written in #117, not played (row 481) | `Surface Stride`, `Wall Vault`, `Sky Hang`, `Heavy Ground` and `Living Bomb` |
| Written in #117, not played (row 482) | `Afterimage Feint`, `Risk Vow` with its `No-Guard Vow`, and `Air Master` |
| Designed (rows 454, 457, 458) | Hybrid `CeCost` prices, `Cursed Mend` (4 forms), `Cursed Bolt` (3 forms incl. `Binding Chains`), and the variations of `Rubble` |

## 2. In main today

One key (`MB5`) lights cursed energy; ordinary combat keys then trigger the skill. In `main` today every enabled skill is active for all Sorcerers:

- `CE Guard` (`MB5 + Block`), `Outburst` (`MB5 + Block Zone`), `Thorns` (`MB5 + Block`), `Break Free` (`Dodge` in stun/knockdown), `Quick Legs` (cursed dash, side dodges, cursed sprint), `Cursed Jump` (with `Air Pushes` and `Jump at Enemy`), `Pierce` (`MB5 + Attack`), `Ricochet` (`MB5 + Arrow Parry`), `Rubble` + `Big Chunk` (`MB5 + Standing Special`), and off-by-default `Rebound`, `Borrowed Time`, `Redirect`.

## 3. Core reworks

### A. Splitting `QuickLegs` into three distinct tree nodes
`QuickLegs.java` and `CursedRun.java` already separate their internal checks; in the Point Well they become three independent nodes:
1. **`Cursed Sprint`** (`Run + MB5`, `15 CE`, `8 s` rest): `16`-block burst across open ground; ends on taking damage.
2. **`Cursed Dash Forward`** (`W + Alt + MB5`, `15 CE`): `1.6x` distance and `1.4x` speed aggressive gap-closer.
3. **`Cursed Side Dodges`** (`A/D + Alt + MB5`, `10 CE`): `1.7x` faster side/slant slips for instant counter-punishes, priced lower so `Brawler` and `Trickster` double-slips stay affordable.

### B. `Reflex Circle` / `Warding Ring` (replaces "Simple Domain")
Because `v0.1` has no barrier Domain Expansions (and avoids copied anime names), the floor-ring technique gets a clear combat role of its own (`30 CE`, `5-6 s`, `2.5-3` block glowing violet circle):
1. **360-degree auto-intercept:** Automatically parries the first melee strike or projectile that crosses the ring perimeter — **including blind-spot attacks from behind**.
2. **Contour cleanse:** Suppresses and clears negative effects while standing inside (witch/cave-spider poison, wither-skeleton wither, Cursed mob debuffs).

### C. `Cursed Mend` (Healing) and its four forms
- **Input & combat exit:** Started standing (`MB5 + MB4 + Special`, then hold `MB5` alone). Entering the **concentration wind-up pose** immediately puts the player into an **out-of-combat state**: combat stance drops, `Focus` and `Black Flash` gauge begin to decay, and passive `CE` refill pauses while spending.
- **Activation bar:** No HP is restored until a visible white concentration bar reaches `100%`. Releasing early or taking any hit cancels the wind-up or ongoing mend.
- **Four switchable forms (base + 3 variations in the book):**
  1. **Standard (base):** `~1.5 s` wind-up; slow walk in a white aura restoring `~2.0 HP/s` at `~12 CE/s`.
  2. **Surge (fast, expensive):** `~0.7 s` wind-up; emergency `~5.0 HP/s` burst burning `~25 CE/s`.
  3. **Lingering (slow, cheap):** `~2.0 s` wind-up; flat `~25 CE` upfront grants autonomous `~0.75 HP/s` over `12 s` (`9 HP` total, hands free; cancelled on the first hit taken).
  4. **Mend Ally:** `~1.5 s` wind-up; channels healing into an allied player or pet within `4` blocks ahead.

### D. `Cursed Bolt` — one ranged node, three tactical forms
Built strictly in the mod's raw cursed-energy visual language (dark violet floor seal + jagged black-violet energy tethers rather than metallic portals):
1. **Base — `Snap Bolt` (`10 CE`, `0.25 s` cast, `18` blocks):** Deals only `1-2 HP`, **guaranteed to interrupt enemy actions** (skeleton bow draw, witch potion, pillager/evoker cast) with a `0.5 s` stumble.
2. **Variation A — `Binding Chains` (`25 CE`, `0.6 s` charge, `12 s` rest):** On hit, a dark violet seal erupts under the enemy's feet and wraps them in **jagged cursed-energy chains**, rooting and silencing attacks for `2.5 s`. The first heavy bare-hand blow shatters the chains for **`+25%` bonus damage**.
3. **Variation B — `Tether Pull` (`20 CE`):** Turning the bolt into a cursed whip that **yanks the struck enemy straight into melee range** *(or pulls the Sorcerer toward an unmovable golem)*.

## 4. Critique fixes and variations

Code review of `energy/skills/` identified low-impact or punishing edge cases in PR #115's skills. Each gets a baseline fix plus switchable book Variations. **The column "Baseline fix" is built** (its numbers and edges: row 471); of the variations those of `Thorns` and `Pierce` (row 472), of `Outburst` and `Break Free` (row 473), of `Rebound` and `Borrowed Time` (row 474) and `Redirect`:

| Skill | Baseline fix | Switchable Variations |
|---|---|---|
| **`Thorns`** | Allow parries to land killing blows + add micro-flinch (removes the "invisible `0.8 HP` prick that pauses CE regen" feel) | • **Stored Pulse:** stores blocked damage and releases it as one stunning frontal blast on guard release / `Punish`.<br>• **Shock Slow:** `0` damage, chills attacker's swing & walk speed by `-35%` for `3 s`. |
| **`Pierce`** | Add `0.25 s` micro-flinch to splashed side enemies so they cannot swing uninterrupted through your wave | • **Crushing Touch:** single-target focus — `3x` guard/shield damage and `50%` armor ignore (`12 CE`).<br>• **Phantom Reach:** narrow `+2.5`-block forward air-fist projection. |
| **`Ricochet`** | Do **not** strip `Focus` gain on parry; reflect blaze/ghast fireballs & spit; prioritize **the shooter** over nearby zombies | • **Arrow Catch:** holds the shot in an orb at the shoulder (`5 s`); next punch fires it as a guard-piercing `2.5x` spear.<br>• **Scatter Deflect:** splits the shot into a 3-needle cone.<br>• **Redirect:** melee parry diverts the blow into an adjacent mob so the two quarrel for `4 s`. |
| **`Rubble`** | Allow yaw tracking before release; if a hit interrupts the `4 s` lift, drop the stone onto the attacker's feet with a stun instead of deleting `30 CE` for nothing | • **Big Chunk:** hyper-armor during final throw phase + `1.5x` damage (`30 + 15% CE`).<br>• **Shrapnel Kick:** fast `1.0 s` heel kick spraying 3 stone shards.<br>• **Raised Slab:** plants a `4 s` arrow-blocking stone cover that a punch launches forward. |
| **`Outburst`** | Widen post-block input window (`0.4 s -> 0.6 s`) and add energy damage (`25 + 20% CE`) | • **Implosion:** vacuum-pulls all surrounding enemies into one stunned heap in front of your fists.<br>• **Instant Pulse:** usable from block at any time without waiting for a blocked hit (`3` blocks, `14 s` rest). |
| **`Break Free`** | Allow mid-air recovery (`Air Recovery`) as well as ground stuns (`20 + 10% CE`) | • **Blast Escape:** shockwave knocks surrounding crowding mobs back `2.5` blocks (`40 s` rest).<br>• **Phantom Slip:** `0.8 s` entity-collision phasing to slip out of `1x1` corner body-blocks. |
| **`Rebound`** | Trigger only when `MB5` is active (stops involuntary `20 CE` drains in narrow mine tunnels) | • **Phantom Wall:** projects a flat mid-air violet seal behind a launched enemy so they bounce back **even in open fields**.<br>• **Wall Crush:** pins the enemy into the wall for `2x` impact damage and a `2.0 s` stun. |
| **`Borrowed Time`** | Trigger on **live shooters' arrows/tridents** as well as melee blows (lets you sprint/jump to the archer and earn your life back) | • **Any Blood Pays:** triggers on blasts/magic too; `5` hits on *any* nearby enemy clear the debt.<br>• **Debtor's Fury:** clock runs twice as fast (`5 s`), granting infinite stamina and `+40%` damage while owing. |

## 5. Eleven new skills

All eleven use existing combat inputs (`MB5` + action or passive trigger) with zero extra keybinds:

| Skill | Input & cost | Gameplay role in Minecraft + Epic Fight |
|---|---|---|
| **`Cursed Shroud`** | `MB5 + Sneak` (`0.8 s`, `25 CE`, `15 s` rest) | `100%` knockback immunity and **`-75%` damage from creeper blasts, magic & AoE** (protects leather-armored Sorcerers where block fails), converting absorbed damage into `Focus` |
| **`Heavy Ground`** | Landing with `MB5` (`20 CE`) | Leaves a `3.5`-block violet mire for `4 s`: enemies inside move `-50%` slower and **cannot jump** (shuts down leaping spiders and baby-zombie swarms) |
| **`Energy Surge`** | Quick `MB5 + MB4` (`4 s` rest) | Base: melts `25 CE -> +1 Focus cell`. *Variation:* burns `Focus cells -> CE` for emergency `Cursed Mend` or `Break Free` |
| **`Cursed Sense`** | Non-attack pulse (`10 CE`) | `3 s` silhouette pulse (`24` blocks) revealing cave ambushes through walls + directional trace toward the nearest **Cursed mob** (`64` blocks) for the stage-4 trial |
| **`Afterimage Feint`** | `MB5 + S + Alt` (`20 CE`, `12 s` rest) | Leaves a `2 s` violet decoy (reusing `client/fx/Afterimage`); mobs target it, and striking it bursts a `0.6 s` flinch |
| **`Living Bomb`** | Launching a target carrying `Second Impact` (`15 CE`) | Kicking/pushing a marked mob into a pack makes its delayed `Second Impact` detonate as a **group AoE stun wave** |
| **`Surface Stride`** | Sprinting across fluid with `MB5` (`2.5 CE/s`) | Condenses footing (`client/fx/LitSoles`): run and **perform full ground combos & specials on water**, plus one burn-free hop off lava |
| **`Wall Vault`** | `MB5 + Jump` mid-air beside a wall (`10 CE`) | Kicks off vertical cave/fortress walls upward or behind a foe; attacking mid-vault delivers a diagonal knockdown strike |
| **`Sky Hang`** | Airborne punches with `MB5` (`8 CE`/hit, max `3`) | Suspends fall gravity for `0.5 s` on both fighter and launched foe, enabling true air-juggle strings into an air special slam |
| **`Cursed Presence`** | Standing aura burst (`20 CE`, `20 s` rest) | `5`-block pressure wave (0 damage): **extinguishes a hissing creeper's fuse** and forces low-tier mobs to stumble back for `1.5 s` |
| **`Risk Vow`** | Tree passive (2 variations) | *No-Guard Vow:* disables block for `+35%` Black Flash, Focus & CE gain on dodges/hits. *Brink Vow:* below `35%` HP, `MB5` skills cost `-50% CE` with `+15%` attack speed |

## 6. Where the code is

- Registry & ownership check: `energy/skills/EnergySkill` (`has(player)` is the single door for the Point Well)
- Config & tuning: `core/config/EnergySkillsConfig`, `core/config/GuardConfig`, `energy/focus/CeModel`
- Reusable visuals already in `main`: `client/fx/Afterimage`, `client/fx/LitSoles`, `client/fx/ChargedLegs`, `client/hud/SkillRestsSign`
