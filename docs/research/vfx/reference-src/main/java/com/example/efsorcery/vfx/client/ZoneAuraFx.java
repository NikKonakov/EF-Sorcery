package com.example.efsorcery.vfx.client;

import com.example.efsorcery.vfx.client.fx.Vfx;
import com.example.efsorcery.vfx.client.fx.VfxBackend;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/**
 * Zone aura: the server only says "on/off"; every client spawns aura particles itself each tick.
 * Cheap: a handful of particles per tick per entity, none beyond 48 blocks.
 */
public final class ZoneAuraFx {
    private static final IntSet ACTIVE = new IntOpenHashSet();
    private static final double MAX_DISTANCE_SQR = 48.0 * 48.0;

    private ZoneAuraFx() {}

    public static void setActive(int entityId, boolean active) {
        if (active) ACTIVE.add(entityId);
        else ACTIVE.remove(entityId);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == entityId) {
            ScreenFlash.setZone(active);
            CombatMusic.setZone(active);
        }
    }

    static void clear() {
        ACTIVE.clear();
        ScreenFlash.setZone(false);
        CombatMusic.setZone(false);
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || ACTIVE.isEmpty() || mc.isPaused()) return;
        float density = ClientVfxEvents.particleDensity();
        RandomSource random = level.random;
        VfxBackend fx = Vfx.get();

        var it = ACTIVE.iterator();
        while (it.hasNext()) {
            Entity e = level.getEntity(it.nextInt());
            if (e == null || !e.isAlive()) {
                it.remove();
                continue;
            }
            if (e.distanceToSqr(mc.player) > MAX_DISTANCE_SQR) continue;
            // Skip your own aura in first person, it only blocks the view.
            if (e == mc.player && mc.options.getCameraType().isFirstPerson()) continue;

            float expected = 3.0F * density; // about 3 embers per tick on "All"
            int count = (int) expected + (random.nextFloat() < expected % 1.0F ? 1 : 0);
            for (int i = 0; i < count; i++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double radius = e.getBbWidth() * (0.5 + random.nextDouble() * 0.4);
                double x = e.getX() + Math.cos(angle) * radius;
                double y = e.getY() + random.nextDouble() * e.getBbHeight();
                double z = e.getZ() + Math.sin(angle) * radius;
                fx.auraMote(level, x, y, z, random);
            }
        }
    }
}
