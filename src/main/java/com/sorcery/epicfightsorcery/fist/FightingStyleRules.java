package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.Optional;

/**
 * The rules of the bare-hand fighting styles, as plain Java with no Minecraft in it, so they are
 * proven by {@code FightingStyleRulesTest} without a running game (like {@code ce/CeModel}).
 * <p>
 * A style is four things:
 * <ol>
 *   <li><b>Moves.</b> Each style has its own four hits on the ground, its own attack out of a
 *       sprint and its own attack in the air ({@code registry/SorceryStyleHits}), and its own
 *       stance, walk and run ({@code SorceryFightingStyles.living}).</li>
 *   <li><b>Numbers.</b> Three multipliers from the config, the two for damage from the balance profile
 *       ({@link Modifiers}): how fast the fists swing, how hard a fist hit is, and how hard the
 *       technique's second impact is. They are what makes a style good at one thing and worse
 *       at another, and they are first guesses for the author to change.</li>
 *   <li><b>The last hit of the ground combo</b> ({@link Finisher}): how long it stuns and how
 *       far it pushes the target. This is what the author asked the styles to differ in on
 *       2026-12-21: one style stays glued to the enemy, another sends it flying.</li>
 *   <li><b>One speed rule for every style's clips</b> ({@link #followsAttackSpeed}), so that a
 *       style's attack-speed number means the same for every hit of its combo.</li>
 * </ol>
 * A style only shapes a Sorcerer's bare hands. With a weapon in hand, and for a Human, nothing
 * here applies.
 */
public final class FightingStyleRules {
    private FightingStyleRules() {}

    /**
     * The ground combo of every style has four hits. No rule needs the number: they read a combo by
     * position ({@link #finisherIndex}). The tests hold the styles to it.
     */
    public static final int GROUND_COMBO_HITS = 4;

    /**
     * The three multipliers of one style. 1 changes nothing. A value that is not a positive,
     * finite number (a broken config) counts as 1.
     *
     * @param attackSpeed  on the attack speed of the bare hands. Only clips that follow attack
     *                     speed change: the hits of the ground combo, and the air attack by half
     * @param fistDamage   on the whole damage of a bare-fist hit: the fist, Reinforcement's bonus
     *                     and what a charged Focus adds
     * @param impactDamage on the damage of the technique's second impact
     */
    public record Modifiers(float attackSpeed, float fistDamage, float impactDamage) {
        /** Changes nothing. */
        public static final Modifiers PLAIN = new Modifiers(1.0F, 1.0F, 1.0F);

        public Modifiers {
            attackSpeed = usable(attackSpeed);
            fistDamage = usable(fistDamage);
            impactDamage = usable(impactDamage);
        }

        /** True when all three are 1: nothing to apply. */
        public boolean isPlain() {
            return attackSpeed == 1.0F && fistDamage == 1.0F && impactDamage == 1.0F;
        }

        private static float usable(float multiplier) {
            // The comparison is false for NaN, which then also ends as 1.
            return multiplier > 0.0F && !Float.isInfinite(multiplier) ? multiplier : 1.0F;
        }
    }

    /**
     * The style a player fights in right now, or empty when no style applies.
     *
     * @param usesDivergentFist the player's bare hands use the Divergent Fist moveset (a Sorcerer)
     * @param chosen            the saved style; null counts as the default style
     */
    public static Optional<FightingStyle> inUse(boolean usesDivergentFist, FightingStyle chosen) {
        if (!usesDivergentFist) {
            return Optional.empty();
        }
        return Optional.of(chosen != null ? chosen : FightingStyle.DEFAULT);
    }

    /** The bare hands' attack speed in this style. Never negative. */
    public static float attackSpeed(float base, Modifiers modifiers) {
        return Math.max(0.0F, base) * modifiers.attackSpeed();
    }

    /** The damage of the technique's second impact in this style. Never negative. */
    public static float impactDamage(float base, Modifiers modifiers) {
        return Math.max(0.0F, base) * modifiers.impactDamage();
    }

    // =====================================================================
    // The last hit of the ground combo
    // =====================================================================

    /** Epic Fight never pushes harder than this, so neither does a finisher. */
    public static final float MAX_PUSH_STRENGTH = 5.0F;

