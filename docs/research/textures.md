# Item textures (v0.1)

As of Dec 15, 2026. Prototype art drawn in code. Original art, not copied from other mods, vanilla files or the anime.

## Start here
**The two picked items are in `src/main/resources/assets/epicfight_sorcery/`. `cursed_relic` is a registered item. The book is only a screen in v0.1, so its texture is drawn there and on the HUD (`client/book/BookIcon`) and no `sorcery_book` item exists.**

- [ ] Check the animated icons in game; set the aura to 0 in `fx()` if the semi-transparent pixels look odd
- [ ] Decide what the talisman stages mean in play (roadmap open question 11)

## What is in the repo
| Item | Model | Texture |
|---|---|---|
| `sorcery_book` | `models/item/sorcery_book.json` | `sorcery_book_eye_fx` (96 frames, 9.6 s loop: glow, blink, look left and right, open wide) |
| `cursed_relic` | `models/item/cursed_relic.json` | `cursed_relic_talisman_2_stirring` (default stage) |
| Talisman stages | `models/item/cursed_relic_talisman_{1_sealed,2_stirring,3_corrupted,4_consumed}.json` | 16 frames each (1.6 s loop); shape changes per stage |
| Book screen sprites | none | `textures/gui/sprites/book/tab_path`, `tab_ce`, `tab_technique`, `tab_feats`, `new_badge` |

- **Language file:** `lang/en_us.json` names both items.
- **Stages in play:** one item can show a stage through an item property (`ItemProperties.register` plus model `overrides`) or a data component.
- **World particles:** particles drawn in the texture show only on the icon. Particles around a dropped or held item need client code.

## Left out of the repo
**Older looks (bone relic, shard relic, other eye-book colours, chained and crimson books) stay in the project files, not here.** Only the picks ship, to keep the asset folder small.

## The scripts that drew them
**The drawing scripts and the preview pictures left the repository on Dec 22, 2026: they ran once, and the finished textures are what ships.** Their last copy is in commit `acbe713`, under `tools/textures/` and `docs/research/textures-preview/`. Edit a texture as a PNG file.
