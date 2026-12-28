package com.sorcery.epicfightsorcery.combat.stance;

/**
 * Whether a player's entry into the stance is being shown, on one client: once per stance, from its beginning, and
 * never again in the same stance after something broke it off. Plain Java, no game classes.
 * <p>
 * {@code client/EntryIntoStance} asks it up to twice in a tick, so asking twice changes nothing.
 */
public final class EntryShow {

    /** The number of the entry the server drew; 0 while no stance is being taken. */
    private int number;
    private boolean started;
    private boolean over = true;
    private boolean walked;

    /**
     * What the client sees of the player now.
     *
     * @param drawn  the number of the entry, 0 while he takes no stance
     * @param onFeet he stands, walks or runs, and is not in the middle of a blow, a dodge or a jump
     * @param walks  he walks or runs
     */
    public void look(int drawn, boolean onFeet, boolean walks) {
        if (drawn != this.number) {
            this.number = drawn;
            this.started = false;
            this.over = drawn == 0;
            this.walked = false;
        }
        this.walked |= walks;
        if (!onFeet) {
            this.over = true;
        }
    }

    /** Which entry the player takes the stance with; only asked while it is not over. */
    public int number() {
        return this.number;
    }

    /** The clip has run to its end or was broken off, or there is no stance. */
    public boolean isOver() {
        return this.over;
    }

    /** The clip is on him, and he has walked in it: from then on it moves only his upper half, also when he stands again. */
    public boolean leavesHimHisLegs() {
        return this.started && !this.over && this.walked;
    }

    /**
     * Is the clip to be shown now?
     *
     * @param handsAreFree he holds no block, eats nothing and swings at no block of the world
     * @param plays        the clip is on the player already
     */
    public boolean goesOn(boolean handsAreFree, boolean plays) {
        if (!handsAreFree || this.started && !plays) {
            this.over = true;
        }
        this.started |= plays;
        return !this.over;
    }
}
