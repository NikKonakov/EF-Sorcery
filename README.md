# Epic Fight: Sorcery

An addon for [Epic Fight](https://modrinth.com/mod/epic-fight) on Minecraft 1.21.1, inspired by *Jujutsu Kaisen*. You become a Sorcerer, fight with bare hands in one of four styles, and put cursed energy into your blows.

> [!NOTE]
> There is no release yet, and damage is not balanced.

## The idea

**Hand-to-hand sorcery inside Epic Fight's own fight: you grow stronger by fighting well.**

Epic Fight turns Minecraft combat into an action game with animated attacks, combos, dodges and guards. Sorcery adds a second layer to exactly that fight. Cursed energy is no spell bar beside the melee: it goes into the punch you are throwing.

## Why

- **The fight must never stop for energy.** In many games every ability costs mana, so players step aside to recharge. Here the energy for your blows, the Focus, fills only from fighting well: blows that land, parries, dodged blows. The way to more energy is to stay in the fight.
- **It builds on Epic Fight instead of replacing it.** The moves use Epic Fight's animations, skill slots and damage, so they work together with its block, dodge and stamina.
- **Fists first.** A Sorcerer pays for his energy: armor heavier than leather weakens it.
- **Everything is told in the game.** The Sorcery book lists every move of your style and what to do next. No wiki is needed.

## What it is

- **Two paths.** Everybody starts as a Human, which is plain Epic Fight. A Sorcerer gets strong fists and cursed energy. You choose in the Sorcery book, or you eat a Cursed Relic and then win a close fight at half your health or less.
- **Four fighting styles for bare hands.** Each has its own stance, walk, run, series of hits, special moves, block and dodges.

  | Style | In one line | Good | Weak |
  |---|---|---|---|
  | Base | Guards, then answers | Even against all | Best at nothing |
  | Brawler | Fast, relentless | In a duel | In a crowd |
  | Powerhouse | The strongest; slow and wide | In a crowd | In a chase |
  | Trickster | The most mobile; dodges twice | At dodging | Weak protection |

- **Divergent Fist.** A blow with energy lands a second time a moment later, and that second impact stuns.
- **Special moves.** One key, about thirty moves. Which one comes depends on what you are doing: standing, running, in the air, right after a hit, holding a direction.
- **Strengthened specials.** With energy most specials become another move: Final Blow becomes Piercing Blow, which bursts out of the enemy's back.
- **Black Flash and the Zone.** At a full gauge certain specials land as a Black Flash. It opens the Zone for a few seconds, in which you hit harder and each style has a special of its own.
- **Skills of cursed energy.** A second key spends the big energy bar on the move that begins: a block that costs no stamina, a jump you charge, a stone torn out of the ground, a parried arrow sent back.
- **Cursed mobs.** Rare cursed zombies, husks, skeletons and spiders. Each drops one Cursed Relic.

## How it plays

| Key | What it does |
|---|---|
| Epic Fight's attack and skill keys | Hits of the series, and the special moves |
| Mouse button 4 | Energy key. Tap: the next blow carries energy. Hold: every blow does, as long as the Focus lasts |
| Mouse button 5 | Skill key. Hold it, and the move that begins uses a skill of cursed energy |
| H | The Sorcery book |
| 0 | The empty slot beside the hotbar, for bare hands |
| F7 | Move, size or hide every part of the interface |

All keys can be changed under Options > Controls.

You have two bars. The **Focus** is small and fills only while you fight well; the energy key spends it on blows. **Cursed energy** is the large pool; the skill key spends it.

A style grows in five steps: Lag, Echo, Rhythm, Mastery, Black Flash. Each of the first four lets a full Focus pay for one more strengthened attack. At Rhythm you choose your style, at Mastery your specials start to carry energy, and the last step opens the Black Flash.

## Examples

**A series into a special (Brawler).** You land two punches and press the special key while holding left or right. That is the Liver Blow: you go round the enemy and hook under the ribs. The enemy stays bent over, so your series goes on. After the fourth punch the special key gives the Rising Uppercut, which throws the enemy up and ends the series. Hold the energy key, and as long as your Focus lasts every punch lands a second time a moment later.

**A parry and an answer (any style).** Raise your guard just as a zombie swings. That is a parry: the blow is turned aside and your Focus grows. Click now, and your series starts at once; press the special key instead, and you get your style's counter.

**Black Flash and the Zone.** Once you have reached the last step, varied blows, parries and dodged blows fill a gauge. When it is full, lightning stands in the corners of the screen. Now land a strong special with the energy key held, for example the Brawler's Final Blow. The picture stands still for a moment, the enemy flies, and the Zone opens. For the next seconds your blows are harder, ordinary attacks with energy cost no Focus, and without the energy key your special out of a run becomes the Zone special of your style. A few seconds later the next Black Flash is ready, up to four in one Zone.

## Requirements

| | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.219 or newer |
| Epic Fight | 21.17.3 or newer |

To try it, build it from source with JDK 21 (`./gradlew build`, on Windows `gradlew.bat build`) and put the jar from `build/libs/` into your `mods` folder together with Epic Fight.

How to run it while developing, and where the code is: [docs/agents/code-map.md](docs/agents/code-map.md).

## Credits

Built on [Epic Fight](https://modrinth.com/mod/epic-fight) and [NeoForge](https://neoforged.net/).
