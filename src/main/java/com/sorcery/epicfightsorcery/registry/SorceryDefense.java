package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.defense.DefensePaths;
import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import com.sorcery.epicfightsorcery.combat.defense.GuardPunish;
import com.sorcery.epicfightsorcery.combat.defense.GuardZone;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.combat.guard.DashRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.effects.sound.FootSounds;
import com.sorcery.epicfightsorcery.energy.skills.QuickLegs;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationEvent.InPeriodEvent;
import yesman.epicfight.api.animation.property.AnimationEvent.InTimeEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.skill.guard.GuardSkill.BlockType;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Block, parry, answer, dash and dodges of the four bare-hand fighting styles: seventeen clips each, two more for
 * Braced and three more for Folding. They took the place of the crossed forearms every style shared, of Epic Fight's sword
 * parries and, with bare hands, of its Step.
 * <p>
 * Registered here and not in {@code SorceryAnimations}, for the reason {@link SorceryStyleHits} gives: only times
 * differ, and a reader should see those together. All numbers are seconds on the clip's own timeline. What the moves
 * do is in {@code combat/defense/StyleDefense}.
 */
public final class SorceryDefense {
    private SorceryDefense() {}

    /**
     * The clips of one style.
     *
     * @param guard   held while the block is up, a loop; drawn over the walk ({@code biped/skill/data/<name>.json})
     * @param recoil  a blocked blow
     * @param parries one for each arm, played in turn
     * @param waves   what is done with a shot on his right, on his left: one arm waves it aside, or Folding gets out of its line to the other side
     * @param secondWaves the same two, for Braced when he has parried it, for Folding when he is still down after the last one; else empty
     * @param answer  the counter after a blow that was parried or dodged
     * @param punish  the quick blow out of the raised guard
     * @param zone    the small sweep out of the raised guard after a blocked blow
     * @param steps   the dash and the dodges; those on the slant without a turn, for when nobody is there
     * @param slants  those on the slant past an enemy: at the end he has turned to him
     */
    public record Clips(AnimationAccessor<StaticAnimation> guard,
                        AnimationAccessor<GuardAnimation> recoil,
                        List<AnimationAccessor<GuardAnimation>> parries,
                        List<AnimationAccessor<GuardAnimation>> waves,
                        List<AnimationAccessor<GuardAnimation>> secondWaves,
                        AnimationAccessor<ComboAttackAnimation> answer,
                        AnimationAccessor<GuardPunish> punish,
                        AnimationAccessor<GuardZone> zone,
                        Map<DefenseMove, AnimationAccessor<DefenseStep>> steps,
                        Map<DefenseMove, AnimationAccessor<DefenseStep>> slants) {

        public AnimationAccessor<DefenseStep> step(DefenseMove move) {
            return this.steps.get(move);
        }

        public AnimationAccessor<DefenseStep> slantTo(DefenseMove move) {
            return this.slants.get(move);
        }

        public AnimationAccessor<GuardAnimation> wave(boolean shotOnTheRight) {
            return this.waves.get(shotOnTheRight ? 0 : 1);
        }

        public AnimationAccessor<GuardAnimation> secondWave(boolean shotOnTheRight) {
            return this.secondWaves.get(shotOnTheRight ? 0 : 1);
        }
    }

    private static final float GUARD_BLEND = 0.15F;
    private static final float RECOIL_BLEND = 0.05F;
    /** Every parry: the forearm is out here, and he stays in that pose like after a blow. */
    private static final float PARRY_STANDS = 0.24F;
    /** The arm has met the blow. When a Punish follows, it begins here. */
    private static final float PARRY_GOES_OVER = 0.10F;
    /** Folding out of the line of a shot: until then he is down on that side. */
    public static final float LOW_UNTIL = 0.30F;
    /**
     * The Zone lands at the same moment for every style, 0.35 seconds after the key with the blend and in Epic Fight's ticks: he has to
     * be out of the block before the next blow of a crowd, half a second after the last one.
     */
    private static final float ZONE_OPENS = 0.29F;
    private static final float ZONE_CLOSES = 0.37F;
    /** Step-in's Zone: blocks ahead of him where his fist goes into the floor, and how wide it cracks there. Only a picture. */
    private static final double FIST_IN_THE_FLOOR = 0.7;
    private static final double SMALLEST_CRACK = 1.0;

