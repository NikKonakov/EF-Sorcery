# Taking in work made outside the repo

As of: 2026-12-20

1. [Start here](#1-start-here): the path, the default, your next steps
2. [How a delivery reaches main](#2-how-a-delivery-reaches-main): three ways, one default
3. [Layout of a delivery](#3-layout-of-a-delivery): the folder tree to follow
4. [Names and ids](#4-names-and-ids): rules for clips, sounds, particles
5. [Checks before a pull request](#5-checks-before-a-pull-request): what must pass
6. [Intake log](#6-intake-log): what has been taken in so far
7. [Details and sources](#7-details-and-sources): how the numbers were measured

Related: [agent-coordination.md](agent-coordination.md) (who owns what), [animations.md](animations.md) (the Divergent Fist clips), [AGENTS.md](../AGENTS.md) (rules for every agent).

## 1. Start here

**A delivery mirrors the repo's folder tree, carries a manifest, and enters main only through a draft pull request that the author tests in game and merges.**

This file is for the presentation agent (Codex), which makes animations, effects and sound outside GitHub, and for the agent that brings its files in. It is a proposal until the author merges it.

Default path: Codex pushes one branch per area (section 2, option 1).

- [ ] Author: pick the delivery path in section 2
- [ ] Author: watch the three lab clips in game (section 6, about 10 minutes)
- [ ] Codex: pack the next delivery as section 3 says

## 2. How a delivery reaches main

**Default: option 1. Until Codex can push, option 2 works for clips and textures.**

| Option | How | Good | Catch |
|---|---|---|---|
| 1. Codex pushes a branch (default) | Codex gets write access to this repo and pushes `codex/<area>-<nn>`. A gameplay agent checks it and opens the draft pull request | No hand copying. One branch per area, as the author planned | The author has to grant the access. Turn on "require a pull request and a green Build" for `main` first |
| 2. Archive in the project chat | Codex packs an archive. The author drops it in the project chat. A gameplay agent checks it and opens the draft pull request | Works today. Used for Motion Studies 01 | The chat may refuse archives, audio and video. Then send the files inside one by one |
| 3. Archive on the author's PC | The author saves the archive in a folder next to the repo. An agent session on that PC checks it and pushes the branch | Works for audio too | Not tried yet. Needs working `git push` on the PC |

In every option the same rules hold:

- One delivery covers one area: animations, or sound, or particles, or a Java prototype.
- Nothing is merged by an agent. The author merges after the in-game test.
- A delivery starts from the current `main`. Name the base commit in the manifest.

## 3. Layout of a delivery

**The `assets/` folder of a delivery is copied into `src/main/resources/assets/` unchanged, so it must already use the final paths.**

```
<area>-<nn>/                          for example animations-02
├── MANIFEST.md                       what this is, see below
├── SHA256SUMS.txt                    one line per file
├── assets/epicfight_sorcery/         files the game loads, final paths
│   ├── animmodels/animations/biped/<group>/<clip>.json
│   ├── sounds/<feature>/<event>.ogg
│   ├── sounds.json                   only the new entries
│   ├── particles/<name>.json
│   └── textures/particle/<name>.png
├── java/                             optional prototype code, never built as delivered
├── preview/                          videos and pictures for the author, not shipped
└── source/                           generator scripts, kept for reference, not run here
```

`MANIFEST.md` answers, in this order:

| Item | Content |
|---|---|
| Origin | Chat title and id, date, base commit of `main` |
| Files | Path, what it is, sha256 |
| Timing row for each clip | Striking joint, hit window start and end in seconds, root travel in blocks, loop or one-shot |
| Checked | Which checks ran and their result |
| Not checked | What nobody has seen yet, for example "not loaded in game" |
| Origin of the material | Every asset is original. For any sample or library: its name, link and licence |
| Requests to the gameplay side | Events or ids this delivery needs (section 4, last row) |

## 4. Names and ids

**Every id is in the `epicfight_sorcery` namespace, lowercase, and names a style or a feature, never a character or a franchise.**

| Thing | Rule | Example |
|---|---|---|
| Any file name | Only `a-z 0-9 _ . -`. Minecraft refuses anything else | `braced_sweep.json` |
| Character names | Not in ids or file names. Use a style name | `loose`, `planted`, `compact` |
| Clip folder | `biped/lab` = not reviewed, plays only by command. `biped/combat` = combo, dash, air. `biped/skill` = skill moves. `biped/living` = idle and movement | `biped/lab/step_in_cross` |
| Clip name | `<style>_<move>`. Combo hits are `<style>_auto_1` to `_auto_4`, then `<style>_dash`, `<style>_air` | `divergent_fist_auto_1` |
| Clip content | The 20 biped joints by their exact names, `Root` first, times in seconds and ascending, scale 1. Epic Fight's own clips and edits of them stay out | section 5 |
| Clip format | Matrix format is accepted. The attributes format is preferred for clips meant to ship, because it holds only the clip's own offsets | `"format": "attributes"` |
| Clip density | 60 keys per second at most for clips meant to ship | 0.5 s clip: 31 keys |
| Sound file | `sounds/<feature>/<event>.ogg`, OGG Vorbis, mono, 44.1 kHz. Variants end in `_1`, `_2` | `sounds/black_flash/impact_1.ogg` |
| Sound event id | `<feature>.<event>`, listed in `sounds.json` with a subtitle key | `black_flash.impact` |
| Particle | `particles/<name>.json` plus `textures/particle/<name>.png`. The name starts with the feature | `black_flash_bolt`, `ce_ember` |
| Java prototype | Package `com.sorcery.epicfightsorcery`. Delivered under `java/`; the gameplay side ports it | `java/.../client/HitStop.java` |
| Events | The server decides, the client draws. Effects react to events the gameplay side sends. A new event is proposed in the manifest and agreed before code | `black_flash_fx`, `zone_state` |

The two events that exist as reference code today (`docs/research/vfx/`, not built yet):

| Event | Fields | Sent when |
|---|---|---|
| `black_flash_fx` | attacker id, target id, position x y z, random seed | The server confirms a Black Flash hit |
| `zone_state` | entity id, active yes or no | Zone starts or ends for an entity |

## 5. Checks before a pull request

**The agent that brings a delivery in runs these; a delivery that fails one goes back with the reason.**

| Check | How | Pass |
|---|---|---|
| Files are what the manifest says | `sha256sum -c SHA256SUMS.txt` | All OK |
| Nothing is run | Scripts under `source/` and `java/` are read, never executed | n/a |
| Clip shape | `python3 tools/clean_animations.py --check <folder>` | "clean", or only "reformatted" before the cleaner is run |
| Clip against the real skeleton | Decode with `tools/anim-synth/synth_anim.py roundtrip` and Epic Fight's `biped.json` | Feet end at ground height, fists move toward the front (−Z) |
| File size | No file over 5 MB | n/a |
| Origin | The manifest states the origin of every asset | No franchise art or audio, no Epic Fight files |
| Build | The pull request's Build check | Green |
| In game | The author runs the steps in the pull request | His call |

## 6. Intake log

**One delivery so far: Motion Studies 01, three clips, taken in as lab clips for viewing only.**

| Clip id | What it is | Length | Hit window (first guess) | Striking joint | Root travel |
|---|---|---|---|---|---|
| `biped/lab/folding_reach` | Long left reach out of a coil | 0.95 s | 0.40 to 0.60 s | Left hand | none |
| `biped/lab/braced_sweep` | Wide right swing over a planted left leg | 1.20 s | 0.52 to 0.70 s | Right hand | none |
| `biped/lab/step_in_cross` | Short right straight with a step | 0.50 s | 0.20 to 0.28 s | Right hand | 0.32 blocks forward |

No moveset uses these clips. Each one plays only with a command:

```
/epicfight animator play @s epicfight_sorcery:biped/lab/step_in_cross
```

What to look at in game:

| Look at | Good | If not |
|---|---|---|
| Feet | On the ground through the whole clip | Report "feet sink" or "feet float" with the clip name |
| Facing | The strike goes where the player looks | Report the direction it goes instead |
| Start and end | No jump when the clip starts from idle and returns to it | Report which end jumps |
| Hit moment | Hit sound when the fist is out | Change the numbers in `SorceryAnimations.java`; the order is antic, hit start, hit end, recovery |

## 7. Details and sources

- **Delivery:** `EF-Sorcery-Motion-Studies-01.zip`, checkpoint 01 of the presentation agent. Its `SHA256SUMS.txt` matched all 23 files.
- **Changed on the way in:** only the text layout of the three JSON files, by `tools/clean_animations.py`. The numbers are equal to the delivered files.
- **Delivered hashes:** `folding_reach.json` 6085f6ea…, `braced_sweep.json` 98bef56a…, `step_in_cross.json` 24765810….
- **Offline checks done:** 20 joints, `Root` first, ascending times, matrix format. Decoded against Epic Fight 21.17.3's `biped.json`: the round trip differs by about 0.000002 blocks, the feet end at height 0.0, the fists reach 0.83 to 1.13 blocks in front of the hips.
- **Hit windows:** the time the fist is within 15% of its largest forward reach, read from that decode. For the sweep, the time the fist crosses the body.
- **Not checked:** the clips were never loaded by the game. Blending with other clips, collisions and how the motion reads on a player skin are open.
- **Size:** the clips hold 180 keys per second and take about 1 MB together. Thin or remove them before a release.
- **Format note:** the clips are in matrix format, like the Divergent Fist clips already in main.
- **Sources:** Epic Fight source, branch 1.21.1, <https://github.com/Epic-Fight/epicfight/tree/1.21.1>; format notes in [research/notes/r8-anim-format.md](research/notes/r8-anim-format.md).
