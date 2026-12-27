package com.sorcery.epicfightsorcery.energy;

/**
 * The jump key on the player's own client while his skill key is on: a tap is the plain jump, held it charges the cursed one ({@link CursedJump}). Which of the
 * two it is shows only after a moment, so the plain jump comes when the key is let go. Two keys that go down together never do so in the same tick: if the jump key
 * was a little sooner, he jumps and charges when he stands again. Without the skill key nothing here touches the jump. Plain Java.
 */
public final class JumpKeyState {

    /** A press shorter than this, in ticks, is a tap. */
    static final int TAP = 4;

    /** What the game is to do in this tick. */
    public enum Now {
        /** The key does what it says. */
        AS_PRESSED,
        /** The game must not hear of the key. */
        HOLD_BACK,
        /** The plain jump, although the key is up. */
        JUMP,
        /** Hold back, and the server hears that he charges. */
        CHARGE,
        /** Hold back, and the server hears that he lets go. */
        LET_GO
    }

    private enum Phase { NONE, WAITS, CHARGES, SPENT }

    private Phase phase = Phase.NONE;
    private boolean wasDown;
    private boolean wasSkill;
    /** The jump key that is down now belongs to the skill key. */
    private boolean together;
    private int ticks;
    private int sincePressed;

    /**
     * Once a tick, as the game reads its keys.
     *
     * @param down  the jump key is down
     * @param skill the skill key is on
     * @param may   a charge could begin now: he stands on the ground, is free and has the energy
     */
    public Now tick(boolean down, boolean skill, boolean may) {
        this.sincePressed = down && !this.wasDown ? 0 : Math.min(this.sincePressed + 1, TAP + 1);
        boolean oneCameDown = down && skill && !(this.wasDown && this.wasSkill);
        this.together = down && skill && (this.together || oneCameDown && this.sincePressed <= TAP);
        this.wasDown = down;
        this.wasSkill = skill;
        switch (this.phase) {
            case NONE -> {
                if (!this.together || !may) {
                    return Now.AS_PRESSED;
                }
                this.phase = Phase.WAITS;
                this.ticks = 1;
                return Now.HOLD_BACK;
            }
            case WAITS -> {
                if (!down) {
                    this.phase = Phase.NONE;
                    return Now.JUMP;
                }
                if (!skill || !may) {
                    this.phase = Phase.NONE;
                    return Now.AS_PRESSED;
                }
                if (++this.ticks <= TAP) {
                    return Now.HOLD_BACK;
                }
                this.phase = Phase.CHARGES;
                return Now.CHARGE;
            }
            case CHARGES -> {
                if (down && skill) {
                    return Now.HOLD_BACK;
                }
                this.phase = down ? Phase.SPENT : Phase.NONE;
                return Now.LET_GO;
            }
            case SPENT -> {
                // He let the skill key go first. The jump has been made, so the key that is still down is not another one.
                if (!down) {
                    this.phase = Phase.NONE;
                }
                return Now.HOLD_BACK;
            }
        }
        return Now.AS_PRESSED;
    }

    public void reset() {
        this.phase = Phase.NONE;
        this.wasDown = false;
        this.wasSkill = false;
        this.together = false;
    }
}
