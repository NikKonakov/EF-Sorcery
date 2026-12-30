package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Implosion, a variation of the {@link Outburst}: the sweep pulls everybody it meets into one heap in front of his fists and stuns them on their feet,
 * in place of throwing them away. The Outburst is for whoever wants to get out, this for whoever wants to go on.
 */
public final class Implosion {
    private Implosion() {}

    /** Whoever is nearer to the heap than this stays where he is. */
    private static final double AT_THE_HEAP = 0.2;

    /** Server. The middle of the heap: so far ahead of him, at the height on which he stands. */
    public static Vec3 heap(ServerPlayer player) {
        return player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(SorceryConfig.ENERGY_SKILLS.implosionHeapBlocks.get()));
    }

    /** Both of whoever is met now: his stun, and the way to the heap in blocks. */
    public static FightingStyleRules.Finisher finisher(LivingEntity target, Vec3 heap) {
        double blocks = heap.subtract(target.position()).horizontalDistance();
        return new FightingStyleRules.Finisher(SorceryConfig.ENERGY_SKILLS.implosionStunSeconds.get().floatValue(), blocks < AT_THE_HEAP ? 0.0F : (float) blocks);
    }

    /** The place a push has to come from so that it brings him to the heap: Epic Fight only pushes away from somewhere. */
    public static Vec3 pushedFrom(LivingEntity target, Vec3 heap) {
        return target.position().add(target.position().subtract(heap).multiply(1.0, 0.0, 1.0).normalize());
    }
}
