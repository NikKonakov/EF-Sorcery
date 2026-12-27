package com.sorcery.epicfightsorcery.energy;

/**
 * When one player's cursed sprint may begin and how long it goes on, counted in ticks of the player. Plain Java, so a unit test can
 * run through it. Kept in {@code SorceryAttachments.CURSED_RUN}: unsaved, so a new body begins rested. {@link CursedRun} asks it.
 */
public final class CursedRunState {
    private int left;
    private int rest;
    private int calm;
    /** For how many ticks the skill key has been on. */
    private int held;
    /** This press of the skill key has had its run: the key has to come up before the next one. */
    private boolean keySpent;

    /** A tick goes by, before anything else is asked in it. @param keyOn whether the skill key is on */
    public void tick(boolean keyOn) {
        this.left = Math.max(0, this.left - 1);
        this.rest = Math.max(0, this.rest - 1);
        this.calm = Math.max(0, this.calm - 1);
        this.held = keyOn ? this.held + 1 : 0;
        this.keySpent &= keyOn;
    }

    /**
     * Not while he rests, not with the key still down from the last run, and not right after a blow.
     *
     * @param waitTicks how long the key has to be on before; 0 = at once
     */
    public boolean mayBegin(int waitTicks) {
        return this.held > waitTicks && this.rest == 0 && this.calm == 0 && !this.keySpent;
    }

    public void begin(int ticks) {
        this.left = ticks;
        this.keySpent = true;
    }

    /** This press of the key was for something else: no run comes of it. */
    public void pressIsSpent() {
        this.keySpent = true;
    }

    public boolean hasTimeLeft() {
        return this.left > 0;
    }

    /** The run is over, whatever ended it, and the rest begins. */
    public void end(int restTicks) {
        this.left = 0;
        this.rest = restTicks;
    }

    /** The next one need not wait. */
    public void hasRested() {
        this.rest = 0;
    }

    /** A blow hurt him: no run begins for so many ticks. */
    public void blowTaken(int calmTicks) {
        this.calm = Math.max(this.calm, calmTicks);
    }

    public int restLeft() {
        return this.rest;
    }
}