    /**
     * Braced pushes his arms out in the recoil at this moment: before the next blow of a crowd can land (half a
     * second after this one) and begin the recoil anew. And he runs with the shoulder ahead between these.
     */
    private static final float SHOVES = 0.36F;
    private static final float BARGES_FROM = 0.02F;
    private static final float BARGES_UNTIL = 0.42F;
    /** Step-in's dash begins in the push-off, with the rear foot still on the floor. In the first tick, not at the key: only then he faces the way he goes. */
    private static final float PUSHES_OFF = 0.02F;

    /** Folding knocks small enemies over from here on. In the first tick, not at the key, for the same reason. */
    private static final float RUNS_FROM = 0.02F;

    /** Folding's dashes end so many blocks before the first one in the way. */
    private static final float STOPS_BEFORE_THE_ENEMY = 1.1F;

    /** Folding's dash round the enemy: the drawing is behind him and faces him again; the view has stayed on him and is there by then. */
    private static final TurnRound.Turn ROUND = new TurnRound.Turn(0.45F, -180.0F, 0.10F, 0.44F);

    /**
     * The dodge on the slant: so many seconds before he is free the body turns to the enemy. More than a tick, or one and the same tick would turn
     * him and let him go, and the body would follow the old view at once. The view is there a moment before he is free.
     */
    private static final float SLANT_TURNS_BEFORE_FREE = 0.06F;
    private static final float SLANT_VIEW_FROM = 0.04F;
    private static final float SLANT_VIEW_BEFORE_FREE = 0.04F;
    /** The same two for the quick one: more of its clip goes by in a tick, at the quickest the test menu gives 0.14 s of it. */
    private static final float QUICK_SLANT_TURNS_BEFORE_FREE = 0.15F;
    private static final float QUICK_SLANT_VIEW_BEFORE_FREE = 0.08F;

    /** The end of the id of a style's quick dash or quick dodge, after the name of the plain one. */
    private static final String QUICK = "_quick";

    private static final Map<FightingStyle, Clips> CLIPS = new EnumMap<>(FightingStyle.class);
    private static final Map<DefenseMove, AnimationAccessor<DefenseStep>> SECOND = new EnumMap<>(DefenseMove.class);
    private static AnimationAccessor<DefenseStep> dashRound;
    private static final Map<DefenseMove, AnimationAccessor<DefenseStep>> ASIDE_AND_AHEAD = new EnumMap<>(DefenseMove.class);
    private static final Map<FightingStyle, AnimationAccessor<DefenseStep>> QUICK_DASH = new EnumMap<>(FightingStyle.class);
    private static final Map<FightingStyle, Map<DefenseMove, AnimationAccessor<DefenseStep>>> QUICK_DODGES = new EnumMap<>(FightingStyle.class);
    private static final Map<FightingStyle, Map<DefenseMove, AnimationAccessor<DefenseStep>>> QUICK_SLANTS = new EnumMap<>(FightingStyle.class);
    /** A style's four clips of the Ricochet: left arm ahead, left arm to the side, then the same of the right one. */
    private static final Map<FightingStyle, List<AnimationAccessor<GuardAnimation>>> SENDS_BACK = new EnumMap<>(FightingStyle.class);
    /** What {@link #put} knows of a style's steps, kept for those that the cursed dash has once more. */
    private static final Map<FightingStyle, Map<DefenseMove, StepParts>> STEP_PARTS = new EnumMap<>(FightingStyle.class);
    private static final Map<FightingStyle, Map<DefenseMove, StepParts>> SLANT_PARTS = new EnumMap<>(FightingStyle.class);

