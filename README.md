# Epic Fight: Sorcery

An addon for [Epic Fight](https://modrinth.com/mod/epic-fight) inspired by *Jujutsu Kaisen*: become a Sorcerer, fight bare-handed in one of four styles, and put cursed energy into your blows with **Divergent Fist**.

> [!NOTE]
> **Early development, working toward v0.1.** Bare-hand fighting is playable, see below. There is no release yet, and damage is not balanced. Expect things to change and break.

## What is it?

Epic Fight turns Minecraft combat into an action-game system with animated attacks, combos, dodges and weapon skills. **Epic Fight: Sorcery** builds on that system instead of replacing it: its moves use Epic Fight's own animations, skill slots and damage events, so sorcery is part of the melee fight.

## Playable now

- **Four fighting styles for bare hands:** Base guards and answers, Brawler is for duels, Powerhouse is slow and strong, Trickster is the most mobile. Each has its own hits, special moves, stance, walk and run.
- **Defense:** block, parry, dash and dodge, different in each style. A blocked or parried blow can be answered at once.
- **Divergent Fist:** a blow with energy lands a second time a moment later. Five steps to climb: Lag, Echo, Rhythm, Mastery and Black Flash.
- **Specials with Focus:** the energy key makes a special stronger, and most of them become another move with it.
- **Black Flash and the Zone:** a full gauge turns certain specials into a Black Flash, which opens the Zone for a few seconds. In it each style has a run special of its own.
- **Energy skills:** the skill key spends cursed energy on the move that begins: a wider zone attack, a stronger block, a held jump, a faster run, a chunk of the ground.
- **Becoming a Sorcerer:** choose it in the Sorcery book, or eat a Cursed Relic and win a close fight.
- **Cursed mobs**, the **Sorcery book**, which lists every move of your style, and an interface you can rearrange with F7.

Comes later: how energy and its skills grow, new Cursed mobs, the balance of damage.

## Planned for v0.1

v0.1 is a player-versus-environment (PvE) release with two paths, Sorcerer and Human.

| Feature | What it does |
|---|---|
| **Cursed energy (CE)** | Earned in real fights, not by standing still. Good fighting fills the Focus: blows that land, parries, dodges. A key puts the Focus into the next blow, and at the last step of a style into its specials too. A guard raised at the right moment parries |
| **Divergent Fist** | A Sorcerer's bare hands get their own moveset. A hit with energy lands twice: the punch, then a delayed cursed-energy impact. It grows through the steps of the style ladder, Lag, Echo, Rhythm and Mastery, one more impact per charge at each |
| **Black Flash and the Zone** | The gauge, the blow and the Zone are built. At Mastery the first Black Flash comes by itself, by a chance that rises with the fighting, and opens the last step. From then on varied blows that land, parries and dodged blows fill the gauge. While it is full, certain specials of the style land as a Black Flash, which opens the Zone: for a few seconds every blow is harder and a strengthened attack costs no Focus |
| **Cursed mobs and relics** | Rare cursed variants of hostile mobs, each dropping one Cursed Relic |
| **Awakening** | A Human who eats a relic and wins a close fight awakens as a Sorcerer |
| **Sorcery book** | One screen for your path, CE, fighting style and trials |

Progress comes from feats in real fights, so AFK farms earn nothing. Every number lives in a config file.

## Roadmap

| Milestone | Ships |
|---|---|
| M0 Finish setup | Clean repo, pre-coding checks, the repo set up for AI agents |
| M1 Foundation | Player data, sync, debug commands, config, first Black Flash effect |
| M2 Fight rules and CE | Combat tracker, feats, CE gain, Focus and charged hit |
| M3 Divergent Fist | Bare-hand moveset, delayed second impact, the four steps of the style ladder |
| M4 Black Flash and Zone | Gauge, Black Flash and Zone |
| M5 World and awakening | Cursed mobs, relics, the awakening |
| M6 CE moves and ladder | CE Guard, CE Rush; the stages Control, Mastery and Maximum of the technique ladder wait for a later release (roadmap question 95) |
| M7 Book and path choice | The Sorcery book screen |
| M8 Playtest and release | Balance, server checks, **v0.1** |

The short plan: [docs/plan/roadmap.md](docs/plan/roadmap.md). Every step in detail: [docs/plan/steps.md](docs/plan/steps.md). Everything else that is written down: [docs/](docs/README.md).

## How this project is built

This is a learning project, and since December 2026 it is built **with AI coding agents** (Claude Code) on purpose. Learning to direct them well is one of the project's goals.

- **Agents** research the Epic Fight API, write code and tests, and put them as commits onto the one open pull request.
- **The author** decides the design, reviews the pull request, builds it, tests it in game and merges it.
- **Nothing reaches `main`** without a pull request and a review.

The research the agents gathered is in [docs/research/](docs/research/README.md).

## Requirements

| Dependency | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.219 or newer |
| Epic Fight | 21.17.3 or newer (NeoForge build for 1.21.1) |
| Java (to build) | JDK 21 |

## Installation

There are no public releases yet. To try the addon, [build it from source](#building-from-source) and put the jar from `build/libs/` into your `mods` folder together with Epic Fight.

## Building from source

```bash
git clone https://github.com/NikKonakov/EF-Sorcery.git
cd EF-Sorcery
./gradlew build
```

On Windows, run `gradlew.bat build` instead. Gradle downloads NeoForge, Minecraft and Epic Fight on the first build, so it takes a while.

How to run it while developing, and where the code is: [docs/agents/code-map.md](docs/agents/code-map.md).

## History

The first version of this project (December 2024 to April 2025) targeted Forge 1.20.1: it had Cursed Energy and Black Flash mechanics, Divergent Fist skills with custom animations, and a Cursed Fists weapon. In July 2026 the project was restarted from scratch on NeoForge 1.21.1. In December 2026 the design was rewritten (Game Design v2) and the plan was rebuilt around working with AI agents. The old code is still in the git history, in the commits before *Restart the addon from scratch on NeoForge 1.21.1*.

## License

All Rights Reserved, as declared in `neoforge.mods.toml`.

## Credits

Built on [Epic Fight](https://modrinth.com/mod/epic-fight) and [NeoForge](https://neoforged.net/).
