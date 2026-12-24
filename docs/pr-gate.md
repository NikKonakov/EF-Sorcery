# The gate before a pull request reaches the author

As of: 2026-12-24

1. [Start here](#1-start-here): the rule and the order
2. [The five checks](#2-the-five-checks): what has to be shown
3. [Systems to go through](#3-systems-to-go-through): for check 3
4. [Joined builds](#4-joined-builds): the standard check before he plays
5. [Verdict](#5-verdict): pass, back, or a question to the author
6. [The report](#6-the-report): one page for each pull request
7. [What the gate cannot prove](#7-what-the-gate-cannot-prove): left for the game
8. [Sources](#8-sources): the author's words

Related: [AGENTS.md](../AGENTS.md) (rules of the code), [ci.md](ci.md) (the automatic checks)

## 1. Start here

**No pull request reaches the author before an agent that did not write it has passed it on all five checks.**

- [ ] The agent that wrote it finishes: the three checks are green, the description is filled in, the pull request is still a draft
- [ ] Another agent, the gate, goes through the five checks on that exact commit and writes a report
- [ ] A fault goes back to the agent that wrote it. The gate looks at the repaired commit again
- [ ] On a pass the agent that wrote it marks the pull request ready, and the author is told
- [ ] When several pull requests go into one test build, the joined commit gets the standard check of [section 4](#4-joined-builds) before the author plays it

A new commit after a pass needs a new look at what changed. A pass is not a merge: merging stays the author's word. With no second agent at hand the pull request stays a draft and says "Not gated".

## 2. The five checks

**Each check needs evidence: a test, a file and line, a measurement or a picture. "Looks fine" is none.**

| # | Check | What has to be shown |
|---|---|---|
| 1 | Green | `build`, `static-checks` and `server-start` are green on this commit, and it merges cleanly into its target |
| 2 | Works | Every promise of the task and the description has its place in the code and a test that fails without it. A rule of play has a GameTest. A clip or a screen has a picture drawn from the files in the pull request |
| 3 | Works together | Each system it touches is named, with what should happen and where the code does it (section 3) |
| 4 | No obvious bugs | The usual traps below were looked for |
| 5 | Structure and reuse | It follows `AGENTS.md`, and nothing is a second copy of what the mod already has |

**Usual traps, check 4**

- It works for one fighting style and is forgotten for the others
- Another player, death, leaving the world, or a change of style in the middle of a move
- A state that begins and never ends: a slow walk, a held pose, a locked key
- Client code reached from the server. A packet field that is written and not read
- A fixed text or number where the real value could be read
- Two clips that the game joins without a blend: the last picture of one has to be the first of the other. Changing one of them means measuring the cut again
- The known traps in `AGENTS.md`

**Questions, check 5**

1. Does the mod already have a class that does this? Search for what it does, not only for its name.
2. Do two features need the same thing? Then there is one type for it, and both use it.
3. Is a list written by hand that the rules could give? Then it is a second copy, also when a test compares the two.
4. Can the next style, move or screen come in as one more entry, without copying a class?
5. Does each shared type have a second user, now or in the plan? One made just in case is a fault too.

**A clip is looked at, not only measured.** Play it in a loop from the player's camera, behind the back, at game speed, and write down what you saw apart from what you measured. Numbers find faults; they do not show that a movement looks right. On 2026-12-24 a walk passed every number and the author rejected it at first sight.

**Try to break it.** Change the rule in a copy, or take the feature out, and see whether a test turns red. A test that stays green proves nothing.

## 3. Systems to go through

**Write a line for each system the change touches, and "not touched" for the rest.**

- **Fight:** the four fighting styles, ordinary hits, specials, dash, block and parry, hit-stop, stuns and pushes
- **Energy:** steps from Lag to Mastery, cursed energy, Focus, second impact
- **Screen:** bars, book, keys, fight log, test panel
- **World:** mobs, relic, saved data, death, other players

What each pair should do is listed in the project files, `ef-sorcery/reviews/gate/expected-interactions.md`. A session that cannot read them takes it from the code and its tests.

## 4. Joined builds

**Every joined build gets check 1 and these four parts on the joined commit, before the author plays it.** Passes of the single pull requests do not replace them.

| Part | What is checked | How |
|---|---|---|
| Animations | No joint twists, nobody floats, no strong jiggling | The clip check over **every clip in play in all four styles**, not only the changed ones. Then look, looped and from the player's camera, at each changed clip and at the stance, walk and run of each style |
| Pause after a hit | After each ordinary hit the struck pose stands for 0.5 real seconds, and out of it the player can hit on, start a special at every style step, dodge and block. Endlag is another thing: the price of a special that missed, in which he cannot move | A table, blow by blow, at each style's own attack speed, also with the forward key held: Epic Fight by itself lets walking replace the clip at once |
| Posture | Nobody slouches | The posture limit of the same clip check, and the same look at stance, walk and run |
| Systems together | Each system notices when another one changes | Every "Must" row of the table named in section 3 that the build touches, and always the pass over a change of style below |

The clip check is `clips/check.py` and `clips/look.py` in the project files, `ef-sorcery/reviews/gate/`.

**The pass over a change of style.** Change the style in the middle of play, to each of the four, and follow the change into each of these:

1. Hits, stance, walk and run
2. The special, and its icon in the slot
3. The bars: energy, Focus, step, number of punches
4. The book: its title, the Style page and the guide to the moves
5. What stays: energy, Focus and the step
6. What was still running: a chase, a late hit, a held block
7. The same after a death and after joining the world again

A new command, key or screen that changes a state goes through the same pass.

**What stops the build**

| Fault | What happens |
|---|---|
| New in this build | It stops the build |
| Named by the author before, and this build says it is repaired, or it has come back | It stops the build |
| Named by the author before, not touched by this build, and its repair is in another open pull request | On the list with that pull request, and the author is told before he plays |
| Known before the build, and not named by him | It goes on a list in the report with its owner, and stops nothing |

What the author accepted is no fault. It is written down with the date, and the limit stays as it is.

## 5. Verdict

**One serious fault sends the pull request back.**

| Verdict | When | What happens |
|---|---|---|
| Pass | All five checks have evidence | It is marked ready and the author is told |
| Back | A promise is not met, a player can meet the bug, two systems contradict each other, or something exists twice | The agent that wrote it repairs it, the gate looks again |
| Author decides | The fault is really a design question | One question to him, with a recommended answer |

- Small remarks, such as names and comments, are listed and stop nothing.
- After two rounds that did not solve it, the author is told what is stuck.
- The gate repairs nothing itself, so that nobody checks his own work.

## 6. The report

**One page for each pull request, `pr-<number>.md`, in the project files under `ef-sorcery/reviews/gate/`. Nothing is posted on GitHub in the author's name.**

1. Pull request, commit, date, and the verdict in one bold line
2. The five checks, each with its result and its evidence
3. The systems of section 3
4. Faults: file and line, what a player would see, how to repair it, who does it
5. What the author tries in the game, five steps at most
6. What was run, what was only read, what was not checked

## 7. What the gate cannot prove

**No agent plays the game.** How a move feels, whether an animation looks alive, balance, and what only shows on a real screen or beside other mods stay with the author. The report names them and never calls them checked.

## 8. Sources

- The author, 2026-12-24: before he looks at a pull request, all of its functions work, its parts work together as intended, there are no obvious bugs, and the code follows the guides and the structure and can be reused. No full duplicates; what can be reused gets a fitting type of its own.
- The author, 2026-12-24, on joined builds: check all joints, they must not twist, the character must not float or jiggle too much; check that he does not slouch; check that the systems work with each other, as the interface once did not change with the style. After every blow the attack stands still for a moment, so that the player can go on with the combo, dodge or block; later the same day: 0.5 seconds after an ordinary hit, and endlag only as the price of a missed special.
- The first two reports, on #65 and #66, gave the trap about clips and the question about lists written by hand.
