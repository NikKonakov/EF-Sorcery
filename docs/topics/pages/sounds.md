# Sounds

As of: 2026-12-29 (read at PR 115 head `57f99f3`)

1. [Start here](#1-start-here): state and next steps
2. [In main](#2-in-main): the first set
3. [In PR 115](#3-in-pr-115): new sounds, the second set and their switches
4. [Only local](#4-only-local): nothing
5. [Only designed](#5-only-designed): the finishing flash
6. [How they were made](#6-how-they-were-made): method and its limits
7. [Where the files are](#7-where-the-files-are): repository and working folder
8. [Open](#8-open): what still needs an answer

Plain paths that begin with `ef-sorcery/` are in the project's working folder, not in this repository.

## 1. Start here

**Every finished sound is in `main` or in PR 115. The second set is built and plays by default. Only the three sounds of the finishing flash are missing.**

- [ ] Listen in the game: no report yet of the PR 115 sounds judged there one by one
- [ ] Listen to the second set beside the first in the game, then keep it or drop it
- [ ] Listen to the hits and landings of the specials: in the mod, drier or deeper

Default: the second set.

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

### The second set

**Eight sounds in the manner of the show, all made by a script and nothing copied. The set plays by default; "Sounds: set 2" off gives back the first set, and every moment has a switch of its own (F7, tab Effects, rows "Sounds"; or `/sorcery test show <word>`).** Why: [rows 442 and 443](../../plan/decisions/401-500.md).

| Moment | What is heard | First set | Switch | Word |
|---|---|---|---|---|
| Each spark before the touch | A torn snap, higher each time | A dry tick | Sparks: tick | `sparktick` |
| A Black Flash lands | A reversed breath, near silence, a crack, one very low blow, a crackle that breaks off, a dark tail | Thunder that breaks apart | Black Flash: hit | `flashhit` |
| The rings open | Three dull snaps and a falling hum | Silence | Rings: sound | `ringssound` |
| The enemy is thrown far | A low push and air torn open | Silence | Throw: sound | `throwsound` |
| The Zone begins, for its own player | The world draws back, the heart beats once, clear air | Silence | Zone begins: sound | `zonebegins` |
| The Zone ends, for its own player | The world rushes back and closes with a dull thump | Silence | Zone ends: sound | `zoneends` |
| Focus goes into a special | The bowl backwards, then a short low thump | Silence | Focus goes in: sound | `focusgoesin` |
| Its last blow lands | A bright tear and the bowl, over the blow | Silence | With Focus: hit | `focuslands` |

- **The hit of the blow gives way.** Under a Black Flash of set 2 the blow's own hit and its weight are left out (`client/fx/BlowGivesWay`), or the near silence would not be one. Final Blow keeps its hit, which is lower than the Black Flash.
- **Where a sound starts** is in one place, `client/fx/SoundMoment`: its table names who asks for each moment. The Zone begins when the picture moves again, so it follows the length of the stop that is set in F7.
- **Silent on purpose:** the Zone after a portal, a death or joining a world in it. A Black Flash leaves the Focus for the next special, so neither sound of the Focus is heard with it.

Weak sides: nobody has judged it by ear yet; it is longer and fuller than the first set, so it can tire in a long Zone; the crack of the hit comes 40 ms after the touch; for Final Blow the near silence is covered by its own hit.

### The blows of the specials

**One more commit gives the specials sounds of their own: 12 new sound events, and two more variants for each of the two hits most specials share.** Every special names what meets the enemy (`BlowContact`), and that decides the hit.

| What is heard | When | F7 switch | Off gives |
|---|---|---|---|
| Two flat soles; a fist driven in deep; bone on bone; a blow that breaks the floor; two forearms | The strong specials land | Specials: own hits | The hit of the style |
| A deep push | Under a strong special that throws nobody | Specials: depth | Silence |
| Cloth and air, longer than a fist | A special kicks | Kicks: air | The swing of a fist |
| Two feet, or a back | He comes down after a leap of a special, hit or miss | Specials: landing | Silence |
| The voice of cursed energy, thrown forward; only in the first set, because "With Focus: hit" says the same in the second | The blow of a special that the Focus pays for | Specials: Focus | Silence |

Not heard by anybody yet. The families, their weak sides and what stays as it was: decisions 444 and 445.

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

**Three sounds of the finishing flash. They wait for the finishing flash itself, which is not built, so there is nothing to hang them on.**

| Sound | Moment |
|---|---|
| `gather` | The finishing flash builds up |
| `breakthrough` | It breaks through |
| `strike` | Its bolts hit the ground |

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

**The mod's sounds are in the repository, those of the second set in the folder `set2/`. Scripts and other versions are in the working folder.**

In the repository, after the packages moved. Java paths start at `src/main/java/com/sorcery/epicfightsorcery/`.

| What | Path |
|---|---|
| Sound files and their list | `src/main/resources/assets/epicfight_sorcery/sounds/`, `sounds.json` beside it |
| Sound events | `registry/SorcerySounds.java` |
| Voice of energy, sounds of blows | `effects/sound/` |
| Which special lands with which sound, and when he comes down | `combat/special/BlowContact.java`, `LandingSound.java`, `ComesDown.java` |
| Switches | `client/fx/EffectSwitches.java`, `client/fx/SwitchedSounds.java` |
| Moments of the two sets | `client/fx/SoundMoment.java`, `ZoneEdges.java`, `BlowGivesWay.java` |
| Buttons in F7 | `client/testui/TestTools.java` |
| Tests | `SoundFilesTest`, `SkillKeyHeardTest`, `SoundMomentTest`, `ZoneEdgesTest`, `BlowGivesWayTest`, `BlowContactTest`, `ComesDownTest`, `SwitchedSoundsTest`, `SoundGameTests` |
| Decisions | `docs/plan/decisions/301-400.md`, `401-500.md` |

In the working folder:

| What | Path |
|---|---|
| First set: findings | `ef-sorcery/findings/sounds.md` |
| First set: files and scripts | `ef-sorcery/sounds/` |
| Later sounds and second set: findings | `ef-sorcery/findings/sounds-rethought.md` |
| Scripts, one per sound | `ef-sorcery/sounds/rethought/source/` |
| All versions | `ef-sorcery/sounds/rethought/layers/` |
| An earlier try at the second set, not the one in the mod | `ef-sorcery/sounds/rethought/layers/set2/` |
| Measurements | `ef-sorcery/sounds/rethought/measured/` |
| Listening page | `ef-sorcery/sounds/rethought/page/index.html` |

## 8. Open

**The largest open point is the ear: numbers cannot say whether a sound feels right in a fight.**

| Question | Default |
|---|---|
| Second set: the manner of a show, or close and dry as in ASMR? | The manner of a show, as built |
| Heartbeat in Final Blow: keep it? It was an agent's idea | Keep, it has its own switch |
| Should the dash get more bass by charge too, like the jump? | No, only the jump has it |
| Base and Brawler step aside from a parried arrow: the Trickster's air sound for them too? | No, only the Trickster |
| Music of the Zone: "Still Point", or one of the two other pieces? | "Still Point", as made |
| Music in ordinary fights | None. After the release |
