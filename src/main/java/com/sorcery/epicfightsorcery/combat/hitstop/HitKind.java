package com.sorcery.epicfightsorcery.combat.hitstop;

/**
 * What kind of hit landed, from the lightest to the heaviest. The kind decides how long both
 * fighters are held on screen ({@link HitStopRules}).
 * <p>
 * It is the kind of hit and not its damage on purpose: the damage numbers change with the
 * balance profile, the fighting style, armor and the config, and a fourth punch has to feel
 * heavier than a first one with all of them.
 */
public enum HitKind {
    /** A mob's blow reached the player. */
    TAKEN("hit taken"),
    /** A hit of the ground combo that is not its last one. */
    COMBO("combo hit"),
    /** The attack out of a sprint. */
    SPRINT("sprint attack"),
    /** The attack in the air. */
    AIR("air attack"),
    /** The last hit of the ground combo. */
    LAST("last combo hit"),
    /** The second impact of Divergent Fist. Only the target is held: the player may be in the middle of another punch. */
    SECOND_IMPACT("second impact"),
    /** The timed hit of the step Mastery: the energy lands with the fist ({@code combat/divergent/TimedHit}). Both fighters are held. */
    TIMED("timed hit"),
    /** A special move of the mod: its last blow, the ones before it count as combo hits. */
    SPECIAL("special move"),
    /**
     * A special that puts all its weight into one blow ({@code combat/special/SpecialHit.isHeavy}). The enemy folds over before
     * he is held, and shudders; the attacker's clip waits as well ({@code combat/special/HeavyImpact}).
     */
    HEAVY("heavy special"),
    /** The same for the strongest blow of all, Final Blow. */
    HEAVIEST("the heaviest special"),
    /** A Black Flash, the top of the scale ({@code combat/special/BlackFlash}). It waits as a heavy special does, whichever move delivers it. It looks like {@code client/fx/BlackFlashPicture}. */
    BLACK_FLASH("Black Flash");

    private final String words;

    HitKind(String words) {
        this.words = words;
    }

    /** The name a tester reads on the test panel and in the fight log's file. */
    public String words() {
        return words;
    }
}
