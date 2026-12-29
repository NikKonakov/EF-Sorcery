# The timed hit

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**Tap the energy key as the fist lands, and the energy of the blow comes at once and harder. It is in PR 115 and opens at Mastery.**

- **Weak:** the right window can only be found by playing. With lag it grows
- [ ] Next: try it with each style and say whether it is too easy or too hard

## 2. What was done

| Rule | Value | State |
|---|---|---|
| **Window** | From the touch, 0.15 s, longer by the ping up to 0.15 s | PR 115, `combat/divergent/TimedHit`, `TimedHitRules` |
| **Early tap** | 0.05 s before the touch counts too | PR 115 |
| **Miss** | For 0.5 s no other tap counts | PR 115 |
| **Tap or hold** | A tap is the timed hit; held, the energy goes on into the next leap or special | PR 115 |
| **Which blows** | Series, out of a run, in the air, counter. Not the attack zone and not the Punish | PR 115 |
| **Black Flash** | A timed hit fills its gauge. The timed last hit of a series can be one | PR 115 |

All numbers are settings: `core/config/TimedHitConfig`.

## 3. How

- Three documents named three different windows; one proposal settled it and the author took it
- A critic looked for ways to farm it; repairs followed
- Rules are plain Java; tests also run in the server (`TimedHitGameTests`)

## 4. Not in the mod

A golden glint that shows the window. The author wanted to see only the result.

## 5. Open

- The lengths, after playing
- Balance of its damage

## 6. Where the files are

| What | Where |
|---|---|
| Findings | timed hit (`ef-sorcery/findings/timed-hit.md`) |
| Proposal | timed hit (`ef-sorcery/next-pr/timed-hit/`) |
