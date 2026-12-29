# Block, parry, dash and dodge

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**Each style has its own block, parry, dash, dodges and answers out of the block. All of it is in `main`; PR 115 made dash and dodges longer and added the perfect dodge.**

- [ ] Next: in the game, judge the length of the dodge and whether a late dodge feels fair

## 2. What was done

| Work | What the player gets | State |
|---|---|---|
| **CE Guard** | A bare-handed block with crossed arms, paid by Focus, then stamina | `main`, `combat/guard/CeGuardSkill` |
| **Parry** | A block in the last moment stuns the attacker and fills the Focus | `main` |
| **Block per style** | Four guards, two for each arm position | `main`, `registry/SorceryDefense` |
| **Punish** | A click after a blocked blow answers at once | `main` |
| **Attack zone** | Block let go with the attack key: a sweep all round | `main` |
| **Dash and dodges per style** | Forward, back, aside and slanting; the Trickster has two in a row | `main`, `combat/defense/` |
| **Shots in the block** | A parried or blocked arrow has its own picture | `main` |
| **Locked slots** | Epic Fight's block and dodge give way to the mod's own and come back for a Human | `main`, `combat/guard/SorcererSkills` |
| **Perfect dodge, longer dash** | A dodge in the last moment gives itself back | PR 115, see [moveset](moveset.md) |

## 3. How

1. Eight sets were proposed, two for each style; the author picked
2. Every clip was filmed old beside new
3. Rules are plain Java with tests; the sounds came from the [sounds](sounds.md) work

## 4. Not in the mod

| What | Why |
|---|---|
| Redirect as a style's block | Kept as an idea, `docs/archive/unused-moves/redirect.md` |
| First Zone clips that swept only the front | A full turn took their place |
| An earlier version of the full turn, only as a patch | The one in the mod is newer |

## 5. Open

- "A blow after a block is stronger" for Base: no decision (question 74)
- One stun after another from several enemies: no protection yet (question 426)

## 6. Where the files are

| What | Where |
|---|---|
| Findings | `ef-sorcery/findings/defense-moves.md`, parry and locked slots (`ef-sorcery/findings/parry.md`), skills by path (`ef-sorcery/findings/skills-by-path.md`) |
| Proposal, films, clips | `ef-sorcery/defense/` |
