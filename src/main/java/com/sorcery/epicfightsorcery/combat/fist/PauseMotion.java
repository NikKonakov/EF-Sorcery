package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;

/**
 * How a fighting style moves in the pause after a blow ({@link BlowPause}): the weight arrives after the fist, the
 * knees give, and he gathers himself for what comes next. The author's pick ("more life in every
 * animation"): until then only the chest breathed, and he stood like a statue for half of a series.
 * <p>
 * Nothing is drawn for it. The movement goes along one line, from the stance through the struck pose: a little
 * further than the pose at first, then a part of the way back. So it fits every blow, and a new clip needs
 * nothing but its {@link BlowPause#hold}. The struck fist hardly takes part, it stays out.
 * <p>
 * All of it depends on how long he has been standing and on nothing else, so every computer that shows him comes
 * to the same picture. Plain Java, tested by {@code PauseMotionTest}; {@link BodySettles} puts it on a body.
 *
 * @param overshoots how much further than drawn hips and chest go on, 0.1 = a tenth of the way from the stance
 * @param within     seconds in which they get there; they are back after three times that
 * @param gathers    the part of the way back to the stance he has gone at the end
 * @param from       seconds: here he begins to gather
 * @param until      seconds: here he is done
 * @param sinks      how far the knees give, about, in blocks
 * @param spring     seconds of one swing down and up
 * @param calms      seconds in which the swing dies away to a third
 * @param leans      degrees the chest leans on with the blow
 * @param breathes   degrees of a breath
 * @param rises      blocks the hips come up again until he is done. Above 0 he has just landed: the knees give once more, a little,
 *                   as the last of the landing, and at most one foot steps
 */
