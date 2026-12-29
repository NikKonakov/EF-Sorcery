package com.sorcery.epicfightsorcery.energy.focus;

/**
 * What a player's own game knows about the Focus beyond its number, so that the display can show why the
 * bar grows and what the next blow will do: is the energy key on, is
 * the mix of attack and defence running, was the last gain a doubled one, was the Focus too low for a part of a special just now, and can the key open the next part of the special he is
 * in ({@link FocusCue}). Only the server knows these; it tells them in {@link FocusSignsPayload} and, the last one, in
 * {@code combat/special/ChasePayload}, and this object keeps them with the time they arrived.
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
    /** Tunes how long the ring at the crosshair is white when the key has just been taken: two game ticks. */
    static final long CUE_FRESH_MILLIS = 100L;
    /** Tunes how long it is shown that the Focus was too low for a part of a special. */
    static final long SHORT_MILLIS = 900L;

    private static final long NEVER = Long.MIN_VALUE;

    private boolean keyOn;
    private long mixUntil = NEVER;
    private long doubledUntil = NEVER;
    private FocusCue cue = FocusCue.NONE;
    private long cueSince = NEVER;
    private float needed;
    private float held;
    private long shortSince = NEVER;

    /**
     * The server said how things stand.
     *
     * @param keyOn        the energy key is on for what he does now or next ({@link #showsKeyOn})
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

    /**
     * The server said whether the energy key can open the next part of the special he is in. The same word again changes nothing.
     *
     * @param millis the time at this computer
     */
    public void toldCue(FocusCue cue, long millis) {
        if (cue != this.cue) {
            this.cue = cue;
            this.cueSince = millis;
        }
    }

    /**
     * The server said that something did not come for want of Focus.
     *
     * @param needed what the Focus would have had to hold for it, 0 to 1
     * @param held   what it holds at this moment: the special may take of it a moment later
     * @param millis the time at this computer
     */
    public void toldShort(float needed, float held, long millis) {
        this.needed = needed;
        this.held = held;
        this.shortSince = millis;
    }

    /** What the Focus would have had to hold for what has just not come, 0 to 1; 0 when there is nothing to tell. */
    public float neededAMomentAgo(long millis) {
        return secondsShort(millis) < 0.0F ? 0.0F : needed;
    }

    /** How much of that was there, 0 to 1. */
    public float partThatWasThere() {
        return needed > 0.0F ? held / needed : 0.0F;
    }

    /** Seconds since then; below 0 when there is nothing to tell. */
    public float secondsShort(long millis) {
        return shortSince == NEVER || millis < shortSince || millis - shortSince >= SHORT_MILLIS ? -1.0F : (millis - shortSince) / 1000.0F;
    }

    /** What the ring at the crosshair says now. */
    public FocusCue cue() {
        return cue;
    }

    /** The key has been taken this moment: the ring is white for a blink, so that the press is seen to have landed. */
    public boolean isCueFresh(long millis) {
        return cue == FocusCue.TAKEN && millis >= cueSince && millis - cueSince < CUE_FRESH_MILLIS;
    }

    /**
     * Is the energy key shown as on? A special asks for energy once, when it begins. A press during an ordinary special goes into
     * the blow after it, so it is shown only when that special is over: a display that lights up at once says that the special
     * took the press, and then nothing of it follows. The exceptions are the Trickster's chase, where the key opens the next leap, and a
     * special that takes a press while it runs.
     * A key that was on before the special began stays shown as on: it is held, or the switch is on, and nothing new was pressed.
     *
     * @param keyOn           a blow that lands now would ask for energy: the key is held, or a short press waits
     * @param ordinarySpecial a special of his is running that began without energy
     * @param opensItsNext    the key opens what follows inside that special: the next leap of a chase
     * @param shownAsOn       his own game was last told that the key is on
     */
    public static boolean showsKeyOn(boolean keyOn, boolean ordinarySpecial, boolean opensItsNext, boolean shownAsOn) {
        return keyOn && (!ordinarySpecial || opensItsNext || shownAsOn);
    }

    /** The energy key is on for what he does now or next. Whether that gets any energy depends on the Focus, which the display knows. */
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
