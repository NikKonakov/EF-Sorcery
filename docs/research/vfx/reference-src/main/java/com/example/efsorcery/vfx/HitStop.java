package com.example.efsorcery.vfx;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import yesman.epicfight.network.common.AbstractAnimatorControl;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Server side hit-stop: freezes the attacker's and the target's Epic Fight animations for a few ticks.
 *
 * It uses Epic Fight's own HARD_PAUSE (the same call as the /epicfight animator hard_pause command):
 * pauseAnimator on the server also sends the pause to every client that tracks the entity, the player included.
 * Damage and movement keep running; only the animation pose and its timeline stop, which is what reads as impact.
 *
 * Register once: NeoForge.EVENT_BUS.addListener(HitStop::onServerTick) (done in SorceryVfx.init).
 */
public final class HitStop {
    /** 3 ticks = 150 ms. Fighting games use roughly 100-200 ms for a heavy hit. */
    public static final int BLACK_FLASH_TICKS = 3;

    private static final List<Entry> ACTIVE = new ArrayList<>();

    private HitStop() {}

    /** Server side. Freeze both fighters for {@code ticks} server ticks. */
    public static void start(LivingEntity attacker, LivingEntity target, int ticks) {
        freeze(attacker, ticks);
        freeze(target, ticks);
    }

    private static void freeze(LivingEntity entity, int ticks) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(entity, LivingEntityPatch.class);
        if (patch == null) return; // not an Epic Fight entity: nothing to freeze
        for (Entry e : ACTIVE) {
            if (e.patch == patch) { // already frozen: extend, don't stack
                e.ticksLeft = Math.max(e.ticksLeft, ticks);
                return;
            }
        }
        patch.pauseAnimator(AbstractAnimatorControl.Action.HARD_PAUSE, true);
        ACTIVE.add(new Entry(patch, ticks));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<Entry> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            if (--e.ticksLeft <= 0 || e.patch.getOriginal().isRemoved()) {
                // Always release, even for a removed entity, so nothing stays frozen by mistake.
                e.patch.pauseAnimator(AbstractAnimatorControl.Action.HARD_PAUSE, false);
                it.remove();
            }
        }
    }

    private static final class Entry {
        final LivingEntityPatch<?> patch;
        int ticksLeft;

        Entry(LivingEntityPatch<?> patch, int ticksLeft) {
            this.patch = patch;
            this.ticksLeft = ticksLeft;
        }
    }
}
