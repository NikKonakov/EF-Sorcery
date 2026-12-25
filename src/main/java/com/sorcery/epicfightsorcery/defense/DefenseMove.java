package com.sorcery.epicfightsorcery.defense;

/**
 * What the one dodge key does with bare hands. A dash brings the player to the enemy, a dodge saves him from a
 * blow (the author's pick of Dec 24: one key, the direction decides). Plain Java, tested by {@code DefenseRulesTest}.
 */
public enum DefenseMove {
    /** Forward, also slantwise: closes the distance. */
    DASH,
    LEFT,
    RIGHT,
    /** Away from the enemy, and with no movement key held. */
    BACK;

    /** Closer to straight sideways than to a slant. */
    private static final float SIDEWAYS_FROM = 67.5F;

    public boolean isDodge() {
        return this != DASH;
    }

    /**
     * @param backward Epic Fight's own word for the way: the backward key is held, or none
     * @param way      degrees from where the player looks to where he goes, -180 to 180; below 0 is to his left
     */
    public static DefenseMove of(boolean backward, float way) {
        if (backward) {
            return BACK;
        }
        if (Math.abs(way) < SIDEWAYS_FROM) {
            return DASH;
        }
        return way < 0.0F ? LEFT : RIGHT;
    }
}
