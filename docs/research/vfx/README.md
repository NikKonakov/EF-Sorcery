# EF: Sorcery VFX starter (NeoForge 1.21.1)

> Reference code, not part of the build. The Java files live in `reference-src/` with the placeholder package `com.example.efsorcery` and mod id `efsorcery`. Roadmap step 1.1 moves them into `src/main/java/com/sorcery/epicfightsorcery/` and renames them to `epicfight_sorcery`. Unbuilt and untested.

As of 2026-12-14. Not compiled: this sandbox cannot reach maven.neoforged.net, so the
code was only syntax-checked with javac. APIs were cross-checked against Epic Fight's own
1.21.1 source (commit 48910370), which uses the same calls. Expect a few small fixes.

Rename `com.example.efsorcery` and `SorceryVfx.MODID` to your own, then call
`SorceryVfx.init(modEventBus)` from your @Mod constructor, and
`SorceryClientSetup.init(modContainer)` from your client-side @Mod class (`dist = Dist.CLIENT`).

Lodestone is an optional dependency used through adapters: see LODESTONE.md for the Gradle and mods.toml lines.

| File | What it does |
| --- | --- |
| SorceryVfx.java | MODID, id() helper, init() |
| HitStop.java | Server: freezes attacker and target Epic Fight animations for 3 ticks on Black Flash. **Replaced on Dec 23 by the mod's own `hitstop/` package; do not move this file into `src/`** ([why](../hit-stop.md)) |
| SorceryParticles.java | Registers the `ce_ember` particle type |
| network/BlackFlashFxPayload.java | One packet per Black Flash (ids, hit point, seed) |
| network/ZoneStatePayload.java | Zone on/off per entity |
| network/SorceryNetwork.java | Registers payloads; server calls sendBlackFlash() and sendZoneState() |
| client/SorceryRenderTypes.java | Additive red glow and alpha-blended black core render types |
| client/BoltParticle.java | Seeded jagged bolt, flickers every 2 ticks |
| client/EmberParticle.java | Red ember that cools to black |
| client/BlackFlashFx.java | Builds the whole Black Flash on the client (sparks and shake through the adapter) |
| client/ZoneAuraFx.java | Spawns the aura each tick for entities in Zone (through the adapter) |
| client/CameraShake.java | Trauma-based shake, respects Distortion Effects slider |
| client/ScreenFlash.java | Black Flash screen effect in 3 variants (attacker, victim, nearby); pulsing vignette (Zone) |
| client/ClientPayloadHandler.java | Packet handlers |
| client/ClientVfxEvents.java | Event wiring: providers, GUI layer, tick, camera |
| SorcerySounds.java | Sound events for the three music stems and the Black Flash stinger |
| client/LayerSound.java | One looping stem that fades to a target volume |
| client/CombatMusic.java | Adaptive combat music. Off in v0.1 (`ENABLED = false`) |
| client/SorceryClientConfig.java | Player settings: effects renderer, particle amount, camera shake, screen flash, dark frame on/off |
| client/SorceryClientSetup.java | Registers the client config and its screen in the Mods menu |
| client/fx/VfxBackend.java | Effects interface: sparks, aura mote, shake. Effect code calls only this |
| client/fx/Vfx.java | Picks the adapter once: Lodestone if installed, else own code |
| client/fx/VanillaVfxBackend.java | Fallback adapter: own ember particle and CameraShake |
| client/fx/LodestoneVfxBackend.java | Lodestone 1.8.2 adapter: glowing sparks, wisps, Lodestone screenshake |
| client/fx/LodestoneCompat.java | Keeps Lodestone classes from loading when Lodestone is absent |
| client/fx/FxMath.java | Shared random-direction helper |
| resources/assets/efsorcery/lang/en_us.json | Names and tooltips for the config screen |
| resources/assets/efsorcery/sounds.json | Music entries (stream: true). Add your own .ogg files in sounds/music/ |
| resources/assets/efsorcery/... | particle json, ember dot and vignette textures |

Server hook (you write the Black Flash timing check):

    // in your skill / capability setup, server side
    entitypatch.getEventListener().registerEvent(EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST, event -> {
        if (isBlackFlash(event)) SorceryNetwork.sendBlackFlash(attacker, event.getTarget());
    }, this);

Zone late joiners: in a PlayerEvent.StartTracking listener, if the target is in Zone,
send a ZoneStatePayload to just that player with PacketDistributor.sendToPlayer.
