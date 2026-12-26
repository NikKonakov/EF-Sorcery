package com.sorcery.epicfightsorcery.sound;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * One blow that meets several enemies (the author's picks of Dec 26). Epic Fight plays the hit once for each of them, all in
 * the same tick and at full volume: five zombies, five blows on top of each other. Here the first one is heard in full
 * and the others follow it, quieter and each one lower than the one before, as if the blow gained weight on its way.
 * They have to follow: in one tick the tones melt into a single loud hit. Braced's arm to the side meets its enemies one
 * after the other by itself, so for its sound the blow lasts longer than one tick.
 * <p>
 * {@code PlayLevelSoundEvent} is NeoForge's event for every sound the server is about to send. Only the mod's own hits
 * are looked at, and only at their own pitch: the weight under a heavy special ({@link BlowSounds#weight}) is the same
 * sound played lower, and is meant to come on top. For the same reason the tones played from here are not caught again.
 */
public final class CrowdSound {
    private CrowdSound() {}

    /** Tunes how loud each further enemy of the same blow is, 0 to 1. */
    public static final float OTHERS = 0.6F;
    /** Half tones between the first enemy and each further one. Whoever comes after the last of them is not heard any more. */
    private static final int[] LOWER = {3, 5, 8, 10};
    /** Ticks from one enemy to the next. With one tick the hits run into each other. */
    public static final int APART = 2;

    /** Hits further apart than this, in blocks, are two fights. */
    private static final double ONE_BLOW = 16.0;
    /** For so many ticks an arm that sweeps along is one blow. Shorter than the way from one such special to the next. */
    private static final int SWEEP_TICKS = 10;

    /** The blows of each level that are still heard. Server thread only. */
    private static final Map<Level, List<Blow>> BLOWS = new WeakHashMap<>();

    /** A hit heard in full, and the tones that still have to follow it. */
    private static final class Blow {
        private final Holder<SoundEvent> sound;
        private final Vec3 place;
        private final long began;
        private final List<Tone> waiting = new ArrayList<>();
        private int others;

        private Blow(Holder<SoundEvent> sound, Vec3 place, long began) {
            this.sound = sound;
            this.place = place;
            this.began = began;
        }

        private boolean isLike(Holder<SoundEvent> hit, Vec3 at) {
            return name(sound).equals(name(hit)) && place.closerThan(at, ONE_BLOW);
        }

        /** Whether an enemy who is met now still belongs to it. */
        private boolean goesOn(long now) {
            return now - began < (name(sound).equals(BlowSounds.acrossTheChest().getLocation()) ? SWEEP_TICKS : 1);
        }
    }

    /** @param due the game time at which it is played */
    private record Tone(long due, Vec3 place, SoundSource source, float volume, float pitch) {}

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(CrowdSound::onSound);
        NeoForge.EVENT_BUS.addListener(CrowdSound::afterTick);
    }

    /** The pitch at which an enemy is heard. @param enemy 0 for the first one of the blow; at most {@link #heardAtMost} - 1 */
    public static float pitchOf(int enemy) {
        return enemy == 0 ? 1.0F : (float) Math.pow(2.0, -LOWER[enemy - 1] / 12.0);
    }

    /** So many enemies of one blow are heard. */
    public static int heardAtMost() {
        return 1 + LOWER.length;
    }

    private static void onSound(PlayLevelSoundEvent.AtPosition event) {
        Holder<SoundEvent> hit = event.getSound();
        if (event.getLevel().isClientSide() || hit == null || event.getOriginalPitch() != 1.0F || !isHit(name(hit))) {
            return;
        }
        long now = event.getLevel().getGameTime();
        List<Blow> blows = BLOWS.computeIfAbsent(event.getLevel(), level -> new ArrayList<>());
        for (Blow blow : blows) {
            if (blow.isLike(hit, event.getPosition()) && blow.goesOn(now)) {
                follow(blow, event, now);
                return;
            }
        }
        // The next blow of a quick series cuts off what is left of the one before.
        blows.removeIf(before -> before.isLike(hit, event.getPosition()));
        blows.add(new Blow(hit, event.getPosition(), now));
    }

    /** A further enemy: his tone is played now if it is its turn, and otherwise it waits. */
    private static void follow(Blow blow, PlayLevelSoundEvent.AtPosition event, long now) {
        int enemy = ++blow.others;
        if (enemy >= heardAtMost()) {
            event.setCanceled(true);
            return;
        }
        long due = blow.began + (long) enemy * APART;
        float volume = event.getNewVolume() * OTHERS;
        if (due > now) {
            blow.waiting.add(new Tone(due, event.getPosition(), event.getSource(), volume, pitchOf(enemy)));
            event.setCanceled(true);
        } else {
            event.setNewVolume(volume);
            event.setNewPitch(pitchOf(enemy));
        }
    }

    private static void afterTick(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        List<Blow> blows = level.isClientSide() ? null : BLOWS.get(level);
        if (blows == null) {
            return;
        }
        long now = level.getGameTime();
        // A copy: playing a sound tells every listener, and one of them could strike.
        for (Blow blow : List.copyOf(blows)) {
            List<Tone> due = blow.waiting.stream().filter(tone -> tone.due() <= now).toList();
            blow.waiting.removeAll(due);
            for (Tone tone : due) {
                level.playSound(null, tone.place().x, tone.place().y, tone.place().z, blow.sound.value(), tone.source(), tone.volume(), tone.pitch());
            }
        }
        blows.removeIf(blow -> blow.waiting.isEmpty() && !blow.goesOn(now + 1));
        if (blows.isEmpty()) {
            BLOWS.remove(level);
        }
    }

    private static ResourceLocation name(Holder<SoundEvent> sound) {
        return sound.value().getLocation();
    }

    private static boolean isHit(ResourceLocation sound) {
        return EpicFightSorcery.MOD_ID.equals(sound.getNamespace()) && sound.getPath().startsWith("hit.");
    }
}
