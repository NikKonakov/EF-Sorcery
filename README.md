# Epic Fight: Sorcery

An addon for [Epic Fight](https://modrinth.com/mod/epic-fight) inspired by *Jujutsu Kaisen*: become a Sorcerer, fight bare-handed in one of four styles, and put cursed energy into your blows with **Divergent Fist**.

> [!NOTE]
> **Early development, working toward v0.1.** Bare-hand fighting is playable, see below. There is no release yet, and damage is not balanced. Expect things to change and break.

## What is it?

Epic Fight turns Minecraft combat into an action-game system with animated attacks, combos, dodges and weapon skills. **Epic Fight: Sorcery** builds on that system instead of replacing it: its moves use Epic Fight's own animations, skill slots and damage events, so sorcery is part of the melee fight.

## Playable now

- **Four fighting styles for bare hands:** Base guards and answers, Brawler is for duels, Powerhouse is slow and strong, Trickster is the most mobile. Each has its own hits, special moves, stance, walk and run.
- **Defense:** block, parry, dash and dodge, different in each style. A blocked or parried blow can be answered at once.
- **Divergent Fist:** a blow with energy lands a second time a moment later. Five steps to climb: Lag, Echo, Rhythm, Mastery and Black Flash.
- **Specials with Focus:** the energy key makes a special stronger, and most of them become another move with it.
- **Black Flash and the Zone:** a full gauge turns certain specials into a Black Flash, which opens the Zone for a few seconds. In it each style has a run special of its own.
- **Energy skills:** the skill key spends cursed energy on the move that begins: a wider zone attack, a stronger block, a held jump, a faster run, a chunk of the ground.
- **Becoming a Sorcerer:** choose it in the Sorcery book, or eat a Cursed Relic and win a close fight.
- **Cursed mobs**, the **Sorcery book**, which lists every move of your style, and an interface you can rearrange with F7.

Comes later: how energy and its skills grow, new Cursed mobs, the balance of damage.

## Planned for v0.1

v0.1 is a player-versus-environment (PvE) release with two paths, Sorcerer and Human.

| Feature | What it does |
|---|---|
| **Cursed energy (CE)** | Earned in real fights, not by standing still. Good fighting fills the Focus: blows that land, parries, dodges. A key puts the Focus into the next blow, and at the last step of a style into its specials too. A guard raised at the right moment parries |
| **Divergent Fist** | A Sorcerer's bare hands get their own moveset. A hit with energy lands twice: the punch, then a delayed cursed-energy impact. It grows through the steps of the style ladder, Lag, Echo, Rhythm and Mastery, one more impact per charge at each |
| **Black Flash and the Zone** | The gauge, the blow and the Zone are built. At Mastery the first Black Flash comes by itself, by a chance that rises with the fighting, and opens the last step. From then on varied blows that land, parries and dodged blows fill the gauge. While it is full, certain specials of the style land as a Black Flash, which opens the Zone: for a few seconds every blow is harder and a strengthened attack costs no Focus |
| **Cursed mobs and relics** | Rare cursed variants of hostile mobs, each dropping one Cursed Relic |
| **Awakening** | A Human who eats a relic and wins a close fight awakens as a Sorcerer |
| **Sorcery book** | One screen for your path, CE, fighting style and trials |

Progress comes from feats in real fights, so AFK farms earn nothing. Every number lives in a config file.

## Roadmap

| Milestone | Ships |
|---|---|
| M0 Finish setup | Clean repo, pre-coding checks, the repo set up for AI agents |
| M1 Foundation | Player data, sync, debug commands, config, first Black Flash effect |
| M2 Fight rules and CE | Combat tracker, feats, CE gain, Focus and charged hit |
| M3 Divergent Fist | Bare-hand moveset, delayed second impact, the four steps of the style ladder |
| M4 Black Flash and Zone | Gauge, Black Flash and Zone |
| M5 World and awakening | Cursed mobs, relics, the awakening |
| M6 CE moves and ladder | CE Guard, CE Rush; the stages Control, Mastery and Maximum of the technique ladder wait for a later release (roadmap question 95) |
| M7 Book and path choice | The Sorcery book screen |
| M8 Playtest and release | Balance, server checks, **v0.1** |

The short plan: [docs/plan/roadmap.md](docs/plan/roadmap.md). Every step in detail: [docs/plan/steps.md](docs/plan/steps.md). Everything else that is written down: [docs/](docs/README.md).

## How this project is built

This is a learning project, and since December 2026 it is built **with AI coding agents** (Claude Code) on purpose. Learning to direct them well is one of the project's goals.

- **Agents** research the Epic Fight API, write code and tests, and put them as commits onto the one open pull request.
- **The author** decides the design, reviews the pull request, builds it, tests it in game and merges it.
- **Nothing reaches `main`** without a pull request and a review.

The research the agents gathered is in [docs/research/](docs/research/README.md).

## Requirements

| Dependency | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.219 or newer |
| Epic Fight | 21.17.3 or newer (NeoForge build for 1.21.1) |
| Java (to build) | JDK 21 |

## Installation

There are no public releases yet. To try the addon, [build it from source](#building-from-source) and put the jar from `build/libs/` into your `mods` folder together with Epic Fight.

## Building from source

```bash
git clone https://github.com/NikKonakov/EF-Sorcery.git
cd EF-Sorcery
./gradlew build
```

On Windows, run `gradlew.bat build` instead. Gradle downloads NeoForge, Minecraft and Epic Fight on the first build, so it takes a while.

### Development runs

| Command | What it does |
|---|---|
| `./gradlew runClient` | Starts a development client with the addon and Epic Fight loaded |
| `./gradlew runServer` | Starts a development dedicated server |
| `./gradlew runData` | Runs the data generators into `src/generated/resources/` |
| `./gradlew runGameTestServer` | Starts a dedicated server with no window, runs the GameTests and stops |
| `python3 tools/ci/check_repo.py` | Reads the resource and data files for mistakes the build cannot see. Needs only Python 3.11 or newer; on Windows `python tools\ci\check_repo.py` |

All version numbers live in `gradle.properties`. The dev runtime also includes a few performance mods (Sodium, Lithium, FerriteCore and others) to make testing smoother, a target dummy mod (MmmMmmMmmMmm, with Moonlight Lib) to test attacks on, and Floating Damage Indicators, which shows the damage next to the mob; the addon itself depends only on Epic Fight.

## Project layout

```
src/main/java/com/sorcery/epicfightsorcery/
├── EpicFightSorcery.java        # mod entry point (@Mod)
├── SorceryPlayerDataSetup.java  # registers player data, config and the command
├── SorceryFightSetup.java       # registers the fight rules: cursed energy, combat, feats, Divergent Fist, the style ladder
├── core/                        # what every part of the mod stands on
│   ├── data/                    # player data: path, cursed energy, progress, meters
│   ├── network/                 # the packets that send player data to clients
│   ├── config/                  # every tunable number (server config) and the balance profiles
│   ├── command/                 # the /sorcery command: path, style, stage, energy, focus, trial, stats, config; dummy and test in the development run
│   └── text/                    # one way to write a number in chat, the fight log and the test panel
├── combat/                      # the fight: its rules, and every blow, block and move of a Sorcerer
│   ├── rules/                   # what counts as a real fight; stuns; whom a blow may meet
│   ├── fist/                    # a Sorcerer's bare hands: the fighting styles and the style ladder (Lag, Echo, Rhythm, Mastery)
│   ├── weapon/                  # the fighting styles with a weapon in the hand: which weapons a style knows, and its series with them
│   ├── defense/                 # block, parry, counter, dash and dodge of each bare-hand fighting style
│   ├── guard/                   # CE Guard with its parry and the locked guard slot, the bare-hand guard, the dash out of a block
│   ├── divergent/               # Divergent Fist: when a punch fires it, what it takes from the Focus, its second impact
│   ├── special/                 # the special moves of the fighting styles: which one the key gives, how it runs, what it hits
│   ├── flash/                   # Black Flash and the Zone: the rules of the gauge, the delivering moves, the blow and the state after it
│   ├── stance/                  # the battle-mode stance
│   ├── hitstop/                 # hit-stop: which hit holds the picture, for how long, and what its effect is made of
│   ├── cooldown/                # everything of a player that has to wait, in one list: for the icons, the test panel and the switch "No cooldowns"
│   └── hotbar/                  # the empty slot beside a Sorcerer's hotbar: bare hands whatever he picks up
├── energy/                      # cursed energy: how it is gained and what it is spent on
│   ├── focus/                   # cursed energy and the Focus: gain, the energy key, hold, the blow with energy
│   └── skills/                  # the skills of cursed energy: what the violet bar is spent on, one class for each (Outburst, Thorns, Break free, Quick legs, Ricochet, Pierce, Rubble, Rebound, Borrowed time, the Cursed jump with its pushes off the air and the jump at an enemy; and the Redirect, kept as an idea and off)
├── progress/                    # how a player becomes a Sorcerer and grows
│   ├── feat/                    # feats: the registry and how one is earned
│   ├── book/                    # the Sorcery book: path choice rule, what the tabs show
│   ├── awakening/               # the awakening kill and Reinforcement
│   └── hint/                    # hints at a later version: the line a dying Cursed mob sometimes says
├── world/                       # what the mod adds to the world
│   ├── item/                    # the Cursed Relic, the Sorcery Book as an item
│   ├── entity/                  # the Cursed mobs, and the stone of the Rubble
│   └── spawn/                   # natural spawning of Cursed mobs, set-up of milestone M5
├── effects/                     # what the server tells clients to show and play
│   ├── moments/                 # one message that tells clients what a move with cursed energy did, to draw it
│   └── sound/                   # the mod's own sounds: which blow sounds how, the feet in a dodge, and the step in a style's walk and run
├── dev/                         # what is there for testing
│   ├── testui/                  # debug mode and the test panel's rows (server side)
│   ├── fightlog/                # the fight log: what a fight did, on the HUD and in a file, debug mode only
│   └── dummy/                   # the training dummies of the development run: the endless one, the two that can die, each also as one that can be thrown, and the one that shoots
├── client/                      # client-only code: book screen, mob renderers, HUD (hud/), test panel and
│                                #   fight log (testui/), the held picture of the hit-stop (hitstop/), the
│                                #   effects in the world, drawn by the mod (fx/), the energy key (charge/), the notice of a
│                                #   new feat (feat/), the settings screen of /sorcery config
│   ├── book/                    # the book's screen and pages; the moving backgrounds (backdrop/); the
│   │                            #   window's frame, its living edges, the black lightning and its
│   │                            #   cracks in the frame (window/)
│   ├── check/                   # the game that plays by itself for the check client-start (./gradlew runClientCheck)
│   ├── dig/                     # hit or dig in battle mode, and the test switch /sorcery test blocks
│   └── ui/                      # the interface: UiBuilder, its colors and buttons, windows with
│                                #   a title bar, and the F7 screen on which all of it is used
├── mixin/                       # the few changes made inside Epic Fight's own classes and, for the empty slot, the game's (client/: only on a game client)
└── registry/                    # animations, movesets, item presets, skills and their slots, attachments, items, the creative tab, entities, particles, tags
src/test/java/                   # unit tests, run by ./gradlew build
src/gametest/java/               # tests that run inside a dedicated server (./gradlew runGameTestServer); not in the built jar
src/main/resources/
├── META-INF/neoforge.mods.toml  # mod metadata and dependencies
└── assets/epicfight_sorcery/    # animations, sounds, textures, models and texts
docs/
├── plan/                        # the plan: roadmap, steps, open questions and every decision (decisions/)
├── agents/                      # how the agents work: the areas of the code, the gate, CI, traps of Epic Fight
├── content/                     # the clips and the music: what each one is and how to make one
├── research/                    # Epic Fight API, VFX and texture notes
└── archive/                     # what is out of use and kept: old plans, unused moves
tools/                           # the automatic checks (ci/, clean_animations.py), the check of a clip delivery (intake/)
build.gradle.kts                 # ModDevGradle build script
gradle.properties                # mod id, version and dependency versions
```

## Adding an element to the interface

Everything the mod shows over the game is made with one class, `client/ui/UiBuilder`. You say what the element is; moving, sizing, hiding, resetting and saving come with it. The player does all of that while F7 is open (the key "Change the interface", changeable under Options > Controls): the buttons for it are on the element itself, and gone when F7 closes.

1. Declare it, in the constructor of a client-only `@Mod` class such as `client/hud/SorceryHudClient`:

   ```java
   UiBuilder.element("zone_timer")
       .name("ui.epicfight_sorcery.zone_timer")
       .size(80, 12)                          // GUI pixels
       .place(UiPlace.topRight(4, 4))         // while the player has not moved it
       .shownWhen(ZoneTimer::isRunning)
       .draw(ZoneTimer::draw)
       .register();
   ```

   Something few players want adds `.hiddenAtFirst()`: it is off until the player switches it on with F7.

   and the two methods it names:

   ```java
   static boolean isRunning() {
       return SorceryPlayers.view(Minecraft.getInstance().player).isSorcerer() && ticksLeft > 0;
   }

   // Draws from 0, 0 at the designed size; the place and the player's size are applied around it.
   static void draw(GuiGraphics graphics, UiSize size) {
       graphics.fill(0, 0, size.width(), size.height(), UiTheme.WINDOW);
   }
   ```

   `shownWhen` is the only place that says who sees the element, so a part of a Sorcerer's HUD asks for a Sorcerer there. `draw` is also called for the sample on the F7 screen while `shownWhen` says no, so it must cope with a timer that is not running.

2. Add its name to `en_us.json`, two or three words: F7 says it on the button that hides the element.
3. Start the game and press F7. The new element has a frame, and its buttons while the mouse is on it. While the game does not show it, F7 draws a sample.

Colors, frames and the look of buttons are in `UiTheme`, the signs on buttons in `UiIcon`. A change there changes every screen built on them.

| Need | Call |
|---|---|
| A size that depends on a text or the screen | `.size(screen -> new UiSize(...))` |
| Drawn right after a layer of the game, not on top of everything | `.above(VanillaGuiLayers.HOTBAR)` |
| Covers the whole screen, can only be hidden | `.wholeScreen("combat_icon")` instead of a size and a place: it has no corner for buttons, so its switch stands with those of the part it names |
| Narrower size limits than 30% to 150% | `.sizeLimits(0.8F, 1.2F)` |
| Steps aside for the F3 screen | `.stepsAsideForF3()` |
| A panel for testing, there only in debug mode | `.testPart(TestPanelHud::isOn)` |
| A window whose content is rows of buttons, pressed on F7 | `.window()` and `.buttonGrid(...)` instead of a size and `draw` |
| A window with a title bar and buttons on it: size, reset, shorten, minimize, hide | `.window()`, and `.hasShortView()` when it can be shorter |
| A rule of its own for how large it is drawn | `.fit(...)` instead of a size |
| In the middle of the width, its middle at 27% of the height | `.place(UiPlace.middle(0.27F))` |
| Several looks the player can choose from | `.look(...)` once for each, instead of a size and `draw`; `.formerLook(old, instead)` for one that was taken out |

### Looks

An element can be drawn in several ways, and the player picks one. Call `look` once for each, in place of `size` and `draw`:

```java
.look("round", "ui.epicfight_sorcery.zone_timer.look.round", 40, 40, RoundTimer::draw)
.look("plain", "ui.epicfight_sorcery.zone_timer.look.plain", 80, 12, PlainTimer::draw)
```

On F7 the element then has two arrows more among its buttons; with the mouse on one they say the look's name and its place in the row. The first look is the one a player sees who never chose. Every look keeps the place the player drags it to, and the size in percent is one for all. A look that belongs somewhere else on the screen than the others names its own usual place: `.look(id, name, size, UiPlace.middle(0.5F), painter)`. The first word is the look's id: it is what is saved, so it never changes; a look that is taken out of the mod falls back to the first one. The size can depend on the screen here too: `screen -> new UiSize(...)`.

### Windows

`.window()` is all a test panel needs to be used like a window of Windows. The title bar shows the element's name and, while F7 is open, its buttons; `draw` draws only the content under it, and the ground comes from the window. In play the mouse turns the camera, so **F7** frees it, on the same screen as for every other element: click a button, drag the window, turn the wheel over it for its size. A window that was hidden completely leaves a dim title bar there, with an eye that brings it back. F7 or Esc goes back to the game. In the development run an operator has the window **Test menu** there (`client/testui/TestTools`): test mode, and seven tabs. "Set" has the meters that never run out, the path, style, step and the dummy, "Skills" the switches of the energy skills, "Fight" those of the rules of the fight, Black Flash and the Zone, "Config" the numbers to tune while playing, "View" the camera, "Effects" one button for each effect, "More" the test windows and the book. A press runs the command its hint names and writes nothing into the chat (`core/command/MenuCommands`); when it cannot work, a red line in the menu says why.

Everything a player changes there is saved to `config/epicfight_sorcery-hud-places.txt`.

## History

The first version of this project (December 2024 to April 2025) targeted Forge 1.20.1: it had Cursed Energy and Black Flash mechanics, Divergent Fist skills with custom animations, and a Cursed Fists weapon. In July 2026 the project was restarted from scratch on NeoForge 1.21.1. In December 2026 the design was rewritten (Game Design v2) and the plan was rebuilt around working with AI agents. The old code is still in the git history, in the commits before *Restart the addon from scratch on NeoForge 1.21.1*.

## License

All Rights Reserved, as declared in `neoforge.mods.toml`.

## Credits

Built on [Epic Fight](https://modrinth.com/mod/epic-fight) and [NeoForge](https://neoforged.net/).
