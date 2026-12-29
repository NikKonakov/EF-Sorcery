# Sounds

As of: 2026-12-29 (read at PR 115 head `57f99f3`)

1. [Start here](#1-start-here): state and next steps
2. [In main](#2-in-main): the first set
3. [In PR 115](#3-in-pr-115): new sounds and their switches
4. [Only local](#4-only-local): nothing
5. [Only designed](#5-only-designed): the second set
6. [How they were made](#6-how-they-were-made): method and its limits
7. [Where the files are](#7-where-the-files-are): repository and working folder
8. [Open](#8-open): what still needs an answer

Plain paths that begin with `ef-sorcery/` are in the project's working folder, not in this repository.

## 1. Start here

**Every finished sound is in `main` or in PR 115. Nothing waits to be pushed. A second set exists as files and a design only.**

- [ ] Listen in the game: no report yet of the PR 115 sounds judged there one by one
- [ ] Listen to the second set, then take it or drop it
- [ ] Next pull request: code for the second set, only if it is taken

Default: keep the set that is in PR 115.

## 2. In main

**The first set came with PR 36: 44 sound events, so that bare hands no longer sound like Epic Fight's weapons.**

| Group | What is heard |
|---|---|
| Hits | One set for the light styles, a heavier one for the heavy styles; stronger blows sound stronger |
| Wind-up and swing | A special is heard as it winds up, then as it strikes |
| Defence | Block, block with energy, parry, dodge, dash |
| Energy | Second impact, the bowl as energy goes on |
| Zone attack and floor | The clap, the wave, cracks in the floor |
| Battle mode | A drum as the stance goes on |

## 3. In PR 115

**Eleven commits add 24 sound events. Each addition below has an on/off switch in the test menu (F7, tab Effects, rows "Sounds"), except the steps on a cracked floor.**

| What is heard | When | F7 switch | Commit |
|---|---|---|---|
| Five dry clicks and a soft knock | A perfect dodge | Perfect dodge: sound | `b926700` |
| The voice of cursed energy: one family of tones | Where energy is spent: Thorns, quick dash, Outburst, Pierce, Ricochet, Rubble, breaking free; also Base's way into the stance | Voice of energy | `4217e80`, `0ad9e9c` |
| The bowl again, short | The Focus arrives with the second impact | Focus arrives | `4217e80` |
| Thick glass breaks | A guard is broken | Broken guard | `4217e80` |
| A rising tone and a breath (the short silence after it has no switch) | Before Final Blow | Final Blow: charge | `4217e80` |
| A heartbeat | Inside that charge | Final Blow: heart | `4217e80` |
| Louder hits | Heavy styles | Heavy styles louder | `4217e80` |
| A dull knock | The energy key is refused | Refused key | `4217e80` |
| A signal | The Black Flash gauge is full | Full gauge | `4217e80` |
| A blow is caught | Base's answer stance | Answer stance: catch | `97f9a82` |
| Steps sound like the real floor (grass, sand, wood), no longer always like stone | Moving on a cracked floor | none | `b7b6d37` |
| Thunder that breaks apart, with bass | A Black Flash lands | Black Flash: hit | `2f19d5b` |
| Air, not a ring | The Trickster parries from far | Trickster: parry slips | `ee437f1` |
| Two dull knocks | A special is still on cooldown | Special not ready | `de93cd4` |
| A tick, higher each time | Each spark before a Black Flash | Sparks: tick | `9583d69` |
| "Lit" and "out" | The skill key goes on and off | Energy on and off | `92f24f5` |
| More bass the fuller the charge | The cursed jump takes off | Jump: bass by charge | `dffa51c` |

Three numbers are in the server config:

| Setting | Default | What it does |
|---|---|---|
| `special.notReadySoundSeconds` | 0.5 | Shortest time between two "not ready" knocks |
| `energySkills.keySoundAfterSeconds` | 0.35 | How long the energy must be lit before "out" is heard |
| `energySkills.keySoundPauseSeconds` | 0.5 | Pause between two key sounds |

**The Zone has music of its own**, "Still Point", in three stereo files: a start over the first bar, a loop of 41.8 s and an end. It is not part of the eleven commits. Its switch is "Zone music" (F7, tab Fight, row "Zone"), and a resource pack can put another piece in its place: `docs/content/zone-music.md`, decision 440. Nobody has judged it by ear yet.

**Checks:** all four GitHub checks were green at `9d6029d`, which holds all eleven commits, at `ee40dd2` and at `57f99f3`.

## 4. Only local

**None. No sound code waits outside PR 115, so there is no patch folder for sounds.**

## 5. Only designed

**The second set: eleven original sounds in the manner of anime, from the Black Flash on. Nothing is copied from a show, and nothing is in the mod.**

Weak sides first:

- Nobody has judged it by ear yet, and it was never compared with a recording.
- It is longer and fuller than the first set, so it can tire in a long Zone.
- The breakthrough is only a little louder than the ordinary Black Flash hit.
- Seven of the eleven sounds need new calls in the code. Three of those belong to the finishing flash, which is not built.

| File (`set2_….ogg`) | Moment | Today |
|---|---|---|
| `spark` | Each spark before the touch | A dry tick |
| `hit` | The Black Flash lands | Thunder that breaks apart |
| `rings` | The rings open | Silent |
| `throw` | The enemy flies off | Silent |
| `gather` | The finishing flash builds up | Not built |
| `breakthrough` | The finishing flash breaks through | Not built |
| `strike` | Its bolts hit the ground | Not built |
| `zone_begins` | The Zone starts | Silent |
| `zone_ends` | The Zone ends | Silent |
| `focus_called` | Focus goes into a special | The bowl |
| `focus_lands` | The strengthened special lands | Its own hit, and the bowl |

**Plan for the code:** one F7 switch, "Sounds: set 1 / set 2". The first set stays as it is. New sounds start where the picture changes phase, so they follow the lengths set in F7. The one exception is `gather`: it has a fixed length of 1.6 s and has to be fitted.

## 6. How they were made

**Every sound is synthesized from noise, tones and filters by a script. No recordings are used.**

1. Name the moment and what the player must learn from it.
2. Write a script with two or more versions (Python: numpy, scipy, soundfile).
3. Measure loudness, bass, highs, and how alike it is to the other sounds.
4. Put the versions beside today's sound on a private listening page. The author picks.
5. Add the sound event, subtitle, F7 switch and tests.

| Rule | Why |
|---|---|
| Mono Vorbis, 44.1 kHz, decoded peak at most 0.985. Music is stereo and stays under 0.6 | A louder file would clip; music lies under the blows |
| Weight in the middle band, no harsh highs | Harsh highs hurt, and very high clicks get lost |
| Focus and energy skills sound different | The player hears which one was used |

**Limits:** the agent that made them cannot hear and judged only by numbers. The build and the game tests ran on GitHub, not where the sounds were made.

## 7. Where the files are

**The mod's sounds are in the repository. Scripts, other versions and the second set are in the working folder.**

In the repository, after the packages moved. Java paths start at `src/main/java/com/sorcery/epicfightsorcery/`.

| What | Path |
|---|---|
| Sound files and their list | `src/main/resources/assets/epicfight_sorcery/sounds/`, `sounds.json` beside it |
| Sound events | `registry/SorcerySounds.java` |
| Voice of energy, sounds of blows | `effects/sound/` |
| Switches | `client/fx/EffectSwitches.java`, `client/fx/SwitchedSounds.java` |
| Buttons in F7 | `client/testui/TestTools.java` |
| Tests | `SoundFilesTest`, `SkillKeyHeardTest`, `SoundGameTests` |
| Decisions | `docs/plan/decisions/301-400.md` |

In the working folder:

| What | Path |
|---|---|
| First set: findings | `ef-sorcery/findings/sounds.md` |
| First set: files and scripts | `ef-sorcery/sounds/` |
| Later sounds and second set: findings | `ef-sorcery/findings/sounds-rethought.md` |
| Scripts, one per sound | `ef-sorcery/sounds/rethought/source/` |
| All versions | `ef-sorcery/sounds/rethought/layers/` |
| Second set | `ef-sorcery/sounds/rethought/layers/set2/` |
| Measurements | `ef-sorcery/sounds/rethought/measured/` |
| Listening page | `ef-sorcery/sounds/rethought/page/index.html` |

## 8. Open

**The largest open point is the ear: numbers cannot say whether a sound feels right in a fight.**

| Question | Default |
|---|---|
| Second set: the manner of a show, or close and dry as in ASMR? | The manner of a show, as made |
| Heartbeat in Final Blow: keep it? It was an agent's idea | Keep, it has its own switch |
| Should the dash get more bass by charge too, like the jump? | No, only the jump has it |
| Base and Brawler step aside from a parried arrow: the Trickster's air sound for them too? | No, only the Trickster |
| Music of the Zone: "Still Point", or one of the two other pieces? | "Still Point", as made |
| Music in ordinary fights | None. After the release |
