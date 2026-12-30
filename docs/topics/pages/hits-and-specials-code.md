# Hits and specials as code

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**The rules that make the drawn moves hit, stun, throw and flow into each other are in `main`. PR 115 adds the strengthened forms on top.**

- **Weak:** reach and timing were measured from clips and proved by server tests, not by feel
- [ ] Next: when a clip is redrawn, measure its line in `registry/SorceryStyleHits` again

## 2. What was done

| Work | What the player gets | State |
|---|---|---|
| **24 ordinary hits** | Four in a row, one out of a run, one in the air, for each style | `main`, `registry/SorceryStyleHits` |
| **Pause after a hit** | The struck pose stands about half a second; go on, special, block or dodge | `main`, `combat/fist/BlowPause` |
| **Specials per situation** | One key; standing, running, in the air, after a hit, to the side | `main`, `combat/special/SpecialRules`, `SpecialMove` |
| **Leaps of the Trickster** | A special that goes on from a landed hit | `main`, `combat/special/Chasing` |
| **Stuns that last** | Epic Fight lost the length of short stuns; repaired | `main`, `combat/rules/Stuns` |
| **Hit-stop** | Both stand still for a moment, longer for a heavier blow | `main`, `combat/hitstop/HitStop` |
| **Size of the hit boxes** | Can be changed for testing | `main`, `combat/fist/BlowBox` |
| **Specials described once** | One line for each move | `main` (#114) |

## 3. How

- Epic Fight's source was read first; where it stands in the way, the mod registers its own version
- Each rule has a plain test or a test in a running server
- The pull requests of each part (#50, #56, #60, #61, #63, #71, #80) were joined in #36

Three traps worth knowing: a hit on somebody lying down counts as blocked; a knockdown removes every push; a server test never sees the player travel.

## 4. Not in the mod

| What | Why |
|---|---|
| Grab, lift and slam, suplex | The author wants no grabs in this version |
| Three Kicks, Flying Knee, Ground Launch | Replaced; pages in `docs/archive/unused-moves/` |
| First version of Side Sweep | A sweep at 45 degrees took its place |

## 5. Open

- The three kinds of specials (opener, extender, ender) are explained in [moveset](moveset.md). After every extender the series goes on with hit 3: `SpecialCard.SERIES_GOES_ON_WITH`
- Damage waits for the balance stage

## 6. Where the files are

| What | Where |
|---|---|
| Findings | `ef-sorcery/findings/hits-in-the-mod.md`, `ef-sorcery/findings/specials-in-the-mod.md`, leaps (`ef-sorcery/findings/chase-in-the-mod.md`), stuns (`ef-sorcery/findings/hold-stun.md`), `ef-sorcery/findings/hit-stop.md`, stagger table (`ef-sorcery/findings/stagger-table.md`) |
| Proposals and rules | `ef-sorcery/specials/`, moves for the Trickster (`ef-sorcery/specials-mahito-ideas/`) |
| Drawings for the code | `ef-sorcery/shared/` |
