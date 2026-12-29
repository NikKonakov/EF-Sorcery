# Taking in work made outside the repo

As of: 2026-12-28

**Only for a delivery from outside.** Since 2026-12-23 the Claude agents draw the clips inside the repo, and that work follows [agent-coordination.md](agent-coordination.md), section 3. Where this page says "reserved paths", the paths of that section are meant.

1. [Start here](#1-start-here): what is in force, what is still open
2. [How a delivery reaches main](#2-how-a-delivery-reaches-main): three ways, none chosen yet
3. [Layout of a delivery](#3-layout-of-a-delivery): the folder tree and the manifest
4. [Names and ids](#4-names-and-ids): rules for clips, sounds, particles
5. [Checks before the commit](#5-checks-before-the-commit): eight steps, in order
6. [What an intake may touch](#6-what-an-intake-may-touch): the one exception to the reserved paths
7. [After intake](#7-after-intake): fixes, feedback, leaving the lab
8. [Intake log](#8-intake-log): what has been taken in so far
9. [Details and sources](#9-details-and-sources): how the numbers were measured

Related: [agent-coordination.md](agent-coordination.md) (where things are, the clips' paths), [animations.md](../content/animations.md) (the Divergent Fist clips), [AGENTS.md](../../AGENTS.md) (rules for every agent).

## 1. Start here

**The layout, the id rules and the checks are in force. The delivery path is not chosen yet: the archive path (option 2) is in use, and Codex pushing its own branch (option 1) needs the author's decision and a protected `main` first.**

This file is for the presentation agent (Codex), which makes animation clips outside GitHub, and for the agent that brings its files in.

- [ ] Author: pick the delivery path (section 2). Until then option 2 stays
- [ ] Codex: pack the next delivery as sections 3 and 4 say

## 2. How a delivery reaches main

**No path is chosen yet. Option 2 is the one in use; option 1 is the suggestion for later.**

| Option | How | Good | Catch |
|---|---|---|---|
| 1. Codex pushes a branch (suggested, not decided) | Codex gets write access to this repo and pushes `codex/<area>-<nn>`. A gameplay agent checks it and brings it in as one commit on the open pull request's branch | No hand copying. One branch per area | Another vendor's agent can then write to the repo. The author decides this, and first turns on "require a pull request and a green Build" for `main` |
| 2. Archive in the project chat (in use) | Codex packs an archive. The author drops it in the project chat. A gameplay agent checks it and brings it in as one commit on the open pull request's branch | Works today. Used for Motion Studies 01 | The chat may refuse archives, audio and video. Then send the files inside one by one |
| 3. Archive on the author's PC | The author saves the archive in a folder next to the repo. An agent session on that PC checks it and pushes the branch | Works for audio too. Used for `animations-04` | Needs working `git push` on the PC |

In every option the same rules hold:

- One delivery is animation clips and nothing else. Particles, textures and sound are made by the Claude agents ([agent-coordination.md](agent-coordination.md)); the rules for them below hold for a pack the author hands over as a reference.
- Nothing is merged by an agent. The author merges after the in-game test.
- A delivery starts from the current `main`, files included: Codex takes the copy in `main` as its starting point, not its own older copy. The manifest names the base commit.

With option 1 the branch may change only files at the paths of section 3 and its own manifest, saved as `docs/deliveries/<area>-<nn>.md`. Previews are shown to the author in the chat, not committed.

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
| Clip folder | `biped/lab` = not reviewed, plays only by command; it goes to `src/gametest/resources/` (section 6). `biped/combat` = combo, dash, air. `biped/skill` = skill moves. `biped/living` = idle and movement | `biped/lab/planted_crossbar` |
| Clip name | `<style>_<move>`. Combo hits are `<style>_auto_1` to `_auto_4`, then `<style>_dash`, `<style>_air` | `divergent_fist_auto_1` |
| Clip content | The 20 biped joints by their exact names, `Root` first, times in seconds and ascending, scale 1. Epic Fight's own clips and edits of them stay out | section 5 |
| Clip format | Matrix format only, for now. The attributes format would be better for shipping, but `tools/clean_animations.py` and the CI step that runs it stop on it. It becomes allowed once the cleaner reads it | no `"format"` key |
| Clip density and size | At most 60 keys per second and 250 KB per clip, lab clips included. Epic Fight blends between keys, so more keys add size and nothing else | 0.5 s clip: 31 keys |
| Root | `Root` moves only for real travel, such as a step or a dash. Hip sway goes on `Torso` and the thighs. Epic Fight moves the whole player by Root's horizontal travel in attack clips | section 8 |
| Sound file | `sounds/<feature>/<event>.ogg`, OGG Vorbis, mono, 44.1 kHz. Variants end in `_1`, `_2` | `sounds/black_flash/impact_1.ogg`. Music for the Zone may be stereo and stands under `sounds/music/zone/` |
| Sound event id | `<feature>.<event>`, listed in `sounds.json` with a subtitle key | `black_flash.impact` |
| Particle | `particles/<name>.json` plus `textures/particle/<name>.png`. The name starts with the feature | `black_flash_bolt`, `ce_ember` |
| Java prototype | Package `com.sorcery.epicfightsorcery`. Delivered under `java/`; the gameplay side ports it | `java/.../client/HitStop.java` |
| Events | The server decides, the client draws. Effects react to what the gameplay side sends. A new event is proposed in the manifest and agreed before code | a moment for a new effect |

The mod sends its effects itself today: a moment through `FxMoment`, a move with energy through `effects/moments/SpecialFx`, something that lasts as a value of `SorceryView`. A delivery asks for one of these and brings no packet of its own.

## 5. Checks before the commit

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

After the push: the four checks of the open pull request are green, and the author runs the in-game steps.

Rules for a file marked `REPLACES`:

- It goes into its own commit on the open pull request's branch, one clip per commit, never together with new files.
- That commit measures the new clip with step 6 and changes the clip's hit window in `SorceryAnimations.java` to match. Its message says so.
- The author compares old and new in game before merging.

With option 1 of section 2, steps 1 to 3 fall away and one check is added: `git diff --name-only main...origin/codex/<area>-<nn>` shows only paths of section 3 and the delivery's manifest. A branch that changes anything else, such as `.github/`, `build.gradle.kts`, `tools/` or Java code, goes back.

## 6. What an intake may touch

**An intake adds delivered files and their registration lines, and nothing else in the reserved paths.**

The paths under `animmodels/` and `registry/SorceryAnimations.java` change only as [agent-coordination.md](agent-coordination.md), section 3, says. An intake has these limits:

| An intake may | It may not |
|---|---|
| Add new files at the paths of section 3 | Change the numbers inside a delivered file. Only the text layout changes, through `tools/clean_animations.py` |
| Append a registration block for the new clips at the end of `SorceryAnimations.java` | Change the registration of a clip it did not bring in |
| Put a `biped/lab` clip under `src/gametest/resources/` and register it in `gametest/StudyClips`: the development runs load that source folder and the built jar is made without it | Put a `biped/lab` clip under `src/main/` |
| Add the new entries to `sounds.json`, a registry class for new sounds or particles, and the text keys the manifest lists | Wire a delivered file into a moveset, a skill or an item preset |
| Add a row to the intake log in section 8, and the entry of each new clip in `docs/content/animations.md` | Change the entry of a clip it did not bring in, `docs/research/` or the tools of the presentation side |

Who sets a hit window: the manifest's timing row comes from the presentation side. The numbers in the registration are written by the gameplay side, which owns timings. Without a timing row, as in delivery 01, they are the gameplay side's first guess from step 6, marked as a guess in the code and in the log.

## 7. After intake

**The copy in `main` is the reference. Fixes come back as a new delivery, and a clip leaves the lab only on the author's word.**

| Question | Answer |
|---|---|
| Who may change a delivered file once it is in `main`? | The presentation side, through a new delivery. The gameplay side changes only registration numbers |
| How do the author's in-game notes reach Codex? | As a list by clip id. The author passes it to the chat that made the clip |
| How does a fix come back? | As a new delivery that starts from the file in `main` and marks it `replaces` |
| How does a clip leave `biped/lab`? | The author says so after the in-game test. One commit per clip or per combo: it moves the file to `combat` or `skill` under `src/main/`, takes its line out of `gametest/StudyClips`, gives it its final id, confirms density and size, and records the agreed hit window |
| What happens to lab clips at release? | Nothing: they are in `src/gametest/`, which no jar holds |

## 8. Intake log

| Delivery | Received | What came in | Where it is now |
|---|---|---|---|
| Motion Studies 01 | 2026-12-19, option 2 | Three lab clips: `folding_reach`, `braced_sweep`, `step_in_cross`. It came before this document, without a manifest, and is over the limits for density and size | Out of the mod since Dec 25, in [unused-moves](../archive/unused-moves/study-clips.md). Hashes, origin statement and measurements: [motion-studies-01.md](../archive/motion-studies-01.md) |
| Motion Studies 02 | 2026-12-28, option 3 | New versions of the 24 ordinary hits, with the same times, way and striking limb: guard, counterweight, head and the way back. With a manifest; hashes, origin and measurements in order | In `biped/combat`, no file as it came: 23 are joined with EF-Polish-05 ([which side a joint took](../content/animations.md#clips-joined-from-two-deliveries)), `chase_b_auto_3` is that delivery's own. 17 were good as they came, [what changed](../content/animations.md#the-ordinary-hits-of-the-four-fighting-styles). Seven were not: **in all six of Brawler** the free glove, put at the chin, goes into the head, 0.11 to 0.17 blocks deep, so their arms are those of EF-Polish-05; **in `chase_b_auto_3`** the fist goes 0.15 blocks into the floor after the blow |
| EF-Specials-03 (special attacks) | 2026-12-28, option 3 | 50 clips that replace clips of the special moves, with the same times, and `Moves.md`, a list of 28 proposals for rules | In `biped/skill`: 17 byte for byte, 33 joined with EF-Polish-05 ([which side a joint took](../content/animations.md#clips-joined-from-two-deliveries)). Not good as they came, so their arms are those of EF-Polish-05: `planted_b_ground_blow` (the forearms go through each other in the wind-up) and `compact_b_final_blow_impact` (the left forearm sinks into the chest while he charges). What changed: [animations.md](../content/animations.md), "Specials that go deeper into the wind-up". The proposals are not built: roadmap question 439 |
| `animations-04`, studies of new moves | 2026-12-28, option 3 | Six lab clips: `compact_angle_entry`, `planted_drive`, `planted_crossbar`, `chase_false_line`, `chase_over_line`, `divergent_fist_closed_landing`. Drawn from scratch, by its manifest; byte for byte as delivered | In the development run only, played by command. What each one is and a recommendation: [animations.md](../content/animations.md#studies-to-watch-six-possible-new-moves). Waits for the author's choice |
| EF-Polish-05 (clean hands, planted feet, even recovery) | 2026-12-28, option 3 | 81 clips that replace clips of all four styles, drawn from the repo's older clips: 57 of them are also in Motion Studies 02 or EF-Specials-03, whose changes they do not contain | **56 joined** with 02 or 03 and so new clip work, not a plain intake; which, and which side a joint took: [animations.md](../content/animations.md#clips-joined-from-two-deliveries). **9 byte for byte:** `chase_b_auto_3`, `chase_b_ground_stomp_miss`, `chase_b_rush_miss`, `loose_b_parry_l`, `compact_b_knee_blows`, `compact_b_sprint_start`, `compact_b_sprint_behind`, `planted_b_knock_l`, `planted_b_knock_r`. **16 left out,** the clips of before are in the game. All 12 walks, runs and sneaks (`compact_b`, `divergent_fist_b`, `loose_b`, `planted_b`): in the walks the sole on the floor slides 0.5 to 0.7 blocks in each step, before about 0.1, in the sneaks 0.14 to 0.32, before 0.05 to 0.09, and in most of the runs a little more than before. `planted_b_brace`, `_short_entry` and `_answer_miss`: the stamp of roadmap question 374 is nearly gone (the foot rises 0.1 blocks, before 0.34), and the standing foot slips. `compact_b_sprint_stop`: the hands jerk more than before |

## 9. Details and sources

- **How the measuring works:** a matrix-format clip stores each joint's full pose relative to its parent, so `tools/intake/check_delivery.py` multiplies the poses down the skeleton and needs no file of Epic Fight. The lower-leg length (0.375 blocks) and the joint tree are written into the script.
- **Sources:** Epic Fight source, branch 1.21.1, <https://github.com/Epic-Fight/epicfight/tree/1.21.1>; format notes in [research/notes/r8-anim-format.md](../research/notes/r8-anim-format.md).
