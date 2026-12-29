# Moveset: styles against their descriptions, Zone specials, rules of the specials

As of: December 29, 2026. PR #115 is merged into `main` (`cce6eb79`). Decisions [460 and 461](../../plan/decisions/401-500.md).

## Contents

1. [Start here](#1-start-here): state in four lines
2. [In PR 115](#2-in-pr-115): what can be played
3. [Kept aside](#3-kept-aside): one test, two clips
4. [Design only](#4-design-only): decided, no code
5. [Open](#5-open): what waits for whom
6. [How it was done](#6-how-it-was-done): method and limits
7. [Where the files are](#7-where-the-files-are): pages, films, sources

## 1. Start here

**All code from PR #115 is now in `main` (`cce6eb79`). Next come the special-kind cleanup, targeted 4-style bare-hand special reworks, and eight new Zone variations & Zone-only exclusives.**

| State | What |
|---|---|
| `main` (with #115) | Zone specials for four styles, stances, perfect dodge, Lariat, dash and dodges, new endings, nine redrawn moves |
| Kept aside | One test, two clips of a longer dash |
| Design only | Three kinds of specials, half extenders, `Base` `Lag -> Echo` split, 4-style special reworks (row 460), 8 Zone variations & exclusives (row 461) |

## 2. In PR 115

**All of this is in PR 115. The newest part is the name "Zone specials" (row 428, words only), not yet played.**

| What | Commits | F7 switch |
|---|---|---|
| **Perfect dodge**, all styles: a dodge in the last moment gives itself back | `e45f696` | |
| **Base's answer stance** | `e3dc6a5`, `3b645e2` | |
| Hit out of a run turns to the enemy in front | `f673de5` | |
| **Lariat**: bigger wind-up, longer flight | `0733c4e` | |
| Stances stand still; answer to a shot can be a Black Flash | `1ef7cff`, `2070e85` | |
| Powerhouse rams only from afar | `06bf63f` | Ram from afar |
| Dash as long as the hit out of a run | `c8bc324`, `89cd1d5` | Config: Dash, run hit |
| Way into the stance is drawn, in a fight too | `1687628`, `885c055` | Stance entries, Fight stance |
| Trickster's series meets whoever stands beside him | `d57fa3a` | Config: Trickster, beside |
| Brawler dodges straight to the side | `97f2a16` | Side dodges |
| **Specials out of a run end without a hop**, a miss costs half a second more | `c5cdf44`, `0a45aa3` | Run endings |
| **Zone specials**: Glide (Brawler), Shadow (Trickster), Roller (Powerhouse), Breach (Base) | `3cd71a5`, `818d57a`, `51b212a`, `1cf1d70`, `c410ebd`, `561557f`, `e92d396`, `a242d6d`, `910e4c7` | Zone specials |
| Series begins with hit 1 after an extender | `9fef960` | Series anew |
| **Nine moves drawn anew**: body and head go with the force | `9e17796` | |

"Series anew" is replaced later by the half extender (section 4).

## 3. Kept aside

**Not in the mod and in no pull request. The files are in the project's working folder.**

| What | State |
|---|---|
| A server test: the second impact does not stop the run after a Dropkick | Never run, made before the packages were moved |
| Dash of Base and Trickster drawn for its longer way. Today the old clip plays and the feet slide | No decision yet. It also needs new numbers: `DefenseNumbers.drawnDashBlocks` 4.05 for both |

## 4. Design only

**The rules were decided by the author on December 28. They belong to the next pull request.**

| Rule | His word |
|---|---|
| Every special goes on, ends the series, or comes from neutral only. The old rules leave the code | Taken |
| A neutral-only special does not hurt somebody who lies | Taken |
| Only the dodge key breaks his own Final Blow off. No enemy's blow does, as today | Taken |
| Base gets an extender: Return Blow after hits 1 to 3 | Taken |
| **Half extender for all:** after it come hits 3 and 4. One number per move: 1 = full, 3 = half | Taken |
| After hit 4 a special may end the series, everywhere. An extender may follow the small Focus hit too | Taken |
| Short hold of the block 0.4 s; long attacks can be cancelled in their first half | Taken with the first row; numbers are start values |
| **`Base` split at `1. Lag` (row 456)** | Only `Flying Kick` (run), `Axe Kick` (air) and `Return Blow` (extender) at `Lag`; `Two-Hand Push`, `Back Kick` and `Answer Stance` unlock at `2. Echo` |
| **4-style special reworks (row 460)** | `Trickster` air `Dive Whip` (45-degree diagonal dive + bounce, Focus head-ricochet), `Spinning Top` pull-in + jump cancel, `Long Leap` 1v1 back-vault; `Powerhouse` 1v1 Focus reliability, `Crater Hammer` stone geyser, `Shoulder Shove` battering carry; `Brawler` `Final Blow` tap (`0.7 s`) vs hold (`2.0 s`), `Chasing Kick` step clearance; `Base` `Flying Kick` double-foot vault & `Return Blow` guard-pierce |
| **4 close-range Zone Special variations (row 461)** | `Brawler` *Zone Dempsey* (3-step weave), `Trickster` *Zone Mirror Ambush* (3 circling clones), `Powerhouse` *Zone Thunderclap* (guard-shattering vacuum clap), `Base` *Zone Counter-Step* (`0.15 s` freeze-slip `1.5x` counter) |
| **4 Zone-only exclusive moves (row 461)** | *Black Comet* (air meteor fist), *Flash Pursuit* (`W + Special` overtakes a launched enemy mid-flight), *Zone Instinct* (`0.35 s` `Sneak + Special` reflex slip for all 4 styles), and *Zone Finale: Total Collapse* (burns remaining Zone seconds & back-spikes into one cataclysmic 20-block finishing Black Flash) |
| Protection of a move as kind, from, to on its card | My proposal, asks for the gate's word |

| Put off | Why |
|---|---|
| Ender that opens only in the Zone | A concept only |
| More acrobatics | Nothing to add now |
| Powerhouse's answer with Focus: the crack bursts under the enemy | My proposal, never answered |

Read: `ef-sorcery/findings/special-kinds.md`, `ef-sorcery/findings/stagger-table.md`, `ef-sorcery/findings/acrobatics-and-zone-enders.md`.

## 5. Open

| What | Waits for |
|---|---|
| Code of the rules in section 4, in seven steps (special-kinds.md, section 9) | The next pull request's branch; the gate's word on steps 6 and 7 |
| New dash clips: take or drop | The author, with the film |
| Damage of Return Blow inside the series, damage of the small Focus hit | Balance stage |
| Trickster's hit 3 after Kick from Behind may snap | A look at it in motion |
| Longest chain against the 6 s a mob can be held | A server test |

## 6. How it was done

- **Review:** read the code, compared each style's numbers with its description, then proposals with weak sides first. A critic read each round.
- **Moves:** film first, his yes, then code with a switch in F7 and server tests, a second reader, push on the lead agent's call.
- **Drawings:** made with Python scripts that write the clip files, checked frame by frame. The scripts lie beside the films.
- **Limits:** I cannot build the mod or play it. What "works" comes from the checks on GitHub and from the author's play. Damage and time numbers in the pages are counted from the code.

## 7. Where the files are

| Subject | Page | Films, clips, scripts |
|---|---|---|
| Styles against descriptions, perfect dodge, stance, many small repairs | `ef-sorcery/findings/review-moveset-design.md` | `ef-sorcery/findings/review-moveset-design/` |
| Zone specials | `ef-sorcery/reviews/gate/whole-check/rules-moveset.md` | `ef-sorcery/next-pr/zone-glide/`, with `trickster/`, `powerhouse/`, `base/` |
| Endings of specials out of a run, longer dash | review-moveset-design.md | `ef-sorcery/next-pr/run-recoveries/` |
| Nine redrawn moves | `ef-sorcery/next-pr/animation-repairs/README.md` | `ef-sorcery/next-pr/animation-repairs/` |
| Ways into the stances | `ef-sorcery/next-pr/stance-entries/README.md` | `ef-sorcery/next-pr/stance-entries/` |
| Counter against a shooter | `ef-sorcery/next-pr/counter-behind/README.md` | `ef-sorcery/next-pr/counter-behind/` |
| Brawler's side dodge | review-moveset-design.md | `ef-sorcery/next-pr/brawler-side/` |
| Lariat | `ef-sorcery/shared/lariat/longer/README.md` | `ef-sorcery/shared/lariat/longer/` |

Older patches in `next-pr/local-commits-moveset/`, `next-pr/zone-glide/`, `next-pr/zone-table/` and `findings/review-moveset-design/patches/` are in PR 115 already. Do not use them again.
