# EF-Sorcery agent coordination

As of: 2026-12-28

1. [Start here](#1-start-here): what is open, how work arrives
2. [Where things are](#2-where-things-are): one row for each area
3. [Animation clips](#3-animation-clips): who changes them, and what moves with them
4. [Rules for an effect](#4-rules-for-an-effect): particles and pictures
5. [Codex](#5-codex): deliveries from outside
6. [Sources](#6-sources): the author's words

Related: [AGENTS.md](../../AGENTS.md) (rules of the code), [pr-gate.md](pr-gate.md) (the check before the author plays), [steps.md](../plan/steps.md) and [decisions/](../plan/decisions/README.md) (steps and decisions)

## 1. Start here

**One pull request is open at a time, and all work goes onto its branch as finished commits.**

- [ ] Read in `AGENTS.md`, "One pull request at a time", which one is open now
- [ ] Find your area in section 2 and read what has to stay true there
- [ ] Two agents never change the same package at once. If your work needs a package another agent is changing, ask before you start
- [ ] When you are done, correct the row of your area if it no longer says the truth. It says what is, not what was: the history is in Git and in [decisions/](../plan/decisions/README.md)

This file authorizes nothing: merging is the author's word alone.

`EpicFightSorcery.java`, `lang/en_us.json` and the classes of `core/config/` are touched by most work. Pull just before you change them, and push soon after.

## 2. Where things are

**The game's code is all made by the Claude agents. Nobody owns an area: the open pull request's agents share them out.** Every package has its line in the project layout of `docs/agents/code-map.md`; here is what a new agent would get wrong.

### Player, energy and rules

| Area | Where | What has to stay true |
|---|---|---|
| Player data and what clients are told | `core/data/`, `core/network/` | A new thing a client has to know goes into `SorceryView` (roadmap question 156), a packet of its own only for a moment |
| Settings | `core/config/` | A number is a setting, a damage number a line in `DamageKey`. A setting never changes its name: players have files. A number that differs between balance profiles is a line in `ProfileNumber`. A new start value for an old key goes through `OldConfigKeys` |
| Commands | `core/command/` | One command, few words |
| Cursed energy and Focus | `energy/focus/` | Whoever makes somebody a Sorcerer in a new way gives the first Focus: `if (data.awaken()) FocusCharge.firstFocus(player)`. Another way to pay for a block has to be told to `CeGuardSkill.plainBlock`. A price is a `CeCost` (points and a share of the full bar) and only `CeModel.priceOf` makes a number of it; `EnergySkill.price()` has done so already |
| Feats and progress | `progress/feat/`, `progress/book/`, `client/book/` | Progress is given with one call, `FeatGrants.earn(player, feat)`: it records the feat, opens what it opens and tells the player |
| What counts as a real fight | `combat/rules/FightVerdict.java` | Whoever needs "does this count?" asks `CombatTracker.verdict` (roadmap question 163) |
| Relic, mobs, loot, awakening | `world/item/`, `world/entity/`, `world/spawn/`, `progress/awakening/` | A new item in `SorceryItems` shows in the creative tab by itself |
| Skill slots of a Sorcerer | `combat/guard/SorcererSlots.java`, `combat/guard/SkillSlotRules.java` | A closed slot or a forbidden skill is an entry there. How it looks follows by itself (`client/SkillLocks`) |

### The fight

| Area | Where | What has to stay true |
|---|---|---|
| Fighting styles, the step ladder, ordinary hits | `combat/fist/`, `registry/SorceryFightingStyles.java`, `registry/SorceryStyleHits.java` | Every hit follows attack speed. The pause after a hit is `BlowPause`, also for counters and specials |
| A style with its own weapon | `combat/weapon/`, `registry/SorceryWeaponHits.java`, `mixin/WeaponCapabilityMixin.java` | Which weapon belongs to which style is `OwnWeapons` alone. The weapon keeps Epic Fight's damage, reach, guard, sprint and air hits: only the ground combo and the stance are replaced. A new hit begins in the pose in which the one before ends (`WeaponSeriesClipsTest`) |
| Divergent Fist, the second impact | `combat/divergent/` | It is no technique, and a step is no stage (`AGENTS.md`) |
| Timed hit of Mastery | `combat/divergent/TimedHit.java`, `TimedHitRules.java`, `energy/focus/EnergyKey.java` | One key means two things: a tap at the touch times the blow, a key that stays down gives energy to what follows. While a special runs the key is the special's |
| Skills of cursed energy | `energy/skills/`, `client/SkillKeyClient.java` | They ask `SkillKey.isOn`, never the energy key. The price goes through `CursedEnergy.spend`; whether a Sorcerer has a skill, through `EnergySkill.has`, which looks into his skill tree. Damage of a skill that is no blow goes through `Prick`; what it does to him besides (a flinch, a fall) comes after it. The clip of the push off the air carries the push itself: `AirPushes` lets it happen only after a press that meant it (`CursedJumpState`), so another skill can play the picture alone. A variation is an `EnergySkill` of its own that its skill asks before it does its own thing (`Thorns`, `Pierce`), so the two never happen for the same blow. Where it takes the place of the skill as a whole, an enum says which form is his and what differs (`OutburstForm`, `BreakFreeForm`, `ReboundForm`). A shot that a skill sends off with another strength than it came with carries that strength itself, and its hit is dealt by `SentShot`, not by the game. What slows a body for a while is a `combat/rules/AttributeMark`. The Warding Ring listens after his own defence and before what counts a blow that got through, so a blow he stops himself never uses it up, and its parry goes through `ForearmBlock` and `CeGuardSkill.parriedForHim`. A press of the energy key that a skill has used calls `FocusCharge.pressTurnedOutATimedHit`, or the next blow takes the Focus because of it. The Surface Stride is asked on both sides of the game, because both work out where a player stands: its state (`StrideState`) must follow from what both know, and `mixin/LiquidBlockMixin` asks nothing else. A kick off a wall comes before a push off the air and uses its clip (`WallVault.meets`, asked by `AirPushes`). Which blows are ordinary ones for a skill is `OrdinaryBlow`. Whom the Cursed Sense shows is known only on his own client (`client/fx/SensedOnes`) What a skill costs a player right now is `EnergySkill.priceFor(player)`, not `price()`: the Risk vow changes it. What the vow does to a gain, a price or a speed is a factor of `RiskVow` that is 1 without it, so nobody asks for the vow itself |
| Skill tree | `progress/tree/`, `client/book/TreeView.java`, `core/config/TreeConfig.java` | The rules are plain Java in `PointWell` (what may be bought, what a change costs) and `TreeDraft` (the page). `SkillNode` lists every node; one without code is `PLANNED`. A new skill sets its node to `BUILT` and names it in `EnergySkill`; `SkillNodeTest` fails if one of the two is missed. The id of a node is saved, so it never changes. Only `SkillTreeChanges.confirm` changes the tree of a player |
| Ancient Vows | `progress/vow/`, `energy/vow/`, `core/config/VowsConfig.java`, `world/item/VowScrollItem.java`, `loot_modifiers/scroll_of_*.json` | A vow is one constant of `AncientVow`; its id is saved and names its scroll, its files and its section of the settings. `Vows` (part of the saved `SkillTree`) says which are found and which one is kept, `AncientVows.keeps` is the one question a rule asks, and only `AncientVows.choose` changes the slot. What a vow does is one class in `energy/vow/`; what it makes of damage goes through `VowDamage`. The damage types of the skills are the tag `energy_skill`: a new skill that hurts goes into it |
| Special moves | `combat/special/`, `registry/SpecialClips.java`, `registry/SorcerySpecials.java` | **What a special is stands on its card, `combat/special/SpecialCard`:** key, what opens it, which hit the series goes on with, its forms, how Focus is paid, the price in stamina and rest, what protects it. The server, the slot, the book and F7 read the card and keep no list of their own. Numbers that are tuned stay in the config, phases and blows in `SpecialMove`. What may begin is asked from `SpecialRules` alone: the slot, the book and the press all ask it (`combat/special/SpecialPress`). F7, tab Specials, takes one form of one special away for a tester (`combat/special/SpecialForms`). `SpecialMoves` runs the move, `SpecialBlows` is the blow that lands, `SpecialEffects` what it does to the enemy, `SpecialProtection` what gets at the player meanwhile. A new special needs its phases, its blows, its clip and its two texts, or nothing compiles or a test turns red |
| Specials with Focus, from Mastery on | `combat/special/StrengthenedForm.java`, `combat/special/BaseForms.java`, `combat/special/BrawlerForms.java`, `combat/special/VanishingForms.java`, `combat/special/PowerhouseForms.java`, `combat/special/TricksterForms.java` | A move's new part is one class in the file of its style; the Brawler's two that vanish have a file of their own. `Strengthened` is the only door: `SpecialMoves`, `SpecialBlows` and `SpecialAims` name no form. The energy is in the new part or in the blow, never in both, and the Focus is taken when the part comes. A move without a form keeps the late second impact (roadmap question 303). F7, Fight, "Focus specials" switches all new parts off for a tester, the tab Specials one at a time |
| What a press of the energy key gives | `combat/special/PressDecision.java`, `combat/special/PressFacts.java` | The rules stand in `PressDecision` alone, without Minecraft; `PressFacts` brings it what the world knows. The press, the Focus on its way and the ring at the crosshair ask there. What a special costs in cells stands on its card, `SpecialCard.turnsWithFocus(n)`; the share of the bar it comes to says `SpecialCharge.priceOf`. A new rule goes there and into `PressDecisionTest`, never into a form |
| Block, parry, counters, dash, dodges | `combat/defense/`, `combat/guard/` | The one sound and sign of a parry is `ParrySign`; a block with bare arms is shown by `SpecialFx.blowBlocked`, from the guard and from `ForearmBlock` alone. A blow that goes past a dash or dodge is told to `PerfectDodges.blowWentPast`, from `StyleDefense.missed` alone; what a perfect dodge gives back is `PerfectDodgeRules.comesBack` |
| Stamina | `combat/rules/Stamina.java` | What is true of every price (half in the Zone) and what fills or lengthens the bar stands here. What one special costs follows from its `Effort` on `SpecialCard` and is asked from `SpecialPress.staminaFor`; the price of a dash or a dodge is in `combat/defense/DefenseNumbers` |
| Holding an enemy, stuns, pushes | `combat/rules/HoldStun.java`, `combat/rules/Stuns.java`, `combat/rules/HoldRules.java` | A stun always ends. A new counter or special needs no call of its own |
| Black Flash and the Zone | `combat/flash/`, `combat/special/BlackFlash.java`, `client/SpecialSeal.java`, `client/SealStamps.java`, `client/ZoneMusic.java` | The gauge counts from the step Black Flash on. What an ordinary attack with energy costs is asked of `DivergentFist.planFist`, because in the Zone it is nothing. How long the Zone still lasts is `SorceryView.zone()` (`combat/flash/ZoneView`), for every player that is seen: ask `secondsLeft(now)` and count nothing yourself. When its music begins and stops is `client/ZoneMusicCue`; a new piece keeps its names apart from those of the template pack. What the fighter reads about it stands on the special's slot and nowhere else: `client/SpecialSeal` (gauge, glow, price) and `client/SealStamps` (keys, read from the cards), and both ask `client/FlashReady` whether a press is one. What it looks like on his body is his own choice (`ZoneView.look`, chosen in `client/fx/ZoneBodyLook`); each look keeps ten pieces that can be counted. While the picture of a Black Flash stands nothing else moves, stuns or fells whom it holds (`FlashHold.isHeld`) |
| The Moves page with Focus | `client/book/MovesView.java`, `combat/special/Strengthened.java` | A special that gets a new form with Focus needs three texts beside its own: `.focus` (its name then), `.focus.short` (a few words below it) and `.focus.desc` (the hint). A special that is another move in the Zone needs `SpecialMove.hasAFormInTheZone` and the text `moves.zone.<id>`. A GameTest names the ones that are missing, and the ones that are too many |
| Hit-stop | `combat/hitstop/`, `client/hitstop/` | A heavy move calls `HitStop.play`; another heavy blow is one line in `SpecialHit.isHeavy` |
| Main hand | `combat/hotbar/` | Whoever needs the main hand asks `getMainHandItem()`, never `inventory.getItem(inventory.selected)`: a Sorcerer has a slot beside the hotbar (roadmap question 189) |

### What the player sees and hears

| Area | Where | What has to stay true |
|---|---|---|
| Interface | `client/ui/`, `client/hud/` | Every part is declared with `UiBuilder`, except the signs that belong to the crosshair and cannot be moved (`ZoneArrows`, `FocusCueSign`, `JumpChargeSign`, all at `CrosshairPlace`). A look of the energy display reads `EnergyStatus` alone and wraps itself in `FocusSignsMark` |
| Book | `client/book/` | Every new page needs a row in `BookTab`. The guide to the moves takes its list from the rules; a changed move needs its two texts read again, no test notices an old text |
| Icons of the specials | `combat/special/SpecialIcons.java`, `textures/gui/skills/weapon_innate/special/` | The picture has the name of the move's id |
| Sounds | `effects/sound/`, `registry/SorcerySounds.java`, `sounds.json` | A hit and a special get their sounds by themselves (`BlowSounds`). A new blow of a special names what meets the enemy in `combat/special/BlowContact`, and `LandingSound` makes the hit and what lies under it from that; what is heard once for each blow and not for each enemy is not called `hit.*`, because `CrowdSound` multiplies those. The landing after a leap is read from the pose (`ComesDown`), so a new clip needs nothing for it. Ringing is kept for the parry, and only where an arm meets the blow: the Trickster's parry from far gets him out of its line and is heard as air (`ParrySign`). The server plays the sounds of a fight; the sound of a perfect dodge, the tick of each spark before a Black Flash and the breath under a step of the quick dash are played by the clients with their pictures, and the knocks of a special that is not ready by the client that pressed (`SpecialPress`), because a press that gives nothing never reaches the server. The skill key's own player hears his key light the energy and put it out from his client too (`client/SkillKeyClient`, rule `energy/skills/SkillKeyHeard`), where the server shows that energy on his forearms. A sound gets a switch in the test menu with one line in `client/fx/SwitchedSounds`: each client leaves the sound out, or plays the one from before in its place, as it is about to play it. The moments that differ between the two sets of sounds are in `client/fx/SoundMoment` alone, with who asks for each: a picture that moves its phase moves that one line. A Black Flash of the second set takes the place of the hit of its blow (`BlowGivesWay`). Cursed energy has one voice (`effects/sound/EnergyVoice`), the Focus has the bowl (`focus.on`) |
| Effects in the world | `client/fx/`, `effects/moments/`, `textures/effect/effects.png`, `energy/focus/ChargeEffects.java` | Drawn by the mod: a new one is a `DrawnEffect` made of the pieces of `Brush`, with its place in `EffectSheet` and its button in `EffectSwitches`. The picture of a blow travels with the hit-stop. When what of a Black Flash is seen says `combat/flash/FlashPhases`, for sounds too, as a share of the freeze that is set; how many, how large and how long is `client/fx/FlashLook`. Something that lasts is a value of `SorceryView`, something that happens once an `FxMoment`. What a special does to the air and the floor beside its hits stands in `combat/special/SpecialTraces`, one line for each move (the compiler asks); a row of quick blows and a stance have none |
| Hints at later versions | `progress/hint/` | A hint promises nothing: no mechanic, no date, no name |
| Test panel and fight log | `dev/testui/`, `client/testui/`, `dev/fightlog/` | They only read the game. What a tester switched is saved with him and pressed again when he is back (`dev/testui/KeptSwitches`). A rule may ask one thing: its own `Testers`, whether this tester has turned it |
| Test switches of the client | `client/dig/`, `client/ShoulderCamera.java`, `client/ui/ClientSwitch.java`, `client/testui/ShownSwitches.java` | Development run only. What the client draws asks its `ClientSwitch`, never the test UI |

### Checks

| Area | Where | What has to stay true |
|---|---|---|
| Automatic checks | `.github/workflows/build.yml`, `tools/ci/`, `docs/agents/ci.md` | A new rule comes with its test in `tools/ci/test_check_repo.py` |
| Tests in a running server | `gametest/` | One class for each area, a player from `TestPlayers` |

## 3. Animation clips

**A clip is changed only when the author asked for it, and he sees the old and the new one as a film first.** Since Dec 23 the Claude agents draw the clips; one agent at a time for each style.

Paths: `assets/epicfight_sorcery/animmodels/`, `registry/SorceryAnimations.java`, `registry/SorceryMovesets.java`, `registry/SorceryItemPresets.java`, `docs/content/animations.md`, `tools/clean_animations.py`.

When a clip changes, these move with it:

1. Its times: `registry/SorceryStyleHits` for a hit, the class of the style beside `registry/SorcerySpecials` for a special, `registry/SorceryDefense` for a block or a dodge
2. The clips before and after it: the last picture of one is the first of the next
3. Its sound, when a step or a landing moved (`effects/sound/FootSounds`)
4. The clip check of the gate, over every clip in play

New clips are registered after the old ones. The order of registration gives a clip its number. Drawings nobody has chosen yet (`biped/lab`) lie in `src/gametest/resources/` and are registered by `gametest/StudyClips`, behind all others.

## 4. Rules for an effect

**An effect shows what the rules decided. It never decides anything itself.**

1. The server decides and sends the moment. The client draws it.
2. The mod's own code comes first and works without a library. Lodestone stays an option behind an adapter.
3. A colour says which energy it is: blue is the Focus, violet is cursed energy, a style has its own. The shape says who strikes. Readable by day and by night, and from behind the player.
4. An effect does not hide the enemy or the fist.
5. A setting turns effects down or off, and every group has its button on the tab Effects of the test menu.
6. Everything is drawn from scratch. Nothing is copied from the anime or from other mods.

## 5. Codex

**Codex has pushed nothing itself. What it makes comes as one archive and is brought in by [codex-intake.md](codex-intake.md).** Three of its motion studies are in the repository, out of the game, in `docs/archive/unused-moves/clips/lab/`; six more can be watched in the development run (`docs/content/animations.md`, "Studies to watch").

- Codex makes animation clips and nothing else.
- An intake adds files and registrations at the end. It changes no clip and no registration that is there.
- The gameplay rules of a hit (when it counts, damage, times, what is sent) are always the mod's own code.

## 6. Sources

- The author, 2026-12-20: one agent side writes the game, Codex makes the media
- The author, 2026-12-22: Claude works on textures and particles
- The author, 2026-12-23: sound and the standard animations too
- The author, 2026-12-25: one pull request with functionality at a time, agents work on it in parallel, a lead agent checks the whole after the merge
- The long register of who made what, up to 2026-12-26: this file at commit `06822365`