    /**
     * Each tick a mob sliding over ordinary ground keeps this share of its speed: the block's
     * slipperiness 0.6 times the air drag 0.91, both vanilla numbers. Ice is more slippery, so
     * a push carries further there.
     */
    public static final float GROUND_SLIDE_KEEP = 0.6F * 0.91F;

    /** Epic Fight scales every push by this weight divided by the target's weight; a zombie weighs this much. */
    public static final float REFERENCE_WEIGHT = 40.0F;

    /**
     * What the last hit of a style's ground combo does to the target, from the config section
     * {@code style}. A value that is not a number, or is negative, counts as 0.
     *
     * @param stunSeconds     how long the target can do nothing. 0 = this style sets no stun of
     *                        its own and the clip's own Epic Fight stun stays (about a third of a
     *                        second for today's punches)
     * @param knockbackBlocks how far the target is pushed away, in blocks, on flat ordinary
     *                        ground and for a target that weighs what a zombie weighs. 0 = no push
     */
    public record Finisher(float stunSeconds, float knockbackBlocks) {
        /** Leaves the last hit as the clip has it. */
        public static final Finisher NONE = new Finisher(0.0F, 0.0F);

        public Finisher {
            stunSeconds = usable(stunSeconds);
            knockbackBlocks = usable(knockbackBlocks);
        }

        /** True when the style sets its own stun for the last hit. */
        public boolean stuns() {
            return stunSeconds > 0.0F;
        }

        /** True when the last hit pushes the target. */
        public boolean pushes() {
            return knockbackBlocks > 0.0F;
        }

        /** True when there is nothing to apply. */
        public boolean isNone() {
            return !stuns() && !pushes();
        }

        private static float usable(float value) {
            // The comparison is false for NaN, which then also ends as 0.
            return value > 0.0F && !Float.isInfinite(value) ? value : 0.0F;
        }
    }

    /**
     * The place of the last ground hit in a weapon's combo list, counted from 0, or -1 when the
     * list has no ground hit. Epic Fight reads the list by position: the last entry is the air
     * attack, the one before it the dash attack, everything earlier the ground combo. So this is
     * the third entry from the end, however long the ground combo is (three hits until
     * 2026-12-23, four since).
     */
    public static int finisherIndex(int comboListSize) {
        return comboListSize >= 3 ? comboListSize - 3 : -1;
    }

    /**
     * Does the last hit of this style's series bend the enemy over, where the others only make him flinch? Itadori's heavy blow
     * to the body does (the author, Dec 25): the uppercut that may follow takes him from there.
     */
    public static boolean lastHitBends(FightingStyle style) {
        return style == FightingStyle.STEP_IN;
    }

    /**
     * The push strength to hand to Epic Fight so that a target slides about {@code blocks}
     * blocks. Epic Fight has no "push this many blocks"; it has a strength, which is the speed
     * in blocks per tick the target starts with. The target then slides over the ground and
     * loses a fixed share of its speed every tick ({@link #GROUND_SLIDE_KEEP}), so the whole
     * slide is strength / (1 - keep), a little over twice the strength.
     * <p>
     * Like every Epic Fight push, it is scaled by the target's weight (twice its maximum health
     * unless a datapack says otherwise): something lighter than a zombie goes further, something
     * heavier less far. The target's knockback resistance is taken off by Epic Fight afterwards.
     * <p>
     * This is worked out from vanilla's movement numbers, not measured in a running game.
     *
     * @param blocks       the distance for a zombie-weight target on flat ordinary ground
     * @param targetWeight Epic Fight's weight of the target; not positive = a zombie's weight
     */
    public static float pushStrength(float blocks, float targetWeight) {
        if (!(blocks > 0.0F) || Float.isInfinite(blocks)) {
            return 0.0F;
        }
        float weight = targetWeight > 0.0F && !Float.isInfinite(targetWeight) ? targetWeight : REFERENCE_WEIGHT;
        float strength = blocks * (1.0F - GROUND_SLIDE_KEEP) * (REFERENCE_WEIGHT / weight);
        return Math.min(strength, MAX_PUSH_STRENGTH);
    }

