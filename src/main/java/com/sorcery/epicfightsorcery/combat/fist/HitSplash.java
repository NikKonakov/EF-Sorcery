package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.animation.AttackPhaseEndEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * The Powerhouse's last ground hit goes into the floor and makes a quite small splash:
 * the floor cracks where the fist came down, and enemies right beside the target feel it a little.
 * <p>
 * It comes when the hit window closes, so whoever the fist itself met is known by then and is not hit
 * again. It is a side effect of the hit and no hit of its own: it takes no Focus and sends no second impact,
 * has neither the stun nor the push of the last hit, and the picture is held
 * only as for a light hit. {@link #isStriking} is what the places that decide those things ask.
 * <p>
 * A blow that comes down from the air may shake the floor as well ({@link #cracksTheFloor}, the author's wish).
 * That is only the picture: it hurts nobody.
 */
public final class HitSplash {
    private HitSplash() {}

    /** Blocks ahead of the player where the fist comes down, about where an enemy stands whom it met. */
    private static final double AHEAD = 1.2;

    /** In the running clip: the floor has cracked, or there was none where he came down. Epic Fight forgets it with the clip. */
    private static final IndependentVariableKey<Boolean> CAME_DOWN = AnimationVariables.unsyncIndependent(animator -> false, true);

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

    /**
     * As {@link #cracksTheFloor(AttackAnimation, float, double, DoubleSupplier)}, as wide as in the splash.
     */
    public static <A extends AttackAnimation> A cracksTheFloor(A hit, float fistsAreDown, double ahead) {
        return cracksTheFloor(hit, fistsAreDown, ahead, SorceryConfig.STYLE.bracedSplashRadius::get);
    }

    /**
     * The floor cracks once when the fighter is down in this blow, whether it hits or not. Who is still in the air
     * when his fists are down cracks it when he lands. Belongs on a clip.
     *
     * @param fistsAreDown seconds in the clip at which the fists come down, or the foot that brakes him
     * @param ahead        blocks ahead of the player where that is; nothing cracks without a floor there
     * @param radius       blocks; 0 = nothing cracks. See {@link FloorWave#crack}
     */
    public static <A extends AttackAnimation> A cracksTheFloor(A hit, float fistsAreDown, double ahead, DoubleSupplier radius) {
        return cracksTheFloor(hit, fistsAreDown, ahead, radius, 0);
    }

    /** The same under a blow that would cover the stone. @param soundLater ticks after which the stone is heard */
    public static <A extends AttackAnimation> A cracksTheFloor(A hit, float fistsAreDown, double ahead, DoubleSupplier radius, int soundLater) {
        AnimationEvent.E0 comesDown = (patch, clip, params) -> {
            if (patch instanceof ServerPlayerPatch player && player.getOriginal().onGround()) {
                crackOnce(player, clip, ahead, radius.getAsDouble(), soundLater);
            }
        };
        hit.addEvents(AnimationEvent.InPeriodEvent.create(fistsAreDown, Float.MAX_VALUE, comesDown, AnimationEvent.Side.SERVER));
        return hit;
    }

    private static void crackOnce(ServerPlayerPatch patch, AssetAccessor<? extends StaticAnimation> clip, double ahead, double radius,
                                  int soundLater) {
        AnimationVariables ofTheClip = patch.getAnimator().getVariables();
        if (radius > 0.0 && !ofTheClip.getOrDefault(CAME_DOWN, clip)) {
            ofTheClip.put(CAME_DOWN, clip, true);
            FloorWave.crack(patch.getOriginal(), aheadOf(patch, ahead), radius, soundLater);
        }
    }

    private static Vec3 aheadOf(ServerPlayerPatch patch, double blocks) {
        return patch.getOriginal().position().add(SpecialPaths.ahead(patch.getYRot()).scale(blocks));
    }

    private static void afterWindow(AttackPhaseEndEvent event) {
        // "Terminated": something ended the clip in the middle of the blow. The fist never reached the floor.
        if (!event.isAnimationTerminated() && event.getEntityPatch() instanceof ServerPlayerPatch patch
                && event.getAnimation().registryName().equals(SorceryStyleHits.of(FightingStyle.BRACED).combo().getLast().registryName())) {
            splash(patch, event.getAnimation().get(), event.getPhase());
        }
    }

    private static void splash(ServerPlayerPatch patch, AttackAnimation clip, Phase phase) {
        Vec3 place = patch.getOriginal().position();
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        // The circle ends a little behind him; whoever stands at his back is left alone.
        splash(patch, clip, phase, aheadOf(patch, AHEAD), SorceryConfig.STYLE.bracedSplashRadius.get(), FightingStyle.BRACED,
            other -> other.position().subtract(place).dot(ahead) > 0.0, other -> { });
    }

    /**
     * The floor breaks, and every enemy in the circle whom this clip has not met yet feels it a little. How hard is one setting for all splashes.
     *
     * @param clip   the attack it belongs to
     * @param sounds the style whose light hit is heard on everybody
     * @param whom   who in the circle is asked at all
     * @param then   what else happens to whoever it has hurt and not killed
     */
    public static void splash(ServerPlayerPatch patch, AttackAnimation clip, Phase phase, Vec3 middle, double radius, FightingStyle sounds,
                              Predicate<LivingEntity> whom, Consumer<LivingEntity> then) {
        float damage = SorceryConfig.BALANCE.damage(DamageKey.LAST_HIT_SPLASH);
        ServerPlayer player = patch.getOriginal();
        // Over a hole or at an edge there is no floor to strike.
        if (!(radius > 0.0) || !FloorWave.crack(player, middle, radius) || !(damage > 0.0F)) {
            return;
        }
        int before = patch.getCurrentlyAttackTriedEntities().size();
        striking = true;
        try {
            for (LivingEntity other : FloorWave.touched(player, middle, radius)) {
                if (whom.test(other) && BlowTargets.isEnemy(player, other)) {
                    float health = other.getHealth();
                    EpicFightDamageSource source = clip.getEpicFightDamageSource(patch, other, phase);
                    source.attachDamageModifier(ValueModifier.multiplier(damage));
                    FloorWave.hit(patch, source, other, BlowSounds.hit(sounds, HitKind.COMBO));
                    if (other.isAlive() && other.getHealth() < health) {
                        then.accept(other);
                    }
                }
            }
        } finally {
            striking = false;
        }
        FightLog.note(player, "The blow splashes: " + (patch.getCurrentlyAttackTriedEntities().size() - before) + " more touched.");
    }
}
