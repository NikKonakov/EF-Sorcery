package com.sorcery.epicfightsorcery.client;

/**
 * When the music of the Zone begins and how it stops, told tick by tick. It stands apart from {@link ZoneMusic}, which plays the files,
 * so that a unit test can go through a Zone, a portal, a death and the switch without a running game.
 */
final class ZoneMusicCue {

    /** What {@link ZoneMusic} has to do in this tick. */
    enum Cue {
        NOTHING,
        /** The start and the loop, in the same moment. */
        BEGINS,
        /** What plays fades and the end piece is heard. */
        ENDS,
        /** What plays fades, an end piece too, and nothing follows. */
        IS_CUT
    }

    /** A portal makes a new player, of whom this client hears a moment later that he is in the Zone. So long the music plays on. */
    static final int NEW_PLAYER_TICKS = 20;

    private boolean plays;
    /** An end piece may still be heard when the Zone is over. */
    private boolean isAnythingHeard;
    private int waits;

    /**
     * @param mayHear     he is alive, in a world and has the music switched on: nothing plays over a death
     * @param isNewPlayer he is another object than in the tick before
     * @param isInZone    what this client knows of him
     */
    Cue tick(boolean mayHear, boolean isNewPlayer, boolean isInZone) {
        // Counted in every tick and not only at the end of a Zone, or the first Zone after joining a world would end this much late.
        this.waits = isNewPlayer ? NEW_PLAYER_TICKS : Math.max(0, this.waits - 1);
        if (!mayHear) {
            boolean isCut = this.isAnythingHeard;
            this.plays = false;
            this.isAnythingHeard = false;
            return isCut ? Cue.IS_CUT : Cue.NOTHING;
        }
        if (isInZone == this.plays || !isInZone && this.waits > 0) {
            return Cue.NOTHING;
        }
        this.plays = isInZone;
        this.isAnythingHeard = true;
        return isInZone ? Cue.BEGINS : Cue.ENDS;
    }

    /** Whether the music of a Zone is on now. */
    boolean plays() {
        return this.plays;
    }
}
