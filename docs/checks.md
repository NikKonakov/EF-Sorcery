# Pre-coding checks (roadmap step 0.2)

As of 19 December 2026. Read from source code. Nothing here was run in game yet.

**Contents**

1. [Start here](#1-start-here): the four answers and your next steps
2. [Default keys](#2-default-keys): Charge on mouse button 4, Book on H
3. [Epic Fight menu button](#3-epic-fight-menu-button): no API, no button
4. [Advancement ids](#4-advancement-ids): both exist in 1.21.1
5. [Great Swordsman](#5-great-swordsman): no jar to depend on
6. [Still to run in game](#6-still-to-run-in-game): three short checks
7. [Sources](#7-sources): repositories and commits read

Related: [roadmap step 0.2](roadmap-v0.1.md), [Epic Fight guide](research/epic-fight-guide.md).

## 1. Start here

**All four checks from the design doc's "to verify before coding" list have an answer from source. Three still need one run in game.**

| Check | Answer | Confirmed in game |
| --- | --- | --- |
| Free default keys | Charge: **mouse button 4** (first Z). Book: **H** (first B). Both are defaults you can change, and both were changed by the author on Dec 20 after playing | No |
| Button in the Epic Fight menu | Epic Fight has no API for it. Default: no button in v0.1 | Not needed |
| Advancement ids | Both ids exist in vanilla 1.21.1 | No |
| Great Swordsman | It has no published jar, so Gradle cannot load it. Its enum bug cannot reach Sorcery | No |

Next steps:

- [x] Charge: the author chose a side mouse button on Dec 20, after playing; the default is mouse button 4
- [x] Book: the author chose H on Dec 20, after playing, because Ctrl+B switches Minecraft's narrator on
- [ ] Run the three checks in section 6 (estimate: 15 minutes)

## 2. Default keys

**Default: mouse button 4 for Charge and H for Book, both the author's decisions of Dec 20. No mod in the table below binds either.**

Keys already taken:

| Source | Default keys |
| --- | --- |
| Vanilla 1.21.1 | W A S D, Space, Left Shift, Left Ctrl, E, Q, F, T, L, P, C, X, Tab, /, 1 to 9, F2, F5, F11, all three mouse buttons |
| Epic Fight: Sorcery | H (book), mouse button 4 (energy), mouse button 5 (the skills of cursed energy, since Dec 26), F7 (change the interface), 0 (the empty slot beside the hotbar, since Dec 25) |
| Epic Fight 21.17.3 | K (skill editor), Y (emotes), R (switch mode), G (lock on), Left Alt (dodge), Space (mover skill), Left Shift (tooltip, in menus), Left and Right arrows, all three mouse buttons |
| Epic Fight: Skill Tree 21.3.3 | N |
| Drawlade Counter | V, N |
| Great Swordsman | none |
| Devil Trigger (Wither-May-Craft, 1.20.1 only) | V |

Letters free in every row: B, H, I, J, M, O, U, Z.

The vanilla row is the standard Controls list, written from memory. Section 6 checks it on your screen.

**Charge** is held while you move, so it must sit next to W A S D.

| Option | Why | Catch |
| --- | --- | --- |
| 1. Mouse button 4 (default since Dec 20) | Easiest to hold while moving and attacking: the thumb is free. Free in every row above. It is the side button browsers use for "back"; the Controls screen calls it "Button 4" | Not every mouse has a side button; such a player rebinds |
| 2. Z (the first default) | Free in every row above | A stretch for the left hand while holding A; the author found it awkward in a fight |
| 3. V | Best reach from D | Drawlade Counter binds V |

C and X are not offered: vanilla binds them (save and load hotbar), so the Controls screen marks them red.

The **skill key** (the author, Dec 26: the skills of cursed energy get "a second key", not the energy key) is held while he blocks, dashes or parries, so it sits under the thumb too.

| Option | Why | Catch |
| --- | --- | --- |
| 1. Mouse button 5 (default, the agent's proposal) | The second side button, beside the energy key; free in every row above. The Controls screen calls it "Button 5" | A mouse with one side button or none has no place for it. The thumb cannot hold both side buttons at once, so a blow with the Focus and a skill in the same moment need a rebind |
| 2. Z | Free in every row above | The stretch the author found awkward for the energy key on Dec 20 |

A third key is **F7**, "Change the interface" (it came on Dec 21 as "Move the test UI", for debug mode only, and was "Arrange the interface" until Dec 26). Since Dec 22 it frees the mouse for every player to change the mod's interface; since Dec 26 there is no list, and the buttons for the size, the look, hiding and putting back are on each part itself. Since Dec 24 it is also the key that frees the mouse for the buttons on the test panel and the fight log; from Dec 23 to then a key of its own, F8, did that in the development run. The test windows are there in debug mode only. No row of the table has F7: vanilla uses F1, F2, F3, F4, F5 and F11, and Epic Fight uses no function key. Some light level mods default to F7 (from memory, not checked); a player who has one rebinds either key.

The vanilla row lists only keys that can be rebound. Vanilla also has fixed shortcuts that the Controls screen does not show: Esc, F1, F3 and its combinations, and Ctrl+B, which switches the narrator.

**Book** is pressed once, outside a fight, so reach matters less.

| Option | Why | Catch |
| --- | --- | --- |
| 1. B (the first default, replaced on Dec 20) | "B for book". Free in every row above | Backpack and minimap mods often default to B (from memory, not checked). Players in big packs rebind. Ctrl+B is vanilla's narrator shortcut and sprint is Left Ctrl, so B pressed while sprinting most likely switches the narrator too (from memory of vanilla 1.21.1, to confirm in game: hold Left Ctrl, press B) |
| 2. H (default since Dec 20, the author's choice) | Free in every row above, and no vanilla shortcut uses it with Ctrl | No link to the word "book" |
| 3. J | "J for journal" | JourneyMap defaults to J (from memory, not checked) |

**Why the Book key is H and not B.** Minecraft itself toggles its narrator on Ctrl+B, in the world too, and Left Ctrl is the default sprint key. So with the book on B, opening it while sprinting switched the narrator on. The author met this in play on Dec 20 and chose H. The hotkey is checked inside Minecraft's keyboard code before any mod sees the key, so the mod could not swallow it without a mixin into that code, and it does not change the player's accessibility option "Narrator Hotkey" by itself.

A game that already ran with the old default keeps B: Minecraft saves every key in `options.txt` the first time it sees it. To get the new default, open Options > Controls > Key Binds, find "Open Sorcery Book" and press Reset next to it.

A world that was already started with the old default keeps Z: Minecraft saves every key in `options.txt` the first time it sees it. To get the new default, open Options > Controls > Key Binds, find "Charge Cursed Energy (hold)" and press Reset next to it.

Notes for the steps that register the keys (2.6 and M7):

- Register both with `KeyConflictContext.IN_GAME`, as Epic Fight does (`client/input/EpicFightKeyMappings.java`).
- Do not build either key on Epic Fight's `CombatKeyMapping` (`client/input/CombatKeyMapping.java`). It is active only in Epic Fight mode, and its own Javadoc tells other mods not to rely on it and says it may be reworked or removed. Use a plain `KeyMapping`. Book must open in both modes. Whether Charge works only in Epic Fight mode is an open design question for the author; if it should, check `ClientEngine.getInstance().isEpicFightMode()` in Sorcery's own code.
- A key code names a place on the keyboard, not a letter. Z is the bottom-left letter key on any layout; on a Russian layout the same key types "Я".

## 3. Epic Fight menu button

**Epic Fight 21.17.3 has no API for adding a button to its menus. Default for v0.1: no button there. The book opens by its key, the inventory tab and the HUD icon, as the design doc lists.**

What the source shows:

- **Side menu:** its three entries (Settings, Datapack editor, Cosmetics) are a fixed list in code, with no register call (`client/gui/screen/SideBarScreen.java:33-39`).
- **Client hooks:** `EpicFightClientEventHooks` has the groups Camera, Control, Entity, HUD, Registry and Render. None is for screens (`api/client/event/EpicFightClientEventHooks.java:30-77`).
- **Skill editor:** it builds its buttons from the player's skill slots only (`client/gui/screen/SkillEditScreen.java:64-180`).
- **Skill Tree, made by the Epic Fight team:** it does not add itself to an Epic Fight menu either. It has its own key (N) and its own screen (`EpicSkillsKeyMappings.java:15`, `SkillTreeScreen.java:583`).

| Option | What it takes | Catch |
| --- | --- | --- |
| 1. No button (default) | Nothing | None |
| 2. Add a button to the skill editor from outside | NeoForge's `ScreenEvent.Init.Post`, no mixin; `SkillEditScreen` is a public class | The button's place depends on Epic Fight's layout. Epic Fight says it is refactoring its UI code (`client/gui/datapack/widgets/SubScreenOpenButton.java:9`), so the button can land on top of something after an update |
| 3. Ask the Epic Fight team for a hook | An issue or pull request in their repo | Outside v0.1 |

## 4. Advancement ids

**Both ids exist in vanilla 1.21.1 data, so the technique ladder can use them as written in the design doc.**

| Id | Name in the design doc | Granted when | Parent |
| --- | --- | --- | --- |
| `minecraft:nether/obtain_blaze_rod` | Into Fire | The player has a blaze rod (criterion `blaze_rod`) | `minecraft:nether/find_fortress` |
| `minecraft:end/root` | The End? | The player enters the End (criterion `entered_end`) | none |

The data files hold only translation keys (`advancements.nether.obtain_blaze_rod.title`, `advancements.end.root.title`), so the two names are the design doc's.

For any advancement files Sorcery adds: since 1.21 the data pack folder is `advancement`, singular.

## 5. Great Swordsman

**Great Swordsman cannot go into `runtimeOnly`: it has no published jar. Test with a jar you build from its source and drop into `run/mods/`. Its enum bug cannot reach Sorcery.**

Where it is:

- **Source only:** [HaktyGaona/EpicFightModAddon-GreatSwordsman](https://github.com/HaktyGaona/EpicFightModAddon-GreatSwordsman), branch `1.21.1NeoDev`, commit `54675dd` (6 December 2026), version `15.21.01-alpha`.
- **No download:** the repository has no releases. A web search on 19 December 2026 found no Modrinth or CurseForge page.
- **License:** "All Rights Reserved". Do not commit its jar to this repo.

The enum bug:

- **Cause:** Great Swordsman registers the interface `WeaponCategory.class` where its own enum belongs (`GreatSwordsman.java:29`).
- **Effect:** Epic Fight loads weapon-category enums mod by mod, in alphabetical order of mod id, inside one `try` block (`api/utils/ExtensibleEnumManager.java:34-57`). At `greatswordsman` the call fails, Epic Fight logs `... is not an Enum class!` and stops the loop. Mods whose id sorts after `greatswordsman` do not get their weapon categories loaded.
- **Sorcery is safe twice.** It registers a skill-slot enum, which is a separate list. And `epicfight_sorcery` sorts before `greatswordsman`.
- **Expected in the log:** one Epic Fight error line with "is not an Enum class!". It is Great Swordsman's, not Sorcery's.

Great Swordsman also changes Epic Fight for every mod: it ships three mixins (dodge animation, living entity patch, parry skill), and the [Epic Fight guide](research/epic-fight-guide.md) (section 10) notes a longer parry window, new roll costs and dodgeable damage. So test Sorcery's balance without it, and use it only for the start-up check.

To get the jar (not tried: my session cannot build NeoForge projects):

1. `git clone -b 1.21.1NeoDev https://github.com/HaktyGaona/EpicFightModAddon-GreatSwordsman`
2. In that folder run `gradlew.bat build`. The jar appears as `build/libs/greatswordsman-15.21.01-alpha.jar`.
3. Copy the jar to `run/mods/` in this repo. Create the folder if it is missing; `run/` is git-ignored.
4. Run `gradlew.bat runClient`. NeoForge also loads mods from the game folder's `mods/` in a dev run.

## 6. Still to run in game

**Three checks, one `runClient` session. Tick each when done.**

- [ ] **Keys:** open Options > Controls > Key Binds and look for the lines "Charge Cursed Energy (hold)", "Open Sorcery Book" and "Change the interface" (on F7, not marked red). Expected: Charge is on "Button 4" (the Charge key of step 2.6; on Z if your options file is from before Dec 20, see the note in section 2), and on H only "Open Sorcery Book" (the book key of M7; on B if your options file is from before the change, see the note in section 2), neither marked red.
- [ ] **Advancements:** in a world with cheats, run `/advancement grant @s only minecraft:nether/obtain_blaze_rod`, then `/advancement grant @s only minecraft:end/root`. Expected: each answers that the advancement was granted.
- [ ] **Great Swordsman:** with its jar in `run/mods/`, the game reaches the title screen, a world opens, R switches to Epic Fight mode and a punch lands. Then remove the jar.

## 7. Sources

**Five repositories, read at these commits on 19 December 2026.**

| Repository | Read for | Commit |
| --- | --- | --- |
| [Epic Fight](https://github.com/Epic-Fight/epicfight/tree/1.21.1), branch `1.21.1`, version 21.17.3 | Default keys, menus, client hooks, enum loader | `4891037` |
| [Epic Fight: Skill Tree](https://github.com/Antikythera-Studios/epicskills), version 21.3.3 | Default key, how it opens its screen | `49b6bd1` |
| [Drawlade Counter](https://github.com/iceberries/EpicFightDrawladeCounter-1.21.1) | Default keys (`client/input/EFDCKeyBindings.java`) | `c8b59fd` |
| [Great Swordsman](https://github.com/HaktyGaona/EpicFightModAddon-GreatSwordsman) | Keys (none), enum registration, mixins, build setup | `54675dd` |
| [misode/mcmeta](https://github.com/misode/mcmeta/tree/1.21.1-data), tag `1.21.1-data` | The two advancement files | `aacd2a4` |

The Devil Trigger key comes from `docs/research/notes/r7-addons-c.md`. The pinned Epic Fight jar is 21.17.3.1; the source branch reads 21.17.3.
