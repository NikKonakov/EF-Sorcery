package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.fist.BlowPauseRules;
import com.sorcery.epicfightsorcery.combat.fist.SeriesEnd;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.weapon.RushBehind;
import com.sorcery.epicfightsorcery.combat.weapon.WeaponKind;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.world.damagesource.StunType;

/**
 * The series of the fighting styles with a weapon the style knows ({@code combat/weapon/OwnWeapons}), and the stance each begins in.
 * <p>
 * The author's rule for every one of them: a hit starts where the one before has ended. So a clip begins in the picture in which the
 * clip before it stands, and the next hit may start only there: with the weapon in the middle of its way it would jump
 * ({@code WeaponSeriesClipsTest}). After the pose each clip leads back into the stance.
 * <p>
 * The numbers in {@link #build} are seconds on the clip's own timeline: the hit window opens and closes, he stands. The window is the
 * time in which the drawn blade goes through the enemy it was drawn for, with a little room. A blade strikes with the box, the sound and the
 * damage of the weapon in the hand; a fist and a foot have the boxes and sounds of the bare-hand styles.
 */
public final class SorceryWeaponHits {
    private SorceryWeaponHits() {}

    /**
     * @param stance he stands so, and the first hit begins there
     * @param combo  the hits of the ground combo, in order
     */
    public record Series(AnimationAccessor<StaticAnimation> stance, List<AnimationAccessor<ComboAttackAnimation>> combo) {}

    private static final Map<FightingStyle, Map<WeaponKind, Series>> SERIES = new EnumMap<>(FightingStyle.class);

    /** The fourth hit of the two daggers in its three parts ({@link RushBehind}): only the first stands in the series. */
    public static AnimationAccessor<ComboAttackAnimation> DAGGERS_RUSH;
    public static AnimationAccessor<RushBehind.Gone> DAGGERS_GONE;
    public static AnimationAccessor<ComboAttackAnimation> DAGGERS_BEHIND;

    /** Seconds the body takes to blend into a hit; a heavy weapon is not where it has to be at once. */
    private static final float BLEND = 0.10F;
    private static final float HEAVY_BLEND = 0.20F;
    private static final float STANCE_BLEND = 0.20F;

    // The attack speed at which a clip plays as drawn. Epic Fight's own numbers for its hits with these weapons; the game's for a mace.
    private static final float SWORD_SPEED = 1.6F;
    private static final float DAGGER_SPEED = 2.4F;
    private static final float LONG_SPEED = 1.2F;
    private static final float GREATSWORD_SPEED = 1.0F;
    private static final float AXE_SPEED = 1.0F;
    private static final float MACE_SPEED = 0.6F;

    /** The butt end of a mace's haft, behind the fist: half widths, then its middle. The blade of a tool hangs below zero. */
    private static final Collider BUTT = new MultiOBBCollider(3, 0.35, 0.35, 0.40, 0.0, 0.0, 0.25);

    /** Empty where the style has no series of its own with that weapon. */
    public static Optional<Series> of(FightingStyle style, WeaponKind kind) {
        return Optional.ofNullable(SERIES.getOrDefault(style, Map.of()).get(kind));
    }

    /** Every hit of every series, and the one behind the enemy, which stands in no series. */
    public static Stream<AnimationAccessor<ComboAttackAnimation>> all() {
        return Stream.concat(SERIES.values().stream().flatMap(weapons -> weapons.values().stream()).flatMap(series -> series.combo().stream()), Stream.of(DAGGERS_BEHIND));
    }

    /** Is this standing clip the stance of a style with a weapon? */
    public static boolean isStance(AssetAccessor<? extends StaticAnimation> idle) {
        return SERIES.values().stream().flatMap(weapons -> weapons.values().stream()).anyMatch(series -> series.stance().equals(idle));
    }

