# Damage in the settings

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**Every damage number stands in the settings, once for each balance profile. It is in `main`. The full balance specification (`2 -> 4 -> 6` Focus magazine, hybrid CE, stamina & dodge relief, and `BALANCED` / `CANON` profiles) is in [balance.md](balance.md) (decisions 452 to 455).**

- **Weak:** the numbers in code today are start values until [balance.md](balance.md) is built
- [ ] Next: implement the 5 commits of [balance.md](balance.md)

## 2. What was done

| Work | What it gives | State |
|---|---|---|
| **One number for each blow** | Hits, specials and counters: `profile.<name>.damage.<style>` | `main`, `core/config/DamageKey`, `combat/fist/OrdinaryHit`, `combat/special/SpecialHit` |
| **Balance profile** | Balanced and Canon can be played, switched on F7 (tab Config) or with `/sorcery config profile`; a profile names only what differs | `main`, `core/config/BalanceProfile` |
| **Who is struck, how is he** | A line for the tester: stunned, guard broken, health | `main`, `dev/testui/EnemyWatch` |
| **Settings by subject** | One class for each subject | `main` (#114), more in PR 115 |

## 3. How

- All damage was followed through the mod and Epic Fight; two hidden factors of Epic Fight were found (1.1 out of a run, 1.5 in the air) and written into the settings
- The start values give the same damage as before
- Tests prove that each blow reads its own number

## 4. Not in the mod

**The Hardcore profile (stamina and precise hits) is planned and not built.** It comes with the balance stage.

## 5. Open

- Real balance, with the author playing
- After a change of start values an old settings file keeps the old numbers

## 6. Where the files are

| What | Where |
|---|---|
| Findings | `ef-sorcery/findings/damage-config.md` |
| Bars of the four styles | how they are measured (`ef-sorcery/style-choice/how-the-bars-are-measured.md`) |
