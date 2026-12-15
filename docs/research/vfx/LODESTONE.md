# Lodestone setup (optional dependency)

As of 2026-12-14. Written against Lodestone 1.8.2 for NeoForge 1.21.1 (released Nov 25, 2025). Not built or tested yet.

## How it fits

| Piece | Where | Lodestone needed? |
|---|---|---|
| `VfxBackend` interface | `client/fx/VfxBackend.java` | No |
| Own-code adapter (fallback) | `client/fx/VanillaVfxBackend.java` | No |
| Lodestone adapter | `client/fx/LodestoneVfxBackend.java` | Yes, loaded only when Lodestone is installed |
| Adapter choice | `client/fx/Vfx.java` (client config `backend`: AUTO, LODESTONE, OWN_CODE) | No |
| Bolts, hit-stop, 3 screen-flash variants, camera kick | `BoltParticle`, `HitStop`, `ScreenFlash`, `CameraShake.kick` | No, always own code |

## build.gradle

```groovy
repositories {
    maven { url = "https://maven.blamejared.com/" }
}

dependencies {
    // Compile against Lodestone, but do not require it at runtime.
    compileOnly "team.lodestar.lodestone:lodestone:1.21.1-1.8.2.BUILD"
    // To test with Lodestone in runClient (ModDevGradle):
    localRuntime "team.lodestar.lodestone:lodestone:1.21.1-1.8.2.BUILD"
}
```

Replace `BUILD` with the newest build number listed at https://maven.blamejared.com/team/lodestar/lodestone/lodestone/ (I could not open that page from here).

## neoforge.mods.toml

```toml
[[dependencies.efsorcery]]
    modId = "lodestone"
    type = "optional"
    versionRange = "[1.8.2,1.8.3)"
    ordering = "AFTER"
    side = "CLIENT"
```

## Notes

- License: Lodestone is LGPL-3.0. Using it as a separate mod jar is fine; do not copy its code into Sorcery.
- Lodestone 1.8.3 (unreleased, on the 1.21 branch) rewrites particles and removes screenshake. Pin 1.8.x; on update only `LodestoneVfxBackend` changes.
- Lodestone has its own "Screenshake intensity" client setting; it scales `shake` and `shakeAt` in the Lodestone adapter.
- To compare the two adapters in game, switch Mods > EF: Sorcery > Config > Effects renderer between Lodestone and own code. It applies on the next effect, no restart.
