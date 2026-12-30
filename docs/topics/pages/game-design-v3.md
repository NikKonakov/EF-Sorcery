# Game Design, version 3

As of: December 29, 2026. PR #115 is merged into `main` (`cce6eb79`), and decisions [452 to 463](../../plan/decisions/401-500.md) are incorporated.

1. [Start here](#1-start-here): the game in one sentence
2. [How to read the marks](#2-how-to-read-the-marks): built, next, later
3. [Words](#3-words): one name for each thing
4. [Idea and why](#4-idea-and-why): the principles behind every choice
5. [Paths](#5-paths): Human, Sorcerer, Heavenly Restriction
6. [Keys](#6-keys): what each key does
7. [Cursed energy and Focus](#7-cursed-energy-and-focus): the two bars
8. [Strengthened attack and the steps](#8-strengthened-attack-and-the-steps): what each step gives
9. [The four styles](#9-the-four-styles): who is good at what
10. [Base](#10-base): all moves
11. [Brawler](#11-brawler): all moves
12. [Powerhouse](#12-powerhouse): all moves
13. [Trickster](#13-trickster): all moves
14. [Defence](#14-defence): block, parry, dash, dodge
15. [Rules of a blow](#15-rules-of-a-blow): pause, stun, kinds, extenders
16. [Black Flash](#16-black-flash): gauge, blow, looks
17. [The Zone](#17-the-zone): what it gives, how it ends
18. [Skills of cursed energy](#18-skills-of-cursed-energy): built and planned
19. [Growth](#19-growth): the ladder and the tree
20. [World](#20-world): Cursed mobs and the relic
21. [The Sorcery book](#21-the-sorcery-book): its pages
22. [Interface](#22-interface): what stands on the screen
23. [Settings, commands, test tools](#23-settings-commands-test-tools): config and F7
24. [Look and sound](#24-look-and-sound): effects, sounds, clips
25. [Concepts and later](#25-concepts-and-later): what waits
26. [Sources](#26-sources): what was read, what was not

Related: [the plan](plan.md)

## 1. Start here

**A Sorcerer fights with bare hands in one of four styles. Fighting well fills the Focus, one key puts it into a blow or a special, and at the top of the ladder a full gauge turns a special into a Black Flash that opens the Zone.**

- **What is built:** every row with the mark "Built".
- **What is decided and not built:** the mark "Next". The order of that work is in [the plan](plan.md).
- **Weak:** nearly all numbers are first guesses until the balance stage, and nobody has measured them in play.

Next steps:

- [ ] Author: look at sections 3 and 9 to 13. Are the names and moves as you know them?
- [ ] Agents: when a "Next" row is built, set its mark to "Built" in the same commit

## 2. How to read the marks

**Eight marks. A decision is the author's; a proposal is not.**

| Mark | Means |
| --- | --- |
| Built | In `main` (including merged pull request #115, `cce6eb79`) |
| Quality | Decided for the quality round after #115; changes nothing in play |
| Next | Decided by the author on December 26 to 29, 2026, for the upcoming pull requests ([decisions 433 to 463](../../plan/decisions/401-500.md)) |
| Decided | A principle or rule of the author that holds for all work |
| Proposed | Suggested to the author, who did not object. Not his decision |
| Concept | Kept as an idea; not in the build plan |
| Later | After the release |
| Open | Waits for the author's answer |

In all tables "he" is the player.

## 3. Words

**Use these words in the game, in code and in documents.**

| Word | Meaning | From |
| --- | --- | --- |
| Ordinary attack | A hit of the series, out of a run or in the air, without Focus | Decided |
| Strengthened attack | The same hit with Focus: it lands a second time a moment later | Decided |
| Ordinary special | A special move without Focus | Decided |
| Strengthened special | A special move with Focus; most become another move | Decided |
| Second impact | The energy that lands about a second after a strengthened blow, and stuns | Code |
| Zone attack | The sweep out of a raised block, on the special key. A combo breaker and a tool against timing. Nothing else has this name | Decided |
| The Zone | The state after a Black Flash | Decided |
| Zone special | The style's special out of a run while he is in the Zone. F7, the book and the code use the same name | Built |
| Punish | The attack key out of a raised block | Code, book |
| Focus | The small bar; earned by fighting, spent by the energy key | Decided |
| Cursed energy | The large pool; spent by the skill key | |
| Step | Lag, Echo, Rhythm, Mastery, Black Flash: how well the style is known | Code |
| Stage | The same five as stages of cursed energy on the tree | Next |
| Timed hit | A tap of the energy key just as the fist lands | Code |
| Extender, ender, neutral only | Kinds of specials: goes on with the series, ends it, or comes only when no series runs | Decided |

Old words that are gone: Buffer (now Focus), Flow meter (now the gauge), Spark, Control, Maximum, Overcharge, CE Rush as a step.

## 4. Idea and why

**Hand-to-hand sorcery inside Epic Fight's own fight: stronger by fighting well, not by grinding.**

| Principle | Why | From |
| --- | --- | --- |
| Energy comes only from fighting | Where every ability costs mana, players step aside to recharge, and the pace dies | First design; code |
| Fists first | The Sorcerer's identity is the bare hand; armor above leather weakens his energy | First design; code |
| No main move is locked behind progress | Locking is either pointless or a grind | Decided |
| Progress must be felt, not only counted | Neighbouring steps differ in what the player does | Decided |
| No heavy grind | Advanced things after an hour and a half, two at most | Decided |
| A skill is as simple to use as possible | No move that needs an explanation | Decided |
| One move, one job | A move made for one purpose must not do several | Decided |
| A skill of cursed energy closes a small hole of a style | It is no global answer | Decided |
| Everything is in the game and in the interface | If the interface fails, the mod fails; no wiki | Decided |
| Style is not technique | Divergent Fist is a fighting style; innate techniques come later | Decided |
| Characters are professionals | Brawler sharp and athletic, Powerhouse full of resolve, Trickster clumsy on purpose | Decided |

## 5. Paths

**Everybody is a Human until he chooses; a Sorcerer trades armor and some of Epic Fight's skills for cursed energy.**

| Part | How it is | Mark |
| --- | --- | --- |
| Human | Plain Epic Fight | Built |
| Sorcerer | Strong fists (a punch is worth 3.75 against 1), cursed energy, a style | Built |
| Heavenly Restriction | Shown on the choice page, locked | Built; the path itself: Later |
| Choosing | Once, on the Path page of the book. Nothing happens on first join | Built |
| Awakening | Eat a Cursed Relic, then kill a hostile mob up close at half health or less | Built |
| Price: armor | Up to leather (7 armor points) the energy is whole; it falls in a straight line to 30% at 20 points | Built |
| Price: slots | Guard and dodge slots are locked to the mod's own skills; a weapon's own skill is closed; four Epic Fight stamina skills are forbidden | Built |
| Price: more closed skills | Meteor Slam, Revelation, Demolition Leap, Phantom Ascent and Hyper Vitality are closed; the button in the book is off and the book is not used up | Built. Next: such a book opens a stronger form of an own skill |
| The hand | Entering battle mode puts the hand on an empty slot; before the step Rhythm a held weapon is always left | Built |
| Quick start | One click in the book makes a Sorcerer at once. It becomes one setting in the config, a server's rule; it covers only the click, not the stages after it. On by default is Proposed | Built; the setting: Next |
| Death | Focus, gauge and Zone are lost; all progress stays | Built |

## 6. Keys

**Two keys of the mod do the fighting; the rest is Epic Fight's.**

| Key (default) | Does | Mark |
| --- | --- | --- |
| Epic Fight's attack key | Hits of the series; out of a block the Punish | Built |
| Epic Fight's weapon-skill key ("special key") | The special that fits the moment; out of a block the zone attack | Built |
| Epic Fight's guard key | Block; raised in time, a parry | Built |
| Epic Fight's dodge key | Dash forward, dodges aside and back; in a stun "Break free" | Built |
| Mouse button 4, "energy key" | Tap: the next blow carries energy. Hold: every blow does, as long as the Focus lasts | Built |
| Mouse button 5, "skill key" | Held: the move that begins uses a skill of cursed energy | Built |
| H | The Sorcery book | Built |
| 0 | The empty slot beside the hotbar | Built |
| F7 | Change the interface; in the development run also the test menu | Built |
| Jump, held with the skill key | Cursed jump | Built |
| Skill key + energy key + special key, from standing | Healing | Next |

Directions change a special: none, left or right, back, sneak (section 10 to 13).

## 7. Cursed energy and Focus

**Focus is earned and spent inside the fight; cursed energy is the slow pool behind it.**

| Thing | How it is today | Mark |
| --- | --- | --- |
| Focus, earned | A blow that lands 6% of the bar, a parry 15%, a dodged blow 12%, the first blocked blow 4% | Built |
| Focus, mixed play | Attack and defence in turn within 6 s count double; defence alone a quarter; a weapon half | Built |
| Focus, at the start | Entering battle mode gives a quarter once per fight, after a stance of 1.5 s in which he is slowed | Built |
| Focus, held | Stays 20 s after the last gain, then 2% a second | Built; the shape of the loss is Open |
| Focus, spent | The energy key. A full bar pays for 1, 2, 3 or 4 strengthened attacks by step | Built |
| Focus, spent on a special | A strengthened special asks for the Focus of one strengthened attack and then takes all the Focus he holds. The Trickster's leaps have prices of their own | Built |
| Focus, shown | A ring round the eye of the energy display, with divisions drawn by code | Built |
| Focus, how fast | About 17 plain punches fill it; about 9 when he attacks and defends in turn (worked out from the numbers, not measured) | Built |
| Cursed energy, earned | Half a point per point of damage dealt, a quarter per point taken; only in real fights | Built |
| Cursed energy, refill | Out of a fight fast up to 30, then slowly up to 100; nothing while he fights | Built |
| Cursed energy, spent | The skill key (section 18) | Built |
| Real fight | A hostile mob that fights him. Never players, dummies, spawner mobs, creative or peaceful. Test mode lifts this | Built |
| Focus, dials | Two dials in F7: how many divisions, and how many blows fill one | Next |
| Price of a move | Shown as beads at the slot and as a white piece on the two bars. Weak side: two places at once add motion in a fight | Beads built, bars next |
| Specials that spend Focus | A strengthened one twice as much | Balance stage |

## 8. Strengthened attack and the steps

**A blow with Focus lands twice; each step lets a full Focus pay for one more such blow.**

| Step | Opens by (second way: 60 minutes of real fight) | Gives | Mark |
| --- | --- | --- | --- |
| Lag | Becoming a Sorcerer | 1 strengthened attack per full Focus; the Base style whole | Built |
| Echo | 10 kills by the second impact | 2 | Built |
| Rhythm | 3 kills with each of Base's five specials | 3; the choice of a style; a special out of a dodge; a weapon stays in the hand | Built |
| Mastery | A Cursed mob killed with fists without losing health | 4; strengthened specials; the timed hit | Built |
| Black Flash | The first Black Flash, which comes by a rising chance at Mastery | The gauge, the Black Flash, the Zone, the Zone special | Built |

| Rule | Today | Mark |
| --- | --- | --- |
| Second impact | 1.0 s after the punch, stuns 0.8 s | Built |
| Second impact, damage | The second impacts of one full Focus deal 6, 9, 10 and 12 points of damage at Lag, Echo, Rhythm and Mastery, shared between its 1, 2, 3 and 4 blows. So a higher step gives more blows and more damage in all, but less per blow | Built |
| Timed hit | Energy key within 0.15 s of the fist landing: the energy lands at once, damage times 1.5, no stun | Built |
| Timed hit, look | Blue fire goes through the enemy and out behind him; the glass that cracks is the second choice (F7) | Built |
| A weapon with energy | A small bonus and extra wear; no technique | Built |
| A plain punch | The stage changes what it is worth, and specials grow with it. Five numbers, all 1.0 at first; tuned at the balance stage | Next |

## 9. The four styles

**One progress for all four; everybody starts as Base and chooses at Rhythm. A later change costs one Cursed Relic.**

| Style | Inspired by | Identity | Good | Weak | Beats |
| --- | --- | --- | --- | --- | --- |
| Base | Divergent Fist | Even; guards, then answers | Even against all | Best at nothing | |
| Brawler | Itadori | The most aggressive; duels; athletic, sharp | In a duel | In a crowd; defence so-so | Trickster |
| Powerhouse | Todo | The strongest, best at holding ground, best protected, slowest | In a crowd | In a chase | Brawler |
| Trickster | Mahito | The most nimble; lives by dodging; weak protection | At dodging | Protection | Powerhouse |

- Each style has its own stance, walk, run, idle scenes, sounds, series, specials, block and dodges. Built.
- 31 specials are in play: 34 in the code, three of them put aside. Leap Up and Leap Down are counted. The four Zone specials come on top.
- Every set has a hit out of a run, a combo extender and an ender. Base's is its Return Blow.
- Styles with weapons: written, switched off. Later.

How to read the tables of sections 10 to 13:

| Column | Means |
| --- | --- |
| When | What he does when he presses the special key. Sneak gives the stance from standing and in a series, to all but the Trickster. The side keys count only while a series runs or after a dodge |
| Kind | Goes on with the series, ends it, neutral only, or waits for a blow. The kinds are Next. Where the game of today differs, the cell says "Today". Today only Final Blow is neutral only by rule |
| "Rests" in a row | After use this special cannot be used again for a while |
| With Focus | The strengthened special (from Mastery). "Second impact" = no new move, only the late energy |
| Black Flash | Whether this special can deliver one at a full gauge |

## 10. Base

**Guards, then answers. Low cost, long stuns, no strong side.**

| Ordinary attack | When | What it does |
| --- | --- | --- |
| Four blows | In a row | The third hits up to three; the last pushes back |
| Straight | Out of a run | Stuns; the series can follow |
| Punch down | In the air | Harder than on the ground |

| Special | When | Kind | What it does | With Focus | Black Flash |
| --- | --- | --- | --- | --- | --- |
| Two-Hand Push | Standing | Neutral only | Pushes away everyone in front | Parting Push: the one he looks at stays, the others fly | No |
| Flying Kick | Running | Neutral only | Throws the enemy; a miss rolls on | Breaching Kick: it goes through a block, and the second impact lands late | Yes |
| Axe Kick | In the air | Neutral only | Hurts all close by; breaks a block | Double Axe Kick: the heel falls twice | No |
| Return Blow | After a hit | Goes on after hits 1 to 3, ends after hit 4. It is Base's extender | Stops a blow from the front, then three blows. Rests | Echoing Blow: each blow lands again, and the last one goes through a block | Yes |
| Back Kick | After a hit, with left or right | Ends | A safe roll for stamina, then throws the enemy | Vault Kick: he pushes off and lands far away | No |
| Answer Stance | Sneak | Waits | Waits for a blow from the front; answers with Return Blow's blows. Shares Return Blow's rest | Echoing Stance | With Return Blow |
| Zone Breach (Zone special) | Running, in the Zone | Neutral only | A run behind the guard, a straight blow | | Yes, without Focus |

Put aside: Guard Crash.

## 11. Brawler

**Fast and relentless; made for the duel.**

| Ordinary attack | When | What it does |
| --- | --- | --- |
| Four punches | In a row | Each a step closer; the last bends the enemy over |
| Long straight | Out of a run | Stuns; the series can follow |
| Punch down | In the air | Harder than on the ground |

| Special | When | Kind | What it does | With Focus | Black Flash |
| --- | --- | --- | --- | --- | --- |
| Final Blow | Standing | Neutral only | Two seconds of wind-up that no hit stops; goes through a block. Today his own block breaks it off; Next: only the dodge key, and only in its first second | Piercing Blow: bursts out of the enemy's back, hits those behind | Yes |
| Slide | Running | Neutral only | Both feet throw the enemy | Vanishing Sprint: he is gone, then behind them; throws up, Air Kick follows | No |
| Air Kick | In the air | Neutral only | Throws far | Chasing Kick: he lands and lunges after them, up a step of 2 blocks too | No |
| Rising Knee | After a hit; after a blocked hit | Goes on | Opens a guard; the series goes on. Rests | Knee and Fists: three blows follow | No |
| Liver Blow | After a hit, with left or right | Goes on; ends after hit 4 | Round the enemy, a hook; the series goes on. Rests | Double Liver Blow: a second hook from behind | Yes, each hook |
| Rising Uppercut | After the last hit | Ends | Throws the enemy up; breaks a block | Sky Uppercut: Air Kick at the top | No |
| Counter Barrage | Sneak | Waits | Waits for a blow from the front; punches for all in front. Rests | Vanishing Counter: answers a shot too, from behind the shooter | Yes |
| Zone Glide (Zone special) | Running, in the Zone | Neutral only | A stance, a glide over up to 15 blocks, a low punch | | Yes, without Focus |

Put aside: Cartwheel Kick.

## 12. Powerhouse

**The strongest. Slow and wide; holds a crowd.**

| Ordinary attack | When | What it does |
| --- | --- | --- |
| Four blows | In a row | Each can hit two; the last throws back and hurts all close by |
| Shoulder ram | Out of a run | Stuns; late it hits weakly; a miss is a roll |
| Fists down | In the air | Up to two, and hard |

| Special | When | Kind | What it does | With Focus | Black Flash |
| --- | --- | --- | --- | --- | --- |
| Ground Blow | Standing | Neutral only | Floors the front, hurts all around | Ground Wave: a wave runs out and pushes all | No |
| Dropkick | Running | Neutral only | Throws far; breaks a block | Cannonball Kick: the enemy flies into others. Alone: second impact | Yes |
| Lariat | In the air | Neutral only | Fells all in front | Onto the Head: onto a head, then the elbow straight down | No |
| Elbow Drop | After a long fall | Neutral only | The higher, the harder | Earthquake Drop: one stays down, the others fly up | No |
| Shoulder Shove | After a hit | Ends | Throws, they keep standing; at a wall a long stun | Battering Shove: the enemy flies into others | Yes |
| Side Sweep | After a hit, with left or right | Goes on; ends out of a dodge | Throws all to that side; in a series the target stays. Rests | Raking Sweep: rakes them into one heap | No |
| Hammer | After the last hit | Ends | Into the floor; goes through a block | Crater Hammer: stone shoots up out of the crater | Yes |
| Brace and Answer | Sneak | Waits | A blow hurts but cannot move him; he answers twice as hard. Rests | Cracking Answer: answers a shot with a crack in the ground | Yes |
| Zone Roller (Zone special) | Running, in the Zone | Neutral only | Shoulder first through all ahead | | Yes, without Focus |

## 13. Trickster

**The most mobile. Leaps from enemy to enemy; dodges twice.**

| Ordinary attack | When | What it does |
| --- | --- | --- |
| Fists, heels | In a row | Each opens a leap |
| Knee | Out of a run | Kick Storm can follow |
| Kick down | In the air | Kick Storm can follow |

| Special | When | Kind | What it does | With Focus | Black Flash |
| --- | --- | --- | --- | --- | --- |
| Spinning Top | Standing | Neutral only | Throws one, hurts all close by; breaks a block | Travelling Top: he steers it through all in front and drags them along | No |
| Long Leap | Running | Neutral only | The enemy stays near | Leap Overhead: over whoever is in front | No |
| Ground Stomp | In the air | Neutral only | Throws one, hurts all close by; breaks a block | Far Stomp: a far leap to where he looks | No |
| Leap Forward | After a hit | Goes on | Reaches an enemy thrown off. Rests | Leap After Leap: several by themselves; Leap Up and Leap Down follow | No |
| Kick from Behind | After a hit or a hit that a guard stopped, with left or right | Ends; with Focus goes on | Round the enemy; breaks a block. Rests | Turning Kick: the enemy stays, back turned | Yes |
| Push Off | After a hit, with back | Ends | He lands far away | Long Rush: right back at them, for two thirds of the Focus | Yes, the Long Rush |
| Kick Storm | After the knee or the kick down | Today: the series goes on after a hit. Next: ends; with Focus against one enemy the series goes on with hit 3 | A storm of kicks; a miss leaves him open. Rests | Storm for All: the heel fells all in front. Alone: second impact | No |
| Headbutt | After the last hit | Ends | Throws far; breaks a block | Floor Headbutt: down, then up in front of him | Yes |
| Zone Shadow (Zone special) | Running, in the Zone | Neutral only | 2.5 s in a stance, then unseen and up in front of the enemy with a blow from below | | Yes, without Focus |

Put aside: Low Sweep. He has no stance that waits and no Rubble.

## 14. Defence

**Every style blocks, parries, dashes and dodges in its own way; a good defence opens an answer.**

| Part | How it is | Mark |
| --- | --- | --- |
| Block | Held; stops blows and shots, costs stamina | Built |
| Parry | Guard raised in the first 0.4 s before a blow (0.2 s for a shot) | Built |
| After a block | Attack key: Punish. Special key: zone attack | Built |
| After a parry | Click: the series at once. Special key: the style's counter | Built |
| Dash | Forward: to the enemy. Slanting: past him, facing him. Otherwise a dodge | Built |
| After a dodged blow | The next punch is a counter | Built |
| Perfect dodge | At the last moment: the stamina comes back | Built |
| Shots | Stopped by the guard, waved aside by a parry | Built |
| Block with energy | Skill key held: cursed energy pays, not stamina. Every Sorcerer | Built |
| Shortest block | A raised block holds at least 0.4 s; with energy 0.8 s, and no dodge out of it | Next |

| Style | Block | Dash and dodge |
| --- | --- | --- |
| Base | Costs little, stuns long | The guard stays up |
| Brawler | Full speed, but costly | Fast; two dodges aside |
| Powerhouse | He stands, it shoves | No blow stops it |
| Trickster | Costly, takes him back | Twice, then behind them |

## 15. Rules of a blow

**Every blow can be read, answered and, if it is big, punished.**

| Rule | How it is | Mark |
| --- | --- | --- |
| Pause | After every ordinary hit the struck pose is held 0.5 s: time to choose the next hit, a special, a dodge or a block | Built |
| Endlag | A missed special leaves him open, up to about 2 s | Built |
| Stun | An enemy is held while an expected attack runs; a stun always ends | Built |
| Freeze | The picture of both fighters stands for a moment, longer for heavier blows | Built |
| Freeze, other weapons | Epic Fight's own weapons leave this freeze | Next |
| Body and head follow the blow; the figure keeps its balance | A rule for every clip | Decided |
| Rests | Nine specials rest after use: Return Blow, Rising Knee, Liver Blow, Counter Barrage, Side Sweep, Brace and Answer, Leap Forward, Kick from Behind, Kick Storm. Answer Stance shares Return Blow's rest | Built |
| Kinds of specials | Goes on, ends, neutral only: shown in the book and at the slot. A neutral special does not come out while the enemy still reels from the last blow | Next |
| Cancel | Only a move prepared 2 s or more can be cancelled, by the dodge key | Next |
| Stagger times | All rebalanced | Next |
| Partial reset | After every extender the series goes on with hit 3. One number for each extender says with which hit: 1 is a full reset, 3 a half one. Weak side: an extender right after hit 1 skips hit 2, so it pays most after hit 3 | Built |
| After an extender | The series may still end with a special; the same after the Focus follow-up; after the follow-up's hit 3 an extender may still be put in | Next |
| When a move protects him | A special's wind-up is open. From the start of its move to the blow he can be hurt but not knocked out of it. After a hit the same until he is free; a miss gives nothing. Final Blow cannot be knocked out from the press on. Some moves have lines of their own | Built |
| The same as data | One line per form: kind, from, to, condition. No change in play. Weak side: a number does not move the picture | Quality |
| Focus against one enemy | A group special that finds one enemy gives a small hit by itself, then hits 3 and 4 of the series; at the slot the line "Alone: one more hit". Weak side: about a second passes before the small hit, and the enemy is no longer thrown | Next |
| Strengthened attack out of a run | Its form against one enemy, the "CE Rush" of the first plan. The shape is not drawn yet | Next |
| Old logic | Removed when a new rule comes, not kept beside it | Decided |
| Lying enemies | A heavy special that comes only from neutral does not hurt an enemy on the floor | Next |
| Numbers in place of new clips | A number of blocks is changed in place of a new animation. Weak side: one clip looks right only within some range | Decided |
| Grabs | None | Decided |

## 16. Black Flash

**At a full gauge certain specials land as a Black Flash: more damage, a held picture, a thrown enemy, and the Zone.**

| Part | How it is today | Mark |
| --- | --- | --- |
| The first one | At Mastery, by chance: 1%, plus 1% for each try that failed; a try is a timed hit or a delivering special on a real enemy, at most one per 30 s of fight; the 40th is certain | Built |
| The gauge | 12 pieces: ordinary hit 1, special 2, a special out of the series one piece more, parry or dodged blow 2, timed hit 3, answer to a shot 4. A blow repeated among the last six gives a third | Built |
| Losing it | A blow taken costs by its share of health; after 3 s without action it drains in 20 s | Built |
| Full | Locked for 8 s, safe from blows too; half is left if it goes unused. The special's slot breaks open, its ink shows the time left and stamps show the keys that deliver | Built |
| Delivering | 16 specials (the tables above), with the energy key and enough Focus; the Focus stays. The stances need no Focus. Also the last hit of a series with a timed tap | Built |
| The blow | Five plain punches of damage more (times 1.5 for an ender); the picture stands 1.4 s; the enemy flies, stays or the ground cracks, by the kind of move | Built |
| The mark | About 10 s the struck one is a third slower and hits a third softer | Built |
| Phases | 0 the hard pictures; 1 struck, the bolts go through; 2 the rings, then the throw. That the bolts grow belongs to the finishing one | Built |
| Lightning at the hit | Goes through the enemy too; part of it returns to the striker | Built |
| Trail | Thin and black, behind the enemy at every Black Flash that throws. Where the move throws nobody: no trail, no rings, the lightning goes into the ground. Weak side: from behind the trail is hardly seen | Built |
| Ordinary Black Flash | Black lightning out of the enemy's back, white arcs back to the striker | Built |
| Throw | How far the enemy flies follows the setting | Next |
| Impact frames | For one attack per style: Final Blow, Flying Kick, Dropkick, Headbutt. 0.07 s, round the blow only, in the tones of the style and never red | Built |
| Finishing Black Flash | A net of bolts grows without pulsing, a breakthrough, a throw of about 20 blocks, and from the trail bolts down into the ground. Only some specials. Weak side: before the breakthrough the net nearly hides the enemy | Next |
| On a player | 5 s without energy skills and Focus, in place of the mark; mobs keep the mark. Every further Black Flash starts the 5 s anew. Weak side: a striker with two moves can keep him without energy for about half a minute | Next |
| Each move at most twice per Zone | Then crossed out in the list | Next |
| With a weapon | Nothing fills the gauge | Built; the first plan's weapon Black Flash: Open |

## 17. The Zone

**For a few seconds after a Black Flash he hits harder, strengthened attacks are free, and the next Black Flash is close.**

| Part | How it is today | Mark |
| --- | --- | --- |
| Length | 7 s after a special out of a series, 10 s out of a defence, 14 s after the style's big special | Built |
| In it | Bare-hand blows times 1.2; a strengthened ordinary attack costs no Focus | Built |
| Next Black Flash | Ready 2.5 s after the last. It adds a whole Zone if its move is new in this Zone, half if repeated. Four per Zone at most, the one that opened it counted | Built. Next: every further flash prolongs the Zone by three quarters, and "half if repeated" is dropped |
| Zone special | Without the energy key the special out of a run becomes the style's own: Breach, Glide, Roller, Shadow. It closes the distance | Built |
| Losing it | A blow taken costs 1 s; it ends on time, on death, on leaving battle mode | Built |
| After it | The gauge takes nothing for as long as the Zone has lasted | Built |
| Seen by others | Bolts stand out of his back, one per second left | Built |
| Seen by him | One black lightning round the screen, thick for half a second when the gauge gets full; the gauge is ink at the special's slot | Built |
| Time on the body | Four looks to choose: spikes (default), a ring of balls, tails that crumble, rings on the arms. The bolts of before can be chosen too | Built |
| Music | A piece of its own in the Zone; a resource pack can replace it | Built. Fight music: Later |
| Zone ender | *Zone Finale: Total Collapse* — burns remaining Zone seconds and back-spikes into one 20-block finishing Black Flash, alongside 7 other Zone variations & exclusives ([moveset.md](moveset.md), row 461) | Next |
| The fourth form, a special in the Zone with Focus | Today the same as with Focus outside | Built. No new moves planned |

## 18. Skills of cursed energy

**The skill key spends the large pool on the move that begins. Today every Sorcerer has every skill that is on; next they hang on the tree.**

| Skill | With | What it does | Today | On the tree (Next) |
| --- | --- | --- | --- | --- |
| Block with energy | Block | Cursed energy pays the stamina of a block | On | Stage 1, everybody |
| Thorns | Block | A blocked blow gives part of itself back | On | Stage 1, pick |
| Break free | Dodge key in a stun | Out of a stun or off the floor; then it rests | On | Stage 1, pick |
| Cursed jump | Jump, held | A charged high jump; pushes off the air; a jump at an enemy above | On | Stage 2, everybody |
| Cursed dodge | Dodge | Dodges aside go farther and are over sooner | On | Stage 2, everybody |
| Cursed dash | Dash | The dash forward goes farther | On | Stage 2, pick |
| Cursed sprint | Sprint | A faster run for a stretch | On | Stage 2, the other pick |
| Pierce | Hit | An ordinary hit scratches the enemies beside its target | On | Stage 3, pick |
| Outburst | Zone attack | The sweep out of the block reaches further and fells everyone | On | Stage 3, pick |
| Ricochet | Parry | A parried arrow flies into the nearest enemy | On | Stage 3, pick |
| Rubble | Special | Tears a stone out of the ground and throws it. Not for the Trickster | On | Stage 4, pick |
| Rubble, big chunk | | A stronger form | Test switch | A leaf, by 10 hits |
| Borrowed time | A deadly blow | Time to earn the life back | Off | Stage 5, pick |
| Rebound | A throw at a wall | The wall throws the enemy back | Off | Stage 5, pick |
| Redirect | Parry | A parried blow goes on to a second enemy, and the two fight each other for a moment | Off | Concept |

Not built:

| Skill | What it is | Mark |
| --- | --- | --- |
| Healing (reverse technique) | Skill key, energy key and special key together from standing; a stance and a bar that charges; then he heals while walking slowly in a white aura, only the skill key held; it may begin in a fight; the Focus drains; a blow ends it; dear in energy. Only himself; healing others is Later. Forms: a main slow one, which comes first, a quick one, one for somebody near | Next |
| Cursed bullet | A shot that interrupts; a dearer one with a chain that holds. The pick beside Rubble | Next |
| Simple Domain | A pick at stage 3 beside Ricochet; no longer opened in the Nether | Next |
| Improvements of the cursed jump | Stage 2: only the charged jump up, to 6 blocks. Stage 3: the angle by where he looks, about 9 blocks forward. Stage 4: two small jumps in the air, with the angle about 14 blocks. They do not save him from a fall. Weak side: in a fight he looks level, so a plain jump flies past the enemy | Next |
| Reading traces, Flow control, Falling Blossom, binding vow | Taken for the next stage earlier; places on the tree are not decided | Proposed |
| Variations of a skill | A basic form and one chosen variation; switched in the book for experience | Next |
| Forms through Epic Fight's books | A book of a closed skill opens a stronger form of an own one, for example Demolition Leap a higher cursed jump. Which form is Proposed | Next |
| Changing a pick | Outside a fight, for experience | Next |
| The nature of cursed energy | A small trait of each sorcerer's own energy | Later |

## 19. Growth

**Today one ladder opens everything; next it becomes the trunk of one tree.**

| Part | Today | Next |
| --- | --- | --- |
| Lines of growth | Three pages (style steps, energy stages, trials), but only the style steps open anything | Five-stage Trunk + 3-branch **Point Well** (`1 -> 3 -> 5 -> 8 -> 10` points across 24 nodes) with out-of-combat XP reshuffle (1st free) and **6 Exploration-Only Ancient Vows** ([progression.md](progression.md), rows 456 & 459) |
| Trunk | Lag, Echo, Rhythm, Mastery, Black Flash | Same five stages; `1. Lag` starts with 3 `Base` specials (`Flying Kick`, `Axe Kick`, `Return Blow`) + free `Cursed Jump` & `CE Guard`, unlocking the remaining 3 `Base` specials at `2. Echo` |
| Reward he sees | One more strengthened attack per full Focus at each of the first four | **Focus Magazine (`2 -> 4 -> 6` cells)** where 1 cell always gives `1x + 1x = 2x` (`2.75x` Timed Hit), plus fixed cell prices (`1..4`) for Focus specials, hybrid `CeCost(points, share)` and `15 -> 20` stamina with cheaper dodges ([balance.md](balance.md), rows 452 to 455) |
| Energy skills | No conditions | A basic skill and a pick of two per branch; a ranged skill at stage 4; a unique one at the end |
| Style | Chosen at Rhythm; a change costs a relic | Stays |
| Stage 4 | A Cursed mob without losing health | Stays |
| Second way | 60 minutes of real fight at stages 2, 3 and 4 | Stays 60 |
| Stage 5 | Comes by itself, nothing shows how far | A barrier that crumbles over 15 to 20 minutes of fight, a notice, a breakthrough in the book. Weak side: no counter, so in a fight he does not see how far it is |
| Trials page | A tree that stores nothing | Becomes the tree's page, no separate page of deeds |
| World deeds | None | Only for side forms, each with a second way: Proposed |
| Minecraft's events (a raid won, a trial chamber) | None | May be goals for additional skills that add style, never for the trunk; no trade |
| Damage | The plain punch is the same at every step. The second impacts of one full Focus grow: 6, 9, 10 and 12 points at Lag, Echo, Rhythm and Mastery (section 8) | The stage changes a plain punch's worth |
| Time | About 5 to 8 hours of play to stage 5 (estimate); by minutes of fight alone about 12 hours (estimate) | The aim is an hour and a half, two at most, for advanced things. The trunk is above it, and was taken knowing that |
| First Black Flash | By a rising chance at Mastery | After the barrier it stays chance |

## 20. World

**Rare cursed versions of hostile mobs carry the relic that makes a Sorcerer.**

| Part | How it is | Mark |
| --- | --- | --- |
| Cursed mobs | Zombie, husk, skeleton, spider: twice the health, one and a half times the damage, a little faster, a red aura and shining eyes | Built |
| Where | About 1 in 200 natural spawns; 1 in 5 at spawners, in mineshafts and ancient cities | Built |
| Drop | Always exactly one Cursed Relic | Built |
| The relic | A Human eats it as the first step of the awakening. A Sorcerer pays one for a change of style | Built |
| Last words | A dying Cursed mob sometimes says a line | Built |
| Mobs, the player's growth, the body's growth | Not designed yet | The stage after the next |
| Cursed spirits, own structures | Not designed yet | Later |

## 21. The Sorcery book

**One screen for path, energy, style and what to do next. Its look is the reference for the whole interface.**

| Part | How it is | Mark |
| --- | --- | --- |
| Ways in | Key H; a tab in the inventory; a "!" sign when something is new; a craftable book (book and spider eye) | Built |
| Path | Three cards | Built |
| Cursed Energy | Reinforcement, block with energy, the list of skills | Built |
| Style | The steps on a funnel, a guide to every move with its keys, the choice of a style with bars Hit, Reach, Crowds | Built |
| Trials | A tree of deeds | Built. Next: it becomes the tree's page |
| Funnel of the steps | Stays; a step opens its own page from it | Next |
| Change of page | A flash and a slide of 0.3 s; Back slides back; a click during the slide goes straight to the new page | Next |
| Barrier and breakthrough of stage 5 | Pieces fall off while he fights, then lightning out of the book breaks it | Next |
| Technique page | A torn "ghost" tab | Later |

## 22. Interface

**Every part can be moved, sized and hidden with F7. Next: all of it in the book's look.**

| Part | How it is | Mark |
| --- | --- | --- |
| Energy display | Cursed energy and the Focus ring; eight looks | Built |
| Stamina bar | With a mark at the price of one dodge; guard sign | Built |
| Special's slot | The icon of the special the key would give; a frame that says ordinary, strengthened or Zone | Built |
| Skill row | Windows of the skills and their rests | Built |
| Black Flash | One seal at the special's slot: ink for the gauge, stamps for the keys, a glow when a press is one | Built |
| Combat icon | A sign above the crosshair in battle mode | Built. Next: four looks, talismans as default, four stages each |
| Screen-edge signs | Low health, the direction of a hit, a full Focus | Built |
| Empty slot | A tenth cell beside the hotbar | Built |
| One style for everything | Fitted to the book; the book itself stays untouched | Next |
| Name of the move and what it takes | Beads at the slot, the same price lit on the bars | Beads built, the rest next |
| Built from numbers | A change is a number in the code, not a new drawing | Next |
| Signs | Read in third person; one sign for each fact; plain, not ornate | Decided |

## 23. Settings, commands, test tools

**Every tunable number is in the config; the test menu changes many of them while playing.**

| Part | How it is | Mark |
| --- | --- | --- |
| Config | One server file; roughly 1,100 values (estimate) | Built |
| Profiles | Balanced (default) and Canon. Only Balanced is tuned now | Built |
| More profiles | Hardcore, others, a preset for a modpack | Later |
| Settings for players | More of them, through the mod Configured | Next |
| `/sorcery` | `stats`, `path`, `style`, `stage`, `energy`, `focus`, `trial`, `config`; in the development run `dummy` and `test` | Built |
| F7 for everybody | The interface editor | Built |
| F7 in the development run | Test menu with seven tabs: Set, Skills, Fight, Config, View, Effects, More; a fight log; dummies | Built |
| Effects in F7 | Each has an on and off | Decided |
| Tab "Specials" in F7 | A row per special, a cell per form: try it or switch it off | Quality |
| Builder of the interface | Order in the code and in F7; no screen where the player builds the interface | Quality |
| Old fight rules in F7 | All fifteen go, with their switches; looks, effects and sounds keep theirs | Quality |
| Last options | The view and the place of the camera are kept when the game is closed, for now only in the development run. Other options between sessions and worlds are still to come | Built; the other options: Next |
| Checks | Unit tests, tests in a real server, four automatic checks on every push | Built |

## 24. Look and sound

**Hard pixel art, drawn by the mod itself; colour says which energy, shape says who strikes.**

| Part | How it is | Mark |
| --- | --- | --- |
| Effects | Own drawing, no outside library; blue fire for Focus, violet smoke for cursed energy, black and red for the Black Flash | Built |
| Effects follow the move | Change a move's numbers and its effect follows | Next |
| More effects | Where the body acts without energy: dash, a blow taken, a kill, wind-ups. Which first is Open | Next |
| Sounds | 70 sound events, per style | Built |
| Second set of sounds | From the Black Flash on, close to the anime in feeling, made from scratch; nothing copied | Next |
| Camera | Epic Fight's own shoulder camera, set from F7 | Built |
| Animations | 385 clips | Built |
| Acrobatics | Nothing added now | Later |

## 25. Concepts and later

**Not in the build plan. Kept so that nothing is lost.**

| Idea | Mark |
| --- | --- |
| An ender that opens only in the Zone | Concept |
| Redirect | Concept |
| Styles with weapons | Redesigned roster (`Brawler`: Sword, Katana with `Execution`, Longsword; `Powerhouse`: Greatsword, Axe, Dual Axes, Mace; `Trickster`: Dagger, Two Daggers, Spear, Trident; `Base`/foreign: `Cursed Imbue` only) + 7 biomechanics laws ([weapons.md](weapons.md), row 463). Built after v0.1 | Later |
| Innate techniques, three pools that beat each other, the technique page | Later |
| The nature of cursed energy | Later |
| Fight music | Later |
| A preset made for a modpack | Later |
| Heavenly Restriction in two options | Later |
| Cursed spirits | Later |
| Short modes that change the rules for a moment | Later |
| Healing others; more acrobatics | Later |
| Black Flash with a weapon, a stat circle, a profile for fights between players | Open |

## 26. Sources

**The game's own texts and code were read; nothing was measured in play for this page.**

- Names and lines of moves, styles, skills and pages: `src/main/resources/assets/epicfight_sorcery/lang/en_us.json`.
- Which key gives which special: its card, `combat/special/SpecialCard`; when it may begin: `combat/special/SpecialRules`.
- Numbers: the defaults in `core/config/`.
- Reasons for single rules: the rows in `docs/plan/decisions/`. Where this page says "Next", the row there still describes the game of today.

Not done:

- The code was read at `ee40dd22`. The later commits were compared by their messages, the new config values and the decision rows 425 to 427, not line by line.
- Damage numbers of single moves are left out on purpose: they wait for the balance stage.
- The kinds of specials (ends, goes on, neutral only) are a design. The game does not know them yet, except for Final Blow.
