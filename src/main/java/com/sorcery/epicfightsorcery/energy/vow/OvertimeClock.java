package com.sorcery.epicfightsorcery.energy.vow;

/**
 * How long the fight of a player with the vow of Overtime has lasted and how many he has fought in it at once. Plain Java: {@link Overtime} tells it once a
 * tick what is so.
 */
public final class OvertimeClock {

    /** What the vow makes of his strength now. */
    public enum Phase {
        /** The beginning of a fight, and the first blow of one: he holds back. */
        SEALED,
        /** Several enemies, and the fight is not long yet. */
        PLAIN,
        /** One enemy alone, or a long fight: he is stronger. */
        OPEN
    }

    private int ticks;
    private int mostAtOnce;

    /** Once a tick. A fight that is over is forgotten. */
    void tick(boolean inCombat, int opponents) {
        if (!inCombat) {
            this.ticks = 0;
            this.mostAtOnce = 0;
            return;
        }
        this.ticks++;
        this.mostAtOnce = Math.max(this.mostAtOnce, opponents);
    }

    /**
     * @param sealedTicks how long he holds back at the start
     * @param lateTicks   from when on a fight counts as long
     */
    Phase phase(int sealedTicks, int lateTicks) {
        if (this.ticks < sealedTicks) {
            return Phase.SEALED;
        }
        return this.mostAtOnce <= 1 || this.ticks >= lateTicks ? Phase.OPEN : Phase.PLAIN;
    }

    int ticks() {
        return this.ticks;
    }
}
