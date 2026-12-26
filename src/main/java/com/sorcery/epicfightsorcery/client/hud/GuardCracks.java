package com.sorcery.epicfightsorcery.client.hud;

/**
 * How near the guard is to being broken (the author, Dec 26: real cracks, and at the end the sign itself falls apart).
 * In Epic Fight every blow stopped in a row costs more stamina than the one before, by a "penalty" that grows by the
 * same amount each time. The guard breaks on the blow that can no longer be paid.
 * <p>
 * The client is told the penalty and the stamina, but not how hard an enemy hits. So the last blow is the measure:
 * what it took, for its penalty, says what the next one will take. A stronger enemy breaks the guard sooner than the
 * cracks say.
 * <p>
 * Plain arithmetic on the time it is given, so a unit test can play a fight through it.
 */
final class GuardCracks {

    /** The steps of the picture: whole, one crack, a net of cracks, the next blow may break it. */
    static final int WHOLE = 0;
    static final int LAST = 3;
    /** Tunes how many blows are still left when the first crack comes, and when the net comes. */
    static final int FIRST_CRACK = 4;
    static final int NET = 2;

    /** Tunes how long the cracks shine when a blow lands, how long the pieces fall, and how long the cracks close. */
    static final long GLINT_MILLIS = 180L;
    static final long FALL_MILLIS = 550L;
    static final long HEAL_MILLIS = 700L;
    /** The penalty, the stamina and the clip of one blow reach this computer in any order, at most this far apart. */
    static final long TOGETHER_MILLIS = 200L;
    private static final long NEVER = Long.MIN_VALUE;

    private float penalty;
    private float stamina;
    private float staminaBefore;
    private float growth;
    private long blowAt = NEVER;
    private boolean measured;
    private int step;
    private long brokeAt = NEVER;
    private long healsFrom = NEVER;

    /**
     * @param seen    there is something to show at all
     * @param cracks  0 to 3; between two whole numbers while the cracks close
     * @param glint   how bright the cracks shine from the blow that just landed, 1 to 0
     * @param falling how far the pieces of a broken sign have fallen, 0 to 1; below 0 while it holds
     */
    record Now(boolean seen, float cracks, float glint, float falling) {
        static final Now NOTHING = new Now(false, 0.0F, 0.0F, -1.0F);
    }

    /** Another player object, as after a respawn. */
    void forget() {
        this.penalty = 0.0F;
        this.blowAt = NEVER;
        this.brokeAt = NEVER;
        this.healsFrom = NEVER;
        this.step = WHOLE;
    }

    /**
     * Tells it how things stand in this frame.
     *
     * @param breaking the clip of a broken guard plays
     */
    Now update(float newPenalty, float newStamina, boolean breaking, long millis) {
        if (newPenalty > this.penalty) {
            if (this.healsFrom != NEVER || this.brokeAt != NEVER) {
                this.step = WHOLE;
            }
            this.growth = newPenalty - this.penalty;
            // The stamina may have come a frame before the penalty.
            this.staminaBefore = Math.max(this.stamina, newStamina);
            this.blowAt = millis;
            this.measured = false;
            this.brokeAt = NEVER;
            this.healsFrom = NEVER;
        } else if (newPenalty <= 0.0F && this.penalty > 0.0F && this.brokeAt == NEVER) {
            this.healsFrom = millis;
        }
        this.penalty = newPenalty;
        this.stamina = newStamina;
        boolean fresh = this.blowAt != NEVER && millis - this.blowAt <= TOGETHER_MILLIS;
        if (fresh && breaking && this.brokeAt == NEVER) {
            this.brokeAt = millis;
        } else if (fresh && !this.measured && newStamina < this.staminaBefore && newPenalty > 0.0F) {
            this.measured = true;
            // Cracks only grow while he blocks: they close when the count starts again.
            this.step = Math.max(this.step, stepFor(blowsLeft(newStamina, newPenalty, this.growth, (this.staminaBefore - newStamina) / newPenalty)));
        }
        return this.at(millis);
    }

    private Now at(long millis) {
        if (this.brokeAt != NEVER) {
            float falling = (millis - this.brokeAt) / (float) FALL_MILLIS;
            return falling < 1.0F ? new Now(true, LAST, 0.0F, Math.max(0.0F, falling)) : Now.NOTHING;
        }
        if (this.healsFrom != NEVER) {
            float healed = (millis - this.healsFrom) / (float) HEAL_MILLIS;
            return healed < 1.0F ? new Now(true, this.step * (1.0F - Math.max(0.0F, healed)), 0.0F, -1.0F) : Now.NOTHING;
        }
        if (this.penalty <= 0.0F) {
            return Now.NOTHING;
        }
        float glint = this.blowAt == NEVER ? 0.0F : Math.clamp(1.0F - (millis - this.blowAt) / (float) GLINT_MILLIS, 0.0F, 1.0F);
        return new Now(true, this.step, glint, -1.0F);
    }

    /**
     * How many more blows like the last one the stamina pays for; counted up to one more than matters.
     *
     * @param perPenalty what a blow takes for each point of penalty
     */
    static int blowsLeft(float stamina, float penalty, float growth, float perPenalty) {
        int blows = 0;
        float next = penalty;
        float left = stamina;
        while (blows <= FIRST_CRACK) {
            next += growth;
            left -= next * perPenalty;
            if (left < 0.0F) {
                return blows;
            }
            blows++;
        }
        return blows;
    }

    static int stepFor(int blowsLeft) {
        return blowsLeft == 0 ? LAST : blowsLeft <= NET ? 2 : blowsLeft <= FIRST_CRACK ? 1 : WHOLE;
    }
}
