package com.sorcery.epicfightsorcery.fist;

/**
 * The clock of the pause after a blow: the fighter stands in the struck pose for half a second before the arm
 * comes back (the author's rule of 2026-12-24, taken from Epic Fight and its modders).
 * <p>
 * <b>A pause is not an endlag.</b> The pause is a buffer: in it the player chooses what comes next, and
 * nothing holds him. An endlag is the punishment for a special that missed, in which he can do nothing; it
 * belongs to the specials and has nothing to do with this class.
 * <p>
 * The clip is not stopped but runs {@value #SLOWER} times slower for that long. Its own time then tells how
 * long he has been standing, so nothing has to be stored for a player, and every computer that shows him
 * works it out alone. The pose moves by the thousandth part of a second, which nobody sees; what moves in
 * it on purpose is {@link #lean}.
 * <p>
 * Plain Java without a Minecraft import, so {@code BlowPauseRulesTest} proves it without the game.
 * {@link BlowPause} puts it on a clip.
 *
 * @param stands  seconds in the clip at which he stops
 * @param free    seconds in the clip from which the next hit may start, as {@link #freeAt} gives it
 * @param length  the whole clip in seconds
 * @param seconds real seconds he stands; 0 = he never stops
 */
public record BlowPauseRules(float stands, float free, float length, float seconds) {

    static final float SLOWER = 1000.0F;

    /** No pause is longer than this many real seconds. The settings allow no more either. */
    public static final float LONGEST = 2.0F;

    private static final float TICK = 0.05F;
    /** Less than the slow clip moves in a tick: the room for rounding. */
    private static final float NEARLY = TICK / SLOWER / 2.0F;

    /** Real seconds in which a raised foot comes down to the floor, and clip seconds in which it is free again. */
    private static final float FOOT_COMES_DOWN = 0.15F;
    private static final float LEAVES = 0.1F;

    /** The weight goes on a little after the fist has arrived: degrees the chest leans on, and how fast, in seconds. */
    private static final float FOLLOWS_THROUGH = 4.0F;
    private static final float FOLLOWS_WITHIN = 0.07F;
    /** Then he breathes: degrees, and real seconds for one breath. */
    private static final float BREATHES = 1.2F;
    private static final float BREATH = 1.8F;

    /** Real seconds in which he may still slide a little: the way of the blow, or of a landing, runs out. */
    private static final float SETTLES = 0.2F;

    /**
     * The moment he is free again, on the clip's clock. When the pose begins before that, the rest of the
     * wait passes while he stands, and there the clock is slow. He waits as long as without a pose.
     *
     * @param next seconds in the clip, as drawn, from which something else may follow
     */
    public static float freeAt(float stands, float next) {
        return next <= stands ? next : stands + (next - stands) / SLOWER;
    }

    /**
     * How long he stands: the chosen time, and at least until something else may follow.
     *
     * @param next seconds in the clip, as drawn, from which something else may follow
     */
    public static float secondsOf(float chosen, float stands, float next) {
        return Math.min(LONGEST, Math.max(Math.max(0.0F, chosen), next - stands));
    }

    /** The first moment of the pose in which nothing holds him: up to here Epic Fight calls him busy. */
    static float busyUntil(float stands, float free) {
        // A hair later than the pose begins, so that the last part of the step before it is still walked.
        return Math.max(stands + NEARLY, free);
    }

    /** From here on the longest pose is over, and the clip's own step back is walked again. */
    static float busyAgainFrom(float stands) {
        return stands + LONGEST / SLOWER + NEARLY;
    }

    /** The clip time at which the clip runs at its own speed again. */
    private float goesOnAt() {
        return this.stands + this.seconds / SLOWER;
    }

    /** Does he stand in the struck pose at this clip time? */
    public boolean isStanding(float clipTime) {
        return this.seconds > 0.0F && clipTime >= this.stands && clipTime < goesOnAt() - NEARLY;
    }

    /** Does he stand there and may do something else? */
    public boolean isStandingFree(float clipTime) {
        return isStanding(clipTime) && clipTime >= this.free - NEARLY;
    }

    /** Has the way of the blow run out? Whoever still moves now is being pushed. */
    public boolean hasSettled(float clipTime) {
        return clipTime >= Math.max(this.stands, this.free) + SETTLES / SLOWER;
    }

    /** Has the pause begun, or is it over already? From here to the end of the clip a special may end the series. */
    public boolean hasBegun(float clipTime) {
        return clipTime >= Math.max(this.stands, this.free) - NEARLY;
    }

    /**
     * Does a held movement key wait? In a fight the forward key is nearly always down, and he would never be
     * seen standing. So walking does not end the pause, and it does not begin on the way to it either.
     */
    public boolean holdsTheLegs(float clipTime) {
        return this.seconds > 0.0F && clipTime >= this.free - NEARLY && clipTime < goesOnAt() - NEARLY;
    }

    /**
     * One tick of the clip.
     *
     * @param before   the clip time a tick ago
     * @param after    the clip time the ordinary clock would show now
     * @param inTheAir he has not landed yet: once he is free the clock waits for the floor
     * @return the clip time it shows
     */
    public float tick(float before, float after, boolean inTheAir) {
        if (isStanding(before)) {
            return inTheAir && isStandingFree(before) ? before : Math.min(before + TICK / SLOWER, goesOnAt());
        }
        return before < this.stands && after >= this.stands && isStanding(this.stands) ? this.stands : after;
    }

    /** Real seconds he has been standing. */
    private float stoodFor(float clipTime) {
        return Math.min(Math.max(0.0F, clipTime - this.stands) * SLOWER, this.seconds);
    }

    /** 1 in the pose, then down to 0 while the arm begins to come back. */
    private float leaving(float clipTime) {
        return clipTime < this.stands || !(this.seconds > 0.0F) ? 0.0F
            : Math.max(0.0F, 1.0F - Math.max(0.0F, clipTime - goesOnAt()) / LEAVES);
    }

    /** How firmly both feet are on the floor: 0 = as drawn, 1 = he stands on both. */
    public float footing(float clipTime) {
        return Math.min(1.0F, stoodFor(clipTime) / FOOT_COMES_DOWN) * leaving(clipTime);
    }

    /** Degrees the chest leans on after the blow. It follows through, then it breathes, so he is no statue. */
    public float lean(float clipTime) {
        double stood = stoodFor(clipTime);
        double through = FOLLOWS_THROUGH * (1.0 - Math.exp(-stood / FOLLOWS_WITHIN));
        double breath = BREATHES * Math.sin(2.0 * Math.PI * stood / BREATH);
        return (float) (through + breath) * leaving(clipTime);
    }
}
