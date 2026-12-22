# EF:Sorcery roadmap

As of Dec 15, 2026 for the plan; step status is in the status tables of `docs/roadmap-v0.1.md` (sections 4, 5, 6, 9, 10 and 11). The short plan for v0.1 and how the work is done. Every step in detail, with its code, done-criteria and in-game test: [docs/roadmap-v0.1.md](docs/roadmap-v0.1.md). The live copy of that plan is a Claude Doc; the file in `docs/` is a snapshot.

1. [Start here](#start-here): the plan in one line and next steps
2. [How we work with AI](#how-we-work-with-ai): who does what
3. [The step loop](#the-step-loop): one step from brief to merge
4. [Milestones and AI skills](#milestones-and-ai-skills): what ships, what you learn
5. [Known traps](#known-traps): bugs and API traps not to repeat
6. [Parking lot](#parking-lot): ideas after v0.1

Replaces the plan of 18 Nov 2026 (M0 to M4, "type the code yourself"), which is still in the git history.

## Start here

**v0.1 is built with AI agents: they write each milestone as one pull request, step by step, and you decide, review, test in game and merge. Each milestone also trains one skill of working with AI.**

- [ ] Play main in game with the checklist in the description of PR #18
- [ ] Bring your local December edits into main; the README and ROADMAP rewrite (PR #3) is merged (10 min)
- [ ] `git pull`, `./gradlew build`, then step 3.4: play each Divergent Fist clip (1 to 2 h)
- [x] Step 0.3: set up the repo for agents, so every later pull request is built automatically. In main through #4, #5, #6 and #21
- [x] Step 0.1. In main through #7 and #18

## How we work with AI

**Agents do the typing and the reading; you own the decisions, the review and the game.**

| Who | Does |
|---|---|
| **You** | Decide design and scope, answer open questions, approve each brief, review each pull request, build and test in game, merge |
| **Agents** | Research the Epic Fight API, write code, tests and docs on a branch, open a pull request, fix CI failures and review comments, draft assets |
| **CI** (from step 0.3) | Builds and runs the tests on every pull request, so "unbuilt" stops being true |

What always stays yours:

- **Design calls.** The design doc and the open questions are yours; an agent proposes options, you pick.
- **The game.** Agents can't play Minecraft. Every "Test on your PC" check is yours.
- **Merging.** Nothing reaches `main` without your review. Uploads and releases are yours too.
- **Understanding.** Before you merge, you can say in two sentences what the pull request changes and why. If you can't, ask the agent to explain until you can.

Where agents run:

| Place | Good for | Limit |
|---|---|---|
| Local Claude Code session in the repo | Code steps: it can run `./gradlew build` and the tests | Needs your PC on |
| Cloud agents in Claude | Research, docs, assets, code drafts | Can't build Minecraft mods; CI fills that gap |

## The step loop

**One step from the detailed roadmap is one brief and one session. Since Dec 20 the steps of a milestone share one branch and one pull request, and you look at it and test it once, when the milestone is whole.**

1. **Brief.** Copy the step's row from `docs/roadmap-v0.1.md`: goal, code and APIs, done when, test. Add anything you decided since. (5 min)
2. **Agent works.** It writes the code and tests on the milestone's branch and keeps its pull request up to date. It never pushes to `main`.
3. **CI checks.** A red build goes back to the agent. (From step 0.3.)
4. **You review.** Does it do the step and nothing more? Is there a line you can't explain? Ask about it.
5. **You test in game,** once the whole milestone is ready. Run the pull request's "Test on your PC" list.
6. **You merge and tick the steps.** Add one line to `docs/ai-notes.md` on what worked or didn't with the agent.

If a step doesn't fit one session, split it before the agent starts. If an agent's pull request grows past its milestone, ask for it to be split.

## Milestones and AI skills

**Nine milestones, about 43 sessions (estimate); each milestone practices one AI skill, so the learning comes with the work.**

| Milestone | Ships | AI skill practiced | Sessions |
|---|---|---|---|
| M0 Finish setup | Clean repo, pre-coding checks, repo set up for agents | **Set up the workspace:** `CLAUDE.md`, a CI build on every pull request, a review checklist | 3 |
| M1 Foundation | Player data, sync, debug commands, config, first Black Flash effect | **Write a good brief:** goal, limits, done-criteria, test | 5 |
| M2 Fight rules and CE | Combat tracker, feats, CE gain, Buffer and charged hit | **Tests as guardrails:** the agent writes tests first; you read the tests before the code | 7 |
| M3 Divergent Fist | Bare-hand moveset, delayed second impact, Spark stage | **Review a diff:** use the checklist and ask about every unclear line | 4 |
| M4 Black Flash and Zone | Flow meter, Black Flash, Zone and timing ring | **Debug with an agent:** reproduce, share logs, test one cause at a time | 6 |
| M5 World and awakening | Cursed mobs, relics, the awakening | **Run agents in parallel:** separate branches for mobs, loot and items, then choose the merge order | 6 |
| M6 CE moves and ladder | CE Guard, CE Rush, Control, Mastery, Maximum | **Design with AI:** ask for 2 or 3 options, pick one, write the decision down | 5 |
| M7 Book and path choice | The Sorcery book screen | **Iterate with screenshots:** show the agent what you see, change one thing at a time | 4 |
| M8 Playtest and release | Balance, server checks, **v0.1** | **Automate the boring part:** changelog and release files from merged pull requests | 3 |

The milestone order and every step stay as in [docs/roadmap-v0.1.md](docs/roadmap-v0.1.md). Black Flash comes early (M4), right after Divergent Fist, because the debug command lets you play as a Sorcerer before the awakening exists.

## Known traps

**Agents repeat old mistakes unless they are written down; step 0.3 copies this list into `CLAUDE.md`.**

From the first version's code (commit `11f7412`):

- CE was saved under `cursed_energy` but loaded from `cursed_energy_capacity`, so it reset to 0 after a reload.
- The respawn copy skipped the sorcerer flag, so a sorcerer stopped being one after death.
- Regeneration ran in the level tick, once per loaded dimension each second: 3 times as often as meant in vanilla.

From reading Epic Fight 21.17.3:

- `setModifiedDamage` on damage events is never read. Use `attachDamageModifier`.
- Skill slot enum names need a prefix like `SORCERY_TECHNIQUE`; the docs' `PASSIVE4` example now crashes.
- Keep CE out of Epic Fight's skill data: it is cleared on unequip and never saved.
- Global loot modifiers go in `data/neoforge/loot_modifiers/`, not `data/forge/`.
- Never ship Epic Fight's animation files or edits of them.

## Parking lot

**Nothing here is cut; each idea waits until after v0.1.**

| Idea | Why it waits |
|---|---|
| Heavenly Restriction path | Shown but locked in the v0.1 book |
| Player-versus-player (PvP) balance | v0.1 is PvE only |
| Combat music | Dropped from the first release (decided Dec 14) |
| Port to Minecraft 26.x | Decide after v0.1, when Epic Fight for 26.x ships |
