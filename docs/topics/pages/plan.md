# The plan after pull request 115

As of: December 29, 2026. PR #115 is merged into `main` (`cce6eb79`), and decisions [452 to 463](../../plan/decisions/401-500.md) are incorporated.

1. [Start here](#1-start-here): the order in one line
2. [Weak sides first](#2-weak-sides-first): what may go wrong
3. [Order of work](#3-order-of-work): six stages
4. [Pull request 115](#4-pull-request-115): what still has to go in
5. [Quality round](#5-quality-round): one place for each special
6. [The next pull request](#6-the-next-pull-request): seven packages
7. [Growth: one tree](#7-growth-one-tree): stages, goals, picks
8. [Skills of cursed energy](#8-skills-of-cursed-energy): jump, healing, picks
9. [Rules of the fight](#9-rules-of-the-fight): kinds, extenders, blocks
10. [Black Flash and the Zone](#10-black-flash-and-the-zone): phases, trail, limits
11. [Interface, effects, sounds, settings](#11-interface-effects-sounds-settings): what is seen and heard
12. [World, body, balance](#12-world-body-balance): the stage after
13. [Release](#13-release): scope and license
14. [Where docs/plan says something else](#14-where-docsplan-says-something-else): seven differences
15. [Open questions](#15-open-questions): what waits for the author
16. [Sources](#16-sources): what was read, what was not

Related: [Game Design, version 3](game-design-v3.md)

## 1. Start here

**Finish #115, then a quality round, then one pull request that begins with the tree of growth, then world and balance, then the release.**

- **Default:** this order. The author set it on December 25, 26 and 28, 2026.
- **New here:** the decisions of December 28 on growth, energy skills, the fight, the Black Flash and the interface. `docs/plan/` holds the first of them, in the rows 433 to 438 of the decisions.
- **What counts:** a row marked "Decided" is the author's decision. "Proposed" is not: it was suggested and he did not object.

Next steps:

- [ ] Author: read sections 2, 3 and 15 (about 5 minutes)
- [ ] Author: play #115 and say when it may be merged
- [ ] Agents: write the other decisions of sections 7 to 11 as rows into `docs/plan/decisions/`, each when its package is built

## 2. Weak sides first

**The next pull request is very large, and the release has no date.**

| # | Weak side | What holds it |
| --- | --- | --- |
| 1 | Growth, skills, fight rules, Black Flash, interface and settings come in one pull request. Nobody can test that in one sitting | Seven packages. Each ends with green checks and its own list for about ten minutes of play |
| 2 | Growth takes about 5 to 8 hours to stage 5 (estimate). The aim was an hour and a half, two at most, for advanced things | The balance stage measures it; the numbers are settings |
| 3 | Nearly every number is a first guess, and balance comes last | Each package leaves its numbers in one table for the balance stage |
| 4 | The quality round shows the player almost nothing new | The interface in the book's look and the price at the slot come with it |
| 5 | Many looks were judged as drawings, not in the game | A look counts as done only when it was seen in the game |
| 6 | Nobody has checked whether code of Epic Fight was copied. That decides which license is possible | A check before the release |

## 3. Order of work

**Six stages. Default: one after another, each merged only on the author's word.**

| Stage | Holds | State |
| --- | --- | --- |
| A. Fighting styles | Styles, specials, defence, the book | In `main` |
| B. Energy and Black Flash | Energy skills, strengthened specials, Black Flash, Zone, effects | In `main` ([#115](https://github.com/NikKonakov/EF-Sorcery/pull/115), `cce6eb79`) |
| C1. Quality round | A pull request of its own. One place for each special, old rules removed, the interface in one look + single-hub **Book-Style Special Seal** ([camera-and-interfaces.md](camera-and-interfaces.md), row 462) | Open: [#117](https://github.com/NikKonakov/EF-Sorcery/pull/117). Cards, the clean-up and the seal are written ([steps](../../plan/steps.md), step 8.4); not played |
| C2. Growth and the new rules | Point Well (`1 -> 3 -> 5 -> 8 -> 10` pts) & XP reshuffle ([progression.md](progression.md)), `Base` `Lag` split, `Cursed Mend` (4 forms), `Reflex Circle`, `Cursed Bolt` (`Binding Chains`), skill variations & 11 new skills ([energy-skills.md](energy-skills.md)), 4-style special reworks & 8 Zone exclusives ([moveset.md](moveset.md)) | Package 1 (Point Well, reshuffle, `Lag` split) is written in #117, not played. The rest is designed (rows 456 to 461), no code |
| D. World and body | Cursed mobs, body growth, and 6 Exploration-Only Ancient Vows ([progression.md](progression.md), row 459) | All six vows written, not played (rows 483, 484); mobs designed |
| E. Balance | `2 -> 4 -> 6` Focus magazine, hybrid `CeCost`, stamina & dodge relief, 5-stage punch curve, `BALANCED` & `CANON` (`flasher`) profiles ([balance.md](balance.md), rows 452 to 455) | Written in [#117](https://github.com/NikKonakov/EF-Sorcery/pull/117) in 5 commits, not played |
| F. Release | Checks beside other mods, license, release files, page | Not started |

## 4. Pull request 115

**No new features. The last repairs are in; what is left is a check of the whole and the author's play.**

| Last repairs | State |
| --- | --- |
| The view the player used last comes back after the game was closed. For now only in the development run (row 429) | In, not played yet |
| A camera set very near stays there after a restart. For now only in the development run (row 430) | In, not played yet |
| The Trickster's ring closes in time in a leap that another one follows | In, not played yet |
| "Break free" no longer works in the middle of a Black Flash's picture | In, not played yet |
| The moves of the Zone are called "Zone specials" everywhere; "zone attack" is only the sweep out of the block | In, not played yet |
| A Sorcerer cannot learn the closed skills of Epic Fight from a book: Meteor Slam, Revelation, Demolition Leap, Phantom Ascent, Hyper Vitality. The button in the book is off and the book is not used up. Weak side: he loses the little health and stamina of Hyper Vitality | In, not played yet |
| README: only the description of the project, without a roadmap and without a license line | In. The project layout and the commands for development stand in `docs/agents/code-map.md` |
| License: a document of its own, "All Rights Reserved" for now | In |

## 5. Quality round

**One card for each special, read by the server, the slot, the book and F7. In play nothing changes except the interface.**

| Part | Rule | Mark |
| --- | --- | --- |
| Card of a special | Its forms, key, price, kind and stage stand in one place | Decided |
| Extenders | Each card holds one number: the hit the series goes on with. 1 is a full reset, 3 a half one. This round writes today's 1 | Decided |
| Protection | One line for each form: kind, from, to, condition. Weak side: a number does not move the picture | Decided |
| Old fight rules | The rules behind the fifteen old switches of F7 are deleted, with their switches. Looks, effects and sounds keep theirs. Weak side: old and new can no longer be compared in one build | Decided |
| Leftovers of the first design | The saved value Spark and the unused settings of the old ladder (Spark, Control, Mastery, Maximum) are deleted. If innate techniques need them later, they are written again | Decided |
| Interface pieces | Each is described once and put into the look of the book | Decided |
| Price of a move | Beads at the slot (built), and a white piece on the bars (not begun) | Decided |
| F7, tab "Specials" | One row for each special, one cell for each form: try it or switch it off | Decided |
| Builder of the interface | It is the order in the code and in F7, not a screen for the player | Decided |
| Worth of a plain punch | One function with the stage as input; all five stages at 1.0 for now | Proposed |
| Numbers before drawings | A change is a number in the code, not a new drawing. One clip looks right only within some range, and that range is written down | Decided |

## 6. The next pull request

**Seven packages in one pull request. It begins with the tree and stays a draft until the last package.**

| # | Package | Section |
| --- | --- | --- |
| 1 | The tree of growth | 7 |
| 2 | Settings for players | 11 |
| 3 | Skills of cursed energy: picks, jump, healing | 8 |
| 4 | Rules of the fight | 9 |
| 5 | Black Flash and the Zone | 10 |
| 6 | New pieces of the interface | 11 |
| 7 | Effects and sounds | 11 |

That the tree comes first is decided. The order of the other six is proposed.

## 7. Growth: one tree

**One tree whose trunk is today's five steps with today's goals. Each stage adds a pick of an energy skill.**

| Rule | Weak side | Mark |
| --- | --- | --- |
| The trunk is Lag, Echo, Rhythm, Mastery, Black Flash. The three lines of today become one | About 5 to 8 hours to stage 5 (estimate); by minutes of fight alone about 12 | Decided |
| The second way stays 60 minutes of real fight at stages 2, 3 and 4 | Long for who relies on it | Decided |
| The Trials page becomes the page of the tree; no separate page of deeds | | Decided |
| In each branch one basic skill for everybody, then a pick of two; a ranged skill at stage 4; a unique one at the end | | Decided |
| A pick is changed outside a fight, for experience | | Decided |
| The style is chosen at stage 3; a change costs a Cursed Relic | | Decided |
| Stage 4 keeps its goal: a Cursed mob killed without losing health | Luck decides when one comes | Decided |
| Stage 5 stands behind a barrier. 15 to 20 minutes of fight crumble it, a notice comes, and lightning out of the book breaks it | No counter: in a fight the player does not see how far it is | Decided |
| After the barrier the first Black Flash stays a matter of chance, as today | It can take up to 40 tries | Decided |
| The quick start stays: one click in the book makes a Sorcerer. It becomes one setting of the server and covers only that click | | Decided |
| The quick start is on by default | | Proposed |
| Events of Minecraft (a raid won, a trial chamber) may be goals, but only for additional skills that add style; never for the trunk. No trade | | Decided |
| Each such goal has a second way | | Proposed |
| The stage changes what a plain punch is worth, and specials grow with it | Mobs have to keep up | Decided, numbers at the balance stage |

## 8. Skills of cursed energy

**A skill closes a small hole of a style, and it is as simple to use as possible.**

| Rule | Weak side | Mark |
| --- | --- | --- |
| The cursed jump and the cursed dodge are for everybody; dash or sprint is a pick | | Decided |
| Jump, stage 2: only the charged jump up, to 6 blocks | The pushes off the air of today are gone until stage 4 | Decided |
| Jump, stage 3: he flies where he looks, about 9 blocks forward when he looks level | In a fight he looks level, so a plain jump flies past the enemy | Decided |
| Jump, stage 4: two small jumps in the air, about 14 blocks forward with the angle | | Decided |
| A push off the air does not save from a fall, as today | Other games do it the other way | Decided |
| Simple Domain is a pick at stage 3 beside Ricochet, and no longer opens in the Nether | | Decided |
| Other picks: Thorns or Break free, Pierce or Outburst | | Proposed |
| Ranged pick: Rubble or a cursed bullet. Unique pick: Borrowed time or Rebound | | Decided |
| Healing begins with skill key, energy key and special key together, from standing. He takes a stance and a bar charges; not full means no healing | Three keys at once | Decided |
| After the charge only the skill key stays held; he walks slowly in a white aura | | Decided |
| Healing may begin in a fight. A blow ends it, it costs much energy, and the Focus drains | | Decided |
| The slow main form comes first, then a quick one. Healing others comes after the release | | Decided; the order is proposed |
| A skill can have variations. They are switched in the book, outside a fight, for experience | | Decided |
| Books of the closed Epic Fight skills open stronger forms of own skills | | Decided |

## 9. Rules of the fight

**Specials get kinds, and after every extender the series goes on with hit 3.**

| Rule | Weak side | Mark |
| --- | --- | --- |
| Kinds of specials: ends the series, comes only from neutral, or goes on with it. The book and the slot show the kind | | Decided |
| After every extender the series goes on with hit 3, not anew | The Brawler's longest series loses about a fifth of its damage. An extender right after hit 1 skips hit 2 | Decided |
| After an extender the series may still end with a special. The same after the follow-up below, and an extender may be put in there too | | Decided |
| Base gets an extender: Return Blow after hits 1 to 3 | Its strength waits for the balance stage | Decided |
| A group special with Focus against one enemy: a small hit comes by itself, then hits 3 and 4 of the series. The slot says "Alone: one more hit" | About a second passes before the small hit; the enemy is no longer thrown | Decided |
| The strengthened attack out of a run against one enemy is the CE Rush of the first plan | Its shape is not drawn yet | Decided |
| A raised block holds at least 0.4 s; with energy 0.8 s and no dodge out of it | | Decided |
| Only a move prepared 2 s or more can be broken off, by the dodge key | | Decided |
| Final Blow: he breaks it off by the dodge key only, in its first second. No blow of an enemy breaks it off, as today | | Decided |
| A heavy special that comes only from neutral does not hurt an enemy on the floor | | Decided |
| All stagger times are set anew | | Decided |
| An old rule is deleted when the new one comes | | Decided |
| Acrobatics: nothing is added now | | Decided |

## 10. Black Flash and the Zone

**The Black Flash gets phases and a finishing form. In one Zone each move can give it twice.**

| Rule | Weak side | Mark |
| --- | --- | --- |
| Phases: the impact frame; the bolts go and grow; the throw, and only now the rings | | Decided |
| The lightning also goes through the enemy; part of it returns to the striker | | Decided |
| A thin black trail follows the enemy at every Black Flash that throws. Where the move throws nobody there is no trail and no ring, and the lightning goes into the ground | From behind the trail is hardly seen | Decided |
| Finishing Black Flash, only for some specials: a net of bolts grows, a breakthrough, a throw of about 20 blocks, bolts from the trail into the ground | Before the breakthrough the net nearly hides the enemy | Decided |
| Impact frames for one attack of each style: Final Blow, Flying Kick, Dropkick, Headbutt | | Decided |
| Each move gives a Black Flash at most twice in one Zone, then it is crossed out in the list | | Decided |
| Every further Black Flash prolongs the Zone by three quarters of its length. "A repeated move adds half" is dropped | A new move adds a little less than today | Decided |
| A struck player has no energy skills and no Focus for 5 s; every further flash starts the 5 s anew. Mobs keep today's mark | Two moves can keep a player without energy for about half a minute | Decided |
| Zone on the screen: black lightning at the edge | | Built |
| Time of the Zone on the body: four looks to choose | Rings on the arms are harder to count | Built |
| Timed hit: flame goes through the enemy, in place of the glass | Seen from the front it hides the enemy for about a third of a second | Built |
| A finish that opens only in the Zone | | Concept, not planned |

## 11. Interface, effects, sounds, settings

**Everything has to be understood in the game, in one style fitted to the book.**

| Rule | Mark |
| --- | --- |
| The book and the first interface are the reference and stay untouched; everything else is fitted to them, F7 too | Decided |
| New pages of the book: the tree, and the barrier of stage 5 | Decided |
| A change of page is a flash and a slide of 0.3 s | Decided |
| The combat icon has four looks, talismans by default, and each shows four stages of a fight | Decided |
| Two dials for the Focus in F7: divisions, and blows for one division | Decided |
| Signs are read in third person; one sign for each fact; plain, not ornate | Decided |
| An effect takes its numbers from the move: change the move and the effect follows | Decided |
| Every effect has an on and off in F7 | Decided |
| A second set of sounds from the Black Flash on, close to the anime in feeling, made from scratch | Decided |
| More settings for players, through the mod Configured | Decided |
| The options a player used last are kept | Decided |

## 12. World, body, balance

**Named, not designed. The balance stage inherits every number.**

| Stage | Holds |
| --- | --- |
| D | Mobs, the player's growth, the body's growth. Mobs have to keep up with a punch that grows by stage |
| E | The damage of all moves together; stagger times; the Focus, how fast it comes and how it drains; the time to each stage; the price of a change |
| E | Fairness of single moves, for example the Brawler's hit in the air, which breaks a block and comes out fast |

## 13. Release

**In: four styles, energy and its skills, Black Flash and Zone, the tree, Cursed mobs, the body's growth, one balanced profile.**

| Item | State | Mark |
| --- | --- | --- |
| The scope above | Put to the author, not objected | Proposed |
| License | The real one is made for the release; until then "All Rights Reserved". The lean, not final: animations, assets and sounds may be reused with a reference, the code may be forked | Decided |
| Check for copied Epic Fight code | Not done. `docs/plan/steps.md`, step 8.3, says that copying it makes the mod GPL-3.0 | Open |
| Server and other addons | A server starts in every check; other addons are untried | Open |
| Changelog, credits, screenshots, the page | Not started | Decided |

After the release: styles with weapons, innate techniques, the nature of cursed energy, fight music, a preset made for a modpack, Hardcore and other profiles, Heavenly Restriction, cursed spirits, healing others, more acrobatics.

## 14. Where docs/plan says something else

**Seven differences up to `57f99f3`. They are settled by the rows 433 to 438 of the decisions and by the new README.**

| # | The branch said | What holds |
| --- | --- | --- |
| 1 | `README.md` has the roadmap, "Planned for v0.1", the project layout and a license section. The check "layout" asks for the layout there | README is only the description of the project, and has no layout. The layout is in `docs/agents/code-map.md`, and the check looks there |
| 2 | `docs/plan/roadmap.md`: after #115 comes M8, the release | Quality round, then the pull request that begins with the tree, then world, body and balance, then the release |
| 3 | `docs/plan/open-questions.md`: is CE Rush still wanted? | Yes, as the strengthened attack out of a run against one enemy (section 9) |
| 4 | Row 95 and the roadmap: Control, Mastery and Maximum stay in the code for later | Their unused settings and the Spark value are deleted in the quality round |
| 5 | Row 408: after an extender the series begins again with its first hit | It goes on with hit 3, from package 4 on |
| 6 | Row 403: two pushes off the air in one jump, from the start | Stage 2 only up, stage 3 the angle, stage 4 two small jumps, from package 3 on |
| 7 | The roadmap and `steps.md` name Game Design v2 and the milestones M0 to M8 | Game Design, version 3, and the stages A to F |

Rows 5 and 6 are right about the game of today; the new decision stands beside them.

## 15. Open questions

**Four wait for the author. None of them stops #115.**

| # | Question | Default |
| --- | --- | --- |
| 1 | How does the Focus drain after a fight: slow and then quicker, slow and then all at once, or even? | Slow and then quicker (proposed). Weak side: the 20 seconds of hold shrink to about 5 |
| 2 | Where are effects missing most? About ten places have none | None yet: best chosen with pictures |
| 3 | What of the first design may be dropped: a Black Flash with a weapon, the stat circle, a profile for fights between players, the library Lodestone, the author's learning notes? | None of it is built and none is planned |
| 4 | Should a player be protected against one stun after another from several strong enemies? (row 426) | No, as today |

More questions that only play can answer stand in `docs/plan/open-questions.md`.

## 16. Sources

**The author's decisions of December 20 to 28, 2026, and the documents and code of the branch.**

- `docs/plan/` at `57f99f3`: `roadmap.md`, `open-questions.md` and the rows 401 to 427 of the decisions.
- The code at `ee40dd22`, compared with the first design step by step. Of its 43 steps 18 are built as planned, 16 differently, 8 not, and one is half built.

Not done:

- Nothing was built or played for this page.
- The later commits of the branch were not read line by line.
