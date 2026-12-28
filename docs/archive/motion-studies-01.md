# Motion Studies 01

The record of the only delivery from outside so far, taken in on Dec 19, 2026. How a delivery comes in is in [codex-intake.md](../agents/codex-intake.md); "step 6" and "option 2" are the ones of that page. The clips are not in the mod any more.

## The delivery

**Motion Studies 01, three clips, taken in as lab clips for viewing only. It predates the density and size limits and is over both.**

| Clip id | What it is | Length | Hit window in code (first guess) | Striking joint | Root |
|---|---|---|---|---|---|
| `biped/lab/folding_reach` | Long left reach out of a coil | 0.95 s | 0.40 to 0.60 s | Left hand | Returns to its start; sways up to 0.26 blocks on the way |
| `biped/lab/braced_sweep` | Wide right swing over a planted left leg | 1.20 s | 0.52 to 0.70 s | Right hand | Returns to its start; sways up to 0.18 blocks on the way |
| `biped/lab/step_in_cross` | Short right straight with a step | 0.50 s | 0.20 to 0.28 s | Right hand | Ends 0.32 blocks forward |

**Out of the mod since Dec 25:** the three files are in [unused-moves](unused-moves/study-clips.md), which says how to put one back. Until then each one played with a command, in a world with cheats on:

```
/epicfight animator play @s epicfight_sorcery:biped/lab/step_in_cross
```

Before you run it:

1. Switch to Epic Fight battle mode (key R by default). In mining mode Epic Fight draws the plain Minecraft player, so the clip may not show.
2. Switch to third person (F5). In first person only the arms show.
3. Stand near a mob only if you want to see the hit. The clips deal real damage.

What to look at in game:

| Look at | Good | If not |
|---|---|---|
| Feet | On the ground through the whole clip | Note "feet sink" or "feet float" with the clip id |
| Facing | The strike goes where the player looks | Note the direction it goes instead |
| Start and end | No jump when the clip starts from idle and returns to it | Note which end jumps |
| Sliding | The player stays in place in the reach and the sweep | Open F3 and watch X and Z. A slide of about 0.2 blocks and back is the Root sway from the table above; note it for Codex |
| Hit moment | Hit sound when the fist is out | Note the clip id and whether the sound was early or late. The gameplay side moves the window in `SorceryAnimations.java` |

Record of delivery 01:

| Item | Value |
|---|---|
| Archive | `EF-Sorcery-Motion-Studies-01.zip`, 4,553,544 bytes, sha256 `817d83919ab6af35f07a02f8277af7923930df696b44f67031cb90abb5d09834` |
| Received | 2026-12-19, dropped in the project chat by the author (option 2). The archive does not name the chat that made it |
| Base it was made against | `main` at `1f964b4`, by the archive's own `checks/format.json` |
| Files | 23. Taken in: the three clips under `studies/`. Not taken in: `README.md`, `Three-Movement-Studies.md`, `requirements.txt`, `SHA256SUMS.txt`, `src/check.py`, `src/draw.py`, `src/motion.py`, `src/phone.py`, `src/proof.py`, `src/rig.py`, `src/depth.cpp`, six files under `checks/`, three preview videos under `media/` |
| Manifest | None; the delivery predates this document. Its `README.md` served as one |
| Origin statement in the archive | Yes. `README.md`: "These are three original motion studies on one anonymous mannequin." and "No sequence was traced or measured from the linked video." The design sheet repeats it: "no copied likenesses, poses traced from footage or extracted assets" |
| Reference the archive names | Official stills of an animated series, for the feel of three fighting styles. The README says foot placement, weight transfer and timing are its own choices |
| Register row | Most likely the "three signature probes" of the register's row on animation prototypes: the design sheet ties the three studies to that row's three references. Not confirmed by Codex |
| Changed on the way in | Text layout only, by `tools/clean_animations.py`. Parsed as JSON, each committed file is equal to the delivered one |

Hashes, delivered and committed:

| Clip | sha256 as delivered (`studies/`) | sha256 as committed (`biped/lab/`, now `docs/archive/unused-moves/clips/lab/`) |
|---|---|---|
| `folding_reach.json` | `6085f6eafce10332202bbb2cc18dd5980dee49bdc31652a034778be948a196d8` | `5ae119e9db57e2225c06973442942e131c84468e277bbeea0853098a03c697ae` |
| `braced_sweep.json` | `98bef56a5bdfc7adeb2ac23867759e3ec78951a2fea887b1c7774a0694ae6363` | `eda4fa942f2cdf0814ca02b126089d6a2028658c416df91802e660e3e3399840` |
| `step_in_cross.json` | `247658102c0175f4397ed252190d82b25f264b6ccf9ce782faaecbdaf6540328` | `d3d19a3aaeeca3afac11bb4b25f978f6d218590ec3a93ab9391188f0e49df0e2` |

The two columns differ because the cleaner changed line breaks and spacing. From delivery 02 on Codex runs the cleaner before packing, and the two hashes are equal.

## Details and sources

- **Numbers in the log:** printed by `python3 -I tools/intake/check_delivery.py measure` on the three committed clips. Feet: lowest point 0.000 blocks in all three. Fist reach in front of the hips: 1.13 blocks (left, at 0.48 s), 0.83 (right, at 0.59 s), 0.97 (right, at 0.24 s).
- **Hit windows:** the time the striking fist is within 15% of its largest forward reach is 0.42 to 0.60 s, 0.57 to 0.62 s and 0.22 to 0.28 s. The windows in code are a little wider on purpose. For the sweep the window covers the time the fist crosses the body.
- **Over the limits:** the three clips hold 180 keys per second and take 354, 445 and 187 KB, about 1 MB together. Step 6 reports five problems for them: density in all three, size in two. They stay as delivered until Codex sends them again at 60 keys per second, or the author asks for thinning here.
- **How the measuring works:** a matrix-format clip stores each joint's full pose relative to its parent, so the script multiplies the poses down the skeleton and needs no file of Epic Fight. The lower-leg length (0.375 blocks) and the joint tree are written into the script.
- **Independent check:** review round 3 compared every frame of the three clips with 396 reference clips of Epic Fight and of this mod and found no match, also not mirrored or retimed. It cannot rule out a motion traced from video.
- **Not checked:** the clips were never loaded by the game. Blending with other clips, collisions and how the motion reads on a player skin are open.
- **Sources:** Epic Fight source, branch 1.21.1, <https://github.com/Epic-Fight/epicfight/tree/1.21.1>; format notes in [research/notes/r8-anim-format.md](../research/notes/r8-anim-format.md).
