# Automatic checks (CI)

As of: 2026-12-28

1. [Start here](#1-start-here): what runs by itself, what is left for you
2. [What each check catches](#2-what-each-check-catches): four checks, one line each
3. [When a check is red](#3-when-a-check-is-red): where to look, what to tell the agent
4. [What only you can check](#4-what-only-you-can-check): the in-game part
5. [Make the checks required](#5-make-the-checks-required): one-time setup in GitHub
6. [Add a GameTest](#6-add-a-gametest): a test inside a running server
7. [AI review and other options](#7-ai-review-and-other-options): what quality rests on, what is ignored
8. [Details and sources](#8-details-and-sources): files, limits, links

Related: [AGENTS.md](../../AGENTS.md), [docs/agents/checks.md](checks.md) (manual checks), the pull request template.

## 1. Start here

**Every pull request and every merge into `main` runs four checks by itself. Green on all four means: it compiles, the unit tests pass, the files point at each other correctly, a real server starts with the mod, and so does a real game window.**

Default: do not merge while a check is red, and still run "Test on your PC" before you merge. The checks take pictures of the screen, but nobody but you knows how a fight feels.

- [ ] Make the four checks required for `main` (section 5, about 5 minutes, once)
- [ ] On each pull request: look at the four checks, then do the in-game test
- [ ] When a check is red: paste its Summary into the agent's chat (section 3)

## 2. What each check catches

**Four checks, from fastest to slowest. The whole run takes about 7 minutes; `server-start` and `client-start` run side by side.**

| Check | Takes | It is red when |
|---|---|---|
| `static-checks` | 10 s | A file points at something that does not exist, or the repository holds something it should not |
| `build` | 30 s to 3 min | The Java code does not compile or a unit test fails |
| `server-start` | 1 min | A dedicated server with the mod crashes, logs an error about the mod, a GameTest fails, or one was left out |
| `client-start` | 5 min | A game window with the mod crashes, logs an error about the mod, or a step of its little play does not happen |

`server-start` and `client-start` wait for `build`. If `build` is red, both are skipped.

### The game that plays by itself

**`client-start` starts the game on a screen that exists only in memory and drawn by the processor. It fights in every style, uses the energy skills, strikes the series of every style with its weapons, opens F7 and the book, and takes pictures.**

| Question | Answer |
|---|---|
| What it does | `client/check/ClientCheckStory`, one line per step. A new effect or screen gets its lines there |
| Where the pictures are | The `client-pictures` download at the bottom of the run's page, kept 14 days. Small copies stand as text (base64) in the log of the job, for an agent that can read only the log |
| Two pictures of one moment | The plain one is what the player sees, over the shoulder. The one that ends in `-side` shows both fighters from the side, without the interface. After it the camera goes back at once: Epic Fight turns the player to where the camera looks, and with a slow frame a throw went aside |
| On your PC | `gradlew.bat runClientCheck`; the pictures are in `run/client-check/pictures`. It makes no sound: before each start `build.gradle.kts` sets the main volume to 0 in `run/client-check/options.txt`, and in no other game. A sound that is missing is still a warning in the log. Gradle ends green whatever the play finds: `python tools/ci/check_server_log.py --client run/client-check/logs/latest.log` says what went wrong |
| What it cannot tell | How it feels, what is heard, what another graphics card or another mod does, two real players |

### The 14 rules of `static-checks`

**Most rules look for a mistake that compiles fine and only shows in game; `layout`, `links`, `comment-dates` and `committed-files` keep the repository itself tidy.**

| Rule | The mistake it finds | In game it would look like |
|---|---|---|
| `json` | A broken `.json` or `.mcmeta` file, or a key written twice | Every text of the mod turns into raw keys, or one file is skipped |
| `file-names` | A capital letter or a space in a resource file name | The file is never found |
| `lang` | A text key used in code, or a registered item or mob, with no line in `en_us.json` | `item.epicfight_sorcery.cursed_relic` instead of a name |
| `models` | An item with no model, or a model that names a missing texture | The purple and black cube |
| `textures` | A file that is not a PNG, an animated strip with a cut frame, a texture named in code that is missing | The purple and black cube |
| `animations` | A registered Epic Fight clip with no file, or a clip with unsorted keys | The move does not play, or plays wrong |
| `sounds-particles` | A registered sound missing from `sounds.json`, a particle with no file | Silence, or an invisible effect |
| `data-ids` | A typo in an id inside a tag, loot table or loot modifier | A Cursed mob drops nothing or stops being undead |
| `sides` | Common code that uses a client-only class, or one of the mod's own `client` classes. Reviewed exceptions are listed in `ALLOWED_CLIENT_USES` at the top of `check_repo.py` | Single player works, a dedicated server crashes |
| `known-traps` | A trap from [epic-fight-traps.md](epic-fight-traps.md): `setModifiedDamage`, the placeholder namespace `efsorcery` | Damage changes that do nothing |
| `comment-dates` | A date in a comment of the code. The files that read old saves and settings are listed in `DATED_COMMENTS` at the top of `check_repo.py` | Nothing. The code tells its history in place of what it does |
| `entity-keys` | A static map or set with a player or another entity as its key. Those that do no harm are listed in `ENTITY_KEYS` at the top of `check_repo.py`, each with the reason | After a death the new player goes on with something of the dead one; in single player the game mixes up its two copies of a player |
| `mod-metadata` | A broken `neoforge.mods.toml` or `pack.mcmeta` | The mod does not load |
| `committed-files` | `CLAUDE.local.md`, `run/`, logs, jars, files over 5 MB, merge conflict markers, Russian text | Private or generated files in a public repository |
| `layout` | A package of the mod with no line in the project layout of `docs/agents/code-map.md`, or a line whose package is gone | Nothing. The next person or agent looks for code in the wrong place |
| `links` | A link in a Markdown file whose file or heading is gone. Links to web pages are not followed | Nothing. The next person or agent does not find the document |

The job also runs `tools/clean_animations.py --check`, the check that [docs/content/animations.md](../content/animations.md) asks for after every Blender export.

Run the same rules on your PC or in a cloud session, in a few seconds:

```bash
python3 tools/ci/check_repo.py
```

It needs Python 3.11 or newer. On Windows the command is `python tools\ci\check_repo.py`.

## 3. When a check is red

**Open the red check and read its Summary page first. It names the file, the line and the reason in one sentence.**

1. On the pull request, click **Details** next to the red check.
2. Click **Summary** at the top left of the run page.
3. Copy the red part and send it to the agent that owns the pull request with "fix this".

| Red check | Most likely cause | Where the answer is |
|---|---|---|
| `static-checks` | A file or id the pull request forgot | The table on the Summary page, one row per rule |
| `build` | A compile error or a failed unit test | "Unit tests" on the Summary page lists each failed test with its reason |
| `server-start` | The mod crashes a dedicated server, or a data file is broken | "Server start" on the Summary page; the full log is the `server-log` download at the bottom |
| `client-start` | The mod crashes the game, or a key, a move or a screen does nothing any more | "Client start" on the Summary page; pictures and log are the `client-pictures` download |
| `build`, `server-start` or `client-start` with "A download server refused 3 tries" | Not the code. A download server was busy | Press **Re-run failed jobs** |

**No checks at all under the newest commit** is not green. GitHub starts a pull request's run only after a trial merge with `main`, and for a very large pull request that merge can stay undone without a message. The branch of such a pull request gets a line under `push` in `.github/workflows/build.yml`, so that each push starts the checks by itself; the line is removed after the merge.

## 4. What only you can check

**`client-start` proves that the game starts, draws and does not crash. Whether it looks and feels right is checked by you, in game.**

- How it looks: screens, the book, HUD icons, textures, particles.
- How it feels: animation timing, hit windows, combat balance, sound.
- Keys and menus: that a key works and does not clash with Epic Fight (see [docs/agents/checks.md](checks.md)).
- Two real players: that one player sees what the other does.
- Other mods: play beside the mods you use, for example Great Swordsman.
- Performance: frame rate in a fight.

Each pull request lists its own in-game steps under "Test on your PC".

## 5. Make the checks required

**One ruleset on `main` makes GitHub refuse a merge while a check is red. Your ruleset "Default" exists but is disabled, and two of its rules would lock you out as they are.**

Open **Settings > Rules > Rulesets > Default** and set:

| Setting | Set it to | Why |
|---|---|---|
| Enforcement status | Active | Disabled means nothing is enforced |
| Target branches | Add target > Include default branch | The ruleset targets no branch now |
| Restrict deletions | On (as it is) | Nobody deletes `main` |
| Block force pushes | On (as it is) | Nobody rewrites `main` |
| Require a pull request before merging | On, **Required approvals: 0** | Agents open pull requests under your account, and GitHub does not let an author approve their own pull request. With 1 you could merge nothing |
| Require signed commits | **Off** | Commits from cloud agents are signed. Commits from your PC and from Codex are not, unless you set signing up, and one unsigned commit blocks the merge |
| Require status checks to pass | **On**, then **Add checks**: `build`, `static-checks`, `server-start`, `client-start` | This is the rule that uses the checks |
| Require branches to be up to date before merging | Off | With it on, every merge forces every other open pull request to update first |

Then press **Save changes**. Type each check name into the search box; a name shows up there once the check has run, and `client-start` runs on `main` only after the pull request that brought it.

Three things change once the ruleset is active:

- Nothing can be pushed straight to `main` any more, from your PC or from GitHub's web editor. A tick in the roadmap or a line in `docs/agents/ai-notes.md` goes into the next pull request.
- If a check cannot run at all, for example a download server is down for hours, set Enforcement status back to Disabled, merge, and set it to Active again.
- Keep all four names in the list. `server-start` and `client-start` are skipped when `build` fails, and GitHub counts a skipped check as passed, so they alone would let a broken build through.

## 6. Add a GameTest

**A GameTest is a method that runs inside a real server. Use one when the question is "did the game accept this", which a unit test cannot answer.**

The tests live in `src/gametest/java/com/sorcery/epicfightsorcery/gametest/`, one class for each subject. Look for the class of yours before you make one, and take the player from there:

| What you ask | The player | From |
|---|---|---|
| A rule, within one tick | a stand-in who never joins | `TestPlayers.standIn` |
| What needs the game's own ticks or a client's packets | a real one | `TestPlayers.join` |
| A whole special, with enemies and what each of them loses | a stand-in in a fight that is played tick by tick | `FormFight` |

Every new player presses at once and his leaps stop after one. A test about the time the Focus needs calls `TestPlayers.asShipped` AFTER the player is made.

The oldest six are in `SorceryGameTests`:

| Test | Passes when |
|---|---|
| `serverStartsWithTheMod` | A dedicated server starts with the mod and Epic Fight loaded |
| `cursedMobsAreInTheirTags` | The running game counts the Cursed mobs as undead or arthropod, and as `cursed_mobs` |
| `ceGuardConfigIsLoaded` | The running server has loaded the two config values of CE Guard (step 6.1) and they are in range |
| `guardAcceptsBareHands` | Epic Fight's guard skill lists the fist and pickaxe categories and still no dagger or bow, so the guard stand-in for bare hands and plain items (`combat/guard/BareHandGuard`) was applied while the skill was built |
| `theGuardRecoilLetsGoBeforeTheNextBlockedHit` | The registered recoil clip of the temporary cross guard locks walking and turning before `DashRules.GUARD_RECOIL_LOCK_SECONDS` and no longer after it, and leaves skills usable at both sampled moments, so a dodge can start |
| `onlyACursedMobHasLastWords` | A Cursed husk killed by a player reaches the rule of the last words (`progress/hint/LastWords`); a plain husk does not, and a Cursed one does not while `hints.enabled` is off |

A new test is one more method in the class of its subject:

```java
@GameTest(template = "empty")
public static void relicIsRegistered(GameTestHelper helper) {
    helper.assertTrue(BuiltInRegistries.ITEM.containsKey(SorceryItems.CURSED_RELIC.getId()), "the Cursed Relic is not registered");
    helper.succeed();
}
```

`helper.assertTrue(condition, message)` fails the test with the message. `helper.succeed()` ends it; a test that never calls it fails after 5 seconds. The class needs `@GameTestHolder(EpicFightSorcery.MOD_ID)`: without it the server skips every test in it, and `server-start` is red because fewer tests passed than the source has. For the same reason no test is `required = false`. Tests of one batch share the place `SpecialMoveGameTests.FIELD`, and which ones run side by side differs between this machine and yours: a test that needs air under the player stands at `HIGH_OVER_THE_FIELD`, where nobody builds. Only the chunks of a test's own three blocks are loaded, and where they end changes with the number of tests: creatures more than a block or two apart stand near the middle of the world (`EnemyStatusGameTests.WIDE_PLACE`), or the search for them finds nobody. `"empty"` is a 3x3x3 cube of air to run in, the file `data/epicfight_sorcery/structure/empty.nbt`.

Run them on your PC with `./gradlew runGameTestServer` (`gradlew.bat runGameTestServer` on Windows). The server starts with no window, runs the tests and stops.

Divergent Fist keeps its GameTests in `gametest/TechniqueGameTests.java` for the same reason as M2 below. Its twenty-six tests call the methods the game's events call, with a stand-in player and a real zombie: the numbers of the fist, of the style ladder and of the balance profile in use come from the loaded config; at Lag, where a Sorcerer who has just awakened stands, a full-Focus fist hit adds nothing to the punch and brings a second impact that takes health, half a Focus brings none and is kept, and a sword brings none and spends its charge on the hit; at Echo a punch takes only its share and one swing fires once. Five were added on Dec 22 for the way up the style ladder (until then two tests were about Spark and Control). `killsByTheSecondImpactOpenEcho`: a kill outside a real fight is not counted, the kill that fills the count opens Echo, Echo's own count starts from zero, the data is marked to be sent to the client, and the old technique ladder is not touched. `killsWithEachSpecialOpenRhythm` (Dec 26, in place of the clean series): a kill of a mob that never attacked, one that came too long after the special and one with a special of another style count for nothing; one kill more than a special needs helps no other special; the count is marked to be sent to the client; the last kill that is missing comes the way the game brings it, the special's blow marks the zombie and a real punch kills it, and it opens Rhythm with a count of zero. `theNewestSpecialGetsTheKillWhateverHeDiesOf`: a kill without a special's blow is nobody's; of two specials that hit a zombie the newer one gets the kill, also when the zombie dies of a fall; a blow from before Echo is not remembered. `aRealSpecialThatKillsIsCounted`: a real Return Blow through Epic Fight kills a zombie with little health, and the kill is counted for Return Blow. `aCleanKillOfACursedMobOpensMastery`: three mobs die for real, the first two by the second impact and the third by a plain punch of the bare hand: a plain zombie, a Cursed zombie in a fight in which the player lost health and a Cursed zombie in a clean fight; only the third opens Mastery. `theKillThatOpensRhythmDoesNotOpenMasteryToo`: the kill that was missing for Rhythm is a Cursed zombie in a fight that was clean so far, killed by a real punch after a special's blow; the step is Rhythm afterwards and not Mastery, because a fight that was open when a step opened does not count for the next one. This test and the last kill of the Mastery test send a real vanilla punch through the game's damage and death events. `combatMinutesOpenTheNextStepAndAStyleChangeKeepsIt`: enough combat minutes at a step open the next one, minutes fought at another step do not, nothing opens after Mastery, and a change of the fighting style keeps the step. Only `aRealSpecialThatKillsIsCounted` goes through Epic Fight's battle mode. Another pins what does not count: a fist hit that dealt no damage brings no second impact, and a second impact on a zombie with full resistance takes no health, does not land and does not stun. Three were added on Dec 21: a second impact that takes health puts a real zombie into Epic Fight's hurt state (the stun), and the wait before it is the configured seconds; a charged Focus keeps its level for `focus.holdSeconds` and leaks after that; the training dummy of `/sorcery dummy` takes a second impact and its stun like a real mob, outlives 60 damage, is at full health again three ticks later and has not moved. Since Dec 22 `theMortalDummyDiesCountsForTheStepsAndComesBack` does the same for the dummy that can die: it has ordinary health, the Cursed one is a Cursed mob, a player's hit on it opens a real fight although it never attacks, its death by a second impact counts toward Echo, and a new one stands at its place once its second and a half is over, which the test lets pass by handing the list a later tick. One runs only when the dev-only mod MmmMmmMmmMmm is loaded, which it is in `server-start`: it finds the mod's target dummy by the mod's namespace, strikes it with a second impact and expects the impact to count as landed, although that dummy shows damage instead of dying. Four were added on Dec 22 with the balance profiles and the command scheme. `theSecondImpactGivesNoCursedEnergy`: a real second impact on a zombie in a real fight leaves the Sorcerer's cursed energy as it was. `aPunchThatBringsNoSecondImpactKeepsTheFocus`: a full-Focus fist hit at Lag that deals no damage, and one that kills its target, schedule no impact and leave the Focus full again. The hit that never lands at all (it is given back on the player's next tick) is not driven: a stand-in player has no tick. `theCommandsOfTheNewSchemeSetWhatTheyName`: every word of the command scheme of Dec 25 (`path`, `stage`, `style`, `energy`, `focus`, `trial` by short name, `stats`, `stats reset`, `debug`) is typed through the server's own command dispatcher with the stand-in player as the one who types, and sets what it names; `stage` sets each of the four steps and starts the next count from zero, the words of the old technique ladder (`spark`, `control`, `maximum`) are refused, `test goals` lets the goals of every step travel to the player's own client and hides them again, the same line without operator rights changes nothing, and four lines of the old scheme do nothing. It does not type `/sorcery config` alone, which opens a screen on a client, and no test can see that screen. `anOldCommandNameAnswersWithTheNewOne`, added on Dec 25: an old name typed by an operator changes nothing and is answered with the new one, and a player without operator rights gets Minecraft's own answer. `theProfileCommandChangesTheNextImpactForOperatorsOnly`: ~~`/sorcery set profile`~~ `/sorcery config profile` (since Dec 22), typed through the server's own command dispatcher, switches the profile for a source with operator rights, and the next second impact takes more health in Canon than in Balanced; the same line from a source without those rights, and the name `hardcore`, change nothing; the test puts the server's profile back at the end. One was added on Dec 22 for the charged dash punch, which knocks its target down for longer than the impact waits. `theSecondImpactReachesAKnockedDownTargetAndLeavesItDown`: a real zombie is knocked down through Epic Fight's own stun; a plain hit by the player takes nothing from it, which is Epic Fight's rule and the fault; the second impact takes health, gives no stun, and the zombie still lies knocked down. This is the proof of the second half of the mixin class `LivingEntityPatchMixin`. It does not throw a dash punch, so that the clip really knocks down, and for how long, shows only in game. `aTargetThatDiesBeforeTheSecondImpactGivesTheFocusBack`: a full-Focus fist hit at Lag schedules its impact, the zombie dies before the impact is due, and when it falls due nothing waits any more and the Focus is full again. `aDeathForgetsTheSecondImpactOnItsWay`: a second stand-in player is given the id of the one who threw the punch, as a respawn does, and is handed that player's waiting impact, which is the trap; after `forgetAfterDeath` with the dead player no impact waits for it, none falls due, the zombie keeps its health and it has no Focus. The respawn itself is not played, so that the game's respawn calls the listener shows only in game. Two are about the dummies of the test menu: `theDummyThatFliesIsMovedByAPushAndIsBackOnceNobodyHitsIt` (it wants nothing and walks nowhere, a push moves it, a hit starts the time until it is back anew, and its name says STUNNED for as long as a stun lasts) and `theDummyThatShootsLetsAnArrowGoStraightAheadAtItsPace` (it stands, and an arrow of its own that nobody can pick up leaves it the way it looks, at the set pace and not in its first tick).

The Ricochet has five GameTests in `gametest/RicochetGameTests.java`: in every style a parried arrow flies back into the archer for a tenth of the bar and no Focus, and into a nearer enemy if there is one; one who touches him or stands far round to the side is hit too; with the key up, too little energy, a plain block, a fireball or the skill off it goes aside for nothing; a skeleton's arrow stays one that nobody can pick up, and a trident is its thrower's again. The fifth, `anArrowHasAShorterParryThanABlow`, raises the guard 0, 1, 2 and more ticks before a blow and before an arrow: the arrow has the shorter time, from far, from near and at a sword, the whole time with the skill key, and other numbers in the settings count at once. `RicochetRulesTest` flies the shot out tick by tick.

The quick dodge aside, a part of the cursed dash, has one GameTest in `gametest/DefenseGameTests.java`: in every style and to both sides it is paid once, goes as far as the plain one, lets him punch sooner and protects as long; forward and aside it is the quick one past an enemy, who is faced before he is free, with nobody there and, with a hole in that way, aside; the dodge back stays plain, and with its switch off so does the dodge aside.

The cursed sprint, a part of the cursed dash, has five GameTests in `gametest/CursedRunGameTests.java`: in every style it is paid once, makes him faster by the setting for its way in blocks, rests, and does not come again before the key was up; the way through the air counts like the way over the floor, slow ground takes no part of it, and it does not begin in the air; a blow that hurts him, his own blow, a raised guard and standing still end it, and it does not come right after a blow, with too little energy or with its switch off; the key and the dash right after it are the quick dash for one price, the key held is the sprint, the quick dash and the quick dodge come out of it too, and each of the three is switched off by itself. With the real keys the check `client-start` tries the key and the dash on the run, the sprint, a dash out of it and the dodge to each side.

The cursed jump has five GameTests in `gametest/CursedJumpGameTests.java`: in every style he stands while he charges, a key let go in the crouch gives the lowest jump and the full charge the highest, the longer charge costs more and sends him up faster by the setting, his client is told the speed, he is free in the air and lands; a stun ends the charge for nothing, and the skill key that comes up ends no charge; no charge without that key, in the air or with too little energy, and with little energy he goes as high as it pays; the height of his own jump does not hurt as he comes down, also after a blow in the air, but the blocks below his place do, and so does what something else has thrown him up; and at an edge the jump key does not wait for what it means, because in the air the plain jump would be none. `client-start` jumps out of a sprint with the movement key held and looks whether he keeps the body of the jump. The numbers, the state and the jump key on the client (a tap, a charge, which key comes up first) have `CursedJumpRulesTest`.

The pushes off the air have five in `gametest/AirPushGameTests.java`: two pushes, one with each leg, lift him by their setting and take their price, a third does not come and the ground gives both back; none comes after a fall off an edge, without the key, the energy or on the ground; a blow that hurts takes them; and what they do to a fall, with the switch both ways, also when the game has forgotten the blocks before the push; and in the body of a cursed jump the jump key alone pushes, but not just before he lands, also on the other side of a gap. The jump at an enemy has five in `gametest/JumpAtEnemyGameTests.java`: in every style he means the enemy above him, is sent to him for the price of the same jump and hits him once for one plain punch, with the Focus untouched; an earlier jump does not bring that blow forward; who is not meant; whoever looks away only jumps; and a shield stops the blow. What the keys do and the way through the air are in `CursedJumpRulesTest` and `JumpAtEnemyRulesTest`; both moves are done with the real keys in the client check. That a started skill goes on without the skill key is asked where each skill is tested, with the switch both ways: the sprint in `CursedRunGameTests`, the charge in `CursedJumpGameTests`, the pushes in `AirPushGameTests`, the fed guard in `CeGuardGameTests`, the early dash in `DefenseGameTests`, the piercing blow in `EnergySkillGameTests`; the client check lets the key go in the charge, in the sprint and behind the raised guard. The Rebound has two in `EnergySkillGameTests`: its first form, with the wall given by hand, and the one off a wall of real blocks, straight, at a slant, out of a corner and along it.

The Rubble has four GameTests in `gametest/RubbleGameTests.java`: three styles tear a stone out from standing and the Trickster does not; both forms are paid for when the charge begins, fly, hurt the husk they were thrown at and leave him staggering; a blow breaks it off and fire does not; and a raised guard that stops a plain blow does not stop the stone. They run the flight by hand, tick by tick. Where the stone is drawn no check can see. `RubbleRulesTest` proves the arc, the growing hit box and the order of the moments.

The timed hit of Mastery (Dec 26) has ten GameTests of its own in `gametest/TimedHitGameTests.java`. Seven are written the same way, with a stand-in player; one more of that kind proves that a timed hit on a plain punch costs what the ordinary way costs, and one that a press right after a press that timed nothing does not count; and one goes through the game's own doors: a real punch of a player in battle mode, then the key the way the client's message brings it (`FocusCharge.setKeyHeld`). The three leap tests of `ChaseGameTests` that press the key after a plain punch let the window pass first (`TimedHit.letTheWindowPass`), because a test's clock stands still; `aTapThatIsHeldTimesThePunchAndPaysForTheLeap` beside them presses at the touch, once held and once short. How long the pause after a miss is and the list of attacks that can be timed are proven by `TimedHitRulesTest` alone, with a mashed key against twenty blows. The seven: its numbers come from the loaded config; a tap a tick after the touch of a plain punch takes one share, takes health at once, leaves nothing waiting and does not stun, and takes more than the same energy as a second impact; a punch that carried energy has its waiting impact brought forward without a second share; a tap in the tick of the touch lands when that tick is over and not from inside the punch's own damage; a tap after the window changes nothing; nothing is timed before Mastery, in a special, with a weapon or for a blow that took nothing; and with less than a share in the Focus nothing is taken. The clock of the world stands still within a test, so a tap gets its game time by hand. `TimedHitRulesTest` proves the window itself: where it opens and closes, the tick before the touch, the way there and back, and by how much a tap missed.

The plain rules behind them have unit tests. `DivergentFistRulesTest`: what a hit does with the Focus at each of the four steps, that one full Focus holds one, two, three and four impacts, that a fist hit which fires nothing keeps the Focus, the damage formula of the second impact, and the plan's table of punches needed for a zombie in both profiles and at every step. `StyleLadderRulesTest`: the share and the Focus a step needs, the goal of each step, and the two ways a step opens. `SpecialKillsTest`: Base has its four specials and every style its own list, each special counts for itself and no further than its goal, a fifth special is asked for from the day it comes, and the newest special gets the kill of an enemy who dies soon enough. `CombatStateTest`: among others, which fight is a clean one. `CeHudLayoutTest`: among others, where the marks stand that split the Focus bar into the parts of the step. `BalanceProfileTest`: the default numbers of both profiles, that being hit gives less cursed energy than hitting, and that only the built profiles can be named. `SorceryConfigTest`: the config holds each profile number once with the plan's default, the same two relations with the config's own defaults, and an old file that says `PVE` ends as `BALANCED`.

The hit-stop keeps its four in `gametest/HitStopGameTests.java`: real Epic Fight hits with the first and the last clip of the combo are taken for the right kind and held for the config's length, a hit takes the same health with hit-stop on and off and leaves Epic Fight's clip alone, and a second impact, a mob's blow and thorns are told apart. `theHoldWaitsUntilTheBlowHasArrived`, added on Dec 26: every strike of every clip of the four styles is held inside its hit window and a tenth of a second after its start at most, five of them, one for each way a blow can go, at the picture that was measured, and the clients are told the clip and that picture; a sword is held at the touch. `StruckPictureTest` proves how the picture is found and `HitStopRulesTest` that a hold waits for it, begins at once when it has passed, is dropped when the clip is broken off, and never waits for more than a quarter of a second. What it looks like, and that its client mixin works in a running game, no check can see: `MixinTargetsTest` only proves that the method the mixin names exists.

The bare-hand moveset and the fighting styles keep theirs in `gametest/BareHandGameTests.java`. Its first two tests are the proof of the first half of the mixin `LivingEntityPatchMixin`: they ask Epic Fight's own object for a player what the player holds. `aSorcerersEmptyMainHandHoldsTheDivergentFistMoveset`: a Human's empty hand is Epic Fight's own, a Sorcerer's empty hand and a torch give the Divergent Fist combo and stance in the fist category, a sword keeps its moves, the off hand is untouched. `everyFightingStyleIsAFistWithItsOwnNumbers`: each style's capability is in the fist category, its numbers come from the loaded config, and a Human with a saved style gets nothing. `everyStyleBringsItsOwnStanceWalkAndRun`: the stance, walk and run slots of each of the four styles are the clips Epic Fight gets for a Sorcerer in that style, and no two styles share one. `theStanceComesBackAfterARespawn`: the tick gives a player the clips of the style, and gives them again once the respawn has been noticed. `everyGroundHitFollowsAttackSpeed`: the speed rule for the ground combo of every style; a clip that breaks it fails the test by name. `theLastHitOfAComboStunsAndPushesByTheStylesNumbers`: a real zombie hurt with Epic Fight's own damage for the last clip of the Powerhouse combo is stunned and set moving at the speed the style's numbers give, a stun-immune zombie gets neither, and the first clip of the combo gets no push. They do not prove how a move looks, that a click starts the combo, or how far a pushed mob really slides: the distance is worked out from vanilla's ground friction and is the author's to check in game.

The test switch "break blocks in battle mode" has one GameTest, `gametest/BattleDigGameTests.java`: a server lets a player in battle mode dig with a sword. `BattleDigRulesTest` proves which clicks dig, and `MixinTargetsTest` that Epic Fight's jar still has the method the client mixin names. The click itself is the author's check.

The crouch, jump, fall and landing clips of the styles keep theirs in `gametest/StandardMotionGameTests.java`. `everyStyleBringsItsWaysIntoTheStance`: the clips that show how a style gets ready reach Epic Fight, each under a motion of its own, and the Brawler has two. `everyStyleCrouchesJumpsAndLandsInItsOwnWay`: Epic Fight gets the five clips of the style a Sorcerer fights in, and no two styles share one. `aLandingLocksNoLongerThanEpicFightsOwn`: the landing, which locks the player, is not longer than the one it replaces. `aRiderDoesNotLandOnTheHorsesBack`: a rider gets Epic Fight's reaction in the saddle in its place. `theCrouchedStepFollowsTheGround`: the play speed of the crouched step is 1 at the sneaking speed and grows with it. They do not prove how a clip looks.

The 24 ordinary hits of the styles have `gametest/StyleHitGameTests.java`:

- `everyStyleFightsWithItsOwnSixHits`: Epic Fight, asked what an empty hand can do, answers for each style with that style's four combo hits, sprint attack and air attack, in this order, and no hit is used twice.
- `everyHitFitsIntoItsClipAndLiftsNobody`: every clip was loaded, its hit window opens and closes in order and not after the next hit may start, all inside the clip, and none may move the player up.
- `everyHitLandsOnceAndOnlyOnWhoIsInReach`: each clip is played tick by tick on the server. A zombie 1.2 blocks away (0.8 for the knee and the air hit of Trickster) loses health exactly once, inside the window; one 2.3 blocks away loses none. It cannot tell whether a window fits the drawing. It is played in the middle of the world and not in the test room: the server puts the rooms up to 15 million blocks away, where Epic Fight's hit boxes, worked out in floats, are off by up to a block. Any new test that lets Epic Fight search for targets has to do the same. The stand-in player does not travel, because a player's own client moves him, so the full reach in `docs/content/animations.md` is calculated and not tested. How a hit looks and feels is the author's check in game.
- `theNextHitMayStartAsSoonAsTheWindowCloses`: Epic Fight, asked just before and just after the hit window of each ground hit closes, refuses and then takes the next punch; only the last hit keeps the player longer (`SeriesEndGameTests`). That a click made too early is kept (`KeptClickTest`, `MixinTargetsTest` for the names the client mixin uses) shows only in game.
- `bracedHitsWideButNotBehindHimOrThroughAWall`: each ground hit and the air attack of Powerhouse hurt two zombies side by side, one 1.8 blocks ahead, none behind his back and none behind a wall; a ground hit of any other style hurts one of the two.
- `aLargerHitBoxReachesFurtherButNotBehindHim`: the number "Hit box size" of the test menu. Each of the 24 is asked at 0.75, 1 and 1.5 whom its box meets of a row of zombies ahead and one behind: further ahead the larger it is, behind him never more than at 1, and at 1 it is the same box as drawn. It does not see whether a size feels right.
- `aSwingThatMeetsTwoCountsOnce`: the wide sweep meets one zombie and a tick later another; both are hurt, and one cell of the Focus is gone. When the first one lies knocked down, which Epic Fight counts as a blocked hit, the second one gets the Focus (`combat/rules/OncePerSwing`).
- `aHitOutOfASprintMeetsALowMobHeLooksDownAt`: the player looks 40 degrees down at a silverfish, then at the smallest slime, a few steps ahead; the hit out of a sprint of Base, of the Brawler and of the Powerhouse hurts it. The chest bends after a look down as in the series (`SorceryStyleHits.LOOKS_DOWN`). The Trickster's knee is not asked: it does not hang at the chest.
- `theKneeOutOfARunMeetsWhoeverIsLowBesideHimOrWalks`: the hit out of a run of Trickster meets a zombie, the smallest slime, a spider and a silverfish in his line, half a block and a block beside it, walking across and walking towards him; a zombie two blocks beside it is not met. `SpecialMoveGameTests.theLeapOutOfARunMeetsWhoeverIsLowOrBesideHim` asks the same of the leap out of a run, without the walking.
- `theLastHitOfBracedSplashesOverTheFloor`: a husk beside the target, out of the fist's reach, loses a small part of the hit and is not pushed, a villager loses nothing, nothing happens without a floor, and the splash takes no Focus. The cracks themselves are only drawn on a client and show only in game.

The pause after those hits has `gametest/BlowPauseGameTests.java`, and its clock the unit test `BlowPauseRulesTest`:

- `everyHitEndsInAPauseOfHalfASecond`: each of the 24 is played tick by tick at its style's own speed. He stands for 0.45 to 0.6 seconds, free to punch, use skills and turn from the moment he would have been without the pause, a held movement key waits, and the lower edge of both shoes is within 0.03 blocks of the floor. The feet are read from the whole file, because a dedicated server loads only the joints of the striking limb.
- `aDodgeStartsOutOfEveryPause`, `aBlockStandsOutOfEveryPause`, `aSpecialEndsTheSeriesOutOfEveryPauseAtEveryStep`: Epic Fight, asked as its client asks, starts each of them out of the pause of every hit. The block stops a zombie's blow in that very tick.
- `thePauseNeverOutlastsTheSeries`: a punch that reaches the server a quarter of a second after the pause is still the next of the series; one much later begins anew.
- `onlyTheAttackInTheAirWaitsForTheLanding`: off the floor the pause of a ground hit runs on and ends in time; that of an air attack waits, and what is left of the half second counts from the landing.
- `gametest/SeriesEndGameTests.java`, the endlag of the last hit: `theLastHitCostsHimAMomentButNotHisTurn` measures for every style from the contact until he is free, with the setting, without it and at nobody, and until the husk he hit can act, which must not be earlier; the seconds stand in the log. `onlyTheSpecialThatFollowsTheLastHitDoesNotWait` and `aPunchAndADodgeWait` ask Epic Fight as its client asks. That a click made in it begins nothing afterwards shows only in game.
- `gametest/SeriesSpecialGameTests.java`, the specials with which the series goes on: `theClickForTheNextHitKnowsWhatItWaitsFor` plays every one that the table of the follow-ups names, after a real hit and by the special key, and asks in every tick from its hit until the next hit may begin whether the series is said to go on; the seconds stand in the log. The click itself is kept on the client (`KeptClickTest` for the rule) and shows only in game.
- `busyHandsEndThePause`: eating ends it. That a jump, a push and another player's block end it too, that a held movement key does not, and how it looks, shows only in game.

Breaking Final Blow off with the block key has `gametest/BreakOffGameTests.java`: a press at the start, early, in the middle and just in time ends it; no guard, dodge or blow comes before `finalBlowFeintSeconds` are over, then the button that is still down raises a guard that blocks and does not parry; a press too late changes nothing. `whoeverSeesTheFeintCanPunishIt`: a blow right after it, in the middle and near its end lands and staggers him. What the client itself decides, with lag and with a kept press, no test sees.

Whom a blow or a skill may meet has `gametest/BlowTargetGameTests.java`, and the bare rule has `BlowTargetRulesTest`. `eachBodyHasItsAnswer`: every training dummy is an enemy, and so are a husk and whoever attacks him; a villager, a cow, a calm enderman and a wild wolf may be hit and nothing looks for them; his own wolf and horse and a mob of his team are spared. `anotherPlayerIsMetWhereTheGameAllowsIt`: two real players, in peace, at war, one in creative, and as mates of a team. `aSpecialGoesPastHisOwn`: a special that looks for its enemy and one that strikes with the limb. `aBlowAllRoundLeavesACowBesideAnEnemyAlone`: the spinning top and the side sweep. How the Breach and the Roller meet his own wolf stands with their own tests.

The impact of a heavy blow has `gametest/HeavyImpactGameTests.java`: Final Blow meets a husk that lives, one that it kills, and one while something else breaks the blow off, each near and far. He has to stay where he was hit until the impact is over and then fly about four blocks. A miss waits for nothing, and the picture is held for the heavy blow's own time. `theHeadbuttDrivesWhomItKillsIntoTheFloor`: the dead one stays on the spot, both play their clips, and a husk and a slime beside him are hurt once and stunned where they stand, while a cow and a husk further off feel nothing.

The special moves have `gametest/SpecialMoveGameTests.java`. It plays each move tick by tick on the server, at real mobs, in the middle of the world for the same reason:

- **The key:** `onlyASorcerersBareHandsHaveTheSpecialInTheSlot`, `aPressBeginsTheMoveThatFits` (through Epic Fight's own request, so what refuses a real press refuses here too), `theSpecialIsSentAgainAfterARespawn`.
- **The clips:** `everySpecialFitsIntoItsClip`: every clip was loaded, its hits are in order, and only the dropkick and Trickster's leaps may lift the player.
- **The moves:** one test for each: what it hits and how often, who is knocked down, who is left alone and that a turned camera does not turn the blow. What follows a dropkick that has broken a block has a class of its own, `gametest/DropkickChaseGameTests.java`: player and enemy both move, and the run, its blow, and every case in which it does not come (no block, a block that holds, a wall, a hole, too far, dead, gone) is played. Todo's hammer has one as well, `gametest/HammerGameTests.java`: only the last hit of his series opens it, and only when it lands; the enemy that hit has thrown is reached, held until then, with an early and a late press, plain before Mastery and with energy at it; those close by are hurt less; a shield breaks; a miss goes on forward, not over an edge or through a wall. The slide has one too, `gametest/SlideGameTests.java`: whoever it touches gets the kick, near or far, a little to the side, from behind, killed by it or in his own turn; a golem is kicked and nobody flies through it; the one behind is left alone; a blow of somebody else does not break the kick; a miss ends in a roll in which he can be hit. The liver blow, and the cartwheel that is put aside, have `gametest/CartwheelGameTests.java`, to the right and to the left each time (the cooldown of the specials that prolong a combo has `gametest/SpecialCooldownGameTests.java`: each of the seven comes once, then the slot still shows it and the key gives nothing, and after its time it comes again; what ends it; what the client is told. That a press for nothing leaves the kept click alone shows only in game): which key gives the liver blow and that a run never does, that it follows a hit, that the enemy doubles up in reach and the series goes on, a block, a miss, an edge, the moment in which no blow finds him, and that it carries the Focus only from Mastery on; of the knee, out of which hits it follows, landed or stopped, that a shield goes down and the series goes on, whom it meets, a silverfish too, and the same of the Focus; of the cartwheel, begun without a key, the throw to its side, a block, a miss, a wall and an edge. `everyHitInTheSeriesThatLandedGivesASpecial` presses the key in every tick of every hit before the last, for all styles, with no key, "left" and "right"; what the player's client does with a press when it hears late of the hit is `SpecialRulesTest.aPressInTheSeriesIsAskedHoweverLateTheClientHearsOfTheHit`. `theRaisedForearmsStopABlowFromTheFrontOnly` asks Epic Fight's damage hook at three moments. Todo's special in the air has `gametest/AirDropGameTests.java`: near an enemy he jumps on him, five and a half blocks up and down on him again, and the enemy can do nothing from the first blow to the second; with nobody near, behind him, or with a ravager or a spider he drops at once; after a long fall he drops at once and harder; a low ceiling stops the somersault or the jump; an enemy who is gone meanwhile, or whose tormentor is stopped, is soon free; a hit costs Todo no fall and a miss all of it, but never what he jumped up from the enemy. `theElbowWaitsForTheFloor` holds the player eight blocks up and puts him down. `aBlowFromTheAirFindsTheFloor` asks for the cracks from above the floor. `aChargedGroundBlowSendsAWaveUnlessHeIsStopped` switches the charge on by hand: the wave reaches an enemy outside the splash once and pushes him, does not come when a stun ends the movement, and is not torn out for nobody.
- **The phases and the block:** `everySpecialStandsForHalfASecondAndOnlyAHitFreesHimInThePose` plays every special three times, at nobody, at a zombie and at one who blocks. It fails for a special whose struck pose stands under half a second, for an endlag that is not as long as the config says, when a hit frees him before its held picture is over, and when a miss frees the player early. `theHeaviestBlowsGoThroughABlock` holds a real CE Guard against one clip after the other. `aBlockedSlideGivesNoKick`. `AirKickGameTests.aShieldStopsTheKickButNotInTheAir`: a husk behind a shield keeps its health and its feet, and one that has been thrown up behind the same shield is hit. `theFightGoesOnBeforeTheLandingIsOver` counts the ticks until the special key, a dodge, a hit and a step are let in after the leap out of a run and after the kick of the slide.
- **Todo's ram:** `aRamThatMeetsNobodyDragsHimOnAndBecomesARoll` (nobody there; somebody, with and without a shield; an edge; a wall) and `aRamThatComesLateIsWeak` (damage, fall or stagger, how long the stun lasts, what a block costs).
- **Todo's series:** `todosSeriesTakesHimAlongAndStillMeetsHim`: all four hits one after the other at one zombie, in the open and between two walls. Each takes his body the way of the blow, keeps him stunned and leaves him within reach of the next.
- **The specials to the side leave the line** (`CartwheelGameTests`): `theLiverBlowFoldsHimOnTheSpot` (from three distances he strikes from straight beside him, the enemy gives way along the new line, the body has turned to him), `theBackKickThrowsHimAwayFromTheSide` and `theSweepComesFromBesideTheEnemy` (about 45 degrees), `withNobodyToGoRoundTheKeyGivesTheKnee` (nobody in reach, a ravager, a wall or no floor there). They do not see the player's view turn: that is `EyesOnHimTest`. `whoGoesRoundIsNotTakenForAnotherWithHisId`: two players with one id, as the server's and the client's are in a game alone, and only one of them goes round somebody.
- **Todo after a hit of the series:** `aHitOfTheSeriesOpensTheSpecialAfterIt` (one hit, one special), `theShoulderShovesAwayAndAWallStuns`, `theSweepHitsEverybodyAtItsSide` (six in the way of the arm, each once, and three who are not; all places are seen the way his step has turned him), `theSweepThrowsTheCrowdToOneSide` (both keys, one right behind another, and with a wall there), `theSweepAfterAHitGoesOnWithTheSeries` (the next hit is the second of the series and lands, the one beside him has flown off, and the same once more), `theSweepLeavesWhomHeStruckLast` (four on the way of the arm: whoever the last hit was about stays though another stands nearer, two fly right past him, and with him out of reach the nearest stays), and `bracedHeAnswersOneBlowFromTheFront` (too early, from behind, or no blow at all: no answer, and nothing is spent).
- **The Focus:** `onlyAtMasteryASpecialCarriesEnergy`: the special of every style at every step, with a full Focus and a press of the energy key. Before Mastery it is plain, the Focus is still full and the press still waits; at Mastery it sends one impact, however many blows it has. `aKillWithTheFirstBlowLeavesTheFocusToTheSecond`.
- **The moment of the energy key:** `gametest/PressTableGameTests.java` taps it once at every tick of a special, from before it to after its blow, with and without a full gauge, and writes one row of letters for each special into the log ("Press table"). Red when a special takes the key early and late but not in between, or when a tap is lost without a word.
- **A long fight:** `gametest/LongFightGameTests.java` lets a real player of each style press the keys of the mod at random for four minutes of the game while mobs attack him. It asks for no move in particular: his meters stay in their limits, he and his enemies are never held for good (for him it counts from the last blow that met him), a Black Flash opens the Zone at least once, and a while after it nothing is left on him, no slowness, no strength, no waiting blow. It is the test for scenes nobody thought of; its message names the last keys.

The damage numbers have `gametest/DamageConfigGameTests.java`:

- `everyDamageNumberIsTheDamageOfItsOwnBlow`: in each balance profile every number of `core/config/DamageKey` gets a value no other has, every blow is struck once and must take exactly what its own numbers say. A number that belongs to another blow, that the other profile answers for, or that no blow uses, fails the test. It strikes with the same method Epic Fight calls, not with played clips.
- `everyAttackClipHasADamageNumber`: every attack clip of the mod is an ordinary hit of a style, its counter or a special, each of which has a number; the first drawings, which only a command plays, are named in the test.
- `theFloorTheFallAndTheWaveHaveTheirNumbers`: the splash of Todo's blow on the ground, the elbow drop out of a fall with its limit, and the wave's share for each other enemy.

Trickster's chase has `gametest/ChaseGameTests.java`, which presses the key through Epic Fight's own request:

- `aHitThatLandedOpensTheLeapThatFits`: each of the six hits, at Lag. `aHitThatMissedOpensNothing`, `tooLateGivesTheSpecialOutOfStanding`.
- `threeLeapsWithFocusAndTheLastOneThrows`: a whole chase out of one combo hit; the enemy staggers twice, then lies. `withTooLittleFocusOnlyOneLeapFollows`, `aLeapAtNobodyEndsTheChase`, `aBlowTakenEndsTheChase`.
- `aHeldKeyPicksTheLeap`: each movement key its clip; without a floor behind the enemy, and at a spider, the leap forward. `roundTheEnemyHeEndsTurnedRound`: the kick lands, and the drawn chest does not jump when the body turns. `roundTheEnemyHeLooksAtHimWhereverHeIs`: from three distances he ends straight behind him and turned to him. `roundOneWhoDisappearsHeTurnsAsFarAsTheWayGoes`: also when that one is gone after the kick. `theLowSweepHitsEverybodyOnce`: four enemies, one hit each, nobody falls. `theSpinningTopMeetsEverybodyAndThrowsTheNearest`: in front, behind and beside him, five quick kicks each, and the last one throws each of them away from him.
- `everyLeapTakesAThirdOfTheFocus`, at Mastery. `beforeMasteryOnlyOnePlainLeapFollows`: a full Focus and the held key open no second leap at Lag, Echo and Rhythm. `theStaggerIsEpicFightsOwnClip`.

- `theStompIsTheSpecialInTheAir`, `theStompHopsUpOutOfAnyHeightAndComesDown`, `theFallBeforeTheStompStillCounts`: the stomp from just above the floor, from the top of a jump and from nine blocks, with its way; a low ceiling; and what of the fall counts.
- `aBlockedHitOpensTheKickFromBehindForASideKey`: a hit at a zombie behind a shield, then the special with each movement key. Only "left" and "right" give the kick from behind. `aBlockedLastHitOpensItBeforeHeIsFree`: the same after the last hit of the series, before its endlag is over.
- `theKickFromBehindGoesThroughAShield`: both sides, at a zombie who has turned to face him. With a shield it breaks and he staggers where he stands, without one he is pushed away; a leap may follow in both cases.
- `theShortStepBeforeTheKickSlipsABlow`: only the first ticks of the kick from behind are safe.
- `aRaisedShieldStopsAnOrdinaryHit`: each hit of the series at a zombie behind a plain shield, with the energy key held. No health is lost, the shield stays up, the Focus stays. That only the last kick of the spinning top gets through one stands in `aHeavySpecialThrowsAndBehindABrokenBlockHeKeepsHisPlace`.
- `aSlowChaseHoldsHimFromTheFirstKickToTheLast`: the only one in real time. The chase begins with the last hit of the series, and every leap is pressed as late as it can be: the enemy is stunned from that hit to the last kick without a gap, and free after it.

The world's clock stands still inside the other tests, so the pause between two chases is proved by the unit test `ChaseRulesTest`.

These two classes cannot see how far a move travels, because a player's own client moves him, nor the return to a run after the slide, which runs on that client too. How it looks is the author's check in game.

Milestone M2 keeps its GameTests in a class of its own, `gametest/FightRulesGameTests.java`, so that two pull requests which both add a test do not edit the same lines. Its tests:

- `aHitThroughTheProtectionHurtsAndPutsItBack`: a zombie that has just been hit takes a weaker hit all the same when it comes through `combat/rules/ThroughProtection`, and his half second goes on as before, also when something throws out of the hit.
- `cursedEnergyNumbersComeFromTheLoadedConfig`: the armor rule and the four config keys of step 2.1 reach the CE maths from the config a running server has loaded.
- `mobsFromASpawnerAreNotOpponents`: in a running server an ordinary mob can be an opponent in a real fight, and a mob from a monster spawner or an armor stand cannot (step 2.2).
- `aFeatIsGrantedOnceAndOpensItsStep`: a feat is granted to a player once, opens its CE step, and a Human cannot earn it (step 2.3).
- `aSorcererGainsCursedEnergyFromRealFights`: the rules of CE gain, the reserve and regeneration, with the loaded config (step 2.4). It calls the rule methods directly; it does not prove that Epic Fight's hooks fire.
- `onlyABlowGivesCursedEnergy`: real hits through Epic Fight's hooks. An arrow and a thrown trident give no cursed energy, a punch does (roadmap question 32).
- `onlyWhatThePlayerTouchedIsHisBlow`: `combat/rules/MeleeHits` tells a punch from an arrow, thorns and a mob's blow, on both ways a hit reaches the mod.
- `theFocusChargesLeaksAndIsSpentOnOneHit`: the energy key is noted for a Sorcerer and fills nothing (charging went on Dec 25), a Focus left alone leaks, a fist hit that fires no technique adds nothing and keeps the Focus, and one sword hit spends all of it for the weapon's share of the added damage from the config (step 2.6; the fist part since Dec 22). It calls the methods directly; it does not prove that the key packet arrives or that Epic Fight's hook fires.
- `aWeaponCarriesLessEnergyThanAFistAndWearsByIt`: Epic Fight tells an iron sword from a fist and a stick, a fist hit with energy adds nothing to the punch itself, a sword hit with a full Focus adds its share (less than the second impact the same Focus gives a fist), takes no cursed energy and wears the sword, half a Focus gives a sword nothing and stays, and death empties the Focus but keeps the pool (step 2.7; the weapon's rule since Dec 25). It calls the method directly, with the item a stand-in player holds.
- `theBattleModeStanceSlowsThenChargesTheFocus`: a Sorcerer who takes the stance is slowed for the config's time and then gets the Focus raised to the config's level for free; a Human takes no stance, with a Focus that holds the level already it is only shown and shorter, it refills a spent Focus when taken again, losing health cancels it, and the slow-down is gone in every case. It calls the methods Epic Fight's mode hook and the player tick call.
- `theStanceIsShownEveryTimeAndHoldsNobodyUp`: with a full Focus the stance is taken five times out of five outside a fight, his own blow ends it in that tick, and in a fight there is none.
- `theBrawlerGetsReadyWithEitherArmAndHasTheTimeForIt`: of 200 stances each arm is drawn at least 60 times, the state sent to the clients carries the number that was drawn, a stance that is only shown lasts until the clip has run, and with a sword it is not held up for a clip nobody sees.
- `inOneFightTheStanceChargesOnce`: the stance gives its quarter once in a fight; a second stance in the same fight gives nothing, and after the fight it gives again.
- `aPunchFillsTheFocusAndALateHitDoesNot`, `withoutTheEnergyKeyAPunchIsPlainAndAPressGoesIntoTheNextOne`, `withTheKeyHeldAFullFocusAtMasteryIsFourImpacts` (`RealEventGameTests`): real punches through Epic Fight's hooks. A punch fills the Focus and the second impact does not; without the key a punch with a full Focus is plain and the Focus stays, a press goes into the next punch and is used up by it; with the key held a full Focus at Mastery is four impacts.
- `aMobThatIsAfterThePlayerIsAThreat`: a zombie that has the player as its target and is close keeps them in combat after the last fight; the same zombie with no target, or 40 blocks away, does not. The target is set by hand.
- `aSorcerersBareFistHitsHarderThanAHumans`: Reinforcement adds the config's bonus to a Sorcerer's bare fist and then applies the config's multiplier, and does nothing for a Human or with a sword in hand. It asks for the modifier and lets Epic Fight's calculator work it out; real punches are in `RealEventGameTests` below.
- `theClientIsToldWhenAFightStartsAndEnds`: the state packet is sent when a fight starts and when it ends, and not in between. A stand-in player has no client, so nothing is shown.

The tests above call the mod's rules with a stand-in player whom the game never ticks or hurts. `gametest/RealEventGameTests.java` goes through the game's real events instead: a real survival player joins the server (`TestPlayers.join`), and only their client is replaced, by a list of the packets it was sent. A hit, a kill, a respawn or a packet is a real one, and no listener of the mod is called by hand; only what is there beforehand (a stance, a held key, a feat) is set up directly. They run in a batch of their own, away from the mobs of other tests. If the listener for a punch, damage taken, the player tick, respawn, coming into view or a kill is missing or hangs on the wrong event, one of these fails; portals and the way back from the End are not covered:

- `aPunchGivesCursedEnergyAndAShotDoesNot`: an arrow and a thrown trident give no cursed energy and leave the Focus alone; a vanilla punch and a battle mode punch give energy and spend the Focus.
- `reinforcementMakesOnlyThePunchStronger`: in every fighting style a Sorcerer's punch does the Human's damage with Reinforcement and then the style's number, on both roads; thorns, an arrow and a trident do the same for both. A skill that multiplies hits multiplies the bonus too.
- `whatAFighterPicksUpDoesNotWeakenTheFist`: loot that the game puts into a bare-handed Sorcerer's empty hand, and a block held there, leave the punch as strong as the bare one, on both roads; a torch in the other hand changes nothing; a sword, an axe or a pickaxe in the hand is no reinforced fist.
- `aMobsHitStartsAFightAndThePlayersClientIsTold`: a husk's real hit starts a fight, gives cursed energy, and the next tick tells the player's client "in combat".
- `aPlayerWhoComesIntoViewLearnsTheStanceAndNoNumbers`: whoever starts to see a player in the stance is told about it, and is not told that player's energy, Focus or progress.
- `whoIsWatchingIsToldWhenAStanceBegins`: the same for somebody who was there already, picked by the game's own tracker.
- `aRespawnKeepsThePathEmptiesTheFocusAndTellsTheClient`: the server's own respawn keeps the path and the energy, empties the Focus, forgets the held energy key and sends the whole state.
- `thePacketsAreRegisteredAndReachTheirHandlers`: every packet is registered in its direction; the energy key, the path choice and "book opened" reach the server's rules, and the client is told what came of them.
- `aLowHealthPunchKillAwakensAndAnArrowKillDoesNot`: the awakening through a real kill.

Debug mode starts on in the test server and lifts the limits of a real fight. So `TestPlayers` switches it off for every player it makes, and the tests see the rules of ordinary play. `gametest/DebugProgressGameTests.java` compares the two with real punches and real second impacts:

- `inSurvivalAKillByTheSecondImpactCountsAfterAnAttack`, `inSurvivalAKillWithoutAnAttackDoesNotCount`, `inSurvivalAKillOfAMobThatIsAfterHimCounts`, `inCreativeNothingCountsWithoutDebugMode`: ordinary play.
- `inCreativeAKillCountsInDebugMode`: the author's report of Dec 25, and the line of the fight log about it.
- `debugModeLiftsTheLimitsForEveryGoalUntilItGoesOff`: the other steps, the combat minutes and a spawner mob in creative; with debug mode off the fight it had opened is over.

The rules without the game are in `FightVerdictTest`, `CombatRulesTest` and `CombatStateTest`.

CE Guard's parry and the locked guard slot keep their GameTests in `gametest/CeGuardGameTests.java`. A stand-in player raises the guard with the method Epic Fight's request ends in on the server (`SkillContainer.requestHold`), after the mod's own word about the button, so everything the server checks before a block is checked too; what the client does before it sends is not, and a hit is handed to Epic Fight's own `tryHurt`, which asks the guard; the world's clock stands still inside a test, so "later" is a guard raised at an earlier tick:

- `theFirstMomentOfABlockParries`: a zombie's hit on the tick the guard goes up is stopped, costs neither stamina nor Focus, and the zombie is stunned and pushed; one tick after the window the same hit is a plain block that costs stamina and no Focus, holds the zombie for a moment and does not push it; a guard raised again at once, or up again by itself while the button stayed down, has no window; a hit from behind is neither parried nor blocked.
- `withTheSkillKeyCursedEnergyPaysForTheBlock`: one blow on a fresh guard each time. With the key on and a full bar the energy goes down by the blow's share of the stamina bar and the stamina stays, also with no stamina left; energy for half of the blow leaves the other half to stamina, and with none the guard breaks; the Thorns take their price on top; a parry, the key up, an empty bar, borrowed time and the switch off leave the energy alone. Each time what every client is told for the wall of energy before the guard is the same as what the block then takes. `TestUiGameTests.withEndlessEnergyNoBlockTakesStamina` does the same on a real player with endless energy.
- `anArrowIsParriedButNotBlocked`: an arrow is stopped inside the window and goes through a plain block, as before; the archer is not stunned.
- `aSorcerersGuardSlotIsLocked`: with CE Guard in the slot, another guard skill, an empty slot and the three commands of Epic Fight (`skill add`, `remove`, `clear`) all leave CE Guard where it is, although `remove` and `clear` print "success"; CE Guard does not take the place of a Human's own guard skill; a Sorcerer's dodge slot refuses Roll the same way; a Human's guard slot stays open.
- `ceGuardSurvivesASaveAndWaitsForTheGuardToDrop`: the slot is right after a save and a load, and nothing is swapped while the guard is held.
- `ceGuardIsRegisteredAndNotForPicking`: the skill blocks with bare hands and a sword, is not in the list Epic Fight's screens offer in creative mode, and gets no skill book.

What comes and goes with the path in Epic Fight's skill slots has `gametest/SkillSlotGameTests.java`. Each test looks at the slots and at the list of learned skills of a stand-in player:

- `aHumanKeepsNothingTheModGave`: a player with empty slots has CE Guard and the dash as a Sorcerer and neither of them as a Human again.
- `everySkillFromBeforeComesBackWithTheHumanPath`: guard, dodge and passive skill are back in their places, also after he swapped and moved them as a Sorcerer, and also the second time; a Sorcerer cannot put another dodge into the slot of the style's dash.
- `whatThePlayerLearnedHimselfStaysHis`: a dash he knew before stays learned, or equipped if it was; a skill he put into an empty slot as a Sorcerer stays (`SkillSlotRulesTest`: as long as Epic Fight's `maxPassiveSkills` allows).
- `whatADeathTookStaysLost`: with the rule that takes skills away, the Sorcerer gets the mod's skills again and the Human nothing.
- `theSkillsFromBeforeSurviveASave`, `anOldSaveGivesTheGuardSkillAndTheDodgeBack`: a save and a load in between, and a save from before all slots were written down.
- `aForbiddenSkillWaitsForTheHuman`: each of the three passive skills the config forbids leaves the slot of a Sorcerer, cannot be put in again, and is back as a Human; other passive skills stay.
- `aSaveWithAForbiddenSkillLoads`: a Sorcerer's save with such a skill in a slot loads while the player is not connected yet; the skill leaves the slot, and the Human has it back.
- `theSkillOfAWeaponIsClosedToASorcerer`: with an iron sword in the hand the slot for its skill is empty and the key begins nothing; an orb of Death Harvest that arrives then does no harm; the skill is back as soon as he is Human, and stays with `skills.weaponSkills` on.
- `thePathWaitsForARaisedGuard`: nothing changes while a skill is held.

They do not see that the player's client is told or that its open skill screen follows (`mixin/client/SkillEditScreenMixin`; `client-start` does not look at it), and a stand-in player has no ticks, so that a slot is looked at in the tick after a change of path is not proved either.

Block, dash and dodge of the four fighting styles have `gametest/DefenseGameTests.java`; the plain rules are in `DefenseRulesTest`:

- `everyStyleBlocksParriesAndAnswersItsOwnWay`: a blocked and a parried blow play the clip of the style. Out of a block that he lets go of, a click is the first hit of the series. After a parry the Punish comes first, and then what he had pressed before it: a click the first hit of the series, the special key the counter.
- `inTheRaisedGuardAKeyNeedsAFreshBlow`: with the guard up neither the attack key nor the special key does anything without a blow, with a press older than the blow, with one that comes too late, or out of a broken guard; a press that is only told late counts from when the key went down. `PressedKeyTest` has that count. What the client really sends no test sees.
- `oneBlowIsOneAnswerAndTheZoneRests`: after a Punish no Zone for the same blow; after a Zone the next one has to wait and the guard stays up, and a Punish comes all the same.
- `hisScreenOffersTheZoneOnlyWhenTheKeyGivesIt`: what the server tells the player's client of the Zone: nothing before a blow, the whole time after a blocked one, nothing after a Punish, and after a Zone its rest. That the sign never outlasts the key at any latency is in `DefenseRulesTest`, where the arrows at the crosshair lie in `ZoneArrowsTest`, and that every style has its icon in `SpecialIconsTest`. The slot and the arrows themselves no test sees.
- `outOfABlockInACrowdTheZoneComesFirst`: three plain blocks half a second apart, then the special key with the guard up: the Zone begins in that very tick, in the middle of the recoil, takes the guard down and lands before a fourth blow would.
- `theZoneMeetsEverybodyAroundHimAndIsNotBrokenOff`: it hurts and stuns whoever stands close around him once, in front, beside and behind, a slime too, and nobody further away; all but the slime slide away from him; until it lands a blow hurts him and stuns him not; the series begins with its first hit after it.
- `anOutburstMeetsAnotherPlayer`: two real players: at hand, beyond the reach of the plain Zone and beside an enemy the Outburst meets the other one; with fights between players switched off, or out of its reach, it does not. Only whom it meets is asked, not how he falls.
- `outOfTheRaisedGuardAPunchIsAPunish`: after a plain block a click with the guard up lands within four ticks, once, and the guard stays; a second click does nothing; a blow in the middle of it is blocked and does not break it off; the series and a full Focus are as before.
- `aParryPunishesByItself`: once, and only at somebody near, who is not pushed and stays in reach, also when the block key was only tapped or is let go in the middle; not after an arrow and not when it is switched off; a click or the special key in the middle of it follows it; a dodge before it leaves it out. This test and the one before do not see what the player's own client does with the keys.
- `aParriedSlimeWaitsForTheSeries`: the same with a small and a middle slime for each style. Neither the parry nor the Punish moves it, it stands 0.3 s after the Punish, and with a click the first hit of the series lands on it. A slime has no stun in Epic Fight and the game pushes it a block away with every hit, so this is `combat/rules/HeldStill`.
- `whoGivesWayStillReachesTheAttacker`: Trickster blocks and slides back by its 0.9 blocks, clicks at the end of that way, and the Punish and then the first hit of the series land on a zombie and on both slimes.
- `aShotFromFarIsStoppedInTheWayOfTheStyle`: an arrow and then a snowball at every style, blocked and parried: nothing happens at twelve blocks, at five his clip begins; the shot does not hit him, goes off to the side or flies on past him, and is not stopped twice; stamina for a block, none for a parry; the next one is met on the other side. `theDodgeOfAParryIsSafeAndFree`: no dodge over an edge or into lava, and no rest after it. `onlyAGuardOfBareHandsStopsAShotFromTheFront`: a big fireball and a trident too, but not from behind, no potion, not without a guard, not with a sword in the hand, not with the setting off. They do not see how a shot looks on its way, nor whether he is out of its line in time.
- `everyAnswerLandsOnce`: the counter hurts a zombie 1.2 blocks ahead once and holds him; where the config pushes, he slides.
- `theDodgeKeyFollowsStyleAndDirection`: four styles, six directions: the clip, the price, how long no blow hurts him, and that he may punch before the clip is over.
- `everyStylePaysItsOwnPriceForABlock`, `onlyStepInKeepsTheSeriesThroughADodge`, `aHeavyDodgeNeedsARest`: what the settings of each style do.
- `aDodgeBeginsAsSoonAsHisBlowLetsHimGo`: after the first hit of the series and after two specials of each style, at somebody and at nobody, the dash and every dodge begin in the very tick in which he is free; the seconds stand in the log. That Epic Fight's client keeps a press that came early for 8 ticks (0.4 s) and no longer is not seen here.
- `onTheSlantHeGoesPastTheEnemyAndFacesHim`: forward and aside with a zombie ahead: past him, the body then faces him where he stands by then, and the special of that side may follow. A wall, a hole or somebody in that way gives the dodge aside, and Trickster's second one is the cartwheel.
- `withAWeaponTheKeyIsEpicFightsStep`, `thePlainStyleDashesBehindItsGuard`, `bracedMakesRoom`, `foldingGoesRoundAndComesBack`, `foldingRunsThroughSmallEnemies`: what only one style does.
- `theFloorCracksUnderStepInWhenHeDashes`: his dash tells the clients once of the broken floor, and no block changes; no other dash or dodge of any style cracks it. `FloorWaveTest`: which blocks. They do not see how the crack looks.
- `aDashIsUnderWayAtOnce`: how far it carries him in the first moment, and with a zombie in the way. `everyDodgeGoesAsFarAsTheConfigSays`: every dash and dodge of every style, Trickster's second ones too, at three lengths. `foldingDodgesTwiceInAnyDirection`: every pair, their price, the moment without protection, and that no third one follows. `foldingWaitsAfterEveryFirstMove`: pressed too late, neither a dash nor a dodge comes, and none is paid for. `stepInHasTwoDodges`: two in any direction, no third one, the dash beside them, and what `DodgesLeft` tells the marks. `everyDashNeedsARest`: a second dash at once is refused and costs nothing, for every style but Trickster, whose second one is the second of his pair, and what the mark of the dash is told: the rest and what is left of the dash. `inCreativeModeHeRestsToo`: the same where Epic Fight asks for no price. The world's clock stands still in all of these; that a rest ends in time is `DefenseRulesTest`.

They do not see how far he really goes or how fast he walks behind the guard: the player's own client does both.

Who was thrown off the floor by a blow has `gametest/ThrownGameTests.java`. A stand-in cannot be hurt, so he learns of a blow the way a client does (`handleDamageEvent`); the last test hurts a real player:

- `whoeverABlowThrewStrikesFromTheGround`: thrown by a mob, by an explosion, in the middle of a run and over an edge, for all four styles: a click gives the first hit of the series, and the special key the special from standing.
- `highUpInTheThrowTheSpecialWaitsForTheLanding`: 1.4 blocks up the key gives nothing after a blow and begins the special from standing at the landing; as high in his own jump it is the special of the air.
- `whoeverLeftTheFloorByHimselfStrikesOutOfTheAir`: a jump, a jump in which he is struck, a step over an edge, a jump while he burns and the jump after a throw has ended give the attack and the special of the air.
- `theHitInTheFlightCountsInTheSeries`: the click after it gives the second hit.
- `aRealBlowThrowsARealPlayer`: a husk strikes a player who has joined; the server knows him to be thrown until he lands.

What a parry opens has `gametest/ParryFollowUpGameTests.java`, with the same stand-in player:

- `aParryFillsTheFocusByItsPiece`: a parry gives the Focus its piece of the bar (roadmap question 170), takes no cursed energy and never empties what was there; the same with a sword in the hand.
- `whoseBlowAParryCountsFor`: an archer's arrow fills the Focus; a spawner's mob and its arrow are parried and fill nothing, and neither does a parry with `guard.parry.chargesFocus` off. Both tests also look at what the server told the clients.
- `aParryStartsTheHoldOfTheFocusAgain`: the pause before the Focus leaks is whole again after a parry, also when the Focus was high enough.

The new rules of the Focus (Dec 25) have `gametest/FocusGainGameTests.java` (what fills the Focus: a blow, a parry, a dodge, a block, the mix of attack and defence, and what gives nothing) and `gametest/EnergyKeyGameTests.java` (`aSpecialAsksTheEnergyKeyWhenItBegins`: at Mastery: no key, a plain special; the key at the beginning and let go after it, energy all the same; too little Focus or nobody in reach, nothing is taken). Their plain rules have `FocusGainRulesTest` and `EnergyKeyTest`. `EnergyKeyGameTests.theFirstFocusIsAGiftUntilABlowTakesIt`: a new Sorcerer's Focus is full and still full ten minutes later; after the first blow with energy a Focus drains as usual. What the player's own game is told (the key, the mix, a gain) is looked at in `RealEventGameTests`, and kept by `FocusSigns` (`FocusSignsTest`); the golden corners of the mix have `FocusSignsMarkTest`. A press during an ordinary special is shown only when that special is over (`FocusSignsTest.aPressDuringAnOrdinarySpecialIsShownOnlyWhenItIsOver`), and a key that was on before it stays shown (`aKeyThatWasOnBeforeTheSpecialStaysShown`). The ring at the crosshair, which says that the energy key opens the next leap, has `FocusCueTest` (what it says), `FocusCueRingTest` (its pixels), `CrosshairPlaceTest` (its middle, which the Zone's arrows share) and `ChaseRulesTest.aLeapWaitsForTheEnergyKeyOnlyAfterAPlainLeapThatLeftHimStanding` (when a leap waits for the key alone). No GameTest plays either of the two: that the server sends the ring's word in the right tick, and the ring on the screen, no test sees. `ChaseGameTests.withoutTheEnergyKeyOnlyOnePlainLeapFollows` and `withTooLittleFocusOnlyOneLeapFollows` hold the rule for Trickster's chase from the plain side; `threeLeapsWithFocusAndTheLastOneThrows` opens with a plain punch, holds the key and ends with an empty Focus, and `aShortPressPaysForOneLeapAndTheNextAsksAgain` with `ChaseRulesTest.everyLeapIsPaidForItself` play the short press that used to open all three.
- `theSpecialKeyAfterAParryIsTheCounterAtEveryStep`: for all four styles at all four steps, after the Punish of the parry, and the guard goes down. After a plain block the key gives no special while the guard is up; once it is let go, out of the recoil from Rhythm on only.
- `theCounterLeavesTheSpecialKeyAgain`: at Lag, with an empty pool, a dodge ends it at once and so does its time, and then the key gives the special.

They do not see that the player's own client hears of the parry (`combat/special/ChasePayload`), nor the sparks (`client/fx/SpecialFxClient`).

Todo's lariat has `gametest/LariatGameTests.java`: from four heights a husk at four distances is met once, lies on its back over the arm and is pushed along, and he is on the floor soon after; two beside each other go down, nobody behind him or far to his left; with the server one and two ticks late a husk a block to each side, near and further on, and one at the end of the way are met, and just outside nobody; a miss ends on one knee; a dead one turns over the arm too; and after four blocks of fall the key gives the elbow.

The movement keys from standing have `gametest/NeutralKeyGameTests.java`: for every style and key the slot shows the move, the press begins it, and while it waits the same key gives the special without a key; a side key and "back" give nothing of their own there, only "sneak" does; and an empty wait of the Powerhouse is longer from neutral than in the series. `aCounterThatWaitsLeavesItsKey` in `SpecialCooldownGameTests` holds the rule for the series, where "sneak" gives the stance too and "back" what no key gives (`CounterGameTests.sneakAfterAHitGivesTheStance`).

Whom the Brawler's answer meets has `CounterGameTests.theAnswerMeetsEverybodyInFrontOfHim`: two beside the one who struck get every punch for a share, not the hook; the healthy one falls with him, the weak one dies of the last blow and flies to his own side; nobody touches the one behind him and a cow.

Whoever is low has `gametest/LowMobGameTests.java`: every ordinary hit and every special of the four styles, without a look down, meets the smallest slime, a silverfish, a spider and a baby zombie, right in front of him and at half the way at which it still meets a zombie; that way stands in the log. A new clip is in the table by itself. `aBlowEndsAtTheFloorAndAtABlock`: a slime under a table, or one block below an edge, is not met, and its body is as high afterwards as before. The rule in numbers has `LowReachRulesTest`.

The studies, drawings of possible moves that only the development runs load, have `gametest/StudyClipGameTests.java`: `theStudiesComeAfterEveryClipOfTheMod`, so every other clip keeps the number it has in the built jar, and `aStudyPlaysToItsEndAndHurtsNobody`, played as the command plays them with a husk one block ahead.

The killing blow has `gametest/KillingBlowGameTests.java`: five specials and the four last hits kill a husk, and one of them a creeper and a silverfish; each has to fly as far as `combat/rules/KillingBlowRules` says, leave the floor, lie still on it before the body is gone, and leave what it drops where it died. `whoeverTheBrawlerKillsKnocksOthersDown`: his body into three slimes and into two husks, and a slime into two husks, which splits where it lands; nobody loses health, a cow and a husk beside the way stay as they are, and so does everybody when the Powerhouse kills. `theLivingAndTheOrdinaryHitsStayAsTheyWere` is the other half. The heavy blows that kill are measured in `HeavyImpactGameTests`. The plain numbers have `KillingBlowRulesTest`.

The special to the side out of a dodge has `gametest/AfterDodgeGameTests.java`: `theSpecialToThatSideComesAtOnceAndMeetsHim` dodges in every style to both sides with a zombie 1.0, 1.6 and 2.2 blocks ahead and presses the key from the first tick on, with no direction; the move begins when the dodge lets him go, hits, and nothing protects him in it (when each hit stands in the log). The Trickster is straight behind the enemy then and the Brawler straight beside him, and every body has turned to that one. `otherwiseTheKeyGivesWhatItAlwaysGives`: too late, with "back" held, while it cools down, and without stamina. They do not see that the player's own client keeps the early press (`client/EarlyPunch`).

The second part of a special, in which nothing gets at him, has `gametest/UntouchableGameTests.java`: five specials are played tick by tick, and he is safe from the beginning of the second part to the last blow, on while the picture of a last blow with weight stands, with nobody there never, and a fall and the void always count. The common rule of what gets at him in a special (`combat/special/Protection`) has `ProtectionTest` and, in `SpecialMoveGameTests`, the kick out of a run with a push at him in every tick: open in the run, not stopped or pushed from the jump on, not hurt while the picture of the kick stands, open again after a miss. `BlowPauseGameTests` plays every ordinary hit of every style: he cannot be stunned exactly in the ticks in which its window is open. One test holds the whole table of clips: a new clip with several blows and no second part fails it.

Whoever Epic Fight does not animate, a slime for example, has `gametest/HeldStillGameTests.java`: every blow of Return Blow, Counter Barrage, Brace and Answer, the storm of kicks and the spinning top meets a small and a middle slime that hops by itself; the hold stops every movement, always ends, and is given to no golem, zombie or player. `nobodyLightFliesOutOfSight`: the smallest slime, a silverfish and a chicken against a zombie, for a push of a special, the last hit of every style, and its hits in the air and out of a run. `SlideGameTests.aSlimeWaitsForTheKickToo` plays the slide against slimes that stand, hop towards him and hop away. Every blow holds them like a zombie (roadmap question 269): `aPunchHoldsThemAsLongAsAZombie` gives a zombie, a slime of each size and a chicken the first hit of every style and compares the ticks; `seriesWithoutEndLetThemHaveTheirTurn` punches whole series for twice the limit and asks for the pauses of the first series, the limit in a row and a whole turn; `aCrowdOfSlimesStandsStillAndHurtsNobody` punches five slimes that hop by themselves: held, none moves or goes up whatever pushes it and its touch hurts nobody, afterwards it hurts again, the little ones of a held slime that splits are free, and the push of a last hit still moves a slime.

The hold of an enemy has `gametest/HoldStunGameTests.java`, which counts in ticks how long a real mob is stunned:

- `aStunLastsAsLongAsAsked`: 0.8 seconds for a zombie and 1.0 for a cave spider. Epic Fight alone makes about 0.15 of both.
- `aWhipLastsAsLongAsAsked`: the same for the picture of Todo's series, longer and shorter than its clip, and a spider who only flinches. `theNextHitLetsTheWhipGoOn`: prolonged, it goes on where it was.
- `aBlockHoldsForAMomentAndLetsGo`, `anAnswerHoldsHimUntilItLandsAlsoWhenItIsBrokenOff`: with no answer he is free after the config's time; with one begun late he is held until it would land, and a second one after it does not hold him.
- `aShorterStunDoesNotCutTheHold`: a second, shorter stun in the middle of a hold, as the second impact brings it.
- `punchesWithoutEndLetHimHaveHisTurn`: a punch every quarter of a second, for ever: never held longer than the limit, then free for a whole turn. `secondImpactsDoNotTakeHisTurn`: the same with whole series and a second impact after every hit, without a break, with the pause after each hit, and by two players. `afterTheLastHitItIsHisTurnUntilHisBlowComes`.
- `everyHitHoldsHimThroughThePause`: Brawler's last hit, whose own stun is shorter than the pause, and Trickster's hit in the air, whose pause begins with the landing. `aSpecialOutOfTheLastPauseHoldsHimUntilItLands`: begun late after the last hit, and he is free when it did not land.
- `aSprintHitStunsHimOnHisFeetAndTheSeriesGoesOn`: the hit out of a sprint of all four styles. The zombie is hurt, stunned and not on the floor; the first hit of the series, begun as soon as the player may strike again, finds him stunned and hurts him (a zombie on his back takes no ordinary hit, which is how the test failed while the hit threw); left alone he is free after the style's `sprintStunSeconds`.
- `afterAParryOnlyTheSeriesAndTheCounterHoldHim`: after the Punish of a parry, in every style: the first hit of the series and the counter hold him until they land; from Final Blow, the ground blow and the hit out of a sprint he is free after `punishStunAfterParrySeconds`, before they land.
- `nobodyIsHeldWhoCannotOrShallNotBe`: a golem and a player.

The rules without the game are in `HoldRulesTest`, the length of a stun in `StunLengthTest`, and in `StunPaceTest` how a clip fills one that is longer or shorter than itself. Whether the hold feels right, and how the flinch looks when an answer prolongs it, only the game shows.

The plain rules of the guard have unit tests: `ParryTimerTest` (the window, tapping, a button that stays down, one parry per press, no wait after a parry), `SkillSlotRulesTest` (who has which skill in which slot, what comes back to a Human, and which change is refused), `CeModelTest` (filling the Focus at once, and that it never makes cursed energy), `SpecialRulesTest` (what may follow a parry, how much Focus a charged special needs). What nobody checks automatically: the closed slot in Epic Fight's skill screen, the skill book's button, that the client tells a new press from a button that stayed down (`client/GuardPress`) and that nothing fails while it asks, that the client's copy of the slot is right again after a refusal, the sound, the particles and the clip, which need a client.

The mod's own sounds have `gametest/SoundGameTests.java`, which listens to NeoForge's event for every sound the server sends:

- `everyStyleHasItsSetOfSounds`: the 24 ordinary hits, light set or heavy set, the last hit of a series heavier.
- `aBlockSoundsLikeWhatStopsTheBlow`: bare arms, bare arms with the Focus paying, a sword.
- `aParryHasItsOwnSound`: the ringing one for a blow, the small one for a shot, and no block's sound with it.
- `theTrickstersParryFromFarDoesNotRing`: a shot that flies on past the Trickster and a blow from beyond his reach are heard as air that rushes past; an enemy within his reach still rings, and so does the shot Base steps aside from.
- `aSecondImpactSoundsLikeItsEnergy`: three cells, two, one.
- `theWayIntoTheStanceIsHeard`: the Powerhouse's clap, the crack of the Trickster's neck and the energy of Base are heard in their stance, and not when a blow has broken the way into it off before.
- `theStanceHasItsDrum`: the drum at the start, "ready" only when the stance is complete.
- `aSorcerersDashIsHeard`: Epic Fight's Step, by a Sorcerer and by a Human, and Trickster's dash round the enemy.
- `aZoneThatIsOneShockIsHeardOnce`: the Zone with nobody around. Brawler's fist in the floor with its small crack and Powerhouse's clap are heard once, and no swing; the other two swing.
- `theFeetAreHeardInEveryDashAndDodge`: the dash and the three dodges of all four styles, played to the end: one push, then one landing.
- `anAttackOutOfARunIsHeardFromItsBeginning`: the rush of all four styles, when he sets off.
- `twoOfBracedsSpecialsHaveTheirOwnSound`: Powerhouse's answer after a blow he took and his arm to the side, and beside them a special with the shared sound.
- `theBrawlersShortSpecialsSoundLikeSpecials`: Liver Blow and Rising Knee, which leave the enemy standing, land like a special and not like a punch.
- `aSpecialIsHeardToWindUpAndThenToStrike`: one special of every style, played whole and broken off: the wind-up only while he can be broken off, the blow in the tick in which he can't any more, no other swing.
- `heavyKicksAndFinalBlowHaveTheirOwnHits`: three heavy kicks, five leaps of the Trickster, Final Blow.
- `aHeavySpecialIsHeardToWeighAndToThrow`: the depth under a heavy kick and the gust when the enemy flies, once each; no second depth under Final Blow; neither with a short hook.
- `aBlowIntoACrowdGoesDownInTones`: seven enemies in one tick are one full hit and four quieter, lower ones, two ticks apart; the next blow cuts off what is left; another fight far away and the weight of a heavy special stay full.
- `anArmThatSweepsAlongIsOneBlow`: Powerhouse's arm meets one enemy after the other, and the second is already the lower tone; any other hit three ticks later is a new blow.
- `theFloorCracksWithItsOwnSound`: a narrow and a wide crack, and nothing without a floor.
- `theGamesStepIsSilentWhereTheClipTreads`: in battle mode with bare hands the server sends no step, in the ordinary mode and with a sword it does.
- `theEnergyKeyIsHeardWhenItGoesOn`: once for a press and once for a held key; not for a press that is taken back, a second press in the middle of a blow, too little Focus or a Human.

The step in a walk and run of the styles is played by the client. `FootfallsTest` counts one for each foot of a round, at four speeds, forward and backward, and reads the clips: whoever redraws one gets the new numbers from its message.

The sound of a perfect dodge is played by the client too, with the picture, so no test hears it. `aBlowOfBattleModeMakesTheDodgePerfect` in `gametest/DefenseGameTests.java` proves the message both hang on.

The switches of the sounds in the test menu work in the client (`client/fx/SwitchedSounds`): the server tests hear every sound as with all switches on and as the first set asks for it. What a switch puts in its place is worked out by `SwitchedSounds.heardAs`, and the unit test `SoundMomentTest` tries that for the two sets; that the game then plays it, no test hears. Nor does a test hear the knock of a refused energy key, the full gauge of Black Flash, or the glass of a guard that breaks: the first two go to one player alone and not through the event the tests listen to, and no test listens when a guard breaks.

The unit test `SoundFilesTest` reads the files: mono, a subtitle for every event, no file that nothing plays.

The test panel keeps its GameTests in `gametest/TestUiGameTests.java`:

- `everyTestSwitchGoesOnAndOffAndTheClientHearsOfIt`: the switches of the test menu start as every player has them, go the other way and back, what the client is sent says which one is on, and with test mode off all are as usual again.
- `anEndlessMeterIsFullAgainInTheNextTickUntilItIsSwitchedOff`: Focus, cursed energy, stamina, health and hunger of a real player are full again in the next tick, a deadly blow does not kill, and with test mode off nothing is filled any more.
- `withoutCooldownsEachOfThemComesAgainAtOnce` (in `gametest/SpecialCooldownGameTests.java`): with "No cooldowns" on, a special that waits is ready at once and none that is used waits, the player's client hears of it, and with test mode off the next one waits again.
- `withoutCooldownsTheDashAndTheDodgesAreBackAtOnce` (in `gametest/TestUiGameTests.java`): with "No cooldowns" on, a dash and a dodge that are used up are back as soon as the move is over and not in the middle of it, the Trickster's dodge is not given back while the second move of his pair may follow, and with the switch off nothing comes back by itself.
- `withoutCooldownsEverythingOnTheListIsReadyAtOnce` (in `gametest/CooldownGameTests.java`): everything on the list `combat/cooldown/Cooldown` waits after its use, and with "No cooldowns" on all of it is ready at once. Whoever adds a line to the list adds its use to this test.
- `hisClientIsToldWhatRestsAndWhenThatChanges` and `aRealPlayerHearsOfARestOnce` (the same file): the player's client is sent the rests that only the server counts, once for each change, anew for a new player on the client, and at once when one ends early. `hisClientIsToldWhichSkillsHeHasSwitchedForHimself`: the same packet says which skills a tester has the other way round from the settings, once for each change, and nothing once all are back. The unit test `CooldownTest` finds a rest in the settings that nobody put on the list.
- `everyNumberOfTheTestMenuIsSetAndGivenBack`: every number of the tab "Config" can be set to both ends of its bar, the settings behind it take that, the changed ones stand in the text to hand on, and "usual" gives them back.
- `aButtonOfTheTestMenuWritesNothingIntoTheChat`: every button a client sends does what its command does, the chat stays empty, a line that fails tells the menu why, and without operator rights nothing happens.
- `thePanelShowsTheValuesTheModTracksForAPlayer`: the panel built for a Sorcerer holds the groups of the mod's own values, and the cursed energy and Focus rows show what the player's data holds. No screen is drawn: a stand-in player has no client.
- `aFeatureAddsItsOwnGroupAndABrokenOneDoesNotBreakThePanel`: a group registered with one call appears on the panel, and a source that throws is counted on the panel while the other groups stay. The source throws on purpose, so the server log of every run has one warning from it.
- `thePanelShowsDivergentFistAndTheFightingStyle`: a Sorcerer's panel has the Focus's hold time, the Divergent Fist group and the Fighting style group; a Human's has neither group. After a real fist hit with a full Focus the panel shows one impact on its way, and after it is delivered the last impact. No combo is played, so the last hit of a combo stays "none yet".
- `debugModeIsOneSwitchKeptOnThePlayer`: without a choice the switch follows the kind of run (on in a development run, which the test server is), a choice set on the player is read back, and the panel follows it. It does not type the command and does not save and load the player.
- `theFightLogIsOnlyForAPlayerWithDebugMode`: with debug mode on, a second impact adds one line to the fight log, which names the target, and the log's file grows; with debug mode off the same impact, a line and a note add nothing to the screen or the file. A stand-in player has no client, so the test reads the log's own count of lines sent, not a screen.

The window "Enemy" (switched on with the button "Enemy" of the test menu) has `gametest/EnemyStatusGameTests.java`:

- `everyStateOfAnEnemyHasItsName`: free, stunned, knocked down, guard broken, attacking and blocking are each named while they last, and all but the blocking one are free afterwards.
- `aShortStunIsStillToldWhenItIsOver`: a stun of 8 ticks shows the time left while it lasts, then its length for two seconds, then nothing.
- `whoeverIsLookedAtOrWasHitComesBeforeTheNearest`: which of several enemies the window is about, nobody past 16 blocks, and nothing is sent while it is switched off.

The fight log's plain parts have unit tests: `FightLogTextTest` (every line for the screen, the readable names of attacks, the layout of a line of the file), `FightLogLinesTest` (eight lines kept, old ones dimmer, the size it starts at) and `FightLogFileTest` (every line is in the file, a full file is kept once and a new one starts). `StunTimerTest` covers the training dummy's stun length. What nobody checks automatically: the drawing of the log, that every kind of event really reaches it in a fight (only the second impact is driven by a server test), and the damage numbers of the dev-only mod.

The panel's plain rules have unit tests: `TestPanelTest` (rows, what is cut and how the panel says so, columns, and that the panel is drawn smaller until it keeps to its share of the screen's width), `TestUiRulesTest` (when it is on and how often it is sent), `TestPanelPayloadTest` (the packet) and `HudSpotsTest` (a place is the gap to the nearest edges, it stays on screen at any window size, a part that grows keeps its corner, and the text of the file reads back). What nobody checks automatically: the drawing, the dragging with the mouse, the F7 key, and the reading and writing of the file on disk, which need a client; and the server's sending of the panel (at once to a new client, then five times a second, "off" once, nothing while debug mode is off), which needs a connected player. Nothing fails when a new saved field gets no row on the panel: that is the reviewer's check. Since Dec 22 the same tests cover what the F7 screen adds. `HudSpotsTest`: a size stays between 30% and 150%, one step is the next 10%, a part too large for the screen is drawn at the largest size that fits and is wholly on the screen at every size and in every corner, the file keeps sizes, hidden parts and the short view next to places, and a file from before any of these still loads. `PartStripTest` (since Dec 26, in place of the tests for the list F7 had until then): of the buttons beside a part none lies on another one, on the part or outside the screen, at every interface scale and wherever the part stands, and the mouse reaches them from the part. `UiBuilderTest`: an element stands at its usual place until it is moved, stays on the screen, keeps to its own size limits, resetting one leaves the others, and a mistake in a declaration is named. `TestPanelTest`: the panel starts at the even-lettered size nearest to 70% and aims at a third of the screen's width, on a 2560x1440 and on a 1920x1080 screen it is smaller than the first rule made it, in the small development window it is not, a size the player chose may take the whole width but not more, and the short view is one group of the rows marked for a fight. Since Dec 23, for the windows of the test UI: `WindowFrameTest` (at every GUI scale a button of a title bar is at least 28 screen pixels high, is hit where it is drawn, and lies on no title), `MouseGripTest` (a click with a small shake is no drag, and what is held keeps its point under the mouse), `PartButtonTest` (what each button changes, that of a hidden part only the eye works, a minimized or hidden window comes back as it was, and its title bar stays where it is) `WheelStepsTest`, and since Dec 26 `WindowStackTest` (a bar that lies under a window takes no click meant for the window). Nobody checks automatically that F7 frees the mouse and that a click reaches a button: that needs a client.

The mod's items keep their GameTests in `gametest/ItemGameTests.java`:

- `theModsTabHoldsEveryItem`: every item the game lists for this mod is in the mod's own creative tab, and also in the vanilla tools, ingredients or spawn egg tab.
- `aBookAndASpiderEyeMakeTheSorceryBook`: the running server accepted the recipe and the advancement that shows it in the recipe book.
- `theBookIsUsedOnlyOutsideBattleMode`: the server's right-click code accepts the Sorcery Book outside Epic Fight's battle mode and keeps it, and passes in battle mode. That the screen opens is a check in game.

A test that needs a player uses NeoForge's fake player (`gametest/TestPlayers.standIn`): a real server-side player object with no client behind it. NeoForge keeps him for the whole run, so `standIn` takes away what a test before has left in the mod's unsaved player data. Without that `withFocusHeStaysBracedLonger` passed in the full run and failed in a run of a few classes.

The empty slot beside the hotbar has `gametest/EmptySlotGameTests.java`, with a real player who has a sword in the selected slot:

- `inTheEmptySlotTheHandIsEmptyForEverybody`: Epic Fight gives him the fists of his style, the special of the bare hands is in its slot, the sword's damage is off, and another player is sent an empty hand. `theBareHandDigsAsABareHand`: a pickaxe beside it does not help.
- `lootAndTheKeysLeaveTheHandEmpty`, `whatIsPutIntoTheHandMovesIntoTheInventory` (a command; with a full inventory it falls to the floor), `aHitWithTheOffHandDoublesNothing`, `aDeathLosesNoItemAndADimensionKeepsTheChoice`: nothing stays in it, and every item is there once.
- `thePickKeyLeavesTheEmptySlot`, `anotherSlotLeavesTheEmptyOne`, `onlyASorcererHasItAndOnlyWhileItIsSwitchedOn`: when it is left, and that the client is told.
- `battleModeFindsTheFistsInTheHand`: battle mode took the empty slot. The packets come in the client's order, so the server draws the style's way into the stance although a pickaxe is in the selected slot, and it keeps for the client that battle mode chose.
- `anAxeIsAWeaponAndAPickaxeIsNot`: what battle mode leaves in the hand from Rhythm on: swords, axes, the mace, the trident, bows and the shield; not a pickaxe, a shovel, a hoe, food or a block. Before Rhythm it leaves nothing (`FistsInBattleRulesTest`).

`EmptySlotRulesTest` turns the wheel through all ten places, `FistsInBattleRulesTest` plays battle mode on and off tick by tick (a weapon, food, a blow, a slot he selects himself, two quick presses), `EmptySlotPlaceTest` puts the cell beside everything else that is drawn there and looks at its picture, whose frame has to be closed for a slot moved with F7, `UiBuilderTest` drops an element on a bar it keeps clear of, `MixinTargetsTest` looks into the compiled Minecraft for the places the client mixins hang on, and `EmptySlotMixinsTest` whether those places still do what the slot needs them for. The keys, the wheel, the message of a hidden slot, the picture, and which items battle mode takes for weapons show only in game.

## 7. AI review and other options

**Quality here rests on three things: the four CI checks, a critic round by Claude in the project chat, and your test in game. The two free AI reviewers on this repository do not work and are ignored (the author's decision, 2026-12-20).**

Default: before a merge, look at the four checks, read the critics' report, run "Test on your PC". Do not wait for CodeRabbit or Copilot.

| Reviewer | What it did on #18 and #21 | Why it is ignored |
|---|---|---|
| CodeRabbit | Skipped drafts, then posted that the repository gets no automatic reviews and reported "Review skipped: manual review required" | Free reviews are rationed and need a manual trigger each time |
| GitHub Copilot code review | Answered both times that it could not review because the account has no quota left | No quota on the author's account |

Neither is one of the four checks. Never add either as a required check: a pull request would then wait on a review that does not come.

### Remove them (optional, about 3 minutes)

**Removing them only stops their comments on every pull request. It changes nothing in the checks.**

Both are account settings, so only the author can do this:

1. CodeRabbit: profile picture > **Settings** > **Applications** > **Installed GitHub Apps** > next to CodeRabbit click **Configure** > **Uninstall**. To keep it on other repositories, choose **Only select repositories** there and clear EF-Sorcery instead.
2. Copilot: profile picture > **Copilot settings** > **Code review** > turn off **Automatic Copilot code review**.

Options that are not set up, because each is the author's decision:

| Option | What it adds | What it needs | Cost |
|---|---|---|---|
| Claude review on each pull request, as a workflow | Claude reads the diff and comments on the pull request | In Claude Code on a PC: `/install-github-app`, pick the review workflow, about 10 minutes. It stores a secret in the repository | With a subscription token it uses the Claude plan limits. With an API key it is billed per use. It skips draft pull requests |
| Code scanning (CodeQL) | Generic Java security warnings | One click in Settings > Advanced Security | Free for public repositories; little use for a mod |

## 8. Details and sources

**Files**

| File | What it is |
|---|---|
| `.github/workflows/build.yml` | The workflow: jobs `build`, `static-checks`, `server-start`, `client-start` |
| `tools/ci/check_repo.py` | The 16 rules. One function per rule, named `check_<rule>` |
| `tools/ci/test_check_repo.py` | 66 tests that break a small fake mod, at least once per rule, and expect the rule to notice |
| `tools/ci/test_summary.py` | Writes the unit test table on the Summary page |
| `tools/ci/check_server_log.py` | Reads the server log: every GameTest of the source ran and passed, names each failed one, no error about the mod |
| `tools/ci/test_check_server_log.py` | 11 tests of that reader, on log lines copied from real runs |
| `tools/ci/gradle_retry.sh` | Runs Gradle again when a download server refuses the runner |

**Limits**

- `static-checks` reads files; it does not run the game. It knows the usual patterns of this repository (`DeferredRegister`, also through a method that hands the name on, `nextAccessor` with a name in quotes or a constant ending in `_FILE`, and a whole texture name `"textures/….png"`). An id that the code builds from parts at run time is not followed. The unit tests `BookLangTest` and `DataFilesTest` cover the book's keys and the Cursed mobs' files; a run-time key that neither test lists is checked by nobody.
- `server-start` uses NeoForge's game test server. It needs no EULA file and stops by itself. It loads the same dev-only mods as `runServer`.
- It has a folder of its own, `run/game-tests`, and `build.gradle.kts` turns the loader's file watcher off there (`disableConfigWatcher` in `fml.toml`). The watcher reads a config file again in another thread after each write, and a test that had just written a setting could find the one from before: one red run on Dec 27, in a commit that changed no setting. Each start also throws the settings file of the mod away, there and in `run/client-check`: it keeps the numbers it was written with, so a changed default would be tested in CI only and not on your PC. The server saves its world there when it stops, with every block and mob a red or stopped test left in it, so each run deletes that world first and begins with a new one.
- A check proves that something is not broken in a known way. It does not prove that a feature works.

**Sources**

- NeoForge game tests: <https://docs.neoforged.net/docs/1.21.1/misc/gametest>
- ModDevGradle run types: <https://docs.neoforged.net/toolchain/docs/plugins/mdg/>
- GitHub rulesets, available rules: <https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/available-rules-for-rulesets>
- Claude Code GitHub Actions (AI review option): <https://code.claude.com/docs/en/github-actions>
- Removing an installed GitHub App: <https://docs.github.com/en/apps/using-github-apps/reviewing-and-modifying-installed-github-apps>
- Automatic Copilot code review setting: <https://docs.github.com/en/copilot/how-tos/copilot-on-github/set-up-copilot/configure-automatic-review>