    /**
     * @param file  the step's drawing, without the folder of all clips
     * @param turns degrees by which it turns him to the enemy, as drawn; 0 = it does not
     */
    private record StepParts(String file, float free, float lands, float standOff, float turns) {}

    /** The clips of a style. Filled while mods are constructed, long before a moveset is built. */
    public static Clips of(FightingStyle style) {
        return CLIPS.get(style);
    }

    /** Folding's second dash of a pair when an enemy stands in the way: past him and round, so that it ends behind him, face to him. */
    public static AnimationAccessor<DefenseStep> dashRound() {
        return dashRound;
    }

    /** The other dodge aside of the Brawler, which goes a little forward too, for the test menu. */
    public static AnimationAccessor<DefenseStep> asideAndAhead(DefenseMove move) {
        return ASIDE_AND_AHEAD.get(move);
    }

    /** Called by the mod's one animation builder after every other clip, so that no other clip's id moves. */
    static void buildAsideAndAhead(AnimationBuilder builder) {
        ASIDE_AND_AHEAD.put(DefenseMove.LEFT, builder.nextAccessor("biped/skill/compact_b_slip_l_ahead", clip -> asideAndAhead(clip, DefenseMove.LEFT)));
        ASIDE_AND_AHEAD.put(DefenseMove.RIGHT, builder.nextAccessor("biped/skill/compact_b_slip_r_ahead", clip -> asideAndAhead(clip, DefenseMove.RIGHT)));
    }

    private static DefenseStep asideAndAhead(AnimationAccessor<DefenseStep> clip, DefenseMove move) {
        return step(clip, FightingStyle.STEP_IN, move, STEP_IN_FREE.of(move), STEP_IN_LANDS.of(move), 0.0F,
            () -> SorceryConfig.STYLE.defense(FightingStyle.STEP_IN).blocks(move));
    }

    /** The style's dash with cursed energy ({@code energy/skills/QuickLegs}): the same drawing, farther and faster. */
    public static AnimationAccessor<DefenseStep> quickDash(FightingStyle style) {
        return QUICK_DASH.get(style);
    }

    /**
     * Called by the mod's one animation builder after every other clip, so that no other clip's id moves. Each quick dash has
     * an id of its own and no file of its own: it reads the drawing of the style's dash.
     */
    static void buildQuickDashes(AnimationBuilder builder) {
        STEP_PARTS.keySet().forEach(style -> QUICK_DASH.put(style, onceMore(builder, style, DefenseMove.DASH, QuickLegs::faster, QuickLegs::farther)));
    }

    /** The style's dodge aside or on the slant with cursed energy: the same drawing and the same way, over sooner. */
    public static AnimationAccessor<DefenseStep> quickDodge(FightingStyle style, DefenseMove move) {
        return QUICK_DODGES.get(style).get(move);
    }

    /** The same for the one on the slant past an enemy, which turns him to that one ({@link Clips#slantTo}). */
    public static AnimationAccessor<DefenseStep> quickSlantTo(FightingStyle style, DefenseMove slant) {
        return QUICK_SLANTS.get(style).get(slant);
    }

    /** Called like {@link #buildQuickDashes}, after every other clip. */
    static void buildQuickDodges(AnimationBuilder builder) {
        for (FightingStyle style : STEP_PARTS.keySet()) {
            Map<DefenseMove, AnimationAccessor<DefenseStep>> quick = new EnumMap<>(DefenseMove.class);
            Map<DefenseMove, AnimationAccessor<DefenseStep>> past = new EnumMap<>(DefenseMove.class);
            for (DefenseMove move : DefenseMove.values()) {
                if (move.side() != 0) {
                    quick.put(move, onceMore(builder, style, move, QuickLegs::dodgesFaster, () -> 1.0F));
                }
                if (move.isSlant()) {
                    past.put(move, onceMore(builder, style, move, SLANT_PARTS.get(style).get(move), QuickLegs::dodgesFaster, () -> 1.0F));
                }
            }
            QUICK_DODGES.put(style, quick);
            QUICK_SLANTS.put(style, past);
        }
    }

