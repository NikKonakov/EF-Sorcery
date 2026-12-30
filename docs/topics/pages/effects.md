# Visual effects: all the work

As of: December 29, 2026. PR 115 read at `531dd9ef` (one commit after `16000ff7`).

1. [Start here](#1-start-here): what is where, in short
2. [In PR 115](#2-in-pr-115): finished code
3. [Local only](#3-local-only): nothing
4. [Design only](#4-design-only): taken looks, and which of them has code by now
5. [Not taken](#5-not-taken): do not draw these again
6. [How it was made](#6-how-it-was-made): the way of work
7. [Where the files are](#7-where-the-files-are): films, pictures, sources
8. [Open](#8-open): what waits, and for whom

## 1. Start here

**All effects that were coded are in PR 115. No change is only local. Five looks were drawn and taken, and four are coded since: the ordinary Black Flash, the Zone on the screen, the Zone on the body and the timed hit. The finishing Black Flash has no code yet.**

| State | What |
|---|---|
| `main` | None of the effects on this page. They come with PR 115 |
| PR 115 | Hits, fire, aura, energy skills, Black Flash, Zone, screen edge, blocks and parries, torn mobs |
| Local only | Nothing |
| Design only | Ordinary and finishing Black Flash |

- **Weak:** the work of December 28 has no word from the author's own play yet
- [ ] Next (default): the author plays PR 115
- [ ] The other two looks are coded when the branch of the next PR stands

## 2. In PR 115

**The code stands in `client/fx/`, with one switch for each effect in F7, tab Effects (`EffectSwitches`).**

| Work | What the player sees | Main classes |
|---|---|---|
| **Hits** | A blow has the shape and colour of its style, blue with Focus | `HitPicture`, `StyleHits` |
| **Fire on the limbs** | The limb that strikes burns blue; a special with Focus has a violet heart | `BurningLimbs`, `LimbFire` |
| **Aura** | Blocks lift off without weight, in the stance and as energy is used | `WeightlessAura`, `AuraInMoves` |
| **Spending is seen** | The body burns faintly on a held key and stronger as energy goes; a bright line, a blue blink for the Focus | `BurningBody`, `SpendingFlash`, `SkillInUse` |
| **Energy skills** | Outburst, Thorns, Breaking free, Redirect, Rebound, Borrowed time, Pierce, Ricochet, Rubble, each with a shape of its own | one class for each |
| **Cursed movement** | Violet legs in the dash, legs that fill with the jump's charge, lit soles, a sign for the jump at an enemy | `QuickLegsLook`, `ChargedLegs`, `AirPush`, `AimedJumpLook` |
| **Guard** | A wall of energy, a plain block, a plain parry, broken pieces | `EnergyWall`, `BlockedBlow`, `ParriedBlow` |
| **Timed hit** | Blue fire goes through the enemy and stands out of his back while the fighters are held, then it tears away behind him. For the one who strikes it opens round the enemy like a crown; at a wall it spreads over the stone. F7 "Timed hit: fire" off brings back the lock whose glass breaks | `TimedHitFire`, `TimedHitPicture` |
| **Perfect dodge, vanishing** | A white figure that stays; an afterimage that falls apart | `DodgeCast`, `Afterimage` |
| **Black Flash** | Sparks and hard pictures before it, dark picture, a star and bolts straight through the enemy and back, late rings, a trail behind everyone who is thrown, broken floor. A blow that throws nobody sends its bolts into the ground | `BlackFlashPicture`, `FlashThrough`, `BlackFlashView`, `BlackFlashTrail`, `BlackFlashSparks`; numbers in `FlashLook`, times in `combat/flash/FlashPhases` |
| **Impact frames** | One strong blow of each style shows a hard picture in two tones round the touch, for 0.07 s: Flying Kick, Final Blow, Dropkick, Headbutt | `ImpactFrame`, `FrameBlow` |
| **Zone** | One black lightning round the screen. For half a second as the gauge gets full its corners are thick; while the gauge fills there is nothing. F7 "One lightning" off brings back the thin wire | `EdgeLightning`, `ZoneWire`; the gauge itself is at the slot (`client/SpecialSeal`) |
| **Zone on the body** | One piece for each second that is left, and the player chooses what it is: spikes (default), balls on a ring, tails that fall apart, rings on the arms, or the bolts of before. He chooses on F7, with the arrows of the small picture at the right edge; everybody sees his choice | `ZoneWings`, `ZoneShape` with one class for each look, `ZoneBodyLook`, `combat/flash/ZoneLook` |
| **Edge of the screen** | Heartbeat at low health, fading colours, side of a blow, energy, new step | `ScreenEdge`, `LowHealthSign`, `NewStepArrows` |
| **Mobs** | Red blocks on Cursed mobs; a tiny mob is torn by a strengthened last blow | `CurseOnMob`, `TornMob` |
| **Air of a special** | Before a heavy blow splinters run into the limb. Behind the arm or leg the air is torn, beside a body that rushes stand lines, before both palms a wall of air runs ahead. With Focus the fire shows it instead | `GatheringAir`, `TornAir`, `RushLines`, `PushedAir`, `AirLook` |
| **Weight on the floor** | A leap and a blow into the floor press dust out in a ring; the slide and the ram plough the floor | `LeapDust`, `PressedRing`, `Furrow` |
| **Thrown bodies** | Lines beside whoever flies off, dust where he comes down, a star of cracks where his back meets a wall (Shoulder Shove, kick from behind) | `ThrownWay`, `WallStar` |
| **Caught blow** | Counter: the enemy's strike goes past him. Brace: it breaks on his forearms | `ReadyAnswer` |
| **Brawler's colour** | Raspberry, so that red belongs to the Black Flash alone | `client/BrawlerColour` |

**Colours have a meaning:**

| Colour | Meaning |
|---|---|
| Blue | Focus |
| Violet | Cursed energy |
| Black, red, white | Black Flash and Zone |
| Raspberry | Brawler |
| Steel | Base |

- **Which special shows what** stands in `combat/special/SpecialTraces`, one line for each move. Rows of quick blows and the stances have no air: their hits are the picture (decision 450)
- **Weak:** the kick from behind and the liver blow show almost nothing of it, the side sweep little from behind; in first person most of it is behind the limb. Seen on drawn frames only, not in motion
- Epic Fight's grey smoke is off; stones fly in its place. F7 "Dust" brings it back
- Nothing here changes how a move plays. The server decides, the client draws

## 3. Local only

**There is none.** My local branches were compared with PR 115 commit by commit, by content and by title. What differs in content has a later version under the same title there. So there is no patch folder for the effects.

## 4. Design only

**Both are taken by the author. The pictures named here are drawings, not pictures from the game. The ordinary Black Flash is built (row 446 of the decisions).**

| Look | What it is | Known weak sides | Film or sheet |
|---|---|---|---|
| **Ordinary Black Flash, built** | Bolts go through the enemy, a part comes back to the player, a trail follows everyone who is thrown | From behind the trail is hardly seen | `ef-sorcery/vfx/effects/black-flash-finisher/ordinary-flash-2-through-and-back-ru.gif` |
| **Finishing Black Flash** | Bolts grow without a break, break through once, five rings, a throw of 20 blocks, bolts from the trail into the ground | Just before the breakthrough the bolts nearly hide the enemy, at night they fill the screen; a third hard picture | `ef-sorcery/vfx/effects/black-flash-finisher/finishing-flash-3-through-and-back-ru.gif` |

**Both Black Flashes have three phases, one after the other:**

| Phase | What | Ordinary, 1.4 s | Finishing, 2.0 s |
|---|---|---|---|
| 0 | Hard pictures | Before the touch | Before the touch |
| 1 | Bolts through him and back | From the touch to 1.0 s | From the touch to 1.6 s, growing |
| 2 | Rings, then the throw | Rings 1.0 s, throw 1.4 s | Rings 1.6 s, throw 2.0 s |

- **A blow that throws nobody:** no rings and no trail, the bolts run into the ground
- **The times follow the length that is set.** With another freeze than 1.4 s every phase is longer or shorter by the same share. `combat/flash/FlashPhases` says which phase it is; sounds can ask it too
- **For the code:** one table of numbers for counts and sizes (`client/fx/FlashLook`), and one F7 switch for each new part, on the tab with the effects. All of them off is the picture from before
- **For the finishing one:** it needs new rules first (who gets it, 2.0 s, a throw of 20 blocks). `FlashThrough` and `FlashLook` can carry its bolts
- **The rule behind it** (length, throw, who gets it) is on the page `black-flash.md` beside this one

## 5. Not taken

| Look | Why |
|---|---|
| Two clocks for the Zone at the top of the screen | Too ornate |
| A black silhouette for the Zone | Not chosen |
| Finishing flash with separate beats, first film | It pulsed |
| Bolts out of the ground under a thrown enemy | They have to strike down, from the trail |
| Black Flash that does not pierce, second film | Replaced: a part goes through him |

## 6. How it was made

- **First a film, then code.** Each look was drawn beside today's one, in third person, by day and night, with its weak sides. The author chose, then it was coded
- **Drawn from scratch.** No picture, clip or sound was taken from the anime or from another mod
- **The films** come out of Python scripts of my own that move the mod's clips. They stay out of the repository
- **In the game** the effects were looked at on pictures of the client check, not in motion

## 7. Where the files are

**These are in the channel's folder, not in the repository.**

| What | Path |
|---|---|
| Findings, with all details and dates | `ef-sorcery/findings/effects.md` |
| How the effects follow the throw | `ef-sorcery/findings/effects-follow-the-move.md` |
| Films and sheets 0 to 46 | `ef-sorcery/vfx/effects/draft-2/` |
| First drafts | `ef-sorcery/vfx/effects/draft-1/` |
| Looks for the next PR | `ef-sorcery/vfx/effects/zone-interface/`, `ef-sorcery/vfx/effects/zone-on-the-body/`, `ef-sorcery/vfx/effects/timed-hit-without-glass/`, `ef-sorcery/vfx/effects/black-flash-finisher/` |
| Pictures from the game | `ef-sorcery/vfx/effects/in-game/`, `ef-sorcery/vfx/effects/in-game-dec27/` |
| Scripts that draw the films | `source/` in each of these folders |
| Old patches, all in PR 115 by now | `ef-sorcery/vfx/effects/patches/` |

## 8. Open

| Question | Waits for |
|---|---|
| The energy wall covers the shoulder of a near enemy. Three ways are drawn, my pick is the wall with gaps: `ef-sorcery/vfx/effects/draft-2/34-energy-wall-less-hidden.png` | The author |
| Heel sparks of the jump's charge look pale: more violet, a little higher? | The author |
| The Brawler's raspberry is mixed in the game. It can become plain picture files, and the switch goes | The author's word after playing |
| Four Black Flashes in one Zone may fill the picture. Each one that comes within 8 s of the last is drawn smaller, down to 0.6. Drawn, never seen in a fight | The author, in the game |
| Code of the finishing Black Flash | Its rules |
| Torn air: thin as it is, or 1.7 times as wide? | The author, by playing (decision 451) |
| Still without a picture: whoever is held by the Lariat or dragged by the Side Sweep, a stance while it waits, the awakening, a new step as others see it | A look first |
