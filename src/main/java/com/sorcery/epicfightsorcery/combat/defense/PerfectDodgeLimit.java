package com.sorcery.epicfightsorcery.combat.defense;

/**
 * How often one player's dodge can be a perfect one: "one for one". After a perfect dodge the next one needs a blow of his own that
 * landed in between, or the rest his style has after a dodge anyway. So whoever only runs gets one dodge back and then pays and rests
 * as ever, and whoever fights on gets every dodge in time back.
 * <p>
 * It also remembers what the move he is in has cost, and that it has given back already, because three blows can go past one dodge, and whether a tester
 * has switched the perfect dodge off. Plain Java; time is the level's game time in ticks. Kept in
 * {@code SorceryAttachments.PERFECT_DODGE}, on the server, unsaved.
 */
public final class PerfectDodgeLimit {
    private static final long FREE = Long.MIN_VALUE;
    /** The price of a move no key of his began. */
    private static final float NOT_PRESSED = -1.0F;

    private long needsABlowUntil = FREE;
    private boolean gaveBackInThisMove;
    private float paid = NOT_PRESSED;
    /** Taken from him for the press that is just being asked about. */
    private float taken;
    private boolean offForTest;

    /** The clip of a dash or a dodge begins. The server starts some itself, out of a parried shot: those cost nothing and give nothing back. */
    public void moveBegins() {
        this.gaveBackInThisMove = false;
        this.paid = NOT_PRESSED;
    }

    /** So much stamina was taken for a press. The move it is for begins right after that, or not at all. */
    public void pays(float stamina) {
        this.taken = Math.max(0.0F, stamina);
    }

    /**
     * It was his own key that began this move, at what {@link #pays} was told; nothing when nobody told it, as in creative mode.
     *
     * @param withEnergy he broke free with it: cursed energy has paid, and no stamina
     */
    public void isPressed(boolean withEnergy) {
        this.paid = withEnergy ? 0.0F : this.taken;
        this.taken = 0.0F;
    }

    /** Did his own key begin the move he is in? */
    public boolean isHisOwn() {
        return this.paid >= 0.0F;
    }

    /** The stamina the move he is in has cost. */
    public float paid() {
        return Math.max(0.0F, this.paid);
    }

    /** Has the move he is in already given back? Then the other blows that go past it give nothing more. */
    public boolean gaveBackInThisMove() {
        return this.gaveBackInThisMove;
    }

    /** May a blow that goes past now make this move a perfect dodge? */
    public boolean isFree(long now) {
        return !this.gaveBackInThisMove && !isWaiting(now);
    }

    private boolean isWaiting(long now) {
        return this.needsABlowUntil != FREE && now < this.needsABlowUntil;
    }

    /**
     * A perfect dodge has just given back what it cost.
     *
     * @param restTicks ticks from now until his style would have rested from this move
     * @param oneForOne whether the limit is switched on
     */
    public void gaveBack(long now, int restTicks, boolean oneForOne) {
        this.gaveBackInThisMove = true;
        this.needsABlowUntil = oneForOne ? now + Math.max(0, restTicks) : FREE;
    }

    /** A blow of his own has landed. */
    public void blowLanded() {
        this.needsABlowUntil = FREE;
    }

    /** Ticks until the next perfect dodge is free without a blow of his own; 0 = it is free. */
    public int ticksUntilFree(long now) {
        return isWaiting(now) ? (int) Math.min(Integer.MAX_VALUE, this.needsABlowUntil - now) : 0;
    }

    public boolean isOffForTest() {
        return this.offForTest;
    }

    public void setOffForTest(boolean off) {
        this.offForTest = off;
    }
}
