package com.sorcery.epicfightsorcery.energy.skills;

/** The Surface Stride of one player on one side of the game: does the fluid hold him, and has lava still a moment for him? Plain Java, for its test. */
public final class StrideState {

    /** What is under his soles. */
    public enum Under { AIR, GROUND, WATER, LAVA }

    private boolean holds;
    private int onLava;
    private boolean hasLeftLava;

    /**
     * Once a tick.
     *
     * @param may      he has the skill, asks for it and can pay
     * @param runs     he sprints: that is how it begins
     * @param mostLava ticks for which lava holds him
     */
    public void tick(boolean may, boolean runs, Under under, int mostLava) {
        if (under == Under.LAVA) {
            this.onLava++;
        } else if (this.onLava > 0) {
            // One hop off it: until he has stood on ground or water it does not hold him again.
            this.hasLeftLava = true;
        }
        if (under == Under.GROUND || under == Under.WATER) {
            this.onLava = 0;
            this.hasLeftLava = false;
        }
        boolean goesOn = this.holds && under != Under.GROUND && (under != Under.LAVA || this.onLava < mostLava);
        this.holds = may && (runs && under != Under.LAVA || goesOn);
    }

    public boolean holdsOnWater() {
        return this.holds;
    }

    public boolean holdsOnLava() {
        return this.holds && !this.hasLeftLava;
    }
}
