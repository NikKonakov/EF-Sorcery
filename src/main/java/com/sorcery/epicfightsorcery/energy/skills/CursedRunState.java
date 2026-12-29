package com.sorcery.epicfightsorcery.energy.skills;

/**
 * When one player's cursed sprint may begin and how far it goes: its way is counted in blocks, its rest in ticks of the player. Plain Java, so a unit test can
 * run through it. Kept in {@code SorceryAttachments.CURSED_RUN}: unsaved, so a new body begins rested. {@link CursedRun} asks it.
 */
public final class CursedRunState {
    private double blocksLeft;
    private double x;
    private double z;
    private int rest;
    private int calm;
    /** For how many ticks the skill key has been on. */
    private int held;
    /** This press of the skill key has had its run: the key has to come up before the next one. */
    private boolean keySpent;

    /** A tick goes by, before anything else is asked in it. @param keyOn whether the skill key is on */
    public void tick(boolean keyOn) {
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

    /** @param blocks how far this run goes at most, from where he is now */
    public void begin(double blocks, double nowX, double nowZ) {
        this.blocksLeft = blocks;
        this.x = nowX;
        this.z = nowZ;
        this.keySpent = true;
    }

    /** This press of the key was for something else: no run comes of it. */
    public void pressIsSpent() {
        this.keySpent = true;
    }

    /** Is the skill key still down from the press this run began with? */
    public boolean isStillThatPress() {
        return this.keySpent;
    }

    /**
     * Once a tick while he runs: where he is now. Every block over the floor counts, with his feet on it or in the air, so nobody gets
     * farther by jumping; the way up or down does not, so stairs cost nothing more. On slow ground the run lasts longer and goes as far.
     */
    public void goesTo(double nowX, double nowZ) {
        this.blocksLeft = Math.max(0.0, this.blocksLeft - Math.hypot(nowX - this.x, nowZ - this.z));
        this.x = nowX;
        this.z = nowZ;
    }

    public double blocksLeft() {
        return this.blocksLeft;
    }

    /** The run is over, whatever ended it, and the rest begins. */
    public void end(int restTicks) {
        this.blocksLeft = 0.0;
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
