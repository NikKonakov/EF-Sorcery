package com.sorcery.epicfightsorcery.sound;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/**
 * One blow that meets several enemies (the author's yes of Dec 26). Epic Fight plays the hit once for each of them, all in
 * the same tick and at full volume: five zombies, five blows on top of each other. Here the first one is heard in full
 * and the others lie quietly under it.
 * <p>
 * {@code PlayLevelSoundEvent} is NeoForge's event for every sound the server is about to send. Only the mod's own hits
 * are looked at, and only at their own pitch: the weight under a heavy special ({@link BlowSounds#weight}) is the same
 * sound played lower, and is meant to come on top.
 */
public final class CrowdSound {
    private CrowdSound() {}

    /** Tunes how loud each further enemy of the same blow is, 0 to 1. */
    public static final float OTHERS = 0.28F;
    /** Hits further apart than this, in blocks, are two fights. */
    private static final double ONE_BLOW = 16.0;

    /** Where each hit was first heard in the tick {@link #tick} of {@link #level}. Server thread only. */
    private static final Map<ResourceLocation, Vec3> FIRST = new HashMap<>();
    private static WeakReference<Level> level = new WeakReference<>(null);
    private static long tick;

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(CrowdSound::onSound);
    }

    private static void onSound(PlayLevelSoundEvent.AtPosition event) {
        if (event.getLevel().isClientSide() || event.getSound() == null || event.getOriginalPitch() != 1.0F) {
            return;
        }
        ResourceLocation sound = event.getSound().value().getLocation();
        if (!isHit(sound)) {
            return;
        }
        long now = event.getLevel().getGameTime();
        if (level.get() != event.getLevel() || tick != now) {
            FIRST.clear();
            level = new WeakReference<>(event.getLevel());
            tick = now;
        }
        Vec3 first = FIRST.putIfAbsent(sound, event.getPosition());
        if (first != null && first.closerThan(event.getPosition(), ONE_BLOW)) {
            event.setNewVolume(event.getNewVolume() * OTHERS);
        }
    }

    private static boolean isHit(ResourceLocation sound) {
        return EpicFightSorcery.MOD_ID.equals(sound.getNamespace()) && sound.getPath().startsWith("hit.");
    }
}
