# Settings screen, other mods, fight music, a preset for a modpack

As of: 2026-12-29. Read against PR 115 at `113ce73`.

1. [Start here](#1-start-here): where it all stands
2. [What was done](#2-what-was-done): five pieces and their state
3. [Settings screen and player's settings](#3-settings-screen-and-players-settings): the next piece to build
4. [Other mods](#4-other-mods): what is worth it, and when
5. [After the release](#5-after-the-release): fight music, preset for a modpack
6. [How it was made](#6-how-it-was-made): what was read, what was not checked
7. [Where the files are](#7-where-the-files-are): pages and code
8. [Open](#8-open): what still needs an answer

## 1. Start here

**This topic is design only. No code of it exists: nothing in `main`, nothing in PR 115, no local commit and no patch.**

- [ ] Next step: the author strikes or adds to the nine player's settings of section 3
- [ ] Code begins in the next pull request, after the tree of growth

## 2. What was done

**Five questions were researched, each with its weak sides first.**

| Piece | Result | State |
|---|---|---|
| The mod's settings in the mod Configured | Does not work today, two small changes make it work | Taken for the next pull request, design only |
| Settings of the player's own | Nine proposed, in a second file | Wanted for the next pull request; the list itself is a proposal |
| Which other mods to support | Eleven systems looked at, the adapter pattern fits four | Design only |
| Music that follows the fight | Little code, but no tracks | After the release |
| A preset made for the player's modpack | Measure the mobs, propose, apply on a click | After the release |

## 3. Settings screen and player's settings

**Configured skips the mod today, and a player of the finished mod has no setting of his own.**

Why Configured does not work yet (read in its source, version 2.6.3 for 1.21.1):

- It skips a mod that registered a settings screen of its own. This mod registers NeoForge's
- It does not find the written names of the settings and would show the raw keys

| To build | Where |
|---|---|
| Leave the screen to Configured when it is installed; `/sorcery config` opens whichever screen there is | `client/SorceryConfigClient` |
| Give every setting its name in one place | `core/config/ConfigFile` |
| A second file, "Your settings", for the player's own picture, sound and keys | A new class beside it |
| A switch of an effect names the player's setting it belongs to | `client/ui/ClientSwitch` |
| A button in the book that opens the screen | The book |

The nine proposed settings, all on by default, so that an untouched file plays as today:

1. Flashing pictures: full or calm
2. Low health on the screen
3. Picture pushes in with a heavy blow
4. Moves turn my view
5. Signs at the crosshair
6. Fewer particles
7. Zone music
8. Habits while standing
9. Energy key and skill key: hold, or press on and press off

- **Size:** about 50 lines for Configured alone, 2 to 3 days for all of it (estimates)
- **Network:** no change needed (read, not tried)
- **Comes with it:** the quick-start click in the book becomes one setting of the world, on by default. It covers only the click, not the stages after it
- **Stays in F7:** every single effect switch, the test dials and the dummy

Weak sides:

- NeoForge's screen already shows all settings. Configured adds a search and "restore all"
- A change made from the main menu lands in the file of one world only
- Some signs carry information: who hides them plays worse and may not know why

## 4. Other mods

**Nothing else is worth it before the release.** "Own part steps aside" fits four systems, all on the client: settings screen, fight music, camera, gamepad.

| When | What |
|---|---|
| With the tree of growth | One advancement of the game per step of the tree, so that quest mods can read it |
| Release | Logo and links in the Mods list, NeoForge's update notice, one look with a shader pack |
| Later | Controlify, camera mods, Epic Fight: Skill Tree, item texts in JEI and EMI |
| No | Jade, Curios, KubeJS, minimaps |

**One shape for all of them:** one list of systems with the mod ids that may take each over, looked up once at start, and one row in F7 that says which side is active.

## 5. After the release

**Both ideas are written down and wait.**

- **Fight music:** the Zone's music in PR 115 already has the needed parts (`client/ZoneMusic`, `docs/content/zone-music.md`), so a loop for any fight is 1 to 2 days of code (estimate). The fight-music mods whose pages were read either ship no tracks or name no way in for other mods, so tracks have to be made or licensed
- **Preset for a modpack:** no list of other people's mods. The mod measures health and damage of the mobs, shows a proposal on one page of the book and applies it only on a click, into a third profile. It may change damage and energy gain, never the times or the reach of moves

## 6. How it was made

**By reading code and documentation. Nothing was run in the game.**

- Read: the source of Configured, NeoForge's settings screen, Epic Fight's own support for other mods, the pages of five fight-music mods
- Not checked: the ids of the music mods, whether Configured can be loaded in the development run, how its screen looks with this mod
- Since that reading PR 115 has got nine more settings in the world's file (423 before, 432 now) and new packages. The two reasons in section 3 still hold there

## 7. Where the files are

**One long page in the channel's folder holds every table and source link.**

| What | Where |
|---|---|
| The full page: plan, weak sides, tables, sources | `ef-sorcery/findings/integrations.md` |
| Order of the next pull request | `ef-sorcery/reviews/gate/whole-check/structure-plan.md` |
| Settings today | `src/main/java/com/sorcery/epicfightsorcery/core/config/` |
| Settings screen today | `src/main/java/com/sorcery/epicfightsorcery/client/SorceryConfigClient.java` |
| Test dials and switches of F7 | `src/main/java/com/sorcery/epicfightsorcery/dev/testui/`, `client/ui/ClientSwitch.java` |

There is no folder `patches/integrations/`, because there is no code.

## 8. Open

**One answer is needed before the code begins.**

| Question | Default |
|---|---|
| Which of the nine settings stay, and what is missing | All nine |
| A button in the book, or the settings drawn as a page of the book | The button |
| How Configured's screen looks in the game | One look by the author when it is built |
