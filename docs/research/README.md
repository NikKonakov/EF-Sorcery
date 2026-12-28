# Research for EF:Sorcery v0.1

As of Dec 28, 2026. What was read and found out about Epic Fight, NeoForge and effects. The plan itself is [steps.md](../plan/steps.md).

**These are notes, not working code.** The guide, `notes/`, `vfx-guide.md` and `vfx/` were written on Dec 15, before the mod was built: where they and the code differ, the code is right. The other pages describe what is built and were written with it. What Epic Fight does against its names is in [epic-fight-traps.md](../agents/epic-fight-traps.md).

| File | What it covers |
|---|---|
| `epic-fight-guide.md` | Epic Fight 21.17.3 API and what other addons do, mapped to v0.1 |
| `bare-hand-divergent-fist.md` | How to give Divergent Fist to an empty hand (mixin on `getHoldingItemCapability`) |
| `epic-fight-animator-traps.md` | The guard and stance fixes of Dec 20, how Epic Fight's animator layers clips, and what a replacement guard clip must match. Read in code and seen in the author's tests |
| `breaking-blocks-in-battle-mode.md` | Why the left button does not dig in battle mode, and how the test switch `/sorcery test blocks` changes that |
| `notes/r1-…r8-*.md` | Raw reading notes: skills, animations, combat, client, addons, animation file format |
| `hit-stop.md` | Hit-stop: how Impactful does it, why not with Epic Fight's pause, how the mod does it, the scale |
| `vfx-guide.md` | Black Flash and cursed energy effects, hit-stop, three screen-flash variants, Lodestone adapter; no combat music in the first release |
| `vfx/` | Starter VFX code (reference only, placeholder package) and the Lodestone setup |
| `textures.md` | The item textures now in `src/main/resources/assets/epicfight_sorcery/` |

The scripts behind these notes ran once and are no longer in the repository: the one that writes Epic Fight animation JSON without Blender (`tools/anim-synth/`) and the ones that drew the item textures (`tools/textures/`). Their last copy is in commit `d7e8cea`.
