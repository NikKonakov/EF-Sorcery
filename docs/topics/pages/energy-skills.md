# Skills of cursed energy: all the work

As of: December 29, 2026. PR 115 read at `531dd9ef`.

1. [Start here](#1-start-here): what is where, in short
2. [In PR 115](#2-in-pr-115): the skills one can play
3. [Repairs from play](#3-repairs-from-play): what changed after the author tried them
4. [Design for the next pull request](#4-design-for-the-next-pull-request): decided, no code
5. [Set aside](#5-set-aside): kept as ideas
6. [Films and drawings](#6-films-and-drawings): what exists to look at
7. [How it was made](#7-how-it-was-made): the way of work
8. [Open](#8-open): what waits
9. [Sources](#9-sources): pages with the details

Paths that begin with `findings/`, `energy-skills/`, `next-pr/` or `docs-drafts/` lie in the project's own folder and not in this repository. Paths of code are those of this repository.

## 1. Start here

**All written skills are in PR 115. Nothing is local, so there is no patch. The next step, from the higher jump to healing, is design only.**

| State | What |
|---|---|
| `main` | None of these skills yet. They come with PR 115 |
| PR 115 | The skill key, block with energy, eleven skills (three of them off), their page in the book, icons, test switches |
| Local only | Nothing |
| Design only | Cursed jump by the look, healing, variations, cursed bullet, Traces, Simple Domain, Flow control, closed Epic Fight skills |

- **Weak:** `531dd9ef` changed four of these skills. It is built and its tests are green at `57f99f33`, but nobody has played it
- [ ] Next: the author plays PR 115

## 2. In PR 115

**One key lights the energy, the ordinary keys then do the stronger thing. Every price is a share of the energy bar and a number in the settings.**

The skill key is mouse button 5. The Focus key, mouse button 4, is another thing.

| Skill | What the player does and gets | Price | Default |
|---|---|---|---|
| **Block with energy** | Skill key while blocking: energy pays for the blow, stamina only for the rest | As much as the stamina it saves | On |
| **Outburst** | The sweep out of the block reaches 4 blocks all round and throws everybody down. Rests 10 s | 45 % | On |
| **Thorns** | In the block a quarter of each blow goes back, after a parry half | 3 % a blow | On |
| **Breaking free** | Dodge key in a stun or on the floor: back on his feet. Rests 30 s | A third | On |
| **Cursed dash and dodges** | The dash goes 1.6 times as far; dodges aside are over sooner | 15 % | On |
| **Cursed sprint** | Skill key held on the run: faster for 16 blocks. Rests 8 s | 15 % | On |
| **Cursed jump** | Jump key held with the skill key: 3 to 6 blocks up. A fall from its own height does not hurt | Up to a quarter | On |
| **Two pushes off the air** | Jump again in the air: 1.2 blocks more each | A tenth each | On |
| **Jump at an enemy** | Charged jump while looking at one who stands higher, up to 6 blocks away: he lands there with a blow | As the jump | On |
| **Pierce** | An ordinary hit scratches up to three enemies beside the target, a fifth of the blow each | 1 % for each point of damage | On |
| **Ricochet** | Parried arrow: it flies into the nearest enemy in front | A tenth | On |
| **Rubble** | Special from standing: he tears out a block and throws it. Not for the Trickster | A third | On |
| **Rubble, big chunk** | The same with a slab | Half | Only by the test menu |
| **Rebound** | A thrown enemy comes back off a wall | A fifth | Off |
| **Borrowed Time** | A deadly blow leaves him standing; he pays it back with blows before the bar runs out | The bar is the clock, 10 s at most | Off |
| **Redirect** | A parry leads the blow into the enemy beside | A quarter | Off, an idea |

- **Why off:** Rebound and Borrowed Time pay by themselves. Energy must not leave without the player's decision, so they wait until skills can be chosen.
- **Rules for all:** a skill that was started goes on when the key comes up; one class says whom a blow or a skill may meet; one list holds all rests between two uses.
- **To try one:** F7, tab Skills. Each skill has a switch there, and its numbers are in F7 Config.

Where the code is, below `src/main/java/com/sorcery/epicfightsorcery/`:

| Part | Files |
|---|---|
| List of the skills: name, switch, price | `energy/skills/EnergySkill` |
| All numbers | `core/config/EnergySkillsConfig`, block: `core/config/GuardConfig` |
| One file or more for each skill | `energy/skills/`; plain rules without the game in the files ending in `Rules` and `State` |
| The skill key | `energy/skills/SkillKey` and its neighbours |
| Whom a blow may meet | `combat/rules/BlowTargets` |
| Page in the book | `progress/book/EnergyPage`, `client/book/EnergyView` |
| Windows with the rests | `client/hud/SkillWindow` |
| Clips | Resources, `animmodels/animations/biped/skill/energy_b_*.json`, twelve |
| Tests | Plain ones: `src/test/`, the same packages. In the game: `src/gametest/`, `EnergySkillGameTests`, `CursedJumpGameTests`, `CursedRunGameTests`, `RicochetGameTests`, `RubbleGameTests`, `AirPushGameTests`, `JumpAtEnemyGameTests`, `BlowTargetGameTests` |

## 3. Repairs from play

**The author played on December 27; most of the second half of this work answers what he saw.**

| What he met | What it is now |
|---|---|
| Arrows too easy to parry | The parry window for arrows is half as long as for blows; with the skill key as long |
| Energy did not pay for the block | It does |
| No quick dash once the sprint was on | Dash, dodges and sprint work together; the sprint starts after a quarter of a second of held key |
| Sprint ended by time | It ends by distance |
| No cursed dodge forward and aside | It is there, in all styles |
| Small and big jump looked alike | 3 blocks at once, 6 at full charge |
| A slime filled the debt of Borrowed Time in a moment | One enemy adds one blow a second at most |
| No sign when a skill comes back | An icon for each skill that rests |

After `ee40dd22`, in `531dd9ef` (another agent's work; all checks green at `57f99f33`):

- Rebound: an arrow, a trident or thorns no longer send an enemy back off a wall.
- Borrowed Time: the debt ends also when the one it is owed to is a player.
- Cursed sprint: a later blow with the same clip pierces again.
- Ricochet: the hit of a returned trident counts as the player's.

## 4. Design for the next pull request

**Decided by the author on December 28, no code. The tree of growth comes first, these follow it.**

| Design | What is decided | Page |
|---|---|---|
| **Cursed jump** | For everybody. Stage 2: up only. Stage 3: a level look flies about 9 blocks ahead, a look up flies 6 up. Stage 4: the two pushes | `findings/cursed-jump-variants.md` |
| **Its leaves** | 8 blocks behind stage 3, a third push behind stage 4 (proposal) | The same |
| **Movement pick** | Cursed dash forward or cursed sprint. The dodge aside is for everybody | `findings/epic-fight-books-and-the-fall.md` |
| **Other picks** | Thorns or Breaking free; Ricochet or Simple Domain; Rubble or cursed bullet; Borrowed Time or Rebound | `findings/progression.md` |
| **Changing a pick or a variation** | Costs experience, outside a fight | The same |
| **Healing** | Skill key, Focus key and special together; a bar fills; then only the skill key. He walks slower in a white aura, and a blow ends it. May begin in a fight; the Focus drains. Healing others: later | `findings/healing-and-variations.md` |
| **Variations of a skill** | A second form beside the tree's pick, first Rubble's big chunk | The same |
| **Closed Epic Fight skills** | Meteor Slam, Revelation, Demolition Leap and Phantom Ascent are not for a Sorcerer | `findings/epic-fight-books-and-the-fall.md` |
| **Traces, Simple Domain, Flow control** | Taken, one form of each | `findings/energy-skills-original.md`, section 35 |
| **Block with energy** | Once raised it stays up at least 0.8 s | `findings/epic-fight-books-and-the-fall.md`, section 9 |

- The closed skills are the exception in this list: their code is in PR 115 (row 431), made with the check of the whole pull request and not with this work.
- **One clip, many distances:** the jump's own clip was tried in drawings. It looks right up to about 10 blocks, so a new height is a new number and no new drawing.
- **Weak side of the jump by look:** in a fight one looks level, so the usual jump flies past the enemy. A word over the charge bar says so before the key is let go.

## 5. Set aside

| Idea | State | Where |
|---|---|---|
| Nature of energy: stone, wind, fire, electric | After the release | `findings/energy-nature.md` |
| Redirect | In the code, switched off | `docs/archive/unused-moves/redirect.md` |
| Raw energy as a shot; Flow control as a plain discount | Not taken | `findings/energy-skills-original.md`, sections 34 and 35 |
| First set of nine skills of December 25, with three old patches | Replaced by today's skills | `energy-skills/README.md`, `energy-skills/patches/` |

## 6. Films and drawings

**They show the plan, drawn outside the game. Where the code was repaired later, the game differs.**

| What | Where |
|---|---|
| Redirect, Rebound, Borrowed Time, Rubble, Pierce, Ricochet, first cursed jump | `energy-skills/original/`, numbered 1 to 9 |
| Cursed jump by the look, newest | `energy-skills/jump-variants/jump-by-look-ru.gif` |
| One clip on ten distances | `energy-skills/jump-variants/one-clip-many-distances.png` |
| Three clips redrawn, before and after | `energy-skills/clip-repairs-dec28/` |
| Energy page of the book | `energy-skills/page/one-screen.png` |
| Scripts that draw them | The `drawing/` folder beside each |

## 7. How it was made

1. **Idea with its weak sides first,** compared with Epic Fight's own skills so that none does the same.
2. **A film** before any code when the look matters. One critic reads it.
3. **The author's yes.**
4. **Code in small parts:** plain rules with plain tests, then the part that touches the game with tests in the game. Every number is a setting, every skill has a switch.
5. **A critic on the code,** repairs, then the push into the shared pull request. This work could not be compiled where it was written, so the automatic checks are its first build.

The old patches in `energy-skills/build/` are only a record. The commits are in PR 115, the first ones joined into one commit.

## 8. Open

For the author:

- [ ] Healing: first the main form alone, or all forms at once
- [ ] A variation beside the pick, or in its place
- [ ] How fast the Focus drains outside a fight (best seen in the game)
- [ ] Whether a push off the air stops the fall. He can try it: F7, Skills, "Push stops fall"
- [ ] Cursed bullet: whether to film it
- [ ] Whether a skill book opens a stronger form at once

For whoever works on the code:

- [ ] With Epic Fight's shoulder camera the jump at an enemy goes by where the body looks, not the camera (read, not tried). One repair for both jumps, in the next pull request
- [ ] All prices are first guesses, for the balance stage
- [ ] Nobody has tried these skills with two players

## 9. Sources

- The whole history with every decision: `findings/energy-skills-original.md`
- First comparison with Epic Fight's skills: `findings/energy-skills.md`, `findings/energy-uses.md`
- Critics: `findings/energy-skills-critic.md`, `energy-skills/original/films-critic.md`
- Decisions in the repository: `docs/plan/decisions/301-400.md`, `docs/plan/decisions/401-500.md`
- All pages of design: `findings/README.md`
