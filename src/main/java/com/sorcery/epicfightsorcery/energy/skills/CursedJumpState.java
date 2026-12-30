package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.data.JumpShown;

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
    private boolean wasInTheAir;
    /** The game forgets a fall as soon as he rises again, so what he had fallen before a push off the air is kept here. */
    private double fallenBefore;
    private double falls;
    private boolean isAboutToRise;

    private final AirPushState pushes = new AirPushState();
    /** Where the last plain jump began: with a push it becomes one whose fall is counted here. */
    private double plainFrom;
    /** The leg goes down for a push he asked for. The same picture also ends a throw ({@link BreakFree}), and that lifts nobody. */
    private boolean pushIsMeant;
    private double steersX;
    private double steersZ;

    /** The enemy he charges for or flies at. */
    private int aimsAt = JumpShown.NOBODY;
    /** Seconds charged when he went over into the crouch he is in now. */
    private float chargedBefore;
    /** Ticks in the air until he is with that enemy, and how many of them have passed. */
    private int flight;
    private int flown;

    Phase phase() {
        return this.phase;
    }

    void begins() {
        this.phase = Phase.CHARGES;
        this.ticks = 0;
        this.charge = 0.0;
        this.leftTheGround = false;
        this.aimsAt = JumpShown.NOBODY;
        this.chargedBefore = 0.0F;
    }

    void letsGo(double withCharge) {
        this.phase = Phase.FLIES;
        this.ticks = 0;
        this.charge = withCharge;
        this.leftTheGround = false;
        this.flight = 0;
        this.flown = 0;
    }

    void ends() {
        this.phase = Phase.NONE;
        this.aimsAt = JumpShown.NOBODY;
        this.chargedBefore = 0.0F;
    }

    void tick(boolean onGround) {
        this.ticks++;
        this.flown += onGround ? 0 : 1;
    }

    // ---- the pushes off the air ({@link AirPushes}) ----

    AirPushState pushes() {
        return this.pushes;
    }

    /** The game says that he jumps. The cursed jump has told that itself before. */
    void jumpsPlainly(double y) {
        if (this.pushes.jumps()) {
            this.height = 0.0;
            this.plainFrom = y;
        }
    }

    /** One leg goes down: from here he is in the pose of the cursed jump, until he lands. */
    void pushesTowards(double x, double z) {
        this.phase = Phase.FLIES;
        this.ticks = 0;
        this.leftTheGround = true;
        this.pushIsMeant = true;
        this.steersX = x;
        this.steersZ = z;
    }

    /** The sole meets the air. @return whether a push was asked for; only once for each */
    boolean takesThePush() {
        boolean meant = this.pushIsMeant;
        this.pushIsMeant = false;
        return meant;
    }

    /** Where his movement keys pointed at that push, level and at most one block long. */
    double steersX() {
        return this.steersX;
    }

    double steersZ() {
        return this.steersZ;
    }

    /** A push has given him so many blocks more. @param fallen what the game counts now, and forgets as soon as he rises */
    void isLifted(double blocks, double fallen) {
        if (!hasItsFallToCome()) {
            leaves(this.plainFrom, CursedJumpRules.PLAIN_JUMP);
        }
        this.height += blocks;
        this.falls = fallen;
        this.isAboutToRise = true;
    }

    // ---- the jump at an enemy ({@link JumpAtEnemy}) ----

    int aimsAt() {
        return this.aimsAt;
    }

    float chargedBefore() {
        return this.chargedBefore;
    }

    /** While he charges. @param charged seconds of it until now */
    void aimsAt(int enemy, float charged) {
        this.aimsAt = enemy;
        this.chargedBefore = charged;
    }

    /** He flies at that enemy, and has no pushes until he stands again. */
    void fliesAtHim(int ticksOfTheWay) {
        this.flight = ticksOfTheWay;
        this.flown = 0;
        this.pushes.areTaken();
    }

    /** His blow begins. Whom it is meant for is known until its fist is there. */
    void strikes() {
        this.phase = Phase.NONE;
    }

    /** Is it time for the blow? @param before ticks from the first picture of the blow to its fist */
    boolean isNearlyThere(int before) {
        return this.flight > 0 && this.flown > 0 && this.flown >= this.flight - before;
    }

    /** His feet leave the ground. @param y where they stood */
    void leaves(double y, double blocksUp) {
        this.height = blocksUp;
        this.jumpedFrom = y;
        this.onTheGround = 0;
        this.wasInTheAir = false;
        this.fallenBefore = 0.0;
        this.isAboutToRise = false;
    }

    /**
     * Once a tick.
     *
     * @param caught water, a ladder, a mount or wings: the game counts his fall from there anew
     * @param fallen what the game counts now
     */
    void watchesTheFall(boolean onGround, boolean caught, double fallen) {
        if (this.isAboutToRise && !onGround && fallen < this.falls) {
            this.fallenBefore += this.falls;
        }
        this.isAboutToRise &= fallen > 0.0 && fallen >= this.falls;
        this.falls = fallen;
        // He walks off an edge right after the landing: that is another fall.
        boolean leavesAgain = !onGround && this.wasInTheAir && this.onTheGround > 0;
        this.wasInTheAir |= !onGround;
        this.onTheGround = onGround ? this.onTheGround + 1 : 0;
        if (caught || leavesAgain || this.onTheGround > REMEMBERED_ON_THE_GROUND) {
            this.height = 0.0;
        }
    }

    boolean hasItsFallToCome() {
        return this.height > 0.0;
    }

    /** @param fallen what the game counts */
    double fallThatCounts(double fallen, double landsAt) {
        return hasItsFallToCome() ? CursedJumpRules.fallThatCounts(fallen + this.fallenBefore, this.height, this.jumpedFrom - landsAt) : fallen;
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