    private static AnimationAccessor<DefenseStep> onceMore(AnimationBuilder builder, FightingStyle style, DefenseMove move, Supplier<Float> faster, Supplier<Float> farther) {
        return onceMore(builder, style, move, STEP_PARTS.get(style).get(move), faster, farther);
    }

    private static AnimationAccessor<DefenseStep> onceMore(AnimationBuilder builder, FightingStyle style, DefenseMove move, StepParts plain,
                                                           Supplier<Float> faster, Supplier<Float> farther) {
        return builder.nextAccessor(plain.file() + QUICK, clip -> {
            DefenseStep quick = step(clip, style, move, plain.free(), plain.lands(), plain.standOff(), () -> SorceryConfig.STYLE.defense(style).blocks(move) * farther.get())
                .playsFaster(faster);
            if (plain.turns() > 0.0F) {
                turnsToHim(quick, move, plain, QUICK_SLANT_TURNS_BEFORE_FREE, QUICK_SLANT_VIEW_BEFORE_FREE);
            }
            quick.setResourceLocation(EpicFightSorcery.MOD_ID, plain.file());
            return quick;
        });
    }

    /**
     * The parry that sends a shot into an enemy ({@code energy/skills/Ricochet}): the style's own parry, and then his palm drives after it.
     *
     * @param rightArm which arm does it
     * @param aside    the enemy stands out to the side of that arm; else ahead of him
     */
    public static AnimationAccessor<GuardAnimation> sendsBack(FightingStyle style, boolean rightArm, boolean aside) {
        return SENDS_BACK.get(style).get((rightArm ? 2 : 0) + (aside ? 1 : 0));
    }

    /** Called by the mod's one animation builder after every other clip, so that no other clip's id moves. Without the pause of a parry, as every stopped shot. */
    static void buildRicochets(AnimationBuilder builder) {
        for (FightingStyle style : CLIPS.keySet()) {
            String name = "biped/skill/" + SorceryStandardMotions.filePrefix(style) + "_b_return_";
            SENDS_BACK.put(style, List.of(
                builder.nextAccessor(name + "l", clip -> stoppedBlow(clip)), builder.nextAccessor(name + "l_side", clip -> stoppedBlow(clip)),
                builder.nextAccessor(name + "r", clip -> stoppedBlow(clip)), builder.nextAccessor(name + "r_side", clip -> stoppedBlow(clip))));
        }
    }

    /** What Folding does when he dashes or dodges again right after a dash or a dodge, and does not go {@link #dashRound round} anybody. On the slant it is the one aside. */
    public static AnimationAccessor<DefenseStep> second(DefenseMove move) {
        return SECOND.get(move.withoutSlant());
    }

    /** Does this clip take the place of a hit of the series, which goes on after it: the counter or the Zone? Null, "no clip", does not. */
    public static boolean isAnswer(@Nullable ResourceLocation clip) {
        return blowOf(clip).filter(blow -> blow != OrdinaryHit.PUNISH).isPresent();
    }

    /** Which of the blows that stand in no list of a moveset this clip is; empty for every other clip, and for null, "no clip". */
    public static Optional<OrdinaryHit> blowOf(@Nullable ResourceLocation clip) {
        for (Clips clips : CLIPS.values()) {
            if (clips.answer().registryName().equals(clip)) {
                return Optional.of(OrdinaryHit.COUNTER);
            }
            if (clips.punish().registryName().equals(clip)) {
                return Optional.of(OrdinaryHit.PUNISH);
            }
            if (clips.zone().registryName().equals(clip)) {
                return Optional.of(OrdinaryHit.ZONE);
            }
        }
        return Optional.empty();
    }

