package com.sorcery.epicfightsorcery.combat.fist;

/**
 * How long a click for the next punch is remembered while a hit of the ground combo, or a special in the middle of it, still runs.
 * <p>
 * Epic Fight remembers a click it cannot use yet for 8 ticks (0.4 seconds) and then drops it. Its own
 * fists strike faster than that. Braced takes up to a second for a hit, so a click in the first half of
 * a hit was lost and the series stopped. A click made during one of the mod's ground hits is therefore
 * kept until the moment the next hit may start.
 * <p>
 * In a special the clip's clock does not say it so simply: a heavy blow nearly stops while the picture is held. There the note
 * does not run out until he is free ({@link #waits}).
 * <p>
 * Plain Java without a Minecraft import, so {@code KeptClickTest} proves it without the game.
 */
public final class KeptClick {
    private KeptClick() {}

    private static final float TICKS_PER_SECOND = 20.0F;

    /** The clip's clock moves once a tick, and the click is tried once a tick: a little room for both. */
    private static final int SPARE_TICKS = 3;

    /** What {@code ControlEngine.reserveKey} gives every note. */
    private static final int EPIC_FIGHTS_TICKS = 8;

    /** Never longer than two seconds, whatever an attack speed near zero would ask for. */
    private static final int MOST_TICKS = 40;

    /**
     * @param clipSecondsLeft seconds on the clip's own timeline until the next hit may start
     * @param playSpeed       how fast the clip runs; 1 = as drawn
     * @param epicFightsTicks what Epic Fight would do. The answer is never less.
     */
    public static int ticks(float clipSecondsLeft, float playSpeed, int epicFightsTicks) {
        if (!(clipSecondsLeft > 0.0F) || !(playSpeed > 0.0F)) {
            return epicFightsTicks;
        }
        double wait = Math.ceil(clipSecondsLeft / playSpeed * TICKS_PER_SECOND) + SPARE_TICKS;
        return Math.max(epicFightsTicks, (int) Math.min(wait, MOST_TICKS));
    }

    /**
     * Asked once a tick, before Epic Fight counts the note down: he is in a special after which the series goes on. The special
     * itself ends that, so the note cannot stay for ever.
     *
     * @param ticksLeft of the note; 0 or less = there is none, or it has run out
     * @return the same, and never so few that it runs out in this tick
     */
    public static int waits(int ticksLeft) {
        return ticksLeft > 0 ? Math.max(ticksLeft, SPARE_TICKS) : ticksLeft;
    }

    /**
     * Asked once a tick: a blow has thrown him up, and the special key has to wait until he is down. The landing ends that, and then the note has
     * Epic Fight's own time, for he may not have come out of the blow yet.
     *
     * @param ticksLeft as for {@link #waits}
     */
    public static int untilHeLands(int ticksLeft) {
        return ticksLeft > 0 ? EPIC_FIGHTS_TICKS : ticksLeft;
    }

    /**
     * A key pressed in a special after whose hit he is free later than its endlag says, because the picture is still held.
     *
     * @param seconds         by so much
     * @param epicFightsTicks what Epic Fight would do
     */
    public static int longerBy(float seconds, int epicFightsTicks) {
        return epicFightsTicks + (int) Math.ceil(Math.max(0.0F, seconds) * TICKS_PER_SECOND - 0.001F);
    }
}