public record PauseMotion(float overshoots, float within, float gathers, float from, float until,
                          float sinks, float spring, float calms, float leans, float breathes, float rises) {

    /** Like most: the hips end at the height of the pose. */
    private PauseMotion(float overshoots, float within, float gathers, float from, float until,
                        float sinks, float spring, float calms, float leans, float breathes) {
        this(overshoots, within, gathers, from, until, sinks, spring, calms, leans, breathes, 0.0F);
    }

    /** The hips lead, the chest follows after so many seconds, then head and free arm. */
    private static final float CHEST_FOLLOWS = 0.03F;
    private static final float ARM_FOLLOWS = 0.05F;
    /** The arm that struck goes back only this part of what the rest of the body does: the blow has to be read. */
    private static final float STRUCK_ARM = 0.2F;
    /** The other one goes with the body. */
    private static final float FREE_ARM = 1.0F;
    /** The knees do not give all at once: a straight leg would snap. */
    private static final float KNEES_GIVE_WITHIN = 0.12F;
    private static final float LONGEST_BREATH = 1.8F;
    /** Seconds of the one step out of a landing ({@link #rises}). */
    private static final float STEPS_FROM = 0.14F;
    private static final float STEPS_UNTIL = 0.42F;

    /** Brawler: a quick spring, and he is ready for the next step before anybody else. */
    private static final PauseMotion STEP_IN = new PauseMotion(0.12F, 0.07F, 0.32F, 0.15F, 0.44F, 0.115F, 0.36F, 0.26F, 3.0F, 1.2F);
    /** Powerhouse: resolve. He sinks deep into the blow and stays in it, as if the place were his; he hardly goes back. */
    private static final PauseMotion BRACED = new PauseMotion(0.15F, 0.16F, 0.08F, 0.30F, 0.60F, 0.135F, 1.30F, 0.50F, 4.0F, 3.5F);
    /** The plain style: short and economical, the guard closes at once. */
    private static final PauseMotion DIVERGENT = new PauseMotion(0.05F, 0.07F, 0.30F, 0.09F, 0.34F, 0.055F, 0.48F, 0.24F, 2.5F, 1.5F);
    /** Trickster: the turn runs on and swings out loosely. */
    private static final PauseMotion FOLDING = new PauseMotion(0.17F, 0.12F, 0.26F, 0.20F, 0.55F, 0.080F, 0.62F, 0.50F, 3.0F, 2.0F);

    /**
     * Trickster, landed after a leap that has hit: what is left of the fall goes into his knees, and out of it he comes up, once and without a halt,
     * for as long as the pose lasts. Nothing swings out.
     */
    static final PauseMotion LANDS = new PauseMotion(0.0F, 0.12F, 0.45F, 0.05F, 0.85F, 0.03F, 0.0F, 0.0F, 0.0F, 1.0F, 0.07F);

    public static PauseMotion of(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> DIVERGENT;
            case STEP_IN -> STEP_IN;
            case BRACED -> BRACED;
            case FOLDING -> FOLDING;
        };
    }

    /**
     * Whose blow is this? By the file's name, as everywhere in the mod's clips; a new clip has its style's name and
     * needs no entry here. A name that says nothing gets the plain style's movement.
     *
     * @param path for example {@code biped/combat/compact_b_auto_1}
     */
    public static FightingStyle styleOf(String path) {
        String file = path.substring(path.lastIndexOf('/') + 1);
        if (file.startsWith("compact")) {
            return FightingStyle.STEP_IN;
        }
        if (file.startsWith("planted")) {
            return FightingStyle.BRACED;
        }
        return file.startsWith("chase") || file.startsWith("loose") ? FightingStyle.FOLDING : FightingStyle.DIVERGENT;
    }

    /** From 0 to 1, starting and ending without a jerk. */
    private static float ease(float seconds, float from, float until) {
        float u = Math.min(1.0F, Math.max(0.0F, (seconds - from) / (until - from)));
        return u * u * u * (u * (6.0F * u - 15.0F) + 10.0F);
    }

    /** 0, up to 1, back to 0. */
    private float swing(float seconds) {
        return ease(seconds, 0.0F, this.within) * (1.0F - ease(seconds, this.within * 0.8F, this.within * 3.0F));
    }

    private float towardsTheStance(float seconds, float letsGo) {
        return this.gathers * ease(seconds, this.from, this.until) - this.overshoots * swing(seconds) * letsGo;
    }

    /**
     * The part of the way to the stance the hips have gone. Below 0: further into the blow than drawn.
     *
     * @param stood  real seconds he has been standing
     * @param letsGo 1 in the pause, then down to 0 on the way back. What he has gathered he keeps: it is a part of
     *               the way back, whatever the clip shows by then, so he never turns twice
     */
    public float hips(float stood, float letsGo) {
        return towardsTheStance(stood, letsGo);
    }

    public float chest(float stood, float letsGo) {
        return towardsTheStance(stood - CHEST_FOLLOWS, letsGo);
    }

    public float freeArm(float stood) {
        return Math.min(1.0F, FREE_ARM * this.gathers * ease(stood - ARM_FOLLOWS, this.from, this.until));
    }

    public float struckArm(float stood) {
        return STRUCK_ARM * this.gathers * ease(stood, this.from, this.until);
    }

    /** The part of the way the feet have gone, and how high one of them is on it: 0 at both ends, 1 in the middle. */
    public float step(float stood) {
        return this.gathers * onTheWay(stood);
    }

    public float foot(float stood) {
        float way = onTheWay(stood);
        return 4.0F * way * (1.0F - way);
    }

    /** Out of a landing it is one quick step, and it does not take as long as he comes up. */
    private float onTheWay(float stood) {
        return this.rises > 0.0F ? ease(stood, STEPS_FROM, STEPS_UNTIL) : ease(stood, this.from + 0.02F, this.until);
    }

    /** Blocks the hips are lower than drawn (above 0) or higher. */
    public float sink(float stood) {
        if (this.rises > 0.0F) {
            return this.sinks * swing(stood);
        }
        return stood <= 0.0F ? 0.0F
            : (float) (ease(stood, 0.0F, KNEES_GIVE_WITHIN) * this.sinks * Math.sin(2.0 * Math.PI * stood / this.spring) * Math.exp(-stood / this.calms));
    }

    /** Blocks he has come up by out of a landing. */
    public float rises(float stood) {
        return this.rises * ease(stood, this.from, this.until);
    }

    /** From 0 to 1, as the knees give: from then on no leg is straight, however it is drawn. */
    public float softKnees(float stood) {
        return ease(stood, 0.0F, KNEES_GIVE_WITHIN);
    }

    /** Degrees the chest leans on, forward. Breathing in raises it. */
    public float lean(float stood) {
        float breath = this.breathes * (float) Math.sin(2.0 * Math.PI * Math.max(0.0F, stood - this.within) / LONGEST_BREATH);
        return this.leans * ease(stood, 0.0F, this.within * 1.3F) * (1.0F - 0.6F * ease(stood, this.from, this.until)) - breath;
    }
}
