# Walk, run, jump and standing still

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**All four styles have their own stance, walk, run, crouch, jump, fall and landing. The first set is in `main`; the redrawn walks and runs are in PR 115.**

- **Weak:** the notes hold no word from the author on the newest walks and runs in the game
- [ ] Next: judge the runs first, then the walks. The walks are the weaker half

## 2. What was done

| Work | What the player sees | State |
|---|---|---|
| **Stance, walk, run per style** | Feet hold the floor at game speed | In `main` (#54, joined in #36) |
| **Crouch, crouched step, jump, fall, landing** | Own clip for each style; before, the arms fell out of the stance | In `main` (#36) |
| **Second drawing of the eight walks and runs** | No more squat in the run, one beat for each style, arms go with the legs | In PR 115 (`26519ea8`, `986b7dab`) |
| **Footsteps** | The sound falls when the foot does | In PR 115, `combat/stance/Footfalls` |
| **Hits out of a run** | Begin with the upper body of the new run | In PR 115 |
| **Fewer, longer steps in run-ups** | Eight clips: a real distance is a big step | In `main` (#36) |
| **Habits and the away stance** | He moves when left standing, after half a minute he rests | In `main`, 20 clips named `afk` |

## 3. How

1. Read how Epic Fight plays a walk: the clip runs at 1.16 times the walking speed
2. Fix the foot to a floor that moves at game speed, then add the character on top
3. Measure slide, knee, lean and steps with a script; then an independent critic looks
4. Film old beside new, the author picks, then the commit

Best rules found: draw the walk for 4.32 blocks a second and the run for 5.61. Swing the arm from the shoulder, half a loop apart.

## 4. Not in the mod

| What | Why |
|---|---|
| First smooth runs of PR 113 (closed) and the runs with "living legs" | The second drawing took their place |
| Four scenes for standing still | The habits and the away stance came instead |
| Walk sketches 2 and 3 of Base, B of the Brawler | The author picked 1 and A |

## 5. Open

- Six remarks of the critic on the second drawing were left open; four of them were for the author to decide
- With a speed effect the feet still slide

## 6. Where the files are

| What | Where |
|---|---|
| Findings | first set (`ef-sorcery/findings/locomotion.md`), Base's walk (`ef-sorcery/findings/base-walk.md`), second drawing and critic (`ef-sorcery/findings/walk-run-review.md`), crouch, jump, fall (`ef-sorcery/findings/standard-motions.md`), standing still (`ef-sorcery/findings/idle-scenes.md`) |
| Films, clips, scripts | first set (`ef-sorcery/animations-claude-locomotion/`), second drawing (`ef-sorcery/animations-walk-run-review/`), long steps (`ef-sorcery/animations-claude-legs/`), run-ups (`ef-sorcery/run-up-strides/`), away stance (`ef-sorcery/animations-claude-afk-2/`) |
