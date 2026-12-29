# Round Them

Trickster. **Replaced on December 26, 2026.** [All unused moves](README.md)

## What it is

Past the enemy upside down on both hands, down behind him, and the heel into his back.

| | |
|---|---|
| Key | "Left" or "right" held with the special, after a hit of the ground series that landed |
| Damage | 2.1 punches |
| The enemy | Staggers, keeps his feet, slides 2 blocks to where Trickster came from |
| Block | Stopped, as a punch, when the enemy has turned in time |
| Time | 0.60 s until the heel lands, free 0.70 s after a hit and 0.90 s after a miss |
| A miss | One more turn on one foot, then he stands giddy and sways |

## What it was

- Drawn on December 23, one of three leaps the author picked for the movement keys. In the build since December 24 (`1960415`).
- On December 25 his miss became clumsy and his head followed the blow (`319bca4`), and on December 26 his legs bent less (`3c5b2b3`). That is the last commit with it in the game.
- Clips: [chase_b_round_right](clips/skill/chase_b_round_right.json), [chase_b_round_left](clips/skill/chase_b_round_left.json), and the misses [right](clips/skill/chase_b_round_right_miss.json) and [left](clips/skill/chase_b_round_left_miss.json).
- Code: `FoldingSpecials.round` in `3c5b2b3`. Roadmap questions 138, 139 and 208.

## Why it was made

He is the acrobat, and whoever is behind an enemy can hit him in the back.

## Why it was put aside

- The author, December 25: "it looks a little strange", like a move out of a crab style.
- It went round the enemy but gave nothing for it: a shield stopped it, and an enemy behind a shield was the one reason to go round.
- [The Kick from Behind](../../content/animations.md) took its key: one step, a turn away from the enemy, and the outer leg goes through the shield.

## How to bring it back

[Put the clips back](README.md#rules). Then `FoldingSpecials.round`, `ROUND_KICKED`, the numbers of `CHASE_ROUND` in `SpecialHit` and `SpecialPhases`, and `SpecialPaths.BEHIND_THE_ENEMY` from `3c5b2b3`. The turn is half a circle there, so the clip gets `TurnRound.Turn` with 180 degrees and the view from 0.45 to 0.75 s, as Trickster's dash round the enemy has (`SorceryDefense`). For a key of its own it needs a new `SpecialMove`.
