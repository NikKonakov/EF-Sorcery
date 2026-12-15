package com.example.efsorcery.vfx.client;

import com.example.efsorcery.vfx.client.fx.FxMath;
import com.example.efsorcery.vfx.client.fx.Vfx;
import com.example.efsorcery.vfx.client.fx.VfxBackend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side Black Flash: everything is spawned locally from one packet.
 * Layers: bolts (red glow + black core), branch bolts, ember sparks, camera shake, screen flash, sound.
 * Sparks and shake go through the VFX adapter (Lodestone or own code); bolts, flash and kick stay here.
 */
public final class BlackFlashFx {
    /** Players closer than this (blocks) get the weak "nearby" screen effect. */
    private static final double NEARBY_RANGE = 24.0;

    private BlackFlashFx() {}

    public static void play(ClientLevel level, int attackerId, int targetId, Vec3 hit, long seed) {
        Minecraft mc = Minecraft.getInstance();
        RandomSource random = RandomSource.create(seed);
        VfxBackend fx = Vfx.get();
        float density = ClientVfxEvents.particleDensity(); // 1.0 / 0.5 / 0.2 from the vanilla Particles setting

        // 1. Main bolts burst outward from the impact point.
        int mainBolts = 4;
        for (int i = 0; i < mainBolts; i++) {
            Vec3 dir = FxMath.randomDirection(random);
            double length = 1.6 + random.nextDouble() * 1.6;
            Vec3 end = hit.add(dir.scale(length));
            long boltSeed = random.nextLong();
            mc.particleEngine.add(new BoltParticle(level, hit, end, boltSeed, 7, 0.45F, false)); // red glow
            mc.particleEngine.add(new BoltParticle(level, hit, end, boltSeed, 7, 0.10F, true));  // black core

            // 2. One short branch per main bolt, starting part-way along it.
            Vec3 branchStart = hit.add(dir.scale(length * (0.3 + random.nextDouble() * 0.4)));
            Vec3 branchEnd = branchStart.add(FxMath.randomDirection(random).scale(0.6 + random.nextDouble() * 0.8));
            long branchSeed = random.nextLong();
            mc.particleEngine.add(new BoltParticle(level, branchStart, branchEnd, branchSeed, 5, 0.25F, false));
            mc.particleEngine.add(new BoltParticle(level, branchStart, branchEnd, branchSeed, 5, 0.06F, true));
        }

        // 3. Sparks flying out (adapter).
        int sparks = density <= 0.0F ? 0 : Math.max(4, (int) (28 * density));
        fx.impactSparks(level, hit, random, sparks);

        // 4. Sound. Placeholder vanilla sound: swap for your own SoundEvent.
        level.playLocalSound(hit.x, hit.y, hit.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.2F, 1.7F, false);

        // 5. Screen effects, in three variants: attacker, victim, players nearby.
        LocalPlayer player = mc.player;
        float shake = SorceryClientConfig.cameraShake();
        if (player != null) {
            double distance = player.position().distanceTo(hit);
            if (player.getId() == attackerId) {
                fx.shake(0.6F * shake);
                ScreenFlash.blackFlash(ScreenFlash.Role.ATTACKER, 1.0F);
                CombatMusic.markCombat();
                CombatMusic.stinger();
            } else if (player.getId() == targetId) {
                fx.shake(0.9F * shake);
                CameraShake.kick((random.nextBoolean() ? 6.0F : -6.0F) * shake); // the hit knocks the view sideways
                ScreenFlash.blackFlash(ScreenFlash.Role.VICTIM, 1.0F);
                CombatMusic.markCombat();
                CombatMusic.stinger();
            } else if (distance < NEARBY_RANGE) {
                float falloff = (float) (1.0 - distance / NEARBY_RANGE);
                fx.shakeAt(hit, distance, 0.4F * shake, NEARBY_RANGE);
                ScreenFlash.blackFlash(ScreenFlash.Role.NEARBY, falloff);
            }
        }
    }

}
