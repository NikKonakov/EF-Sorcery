# Taking in work made outside the repo

As of: 2026-12-20; this note 2026-12-26

**Only for a delivery from outside.** Since 2026-12-23 the Claude agents draw the clips inside the repo, and that work follows [agent-coordination.md](agent-coordination.md), section 3. Where this page says "reserved paths", the paths of that section are meant.

1. [Start here](#1-start-here): what is in force, what is still open
2. [How a delivery reaches main](#2-how-a-delivery-reaches-main): three ways, none chosen yet
3. [Layout of a delivery](#3-layout-of-a-delivery): the folder tree and the manifest
4. [Names and ids](#4-names-and-ids): rules for clips, sounds, particles
5. [Checks before a pull request](#5-checks-before-a-pull-request): eight steps, in order
6. [What an intake pull request may touch](#6-what-an-intake-pull-request-may-touch): the one exception to the reserved paths
7. [After intake](#7-after-intake): fixes, feedback, leaving the lab
8. [Intake log](#8-intake-log): what has been taken in so far
9. [Details and sources](#9-details-and-sources): how the numbers were measured

Related: [agent-coordination.md](agent-coordination.md) (where things are, the clips' paths), [animations.md](animations.md) (the Divergent Fist clips), [AGENTS.md](../AGENTS.md) (rules for every agent).

## 1. Start here

**The layout, the id rules and the checks are in force. The delivery path is not chosen yet: the archive path (option 2) is in use, and Codex pushing its own branch (option 1) needs the author's decision and a protected `main` first.**

This file is for the presentation agent (Codex), which makes animations, effects and sound outside GitHub, and for the agent that brings its files in.

- [ ] Author: watch the three lab clips in game (section 8, about 10 minutes)
- [ ] Author: pick the delivery path (section 2). Until then option 2 stays
- [ ] Codex: pack the next delivery as sections 3 and 4 say

## 2. How a delivery reaches main

**No path is chosen yet. Option 2 is the one in use; option 1 is the suggestion for later.**

| Option | How | Good | Catch |
|---|---|---|---|
| 1. Codex pushes a branch (suggested, not decided) | Codex gets write access to this repo and pushes `codex/<area>-<nn>`. A gameplay agent checks it and brings it in as one commit on the open pull request's branch | No hand copying. One branch per area | Another vendor's agent can then write to the repo. The author decides this, and first turns on "require a pull request and a green Build" for `main` |
| 2. Archive in the project chat (in use) | Codex packs an archive. The author drops it in the project chat. A gameplay agent checks it and brings it in as one commit on the open pull request's branch | Works today. Used for Motion Studies 01 | The chat may refuse archives, audio and video. Then send the files inside one by one |
| 3. Archive on the author's PC | The author saves the archive in a folder next to the repo. An agent session on that PC checks it and pushes the branch | Works for audio too | Not tried yet. Needs working `git push` on the PC |

In every option the same rules hold:

- One delivery covers one area: animations, or sound, or particles, or a Java prototype. Since 2026-12-22 particles and textures are made by the Claude agents and since 2026-12-23 sound too (`docs/agent-coordination.md`), so a new delivery is animations; the particle and sound rules below stay for a pack the author hands over as a reference.
- Nothing is merged by an agent. The author merges after the in-game test.
- A delivery starts from the current `main`, files included: Codex takes the copy in `main` as its starting point, not its own older copy. The manifest names the base commit.

With option 1 the branch may change only files at the paths of section 3 and its own manifest, saved as `docs/deliveries/<area>-<nn>.md`. Previews are attached to the pull request, not committed.

## 3. Layout of a delivery

**The `assets/` folder of a delivery already uses the final paths. Its files are copied only after the path check of section 5 has listed each one as new or replacing.**

```
<area>-<nn>/                          for example animations-02
├── MANIFEST.md                       what this is, see below
├── SHA256SUMS.txt                    one line per file
├── assets/epicfight_sorcery/         files the game loads, final paths, nothing else
│   ├── animmodels/animations/biped/<group>/<clip>.json
│   ├── sounds/<feature>/<event>.ogg
│   ├── sounds.json                   only the new entries
│   ├── particles/<name>.json
│   └── textures/particle/<name>.png
├── java/                             optional prototype code, never built as delivered
├── preview/                          videos and pictures for the author, not shipped
└── source/                           generator scripts, kept for reference, not run here
```

Not in `assets/`: `lang/` files, files of another namespace such as `assets/minecraft/`, and anything outside the tree above. New text keys, for example sound subtitles, are listed in the manifest; the gameplay side adds them to `en_us.json`.

`MANIFEST.md` answers, in this order:

| Item | Content |
|---|---|
| Source | Chat title and id, date, base commit of `main` |
| Files | Path, what it is, sha256. Each file is marked **new** or **replaces** a file in `main` |
| Timing row for each clip | Striking joint, hit window start and end in seconds, root travel in blocks, loop or one-shot |
| Replaced clips | For each: what changed in length and in the moment of the hit |
| Checked | Which checks ran and their result |
| Not checked | What nobody has seen yet, for example "not loaded in game" |
| Origin statement | One sentence per asset group on how it was made. It states: made from scratch, not traced from footage, not taken from a motion, sound or texture library. For anything that is from a library: its name, link and licence |
| Requests to the gameplay side | Events, ids or text keys this delivery needs (section 4, last row) |

Before packing, Codex runs `python3 tools/clean_animations.py` on its clips. Then the bytes in the archive are the bytes that get committed, and the hashes can be compared.

## 4. Names and ids

**Every id is in the `epicfight_sorcery` namespace, lowercase, and names a style or a feature, never a character or a franchise.**

| Thing | Rule | Example |
|---|---|---|
| Any file name | Only `a-z 0-9 _ . -`. Minecraft refuses anything else | `braced_sweep.json` |
| Character names | Not in ids or file names. Use a style name | `loose`, `planted`, `compact` |
| Clip folder | `biped/lab` = not reviewed, plays only by command. `biped/combat` = combo, dash, air. `biped/skill` = skill moves. `biped/living` = idle and movement | `biped/lab/step_in_cross` |
| Clip name | `<style>_<move>`. Combo hits are `<style>_auto_1` to `_auto_4`, then `<style>_dash`, `<style>_air` | `divergent_fist_auto_1` |
| Clip content | The 20 biped joints by their exact names, `Root` first, times in seconds and ascending, scale 1. Epic Fight's own clips and edits of them stay out | section 5 |
| Clip format | Matrix format only, for now. The attributes format would be better for shipping, but `tools/clean_animations.py` and the CI step that runs it stop on it. It becomes allowed once the cleaner reads it | no `"format"` key |
| Clip density and size | At most 60 keys per second and 250 KB per clip, lab clips included. Epic Fight blends between keys, so more keys add size and nothing else | 0.5 s clip: 31 keys |
| Root | `Root` moves only for real travel, such as a step or a dash. Hip sway goes on `Torso` and the thighs. Epic Fight moves the whole player by Root's horizontal travel in attack clips | section 8 |
| Sound file | `sounds/<feature>/<event>.ogg`, OGG Vorbis, mono, 44.1 kHz. Variants end in `_1`, `_2` | `sounds/black_flash/impact_1.ogg`. Music for the Zone may be stereo and stands under `sounds/music/zone/` |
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

**The agent that brings a delivery in runs these eight steps in order. A delivery that fails one goes back with the reason.**

Every command is read-only. `tools/intake/check_delivery.py` prints `PROBLEM` and exits with 1 when a step fails.

| # | Check | Command | Pass |
|---|---|---|---|
| 1 | The archive is safe to unpack | `python3 -I tools/intake/check_delivery.py list <archive.zip>` | No `PROBLEM`: no `..`, no absolute path, no link, only known file types, no file over 5 MB |
| 2 | Unpack | Into a new, empty folder outside the repo | n/a |
| 3 | Files are what the manifest says | `sha256sum -c SHA256SUMS.txt` in that folder. Step 4 repeats this check | All OK |
| 4 | Paths | `python3 -I tools/intake/check_delivery.py paths <folder>` | No `PROBLEM`. Every file is listed as `NEW` or `REPLACES` |
| 5 | Clip shape | `python3 tools/clean_animations.py --check <folder>/assets/epicfight_sorcery/animmodels` | "clean" |
| 6 | Clip numbers | `python3 -I tools/intake/check_delivery.py measure <clips>` | No `PROBLEM`. Feet at ground height, the striking fist goes forward, density and size inside the limits |
| 7 | Origin | Read the manifest's origin statement | Present, and it names no franchise art or audio and no Epic Fight file |
| 8 | Nothing is run | Scripts under `source/` and `java/` are read, never executed | n/a |

After the pull request is open: the Build, static-checks and server-start checks are green, and the author runs the in-game steps.

Rules for a file marked `REPLACES`:

- It goes into its own pull request, one clip per commit, never together with new files.
- That pull request measures the new clip with step 6 and changes the clip's hit window in `SorceryAnimations.java` to match. It says so in "What changed".
- The author compares old and new in game before merging.

With option 1 of section 2, steps 1 to 3 fall away and one check is added: `git diff --name-only main...origin/codex/<area>-<nn>` shows only paths of section 3 and the delivery's manifest. A branch that changes anything else, such as `.github/`, `build.gradle.kts`, `tools/` or Java code, goes back.

## 6. What an intake pull request may touch

**An intake pull request adds delivered files and their registration lines, and nothing else in the reserved paths.**

The paths under `animmodels/` and `registry/SorceryAnimations.java` change only as [agent-coordination.md](agent-coordination.md), section 3, says. An intake has these limits:

| An intake pull request may | It may not |
|---|---|
| Add new files at the paths of section 3 | Change the numbers inside a delivered file. Only the text layout changes, through `tools/clean_animations.py` |
| Append a registration block for the new clips at the end of `SorceryAnimations.java` | Change the registration of a clip it did not bring in |
| Add the new entries to `sounds.json`, a registry class for new sounds or particles, and the text keys the manifest lists | Wire a delivered file into a moveset, a skill or an item preset |
| Add a row to the intake log in section 8 | Edit `docs/animations.md`, `docs/research/` or the tools of the presentation side |

Who sets a hit window: the manifest's timing row comes from the presentation side. The numbers in the registration are written by the gameplay side, which owns timings. Without a timing row, as in delivery 01, they are the gameplay side's first guess from step 6, marked as a guess in the code and in the log.

## 7. After intake

**The copy in `main` is the reference. Fixes come back as a new delivery, and a clip leaves the lab only on the author's word.**

| Question | Answer |
|---|---|
| Who may change a delivered file once it is in `main`? | The presentation side, through a new delivery. The gameplay side changes only registration numbers |
| How do the author's in-game notes reach Codex? | As a list in the intake pull request or its follow-up, by clip id. The author passes it to the chat that made the clip |
| How does a fix come back? | As a new delivery that starts from the file in `main` and marks it `replaces` |
| How does a clip leave `biped/lab`? | The author says so after the in-game test. One pull request per clip or per combo: it moves the file to `combat` or `skill`, gives it its final id, confirms density and size, and records the agreed hit window |
| What happens to lab clips at release? | The release jar holds no `biped/lab` clip and `SorceryAnimations` no `LAB_` accessor (roadmap step 8.3) |

## 8. Intake log

**One delivery so far: Motion Studies 01, three clips, taken in as lab clips for viewing only. It predates the density and size limits and is over both.**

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

| Clip | sha256 as delivered (`studies/`) | sha256 as committed (`biped/lab/`, now `docs/unused-moves/clips/lab/`) |
|---|---|---|
| `folding_reach.json` | `6085f6eafce10332202bbb2cc18dd5980dee49bdc31652a034778be948a196d8` | `5ae119e9db57e2225c06973442942e131c84468e277bbeea0853098a03c697ae` |
| `braced_sweep.json` | `98bef56a5bdfc7adeb2ac23867759e3ec78951a2fea887b1c7774a0694ae6363` | `eda4fa942f2cdf0814ca02b126089d6a2028658c416df91802e660e3e3399840` |
| `step_in_cross.json` | `247658102c0175f4397ed252190d82b25f264b6ccf9ce782faaecbdaf6540328` | `d3d19a3aaeeca3afac11bb4b25f978f6d218590ec3a93ab9391188f0e49df0e2` |

The two columns differ because the cleaner changed line breaks and spacing. From delivery 02 on Codex runs the cleaner before packing, and the two hashes are equal.

## 9. Details and sources

- **Numbers in the log:** printed by `python3 -I tools/intake/check_delivery.py measure` on the three committed clips. Feet: lowest point 0.000 blocks in all three. Fist reach in front of the hips: 1.13 blocks (left, at 0.48 s), 0.83 (right, at 0.59 s), 0.97 (right, at 0.24 s).
- **Hit windows:** the time the striking fist is within 15% of its largest forward reach is 0.42 to 0.60 s, 0.57 to 0.62 s and 0.22 to 0.28 s. The windows in code are a little wider on purpose. For the sweep the window covers the time the fist crosses the body.
- **Over the limits:** the three clips hold 180 keys per second and take 354, 445 and 187 KB, about 1 MB together. Step 6 reports five problems for them: density in all three, size in two. They stay as delivered until Codex sends them again at 60 keys per second, or the author asks for thinning here.
- **How the measuring works:** a matrix-format clip stores each joint's full pose relative to its parent, so the script multiplies the poses down the skeleton and needs no file of Epic Fight. The lower-leg length (0.375 blocks) and the joint tree are written into the script.
- **Independent check:** review round 3 compared every frame of the three clips with 396 reference clips of Epic Fight and of this mod and found no match, also not mirrored or retimed. It cannot rule out a motion traced from video.
- **Not checked:** the clips were never loaded by the game. Blending with other clips, collisions and how the motion reads on a player skin are open.
- **Sources:** Epic Fight source, branch 1.21.1, <https://github.com/Epic-Fight/epicfight/tree/1.21.1>; format notes in [research/notes/r8-anim-format.md](research/notes/r8-anim-format.md).
