# Weapons for the fighting styles

As of: December 29, 2026. PR #115 is merged into `main` (`cce6eb79`). Decision [463](../../plan/decisions/401-500.md).

1. [Start here](#1-start-here): state and post-release timing
2. [What stands in main](#2-what-stands-in-main): seven disabled prototype series
3. [Approved redesign](#3-approved-redesign): style roster, `Cursed Imbue`, and Katana `Execution`
4. [Choreography and specials by style](#4-choreography-and-specials-by-style): all weapons
5. [Seven biomechanics laws](#5-seven-biomechanics-laws): mandatory rules for redrawn clips
6. [Where the files are](#6-where-the-files-are): code and external drafts

## 1. Start here

**On hold until after the `v0.1` release. Seven early weapon series sit in `main` (switched off behind F7 > More > "Weapon styles"), and the author has approved a full redesign of both the weapon roster and the animation rules (decision 463) because the early procedural clips felt stiff, froze mid-swing, and mixed filler punches/kicks into blade combos.**

- **Core balance rule:** Bare fists remain a Sorcerer's strongest carrier for Focus, Black Flash and the full special kit; a style weapon trades raw fist ceiling for reach, sweep arc, and one signature weapon special.

## 2. What stands in main

Classes: `combat/weapon/OwnWeapons`, `WeaponKind`, `HeldKind`, `StyleWithWeapon`, `RushBehind`, `registry/SorceryWeaponHits`, `mixin/WeaponCapabilityMixin`. With the F7 switch off, every weapon plays plain Epic Fight (verified by GameTest).

**Why the first seven series are scheduled for a full redraw:**
1. *Mid-swing statue freezes:* Blades stopped dead on the contact frame without follow-through so the next clip could start from a still pose, making heavy steel feel weightless.
2. *Filler punches and kicks:* `Brawler`'s 3-hit sword combo punched on hit 1, slashed once on hit 2, and kicked on hit 3.
3. *Broken edge alignment & stiff torsos:* Arms swung from the shoulder without hip/step lead, and `tool_R` twisted flat or backwards on recovery.
4. *Mismatched roster:* `Katana` and `Longsword` (`LONG_BLADE`) were assigned to `Trickster` instead of `Brawler`, `Dual Axes` did not exist, and `Trident` shared `Spear` with no hook identity.

## 3. Approved redesign

### A. Foreign weapons and `Base` (`DIVERGENT`)
- **`Base` (and any style holding a non-matching "foreign" weapon):** Uses Epic Fight's standard moveset with a Sorcerer penalty (**`-25%` damage, `-15%` attack speed, `3x` durability loss per hit** — raw unattuned energy strains unfamiliar steel), and Epic Fight's native weapon innate skill is locked.
- **Sole available special — `Cursed Imbue`:** Wiping the free hand along the flat of the blade (or spraying dense cursed-energy mist over the weapon) for `2` Focus cells (or `25 CE`), lasting `10 s`. While imbued, the damage and speed penalties are completely lifted and hits deal bonus cursed energy & guard damage.

### B. New `OwnWeapons` & `HeldKind` roster (`1.5x` wear, no speed/damage penalty)
- **`Brawler` (`STEP_IN` — explosive, hip-driven close blade combat):** `SWORD`, `KATANA` (`UCHIGATANA` and `TACHI` split out of `LONG_BLADE`), `LONGSWORD`.
- **`Powerhouse` (`BRACED` — crushing momentum and heavy iron):** `GREATSWORD`, `AXE`, `DUAL_AXES` (mainhand + offhand axes in `HeldKind`, mirroring `TWO_DAGGERS`), `MACE`.
- **`Trickster` (`FOLDING` — deceptive reach and fast light blades):** `DAGGER`, `TWO_DAGGERS`, `SPEAR`, `TRIDENT` (split from `SPEAR` for prong-catch mechanics).

## 4. Choreography and specials by style

### `Brawler`
1. **`Katana` (`Uchigatana / Tachi`):**
   - *4-hit series:* Whip-fast hip-driven cuts spraying a dense violet-blue trail of cursed energy off the blade edge.
   - *Signature special — **`Execution`** (inspired by Yuta / Phantom Parade choreography, rendered with dense cursed-energy spray and zero gore):*
     - *With Focus:* **3 rapid-fire slashes** in close -> **explosive straight-backed, upright-posture dash past the enemy with the katana drawn behind the back** -> delayed cross-slice burst behind the foe dealing **massive guard/shield-shattering damage** and a dark violet-crimson energy splash.
     - *Ordinary (no Focus):* Single upright dash-through slice with katana held behind the back for heavy guard damage.
2. **`One-Handed Sword` (`Sword`):** 4 advancing slashes (diagonal down, rising return, hilt check into spin cut, two-handed driving thrust). *Special:* **`Gutter Thrust`** — low spark-scraping rush along the floor into a rising guard-break slash.
3. **`Longsword`:** 3-4 athletic two-handed leverage figure-eights ending in an overhead cleave. *Special:* **`Pommel Shatter`** — shoulder & pommel bash to crack a shield open into a wide two-handed follow-up slash.

### `Powerhouse`
1. **`Greatsword`:** 3 heavy pendulum swings where the blade's momentum pulls the torso (overhead slam into the floor -> ripping upward drag through a crowd -> full `360`-degree horizontal sweep). *Special:* **`Dragging Plow`** — buries the blade in the ground and charges `5` blocks with hyper-armor, launching everyone in the furrow upward.
2. **`One-Handed Axe` (`Axe`):** 3 brutal edge-aligned chops (collarbone chop -> left palm bracing the poll for a horizontal guard-split -> two-handed overhead cleave). *Special:* **`Returning Cleaver`** — Kratos-style cursed axe throw that embeds in the target with a stun and yanks back into the hand on command, knocking foes down on the return path.
3. **`Dual Axes`:** 4 relentless berserker chops (right diagonal -> left cross -> simultaneous twin-axe rib "scissors" -> short hop into double overhead ground slam). *Special:* **`Crossed Cleave`** — crosses both axes to parry an incoming strike during wind-up, then rips outward in an X-blast that shatters shields.
4. **`Mace`:** 3 compact high-hitstop crushes (rib-shifting side smash -> haft/head gut check -> two-handed crater slam). *Special:* **`Crater Slam`** — `2.5`-block leap (amplifying 1.21.1 Mace fall scaling) into a seismic shockwave.

### `Trickster`
1. **`One Dagger` (`Dagger`):** 4 reverse-grip evasive slashes ending in a downward stab & side rip (inflicting a cursed bleed DoT). *Special:* **`Hamstring Slip`** — sliding step behind the enemy's back with a knee cut (`3 s` slow).
2. **`Two Daggers` (`Dual Daggers`):** 4 continuous twin-blade slashes ending in a shoulder-vault back-slice (no clumsy bare-foot kick). *Special:* **`Twin Throw & Blink`** — hurls both daggers to pin the target, dashing straight through with Focus to rip them back out.
3. **`Spear`:** 4 acrobatic shaft-sliding strikes (one-handed billiard max-range thrust -> butt-end & blade low sweep -> double rapid chest poke -> overhead helicopter sweep). *Special:* **`Pole Vault Kick`** — plants the spear to vault forward into a double drop-kick and springs back out to safe spear reach.
4. **`Trident`:** 3-4 prong-catching strikes whose final twist **hooks and pulls the enemy a step closer** (or strips a shield). *Special:* **`Skewer & Hurl`** — impales one target on the prongs and hurls them overhead behind the Trickster (or slams them into the floor).

## 5. Seven biomechanics laws

Every redrawn weapon clip must pass these seven rules before any Java wiring:

1. **Full Follow-Through (No Statue Freezes):** Never stop a weapon on the contact frame; slice completely through into a natural overshoot + weight-settle pose, chaining hit `N+1` smoothly along a figure-8 or pendulum arc.
2. **The Weapon Strikes (90-100% Real Weapon Hits):** Do not pad blade combos with bare punches and kicks.
3. **Strict Edge Alignment (`tool_R` / `tool_L`):** Cutting edges must stay aligned with the velocity vector through contact and keep ergonomic wrist rotation during recovery back to stance.
4. **Ground-Up Kinematic Chain:** Foot step (`root motion`) -> Pelvis/Hip rotation -> Torso twist -> Shoulder -> Elbow -> Wrist whip. Heavy weapons visibly pull the torso; light blades snap from compact hip turns.
5. **Consistent Grips Across All States:** Idle stance, ground series, sprint hit, air hit, and weapon special must share matching hand placement so two-handed grips never snap or clip through the chest.
6. **Cursed-Energy Aesthetics (No Gore):** Slash bursts (such as Katana `Execution`) use dense violet-blue or black-crimson cursed-energy spray, matching `AGENTS.md` and decision 422.
7. **One Weapon at a Time, 3-Angle Film First:** Render front `3/4`, side-profile (with blade arc trail), and top-down footwork GIFs for one weapon at a time (`Brawler` Katana and Sword first) and wait for the author's approval before coding the next.

## 6. Where the files are

- In this repository: `combat/weapon/`, `registry/SorceryWeaponHits.java`, `mixin/WeaponCapabilityMixin.java`
- External working drafts and earlier films: `ef-sorcery/next-pr/weapons/` and `ef-sorcery/findings/weapons.md`
