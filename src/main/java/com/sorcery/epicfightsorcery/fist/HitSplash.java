package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.hitstop.HitKind;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.sound.BlowSounds;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.animation.AttackPhaseEndEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * Todo's last ground hit goes into the floor and makes a quite small splash (the author's wish of Dec 24):
 * the floor cracks where the fist came down, and enemies right beside the target feel it a little.
 * <p>
 * It comes when the hit window closes, so whoever the fist itself met is known by then and is not hit
 * again. It is a side effect of the hit and no hit of its own: it takes no Focus and sends no second impact,
 * has neither the stun nor the push of the last hit, is no hit of the clean series, and the picture is held
 * only as for a light hit. {@link #isStriking} is what the places that decide those things ask.
 */
public final class HitSplash {
    private HitSplash() {}

    /** Blocks ahead of the player where the fist comes down, about where an enemy stands whom it met. */
    private static final double AHEAD = 1.2;

    /** True while the splash deals its damage. Server thread only. */
    private static boolean striking;

    /** Called once from the mod constructor. */
    public static void init() {
        // Epic Fight posts it on the server in the tick in which the hit window closes, after the hits of that tick.
        EpicFightEventHooks.Animation.ATTACK_PHASE_END.registerEvent(HitSplash::afterWindow);
    }

    /** True while the damage being worked out right now is a splash and not a punch. */
    public static boolean isStriking() {
        return striking;
    }

    private static void afterWindow(AttackPhaseEndEvent event) {
        // "Terminated": something ended the clip in the middle of the blow. The fist never reached the floor.
        if (!event.isAnimationTerminated() && event.getEntityPatch() instanceof ServerPlayerPatch patch
                && event.getAnimation().registryName().equals(SorceryStyleHits.of(FightingStyle.BRACED).combo().getLast().registryName())) {
            splash(patch, event.getAnimation().get(), event.getPhase());
        }
    }

    private static void splash(ServerPlayerPatch patch, AttackAnimation clip, Phase phase) {
        double radius = SorceryConfig.STYLE_TODO_SPLASH_RADIUS.get();
        float damage = SorceryConfig.STYLE_TODO_SPLASH_DAMAGE.get().floatValue();
        ServerPlayer player = patch.getOriginal();
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        Vec3 middle = player.position().add(ahead.scale(AHEAD));
        // Over a hole or at an edge there is no floor to strike.
        if (!(radius > 0.0) || !FloorWave.crack(player, middle, radius) || !(damage > 0.0F)) {
            return;
        }
        int before = patch.getCurrentlyAttackTriedEntities().size();
        striking = true;
        try {
            for (LivingEntity other : FloorWave.touched(player, middle, radius)) {
                // The circle ends a little behind him; whoever stands at his back is left alone.
                boolean inFront = other.position().subtract(player.position()).dot(ahead) > 0.0;
                if (inFront && FloorWave.isEnemyOf(player, other)) {
                    EpicFightDamageSource source = clip.getEpicFightDamageSource(patch, other, phase);
                    source.attachDamageModifier(ValueModifier.multiplier(damage));
                    FloorWave.hit(patch, source, other, BlowSounds.hit(FightingStyle.BRACED, HitKind.COMBO));
                }
            }
        } finally {
            striking = false;
        }
        FightLog.note(player, "The last hit splashes: " + (patch.getCurrentlyAttackTriedEntities().size() - before) + " more touched.");
    }
}
