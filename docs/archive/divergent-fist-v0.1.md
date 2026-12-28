# Divergent Fist v0.1: detailed plan for PR 36

As of: 2026-12-21. For the coding agent of PR 36. Repository path: `docs/archive/divergent-fist-v0.1.md`.

> **Finished on 2026-12-26: #36 is in `main`.** This plan is kept for its reasons and is no brief any more. Where it and the code differ, the code is right. The largest difference: nobody charges the Focus by holding a key. Good fighting fills it, and the key puts it into the next blow (roadmap question 173).

## Contents

1. [Start here](#1-start-here): what to do now, where to stop
2. [How to use this file](#2-how-to-use-this-file): so that no detail is lost
3. [What the author wants](#3-what-the-author-wants): his reasons
4. [Words](#4-words): one meaning each
5. [Numbers](#5-numbers): every value in one place
6. [Block 0](#6-block-0-main-comes-in): main, names, panel
7. [Block 1](#7-block-1-damage-and-profiles): damage and profiles
8. [Block 2](#8-block-2-the-four-steps): the four steps
9. [Block 3](#9-block-3-specials-flow-and-the-timed-hit): specials, flow, timed hit
10. [Block 4](#10-block-4-book-and-screen): book and screen
11. [Block 5](#11-block-5-codexs-clips): Codex's clips
12. [Block 6](#12-block-6-hardcore): Hardcore stamina
13. [Block 7](#13-block-7-checks-and-hand-over): checks and hand-over
14. [Do not build](#14-do-not-build): kept for later
15. [Decision list](#15-decision-list): every decision with its check
16. [Traps](#16-traps): found in the code
17. [Sources](#17-sources)

## 1. Start here

**Do blocks 0 and 1 now, check them in rounds, ~~then stop. The author plays test 1 before anything is built on top.~~ then go on to block 2 and stop after it (changed by the author on Dec 22, row 1.17). He can play test 1 at any time.**

- [x] The test panel (its own small pull request) is in main: pull request #41, merged on 2026-12-22, main `acbe713`
- [x] Commit this file to the branch of PR 36 as `docs/archive/divergent-fist-v0.1.md`
- [x] Block 0: main into the branch, own values into the panel
- [x] Block 1: damage and profiles: commit `e788e6a`, three checks green, with the command scheme of Dec 22
- [x] Block 2: the four steps, with the book's Style tab (#43) merged in and the author's two requests after test 1 (rows 2.16 and 2.17), Dec 22
- [ ] Critic rounds until a round finds nothing to fix (section 13 says how)
- [ ] The three checks are green on the last commit
- [ ] Short list for test 1 at the top of the PR's "Test on your PC". ~~Then stop and report~~ Dec 22, the author: report, and go straight on to block 2; stop and report after block 2

PR 36 stays a draft. It goes into main only on the author's word. Only the panel's own pull request had permission to merge without his look.

## 2. How to use this file

**The author's biggest worry is that details get lost in a long context. This file is the memory, not the chat.**

1. Read this whole file at the start of every block, and again after your context was shortened.
2. Before a block, copy its decisions from section 15 into your working list.
3. Work decision by decision. When one is done, write the commit and the test name into its State cell, in the same commit.
4. Never delete or reword a decision. If the author changes one, strike it through, add the new one with the date and his words.
5. If the code makes a decision impossible, or two decisions disagree: finish the rest, write the conflict into your report, and take the option that is easiest to undo.
6. A choice this file does not settle: take the simplest one, put it in the config if it is a number, and add it to roadmap section 14 as a new question with your default.

Every decision has a source tag:

| Tag | Meaning | May you change it? |
|---|---|---|
| A | The author's own words | No |
| P | In the build proposal he approved on Dec 21 | No. Report it if it does not work |
| D | Filled in by the coordinator after that, not seen by him | Yes, if the code gives a good reason. Say so in the report |

## 3. What the author wants

**Main problem, in his words of Dec 21: "we deal too much damage. This is the main problem."**

- **Why it happens today.** At Control a full Focus costs 20 CE. The five punches it powers return about 25 CE. Charging is free, so energy never ends.
- **Where damage should grow.** The punch scales little. The delayed energy scales more.
- **What the late hit is for.** It hits about a second after the punch, deals damage and stuns. That is the identity of Divergent Fist.
- **No locked fun.** He rejected main moves locked behind progress: it is either pointless or a grind. Every move works from the first step.
- **Progress must be felt.** Neighbouring steps differ in something the player does, not only in a number.
- **Three moods.** Canon is close to the anime. Balanced is the default. Hardcore is not low damage: it is stamina and precise hits, "high risk, high reward".
- **Style is not technique.** Divergent Fist is a fighting style. Innate techniques come in later releases.
- **One style now.** The special moves of this work are for the base style. The other three share the ladder and get their clips.
- **Prototype first.** The interface must work and be readable. Beauty comes with roadmap step 8.4. For the book he changed this on Dec 22: decisions 4.13 and 4.14.
- **Numbers in the config.** He wants to change any of them without code.

## 4. Words

**Use these words in code, texts and reports. One word has one meaning.**

| Word | Meaning | In code |
|---|---|---|
| CE | Cursed energy, the big pool, 100 at most | `cursedEnergy` |
| Focus | The small bar filled with the charge key, 0 to 1. Main still says Buffer until PR 36 | `focus` |
| Share | The part of a full Focus one punch spends: 1 divided by the impacts of the step | new |
| Second impact | The energy that lands after the punch | `DivergentFist.strike` |
| Step | Lag, Echo, Rhythm, Mastery: how well the style is known | new `StyleStep` |
| Stage | The old technique ladder (Spark, Control, Mastery, Maximum). Stays in code for later | `TechniqueStage` |
| Timed hit | A tap of the charge key at the moment of the hit | new |
| Special | A strong move on Epic Fight's weapon skill key | new |

"Mastery" exists twice: as a style step and as an old technique stage. Name the code so that nobody can mix them up.

## 5. Numbers

**All of them are calculated, before armor. Nobody has measured them in game. All live in the config.**

Per profile:

| Value | Balanced (default) | Canon | Hardcore (block 6) |
|---|--:|--:|--:|
| Energy damage per full Focus: Lag | 6 | 10 | 10 |
| Echo | ~~8~~ 9 (Dec 22, the author after test 1: the second impact of the old Control stage a little stronger; row 2.16) | 14 | 14 |
| Rhythm | 10 | 18 | 18 |
| Mastery | 12 | 22 | 22 |
| CE back per point of punch damage | 0.5 | 1.0 | 0.5 |
| CE per point of damage taken | 0.25 | 0.5 | 0.25 |
| Stamina rules | off | off | on |

The same in every profile:

| Value | Number | Today in PR 36 |
|---|--:|---|
| Plain Sorcerer punch | 3.75 | 3.75, unchanged |
| CE cost of a full Focus | 20 | 20, unchanged |
| Extra damage of the charge on the fist | 0 | +6 |
| Extra damage of the charge on a weapon | +3.6 | +3.6, unchanged |
| CE from a second impact | 0 | 0, keep it |
| Impacts per full Focus | 1, 2, 3, 4 | 1 at Spark, 5 at Control |
| Delay of the second impact | 1.0 s | 1.0 s, unchanged |
| Stun of the second impact | 0.8 s | 0.8 s, unchanged |
| Focus hold after charging | 20 s | 20 s, unchanged |

One formula gives the damage of every impact:

```
impact damage = energyDamage(step) x Focus spent x armor strength x style's impactDamage
```

Examples in Balanced: Lag spends 1.0, impact 6. Echo spends 0.5, impact ~~4~~ 4.5 (Dec 22, row 2.16). Mastery spends 0.25, impact 3.

Hits to kill a zombie (20 health, armor ignored, one full Focus, no recharging). Use this table as a unit test:

| Profile | Lag | Echo | Rhythm | Mastery |
|---|--:|--:|--:|--:|
| Balanced | 4 | ~~4~~ 3 (Dec 22, with Echo at 9; row 2.16) | 3 | 3 |
| Canon and Hardcore | 3 | 2 | 3 | 3 |

Hardcore stamina, for a player with 15:

| Action | Stamina |
|---|---|
| Punch that lands | costs 1.5, gives 0.75 back |
| Punch that misses | costs 3 |
| Timed hit at Mastery | gives the whole 1.5 back |
| Full charge | costs 3 |
| Zero stamina | punches still work, carry no energy, and charging stops |

## 6. Block 0: main comes in

**Main holds the test panel with old names. PR 36 keeps its new names and shows its own values in the panel.**

1. Merge main into `claude/step-3-3-divergent-fist-stages`. A normal merge, no rewritten history.
2. Where main says Buffer and PR 36 says Focus, Focus wins: code, texts, config, panel.
3. The panel must work after the merge exactly as in main: switch, dragging, saved positions.
4. Register PR 36's values: Focus and its hold time left, technique stage, kills by the second impact, impacts on their way and the time to the next one, damage and stun of the last impact, fighting style and its numbers, last hit of the combo.
5. A later block adds its own values to the panel in the same commit that adds the value.

Done when: a debug player sees the values of point 4 change in a fight, and a player without debug mode is sent none of them.

## 7. Block 1: damage and profiles

**The charge moves from the fist to the second impact, and a charge can no longer pay for itself.**

Rules:

1. A charged fist hit deals plain punch damage. The energy damage arrives with the second impact, by the formula of section 5.
2. A weapon's charged hit does not change.
3. Because the fist gets nothing from the Focus any more, a fist hit on which the technique does not fire spends no Focus. This covers: Focus below the price, a second mob in the same swing, another player as the target. Today such a hit burns the Focus for bonus damage; without the bonus it would burn it for nothing.
4. The one way to wake the technique stays in this block: the first real-fight punch with a full Focus gives Spark. Block 2 replaces it.
5. The second impact gives no CE.
6. The profile decides `energyDamage`, `ceGainOnHitDealt`, `ceGainOnHitTaken`. In each profile the CE for a hit taken stays below the CE for a hit dealt.
7. `balance.profile` gets `BALANCED` (default) and `CANON`. The old value `PVE` in an existing file must end as `BALANCED`, without a crash. `HARDCORE` appears only in block 6, so nobody can pick an unfinished profile.
8. ~~`/sorcery set profile balanced|canon`~~ Dec 22, the author's command scheme: `/sorcery config`, and in one step `/sorcery config profile balanced|canon`: operators only, one profile for the whole world, works at once without a restart, survives a restart, and answers with the new numbers in one line.
9. Test 1 has no four steps yet. Spark uses Lag's numbers (price 1.0, fires at 0.9). Control uses Echo's numbers and Echo's price of 0.5.
10. The style multipliers keep working: `fistDamage` on the punch, `impactDamage` on the impact.

Config: one section per profile, one source for each number. Remove the old keys that would now say the same thing twice (`ce.gainOnHitDealt`, `ce.gainOnHitTaken`, `divergent.impactDamage`), and name them in the PR text.

Where: `core/config/SorceryConfig`, `combat/divergent/DivergentFistRules` (`Tuning`, `Plan`, `planHit`, `impactDamage`), `combat/divergent/DivergentFist` (`planHit`, `strike`), `energy/focus/FocusCharge.spendOnHit`, `energy/focus/CeModel.chargedHit`, `energy/focus/CeTuning`, `energy/focus/CursedEnergy`, `core/command/SorceryCommand`. Texts: `book.epicfight_sorcery.stage.*.desc`, the line above the hotbar, ~~`/sorcery inspect`~~ `/sorcery stats` and `/sorcery stage` (Dec 22: in the command scheme `inspect` became `stats`), `/sorcery config`.

Tests to write or change:

- Zombie table of section 5 for Lag and Echo in both profiles
- For every profile, step and fighting style: CE returned by the punches of one full Focus is lower than its 20 CE price. The worst case is Canon, Mastery, Braced: 4 x 3.75 x 1.25 = 18.75
- A fist hit below the price keeps its Focus
- A weapon hit adds the same damage as before
- The impact gives no CE, on the running server
- Switching the profile changes the next hit, on the running server
- An old config with `PVE` loads
- `TechniqueGameTests` and `FightRulesGameTests` expect the +6 on the fist today: change the expectation, do not delete the test

Test 1 for the author, at most 8 steps, about 15 minutes:

1. Delete `run/config/epicfight_sorcery-server.toml`, start the game, new world.
2. Panel visible, drag it, leave the world, enter again: same place.
3. Commands that make him a Sorcerer with Control and the base style.
4. Balanced: five zombies.
5. ~~`/sorcery set profile canon`~~ `/sorcery config profile canon` (Dec 22): five zombies.
6. The same with Spark if he likes.
7. Questions for him: which profile feels right, does energy run out at a good moment, is the plain punch still too strong.

If Balanced still feels too strong, the next number to lower is the plain punch. That is his decision after test 1, not yours now.

~~**Stop here.** Blocks 2 to 7 start after his answer to test 1.~~ Dec 22, the author ("Yes, start" to the question whether the agent goes on to the steps without waiting for test 1): block 2 starts right after block 1 is checked; he plays test 1 whenever he likes, and his answer goes first when it comes. The stop is after block 2.

## 8. Block 2: the four steps

**A new style ladder replaces the Spark and Control rules. All moves work from Lag.**

| Step | Impacts per full Focus | New for the player | Earned by |
|---|--:|---|---|
| Lag | 1 | Energy lands 1 s late and stuns | Every Sorcerer starts here |
| Echo | 2 | Two stuns overlap, about 1.3 s together | 5 kills by the second impact |
| Rhythm | 3 | A special breaks into a dodge, a recoil or the end of a hit without waiting (until Dec 24 also: only from here on out of a series, see roadmap question 146) | One clean series |
| Mastery | 4 | Specials carry energy, with all the Focus that is left (the author, Dec 25, roadmap question 185). A choice on every hit: late energy with a stun, or energy at once with more damage | Kill a Cursed mob without being hit |
| ??? | | Locked line, only in the book | Cannot be earned in v0.1 |

Rules:

1. New enum `StyleStep` in `data/`, with saved ids of its own. A new saved field. `TechniqueStage` and its saved value stay, unused by the fists.
2. A save without the new field: Control or higher becomes Echo, everything earlier becomes Lag. A save must never fail to load.
3. A Sorcerer has Lag from the start. The feat "first full Focus hit" no longer gates anything.
4. Progress is one for all four fighting styles.
5. Counters live on the server, are saved, and count only for the next step. Each starts from zero when its turn comes.
6. Only a real fight counts: the shared rules `FeatGrants.mayEarn` and `FeatGrants.counts` (a mob that attacked, no creative, no spawner mobs). Since Dec 25 debug mode lifts these for the tester (roadmap question 163).
7. Echo: 5 kills by the second impact.
8. Rhythm: a clean series is 6 hits landed, at most 3 s between two hits, no hit taken. A break sets the count to 0.
9. One swing counts as one hit, however many mobs it touches. Second impacts do not count as hits. A blocked hit that takes no health does not break the series.
10. Mastery: kill one Cursed mob without losing health to anything from the first blow of that fight to the kill.
11. The second way: 60 minutes of real combat at the current step opens the next one.
12. A step is announced as today: gold title, chat line, toast (`ProgressNotice`).
13. ~~`/sorcery set step lag|echo|rhythm|mastery`~~ `/sorcery stage lag|echo|rhythm|mastery` (Dec 22, the author's command scheme, row 2.13) for testing.
14. Price of a punch = 1 divided by the impacts of the step. With less Focus than the price, nothing is spent. At Lag the technique fires from 0.9, so a tiny leak does not spoil a full charge.
15. The four old technique feats stay in code but leave the book's Feats tab, because they cannot be earned in v0.1.

Config: impacts per step, kills for Echo, hits and gap of the clean series, combat minutes per step.

Where: `core/data/StyleStep`, `core/data/SorceryData` (codec), `core/data/SorceryView`, `progress/feat/Feats`, `progress/feat/Feat`, `combat/divergent/DivergentFist`, `combat/divergent/DivergentFistRules`, `combat/rules/CombatTracker`, `core/command/SorceryCommand`. Put the series rule into a class with no Minecraft in it, as the repo does elsewhere.

Done when: each step can be earned in a normal fight, shown by server tests, and set with the command.

## 9. Block 3: specials, flow and the timed hit

**The special moves are in the code since Dec 23, for three styles. The timed hit (points 7 to 12) is built since Dec 26, in the form of roadmap question 301.**

> Changed by the author on Dec 23, after he saw drawings: the plain style's running special is Guard Crash (a ram in a block) and not Ground launch, Return Blow is a short block with two punches (since Dec 24 two jabs and a hook), and Step-in and Braced get specials too. What each move is stands in `docs/content/animations.md`, "The special moves". The table below is the old plan.

First find out if Epic Fight lets a special start during a punch's recovery. The rest depends on it. (Answer: it does, from the moment the next punch may start.)

Specials of the base style:

| | Standing: Return Blow | Running: Ground launch |
|---|---|---|
| Movement | Forearms cross, arms open, one step in, one straight | Fist into the ground, energy throws him up to 4 blocks forward, straight punch on landing |
| Length | about 1.6 s | about 1.2 s |
| Clip until Codex delivers | `DIVERGENT_FIST_HEAVY_PUNCH` | the same |

1. Both start on Epic Fight's own weapon skill key. No new key. It needs a weapon skill for bare hands and a listener for `CHANGE_INNATE_SKILL`.
2. They work from Lag. A special is never locked behind a step.
3. A special carries energy from Mastery on only, in every style (the author, Dec 25, roadmap question 185; until then from Lag on). It spends all the Focus that is left, as one impact. Before Mastery it is plain and the Focus stays. The formula of section 5 already gives the damage.
4. With no Focus the special still hits, without energy.
5. Only a Sorcerer with bare hands has them. A weapon keeps its own skill.
6. Flow, from Rhythm: a series of punches goes into a special with no pause. Fallback if Epic Fight refuses: the special starts right after the last hit ends. Report which one you got.
7. Timed hit, from Mastery: a tap of the energy key as the fist touches. The energy lands at once, deals 1.5 times its damage, and does not stun. ~~Within 0.2 s of the hit~~ **Dec 26, the author's concept and his yes:** the window opens at the touch and lasts 0.15 s; ordinary attacks only, no specials (roadmap question 301). Later that day: all ordinary attacks but the Zone; after a press that timed nothing no tap counts for half a second (`timedHit.missSeconds`); a tap that is held also gives energy to the leap or special that follows.
8. Without a tap the hit stays late and stuns. So the player chooses on every hit~~, for punches and for specials~~ (Dec 26: for punches).
9. The window is a config value. ~~Count a tap up to 0.2 s before and up to 0.2 s after the hit.~~ **Dec 26:** from one tick before the touch to 0.15 s after it, plus the way there and back of the player's connection, up to 0.15 s more (`timedHit.tapSeconds`, `timedHit.earlySeconds`, `timedHit.lagSeconds`). A window before the touch would mean "both keys together" for the fastest fists.
10. ~~A tap must not break charging: holding the key charges as today.~~ There is no charging since Dec 25. A tap that times nothing costs nothing: it is a press like any other. A held key times nothing.
11. The timed hit is a strong normal hit, not a Black Flash. No black sparks, no name that hints at it.
12. The client sends only "key down" and "key up", never a time or an amount (`ChargeKeyPayload`). The server measures the window.

Done when: at Mastery on the training dummy, all four moments work: charge, two punches with two late impacts, straight into the special, tap as it lands.

## 10. Block 4: book and screen

**The player reads the next goal like a quest and sees the count grow. This part is mostly the author's own idea.**

1. A new Style tab with the four steps and the locked ??? step. ~~The Technique tab becomes a locked page.~~ (Dec 22, decision 4.12: there is no Technique tab, only a glitching ghost of one that cannot be opened.) The steps are a diagram that winds outwards in a spiral (decision 4.14).
2. What a normal player sees:

| Step | Icon | Hint on the cursor |
|---|---|---|
| Earned | Check mark | What the step gives |
| Next | Open | The goal and the count: "Kills by the second impact: 0 of 5" |
| Later | Padlock | The name, and living question marks in place of the goal |
| ??? | Padlock | Question marks for the name and for the goal |

3. The count grows at once in the fight: 0 of 5, 1 of 5. At the end the step gets its check mark, the gold message shows, the next padlock opens and shows its goal from zero.
4. The second way is shown too: combat minutes 0 of 60.
5. Living question marks: each mark jumps and tilts a little on its own, never in step with the others. Their own violet, used by no other text in the book.
6. Steps are described with a small builder, `StepBuilder`. A goal marked `.secret()` is drawn as question marks everywhere: book, hints, messages.
7. Two kinds of hidden: a later step's goal turns into words when its turn comes. A `.secret()` goal stays hidden until the player has done it.
8. `/sorcery test goals` shows every goal at once. Without debug mode later goals stay hidden.
9. A hidden goal must not reach the client of a normal player, so a modified client cannot read it.
10. The Focus bar is split into as many parts as the step has impacts, 1 to 4.
11. ~~Plain look.~~ (Dec 22, decision 4.13: every page of the book has its own dark, moving background.) The gothic style with the Jujutsu Kaisen palette comes with roadmap step 8.4.
12. The Cursed Energy page has a living fire in the middle and names only what works in the game (Dec 22, decisions 4.15 and 4.16). Every tab has a paper charm as its icon (decision 4.17).
13. A path that cannot be chosen, or not any more, is closed with a chain and a padlock (Dec 22, decision 4.19).

Where: `client/book/BookTab`, `SorceryBookScreen`, `progress/book/BookState`, `client/hud/CeHud`, `CeHudLayout`, `core/data/SorceryView`, `en_us.json`. `BookLangTest` checks the texts.

Done when: he can read the next goal and his progress without any command.

## 11. Block 5: Codex's clips

**Codex makes the clips. You bring them in under `docs/agents/codex-intake.md` and change no movement.**

| Delivery | Content | State on Dec 21 |
|---|---|---|
| Part 1 | Idle, walk, run for four styles, 12 clips, `animations-06-locomotion.zip` | Ready, in the author's ChatGPT library. He has not looked yet |
| Part 2 | 38 clips: hits, sprint, air, specials, a counter, fake outs | Asked on Dec 21, 23:30 UTC |

1. The files reach you only when the author hands them over. Never fetch them yourself.
2. Base clips are named `divergent_fist_counter_*`. That name is Codex's choice.
3. The old hand-made idle, run and stand-ins go out when their replacement is in. A stand-in stays until the new clip passes the author's eye.
4. Hit moments come from Codex's manifest. Every ground hit follows the attack speed of the bare hands.
5. If part 2 is late, do block 6 first.

## 12. Block 6: Hardcore

**Punches cost stamina, misses cost double, precision is free.**

1. Add `HARDCORE` to the profiles and to the command. Damage as Canon, CE return as Balanced.
2. Stamina numbers of section 5, as `staminaPerPunch`, `staminaMiss`, `staminaRefund`, `staminaPerCharge`. They are zero in the other two profiles.
3. New class `fist/StaminaRules` with no Minecraft in it.
4. Hit or miss is known at the end of the attack phase: `ATTACK_PHASE_END` together with `getCurrentlyActuallyHitEntities`.
5. At zero stamina: the punch works, carries no energy, spends no Focus. Charging stops.
6. A timed hit gives back the whole price of its punch.
7. Only bare-hand punches of a Sorcerer. Weapons and Humans keep Epic Fight's own rules.
8. CE Guard already lets the Focus pay stamina for a block. Check that both rules work together.

Done when: tests cover a hit, a miss, a timed hit, a charge and empty stamina.

## 13. Block 7: checks and hand-over

**The critic reads the decision list, not your summary.**

A critic round, after every block:

1. Start a new agent that has seen none of the earlier rounds. Give it this file, the diff and AGENTS.md. Do not give it your own opinion.
2. It answers for each decision of the block: done, partly, missing or different, with the file and line that prove it.
3. It also looks for bugs, and for things that were built but that nobody asked for.
4. Fix what it found. Then a new critic.
5. The block is clean when a round finds no blocker and nothing that should be fixed.

At the very end:

- All decisions of section 15 have a State. None is empty.
- Roadmap: status row, and section 14 questions 51 to 57, 60, 63, 64, 70, 71, 73 and 76 say what is true now. An old answer is struck through with the date, not deleted.
- `docs/agents/agent-coordination.md`: your row.
- One "Test on your PC" list for test 2, about 40 minutes: earn Echo and Rhythm by playing, set Mastery by command, try Hardcore.
- Game Design v2 is not in the repo. The coordinator changes it.

## 14. Do not build

**All of this is written down for later. A half-built start of it counts as an error.**

- Black Flash and its hidden bar. The author said not even to think about it now
- Innate techniques, and the key that switches between fists and technique
- The energy branch: Simple Domain, Reverse Cursed Technique, Falling Blossom Emotion
- Damage from hitting walls
- ~~Specials of the Compact, Planted and Loose styles~~ Compact (Step-in) and Planted (Braced) are built since Dec 23 on the author's word. ~~Loose (Folding) stays here~~ Folding's too, the same day: the chase, [#63](https://github.com/NikKonakov/EF-Sorcery/pull/63)
- Final look, final particles, final sound
- A stronger hit after a block for the base style: an idea, not decided

## 15. Decision list

**One row, one decision, one check. The critic goes through this table.**

Block 0 and the panel:

| Id | Decision | Source | Check | State |
|---|---|---|---|---|
| 0.1 | Main is merged into PR 36, Focus names win | A | No "Buffer" left except the old save key | Done in the merge commit of main `acbe713` (Dec 22). `grep -rn Buffer src/main/java/com/sorcery/epicfightsorcery/{testui,cemoves,client,ce}` finds only Minecraft's `FriendlyByteBuf`. Packet set version is "3" |
| 0.2 | Panel shows PR 36's own values (section 6, point 4) | A | Read each value in the panel code | Done in the same commit. Focus and its hold time: `CoreTestPanelRows.focus`. Technique stage: `CoreTestPanelRows.player`. Kills by the second impact, impacts on their way with the time to the next, damage and stun of the last impact: `DivergentFist.panelRows`. Style, its three numbers, its last-hit numbers and what the last hit of a combo last did: `FightingStyleEffects.panelRows`. GameTest `thePanelShowsDivergentFistAndTheFightingStyle` |
| 0.3 | Hidden values go only to a debug player | P | Server test | As in main: `TestUi.onPlayerTick` builds and sends rows only when `TestUi.shows(player)`. GameTest `debugModeIsOneSwitchKeptOnThePlayer` checks that `shows` is false with debug mode off; unit test `TestUiRulesTest` checks the rule. No test watches the packets themselves: a stand-in player has no connection |
| 0.4 | Panel, bars and combat sign can be dragged, positions stay after re-entering a world | A | Works as in main after the merge | The code of main is unchanged by the merge except `CeHud`, where the Focus bar now takes its place from the same box. `HudSpotsTest` (8 tests then; 17 since the F7 screen of rows 0.5 to 0.9) green. Not seen in game by anyone |
| 0.5 | Added on Dec 22, the author after seeing the panel in game (his words in English): "it is too big: it covers a bit less than half of the screen", "change the size, scale it". The panel starts smaller, and the size of the panel, the bars and the combat label can be changed and is saved with the place | A | Unit tests for the limits, the file and the on-screen rule; his own look in game | First try in the commit "Let the test panel, the bars and the combat label be resized" (Dec 22): the critic showed that on his screen the panel stayed as large as before. Done in the commit "Give every HUD part its controls on the F7 screen" (Dec 22): the panel aims at a third of the screen's width and goes down to two screen pixels per GUI pixel, then to tenths while a GUI pixel is still 1.5 screen pixels (`TestPanelLayout.scalesFor`, `startScales`, `WIDTH_SHARE`), sizes from 30% to 150% (`HudSpots.stepSize`). Smaller on 2560x1440 and 1920x1080; unchanged in the small 854x480 development window, where less than half size cannot be read. Tests: `TestPanelTest.onALargeScreenThePanelIsSmallerThanTheFirstRuleMadeIt`, `onA1080pScreenThePanelGoesBelowTheEvenLetteredSizes`, `inTheSmallDevelopmentWindowTheFullPanelStaysAtHalfSize`, `thePanelStartsAtAboutSeventyPercentWithEvenLetters`, `HudSpotsTest` (sizes). Not seen in game by anyone yet |
| 0.6 | Added on Dec 22, the author: "I want to be able to hide or shrink the window", "shorten it, hide it completely for a while" and bring it back. A part can be hidden and shown again; the panel has a short view | A | Unit tests; his own look in game | Done in the same commit. Hidden: `HudPositions.isHidden`, checked by `TestPanelHud.render`, `CeHud.render` and `CombatIndicator.render`. Short view: `TestPanel.Snapshot.shortView`, rows marked with `TestPanel.Builder.fightRow`. Tests: `TestPanelTest.theShortViewIsOneGroupOfTheRowsThatMatterInAFight`, `HudSpotsTest.theFileKeepsWhatIsHiddenAndWhatIsShort` |
| 0.7 | Added on Dec 22, the author: "F7 already opens a menu to move things. Why not widen it and give every panel extra functions: hide the panel, change its size, move it?" Every part has its controls on the F7 screen; no second key | A | Unit test for the row of controls; his own look in game | Done in the same commit: `HudMoveScreen` draws a row per part ("-", "+", "Hide" or "Show", "Short" or "Full" for the panel, then the name with its size), placed by `client/testui/HudControlStrip`. Test: `HudControlStripTest` (six). Replaced on Dec 22 by the arranging screen, row 0.20: the rows of near parts lay on each other |
| 0.8 | The short view holds about six rows: cursed energy, Focus and its hold, impacts on their way, the last hit, the last impact, combat state | D | Read the `fightRow` calls | Done in the same commit: `CoreTestPanelRows` (CE, In combat, Focus, Focus holds for, Hit) and `DivergentFist.panelRows` (Impacts on their way, Last impact). Seven rows |
| 0.9 | A hidden part stays on the F7 screen, marked hidden, and can be shown again there. Hidden, size and short are saved with the place; one reset for everything | D | Unit test for the file | Done in the same commit: `HudSpots.write` and `parseHidden`, `parseShort`, `parseSizes`; `HudPositions.reset`. Different from the note in one point: a hidden part shows as a grey frame with its row, not as a faint copy of itself |
| 0.10 | With debug mode off a player sees the bars and the combat label at their usual place and size, whatever was arranged in debug mode | D | Read `HudPositions` | Done in the same commit: `HudPositions.setApplied`, set every client tick by `TestUiClient` from whether the server sends the panel. No test: it needs a client. No longer so since Dec 22, by the author's word (row 0.20): a player must be able to move a part another mod lies on |
| 0.11 | The controls stay on the screen and can be clicked when a part is at an edge or at its smallest size | D | Unit test | Done in the same commit: `HudControlStripTest.theRowIsWhollyOnTheScreenWhereverThePartIs`. Since row 0.20 the controls are in one list, checked by `ArrangeLayoutTest` |
| 0.12 | Added on Dec 22, the author: "we need a mod in the current build that shows damage next to the mob", for debugging. A damage-number mod in the development run only | A | The server-start check stays green; his own look | Done, Dec 22: Floating Damage Indicators 4.1.4 as a dev-only line in `build.gradle.kts`, no library needed. Not done: a colour of its own for the second impact. The mod keeps its per-damage-type styles in a file under `run/config`, which is not in the repository, and its format could not be tried from here |
| 0.13 | Added on Dec 22, the author: "my old work, the particles and the output of all damage to chat, should go or be made fit for debugging". The old listener with its chat line and CRIT particles goes; the charging aura and the second impact's sparks stay as stand-ins | A | No "Dealt ... damage" line reaches the chat | Done, Dec 22: the listener, its chat line and its particles are gone from `EpicFightSorcery.java`. The lines above the hotbar for a charged hit and for the second impact stay: they are the only sign of both for a player without debug mode, and they are not chat |
| 0.14 | Added on Dec 22, the author: logs that show "which damage was dealt, which attack was used and who was hit by which effect". A fight log on the HUD and in a file, debug mode only; the dummy's lines and the hit lines go there and no longer to chat | A | Critic: does a damage line still reach the chat; can a player without debug mode receive any of it | Done, Dec 22: package `fightlog/` and `client/testui/FightLogHud`. Hits dealt and taken, Divergent Fist, the last hit of a combo, blocks and the dummy's stuns write to it. `/sorcery debug hits` and `/sorcery debug guard off` are gone with their switches; the guard check itself stays a command answer. Server test `theFightLogIsOnlyForAPlayerWithDebugMode` |
| 0.15 | The fight log is a HUD part with the F7 controls, shows the last lines in words a person reads in a fight, and writes the same with clip id, game time, cursed energy, Focus, stage and profile to a file of its own with a size limit | D | Unit tests for the lines and the limit | Done, Dec 22: the file names cursed energy, Focus, stage, style and profile on every line; the clip's id is on the lines of hits. 8 lines on screen, older ones grey; file `logs/epicfight_sorcery-fight.log`, 1 MiB, one older file kept. Presses of the guard key go to the file only |
| 0.16 | (Since Dec 25 some of these words have new names: roadmap question 81. The rows of this plan keep the old ones.) Added on Dec 22, the author approved a new command scheme ("I am happy with the command scheme"): `/sorcery stage`, `melee`, `energy`, `feats`, `stats`, `path`, `config`; `set`, `inspect`, `cestep` and the old value view go | A | Server tests call the new commands | Done, Dec 22: `core/command/SorceryCommand`; the client's `/sorceryview` went too. Server test `theCommandsOfTheNewSchemeSetWhatTheyName` types every word but `config` alone (a client screen) and `debug on`, `guard`, `dummy`, and four of the old ones; the profile test types `config profile` |
| 0.17 | Details of the command scheme: `energy focus` in percent, short feat names, `stats reset`, `/sorcery` alone lists the seven words, `config` opens NeoForge's settings screen with the balance profile first, `debug` is registered only in the development run and the panel stays off in a built jar, all operators only | D | Server tests; read the command class | Done, Dec 22, with one addition that is the author's to keep or drop: `/sorcery config profile <balanced, canon>` (roadmap question 81). The settings screen is `client/SorceryConfigClient`; nobody has opened it, no agent can. Since the critic's round the test UI never shows in a built jar, also when the switch was saved on (`TestUiRules.shows`). Names for all 94 sections and values are in the language file, checked by a unit test |
| 0.18 | Added on Dec 22, the author: "now Claude works on textures and particles"; Codex makes only the animations. The documents say so; no new effect is built in this pull request ("as soon as everything works, we will talk about particles") | A | Read `docs/agents/agent-coordination.md`, `docs/agents/codex-intake.md`, `AGENTS.md` | Done, Dec 22: `docs/agents/agent-coordination.md` (reserved paths, new section "Who does what" with the rules for effects), `docs/agents/codex-intake.md`, `AGENTS.md`, this plan's section 16 and roadmap questions 43 and 60. No effect was built |
| 0.19 | Added on Dec 22, the author: before a merge, check "how far the code matches the described structure". The critic gives this its own verdict; README's layout names the new packages | A | Critic round | README's layout names every package since Dec 22. The critic's verdict is in the pull request's report |
| 0.20 | Added on Dec 22, the author: "I need a UI Builder class that builds all of the UI and gives all of its elements the same properties"; the test UI may stay as legacy code; on the F7 screen "the buttons lie on each other, and it is easy to miss and press the wrong one", he wants "a short description, and next to it small icon buttons"; "use the logic of the movable UI for other future elements", so that a player can move an element "if there are problems with other mods, and it is saved" | A | Unit tests for the builder and for the list at every interface scale; his own look in game | Done in a pull request of its own into this branch: package `client/ui/` (`UiBuilder`, `ArrangeScreen`, `UiTheme`). The bars, the combat label, the red frame and the book's "!" icon are elements; the test panel and the fight log are only registered. Tests: `UiBuilderTest`, `ArrangeLayoutTest`. Not seen in game by an agent |
| 0.21 | Added on Dec 23, the author: the test panels should be hidden, minimized, opened again and shortened as windows in Windows; the common screen on F7 stays as the fallback | A | Unit tests for the title bar, the strip and the saved state; his own look in game | Done in a pull request of its own into this branch: `UiBuilder.window()`, `WindowButton`, `WindowFrame`, and a screen of their own on F8, which row 0.22 took away again. The test panel and the fight log are ordinary elements now. Tests: `WindowFrameTest`, `WindowButtonTest`. Not seen in game by an agent |
| 0.22 | Added on Dec 24, the author after playing it: F7 and F8 have to be one, "so that they work together. We do not need two separate buttons" | A | Unit tests for the list stepping aside and for dragging; his own look in game | Done in a pull request of its own into this branch: everything F8 did is on the F7 screen (`ArrangeScreen`, `WindowStack`, `MouseGrip`); the key F8, its screen and its texts are gone. Tests: `ArrangeLayoutTest`, `MouseGripTest`, `WindowFrameTest`, `WindowButtonTest`. Not seen in game by an agent |

Block 1:

| Id | Decision | Source | Check | State |
|---|---|---|---|---|
| 1.1 | The +6 leaves the fist | P | Unit and server test | Done, Dec 22: `CeModel.chargedHit` adds 0 for a fist; `CeModelTest`, and the server test `theFocusChargesLeaksAndIsSpentOnOneHit` in `FightRulesGameTests` |
| 1.2 | Impact damage follows the formula of section 5 | P | Unit test per step and profile | Done, Dec 22: `DivergentFistRules.energyDamage` and `impactDamage`; `DivergentFistRulesTest` per stage and profile. Until block 2 Spark uses Lag's number and Control Echo's |
| 1.3 | Weapons keep +3.6 | P | Old weapon tests stay green unchanged | Done, Dec 22: the weapon path of `CeModel.chargedHit` is untouched and still gives +3.6; one weapon test was renamed and its fist half now reads the rule; green on GitHub at `e788e6a` |
| 1.4 | Punch stays 3.75 | P | Unit test | Done, Dec 22: Reinforcement's numbers untouched; unit test |
| 1.5 | CE back 0.5 Balanced, 1 Canon | P | Unit test | Done, Dec 22: `BalanceProfile` defaults, `BalanceProfileTest` |
| 1.6 | CE for a hit taken 0.25 and 0.5, always below CE dealt | P | Unit test over all profiles | Done, Dec 22: `BalanceProfileTest` and `SorceryConfigTest` over all profiles |
| 1.7 | The second impact gives no CE | P | Server test | Done, Dec 22: server test `theSecondImpactGivesNoCursedEnergy` |
| 1.8 | A charge never pays for itself | A | Unit test over profile, step, style | Done, Dec 22: `BalanceProfileTest` (one to four punches per full Focus, each profile) and `SorceryConfigTest.aChargeNeverPaysForItselfWithTheConfigsDefaults`; both loops also go over the styles' fist multipliers |
| 1.9 | Balanced is the default | P | New config file says BALANCED | Done, Dec 22: `balance.profile` defaults to BALANCED; `SorceryConfigTest` |
| 1.10 | ~~`/sorcery set profile`~~ Dec 22, the author's command scheme: `/sorcery config` (the settings screen; in one step `/sorcery config profile`) works at once, one for the world, operators only | P | Server test | Done, Dec 22: server test `theProfileCommandChangesTheNextImpactForOperatorsOnly` types `/sorcery config profile`. Whether the settings screen switches it inside a running world is not checked by anything |
| 1.11 | An old file with PVE still loads | D | Unit test | Done, Dec 22: `SorceryConfigTest.anOldFileThatSaysPveEndsAsBalanced` |
| 1.12 | A punch that does not fire keeps the Focus | D | Unit test, three cases | Done, Dec 22: `DivergentFistRulesTest`; a fist with no stage keeps the Focus too (roadmap question 79). The line that treats another player as "no stage" is covered by reading only. After the critic: a punch that fires but brings no impact (it killed, dealt nothing, or never landed) gets its Focus back (roadmap question 83); the server test `aPunchThatBringsNoSecondImpactKeepsTheFocus` drives the first two cases, the third is a defence that the game's events do not reach. After critic round 2: the same when the target dies during the wait (roadmap question 85), server test `aTargetThatDiesBeforeTheSecondImpactGivesTheFocusBack`; the four rules are in `DivergentFistRules` with unit tests. After critic round 3: a death drops the impacts on their way, server test `aDeathForgetsTheSecondImpactOnItsWay` |
| 1.13 | Every number is in the config, once | A | Read `SorceryConfig` | Done, Dec 22: the three old keys are gone from `SorceryConfig`; `SorceryConfigTest.designDocKeys` lists the new ones |
| 1.14 | Impact comes 1.0 s later and stuns 0.8 s | A | Old tests stay green | Done, Dec 22: untouched; old tests green on GitHub at `e788e6a` |
| 1.15 | Focus holds its level for 20 s | A | Old tests stay green | Done, Dec 22: untouched; old tests green on GitHub at `e788e6a` |
| 1.16 | Hardcore cannot be picked yet (Dec 22: the command is `/sorcery config profile`, and the settings screen offers only what the enum has) | D | Command and enum | Done, Dec 22: the enum has two profiles; the command refuses any other word (same server test) |
| 1.17 | ~~Stop for test 1~~ Dec 22, the author: no stop for test 1; report with the test 1 list and go on to block 2, stop after block 2 | A | ~~No commit of block 2 before his answer~~ The report with the test 1 list is sent before the first commit of block 2 | Changed by the author on Dec 22 |
| 1.18 | Added on Dec 22, from the research for the specials (a note kept outside this repository): the second impact reaches a target that lies knocked down after a charged dash punch; it gives no stun and no push there; the dash keeps its knockdown (roadmap question 84) | D | Server test | Done, Dec 22: `TechniqueGameTests.theSecondImpactReachesAKnockedDownTargetAndLeavesItDown` knocks a real zombie down, shows that a plain hit takes nothing, and that the impact takes health, gives no stun and leaves the zombie down. A real dash punch is not thrown in the test; that is the author's to see in game |

Block 2:

| Id | Decision | Source | Check | State |
|---|---|---|---|---|
| 2.1 | Four steps: Lag, Echo, Rhythm, Mastery | P | `StyleStep` | Done, Dec 22: `core/data/StyleStep`, a saved field of its own (`style_step`) next to its counter (`style_count`) and its combat time (`style_combat_ticks`) |
| 2.2 | 1, 2, 3, 4 impacts per full Focus | P | Unit test | Done, Dec 22: `StyleLadderRules.impacts` and `share`, config `steps.impactsLag` to `steps.impactsMastery`; `DivergentFistRulesTest.oneFullFocusHoldsOneTwoThreeAndFourImpacts`, `StyleLadderRulesTest`, server test `atEchoAPunchTakesOnlyItsShare` |
| 2.3 | Every move works from Lag | A | No move asks for a step | Done for the second impact, Dec 22: `DivergentFistRules.planHit` reads the step only for the price, and no feat or step gates it (`aFullFocusFiresAtEveryStep`; server test `atLagAFullFocusFistHitBringsASecondImpact` with a Sorcerer who has just awakened). The specials are block 3 |
| 2.4 | Echo: 5 kills by the second impact | P | Server test | Done, Dec 22: `combat/fist/StyleLadder.impactKilled`, config `steps.echoKills`; server test `killsByTheSecondImpactOpenEcho` (a kill outside a real fight is not counted, the fifth kill opens Echo, Echo's count starts from zero) |
| 2.5 | Rhythm: 6 hits, 3 s apart at most, none taken | P | Unit and server test | **Replaced on Dec 26** by kills with each special of the style (roadmap question 215); what follows is how it was built. Done, Dec 22: `fist/CleanSeries` with `CleanSeriesTest`, `StyleLadder.punchLanded` and `healthLost`, config `steps.rhythmSeriesHits` and `rhythmSeriesGapSeconds`; server test `aCleanSeriesOfBareHandHitsOpensRhythm`. Only bare-hand hits are hits of the series (roadmap question 86). That Epic Fight's hook reports a real punch to the ladder shows only in game |
| 2.6 | Mastery: clean kill of one Cursed mob | P | Server test | Done, Dec 22: `CombatState.isCleanFight` with `CombatStateTest`, `StyleLadder.mobKilled`, config `steps.masteryCleanKills`; server test `aCleanKillOfACursedMobOpensMastery`, in which the mobs die for real, two by the second impact and the one that counts by a plain punch of the bare hand. A fight that was open when Rhythm opened does not count (`thePunchThatOpensRhythmDoesNotOpenMasteryToo`, roadmap question 97). The fight begins with the mob's first attack, so that attack has to be blocked or dodged (roadmap question 87). Critic round 2, Dec 22: a kill that does not count says why in the fight log (`FightLogText.killDoesNotCount`; since Dec 25 at every step), and the panel's Style ladder group shows "Clean fights now" |
| 2.7 | Second way: 60 combat minutes per step | P | Unit test | Done, Dec 22: `StyleLadderRules.opensNext`, `StyleLadderRulesTest`; the clock is `SorceryData.getStyleCombatMinutes`, filled by `CombatTracker` per step; server test `combatMinutesOpenTheNextStepAndAStyleChangeKeepsIt`. `steps.combatMinutes` 0 switches this way off (roadmap question 88) |
| 2.8 | One progress for all four styles | P | Server test: change style, step stays | Done, Dec 22: the step is one saved value beside the style; the same server test changes the style four times and the step stays |
| 2.9 | Old saves: Control and up to Echo, the rest to Lag | P | Codec test | Done, Dec 22: `SorceryDataTest.aSaveFromBeforeTheStyleLadderStartsAtLagOrAtEcho`, for every old stage; a saved step wins over the old stage, and a broken step, count or time falls back and never fails the load |
| 2.10 | Style and technique are two things in code and text | A | No text calls Divergent Fist a technique | Done for the texts the mod writes about the fists, Dec 22: the messages above the hotbar, the fight log, the command's answers, the panel and the config comments say "Divergent Fist", "second impact" and "step"; `DivergentFistTextTest.noLineCallsDivergentFistATechnique`. Checked by a test only for `DivergentFistText` and for the language file (`DivergentFistLangTest`: the lines above the hotbar, the Style tab, the step's announcement, the death messages); the fight log, the command and the panel were read. Left as they are: the package name `technique/` and method names such as `FightLogText.techniqueFires` (a rename would touch every file of the fists for no change in the game), and the texts of the old technique ladder in the language file (`book.epicfight_sorcery.stage.*`, `feat.epicfight_sorcery.control.desc`), which no screen shows in v0.1 |
| 2.11 | Old technique ladder stays in code, unused | P | Its saved value still loads | Loads, Dec 22: the same test reads `technique_stage` and `technique_kills` back unchanged. "Unused by the fists" is done with the commit that moves the fists to the steps. Unused by the fists since Dec 22 (`b7a972e`): `killsByTheSecondImpactOpenEcho` checks that the old stage and the Spark feat stay untouched while the steps move; `/sorcery stage` no longer sets it; the config section `ladder` is kept and marked "not read in v0.1" |
| 2.12 | A new step is announced loudly | A | `ProgressNotice` is called | Done, Dec 22: `StyleLadder.open` sends the toast and calls `ProgressNotice.show` (gold title "New style step", chat line); read in the code, and the server tests of the steps run it with a stand-in player, which shows only that it does not fail. The toast keeps the header ~~"Feat earned"~~ ("Trial passed" since Dec 25, plan row 4.22) for now (roadmap question 89). Since Dec 26 title, chat and toast name the step and nothing else: "New step: Rhythm", under it what it gives ("One full Focus is enough for 3 punches", the number of the config), and the toast has the header "New step". How it looks shows only in game |
| 2.13 | ~~`/sorcery set step`~~ Dec 22, the author's command scheme: `/sorcery stage <step>` | P | Server test | Done, Dec 22: `/sorcery stage <lag\|echo\|rhythm\|mastery>` sets the step silently and starts the next count from zero; the words of the old ladder (`spark`, `control`) are refused. It also clears the combat minutes fought at the step it sets, so that the second way does not open the next step a moment later. Server test `theCommandsOfTheNewSchemeSetWhatTheyName` |
| 2.14 | What counts as one hit and what breaks a series (rule 9) | D | Unit test | Done, Dec 22: `CleanSeriesTest` (one swing touching several mobs is one hit, a pause longer than the gap starts a new series, a hit taken ends it). Read in the code and not driven by a test: a second impact is not reported as a punch (`StyleLadder.afterVanillaDamage`), and a blocked hit that takes no health raises no "health lost" |
| 2.15 | The four old technique feats are not shown in the book | D | Feats tab test | Done, Dec 22: `Feats.ALL` is the book's list and `Feats.OLD_TECHNIQUE` holds the four; `FeatsTest`, ~~`BookStateTest.theFeatsOfTheOldTechniqueLadderAreNotListedInTheBook`~~ (since 4.22 the book does not read the list of feats at all). `/sorcery trial` (`feats grant` until Dec 25) offers the three and still takes the old four |
| 2.16 | Added on Dec 22, the author after his test 1 (he played the old stages): "I would also raise the damage of the second wave in the Control phase a little". Echo is the step with Control's two impacts: its energy of a full Focus in Balanced is 9, not 8. Canon is unchanged | A | Unit test | Done, Dec 22: `BalanceProfile.BALANCED`; `BalanceProfileTest`, `SorceryConfigTest`, `DivergentFistRulesTest` (one impact 4.5; a zombie takes three punches, not four). Roadmap question 91 |
| 2.17 | Added on Dec 22, the author after his test 1: the training dummy cannot be killed, "this has to be fixed"; "better add a simple [mob] that does it for us" (dictated; read as a target that can die). A dummy that dies, counts for the steps and comes back; the endless dummy stays | A | Server test | Done, Dec 22: `/sorcery dummy mortal` and `/sorcery dummy cursed` (`debug dummy` until Dec 25) (`dev/dummy/TrainingDummy`, `CombatTracker.fightWithDummy`); server test `theMortalDummyDiesCountsForTheStepsAndComesBack`, which shows the kill counting toward Echo; that a series for Rhythm can go on from a dead dummy to the next (it stands again after 1.5 s) is not driven by a test. Roadmap question 92 |

Block 3:

| Id | Decision | Source | Check | State |
|---|---|---|---|---|
| 3.1 | Standing Return Blow, running ~~Ground launch~~ Guard Crash (the author, Dec 23) | A | Both start on the dummy | Built Dec 23: `combat/special/SpecialMoves`; server tests in `SpecialMoveGameTests`. In game: the author's check |
| 3.2 | Epic Fight's weapon skill key, no new key | P | Key list unchanged | Built Dec 23: `combat/special/SpecialSlot` keeps the special in that slot for bare hands; server test `onlyASorcerersBareHandsHaveTheSpecialInTheSlot` |
| 3.3 | Special before Rhythm costs one share | P | Unit test | Built Dec 23: `DivergentFistRules.planSpecial`; unit test `aSpecialTakesOneShareUntilEchoAndFromRhythmOnEverything` |
| 3.4 | Special at Mastery takes all the Focus left, as one impact; before it none (roadmap question 185) | P | Unit test | The same, and the server test `onlyAtMasteryASpecialCarriesEnergy`. Folding's leaps take a third of a full Focus each (roadmap question 128) |
| 3.5 | Series flows into a special with no pause, from Rhythm | A | Server test, or the fallback named in the report | Built Dec 23: from Rhythm on a special starts as soon as the next punch could; before that only when the punch's clip is over. Unit test `onlyFromRhythmOnASpecialBreaksIntoAClipThatStillRuns`. **Changed on Dec 24 by the author:** after every hit there is a pause of half a second, and out of it a special may end the series at every step (roadmap question 146, `aSpecialEndsTheSeriesOutOfEveryPauseAtEveryStep`). How it feels: in game. Note of Dec 23, after the critic of the second test package: "as soon as the next punch could" is not exact, Epic Fight lets a skill in when the punch's hit window has closed, a little earlier; and the recoil of a block ~~or a parry~~ counts as a clip to play out, see roadmap question 125. Since Dec 24 a special may follow a parry at once at every step (roadmap question 142). Folding's leaps are the exception: they follow a hit that landed, at every step (roadmap question 126) |
| 3.6 | Timed hit: ~~0.2 s~~ 0.15 s from the touch, energy at once, x1.5, no stun, from Mastery | P | Unit and server test | Built Dec 26 (roadmap question 301): `TimedHitRulesTest`, `TimedHitGameTests` |
| 3.7 | The player chooses on every hit | A | Two punches in a row, one of each kind | Built Dec 26, for ordinary attacks: key held = late and stuns, tap at the touch = at once and no stun. Only the author's game shows whether he feels the choice |
| 3.8 | A timed hit is a normal hit, not Black Flash | A | Texts and effects | Built Dec 26: the second impact's own sparks and sound, no black and no red. No sign of the window before the tap (the author, Dec 26: the blow begins like any other, "we see only the result"); the effect of a timed hit that landed comes with the effects of the next part |
| 3.9 | The server measures the window | D | The packet holds no time | Built Dec 26: the key's packet is unchanged, `TimedHit.tapped` judges the game time at which it arrives |
| 3.10 | ~~Stand-in is the old heavy punch clip~~ The new clips are there, no stand-in was needed | P | `SorceryAnimations` unchanged | Struck Dec 23 |
| 3.11 | A tap also counts ~~up to 0.2 s~~ one tick before the hit | D | Unit test | Built Dec 26 with 3.6: `timedHit.earlySeconds`, 0.05 s. Longer would mean "both keys together" for the fastest fists |
| 3.12 | Added on Dec 24, the author: every special has a wind-up, an attack and an endlag, the endlag long after a miss; the running ones go far (since Dec 25 five blocks after a run-up); heavy ones break a block | A | Unit and server test; every length a setting | Built Dec 24: `combat/fist/PhaseClock`, `combat/special/SpecialPhases`, `combat/special/SpecialHit`; tests `PhaseClockTest`, `everySpecialStandsForHalfASecondAndOnlyAHitFreesHimInThePose`. Roadmap questions 143 to 145. In game: the author's check |

Block 4:

| Id | Decision | Source | Check | State |
|---|---|---|---|---|
| 4.1 | ~~Two pages: Style, and a locked Technique~~ Struck on Dec 22, see 4.12: a Style page, and no Technique page | A | Book tabs | The Style page is done in #43 (branch `claude/book-style-tab`): `BookTab.STYLE`. The old Technique page's content is on no page now: the stat circle (its code is kept in `client/book/StatCircleView`; where it goes is a question for the author), the list of the seven stats, and the old ladder with the player's Spark or Control stage |
| 4.2 | Later steps have a padlock, their goal is hidden | A | Book state test | Done in #43: `StylePageTest.aLaterStepShowsItsNameAndHidesItsGoal`. The hidden goal is not in the node at all (`StepNode.goalKey` is null) |
| 4.3 | Only the next goal is shown, in a hint on the cursor, with a count | A | "0 of 5" in the text test | Done in #43: `StylePageTest.aNewSorcererHasLagAndOneNextGoal`, `BookLangTest.theNextGoalReadsLikeAQuest` ("Kills by the second impact: 0 of 5"), hint drawn by `StepDiagramView.drawHint` |
| 4.4 | The count grows live, then the step opens and the next goal shows | A | Server test of the sync | The screen part is done in #43: the open page is built again from every new snapshot (`SorceryBookScreen.tick`, read in the code; no test opens the screen), and the next step opens (`StylePageTest.whenAStepIsEarnedTheNextPadlockOpensAndCountsFromZero`). Open: the real numbers in place of `book/StandInStyle` (one line in `BookState.fromView`), and the server test of the sync. Done on Dec 22 in `d4027f4`: `BookState.fromView` builds the page's numbers from the player data (`BookStateTest.theBookShowsTheStepAndTheNumbersOfTheNextGoalTheServerSent`), `book/StandInStyle` is deleted, and the server tests of the steps check that a kill, a hit of the series and a new step mark the data to be sent (`needsProgressSync`). That the packet reaches a real client and the open page redraws shows only in game |
| 4.5 | Secret goals are question marks, set in the builder | A | `StepBuilder.secret()` test | Done in #43 for the book: `StylePageTest.aSecretGoalStaysHiddenAlsoWhenItIsTheNextOne`, `aSecretGoalTurnsIntoWordsOnceItIsDone`. No step of v0.1 but ??? is marked secret. Messages come with block 2 |
| 4.6 | The marks jiggle, each on its own, in their own style | A | Read the drawing code | Done in #43: `client/book/MarkMotion`, `StepDiagramView.drawMarks`, colour `BookColors.MARK`; `MarkMotionTest` (4 tests). Not seen in game |
| 4.7 | ??? hides its name too | P | Book state test | Done in #43: `StylePageTest.theUnknownStepHidesItsNameTooAndNeverOpens`, `BookLangTest.theUnknownStepHasNoTexts` |
| 4.8 | `/sorcery test goals` opens all goals (Dec 22: a word of `debug`, so it exists only in the development run) | A | Server test | Done, Dec 22: `SorceryCommand.debugSteps` flips the unsaved flag `SHOW_ALL_STYLE_GOALS` and sends the player data again; typed again it hides the goals. Server test: the part of `theCommandsOfTheNewSchemeSetWhatTheyName` that reads `SorceryPlayers.view` |
| 4.9 | A hidden goal is not sent to a normal client | D | `SorceryView` test | Done, Dec 22: `SorceryView.Style` has room for the numbers of the next goal only, and `SorceryPlayers.fullView` fills in nothing else; `SorceryDataTest` and `SorceryStatePayloadTest.theStyleLaddersStepAndNumbersArriveInTheirOwnPlaces`. ~~The words of every goal are in the language file, which every client has: what is kept from a client is how much a later step asks for and how far the player is~~ Corrected after critic round 1 of block 2: only the packet is narrow. What each step asks for is a config value, and NeoForge sends the server config to every client, so a modified client can read it; the words of every goal are in the language file. Roadmap question 96 |
| 4.10 | Focus bar in 1 to 4 parts | P | `CeHudLayoutTest` | Done, Dec 22: `CeHudLayout.focusPartMarks`, drawn in `CeHud`; `CeHudLayoutTest` (three tests). How the marks look on the bar shows only in game |
| 4.11 | ~~No polish now~~ Struck on Dec 22 for the book, see 4.13. The Focus bar keeps it | A | No new art files | The pages are drawn by code (`client/book/PixelIcon`, `client/book/backdrop/`); the only art files are the icons of the tabs, see 4.17 |
| 4.12 | Added on Dec 22, the author after seeing the first pictures (in English): "when you have no technique, this tab is not there as such. There is a hint, as if it glitches, and it has a floating animation, but the tab itself is not there and you cannot activate it". Replaces the locked page of 4.1 | A | Book tabs; `GlitchMotionTest` | Done in #43: `client/book/GhostTab` is a picture and not a button, `BookTab` has no Technique. In v0.1 nobody can have a technique, so every player sees the ghost. With Minecraft's "Hide Lightning Flashes" on it floats and does not tear. Not seen in game |
| 4.13 | Added on Dec 22, the author: "I want some background": "dynamic", "the darkest", "stars shining there, some energy visible, and every page with its own background in its style". Replaces 4.11 for the book. What he liked and stays: "everything looks very cut out, perfect" | A | `BackdropTest`; his own look | Done in #43: package `client/book/backdrop/` (Path: a road of light that parts into three; Cursed Energy: flames and embers; Style: a slow galaxy; Feats: golden dust and comets). `BackdropTest` paints them and checks: nearly black, stars bright, moving, no flash, text readable on its plate. Not seen in game |
| 4.14 | Added on Dec 22, the author: "I want to see the progression tree not just as a list but as a diagram": step 1 is joined to step 2, "after step 2, when you opened it, you have a connection to step 3", "and so the diagram goes off in a spiral", like "a very branching tree" | A | `SpiralTreeTest`, `StylePageTest.everyStepIsJoinedToTheOneBeforeIt` | Done in #43: links are set in the builder with `StepBuilder.after()`, places are found by `client/book/SpiralTree`, drawn by `StepDiagramView`. Only the steps of section 8 are in it, so it has no branch yet. The page has room for one or two forks after Echo, Rhythm or Mastery (tested); a larger tree needs a larger or scrolling diagram, and any fork needs `StyleProgress` to hold progress for each step first. The way to a later step is drawn as grey dots before it opens: a reading of his words, for his look. Not seen in game |
| 4.15 | (the star of branches gave way to a row of stages, roadmap question 381) Added on Dec 22, the author about the Cursed Energy page (dictated, in English): it "also has to be reworked, because mostly it is not what we have"; and to the proposal that follows: "Yes, we do it that way, definitely". ~~A living core~~ (Dec 22: a fire, see 4.16) in the middle, brighter with more cursed energy, and the real numbers of CE and Focus with it. Around it a diagram that names only what works: Reinforcement and CE Guard. Further branches are padlocks with question marks that tell nothing. CE Rush and Black Flash leave the page until they exist; the enum `CeStep` and the saved data stay as they are | A | `EnergyPageTest`, `StageRowTest`; his own look | Done in #43: `progress/book/EnergyPage` decides what is on it, `client/book/StageRow` finds the places, `client/book/ClientEnergy` reads the same values as the HUD. When a step is built, it is added to the list `EnergyPage.BUILT` and gets a goal text and room in the diagram (tests fail without them); the old texts of CE Rush and Black Flash wait for that in `en_us.json`, and no page shows them. Not seen in game |
| 4.16 | Added on Dec 22, the author after seeing the core of 4.15 (in English): "I think that energy, as in the anime, must burn, so such a little fire is needed" | A | `EnergyFlameTest`; his own look | Done in #43: `client/book/backdrop/EnergyFlame`, drawn from scratch. With no energy a small flame is left, with full energy it stands high and wide and its tongues come loose at the top. The ring of the Focus lies flat at its foot, because upright the fire would cover it; its far side shines through the flames. The flames at the foot of the page (4.13) are lower now. Not seen in game |
| 4.17 | Added on Dec 22, the author: "I want the agent to propose new icons for every tab". Of three sets (things, signs of light, paper charms) he picked C, the paper charms | A | `BookSpriteTest`; his own look | Done in #43: `textures/gui/sprites/book/tab_*.png`, drawn by a script that is in the git history (commit `d7e8cea`). Path: a fork; Cursed Energy: a flame; Style: a fist; Feats: a star; the ghost of the Technique tab: a torn charm. Not seen in game |
| 4.18 | (the page is a tree since 4.22, and the rule holds there too) Added on Dec 22: the Feats page does not list and does not count CE Rush and Black Flash while the moves are not in the game. Follows from 4.15 and from the author's word of Dec 21 that Black Flash waits. Saved data, commands and the list `Feats.ALL` stay as they are | D | ~~`BookStateTest.aFeatForAMoveThatIsNotBuiltIsNeitherListedNorCounted`~~ `TrialsPageTest` | Done in #43: ~~`BookState.fromView` leaves out a feat that opens a step which is not in `EnergyPage.BUILT`, so one entry there brings a move back to both pages.~~ (since 4.22 the tree is made from `EnergyPage.BUILT` itself) The four technique feats are for 2.15 (block 2) |
| 4.19 | Added on Dec 22, the author about the Path page (in English): when a path is chosen, "a small animation starts in which the other path is closed with a chain and a padlock", and "when a path is closed, the padlock hangs and sways a little from time to time": "sometimes a few seconds, sometimes 5, sometimes 10, sometimes random" | A | `ChainMotionTest`, `ChainArtTest`; his own look | Done in #43: `client/book/ChainMotion` (the timing) and `client/book/ChainArt` (the drawing), used by `PathCardButton`. The closing takes a second and a half and plays once, when the server has agreed to the choice; a book opened later shows the card closed. Heavenly Restriction is closed from the start. The pauses are 3 to 12 seconds, different on every card. ~~Open: whether the chain on Sorcerer breaks when a Human awakens through a relic; until then the page just shows the new path.~~ (settled on Dec 22: it breaks, see 4.20) Not seen in game |
| 4.20 | Added on Dec 22, the author said yes to the question left open in 4.19: when a Human awakens through a relic, the chain on the Sorcerer card breaks. Once, at the first opening of the book after the awakening (at once when the book is open just then); about two seconds, no sound for now. The book opens on the Path page for it. The padlock springs open, the chain snaps and falls out of the card, then the Human card is closed with its own chain. Later openings show the final state | A | `ChainMotionTest`, `ChainArtTest.aBrokenChainFallsOutOfTheCard`, `BookStateTest.theAwakeningIsNewUntilTheBookIsOpened`; his own look | Done in #43. The book's own "seen" flag could not carry it, because any progress sets that one. So there is one new saved flag, `awakening_unseen` in `core/data/SorceryData`: `awaken()` sets it, opening the book or choosing in it clears it. It travels in the player state packet (packet version 7). A Human who never used the book's choice had no chain on the card; for them only the Human card closes. Not seen in game |
| 4.21 | Added on Dec 22, the author (in English): "the chosen path adds small special effects, that is, each path has its own colour". Human is a warm orange, Sorcerer violet, Heavenly Restriction blue. The chosen card has its frame and "Your path" in that colour, a soft glow, slow motes, its road in the background brighter, and small flames for a Sorcerer; at the moment of the choice a short burst of sparks. Closed cards stay quiet and dim. Small and slow, text first | A | `PathAuraTest`; his own look | Done in #43: `client/book/backdrop/PathAura` paints around a card and knows nothing of its frame, so new frames can be drawn without touching it; the colours are in `BookColors.of`. Not seen in game |
| 4.22 | Added on Dec 22, the author about the Feats page (dictated, in English): it is still one large list; he wants a tree that helps and suggests where to go next, and the feats need other names, because theirs were the names of the steps. On Dec 25 he accepted the drawings with the page's name Trials and the names Second Knock, No Reply, Untouched and Unbroken. Replaces 4.18 | A | `TrialsPageTest`, `GrowingTreeTest`, `BookLangTest.noTrialIsNamedLikeAStepOrAStage`; his own look | Built on branch `claude/book-trials-page`: `progress/book/TrialsPage` decides what is on the page, `client/book/GoalTreeView` draws any tree of goals, so a later page (the innate techniques) can use it. The deeds are not listed a second time: they are the goals of `StylePage.LADDER` and `EnergyPage.BUILT`, so a step added there comes to the tree by itself. Saved ids are as they were. Not seen in game |
| 4.23 | Added on Dec 25, the author about the Trials page (in English): ~~the background should change with the progress and be golden when all trials are done~~. The same day, after seeing it: with everything done the page looks yellow and strange; the focus should be on the frame, and the background with the stars stays black. So the gold is on the frame alone: it climbs a side with every trial of that side's branch, a finished branch sets its side on fire, and when all trials are done the whole frame burns (the lower beam glows without flames, as in the picture he accepted) | A | `LivingEdgeTest.theGoldClimbsTheSideOfTheBranch`, `theFrameBurnsWhereABranchIsFinished`, `theBurningFrameLeavesThePageDarkAndDoesNotFlash`, `TrialsDawnTest`; his own look | Built on the same branch: `client/book/window/TrialsLight` says how far each side is, `EmberEdge` draws it with the flames of the Cursed Energy page (`Flames`) in gold. A new trial's gold grows in about two seconds (`TrialsDawn`), also when the book is opened after the deed. A burning side throws a glow of four pixels on the page. "All" means all trials that exist in this version. Not seen in game |
| 4.24 | Added on Dec 26, the author: tell the differences between the styles in more detail, with a plate of its own in the book. He picked the triangle of the choice window over four cards: "reuse it" | A | `StyleChoiceTextTest.everyTextFitsThePlateOfTheBook`, `theThreeAtTheCornersBeatEachOtherInACircle`; his own look | A third page beside Steps and Moves, "Styles" (`client/book/StylesView`), readable from the first day and without a relic. Triangle, medals and the head of the plate are the choice window's own (`StyleTriangle`, `StyleMedalButton`, `StylePanel`); block and dash come from the Moves page and stand on the plate since the question 240 of the roadmap; the special it is known by and the hint on the cursor are gone. A click there only moves the plate. The choice stays its own step: the button "Choose style" while Rhythm calls, later "Change style", which has taken over the chain. Base's sign is Return Blow since then. **Roles, the author, the same day:** Brawler for duels, Powerhouse against groups and the strongest, Trickster against groups too and the most mobile (before: fast and far enemies); so the charm beside the Trickster shows leaps from one enemy to the next instead of an archer. Not seen in game |

Blocks 5 to 7:

| Id | Decision | Source | Check | State |
|---|---|---|---|---|
| 5.1 | All new clips go into PR 36 | A | Clip list against the manifest | |
| 5.2 | Codex owns the clips, you change no movement | A | Checksums equal the manifest | |
| 5.3 | Old idle and run are retired | A | No use left in code | |
| 6.1 | Hardcore is stamina and precision, not low damage | A | Damage equals Canon | |
| 6.2 | Five stamina rules of section 5 | P | Unit tests | |
| 6.3 | Weapons and Humans are untouched | D | Server test | |
| 7.1 | A fresh critic each round, until one is clean | A | Rounds listed in the report | |
| 7.2 | PR 36 merges only on the author's word | A | Still a draft | |

## 16. Traps

**Each of these already cost time once.**

- Epic Fight runs the attacker's base-damage hook for every damage a player causes. The fist bonus therefore stands on the punch itself (`Reinforcement`, `combat/rules/MeleeHits`), and the second impact is no punch.
- The second impact has its own damage type. With vanilla's "player attack" type it would spend Focus and earn CE like a punch.
- `target.invulnerableTime` is cleared before the impact and put back after it.
- One swing that touches several mobs fires the technique once (`FIRED_AT`).
- Epic Fight blocks every hit a fighter causes while the target plays the knockdown clip, and the charged dash punch knocks down for longer than the impact waits. The second half of `mixin/LivingEntityPatchMixin` lets the impact's own damage type through, and `DivergentFist.strike` gives no stun to a target on the ground (added Dec 22).
- Subtracting shares from 1.0 leaves tiny rests. `DivergentFistRules.ROUNDING` handles it. Thirds at Rhythm need it even more than fifths.
- `SorceryView` leaves out Flow, Spark and combat time on purpose. Do not add them for normal players.
- `run/config/epicfight_sorcery-server.toml` keeps old numbers. Always tell the author to delete it.
- An unknown key or section in a config file is dropped by NeoForge, and the default takes over.
- A cloud session cannot run Gradle. "Checked" means the three checks on GitHub are green on that commit.
- Clips, `SorceryAnimations`, `SorceryMovesets`, ~~particles~~ and sounds belong to Codex (`docs/agents/agent-coordination.md`). Dec 22, the author: particles and textures are Claude's now; none is built in this pull request.
- GitHub does not let the author review a pull request opened in his own name. "Ready for him" means out of draft, and only when he can test all of it.

## 17. Sources

- The author's messages of Dec 20 and 21, 2026, in the project chat
- The build proposal "Divergent Fist: build proposal for v0.1", approved Dec 21, 2026
- The code of [PR 36](https://github.com/NikKonakov/EF-Sorcery/pull/36) at commit b2be313
- `docs/plan/steps.md`, `docs/agents/codex-intake.md`, `docs/agents/agent-coordination.md`, `AGENTS.md`
