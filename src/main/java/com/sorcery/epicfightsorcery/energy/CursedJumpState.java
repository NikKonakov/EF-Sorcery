package com.sorcery.epicfightsorcery.energy;

/** Where one player is in his cursed jump, on the server ({@link CursedJump}). Plain Java, no Minecraft. Kept in {@code SorceryAttachments.CURSED_JUMP}, unsaved. */
public final class CursedJumpState {

    enum Phase { NONE, CHARGES, FLIES }

    /** The jump leaves the ground a little after the key, and later still on a slow line: so long he may stand there before it counts as over. */
    private static final int WAITS_FOR_THE_AIR = 30;

    private Phase phase = Phase.NONE;
    private int ticks;
    private double charge;
    private boolean leftTheGround;

    Phase phase() {
        return this.phase;
    }

    void begins() {
        this.phase = Phase.CHARGES;
        this.ticks = 0;
        this.charge = 0.0;
        this.leftTheGround = false;
    }

    void letsGo(double withCharge) {
        this.phase = Phase.FLIES;
        this.ticks = 0;
        this.charge = withCharge;
        this.leftTheGround = false;
    }

    void ends() {
        this.phase = Phase.NONE;
    }

    void tick() {
        this.ticks++;
    }

    /** Since the charge began, or since he let go. */
    int ticks() {
        return this.ticks;
    }

    /** The charge he jumps with. */
    double charge() {
        return this.charge;
    }

    /** In the jump, once a tick: is he back on the ground? */
    boolean hasLanded(boolean onGround) {
        this.leftTheGround |= !onGround;
        return onGround && (this.leftTheGround || this.ticks >= WAITS_FOR_THE_AIR);
    }
}
