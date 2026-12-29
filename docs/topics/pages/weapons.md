# Weapons for the fighting styles

As of: 2026-12-29

1. [Start here](#1-start-here): the state in one line
2. [In PR 115](#2-in-pr-115): seven series, switched off
3. [Only as patches](#3-only-as-patches): the one dagger and its wound
4. [Only drawn or designed](#4-only-drawn-or-designed): specials, energy, wear, tooltip
5. [How it was made](#5-how-it-was-made): drawing, checks, code
6. [Where the files are](#6-where-the-files-are): films, scripts, notes
7. [Open](#7-open): first steps after the release

## 1. Start here

**On hold until after the release, by the author's decision of Dec 27. Seven weapon series are in PR 115 and switched off; nothing has to be done now.**

- [ ] To look at them: F7, tab More, row "Weapons", "Weapon styles" on, as a Sorcerer in third person

The idea: each style has its own weapons and fights with them in its own way. With any other weapon it fights as Epic Fight has it. The fists stay the strongest, a weapon gives reach.

## 2. In PR 115

**A ground series and a stance for each weapon below. All checks were green at `0d737c9`; no word on them from the game yet.**

| Style | Weapon | Series |
|---|---|---|
| Brawler | one-handed sword | left straight, cut in reverse grip, kick out of the same turn |
| Powerhouse | greatsword | two heavy swings, the blade drags him along |
| Powerhouse | axe | down from the right shoulder, two-handed to the side, uppercut |
| Powerhouse | mace | two-handed to the side, poke with the butt, blow from above |
| Trickster | spear, trident | thrust, slash, deep thrust, slash from above |
| Trickster | long blade | cut upward, cut from the upper left, thrust and kick |
| Trickster | two daggers | right, left, kick, then a rush behind the enemy if the kick landed |
| Base | none of its own | Epic Fight's own moves with every weapon |

- **Unchanged:** the weapon's damage, speed, reach, sounds and block, and Epic Fight's hits out of a run and in the air
- **With the switch off** every weapon fights as Epic Fight has it. A server test holds that
- **Weak sides:** the axe turns in the hand on the way back, the greatsword is slow, he walks with Epic Fight's own walk

## 3. Only as patches

**Two commits are not in PR 115 and have never been built. Both sit on `0d737c9`.**

| Patch | What it does | On `113ce73` |
|---|---|---|
| `ef-sorcery/all-work/patches/weapons/0001-Brawler-with-one-dagger-a-series-of-his-own.patch` | straight, dagger in from above, tears it out. The author liked the film | Trial pick stops only at the old `docs/animations.md` |
| `ef-sorcery/all-work/patches/weapons/0002-The-one-dagger-opens-a-wound-that-bleeds.patch` | the last hit opens a wound: a slow loss of health that never kills, none on creatures without blood, two switches in F7 | Stops in about 15 files, because the packages moved. Needs the next free network version |

## 4. Only drawn or designed

**There is no code for any of this.**

| Part | State |
|---|---|
| Specials the author keeps: greatsword's push, long blade's trip, two daggers' throw | Films |
| Specials to draw anew: Brawler dagger and sword, Powerhouse axe (thrown and fetched, Kratos as the reference) and mace, Trickster spear | His wishes are read and written down, not confirmed. New films not drawn |
| Special key outside a series fills any weapon with energy; inside a series it gives the weapon's special | His rule. The move is not drawn |
| Wear: 1.5 times with an own weapon, 3 times with a foreign one, on each landed hit | Decided |
| A foreign weapon is weaker and slower, energy lifts a part of that | Idea taken, numbers are start values for the balance stage |
| Tooltip: "your equipped style supports this weapon", difference and penalties | Wish. The code has no penalties yet, so there is nothing true to show about them |

## 5. How it was made

**Drawn first, shown as films, corrected to his remarks, coded last.**

- **Drawing:** the weapon is drawn first and the body works against its weight; each hit starts where the one before ended
- **Checks:** the clip check for joints, feet, balance and grip, then critics who looked at the frames of the films. Some last repairs were seen by the author of the drawing only
- **Code:** a mixin on Epic Fight's weapon gives the style's series and stance in place of its own. Classes: `StyleWithWeapon`, `OwnWeapons`, `HeldKind`, `RushBehind`, `SorceryWeaponHits`, `WeaponCapabilityMixin`
- **Limit:** the game cannot be built in the workspace. Builds and server tests ran on GitHub

## 6. Where the files are

**Everything is in the channel's folder under `ef-sorcery/`; it is not in the repository.**

| What | Where |
|---|---|
| Design, all decisions, where to pick it up (section 19) | `next-pr/weapons/README.md` |
| What was found out about Epic Fight and drawing | `findings/weapons.md` |
| Films of the series as the game plays them | `next-pr/weapons/in-game/` |
| Films of the eight first specials | `next-pr/weapons/specials/` |
| Older films, by style and weapon | `next-pr/weapons/kinds/` |
| Drawing scripts, clip checks, helpers | `next-pr/weapons/source/` |

## 7. Open

**First steps after the release, in this order.**

- [ ] Ask the author which weapon animations he wants redone: he named none
- [ ] Get his yes to the reading of the five new specials, then draw them
- [ ] Draw the move that fills a weapon with energy
- [ ] Code: specials, wear, penalties; then the tooltip
- [ ] Fit the two patches to the new packages
- [ ] Balance: a weapon must stay below the fists
