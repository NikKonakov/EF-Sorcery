# VFX guide for EF: Sorcery

As of Dec 14, 2026

> Exported from the Claude Doc of the same name. The live, editable copy (with its diagrams) is the Claude Doc; this file is a snapshot for the repo.

- [Start here](#start-here)
- [VFX toolbox on NeoForge 1.21.1](#vfx-toolbox-on-neoforge-1211)
- [VFX libraries compared](#vfx-libraries-compared)
  - [Own code or a library?](#own-code-or-a-library)
- [How Epic Fight and its addons do effects](#how-epic-fight-and-its-addons-do-effects)
- [Black Flash effect plan](#black-flash-effect-plan)
- [Zone aura effect plan](#zone-aura-effect-plan)
- [Multiplayer sync and performance](#multiplayer-sync-and-performance)
- [Example code](#example-code)
- [Combat music (after v0.1)](#combat-music-after-v01)
  - [How it plays in game](#how-it-plays-in-game)
  - [How to cut the tracks](#how-to-cut-the-tracks)
  - [What the platforms allow (IP)](#what-the-platforms-allow-ip)
- [Decisions for Nik](#decisions-for-nik)
- [Sources](#sources)

Related: the Game Design v2 doc (EF:Sorcery project) and the Epic Fight source guide from the sibling task.

## Start here

**Recommendation: build Black Flash and Zone with your own code on vanilla particles plus Epic Fight's hooks. Add no VFX library for v0.1.**

Why: every library either brings a license problem (Photon is non-commercial), an extra runtime mod for players, or shader-pack issues (Veil). Your own code covers everything v0.1 needs: bolts, embers, shake, a screen flash, an aura.

| Option | When to pick it |
| --- | --- |
| **Own code (default)** | v0.1. No new dependency, full control, works with Iris. Starter code is ready. |
| Lodestone | Later, if your particles look flat. LGPL-3.0, has screenshake and nicer particle shapes. |
| Photon | Only if you accept CC BY-NC-SA (no monetizing) and an extra mod for players. Best visual editor. |

Next steps:

- [ ] Copy the starter code from `docs/research/vfx/` into your repo and rename the package and mod id (15 min)
- [ ] Build it once and fix any small API mismatches (15–30 min)
- [ ] Call `SorceryNetwork.sendBlackFlash()` from a test command to see the effect in game (15 min)
- [ ] Hook it to the real Black Flash timing check via Epic Fight's `DELIVER_DAMAGE_POST` (30 min)
- [ ] Add the Zone on/off calls and the red Zone trail (1 hour)

## VFX toolbox on NeoForge 1.21.1

**Spawn effects on the client from one small packet; use the server only to decide that an effect happens.**

| Tool | What it gives | Use it for |
| --- | --- | --- |
| Custom particle type (`ParticleType` + `ParticleProvider` + sprite set) | Textured sprites with your own color, size, motion | Embers, sparks, aura motes |
| Custom `Particle` with its own `render()` | Any geometry: ribbons, bolts, rings | Lightning bolts, shockwave rings |
| Custom `ParticleRenderType` | Blend mode and shader per particle group | Additive glow vs. black core |
| `RenderLevelStageEvent` | Draw anything in the world at a chosen stage | Large meshes, beams that are not particles |
| `ViewportEvent.ComputeCameraAngles` | Change pitch, yaw, roll each frame | Camera shake |
| `RegisterGuiLayersEvent` | Full-screen 2D layer over the game | Flash frame, vignette |
| Vanilla `PostChain` (post shader JSON + .fsh) | Full-screen shader passes | Radial blur, chromatic split (optional, see Zone) |
| `CustomPacketPayload` + `PacketDistributor` | One packet with ids and a seed | Syncing Black Flash and Zone |

`ServerLevel.sendParticles()` (what you used for hit particles) sends one packet per call to each nearby player. It is fine for one-off hits. For a burst of 30+ particles, send one payload and let the client spawn them.

## VFX libraries compared

**All four main libraries have NeoForge 1.21.1 builds; Lodestone is the safest one to add later, Photon is the most powerful but has the strictest license.**

| Library | Latest 1.21.1 NeoForge build seen | License | What it adds | Catch |
| --- | --- | --- | --- | --- |
| [Photon](https://github.com/Low-Drag-MC/Photon) | 2.2.9, Oct 24, 2026 | CC BY-NC-SA 4.0 + custom terms | In-game Unity-style editor, trails, beams, bloom, post-processing graph | Non-commercial only; players also need LDLib2 |
| [Veil](https://github.com/FoundryMC/Veil) | 4.5.2, Oct 10, 2026 | LGPL-3.0 | Post-processing pipeline, deferred lights, Quasar JSON particles | Needs a separate compat mod to work under Iris shaders |
| [Lodestone](https://github.com/LodestarMC/Lodestone) | 1.8.2, Nov 26, 2025 | LGPL-3.0 | Configurable world particles, networked screenshake, render types, post shaders | Maven coordinates for 1.8.2 not confirmed |
| [AAA Particles](https://github.com/ChloePrime/AAAParticles) | 2.1.0, Apr 30, 2026 | MIT | Plays Effekseer effects made in the free Effekseer editor | Native code; Intel Macs unsupported; 1.21.1 maven coordinates not documented |
| [LumenFX](https://www.curseforge.com/minecraft/mc-mods/lumenfx) | 0.4.7, Dec 13, 2026 | MIT + CC BY-NC-SA parts | Lightweight Photon fork, bloom, mesh particles | Very new; not checked deeply |
| Satin API | none | LGPL-3.0 | Shader helpers | Fabric only |

Epic Fight does not depend on any of these. A Photon + Epic Fight bridge exists, but only for Forge 1.20.1.

Also found on Dec 14:

| Library | Version seen | License | What it adds | Catch |
| --- | --- | --- | --- | --- |
| [Cascade](https://modrinth.com/mod/cascademc) | 1.0.0, lists 1.21.1 | MIT | Code-first emitters, trails, beams, camera shake, selective bloom, JSON effects, timelines | Very new; page shows the NeoForge build only for 26.1, so a NeoForge 1.21.1 file is not confirmed |
| [DC Render API](https://modrinth.com/mod/dc-render-api) | 1.0.0 for NeoForge 1.21.1 | MIT | Particle groups, emitters, orbits and spirals, keyframes, server-to-client sync | Needs a Kotlin language mod; no trails or shaders listed |
| [VFX Generator (NeoForge port)](https://www.curseforge.com/minecraft/mc-mods/vfx-generator-neoforge-port) | 1.0.0, Jun 19, 2026 | MIT | A block players use to place particle effects | Not a developer library; no use for Sorcery |

### Own code or a library?

**Own code keeps the mod light and under your control; a library gives more ready-made effects but adds a dependency players must install.**

|  | Own code (default) | A library |
| --- | --- | --- |
| What players install | Only Sorcery (and Epic Fight) | Sorcery plus the library mod |
| What you get | Exactly what you write: bolts, embers, vignettes, shake | More built in: bloom, trails, emitters, sometimes an editor |
| Shader packs (Iris) | Vanilla render types, usually fine | Some need extra compat mods (Veil) |
| New Minecraft versions | You update when you want | You wait for the library to update first |
| License | Yours | You follow theirs (Photon is non-commercial) |
| Effort | More code per effect | Less code, but you learn its API |

For v0.1 the starter code already covers Black Flash and Zone, so a library would mostly add bloom. Worth a test later: Lodestone (stable, LGPL) or Cascade (MIT, newest).

## How Epic Fight and its addons do effects

**Epic Fight gives you trails and hit particles through JSON and Java hooks, but no camera shake, hit-stop or post effects; those come from addons like Impactful.**

Checked against the Epic Fight `1.21.1` branch, commit from Nov 20, 2026.

| What | How Epic Fight does it | What you can reuse |
| --- | --- | --- |
| Weapon trails | `TrailInfo`: the item's `assets/<ns>/item_skins/<item>.json` gives color, texture, shape; the animation's data file gives `trail_effects` timing and joint. Spawned on every client when the animation starts, no packet. | Trails for your items in pure JSON. A custom `particle_type` there swaps the trail's look. |
| Trail look at runtime | `EntityDecorations.addTrailInfoModifier(...)`, e.g. `SwordmasterSkill` makes trails longer and brighter | The Zone trail: red-black texture plus full light while Zone is on |
| Trail rendering | `AbstractTrailParticle`: quad strip, normal alpha blend, `AABB.INFINITE` bounding box | Same pattern for your bolts |
| Hit particles | `HitParticleType` sent from the server with `sendParticles`; per attack phase via `AttackPhaseProperty.PARTICLE` | Your own hit spark type per Divergent Fist phase |
| Keyframe effects | `InTimeEvent.create(time, handler, Side.CLIENT)` on an animation | Embers or a flash at an exact frame of an animation |
| On-hit hooks | `EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST` (server) | Where Black Flash fires |
| Screen effects | Only a gamma flicker (`OverlayManager.flickering`) and afterimage particles | Afterimages on Zone dodges |

[Epic Fight - Impactful](https://www.curseforge.com/minecraft/mc-mods/epic-fight-impactful) (LGPL-3.0, 1.20.1) adds hit-stop, camera shake and radial blur. It sends one packet on hit, shakes the camera in `ComputeCameraAngles` and runs a vanilla `PostChain` for blur. The starter code follows the same idea. A 1.21.1 NeoForge fork exists, but its source is not linked.

License: Epic Fight code is GPL-3.0, its assets are All Rights Reserved. Point at Epic Fight textures by name at runtime; never copy them into your jar. Copying Epic Fight code makes your mod GPL-3.0.

## Black Flash effect plan

**Black Flash is a half-second burst of six layers, all spawned on each client from one packet the server sends when the timing check passes.**

The look: black bolts with a red glow tearing out of the impact point, one dark frame on screen, a hard shake. Black cannot be made with additive glow, so each bolt is drawn twice: a wide additive red glow and a thin alpha-blended black core on top.

| Layer | Ticks (20 per second) | How | Starter code |
| --- | --- | --- | --- |
| Hit-stop | 0–3 | Freeze the attacker's and target's Epic Fight animations with `HARD_PAUSE`, the same call as Epic Fight's animator command; the server syncs it to clients. No mixin. **Replaced on Dec 23, see [hit-stop.md](hit-stop.md)** | `HitStop` (3 ticks) |
| 4 main bolts + 4 branches | 0–7 | `BoltParticle`: seeded zig-zag (midpoint displacement), reshaped every 2 ticks for flicker, tapers to the tip | `BoltParticle`, `SorceryRenderTypes` |
| Ember sparks | 0–20 | \~28 `ce_ember` particles flying out, red cooling to black | `EmberParticle` |
| Dark frame | 0–2 | Full-screen near-black with red cast: attacker 2 ticks, victim 3 ticks and darker, players nearby none | `ScreenFlash` |
| Red vignette | 1–24 | Attacker: quick red fade ("I landed it"). Victim: heavy red with two heartbeat pulses and a lingering dark tint ("something hit me"). Nearby: faint red edge, weaker with distance up to 24 blocks | `ScreenFlash` |
| Camera shake | 0–\~13 | Attacker medium, victim strong plus a sideways tilt, nearby weaker by distance up to 24 blocks | `CameraShake` |
| Sound | 0 | Placeholder vanilla thunder impact at high pitch | `BlackFlashFx` |

Upgrades after v0.1, in order of payoff:

1. Your own crackle sound and a short black-red shockwave ring (a flat textured quad that grows).
2. A radial blur or color-split `PostChain` for 3–4 ticks, off by default under shader packs.

## Zone aura effect plan

**Zone is a quiet, always-on look: rising embers, a red trail and a faint pulsing vignette, driven by one on/off packet.**

Zone lasts a long time, so it must stay cheap and must not cover the screen. It should read as "this person is dangerous right now", not as a light show.

| Layer | How | Cost | Starter code |
| --- | --- | --- | --- |
| Rising embers around the body | About 3 `ce_ember` per tick per entity, scaled by the Particles setting, none beyond 48 blocks, hidden for yourself in first person | Low | `ZoneAuraFx` |
| Red-black attack trail | Epic Fight `addTrailInfoModifier`: swap texture, raise light, lengthen lifetime (copy the `SwordmasterSkill` pattern) | None extra | Not included; needs Epic Fight on the classpath |
| Pulsing red vignette | Faint, for the player in Zone only | Very low | `ScreenFlash` |
| Small sparks now and then | A tiny bolt every 10–20 ticks near the fists | Low | Reuse `BoltParticle` |
| Afterimage on dodge | Epic Fight's `after_image` particle | Low | Not included |

Open point: Divergent Fist is unarmed. Epic Fight trails take their shape from an item skin, so fists may need a trail defined on the animation itself with joint `Tool_R` / `Tool_L` (the joints Epic Fight's own trails use). This needs a quick test in game.

## Multiplayer sync and performance

**The server decides, the client draws: one packet per Black Flash, one per Zone change, and every effect scales down with the player's own settings.**

| Rule | Why |
| --- | --- |
| Server runs the Black Flash timing check, then sends `BlackFlashFxPayload` to everyone tracking the attacker | Clients can't fake a Black Flash, and one packet is cheaper than 30 `sendParticles` calls |
| Send a random seed in the packet | Every client draws the same bolt shapes |
| Zone: send on/off, plus a resend in `PlayerEvent.StartTracking` | Players who walk up later still see the aura |
| Spawn on the client only within range (48 blocks for aura, 20 for shake) | No cost for far-away fights |
| Scale counts by the vanilla Particles setting (All 1.0, Decreased 0.5, Minimal 0.2) | Low-end PCs stay smooth |
| Scale shake and screen flash by the vanilla Distortion Effects slider; 0 turns them off | Accessibility and motion sickness |
| Keep bolts short-lived (5–7 ticks) and screen layers 2D | Cheap and safe |

Shader packs (Iris): particles and GUI layers work. Untextured bolts use the vanilla lightning and position-color shaders, as Epic Fight does, which Iris handles. A future `PostChain` blur may clash with shader packs, so keep it behind a client config switch.

## Example code

**A working starter module is in `docs/research/vfx/`: **26 Java files**, a particle definition, two generated textures and a `sounds.json` (no music files).**

Players can tune effects in Mods > EF: Sorcery > Config (`SorceryClientConfig`): effects renderer (Auto, Lodestone, own code), particle amount, camera shake, screen flash strength, and the Black Flash dark frame on or off for players who are bothered by flashing screens.

Not compiled: the sandbox can't reach the NeoForge maven. The code passed a Java syntax check, and every Minecraft and NeoForge call was matched against Epic Fight's own 1.21.1 source, which uses the same calls. Expect one or two small fixes on first build.

| File | Job |
| --- | --- |
| `SorceryVfx`, `SorceryParticles`, `HitStop` | Mod id, `init()`, the `ce_ember` particle type, server hit-stop |
| `network/BlackFlashFxPayload`, `ZoneStatePayload`, `SorceryNetwork` | Packets and the two server calls |
| `client/BoltParticle`, `SorceryRenderTypes` | Seeded flickering bolts, glow and core render types |
| `client/EmberParticle` | Red-to-black embers |
| `client/BlackFlashFx`, `ZoneAuraFx` | Put the layers together |
| `client/CameraShake`, `ScreenFlash` | Shake, dark frame, vignettes |
| `client/ClientPayloadHandler`, `ClientVfxEvents` | Handlers and event wiring. Sounds: `SorcerySounds`, `client/LayerSound`, `client/CombatMusic` (see Combat music) |

Wire it in your mod constructor:

```java
public SorceryMod(IEventBus modBus) {
    SorceryVfx.init(modBus);
}
```

Fire Black Flash from the server once your timing check passes:

```java
entitypatch.getEventListener().registerEvent(EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST, event -> {
    if (isBlackFlash(event)) {           // your timing check
        SorceryNetwork.sendBlackFlash(entitypatch.getOriginal(), event.getTarget());
    }
}, this);
```

The core trick for a black bolt that still glows:

```java
mc.particleEngine.add(new BoltParticle(level, hit, end, seed, 7, 0.45F, false)); // wide red, additive
mc.particleEngine.add(new BoltParticle(level, hit, end, seed, 7, 0.10F, true));  // thin black, alpha blend
```

The Epic Fight hook line uses the API as read from Epic Fight's source (`BladeRushSkill`); check it against the Epic Fight version you depend on.

## Combat music (after v0.1)

The Zone alone has music, a piece of the mod's own that a resource pack can replace: [zone-music.md](../content/zone-music.md). The rest of this section is for a fight as a whole.

**Make the music adaptive by layering: three stems of one track loop together, and the mod only changes their volume for calm, combat and Zone, plus a one-shot stinger on Black Flash.**

### How it plays in game

| State | What plays | Trigger |
| --- | --- | --- |
| Calm | Vanilla music | No hit dealt or taken for 8 seconds |
| Combat | Base stem + drums stem | Any hit dealt or taken (server ping, or the player's own hurt flash) |
| Zone | Base + drums + Zone lead stem | The Zone on/off packet for the local player |
| Black Flash | Stinger on top of the current music | The Black Flash packet, attacker and target only |

This is in the starter code: `SorcerySounds`, `client/LayerSound` and `client/CombatMusic`, plus `sounds.json`. The `.ogg` files are not included.

| Approach | How | Verdict |
| --- | --- | --- |
| **Vertical layering (default)** | All stems start in the same tick and loop; volume glides about 1 second per change | Smooth, no cut, cheap. Built in the starter code |
| Track switching | NeoForge `SelectMusicEvent` sets a different `Music` when combat starts | Simplest, but vanilla cuts or waits; no crossfade |
| Ready-made music mod | [Battle Music Crescendo](https://www.curseforge.com/minecraft/mc-mods/battle-music-crescendo) (MIT, NeoForge 1.21.1): mood-based track picking with crossfades; [Music Triggers](https://modrinth.com/mod/music-triggers) (LGPL-3.0) | Players must install another mod, and it can't see Black Flash or Zone |

Notes:

- Stems play on the Music channel, so the player's Music slider controls them.
- `SelectMusicEvent` (NeoForge 1.21.1, checked in its source) is used to keep vanilla music from starting while combat music plays.
- Separate looping streams can slowly drift apart over very long fights. Keep loops short (about 30–60 seconds); if drift shows, restart all stems together at a loop boundary.

### How to cut the tracks

**Export each layer as its own file from one session: same tempo, same length, same start point.**

1. Write or commission one track with a steady tempo (for example 140 BPM) and a loop of 16 or 32 bars.
2. Export stems from the same project: base (pads, bass), drums, Zone lead (choir or synth). Each one starts at bar 1 and ends exactly at the loop's last bar.
3. Check the loop in [Audacity](https://www.audacityteam.org/) (free): play the end into the start; cut on a bar line at a zero crossing so there is no click.
4. Let reverb tails from the end wrap into the start of the file, so the loop doesn't "breathe in".
5. Make the stinger 1–2 seconds, in the same key, with a sharp attack and no loop.
6. Export as Ogg Vorbis, 44.1 kHz. Stereo for music; quality about 5 keeps files near 1 MB per minute.
7. Level the stems so base alone already sounds complete, and the full mix doesn't clip.

### What the platforms allow (IP)

**Ship only music you own or have a written license to redistribute; CurseForge states this outright, and Jujutsu Kaisen music or covers of it are not allowed.**

This is general information, not legal advice.

| Where | Rule | What it means for Sorcery |
| --- | --- | --- |
| [CurseForge Moderation Policies](https://support.curseforge.com/support/solutions/articles/9000197279) | Music only if the author owns it or has redistribution rights; attribution required at submission; unlicensed third-party music not allowed | Credit every track on the project page and in a credits file |
| [CurseForge Mod Authors Terms](https://legal.overwolf.com/docs/curseforge/mod-authors-terms) | You warrant you have the rights; they can remove the mod and hold back payments | The risk sits with you |
| [Modrinth Content Rules](https://modrinth.com/legal/rules) | No infringing content; you must have the rights; credit original sources; fill in the license field correctly | Same as above; state the music license next to the code license |
| [Modrinth Copyright Policy](https://modrinth.com/legal/copyright) | DMCA takedown, counter-notice, repeat infringers banned | One complaint can remove the file |
| [YouTube Content ID](https://support.google.com/youtube/answer/6013276) | Registered music in a player's video is claimed automatically | Pick music that is not registered in Content ID, or players' videos get claimed |
| [Twitch music guidelines](https://www.twitch.tv/p/en/legal/community-guidelines/music) | Streamers need a license to share the music on Twitch | Give streamers explicit permission in your credits |

Which music to use:

| Source | Verdict | Why |
| --- | --- | --- |
| **Your own or commissioned music (default)** | Best | Ask for a written license that covers the mod, players' videos and streams, and no Content ID registration |
| [CC0](https://creativecommons.org/publicdomain/zero/1.0/) tracks | Good | No conditions; credit anyway for CurseForge |
| CC BY (for example [Kevin MacLeod](https://incompetech.com/music/royalty-free/faq.html)) | OK with care | Credits required; MacLeod's music is pre-registered in Content ID, so players' videos get claims they must dispute |
| CC BY-NC | Avoid | Both platforms pay authors from ads, so "non-commercial" is unclear |
| CC BY-SA | Avoid | Videos with the music count as adaptations, which would pull players' videos under the same license |
| [Pixabay](https://pixabay.com/service/license-summary/) | Avoid | Its license bans redistributing the audio file on its own, which a mod jar comes close to; some tracks are in Content ID |
| AI music ([Suno](https://suno.com/legal/terms)) | Only on a paid plan | Free plan is non-commercial; Suno gives no guarantee against infringement; a purely AI track likely can't be copyrighted, per the [US Copyright Office](https://www.copyright.gov/newsnet/2025/1060.html) |
| Jujutsu Kaisen OST, covers or remixes | Not allowed | A cover still uses the composition, which needs the owner's permission ([Copyright Office Circular 56A](https://www.copyright.gov/circs/circ56a.pdf)) |

## Decisions for Nik

**Nik decided hit-stop, the screen variants and music on Dec 14; the **library on Dec 14 too: Lodestone, through adapters**.**

| Decision | Default | Other choice |
| --- | --- | --- |
| Add a VFX library? | Decided: Lodestone 1.8.2, optional, through adapters | Effect code calls `VfxBackend`: `LodestoneVfxBackend` when Lodestone is installed, `VanillaVfxBackend` (own code) otherwise. Bolts, hit-stop and screen flash stay own code. Setup in `vfx/LODESTONE.md` |
| Hit-stop on Black Flash? | Decided: yes, 3 ticks, in the starter code | **Since Dec 23:** a config value, `hitStop.blackFlashStopSeconds`, 1.4 seconds ([hit-stop.md](hit-stop.md)) |
| Post-processing blur? | Not in v0.1 | Add later behind a config switch |

The black-and-red palette in the code (glow 0.95/0.05/0.10, core almost black) is a first guess; change the numbers in `BoltParticle` and `EmberParticle` once you see it in game.

**Music:** decided, no combat music in v0.1. The code stays but is switched off with `CombatMusic.ENABLED = false`.

**Black Flash screen effect:** decided, three variants: attacker, victim and players nearby (see Black Flash effect plan).

## Sources

Library pages were read on Dec 13, 2026. Versions and dates move; check before adding a dependency.

- [Epic Fight source, 1.21.1 branch](https://github.com/Epic-Fight/epicfight) — trails, hit particles, hooks, render types, licenses (cloned and read)
- [Epic Fight on CurseForge](https://www.curseforge.com/minecraft/mc-mods/epic-fight-mod) — latest 1.21.1 file 21.17.3.1, GPL-3.0
- [Epic Fight - Impactful](https://www.curseforge.com/minecraft/mc-mods/epic-fight-impactful) and [its source](https://github.com/Cyber2049/Epic-Fight-Impactful) — shake, blur, hit-stop approach
- [Epic Fight - Impactful fork for 1.21.1](https://www.curseforge.com/minecraft/mc-mods/epic-fight-impactful-fork)
- [Photon on GitHub](https://github.com/Low-Drag-MC/Photon), [license](https://github.com/Low-Drag-MC/Photon/blob/1.21/LICENSE), [CurseForge](https://www.curseforge.com/minecraft/mc-mods/photon), [Modrinth](https://modrinth.com/project/photon-editor)
- [Photon & EpicFight bridge (1.20.1)](https://www.curseforge.com/minecraft/mc-mods/photon-and-epicfight)
- [Veil on GitHub](https://github.com/FoundryMC/Veil), [Veil wiki](https://github.com/FoundryMC/Veil/wiki), [Veil on CurseForge](https://www.curseforge.com/minecraft/mc-mods/veil-lib)
- [Iris Veil Compat](https://modrinth.com/mod/iris-veil-compat)
- [Lodestone on GitHub](https://github.com/LodestarMC/Lodestone), [Lodestone on CurseForge](https://www.curseforge.com/minecraft/mc-mods/lodestonelib)
- [AAA Particles on GitHub](https://github.com/ChloePrime/AAAParticles), [Modrinth](https://modrinth.com/mod/aaa-particles)
- [LumenFX](https://www.curseforge.com/minecraft/mc-mods/lumenfx)
- [Satin API](https://modrinth.com/mod/satin-api) — Fabric only
