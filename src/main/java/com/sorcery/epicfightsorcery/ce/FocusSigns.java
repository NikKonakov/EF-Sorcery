package com.sorcery.epicfightsorcery.ce;

/**
 * What a player's own game knows about the Focus beyond its number, so that the display can show why the
 * bar grows and what the next blow will do (the new rules of the Focus, Dec 25): is the energy key on, is
 * the mix of attack and defence running, was the last gain a doubled one. Only the server knows these; it
 * tells them in {@link FocusSignsPayload}, and this object keeps them with the time they arrived.
 * <p>
 * Plain arithmetic on the time it is given, so a unit test can play a fight through it. One stands on every
 * player ({@code SorceryAttachments.FOCUS_SIGNS}); only the one of the player at this computer is ever told
 * anything.
 */
public final class FocusSigns {

    /** One game tick in milliseconds. */
    static final long TICK_MILLIS = 50L;
    /** Tunes how long the bar stays bright after a doubled gain. A plain gain is bright for about a third of a second by itself. */
    static final long DOUBLED_MILLIS = 700L;

    private static final long NEVER = Long.MIN_VALUE;

    private boolean keyOn;
    private long mixUntil = NEVER;
    private long doubledUntil = NEVER;

    /**
     * The server said how things stand.
     *
     * @param keyOn        a blow that lands now would ask for energy: the key is held, or a short press waits
     * @param mixTicksLeft how long the mix of attack and defence still runs, in game ticks; 0 when it does not
     * @param gain         what the Focus has just grown by, 0 to 1; 0 when this is not about a gain
     * @param doubled      that gain was doubled by the mix
     * @param millis       the time at this computer
     */
    public void told(boolean keyOn, int mixTicksLeft, float gain, boolean doubled, long millis) {
        this.keyOn = keyOn;
        this.mixUntil = mixTicksLeft > 0 ? millis + mixTicksLeft * TICK_MILLIS : NEVER;
        if (gain > 0.0F && doubled) {
            this.doubledUntil = millis + DOUBLED_MILLIS;
        }
    }

    /** The next blow asks for energy. Whether it gets any depends on the Focus, which the display knows. */
    public boolean isKeyOn() {
        return keyOn;
    }

    /** Attack and defence were mixed a moment ago, and the next gain is doubled. */
    public boolean isMixing(long millis) {
        return mixUntil != NEVER && millis < mixUntil;
    }

    /** A doubled gain came in a moment ago: the bar stays bright longer than for a plain one. */
    public boolean isDoubledNews(long millis) {
        return doubledUntil != NEVER && millis < doubledUntil && millis >= doubledUntil - DOUBLED_MILLIS;
    }
}
