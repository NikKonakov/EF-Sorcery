package com.sorcery.epicfightsorcery.energy;

/** Where one player is in his cursed jump, on the server ({@link CursedJump}). Plain Java, no Minecraft. Kept in {@code SorceryAttachments.CURSED_JUMP}, unsaved. */
public final class CursedJumpState {

    enum Phase { NONE, CHARGES, FLIES }

    /** The jump leaves the ground a little after the key, and later still on a slow line: so long he may stand there before it counts as over. */
    private static final int WAITS_FOR_THE_AIR = 30;
    /** Ticks on the ground after which a jump is forgotten. An elbow drop out of it settles its fall some ticks after the landing. */
    private static final int REMEMBERED_ON_THE_GROUND = 30;

    private Phase phase = Phase.NONE;
    private int ticks;
    private double charge;
    private boolean leftTheGround;
    /** How high the jump takes him, while its fall is still to come; 0 = there is none. It outlasts the phase: he may strike in the air. */
    private double height;
    private double jumpedFrom;
    private int onTheGround;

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

    /** His feet leave the ground. @param y where they stood */
    void leaves(double y, double blocksUp) {
        this.height = blocksUp;
        this.jumpedFrom = y;
        this.onTheGround = 0;
    }

    /** Once a tick. @param caught water, a ladder, a mount or wings: the game counts his fall from there anew */
    void watchesTheFall(boolean onGround, boolean caught) {
        this.onTheGround = onGround ? this.onTheGround + 1 : 0;
        if (caught || this.onTheGround > REMEMBERED_ON_THE_GROUND) {
            this.height = 0.0;
        }
    }

    boolean hasItsFallToCome() {
        return this.height > 0.0;
    }

    /** @param fallen what the game counts */
    double fallThatCounts(double fallen, double landsAt) {
        return hasItsFallToCome() ? CursedJumpRules.fallThatCounts(fallen, this.height, this.jumpedFrom - landsAt) : fallen;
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
