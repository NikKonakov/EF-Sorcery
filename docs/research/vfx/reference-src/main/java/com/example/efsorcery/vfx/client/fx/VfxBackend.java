package com.example.efsorcery.vfx.client.fx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The one door between Sorcery effects and whatever draws them.
 * Gameplay-facing classes (BlackFlashFx, ZoneAuraFx) call only this interface.
 * Two adapters: {@link VanillaVfxBackend} (own code, always works) and
 * {@link LodestoneVfxBackend} (used when the Lodestone mod is installed).
 *
 * Kept in Sorcery code on purpose, not behind this interface:
 * the lightning bolts (BoltParticle), hit-stop (HitStop), the three screen-flash variants (ScreenFlash)
 * and the sideways camera kick (CameraShake.kick).
 */
public interface VfxBackend {
    /** Short name for logs and the debug screen. */
    String name();

    /** Sparks flying out of a Black Flash impact. {@code count} is already scaled by the Particles setting. */
    void impactSparks(ClientLevel level, Vec3 pos, RandomSource random, int count);

    /** One rising mote of the Zone aura around an entity. */
    void auraMote(ClientLevel level, double x, double y, double z, RandomSource random);

    /** Camera shake on the local player. {@code amount} is 0..1. */
    void shake(float amount);

    /** Camera shake from an event at {@code center}, weaker with distance, none beyond {@code maxDistance}. */
    void shakeAt(Vec3 center, double distance, float amount, double maxDistance);
}
