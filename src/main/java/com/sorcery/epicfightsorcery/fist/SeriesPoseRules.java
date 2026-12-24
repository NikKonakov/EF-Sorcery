package com.sorcery.epicfightsorcery.fist;

/**
 * The clock of a hit that waits for the next one: after hits 1 to 3 of a ground combo the fighter stands in
 * the struck pose for as long as the series can still go on (the author's rule of 2026-12-24, taken from
 * Epic Fight and its modders).
 * <p>
 * The clip is not stopped but runs {@value #SLOWER} times slower for that long. Its own time then tells how
 * long he has been standing, so nothing has to be stored for a player, and every computer that shows him
 * works it out alone. The pose moves by the thousandth part of a second, which nobody sees.
 * <p>
 * Plain Java without a Minecraft import, so {@code SeriesPoseRulesTest} proves it without the game.
 * {@link SeriesHit} is the clip that uses it.
 *
 * @param next   seconds in the clip from which the next hit may start
 * @param stands seconds in the clip at which he stops; not before {@code next}
 * @param length the whole clip in seconds
 * @param window real seconds from {@code next} in which the series can go on; 0 = he never stops
 * @param speed  how fast the clip runs; 1 = as drawn
 */
public record SeriesPoseRules(float next, float stands, float length, float window, float speed) {

    static final float SLOWER = 1000.0F;

    private static final float TICK = 0.05F;
    /** Half of what the slow clip moves in a tick: the room for rounding. */
    private static final float NEARLY = TICK / SLOWER / 2.0F;

    /** Real seconds in which a raised foot comes down to the floor, and clip seconds in which it is free again. */
    private static final float FOOT_COMES_DOWN = 0.15F;
    private static final float FOOT_LEAVES = 0.1F;

    /**
     * Epic Fight forgets a series this many ticks after the pose has ended at the earliest. A click made in
     * the last moment of the pose needs the time to reach the server.
     */
    private static final int SPARE_TICKS = 3;

    /** How long the server has to remember the series, in ticks from the moment the next hit may start. */
    public static int memoryTicks(float window) {
        return window > 0.0F ? (int) Math.ceil(window / TICK - 0.001F) + SPARE_TICKS : 0;
    }

    /** Real seconds he stands. The way from {@code next} to the pose is part of the window. */
    float standSeconds() {
        return this.window > 0.0F && this.speed > 0.0F ? Math.max(0.0F, this.window - (this.stands - this.next) / this.speed) : 0.0F;
    }

    /** The clip time at which the clip runs at its own speed again. */
    private float goesOnAt() {
        return this.stands + standSeconds() / SLOWER;
    }

    /** Does he stand in the struck pose at this clip time? */
    public boolean isStanding(float clipTime) {
        return clipTime >= this.stands && clipTime < goesOnAt() - NEARLY;
    }

    /**
     * One tick of the clip.
     *
     * @param before the clip time a tick ago
     * @param after  the clip time the ordinary clock would show now
     * @return the clip time it shows
     */
    public float tick(float before, float after) {
        if (isStanding(before)) {
            return Math.min(before + TICK / SLOWER, goesOnAt());
        }
        return before < this.stands && after >= this.stands && standSeconds() > 0.0F ? this.stands : after;
    }

    /**
     * Would the arm still be on its way back if he had not stopped? A special before Rhythm has to wait that
     * long after a hit; the pose neither lengthens nor shortens that wait.
     */
    public boolean isArmStillComingBack(float clipTime) {
        if (!(this.speed > 0.0F) || clipTime < this.next) {
            return clipTime < this.length;
        }
        float stood = Math.min(Math.max(0.0F, clipTime - this.stands) * SLOWER, standSeconds());
        float moved = Math.min(clipTime, this.stands) - this.next + Math.max(0.0F, clipTime - goesOnAt());
        return moved / this.speed + stood < (this.length - this.next) / this.speed;
    }

    /** How firmly both feet are on the floor: 0 = as drawn, 1 = he stands on both. */
    public float footing(float clipTime) {
        if (clipTime < this.stands || standSeconds() <= 0.0F) {
            return 0.0F;
        }
        float landed = Math.min(1.0F, Math.min((clipTime - this.stands) * SLOWER, standSeconds()) / FOOT_COMES_DOWN);
        return landed * Math.max(0.0F, 1.0F - Math.max(0.0F, clipTime - goesOnAt()) / FOOT_LEAVES);
    }
}
