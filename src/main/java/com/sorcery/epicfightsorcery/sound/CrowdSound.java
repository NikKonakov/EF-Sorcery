package com.sorcery.epicfightsorcery.sound;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/**
 * One blow that meets several enemies (the author's yes of Dec 26). Epic Fight plays the hit once for each of them, all in
 * the same tick and at full volume: five zombies, five blows on top of each other. Here the first one is heard in full
 * and the others lie quietly under it. Braced's arm to the side meets them one after the other, so for its sound
 * the blow lasts longer than one tick.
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

    /** For so many ticks an arm that sweeps along is one blow. Shorter than the way from one such special to the next. */
    private static final int SWEEP_TICKS = 10;

    /** @param tick the game time at which this hit was heard in full */
    private record Heard(ResourceLocation sound, Vec3 place, long tick) {}

    /** The hits heard in full in {@link #level} whose blow is not over yet. Server thread only. */
    private static final List<Heard> FULL = new ArrayList<>();
    private static WeakReference<Level> level = new WeakReference<>(null);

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
        if (level.get() != event.getLevel()) {
            FULL.clear();
            level = new WeakReference<>(event.getLevel());
        }
        FULL.removeIf(full -> now - full.tick() >= lastsTicks(full.sound()));
        if (FULL.stream().anyMatch(full -> full.sound().equals(sound) && full.place().closerThan(event.getPosition(), ONE_BLOW))) {
            event.setNewVolume(event.getNewVolume() * OTHERS);
        } else {
            FULL.add(new Heard(sound, event.getPosition(), now));
        }
    }

    private static int lastsTicks(ResourceLocation hit) {
        return hit.equals(BlowSounds.acrossTheChest().getLocation()) ? SWEEP_TICKS : 1;
    }

    private static boolean isHit(ResourceLocation sound) {
        return EpicFightSorcery.MOD_ID.equals(sound.getNamespace()) && sound.getPath().startsWith("hit.");
    }
}