    /** Is this the name of the Punish of one of the styles? Null, "no clip", is none. */
    public static boolean isPunish(@Nullable ResourceLocation clip) {
        return blowOf(clip).filter(OrdinaryHit.PUNISH::equals).isPresent();
    }

    /** Adds the block of a style to its moveset. The clip for a broken guard stays Epic Fight's ({@code combat/guard/BareHandGuard}). */
    static Moveset.Builder addTo(Moveset.Builder moveset, FightingStyle style) {
        Clips clips = of(style);
        return moveset
            .addLivingMotionModifier(LivingMotions.BLOCK, clips.guard())
            .addGuardAnimations(BlockType.GUARD, clips.recoil())
            .addGuardAnimations(BlockType.ADVANCED_GUARD, clips.parries().get(0), clips.parries().get(1));
    }

    /** Called once, from the mod's one animation builder, after all other clips, so that none of their ids moves. */
    static void build(AnimationBuilder builder) {
        // Shield and answer: the guard stays shut, in the dash and in the dodge, which is one step out of the way.
        put(builder, FightingStyle.DIVERGENT,
            builder.nextAccessor("biped/skill/divergent_fist_b_counter", clip ->
                SorceryStyleHits.answer(clip, FightingStyle.DIVERGENT, 0.500F, 0.600F, 0.660F, SorceryStyleHits.LEFT_FIST)),
            0.095F, 0.640F, SorceryStyleHits.RIGHT_FOOT, new Times(0.40F, 0.36F, 0.36F, 0.38F), new Times(0.33F, 0.17F, 0.17F, 0.20F), 1.1F, 71.0F);
        // Always at the enemy: the dodge aside is a wide step straight to the side, and no dodge breaks the series. The dash is the longest single one.
        put(builder, FightingStyle.STEP_IN,
            builder.nextAccessor("biped/skill/compact_b_counter", clip ->
                SorceryStyleHits.answer(clip, FightingStyle.STEP_IN, 0.460F, 0.560F, 0.620F, SorceryStyleHits.RIGHT_FIST)),
            0.085F, 0.640F, SorceryStyleHits.RIGHT_FIST, STEP_IN_FREE, STEP_IN_LANDS, 1.0F, 71.0F);
        // The rock: a shoulder that goes through a crowd from the first step on.
        put(builder, FightingStyle.BRACED,
            builder.nextAccessor("biped/skill/planted_b_counter", clip ->
                SorceryStyleHits.answer(clip, FightingStyle.BRACED, 0.535F, 0.640F, 0.700F, 0.700F, SorceryStyleHits.BRACED_RIGHT)),
            0.110F, 0.550F, SorceryStyleHits.BRACED_BOTH, new Times(0.49F, 0.41F, 0.41F, 0.42F), new Times(0.40F, 0.20F, 0.20F, 0.21F), 0.0F, 71.0F);
        // Out of reach: aside a low loose skid, and back one long flat leap, after which he nearly falls. Then a second one, below.
        put(builder, FightingStyle.FOLDING,
            builder.nextAccessor("biped/skill/loose_b_counter", clip ->
                SorceryStyleHits.answer(clip, FightingStyle.FOLDING, 0.520F, 0.620F, 0.660F, SorceryStyleHits.RIGHT_FIST)),
            0.095F, 0.640F, SorceryStyleHits.RIGHT_FIST, new Times(0.48F, 0.47F, 0.42F, 0.47F), new Times(0.40F, 0.37F, 0.33F, 0.30F), STOPS_BEFORE_THE_ENEMY, 85.0F);
        dashRound = builder.nextAccessor("biped/skill/loose_b_burst_round", clip -> {
            DefenseStep step = new DefenseStep(clip, FightingStyle.FOLDING, DefenseMove.DASH, 0.48F);
            MoveCoordSetter way = DefensePaths.roundTheFirst();
            step.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way);
            step.addProperty(ActionAnimationProperty.COORD_SET_TICK, way);
            TurnRound.addTo(step, ROUND, DefensePaths::isInTheWay);
            runsDown(step, ROUND.bodyAt());
            return step;
        });
        // The second one of a pair: with the other shoulder ahead, a cartwheel aside, and back over the hands.
        second(builder, DefenseMove.DASH, "biped/skill/loose_b_burst_again", 0.50F, 0.39F);
        second(builder, DefenseMove.LEFT, "biped/skill/loose_b_wheel_l", 0.70F, 0.50F);
        second(builder, DefenseMove.RIGHT, "biped/skill/loose_b_wheel_r", 0.70F, 0.50F);
        second(builder, DefenseMove.BACK, "biped/skill/loose_b_handspring", 0.74F, 0.67F);
    }

    private static void second(AnimationBuilder builder, DefenseMove move, String file, float free, float lands) {
        SECOND.put(move, builder.nextAccessor(file, clip -> step(clip, FightingStyle.FOLDING, move, free, lands,
            STOPS_BEFORE_THE_ENEMY, () -> SorceryConfig.STYLE.secondDodgeBlocks(move).get().floatValue())));
    }

    /** A moment in the dash, in a dodge on the slant, in one aside and in the dodge back. */
    private record Times(float dash, float slant, float aside, float back) {
        private float of(DefenseMove move) {
            return switch (move) {
                case DASH -> dash;
                case SLANT_LEFT, SLANT_RIGHT -> slant;
                case LEFT, RIGHT -> aside;
                case BACK -> back;
            };
        }
    }

    private static final Times STEP_IN_FREE = new Times(0.43F, 0.35F, 0.35F, 0.34F);
    private static final Times STEP_IN_LANDS = new Times(0.35F, 0.18F, 0.18F, 0.19F);

    /**
     * @param punishLands when the fist of the Punish is there
     * @param zoneStands  when he stops after the Zone, on both feet: Step-in is up again by then, Braced stands with his arms open
     * @param zoneLimb    what is drawn to hit in it
     * @param free        from when on he is free again
     * @param lands       the foot that carries him comes down after the way, and that is heard; the other follows
     * @param standOff    blocks between him and the first one in the way when his dash ends; 0 = it goes on through
     * @param slantTurns  degrees by which the dodge on the slant turns him to the enemy, as drawn
     */
    private static void put(AnimationBuilder builder, FightingStyle style, AnimationAccessor<ComboAttackAnimation> answer, float punishLands,
                            float zoneStands, SorceryStyleHits.Limb zoneLimb, Times free, Times lands, float standOff, float slantTurns) {
        String name = "biped/skill/" + SorceryStandardMotions.filePrefix(style) + "_b_";
        Map<DefenseMove, StepParts> parts = new EnumMap<>(DefenseMove.class);
        for (DefenseMove move : DefenseMove.values()) {
            parts.put(move, new StepParts(name + fileOf(move), free.of(move), lands.of(move), standOff, 0.0F));
        }
        STEP_PARTS.put(style, parts);
        Map<DefenseMove, AnimationAccessor<DefenseStep>> steps = new EnumMap<>(DefenseMove.class);
        for (DefenseMove move : DefenseMove.values()) {
            steps.put(move, builder.nextAccessor(name + fileOf(move), clip ->
                step(clip, style, move, free.of(move), lands.of(move), standOff, () -> SorceryConfig.STYLE.defense(style).blocks(move))));
        }
        Map<DefenseMove, AnimationAccessor<DefenseStep>> slants = new EnumMap<>(DefenseMove.class);
        Map<DefenseMove, StepParts> slantParts = new EnumMap<>(DefenseMove.class);
        for (DefenseMove move : List.of(DefenseMove.SLANT_LEFT, DefenseMove.SLANT_RIGHT)) {
            StepParts past = new StepParts(name + (move.side() < 0 ? "slant_l" : "slant_r"), free.of(move), lands.of(move), standOff, slantTurns);
            slantParts.put(move, past);
            slants.put(move, builder.nextAccessor(past.file(), clip -> {
                DefenseStep step = step(clip, style, move, past.free(), past.lands(), standOff, () -> SorceryConfig.STYLE.defense(style).blocks(move));
                turnsToHim(step, move, past, SLANT_TURNS_BEFORE_FREE, SLANT_VIEW_BEFORE_FREE);
                return step;
            }));
        }
        SLANT_PARTS.put(style, slantParts);
        CLIPS.put(style, new Clips(
            builder.nextAccessor(name + "guard", clip -> new StaticAnimation(GUARD_BLEND, true, clip, Armatures.BIPED)),
            builder.nextAccessor(name + "guard_hit", clip -> recoil(clip, style)),
            List.of(builder.nextAccessor(name + "parry_r", clip -> parry(clip)),
                builder.nextAccessor(name + "parry_l", clip -> parry(clip))),
            // Without the pause of a parry: the guard is up again before the next arrow.
            List.of(builder.nextAccessor(name + "wave_r", clip -> stoppedBlow(clip)), builder.nextAccessor(name + "wave_l", clip -> stoppedBlow(clip))),
            switch (style) {
                case BRACED -> List.of(builder.nextAccessor(name + "knock_r", clip -> stoppedBlow(clip)), builder.nextAccessor(name + "knock_l", clip -> stoppedBlow(clip)));
                case FOLDING -> List.of(builder.nextAccessor(name + "wave_over_r", clip -> stoppedBlow(clip)), builder.nextAccessor(name + "wave_over_l", clip -> stoppedBlow(clip)));
                default -> List.of();
            },
            answer, builder.nextAccessor(name + "punish", clip -> new GuardPunish(clip, style, punishLands)),
            builder.nextAccessor(name + "zone", clip -> zone(clip, style, zoneStands, zoneLimb)), steps, slants));
    }

    /** He goes to one side and so turns to the other. The seconds before he is free are those at which the body turns, and by which the view is there. */
    private static void turnsToHim(DefenseStep step, DefenseMove move, StepParts parts, float bodyBefore, float viewBefore) {
        TurnRound.addTo(step, new TurnRound.Turn(parts.free() - bodyBefore, -move.side() * parts.turns(), SLANT_VIEW_FROM, parts.free() - viewBefore));
    }

    private static GuardZone zone(AnimationAccessor<GuardZone> clip, FightingStyle style, float stands, SorceryStyleHits.Limb limb) {
        GuardZone zone = SorceryStyleHits.zone(clip, style, ZONE_OPENS, ZONE_CLOSES, stands, limb);
        return style == FightingStyle.STEP_IN ? HitSplash.cracksTheFloor(zone, ZONE_OPENS, FIST_IN_THE_FLOOR, () -> SMALLEST_CRACK) : zone;
    }

    /** One dash or dodge. {@code blocks} is how far it goes, asked while it plays. */
    private static DefenseStep step(AnimationAccessor<DefenseStep> clip, FightingStyle style, DefenseMove move, float free, float lands,
                                    float standOff, Supplier<Float> blocks) {
        DefenseStep step = new DefenseStep(clip, style, move, free);
        step.addEvents(InTimeEvent.create(lands, Animations.ReusableSources.PLAY_SOUND, AnimationEvent.Side.SERVER)
            .params(FootSounds.land(style)));
        MoveCoordSetter asLong = DefensePaths.asLongAs(blocks);
        MoveCoordSetter way = move != DefenseMove.DASH || standOff <= 0.0F ? asLong
            : style == FightingStyle.FOLDING ? DefensePaths.throughTheSmall(asLong, standOff) : SpecialPaths.stopsInFront(asLong, standOff, other -> true);
        step.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way);
        step.addProperty(ActionAnimationProperty.COORD_SET_TICK, way);
        if (move == DefenseMove.DASH && style == FightingStyle.BRACED) {
            step.addEvents(InPeriodEvent.create(BARGES_FROM, BARGES_UNTIL, (AnimationEvent.E0) (patch, self, params) -> {
                if (patch instanceof ServerPlayerPatch player) {
                    StyleDefense.barge(player);
                }
            }, AnimationEvent.Side.SERVER));
        }
        if (move == DefenseMove.DASH && style == FightingStyle.FOLDING) {
            runsDown(step, free);
        }
        if (move == DefenseMove.DASH && style == FightingStyle.STEP_IN) {
            step.addEvents(InTimeEvent.create(PUSHES_OFF, (AnimationEvent.E0) (patch, self, params) -> {
                if (patch instanceof ServerPlayerPatch player) {
                    StyleDefense.pushesOff(player);
                }
            }, AnimationEvent.Side.SERVER));
        }
        if (move.isDodge() && style == FightingStyle.STEP_IN) {
            step.addProperty(ActionAnimationProperty.RESET_PLAYER_COMBO_COUNTER, false);
        }
        return step;
    }

    /** Folding's dashes: in every tick of the way. */
    private static void runsDown(DefenseStep dash, float until) {
        dash.addEvents(InPeriodEvent.create(RUNS_FROM, until, (AnimationEvent.E0) (patch, self, params) -> {
            if (patch instanceof ServerPlayerPatch player) {
                StyleDefense.runsDown(player, dash);
            }
        }, AnimationEvent.Side.SERVER));
    }

    private static String fileOf(DefenseMove move) {
        return switch (move) {
            case DASH -> "burst";
            case SLANT_LEFT -> "slant_l_alone";
            case SLANT_RIGHT -> "slant_r_alone";
            case LEFT -> "slip_l";
            case RIGHT -> "slip_r";
            case BACK -> "slip_back";
        };
    }

    /**
     * The number after the blend is how long the recoil locks walking and turning. Without it the whole clip locks
     * them, and the recoils of a mob in touch run into each other ({@code DashRules} has the story).
     */
    private static GuardAnimation recoil(AnimationAccessor<GuardAnimation> clip, FightingStyle style) {
        GuardAnimation recoil = stoppedBlow(clip);
        if (style == FightingStyle.BRACED) {
            recoil.addEvents(InTimeEvent.create(SHOVES, (AnimationEvent.E0) (patch, self, params) -> {
                if (patch instanceof ServerPlayerPatch player) {
                    StyleDefense.shove(player);
                }
            }, AnimationEvent.Side.SERVER));
        }
        return recoil;
    }

    /**
     * He may strike back out of it from the first moment on. Epic Fight refuses a punch as long as it locks
     * walking, a quarter of a second with the blend, and in a crowd the next blow comes half a second after this one.
     */
    private static GuardAnimation stoppedBlow(AnimationAccessor<GuardAnimation> clip) {
        GuardAnimation recoil = new GuardAnimation(RECOIL_BLEND, DashRules.GUARD_RECOIL_LOCK_SECONDS, clip, Armatures.BIPED);
        recoil.removeState(EntityState.COMBO_ATTACKS_DOABLE);
        return recoil;
    }

    private static GuardAnimation parry(AnimationAccessor<GuardAnimation> clip) {
        GuardAnimation parry = BlowPause.hold(stoppedBlow(clip),
            DashRules.GUARD_RECOIL_LOCK_SECONDS, PARRY_STANDS, PARRY_STANDS, SorceryConfig.STYLE.hitPauseSeconds::get);
        parry.addEvents(InTimeEvent.create(PARRY_GOES_OVER, (AnimationEvent.E0) (patch, self, params) -> {
            if (patch instanceof ServerPlayerPatch player) {
                StyleDefense.afterTheParry(player);
            }
        }, AnimationEvent.Side.SERVER));
        return parry;
    }
}
