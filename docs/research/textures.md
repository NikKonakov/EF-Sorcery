# Item textures (v0.1)

As of Dec 25, 2026. Drawn in code. Original art, not copied from other mods, vanilla files or the anime.

## Start here
**All items are drawn in the style of the book's window since Dec 25 (the author picked set A, paper, out of two): rope, wine-red wood, an eye with a light slit. The two picked items are in `src/main/resources/assets/epicfight_sorcery/`. Both are registered items: the Cursed Relic, and the Sorcery Book, which opens the book screen.**

- [ ] Check the icons in game: hotbar, hand, floor
- [ ] Decide what the talisman stages mean in play (roadmap open question 11)

## What is in the repo
| Item | Model | Texture |
|---|---|---|
| `sorcery_book` | `models/item/sorcery_book.json` | `sorcery_book_eye_fx` (96 frames, 9.6 s loop: the red eye glows, blinks, looks left and right, opens wide). `client/book/BookIcon` draws the file itself and counts on 96 frames |
| `cursed_relic` | `models/item/cursed_relic.json` | `cursed_relic_talisman_2_stirring` (default stage). `client/book/StyleChoiceScreen` draws the file itself and counts on 16 frames |
| Talisman stages | `models/item/cursed_relic_talisman_{1_sealed,2_stirring,3_corrupted,4_consumed}.json` | The eye on the paper opens stage by stage: asleep (stands still, one frame, no `.mcmeta`), awake, torn, burning with a red eye (16 frames each, 1.6 s loop). The game shows only stage 2 |
| Spawn eggs of the four Cursed mobs | `models/item/cursed_<mob>_spawn_egg.json` | `cursed_<mob>_spawn_egg`: one shell, the eye in the mob's colour. Their two egg colours in `SorceryItems` are white, or the game would paint over the picture |
| Book screen sprites | none | `textures/gui/sprites/book/tab_path`, `tab_ce`, `tab_style`, `tab_feats`, `tab_technique` (five paper charms, picked by the author on Dec 22; the torn one is the ghost of the Technique tab) and `new_badge` |
| Book window | none | `textures/gui/book/`: per page `window_<page>` (the frame, 340 x 260 with 10 pixels of air on each side) and `window_<page>_light` (how much each pixel answers to light; the one of the Trials page runs from amber to pale gold since Dec 25, so that its frame turns golden and not white); `window_parts` (the eye's blink, the streamers), `tabs`, `path_cards`, `nodes` (the panes of the steps, their glow, and under the glow the two small panes of the Trials page's locked goals), `window_style_base`, `_powerhouse` and `_trickster` with their lights (since 2026-12-25: the frame of the Style page in the colour of the style; the Brawler has the red one; `window_parts` and `tabs` have a row for each of these colours after the four pages), and `style_triangle` (since 2026-12-25, in place of `style_cards`: the three arrows with swords, the medals of the four styles quiet, under the mouse and chosen, and the paper charms with the kinds of enemies). Gothic iron with a shrine's rope, the author's choice of 2026-12-22 out of three designs. Drawn by a script that stays in the project files (`ef-sorcery/book-window/preview-tool/`: `vc.py`, `export.py`; for the styles `ef-sorcery/style-choice/tool/`), not in the repo |

- **Language file:** `lang/en_us.json` names both items.
- **Stages in play:** one item can show a stage through an item property (`ItemProperties.register` plus model `overrides`) or a data component.
- **No half transparent pixels:** in the hand Minecraft gives a flat item thickness from every pixel that is not fully transparent.
- **World particles:** particles drawn in the texture show only on the icon. Particles around a dropped or held item need client code.

## Left out of the repo
**Older looks (bone relic, shard relic, other eye-book colours, chained and crimson books) stay in the project files, not here.** Only the picks ship, to keep the asset folder small.

## The scripts that drew them
**The drawing scripts and the preview pictures are no longer in the repository: they ran once, and the finished textures are what ships.** The first set's last copy is in commit `d7e8cea`, under `tools/textures/` and `docs/research/textures-preview/`; the script of the present set stays in the project files (`ef-sorcery/textures/items-2/tools/`). Edit a texture as a PNG file.