    /**
     * The weight a push counts with, so that nobody flies more than {@code mostTimes} as far as a zombie. Epic Fight's own rule sends a small slime,
     * a twentieth of a zombie's weight, twenty times as far, out of the fight and out of sight. Whoever is heavier keeps his weight.
     *
     * @param mostTimes not under 1
     */
    public static float weightForAPush(float weight, float mostTimes) {
        return Math.max(weight > 0.0F ? weight : REFERENCE_WEIGHT, REFERENCE_WEIGHT / Math.max(1.0F, mostTimes));
    }

    /** Nobody is thrown up faster than this, in blocks per tick: about 60 blocks high. */
    private static final double MAX_LIFT_SPEED = 4.0;
    /** Whoever flies keeps this share of the speed up or down in every tick, a vanilla number. */
    private static final double AIR_KEEP = 0.98;

    /**
     * The speed upward, in blocks per tick, with which somebody rises {@code blocks} blocks. Every tick he moves, then
     * gravity and the air slow him down, as vanilla does it.
     *
     * @param gravity blocks per tick he loses in each tick, 0.08 for most. Whoever has none is not thrown up at all: he
     *                would not come down again
     */
    public static double liftSpeed(float blocks, double gravity) {
        if (!(blocks > 0.0F) || !(gravity > 0.0)) {
            return 0.0;
        }
        double tooLow = 0.0;
        double enough = MAX_LIFT_SPEED;
        for (int halving = 0; halving < 20; halving++) {
            double middle = (tooLow + enough) / 2.0;
            double rises = 0.0;
            for (double speed = middle; speed > 0.0 && rises < blocks; speed = (speed - gravity) * AIR_KEEP) {
                rises += speed;
            }
            if (rises < blocks) {
                tooLow = middle;
            } else {
                enough = middle;
            }
        }
        return enough;
    }

    // =====================================================================
    // One speed rule for the clips of every style
    // =====================================================================

    /** What a place in a weapon's combo list is for. */
    public enum HitSlot {
        /** A hit of the ground combo. */
        GROUND,
        /** The attack out of a sprint. */
        DASH,
        /** The attack in the air. */
        AIR
    }

    /**
     * What the entry at {@code index} of a combo list of {@code comboListSize} entries is for.
     * A list with fewer than two entries, or an index outside it, has no slot: null.
     */
    public static HitSlot slotOf(int index, int comboListSize) {
        if (comboListSize < 2 || index < 0 || index >= comboListSize) {
            return null;
        }
        if (index == comboListSize - 1) {
            return HitSlot.AIR;
        }
        return index == comboListSize - 2 ? HitSlot.DASH : HitSlot.GROUND;
    }

    /**
     * The one speed rule (settled 2026-12-21, before the styles had clips of their own):
     * <b>every hit of the ground combo follows the attack speed of the bare hands.</b>
     * <p>
     * Why: a style has an attack-speed number. If one hit of its combo ignored it, a fast style
     * would stumble on that hit and a slow style would rush it, and the combo would lose the one
     * rhythm the author asked for. The dash attack and the air attack are single committed moves
     * and are treated as Epic Fight treats its own: its fist dash plays at a fixed speed, its fist
     * air attack follows attack speed by half.
     * <p>
     * In Epic Fight's terms a ground hit is registered with {@code BASIS_ATTACK_SPEED} (the bare
     * hands' 4.0) and without a {@code PLAY_SPEED_MODIFIER} of its own. A GameTest holds every
     * style's ground hits to this.
     */
    public static boolean followsAttackSpeed(HitSlot slot) {
        return slot == HitSlot.GROUND;
    }

    /**
     * Does a clip keep the speed rule in its slot? Only ground hits can break it.
     *
     * @param hasBasisAttackSpeed the clip is registered with a basis attack speed, which makes
     *                            Epic Fight scale it with the attacker's attack speed
     * @param hasOwnPlaySpeed     the clip is registered with a play speed of its own, which
     *                            replaces the attack speed
     */
    public static boolean keepsSpeedRule(HitSlot slot, boolean hasBasisAttackSpeed, boolean hasOwnPlaySpeed) {
        if (!followsAttackSpeed(slot)) {
            return true;
        }
        return hasBasisAttackSpeed && !hasOwnPlaySpeed;
    }
}
