# Foundation: data, checks, research and reviews

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**Player data, cursed energy, awakening, settings and the automatic checks are in `main` since December 19 to 26. Everything else stands on them.**

- [ ] Next: nothing to do here

## 2. What was done

| Work | What it gives | State |
|---|---|---|
| **M0 setup** | A green build, dev-only mods left out of the jar, rules for agents | `main` (#7, #8, #17, #19) |
| **M1 player data** | Saved progress, sync to the client, one settings file | `main` (#16 through #18) |
| **M2 energy** | Real fights are recognized, energy and Focus from fighting | `main` (#35) |
| **M3 Divergent Fist** | Second impact a second after the blow; steps Lag to Mastery | `main` (#36) |
| **M5 awakening** | Relic, cursed mobs, the way from Human to Sorcerer | `main` (#18, #20) |
| **M6 CE Guard** | The block | `main` (#28, #35) |
| **M7 book** | First version | `main` (#18) |
| **Checks on GitHub** | Build, static checks, a server with tests, a client | `main` (#21), extended in PR 115 |

Research and reviews:

| Work | Result |
|---|---|
| **Epic Fight guide** | How skills, movesets and damage work; the part for agents is in `docs/research/` |
| **Effects guide** | Particles, light, libraries; the mod went with its own code, not Lodestone |
| **Critics, three rounds** | Code and design read by independent agents; findings repaired in #25 to #27 and #40 |
| **Audit of closed pull requests** | #10 to #16: nothing was lost, their code came in through #18 |
| **Audit of #36** | Two promises were missing then: the timed hit (now in PR 115) and Hardcore (still open) |
| **Systems map** | How energy, Focus, steps and defense influence each other |
| **Code quality** | One home for each shared rule; done in #68, #69, #72 and #114 |
| **Codex** | Three study clips delivered; they are in `docs/archive/`. Other chats never delivered files, as far as the notes show |
| **Branch cleanup list** | 89 of 100 old branches could go; each can be made again from its commit |

## 3. How

- One step of the roadmap, one branch, one draft pull request; since December 25 one pull request for all
- The cloud cannot build the mod, so GitHub is the only compiler for these agents
- Each finding is written down with where it was seen and how sure it is

## 4. Not in the mod

| What | Why |
|---|---|
| Lodestone effects draft (26 Java files) | The effects were written anew; the draft is a reference in `docs/research/vfx/` |
| Spark meter | The author described the first steps differently |
| Control, Mastery and Maximum of energy | Left for a later release |
| Weapon Black Flash (step 4.5), CE Rush (step 6.2) | Not built |
| Python tools for textures and animations | Taken out of the repository on the author's wish; kept in the archive folder |

## 5. Open

- Three checks in the game open since M0 (`docs/agents/checks.md`, section 6)
- What the plan says next: [plan and design](plan-and-design.md)

## 6. Where the files are

| What | Where |
|---|---|
| Research | Epic Fight (`ef-sorcery/epicfight-research/`), effects (`ef-sorcery/vfx/README.md`) |
| Reviews | round 1 (`ef-sorcery/reviews/round-1.md`), round 2 (`ef-sorcery/reviews/round-2.md`), round 3 (`ef-sorcery/reviews/round-3.md`), closed pull requests (`ef-sorcery/reviews/closed-prs-audit.md`), code and structure (`ef-sorcery/reviews/code-arch-review-2026-12-20.md`), systems map (`ef-sorcery/reviews/systems-map-2026-12-24.md`), branches (`ef-sorcery/reviews/branch-cleanup-2026-12-25.md`) |
| Findings | links of the systems (`ef-sorcery/findings/systems-links.md`), code quality (`ef-sorcery/findings/code-quality.md`), audit of #36 (`ef-sorcery/findings/pr36-audit-and-old-prs.md`), test build (`ef-sorcery/findings/test-build.md`) |
| Codex | `ef-sorcery/codex/codex-status.md` |
| Old tools | `ef-sorcery/tools-archive/`, `ef-sorcery/removed-from-repo/` |
| Ideas for later | future ideas (`ef-sorcery/future-ideas.md`) |
