package com.sorcery.epicfightsorcery.client.hud;

/**
 * How one window of the row of energy skills looks in this frame ({@link SkillRestsSign}). Plain arithmetic without the
 * game, proven by {@code SkillWindowTest}.
 *
 * @param state what it says
 * @param left  ticks until the skill has rested; 0 unless it {@link State#RESTS}
 * @param shade how much of the rest is still ahead, 0 to 1: the dark part of the window, which sinks as the rest goes by
 */
record SkillWindow(State state, long left, float shade) {

    /** What a window says. */
    enum State {
        /** The skill can come now. */
        READY,
        /** It rests: the seconds stand over it. */
        RESTS,
        /** Its rest is just over: one pale flash. */
        BACK,
        /** It cannot come: it is not his, or his energy is too little. */
        NOT_POSSIBLE
    }

    /** Tunes for how many ticks a window is pale after its rest. */
    static final int FLASH = 6;
    /** The number over a window has room for two digits: from here on it counts minutes. */
    private static final int MOST_SECONDS = 99;

    private static final SkillWindow READY = new SkillWindow(State.READY, 0L, 0.0F);
    private static final SkillWindow BACK = new SkillWindow(State.BACK, 0L, 0.0F);
    private static final SkillWindow NOT_POSSIBLE = new SkillWindow(State.NOT_POSSIBLE, 0L, 0.0F);

    /**
     * What stands over a window that rests: whole seconds, never 0 while it still rests; a rest too long for two digits
     * in whole minutes with an "m", so that two minutes are "2m" and not "120".
     */
    static String number(long left) {
        long seconds = (left + 19) / 20;
        return seconds <= MOST_SECONDS ? Long.toString(seconds) : (seconds + 59) / 60 + "m";
    }

    /**
     * One window from frame to frame. The list of rests says from when to when a skill rests; that a rest is just over,
     * also one that a tester has ended, is noticed here.
     */
    static final class Clock {
        private boolean rests;
        /** The tick in which the last rest was over. */
        private long backAt;
        private boolean wasBack;

        /**
         * Asked in every frame.
         *
         * @param now      the game time in ticks
         * @param from     the tick in which the skill's rest began
         * @param until    the tick in which it is over; at or before {@code now} when nothing rests
         * @param possible the skill is his and his energy holds its price
         */
        SkillWindow seen(long now, long from, long until, boolean possible) {
            if (until > now) {
                this.rests = true;
                long whole = until - from;
                float shade = whole <= 0L ? 1.0F : Math.clamp((float) (until - now) / whole, 0.0F, 1.0F);
                return new SkillWindow(State.RESTS, until - now, shade);
            }
            if (this.rests) {
                this.rests = false;
                this.backAt = now;
                this.wasBack = true;
            }
            // A clock that went back, as in another world, shows no flash.
            if (this.wasBack && now >= this.backAt && now - this.backAt < FLASH) {
                return BACK;
            }
            return possible ? READY : NOT_POSSIBLE;
        }
    }
}
