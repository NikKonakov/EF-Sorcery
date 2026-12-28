package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.GuardZone;
import com.sorcery.epicfightsorcery.combat.fist.BesideBox;
import com.sorcery.epicfightsorcery.combat.fist.BlowBox;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.fist.BlowPauseRules;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.fist.SeriesEnd;
import com.sorcery.epicfightsorcery.combat.fist.SprintHit;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.rules.WhipAnimation;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.config.StyleConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.PoseModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.api.animation.types.AirSlashAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.model.armature.HumanoidArmature;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * The ordinary hits of the four bare-hand fighting styles: four combo hits, the attack out of a
 * sprint and the attack in the air, 24 clips. They took the
 * place of the three Divergent Fist punches that every style shared, of the three study clips
 * under {@code biped/lab} and of Epic Fight's own fist air attack.
 * <p>
 * Registered here and not in {@code SorceryAnimations}, because within one kind of hit only
 * times and the striking limb differ, and a reader should see those in one table. The numbers in
 * {@link #build} are seconds on the clip's own timeline:
 * <ul>
 *   <li><b>opens, closes</b>: the hit window. It opens one or two pictures before the fist or
 *       foot is fully out.</li>
 *   <li><b>next</b>: from here the next hit may start. Hits 1 to 3 of a ground combo have no such
 *       number, but for Braced's: there it is the moment the window closes, as in Epic Fight's own fist combo. The arm
 *       comes back while the body blends into the next hit. If the next hit had to wait until the arm is
 *       back, the series would stop for a moment after every hit.</li>
 *   <li><b>stands</b>: here the pause of half a second begins: he stands in the struck pose while the player
 *       decides ({@link BlowPause}, the author's rule). For hits 1 to 3 it is the moment the window
 *       closes and is given only where that is no pose to stand in. The other hits have a number of their
 *       own: the limb still out, both feet down. The plain style's side kick is the exception: there the limb is a leg.</li>
 * </ul>
 * A click that comes before "next" is kept until then ({@code combat/fist/KeptClick}).
 * <p>
 * Where each number comes from, and how far each hit reaches, is in {@code docs/content/animations.md}.
 * <p>
 * A name that ends in {@code _follow} is a hit drawn a second time, so that the body goes with the
 * blow. Hits that a style had before are in
 * {@code docs/archive/unused-moves}.
 * <p>
 * No clip lifts the player. Epic Fight switches that off for combo and sprint hits by itself;
 * for air hits it has to be done here (see {@link #air}).
 * <p>
 * {@code SorceryMovesets} (plain style) and {@code SorceryFightingStyles} (the three character
 * styles) put these lists into movesets.
 */
public final class SorceryStyleHits {
    private SorceryStyleHits() {}

    /**
     * One style's six hits.
     *
     * @param combo  the four hits of the ground combo, in order
     * @param sprint the attack out of a sprint; Epic Fight calls it "dash attack"
     * @param air    the attack in the air
     */
    public record Hits(List<AnimationAccessor<ComboAttackAnimation>> combo,
                       AnimationAccessor<DashAttackAnimation> sprint,
                       AnimationAccessor<AirSlashAnimation> air) {
        /**
         * The six in the order Epic Fight reads them. It goes by position: the last entry is the
         * air attack, the one before it the sprint attack, everything earlier the ground combo.
         */
        @SuppressWarnings({"unchecked", "rawtypes"}) // Java cannot create an array of a generic type.
        public AnimationAccessor<? extends AttackAnimation>[] inEpicFightsOrder() {
            AnimationAccessor[] all = new AnimationAccessor[this.combo.size() + 2];
            for (int hit = 0; hit < this.combo.size(); hit++) {
                all[hit] = this.combo.get(hit);
            }
            all[this.combo.size()] = this.sprint;
            all[this.combo.size() + 1] = this.air;
            return all;
        }

        /** What kind of hit this clip is, by its place here; empty when it is none of the six. */
        Optional<HitKind> kindOf(AnimationAccessor<?> clip) {
            if (clip.registryName().equals(this.sprint.registryName())) {
                return Optional.of(HitKind.SPRINT);
            }
            if (clip.registryName().equals(this.air.registryName())) {
                return Optional.of(HitKind.AIR);
            }
            for (int hit = 0; hit < this.combo.size(); hit++) {
                if (clip.registryName().equals(this.combo.get(hit).registryName())) {
                    return Optional.of(hit == this.combo.size() - 1 ? HitKind.LAST : HitKind.COMBO);
                }
            }
            return Optional.empty();
        }
    }

    /**
     * Seconds the body takes to blend into a combo hit, the number of the old punches and of Epic
     * Fight's fists. Hits 2 to 4 begin in the pose in which the arm of the hit before them is back, so
     * the blend is the way back. No part of the body moves faster in it than in Epic Fight's fist combo.
     */
    private static final float COMBO_BLEND = 0.08F;
    /** The same for the other two. The numbers are those of Epic Fight's own fist sprint and air attack. */
    private static final float SPRINT_BLEND = 0.06F;
    private static final float AIR_BLEND = 0.1F;

    /** From here on a sprinting player cannot turn any more: the number of the old dash punch. */
    private static final float SPRINT_COMMITS = 0.1F;

    /**
     * Epic Fight's fist box (0.8 blocks wide), moved from the knee to the foot. A leg's joint is the
     * knee, and the foot is 0.39 blocks further along the shin, the joint's own y axis. A box on the
     * knee would cut a kick's reach by about 0.3 blocks. Three boxes along the way of one tick, as
     * with the fist.
     */
    private static final BlowBox.Shape FOOT = BlowBox.Shape.of(3, new Vec3(0.4, 0.4, 0.4), new Vec3(0.0, 0.3, 0.0));
    /** Epic Fight's fist box itself. */
    private static final BlowBox.Shape FIST = BlowBox.Shape.cube(ColliderPreset.FIST, 3, 0.4);

    /**
     * Braced's fist: half as wide again as Epic Fight's in every direction, 1.2 blocks instead of 0.8, and
     * a little further out over the knuckles (he is slow, so his hits have to
     * reach). Standing in place such a hit reaches about 2.1 blocks ahead and well to both sides, and
     * nobody behind his back. A wall still stops it: Epic Fight asks whether the player sees the target.
     */
    private static final BlowBox.Shape BRACED_FIST = BlowBox.Shape.of(3, new Vec3(0.6, 0.6, 0.6), new Vec3(0.0, -0.1, 0.0));
    /** How many more enemies one swing of Braced hurts than the one Epic Fight allows a bare hand. */
    private static final float BRACED_EXTRA_TARGETS = 1.0F;
    /** The same for the wide swing of the plain style: three in all, one at each side and one in front. */
    private static final float SWING_EXTRA_TARGETS = 2.0F;

    private static final Map<FightingStyle, Hits> HITS = new EnumMap<>(FightingStyle.class);

    /** Braced's ram met nobody, not even late: a roll over the shoulder. */
    public static AnimationAccessor<MissAnimation> RAM_MISS;
    /**
     * Before that he "drags himself on": two heavy steps in which he fights for his balance and can still meet
     * somebody. It begins in the picture in which the ram's hit window closes and ends in it, so what follows the ram follows this too.
     */
    public static AnimationAccessor<DashAttackAnimation> RAM_DRAG;
    /** Epic Fight's stagger, exactly as long as the stun: whoever that late blow meets, the shoulder shove or the side sweep. Only the push moves him. */
    public static AnimationAccessor<WhipAnimation> SHAKEN;
    /** Whom the side sweep shoves aside for the next hit: he whips that way as after a hook, and the push takes him there. */
    public static AnimationAccessor<WhipAnimation> WHIRLED_TO_HIS_LEFT;
    /** Whom the blows after the Brawler's knee have met, from above and from below: the pictures of the Powerhouse's series on the spot. */
    public static AnimationAccessor<WhipAnimation> DRIVEN_TO_HIS_KNEES;
    public static AnimationAccessor<WhipAnimation> HEAD_THROWN_BACK;
    public static AnimationAccessor<WhipAnimation> WHIRLED_TO_HIS_RIGHT;
    /** Ids without a file of their own: Epic Fight's stagger, and the pictures of {@link #whips} without their half block. */
    private static final String SHAKEN_ID = "biped/skill/shaken";
    private static final String WHIRLED_TO_HIS_LEFT_ID = "biped/skill/whirled_left";
    private static final String DRIVEN_TO_HIS_KNEES_ID = "biped/skill/driven_to_his_knees";
    private static final String HEAD_THROWN_BACK_ID = "biped/skill/head_thrown_back";
    private static final String WHIRLED_TO_HIS_RIGHT_ID = "biped/skill/whirled_right";
    /** Blocks of that drag, and between him and the enemy's middle when the elbow is at him. */
    private static final float DRAG_BLOCKS = 1.88F;
    private static final float DRAG_STAND_OFF = 1.0F;

    /** What the four hits of Braced's series do to a human's body, in their order. */
    private static List<AnimationAccessor<WhipAnimation>> whips = List.of();
    /** Seconds in the first three of those clips until which the drawing takes him along. */
    private static final float WHIP_MOVES = 0.35F;

    /** The six hits of a style. Filled while mods are constructed, long before a moveset is built. */
    public static Hits of(FightingStyle style) {
        return HITS.get(style);
    }

    /** Which part of the body strikes. Asked when a clip is made, because the body is not loaded before that. */
    @FunctionalInterface
    interface Limb {
        JointColliderPair[] of(HumanoidArmature body);
    }

    static final Limb LEFT_FIST = body -> strikers(BlowBox.on(body.toolL, FIST));
    static final Limb RIGHT_FIST = body -> strikers(BlowBox.on(body.toolR, FIST));
    private static final Limb BRACED_LEFT = body -> strikers(BlowBox.on(body.toolL, BRACED_FIST));
    static final Limb BRACED_RIGHT = body -> strikers(BlowBox.on(body.toolR, BRACED_FIST));
    static final Limb BRACED_BOTH = body -> strikers(
        BlowBox.on(body.toolR, BRACED_FIST), BlowBox.on(body.toolL, BRACED_FIST));
    private static final Limb LEFT_ELBOW = body -> strikers(BlowBox.on(body.elbowL, FIST));
    /** Fist and elbow, so that somebody who stands close to him is met too. */
    private static final Limb LEFT_FOREARM = body -> strikers(
        BlowBox.on(body.toolL, FIST), BlowBox.on(body.elbowL, FIST));
    /** The side kick goes straight ahead. The box on the knee meets who stands so close that the foot is past him. */
    private static final Limb SIDE_KICK = body -> strikers(
        BlowBox.on(body.legL, FOOT), BlowBox.on(body.legL, FIST));
    /** Blocks between him and the middle of whoever stands in the way of that kick's step: the knee and the foot both meet him there. */
    private static final float SIDE_KICK_STAND_OFF = 0.80F;
    /** The right fist from above comes down right of the middle: the second box meets who stands a little to the left. */
    private static final Limb RIGHT_FIST_AND_BESIDE = body -> strikers(BlowBox.on(body.toolR, FIST),
        new BesideBox(body.rootJoint, new Vec3(0.0, 0.55, 0.40), new Vec3(0.0, 0.95, -0.75), () -> SorceryConfig.STYLE.foldingMeetsBeside.get()));
    /** Blocks between the Trickster and somebody ahead or a little beside him when his steps end there: all four hits meet him from there. */
    private static final float FOLDING_STAND_OFF = 0.80F;
    /** Blocks beside his line up to which a target stands in the way of his body: then his way is Epic Fight's own. */
    private static final double STRAIGHT_AHEAD = 0.3;
    static final Limb RIGHT_FOOT = body -> strikers(BlowBox.on(body.legR, FOOT));
    private static final Limb BOTH_FEET = body -> strikers(BlowBox.on(body.legR, FOOT), BlowBox.on(body.legL, FOOT));
    /**
     * He throws all of himself behind the knee, so whoever is in front of his body is met too, from the floor up to the chest: the knee
     * alone passed over everything lower than a child (the author: "it is often hard to hit the enemy with it"). At the root
     * the box stands upright and turns with him: half widths, then its middle, to the side, up and, below zero, ahead. A larger one grows no deeper into the floor.
     */
    private static final BlowBox.Shape BEHIND_THE_KNEE = BlowBox.Shape.of(3, new Vec3(1.05, 0.75, 0.75), new Vec3(0.0, 0.80, -0.60)).standing();
    /** Somebody so many blocks beside his way is met by that box; he stops at him. */
    private static final double KNEE_MEETS_BESIDE = 1.2;
    /** The joint of a leg is the knee, so here the plain box sits right. */
    private static final Limb RIGHT_KNEE = body -> strikers(
        BlowBox.on(body.legR, FIST), BlowBox.on(body.rootJoint, BEHIND_THE_KNEE));

    private static JointColliderPair[] strikers(JointColliderPair... pairs) {
        return pairs;
    }

    /** Called once, from the mod's one animation builder, after the stances, so none of their ids moves. */
    static void build(AnimationBuilder builder) {
        // Plain style: every defence loads the next hit.
        HITS.put(FightingStyle.DIVERGENT, new Hits(List.of(
            // The author's series: left straight, right straight, a wide swing of the left forearm
            // through everybody in front of him, a side kick. He stands in it on one leg, the other one level.
            builder.nextAccessor("biped/combat/divergent_fist_b_series_1", clip -> series(clip, 0.170F, 0.260F, LEFT_FIST)),
            builder.nextAccessor("biped/combat/divergent_fist_b_series_2", clip -> series(clip, 0.150F, 0.260F, RIGHT_FIST)),
            builder.nextAccessor("biped/combat/divergent_fist_b_series_3", clip -> through(series(clip, 0.140F, 0.290F, LEFT_FOREARM), SWING_EXTRA_TARGETS)),
            builder.nextAccessor("biped/combat/divergent_fist_b_series_4",
                clip -> endsInFront(last(clip, 0.235F, 0.345F, 0.450F, 0.450F, SIDE_KICK), 0.235F, SIDE_KICK_STAND_OFF))),
            // Ducks behind his fists over one long bound, then a low lunge carries the lead straight.
            builder.nextAccessor("biped/combat/divergent_fist_b_dash_charge", clip -> sprintCharge(clip, FightingStyle.DIVERGENT,
                0.590F, 0.640F, 0.710F, 0.860F, 1.000F, LEFT_FIST, 1.20F, 0.60F, new RunUp.Later(3.3F, 0.270F, 0.58F), new RunUp.Later(3.9F, 0.190F, 0.70F),
                new RunUp.Later(4.6F, 0.120F, 0.82F))),
            // Arches back, then a straight downward.
            builder.nextAccessor("biped/combat/divergent_fist_b_air", clip -> air(clip, 0.275F, 0.370F, 0.400F, 0.600F, RIGHT_FIST))));

        // Step-in, the files' "compact": every hit is also a step into the enemy.
        HITS.put(FightingStyle.STEP_IN, new Hits(List.of(
            // Lunging straight, cross, hook across the ribs, a heavy blow to the body, which bends the enemy.
            builder.nextAccessor("biped/combat/compact_b_auto_1", clip -> series(clip, 0.133F, 0.230F, LEFT_FIST)),
            builder.nextAccessor("biped/combat/compact_b_auto_2", clip -> series(clip, 0.107F, 0.203F, RIGHT_FIST)),
            builder.nextAccessor("biped/combat/compact_b_auto_3", clip -> series(clip, 0.127F, 0.223F, LEFT_FIST)),
            builder.nextAccessor("biped/combat/compact_b_auto_4", clip -> last(clip, 0.158F, 0.272F, 0.395F, 0.350F, RIGHT_FIST))),
            // One long bound, down on the left foot, and off it at once into a second one with the straight in the air.
            // He lands on the front foot, the fist still in.
            builder.nextAccessor("biped/combat/compact_b_dash_charge", clip -> sprintCharge(clip, FightingStyle.STEP_IN,
                0.590F, 0.640F, 0.710F, 0.860F, 1.020F, RIGHT_FIST, 1.20F, 0.60F, new RunUp.Later(3.3F, 0.270F, 0.58F), new RunUp.Later(3.9F, 0.190F, 0.70F),
                new RunUp.Later(4.6F, 0.120F, 0.82F))),
            // Knees up, a cross aimed at the ground in front.
            builder.nextAccessor("biped/combat/compact_b_air", clip -> air(clip, 0.275F, 0.370F, 0.440F, 0.600F, RIGHT_FIST))));

        // Braced, the files' "planted": wide and heavy, the whole body behind each hit. His fists have bigger
        // boxes than anybody else's; the ram out of a sprint does not yet.
        HITS.put(FightingStyle.BRACED, new Hits(List.of(
            // Body hook, wide sweep across the chest, rising forearm to the chin, a hop that falls into the fist.
            // The fist goes on through the enemy after the window has closed, and only from there does the next hit begin: a
            // series that cut that away was seen to brake in front of him (the author: "no impact is felt").
            builder.nextAccessor("biped/combat/planted_b_auto_1", clip -> wide(combo(clip, 0.345F, 0.430F, 0.520F, 0.520F, BRACED_LEFT))),
            builder.nextAccessor("biped/combat/planted_b_auto_2", clip -> wide(combo(clip, 0.225F, 0.310F, 0.410F, 0.410F, BRACED_RIGHT))),
            builder.nextAccessor("biped/combat/planted_b_auto_3_follow", clip -> wide(combo(clip, 0.235F, 0.330F, 0.430F, 0.430F, BRACED_LEFT))),
            builder.nextAccessor("biped/combat/planted_b_auto_4", clip -> wide(last(clip, 0.370F, 0.460F, 0.750F, 0.750F, BRACED_RIGHT)))),
            // A ram with shoulder and elbow, drawn as one charge from the run on. With nobody there he goes on in afterTheRam.
            // One stride of the run and no small steps before the blow.
            builder.nextAccessor("biped/combat/planted_b_dash_charge", clip -> sprintCharge(clip, FightingStyle.BRACED,
                0.390F, 0.440F, 0.510F, 0.640F, 0.740F, LEFT_ELBOW, 1.10F, 0.67F, new RunUp.Later(2.45F, 0.270F, 0.400F), new RunUp.Later(3.1F, 0.150F, 0.667F))
                .costsABlock(SorceryConfig.STYLE.bracedRamBlockDamage).missesInto(SorceryStyleHits::afterTheRam)),
            // A hammer with both fists side by side. The floor cracks where they come down.
            builder.nextAccessor("biped/combat/planted_b_air", clip ->
                HitSplash.cracksTheFloor(wide(air(clip, 0.360F, 0.450F, 0.550F, 0.650F, BRACED_BOTH)), 0.450F, 0.85))));

        // Folding, the files' "chase": one turn of the body runs through
        // all four hits, and every hit that lands leads into a leap (combat/special/ChaseRules). So nobody falls:
        // Epic Fight counts a hit on somebody who lies on the floor as blocked.
        HITS.put(FightingStyle.FOLDING, new Hits(List.of(
            // Hook in a long step, straight leg out of the turn, fist from above, both heels over the hands.
            // After the kick the pause begins when the foot is back on the floor.
            builder.nextAccessor("biped/combat/chase_b_auto_1", clip -> stopsBeside(series(clip, 0.180F, 0.250F, LEFT_FIST), 0.180F)),
            builder.nextAccessor("biped/combat/chase_b_auto_2", clip -> stopsBeside(series(clip, 0.283F, 0.367F, 0.540F, RIGHT_FOOT), 0.283F)),
            builder.nextAccessor("biped/combat/chase_b_auto_3", clip -> stopsBeside(series(clip, 0.180F, 0.260F, RIGHT_FIST_AND_BESIDE), 0.180F)),
            builder.nextAccessor("biped/combat/chase_b_auto_4", clip -> stopsBeside(last(clip, 0.267F, 0.367F, 0.599F, 0.599F, BOTH_FEET), 0.267F))),
            // Drops low at the end of one long bound, leaps, and pulls both arms down as the knee comes up.
            builder.nextAccessor("biped/combat/chase_b_dash_charge", clip -> staggers(sprintCharge(clip, FightingStyle.FOLDING,
                0.590F, 0.640F, 0.710F, 0.860F, 1.060F, RIGHT_KNEE, 0.72F, 0.60F, new RunUp.Later(2.8F, 0.270F, 0.58F), new RunUp.Later(3.4F, 0.190F, 0.70F),
                new RunUp.Later(4.1F, 0.120F, 0.82F)).steersUntil(0.500F))),
            // Tips over to the left, the right leg comes round from the right. Seen from behind it stands out
            // of the body, which the two soles of the first drawing did not.
            builder.nextAccessor("biped/combat/chase_b_air", clip -> staggers(air(clip, 0.233F, 0.367F, 0.700F, 0.420F, RIGHT_FOOT)))));
    }

    /** Called once, after every other clip of the mod, so that none of their ids moves. */
    static void buildEndings(AnimationBuilder builder) {
        // Goes on from the picture in which the ram's hit window closes, or that of the drag after it. He is over his shoulder and
        // on his feet at 1.00; the clip moves all the time.
        RAM_MISS = builder.nextAccessor("biped/combat/planted_b_dash_charge_miss", clip -> {
            float caught = 1.000F;
            PhaseClock.Moments drawn = new PhaseClock.Moments(PhaseClock.Start.AT_ONCE, 0.0F, 0.0F, 0.0F, caught, 1.020F, true);
            return new MissAnimation(clip, caught, true, patch -> {
                float endlag = SorceryConfig.STYLE.bracedRamMissSeconds.get().floatValue();
                return new PhaseClock(drawn, new PhaseClock.Lengths(0.0F, 0.0F, endlag, endlag, endlag), BlowOutcome.MISSED,
                    SorceryConfig.STYLE.hitPauseSeconds.get().floatValue());
            }).addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        });
        // Over the fist and half a block to his left, head first to his right, head back, onto his knees. After the last one the
        // push of the series takes him away.
        whips = List.of(
            builder.nextAccessor("biped/skill/whip_left", clip -> new WhipAnimation(clip, WHIP_MOVES)),
            builder.nextAccessor("biped/skill/whip_right", clip -> new WhipAnimation(clip, WHIP_MOVES)),
            builder.nextAccessor("biped/skill/whip_up", clip -> new WhipAnimation(clip, WHIP_MOVES)),
            builder.nextAccessor("biped/skill/whip_down", clip -> new WhipAnimation(clip, 0.0F)));
        RAM_DRAG = builder.nextAccessor("biped/combat/planted_b_dash_charge_drag", SorceryStyleHits::drag);
        SHAKEN = builder.nextAccessor(SHAKEN_ID, clip -> new WhipAnimation(clip, 0.0F).slowerInALongStun()
            .setResourceLocation(Animations.BIPED_HIT_LONG.registryName().getNamespace(), Animations.BIPED_HIT_LONG.registryName().getPath()));
        WHIRLED_TO_HIS_LEFT = builder.nextAccessor(WHIRLED_TO_HIS_LEFT_ID, clip -> new WhipAnimation(clip, 0.0F)
            .setResourceLocation(EpicFightSorcery.MOD_ID, "biped/skill/whip_left"));
        WHIRLED_TO_HIS_RIGHT = builder.nextAccessor(WHIRLED_TO_HIS_RIGHT_ID, clip -> new WhipAnimation(clip, 0.0F)
            .setResourceLocation(EpicFightSorcery.MOD_ID, "biped/skill/whip_right"));
        DRIVEN_TO_HIS_KNEES = builder.nextAccessor(DRIVEN_TO_HIS_KNEES_ID, clip -> new WhipAnimation(clip, 0.0F)
            .setResourceLocation(EpicFightSorcery.MOD_ID, "biped/skill/whip_down"));
        HEAD_THROWN_BACK = builder.nextAccessor(HEAD_THROWN_BACK_ID, clip -> new WhipAnimation(clip, 0.0F)
            .setResourceLocation(EpicFightSorcery.MOD_ID, "biped/skill/whip_up"));
    }

    /** A hit that begins in the middle of another one: no blend, no wind-up, and the elbow is out from its first picture on. */
    private static SprintHit drag(AnimationAccessor<DashAttackAnimation> clip) {
        float closes = 0.500F;
        float stands = 0.630F;
        SprintHit hit = new SprintHit(0.0F, clip, stands, 0.730F, () -> 0.0F, strike(0.0F, 0.0F, closes, stands, stands + PhasedClip.A_MOMENT, LEFT_ELBOW));
        hit.goes(new RunUp(() -> RunUp.SPRINT, () -> DRAG_BLOCKS, DRAG_BLOCKS, DRAG_STAND_OFF, 0.0F, 0.0F, List.of()).stayingAtHim())
            .costsABlock(SorceryConfig.STYLE.bracedRamLateBlockDamage).missesInto(patch -> Optional.of(RAM_MISS));
        hit.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        // As the ram before it, or the chest would jump up between the two.
        hit.addProperty(StaticAnimationProperty.POSE_MODIFIER, LOOKS_DOWN);
        // The stun is FightingStyleEffects', not that of every hit out of a sprint.
        hit.addProperty(AttackPhaseProperty.STUN_TYPE, StunType.NONE);
        hit.addProperty(AttackPhaseProperty.HIT_SOUND, BlowSounds.hit(FightingStyle.BRACED, HitKind.COMBO));
        hit.addProperty(AttackPhaseProperty.SWING_SOUND, BlowSounds.swing(FightingStyle.BRACED, HitKind.COMBO));
        damageFromTheProfile(hit);
        return hit;
    }

    /** Braced's ram met nobody. With room ahead he drags himself on; a wall or an edge ends it at once. Off with the roll. */
    private static Optional<? extends AnimationAccessor<? extends StaticAnimation>> afterTheRam(ServerPlayerPatch patch) {
        if (!(SorceryConfig.STYLE.bracedRamMissSeconds.get() > 0.0)) {
            return Optional.empty();
        }
        AnimationAccessor<? extends StaticAnimation> next =
            SpecialPaths.canGoOn(patch.getOriginal(), patch.getYRot(), DRAG_BLOCKS, DRAG_STAND_OFF) ? RAM_DRAG : RAM_MISS;
        return Optional.of(next);
    }

    /** Is this the clip in which the ram may still meet somebody? */
    public static boolean isLateRam(@Nullable AssetAccessor<? extends StaticAnimation> clip) {
        return clip != null && RAM_DRAG.registryName().equals(clip.registryName());
    }

    /** Which way this hit takes the body of whoever it meets; empty = he only flinches. Only Braced's series is that wide. */
    public static Optional<AnimationAccessor<WhipAnimation>> whipOf(@Nullable AssetAccessor<? extends StaticAnimation> clip) {
        List<AnimationAccessor<ComboAttackAnimation>> series = of(FightingStyle.BRACED).combo();
        for (int hit = 0; clip != null && hit < series.size(); hit++) {
            if (series.get(hit).registryName().equals(clip.registryName())) {
                return Optional.of(whips.get(hit));
            }
        }
        return Optional.empty();
    }

    /** Is this a hit of a style's ground combo? By name: Epic Fight may hand out more than one accessor object for one clip. */
    public static boolean isGroundHit(AssetAccessor<? extends StaticAnimation> clip) {
        for (Hits hits : HITS.values()) {
            for (AnimationAccessor<ComboAttackAnimation> hit : hits.combo()) {
                if (hit.registryName().equals(clip.registryName())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Is this the last hit of a style's ground combo? By name, as above. */
    public static boolean endsASeries(AssetAccessor<? extends StaticAnimation> clip) {
        return HITS.values().stream().anyMatch(hits -> hits.combo().getLast().registryName().equals(clip.registryName()));
    }

    /** One of the first three hits of a ground combo. The next one may start as soon as the window closes. */
    private static ComboAttackAnimation series(AnimationAccessor<ComboAttackAnimation> clip, float opens, float closes, Limb limb) {
        return combo(clip, opens, closes, closes, closes, limb);
    }

    /** The same for a hit that is no pose to stand in when the window closes: a kick has to land first. */
    private static ComboAttackAnimation series(AnimationAccessor<ComboAttackAnimation> clip, float opens, float closes, float stands, Limb limb) {
        return combo(clip, opens, closes, stands, closes, limb);
    }

    /**
     * The last hit of a ground combo. It ends the series, and that costs him a moment ({@link SeriesEnd}).
     *
     * @param next what the next punch would have to wait for without that: a moment of its own, a short rest
     */
    private static ComboAttackAnimation last(AnimationAccessor<ComboAttackAnimation> clip, float opens, float closes, float stands, float next, Limb limb) {
        SeriesEnd hit = new SeriesEnd(COMBO_BLEND, clip, stands, SorceryConfig.STYLE.seriesEndlagSeconds::get, strike(opens, opens, closes, stands, next, limb));
        struck(hit);
        return sounding(clip, hit.pauses(next, SorceryConfig.STYLE.hitPauseSeconds::get));
    }

    /**
     * For a hit with a long step. Aimed at somebody the step ends in front of him, as Epic Fight shortens the way of every attack. With nobody
     * under the crosshair it went on as drawn, through whoever stood right at him: the side kick of the plain style goes 1.4 blocks, and it landed
     * behind a silverfish or a child at his feet. Now such a step ends in front of the first one in the way, like the lunge of a special.
     *
     * @param until    seconds in the clip when the hit window opens
     * @param standOff blocks between the player and that one's middle then
     */
    private static ComboAttackAnimation endsInFront(ComboAttackAnimation hit, float until, float standOff) {
        MoveCoordSetter unaimed = SpecialPaths.endsInFront(until, standOff);
        return goes(hit, (self, patch, sheet) -> (patch.getTarget() == null ? unaimed : MoveCoordFunctions.TRACE_TARGET_DISTANCE).set(self, patch, sheet));
    }

    /**
     * The steps of the Trickster's series go up to 1.2 blocks. Past an enemy a little beside his line they carried him on,
     * and the third and fourth hit struck the air. Now they end beside that one, as {@link #endsInFront} does it, if he is not further aside than the setting says.
     * Epic Fight keeps whom he has looked at as his target for a while, also when that one is no longer ahead: then its own way goes past him too.
     */
    private static ComboAttackAnimation stopsBeside(ComboAttackAnimation hit, float until) {
        MoveCoordSetter beside = SpecialPaths.endsBeside(until, FOLDING_STAND_OFF, () -> SorceryConfig.STYLE.foldingMeetsBeside.get());
        return goes(hit, (self, patch, sheet) -> {
            LivingEntity target = patch.getTarget();
            boolean straightAhead = target != null && SpecialPaths.aside(patch.getOriginal(), patch.getYRot(), target) <= STRAIGHT_AHEAD;
            (straightAhead || target != null && !(SorceryConfig.STYLE.foldingMeetsBeside.get() > 0.0) ? MoveCoordFunctions.TRACE_TARGET_DISTANCE : beside).set(self, patch, sheet);
        });
    }

    private static ComboAttackAnimation goes(ComboAttackAnimation hit, MoveCoordSetter way) {
        hit.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way);
        hit.addProperty(ActionAnimationProperty.COORD_SET_TICK, way);
        return hit;
    }

    /** Any other hit of a ground combo. */
    private static ComboAttackAnimation combo(AnimationAccessor<ComboAttackAnimation> clip, float opens, float closes, float stands, float next, Limb limb) {
        return sounding(clip, pause(struck(new ComboAttackAnimation(COMBO_BLEND, clip, Armatures.BIPED, strike(opens, opens, closes, stands, next, limb))),
            closes, stands, next));
    }

    /**
     * Gives a hit the sounds of its style ({@link BlowSounds}), by its place in {@link #HITS}. A clip is made long
     * after the table is filled. One that stands in no moveset is not in it and keeps Epic Fight's sounds.
     */
    private static <A extends AttackAnimation> A sounding(AnimationAccessor<A> clip, A hit) {
        HITS.forEach((style, hits) -> hits.kindOf(clip).ifPresent(kind -> {
            hit.addProperty(AttackPhaseProperty.HIT_SOUND, BlowSounds.hit(style, kind));
            hit.addProperty(AttackPhaseProperty.SWING_SOUND, BlowSounds.swing(style, kind));
        }));
        return hit;
    }

    /**
     * The answer after a block, a parry or a dodge ({@link SorceryDefense}): a hit like those of the ground combo, with
     * its pause, that stands in no list. The series goes on after it where it was.
     * <p>
     * It stands in no moveset, so {@link #sounding} does not find it: it is given the sounds of its style here, those
     * of the last hit of a series.
     */
    static ComboAttackAnimation answer(AnimationAccessor<ComboAttackAnimation> clip, FightingStyle style, float opens, float closes, float stands, Limb limb) {
        return answer(clip, style, opens, closes, stands, closes, limb);
    }

    /** The same for one that goes on through the enemy after its window has closed: only then does the next hit begin. */
    static ComboAttackAnimation answer(AnimationAccessor<ComboAttackAnimation> clip, FightingStyle style, float opens, float closes, float stands,
                                       float next, Limb limb) {
        ComboAttackAnimation answer = combo(clip, opens, closes, stands, next, limb);
        answer.addProperty(ActionAnimationProperty.RESET_PLAYER_COMBO_COUNTER, false);
        answer.addProperty(AttackPhaseProperty.HIT_SOUND, BlowSounds.hit(style, HitKind.LAST));
        answer.addProperty(AttackPhaseProperty.SWING_SOUND, BlowSounds.swing(style, HitKind.LAST));
        return answer;
    }

    /**
     * The Zone out of a block ({@link SorceryDefense}). It strikes, sounds and stands like {@link #answer}, only that it meets everybody
     * around him ({@link GuardZone}). One that is a single shock has its own sound: Epic Fight plays the swing once, when the window opens,
     * and that is the moment it lands. Then each enemy only gets a light hit, so that a crowd does not drown it.
     */
    static GuardZone zone(AnimationAccessor<GuardZone> clip, FightingStyle style, float opens, float closes, float stands, Limb limb) {
        GuardZone zone = new GuardZone(clip, opens, closes, stands, limb.of(Armatures.BIPED.get()));
        struck(zone);
        zone.addProperty(AttackPhaseProperty.PARTICLE, SorceryParticles.DRAWN_BLOW);
        Optional<SoundEvent> shock = BlowSounds.ofTheZone(style);
        zone.addProperty(AttackPhaseProperty.HIT_SOUND, BlowSounds.hit(style, shock.isPresent() ? HitKind.COMBO : HitKind.LAST));
        zone.addProperty(AttackPhaseProperty.SWING_SOUND, shock.orElseGet(() -> BlowSounds.swing(style, HitKind.LAST)));
        return pause(zone, closes, stands, closes);
    }

    /** The pause after the blow. The same length for every hit of every style. */
    private static <A extends AttackAnimation> A pause(A hit, float turnsUntil, float stands, float next) {
        return BlowPause.hold(hit, turnsUntil, stands, next, SorceryConfig.STYLE.hitPauseSeconds::get);
    }

    /**
     * What every hit of the ground combo does. Impact, stun and particle are those of the punches it
     * replaces. It follows attack speed and has no speed of its own: the one speed rule of the
     * styles, {@code combat/fist/FightingStyleRules.followsAttackSpeed}.
     */
    private static ComboAttackAnimation struck(ComboAttackAnimation hit) {
        hit.phases[0].addProperty(AttackPhaseProperty.IMPACT_MODIFIER, ValueModifier.multiplier(SorceryAnimations.COMBO_IMPACT_MULTIPLIER))
            .addProperty(AttackPhaseProperty.STUN_TYPE, StunType.HOLD);
        hit.addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, SorceryAnimations.BARE_HAND_ATTACK_SPEED);
        return hit;
    }

    /** A swing of Braced goes on through the first enemy into a second one beside him. */
    private static <A extends AttackAnimation> A wide(A hit) {
        return through(hit, BRACED_EXTRA_TARGETS);
    }

    /** A swing that goes on through the first enemy and hurts so many more than the one Epic Fight allows a bare hand. */
    private static <A extends AttackAnimation> A through(A hit, float extraTargets) {
        hit.addProperty(AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(extraTargets));
        return hit;
    }

    /**
     * The hit out of a sprint, drawn as one charge ({@link RunUp}): he runs on from the click, and with somebody near the clip
     * begins later. It stuns whom it meets where he stands (thrown on his back he could not be hit, and "the combo
     * cannot go on"; {@code combat/rules/HoldStun} gives the stun its length), and attack speed does not change it. How long the wind-up lasts and how far he goes are
     * settings of the style, {@code style.<name>.sprint}; the rest after it is the same for all ({@link SprintHit}).
     *
     * @param arrives     the moment the limb is drawn to arrive
     * @param standOff    blocks between the player and the enemy's middle then
     * @param drawnBlocks how far the clip goes in the hit window
     */
    private static SprintHit sprintCharge(AnimationAccessor<DashAttackAnimation> clip, FightingStyle style, float opens, float arrives, float closes,
                                          float stands, float next, Limb limb, float standOff, float drawnBlocks, RunUp.Later... later) {
        StyleConfig.SprintKeys wanted = SorceryConfig.STYLE.sprintOf(style);
        SprintHit hit = sprintAsDrawn(clip, () -> wanted.windUp().get().floatValue(), opens, closes, stands, next, limb);
        RunUp run = new RunUp(() -> RunUp.SPRINT * wanted.longer(), () -> drawnBlocks * wanted.longer(), drawnBlocks, standOff, arrives, arrives, List.of(later));
        // The ram is still drawn with even steps, the others with one long stride.
        RunUp longStrides = style == FightingStyle.BRACED ? run : run.quickening();
        hit.goes(style == FightingStyle.FOLDING ? longStrides.lookingAside(KNEE_MEETS_BESIDE) : longStrides);
        hit.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return hit;
    }

    /**
     * The chest follows the player's look as in the series, by Epic Fight's own rule, but only downwards: a fist out of a run
     * passed over a silverfish, however he looked at it. A look up changes nothing, the clip is drawn for an enemy of his
     * height. A limb that does not hang at the chest, the Trickster's knee, stays where it is drawn.
     */
    private static final PoseModifier LOOKS_DOWN = (playing, body, patch, time, partialTicks) -> {
        // Epic Fight counts a look down as a pitch below zero.
        if (patch.getAttackDirectionPitch(partialTicks) < 0.0F) {
            Animations.ReusableSources.COMBO_ATTACK_DIRECTION_MODIFIER.modify(playing, body, patch, time, partialTicks);
        }
    };

    private static SprintHit sprintAsDrawn(AnimationAccessor<DashAttackAnimation> clip, Supplier<Float> windUp, float opens, float closes,
                                           float stands, float next, Limb limb) {
        SprintHit hit = new SprintHit(SPRINT_BLEND, clip, stands, next, windUp, strike(SPRINT_COMMITS, opens, closes, stands, stands + PhasedClip.A_MOMENT, limb)
            .addProperty(AttackPhaseProperty.STUN_TYPE, StunType.HOLD));
        hit.addProperty(StaticAnimationProperty.POSE_MODIFIER, LOOKS_DOWN);
        damageFromTheProfile(hit);
        sounding(clip, hit);
        return hit;
    }

    /** After such a hit the enemy stays on his feet, bent over, one block further back: Epic Fight's long stagger. */
    private static <A extends AttackAnimation> A staggers(A hit) {
        hit.addProperty(AttackPhaseProperty.STUN_TYPE, StunType.LONG);
        return hit;
    }

    /**
     * The attack in the air. {@code AirSlashAnimation} brings Epic Fight's rules for it: half as sensitive to attack
     * speed. Its half again of the damage is a number of the balance profile here.
     * <p>
     * It also turns {@code MOVE_VERTICAL} on, which moves the player up whenever the hips rise in
     * the clip, for example when he stands up from the landing. Jump and fall are the game's here,
     * so it is turned off again.
     */
    private static AirSlashAnimation air(AnimationAccessor<AirSlashAnimation> clip, float opens, float closes, float stands, float next, Limb limb) {
        AirSlashAnimation hit = new AirSlashAnimation(AIR_BLEND, clip, Armatures.BIPED, strike(opens, opens, closes, stands, next, limb));
        hit.addProperty(ActionAnimationProperty.MOVE_VERTICAL, false);
        hit.addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, SorceryAnimations.BARE_HAND_ATTACK_SPEED);
        // The chest follows the player's look up and down. The short constructors of Epic Fight's class do the same.
        hit.addProperty(StaticAnimationProperty.POSE_MODIFIER, Animations.ReusableSources.COMBO_ATTACK_DIRECTION_MODIFIER);
        damageFromTheProfile(hit);
        return sounding(clip, pause(hit, opens, stands, next));
    }

    /**
     * Epic Fight's classes for the attack out of a sprint and the one in the air multiply the damage by 1.1 and by 1.5.
     * All damage of the mod is a config value, so that is taken off again here:
     * {@code combat/fist/OrdinaryHit} holds both as start values and {@code combat/fist/FightingStyleEffects} puts in what the config
     * says. A clip that stands in no moveset (the old hits of Folding, by command only) deals one plain punch.
     */
    private static void damageFromTheProfile(AttackAnimation hit) {
        hit.addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.0F));
    }

    /**
     * The one strike of a clip. It counts for the main hand also with the left fist: a Sorcerer's
     * bare hands are one weapon, and it sits in the main hand.
     *
     * @param commits from here on the player cannot turn. A combo hit ignores it: Epic Fight lets
     *                the player turn there until the window closes
     */
    private static Phase strike(float commits, float opens, float closes, float stands, float next, Limb limb) {
        return new Phase(0.0F, commits, opens, closes, BlowPauseRules.freeAt(stands, next), Float.MAX_VALUE, InteractionHand.MAIN_HAND, limb.of(Armatures.BIPED.get()))
            .addProperty(AttackPhaseProperty.PARTICLE, SorceryParticles.DRAWN_BLOW)
            .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get());
    }
}
