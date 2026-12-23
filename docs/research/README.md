# Research for EF:Sorcery v0.1

As of Dec 15, 2026. Findings gathered while planning v0.1. The plan itself is `docs/roadmap-v0.1.md`.

**Everything here is unbuilt and untested in game. Treat it as notes, not as working code.**

| File | What it covers |
|---|---|
| `epic-fight-guide.md` | Epic Fight 21.17.3 API and what other addons do, mapped to v0.1 |
| `bare-hand-divergent-fist.md` | How to give Divergent Fist to an empty hand (mixin on `getHoldingItemCapability`) |
| `epic-fight-animator-traps.md` | The guard and stance fixes of Dec 20, how Epic Fight's animator layers clips, and what a replacement guard clip must match. Read in code and seen in the author's tests |
| `breaking-blocks-in-battle-mode.md` | Why the left button does not dig in battle mode, and how the test switch `/sorcery debug blocks` changes that |
| `notes/r1-…r8-*.md` | Raw reading notes: skills, animations, combat, client, addons, animation file format |
| `hit-stop.md` | Hit-stop: how Impactful does it, why not with Epic Fight's pause, how the mod does it, the scale |
| `vfx-guide.md` | Black Flash and cursed energy effects, hit-stop, three screen-flash variants, Lodestone adapter; no combat music in the first release |
| `vfx/` | Starter VFX code (reference only, placeholder package) and the Lodestone setup |
| `textures.md` | The item textures now in `src/main/resources/assets/epicfight_sorcery/` |
| `textures-preview/` | Preview sheets and GIFs of the textures |

Tools: `tools/anim-synth/` writes Epic Fight animation JSON without Blender (reads the armature at run time, ships no Epic Fight data). `tools/textures/` draws the item textures.
