# Item textures (v0.1)

As of Dec 15, 2026. Prototype art drawn in code by `tools/textures/`. Original art, not copied from other mods, vanilla files or the anime.

## Start here
**The two picked items are in `src/main/resources/assets/epicfight_sorcery/`. Both are registered items: the Cursed Relic, and the Sorcery Book, which opens the book screen.**

- [ ] Check the animated icons in game; set the aura to 0 in `fx()` if the semi-transparent pixels look odd
- [ ] Decide what the talisman stages mean in play (roadmap open question 11)

## What is in the repo
| Item | Model | Texture |
|---|---|---|
| `sorcery_book` | `models/item/sorcery_book.json` | `sorcery_book_eye_fx` (96 frames, 9.6 s loop: glow, blink, look left and right, open wide) |
| `cursed_relic` | `models/item/cursed_relic.json` | `cursed_relic_talisman_2_stirring` (default stage) |
| Talisman stages | `models/item/cursed_relic_talisman_{1_sealed,2_stirring,3_corrupted,4_consumed}.json` | 16 frames each (1.6 s loop); shape changes per stage |
| Book screen sprites | none | `textures/gui/sprites/book/tab_path`, `tab_ce`, `tab_style`, `tab_feats`, `tab_technique` (five paper charms, picked by the author on Dec 22; the torn one is the ghost of the Technique tab) and `new_badge` |
| Book window | none | `textures/gui/book/`: per page `window_<page>` (the frame, 340 x 260 with 10 pixels of air on each side) and `window_<page>_light` (how much each pixel answers to light; the one of the Trials page runs from amber to pale gold since Dec 25, so that its frame turns golden and not white); `window_parts` (the eye's blink, the streamers), `tabs`, `path_cards`, `nodes` (the panes of the steps, their glow, and under the glow the two small panes of the Trials page's locked goals), and `style_cards` (since 2026-12-25: a row for each fighting style; open, under the mouse, selected, both). Gothic iron with a shrine's rope, the author's choice of 2026-12-22 out of three designs. Drawn by a script that stays in the project files (`ef-sorcery/book-window/preview-tool/`: `vc.py`, `export.py`), not in the repo |

- **Language file:** `lang/en_us.json` names both items.
- **Stages in play:** one item can show a stage through an item property (`ItemProperties.register` plus model `overrides`) or a data component.
- **World particles:** particles drawn in the texture show only on the icon. Particles around a dropped or held item need client code.

## Left out of the repo
**Older looks (bone relic, shard relic, other eye-book colours, chained and crimson books) stay in the project files, not here.** Only the picks ship, to keep the asset folder small.

## Regenerating
| Script | Makes |
|---|---|
| `tools/textures/gen_textures.py` | base set |
| `tools/textures/gen_variations.py` | earlier variations |
| `tools/textures/gen_animated.py` | the animated picks |

Run them in that order with `--modid epicfight_sorcery`. Previews are in `docs/research/textures-preview/`.
