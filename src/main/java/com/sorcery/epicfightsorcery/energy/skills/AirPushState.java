package com.sorcery.epicfightsorcery.energy.skills;

/**
 * How many pushes off the air one player has left ({@link AirPushes}). They come with a jump of his own, not with a fall off an edge or a throw; a blow that hurts
 * takes them, and the ground gives them back. Plain Java, no Minecraft. Kept on the server in {@link CursedJumpState}.
 */
public final class AirPushState {

    /** A jump begins before his feet leave the ground, and on a slow line long before the server sees them leave it. */
    private static final int WAITS_FOR_THE_AIR = 30;
    /** So long after a blow the ground gives nothing back: a throw comes late, and to the game it looks like a jump. */
    private static final int A_BLOW_THROWS = 10;
    /** Ticks from one push to the next: the first leg has to be down before the other one is. */
    static final int BETWEEN_TWO = 4;

    private boolean jumped;
    private boolean leftTheGround;
    private boolean taken;
    private int onTheGround;
    private int used;
    private int sinceBlow;
    private int sincePush = BETWEEN_TWO;

    /** He jumps by himself. @return false when that jump is known already: the game reports the cursed one a second time, once his feet leave the ground */
    public boolean jumps() {
        if (this.jumped && !this.leftTheGround) {
            return false;
        }
        this.jumped = true;
        this.leftTheGround = false;
        this.onTheGround = 0;
        this.used = 0;
        return true;
    }

    /** Once a tick. @param caught water, a ladder, a mount or wings: his jump is over, and what comes after it is no jump */
    public void tick(boolean onGround, boolean caught) {
        this.sinceBlow++;
        this.sincePush++;
        if (caught) {
            this.jumped = false;
        }
        if (!onGround) {
            this.leftTheGround = true;
            return;
        }
        if (this.leftTheGround || ++this.onTheGround >= WAITS_FOR_THE_AIR) {
            this.jumped = false;
        }
        if (this.sinceBlow > A_BLOW_THROWS) {
            this.taken = false;
        }
    }

    /** None are left until he stands again: a blow has hurt him, or he flies at an enemy. */
    public void areTaken() {
        this.taken = true;
        this.sinceBlow = 0;
    }

    /** @param most how many one jump gives */
    public int left(int most) {
        return this.jumped && !this.taken ? Math.max(0, most - this.used) : 0;
    }

    /** One of them is used. @return false when none is left, or the last one was only just now */
    public boolean takesOne(int most) {
        if (left(most) == 0 || this.sincePush < BETWEEN_TWO) {
            return false;
        }
        this.used++;
        this.sincePush = 0;
        return true;
    }

    /** Was the last one taken among the first so many of this jump? Those of a vow cost nothing. Asked after {@link #takesOne}. */
    public boolean isAmongTheFirst(int many) {
        return this.used <= many;
    }

    /** The first is with the right leg, the next one with the left. Asked after {@link #takesOne}. */
    public boolean isWithTheRightLeg() {
        return this.used % 2 == 1;
    }
}
