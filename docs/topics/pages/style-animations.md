# Animations of the four styles

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**The hits, specials and recoveries of all four styles were drawn for this mod and are in `main` or PR 115. Moves that were taken out have a page each in the repository's archive.**

- **Weak:** drawings were checked by scripts, critics and films. How they feel only the game can say
- [ ] Next: note every clip that looks wrong while playing PR 115, by style and move

## 2. What was done

| Style | Drawn | State |
|---|---|---|
| **Base** | Series of two straights, wide swing and side kick; Return Blow, Two-Hand Push, flying kick, axe kick, side roll with back kick, answer stance | `main`; answer stance in PR 115 |
| **Brawler** | Hooks, Final Blow, slide, counter stance with a hail of blows, rising uppercut, air kick, Liver Blow, rising knee | `main`; strengthened forms in PR 115 |
| **Powerhouse** | Heavy series, ground blow, dropkick, ram in three stages, Side Sweep, leap onto the head, Lariat | `main`; bigger Lariat in PR 115 |
| **Trickster** | A new style from scratch: leaps that go on after a landed hit, kicks from behind, spinning top, headbutt, clumsy recoveries | `main`; repairs in PR 115 |

Work on all styles at once:

| Work | Result | State |
|---|---|---|
| **Legs, arms, heads** | 113 of 198 clips had a fault, 91 repaired in the first round | `main` |
| **Balance** | After a blow the weight goes past the foot and is brought back | PR 115, `combat/fist/PauseBalance` |
| **Life in the pause** | He no longer freezes after a blow | `main`, `combat/fist/PauseMotion`, `BodySettles` |
| **Recoveries** | Rolls turn more slowly, a miss costs balance | `main` |
| **Body follows the blow** | Nine more moves drawn anew | PR 115 (`9e17796d`) |

## 3. How

1. Poses are written in Python, solved for legs and arms, and saved as Epic Fight clips
2. A film from the side and from the player's camera, old beside new
3. Scripts check joints, knees, steps, balance and the path of the head
4. A critic who did not draw it looks; then the author picks

Rules that came out of it: the chest travels with the limb; the head follows the blow; each step has a sense; hips over the standing foot.

## 4. Not in the mod

| What | Why |
|---|---|
| Moves that were hidden or taken out | Each has its page in `docs/archive/unused-moves/` |
| The Trickster going straight in **every** move (patch) | The author took it only for the kicks in the air |
| Powerhouse "with resolve" (patch) | A later drawing of all stances took its place |
| Strengthened uppercut with a second kick (patch) | Kept in reserve; other strengthened forms went in |
| Cartwheel with a lunge (patch) | The Cartwheel itself was set aside |

These four patches stand on old commits of December 25 and 26 and will not fit today's code.

## 5. Open

- Step 3.4 of the roadmap: the author looks at every bare-hand clip in the game
- `chase_b_storm` (Trickster) is still the deepest pose; worth a look

## 6. Where the files are

| What | Where |
|---|---|
| Findings | Base (`ef-sorcery/findings/base-new-series.md`), Brawler (`ef-sorcery/findings/itadori-hits.md`), Powerhouse (`ef-sorcery/findings/todo-hits.md`), Powerhouse in the air (`ef-sorcery/findings/todo-air.md`), Trickster (`ef-sorcery/findings/mahito-new-style.md`), `ef-sorcery/findings/limbs-and-heads.md`, `ef-sorcery/findings/balance.md`, life (`ef-sorcery/findings/animations-alive.md`), `ef-sorcery/findings/animation-critic.md` |
| How Epic Fight moves a character | study (`ef-sorcery/epicfight-research/animation-system.md`) |
| Clips, films, scripts | `ef-sorcery/animations-claude-*`, one folder for each style and job, each with a MANIFEST |
| Clip checks | `ef-sorcery/reviews/gate/clips/` |

Old names in the files: Itadori = Brawler, Todo = Powerhouse, Mahito = Trickster.
