# Low Sweep

Trickster. **Hidden since December 25, 2026.** [All unused moves](README.md)

## What it is

Down on his hands, the straight right leg goes once round and hits everybody close to him.

| | |
|---|---|
| Key | "Sneak" held with the special, after a hit of the ground series that landed |
| Damage | 1.8 punches to each enemy |
| Reach | 1.5 blocks in front of him, 2.0 behind |
| The enemy | Staggers, keeps his feet, slides 0.4 blocks |
| Block | Stopped, as a punch |
| Time | 0.25 s until the leg moves, 0.39 s round, free 0.15 s after a hit and 1 s after a miss |
| A miss | The leg pulls his hands away and he lies on his belly |

## What it was

- Drawn on December 23, one of three leaps the author picked for the movement keys. In the build since December 24 (`1960415`).
- On December 25 it got 0.3 blocks more reach (`b715c68`): "a slightly bigger zone". The hit box is bigger than the drawn foot, because hits push the enemies apart.
- Last commit with it in the game: `33da0bc`.
- Clips: [chase_b_low_circle](../../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill/chase_b_low_circle.json), [chase_b_low_circle_miss](../../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill/chase_b_low_circle_miss.json).
- Code: `SpecialMove.CHASE_LOW`, `SpecialHit.CHASE_LOW`, `SpecialPhases.CHASE_LOW`, `FoldingSpecials.sweep`. Roadmap questions 138, 139, 166 and 204.

## Why it was made

It was the only blow of his chase against a group: three zombies stand round you, and you want room. Nobody falls, so the series can go on.

## Why it was put aside

- He had nine specials; a player remembers four or five.
- The Spinning Top goes round as well, and a crowd is Powerhouse's work.
- Of the three it was the least clear to look at: two critics said so, because the leg is thin and low.

## How to bring it back

Take its line out of `combat/special/PutAside`. The key, the line in the book, the icon and the numbers in the config come back with it. The tests `ChaseRulesTest` and `PutAsideTest` name it and have to follow.