    /** Called once, after every other clip of the mod, so that none of their ids moves. */
    static void build(AnimationBuilder builder) {
        // The left straight with the whole body, a cut in reverse grip, and out of the same turn a kick.
        SERIES.put(FightingStyle.STEP_IN, Map.of(
            WeaponKind.SWORD, new Series(stance(builder, "biped/living/compact_b_sword_idle"), List.of(
                hit(builder, "biped/combat/compact_b_sword_auto_1", clip -> next(clip, SWORD_SPEED, 0.670F, fist(FightingStyle.STEP_IN, 0.290F, 0.390F, 0.670F))),
                hit(builder, "biped/combat/compact_b_sword_auto_2", clip -> next(clip, SWORD_SPEED, 0.680F, blade(0.280F, 0.380F, 0.680F))),
                hit(builder, "biped/combat/compact_b_sword_auto_3", clip -> last(clip, SWORD_SPEED, 0.920F, thrown(foot(FightingStyle.STEP_IN, 0.350F, 0.500F, 0.920F))))))));

        SERIES.put(FightingStyle.BRACED, Map.of(
            // Down from the shoulder into the floor, then he drags the blade out and through the enemy.
            WeaponKind.GREATSWORD, new Series(stance(builder, "biped/living/planted_b_great_idle"), List.of(
                hit(builder, "biped/combat/planted_b_great_auto_1", clip -> next(clip, GREATSWORD_SPEED, 1.320F, blade(0.840F, 0.970F, 1.320F))),
                hit(builder, "biped/combat/planted_b_great_auto_2", clip -> last(clip, GREATSWORD_SPEED, 1.488F, thrown(blade(0.880F, 1.000F, 1.488F)))))),
            // One arm, from the upper right to the lower left; from there level with both hands; from there up under the chin.
            WeaponKind.AXE, new Series(stance(builder, "biped/living/planted_b_axe_idle"), List.of(
                hit(builder, "biped/combat/planted_b_axe_auto_1", clip -> next(clip, AXE_SPEED, 1.040F, blade(0.670F, 0.780F, 1.040F))),
                hit(builder, "biped/combat/planted_b_axe_auto_2", clip -> next(clip, AXE_SPEED, 0.900F, blade(0.540F, 0.650F, 0.900F))),
                hit(builder, "biped/combat/planted_b_axe_auto_3", clip -> last(clip, AXE_SPEED, 0.920F, thrown(blade(0.400F, 0.520F, 0.920F)))))),
            // Level with both hands, a short poke with the butt end, down from above.
            WeaponKind.MACE, new Series(stance(builder, "biped/living/planted_b_mace_idle"), List.of(
                hit(builder, "biped/combat/planted_b_mace_auto_1", clip -> next(clip, MACE_SPEED, 0.980F, blade(0.600F, 0.710F, 0.980F))),
                hit(builder, "biped/combat/planted_b_mace_auto_2", clip -> next(clip, MACE_SPEED, 0.680F, butt(0.470F, 0.600F, 0.680F))),
                hit(builder, "biped/combat/planted_b_mace_auto_3", clip -> last(clip, MACE_SPEED, 1.140F, thrown(blade(0.590F, 0.710F, 1.140F))))))));

        DAGGERS_RUSH = hit(builder, "biped/combat/loose_b_dual_dagger_rush", clip -> new RushBehind.Rush(BLEND, clip)
            .addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, DAGGER_SPEED));
        DAGGERS_GONE = builder.nextAccessor("biped/combat/loose_b_dual_dagger_gone", RushBehind.Gone::new);
        // He drives both in out of the crouch. His view still points away from the enemy, so the body does not follow it before the blow is over.
        DAGGERS_BEHIND = hit(builder, "biped/combat/loose_b_dual_dagger_behind", clip -> last(clip, DAGGER_SPEED, 0.0F, 0.0F, 0.700F,
            strike(0.0F, 0.220F, 0.340F, 0.700F, Float.MAX_VALUE, InteractionHand.MAIN_HAND, held(false), held(true))
                .addProperty(AttackPhaseProperty.STUN_TYPE, StunType.LONG)));
        SERIES.put(FightingStyle.FOLDING, Map.of(
            // Thrust, a cut from the side, a deep thrust with a long step, a cut from above.
            WeaponKind.SPEAR, new Series(stance(builder, "biped/living/loose_b_spear_idle"), List.of(
                hit(builder, "biped/combat/loose_b_spear_auto_1", clip -> next(clip, LONG_SPEED, 0.740F, blade(0.350F, 0.460F, 0.740F))),
                hit(builder, "biped/combat/loose_b_spear_auto_2", clip -> next(clip, LONG_SPEED, 1.033F, blade(0.540F, 0.640F, 1.033F))),
                hit(builder, "biped/combat/loose_b_spear_auto_3", clip -> next(clip, LONG_SPEED, 0.850F, blade(0.480F, 0.590F, 0.850F))),
                hit(builder, "biped/combat/loose_b_spear_auto_4", clip -> last(clip, LONG_SPEED, 1.280F, thrown(blade(0.900F, 1.010F, 1.280F)))))),
            // Up from below, a step to the left and down from there, a thrust; he pulls the blade out and kicks the enemy off it.
            WeaponKind.LONG_BLADE, new Series(stance(builder, "biped/living/loose_b_long_idle"), List.of(
                hit(builder, "biped/combat/loose_b_long_auto_1", clip -> next(clip, LONG_SPEED, 0.700F, blade(0.360F, 0.460F, 0.700F))),
                hit(builder, "biped/combat/loose_b_long_auto_2", clip -> next(clip, LONG_SPEED, 0.720F, blade(0.410F, 0.510F, 0.720F))),
                hit(builder, "biped/combat/loose_b_long_auto_3", clip -> last(clip, LONG_SPEED, 1.200F,
                    strike(0.0F, 0.330F, 0.470F, 0.600F, 0.600F, InteractionHand.MAIN_HAND, held(false)),
                    thrown(foot(0.600F, FightingStyle.FOLDING, 0.750F, 0.900F, 1.200F)))))),
            // The right one, the left one, he kicks the enemy off them, and the kicking foot comes down as the first step of the rush.
            WeaponKind.TWO_DAGGERS, new Series(stance(builder, "biped/living/loose_b_dual_dagger_idle"), List.of(
                hit(builder, "biped/combat/loose_b_dual_dagger_auto_1", clip -> next(clip, DAGGER_SPEED, 0.460F, blade(0.280F, 0.390F, 0.460F))),
                hit(builder, "biped/combat/loose_b_dual_dagger_auto_2", clip -> next(clip, DAGGER_SPEED, 0.320F,
                    strike(0.0F, 0.120F, 0.230F, 0.320F, Float.MAX_VALUE, InteractionHand.OFF_HAND, held(true)))),
                hit(builder, "biped/combat/loose_b_dual_dagger_auto_3", clip -> next(clip, DAGGER_SPEED, 0.646F, 0.350F, foot(FightingStyle.FOLDING, 0.190F, 0.330F, 0.350F)
                    .addProperty(AttackPhaseProperty.STUN_TYPE, StunType.LONG))),
                DAGGERS_RUSH))));
    }

    private static AnimationAccessor<StaticAnimation> stance(AnimationBuilder builder, String id) {
        return builder.nextAccessor(id, clip -> new StaticAnimation(STANCE_BLEND, true, clip, Armatures.BIPED));
    }

    private static AnimationAccessor<ComboAttackAnimation> hit(AnimationBuilder builder, String id,
                                                               Function<AnimationAccessor<ComboAttackAnimation>, ComboAttackAnimation> made) {
        return builder.nextAccessor(id, made);
    }

    /** Any hit but the last: the next one may start when he stands. */
    private static ComboAttackAnimation next(AnimationAccessor<ComboAttackAnimation> clip, float speed, float stands, Phase strike) {
        return next(clip, speed, stands, stands, strike);
    }

    /** The same for a hit that is no pose to stand in when the next one may begin: a kick has to land first. */
    private static ComboAttackAnimation next(AnimationAccessor<ComboAttackAnimation> clip, float speed, float stands, float free, Phase strike) {
        ComboAttackAnimation hit = new ComboAttackAnimation(blend(speed), clip, Armatures.BIPED, strike);
        hit.addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, speed);
        return BlowPause.holdWithWeapon(hit, strike.contact, stands, free, SorceryConfig.STYLE.hitPauseSeconds::get);
    }

    /** The last hit costs him a moment, as with bare hands ({@link SeriesEnd}). */
    private static ComboAttackAnimation last(AnimationAccessor<ComboAttackAnimation> clip, float speed, float stands, Phase... strikes) {
        return last(clip, speed, blend(speed), strikes[strikes.length - 1].contact, stands, strikes);
    }

    private static ComboAttackAnimation last(AnimationAccessor<ComboAttackAnimation> clip, float speed, float blend, float turnsUntil, float stands,
                                             Phase... strikes) {
        SeriesEnd hit = new SeriesEnd(blend, clip, stands, SorceryConfig.STYLE.seriesEndlagSeconds::get, strikes);
        hit.addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, speed);
        return hit.pausesWithWeapon(turnsUntil, stands, SorceryConfig.STYLE.hitPauseSeconds::get);
    }

    private static float blend(float speed) {
        return speed <= GREATSWORD_SPEED ? HEAVY_BLEND : BLEND;
    }

    private static Phase blade(float opens, float closes, float stands) {
        return strike(0.0F, opens, closes, stands, Float.MAX_VALUE, InteractionHand.MAIN_HAND, held(false));
    }

    private static Phase butt(float opens, float closes, float stands) {
        return blunt(strike(0.0F, opens, closes, stands, Float.MAX_VALUE, InteractionHand.MAIN_HAND,
            JointColliderPair.of(Armatures.BIPED.get().toolR, BUTT)), FightingStyle.BRACED, HitKind.COMBO);
    }

    private static Phase fist(FightingStyle style, float opens, float closes, float stands) {
        return blunt(strike(0.0F, opens, closes, stands, Float.MAX_VALUE, InteractionHand.MAIN_HAND,
            SorceryStyleHits.LEFT_FIST.of(Armatures.BIPED.get())), style, HitKind.COMBO);
    }

    private static Phase foot(FightingStyle style, float opens, float closes, float stands) {
        return foot(0.0F, style, opens, closes, stands);
    }

    private static Phase foot(float begins, FightingStyle style, float opens, float closes, float stands) {
        return blunt(strike(begins, opens, closes, stands, Float.MAX_VALUE, InteractionHand.MAIN_HAND,
            SorceryStyleHits.RIGHT_FOOT.of(Armatures.BIPED.get())), style, HitKind.LAST);
    }

    /** The box of the weapon in that hand: Epic Fight puts it in where a clip names none. */
    private static JointColliderPair held(boolean left) {
        return JointColliderPair.of(left ? Armatures.BIPED.get().toolL : Armatures.BIPED.get().toolR, null);
    }

    private static Phase strike(float begins, float opens, float closes, float free, float ends, InteractionHand hand, JointColliderPair... boxes) {
        return new Phase(begins, opens, opens, closes, BlowPauseRules.freeAt(free, free), ends, hand, boxes);
    }

    private static Phase blunt(Phase strike, FightingStyle style, HitKind kind) {
        return strike.addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.HIT_BLUNT)
            .addProperty(AttackPhaseProperty.HIT_SOUND, BlowSounds.hit(style, kind))
            .addProperty(AttackPhaseProperty.SWING_SOUND, BlowSounds.swing(style, kind));
    }

    /** Whoever is met by the end of the series is thrown off his feet. */
    private static Phase thrown(Phase strike) {
        return strike.addProperty(AttackPhaseProperty.STUN_TYPE, StunType.KNOCKDOWN);
    }
}
