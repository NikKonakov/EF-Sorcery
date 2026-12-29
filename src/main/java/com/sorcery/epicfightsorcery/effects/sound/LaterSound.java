package com.sorcery.epicfightsorcery.effects.sound;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** A sound a few ticks after the moment that causes it, because in the same tick something louder would cover it. Server only. */
public final class LaterSound {
    private LaterSound() {}

    private record Waiting(long due, Vec3 place, SoundEvent sound, SoundSource source) {}

    /** Server thread only. */
    private static final Map<Level, List<Waiting>> WAITING = new WeakHashMap<>();

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(LaterSound::afterTick);
    }

    /** @param ticks 0 = at once */
    public static void play(Level level, Vec3 place, SoundEvent sound, SoundSource source, int ticks) {
        if (ticks <= 0) {
            level.playSound(null, place.x, place.y, place.z, sound, source, 1.0F, 1.0F);
        } else {
            WAITING.computeIfAbsent(level, any -> new ArrayList<>()).add(new Waiting(level.getGameTime() + ticks, place, sound, source));
        }
    }

    private static void afterTick(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        List<Waiting> waiting = level.isClientSide() ? null : WAITING.get(level);
        if (waiting == null) {
            return;
        }
        List<Waiting> due = waiting.stream().filter(one -> one.due() <= level.getGameTime()).toList();
        waiting.removeAll(due);
        if (waiting.isEmpty()) {
            WAITING.remove(level);
        }
        due.forEach(one -> play(level, one.place(), one.sound(), one.source(), 0));
    }
}
