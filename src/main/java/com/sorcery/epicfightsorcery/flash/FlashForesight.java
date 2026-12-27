package com.sorcery.epicfightsorcery.flash;

/**
 * When the game looks ahead for a Black Flash, and for how long the feet of the enemy stand then: plain arithmetic for
 * {@code special/FlashCheck}.
 * <p>
 * The question comes a little before the blow and not at the press: the enemy may walk off in a long wind-up, and what is seen before the
 * blow must not promise what does not come. It cannot come earlier either, because the quickest delivering special winds up for less than
 * half a second.
 * <p>
 * Plain Java without a Minecraft import.
 */
public final class FlashForesight {
    private FlashForesight() {}

    /** The first question comes so many seconds before the blow. */
    public static final float EARLIEST = 0.4F;
    /** With nobody there yet it is asked again up to here. Later than this there is no time left to see anything. */
    public static final float LATEST = 0.2F;
    /** The feet stand at most so many ticks, whatever becomes of the blow. */
    public static final int LONGEST_HOLD = 12;

    private static final float HAIR = 0.001F;

    /** Is this the time to look whether somebody is there? @param seconds real seconds until the blow can land */
    public static boolean asks(float seconds) {
        return seconds <= EARLIEST + HAIR && seconds >= LATEST - HAIR;
    }

    /** Whole ticks until the blow. */
    public static int ticks(float seconds) {
        return Math.max(1, (int) Math.ceil(seconds * FlashModel.TICKS - HAIR));
    }

    /**
     * How long the feet stand: until the blow has landed or gone past.
     *
     * @param seconds until the blow can land
     * @param window  for how long it can land after that
     */
    public static int holdTicks(float seconds, float window) {
        return Math.min(LONGEST_HOLD, ticks(seconds + Math.max(0.0F, window)) + 1);
    }
}
