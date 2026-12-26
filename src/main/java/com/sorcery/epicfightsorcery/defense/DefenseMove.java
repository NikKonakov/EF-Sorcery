package com.sorcery.epicfightsorcery.defense;

/**
 * What the one dodge key does with bare hands. A dash brings the player to the enemy, a dodge saves him from a
 * blow (the author's pick of Dec 24: one key, the direction decides). Plain Java, tested by {@code DefenseRulesTest}.
 */
public enum DefenseMove {
    /** Straight forward: closes the distance. */
    DASH,
    /** Forward and aside: past the shoulder of the enemy, and round to face him. In all else a dodge to that side. */
    SLANT_LEFT,
    SLANT_RIGHT,
    LEFT,
    RIGHT,
    /** Away from the enemy, and with no movement key held. */
    BACK;

    /** The keys give 0, 45 and 90 degrees; each way has the half up to the next. */
    private static final float SLANTING_FROM = 22.5F;
    private static final float SIDEWAYS_FROM = 67.5F;

    public boolean isDodge() {
        return this != DASH;
    }

    public boolean isSlant() {
        return this == SLANT_LEFT || this == SLANT_RIGHT;
    }

    /** To which side it goes: -1 left, 1 right, 0 neither. */
    public int side() {
        return switch (this) {
            case LEFT, SLANT_LEFT -> -1;
            case RIGHT, SLANT_RIGHT -> 1;
            case DASH, BACK -> 0;
        };
    }

    /** For a slant the dodge straight to the same side, whose price, rest and protection it has; every other move is itself. */
    public DefenseMove withoutSlant() {
        return switch (this) {
            case SLANT_LEFT -> LEFT;
            case SLANT_RIGHT -> RIGHT;
            default -> this;
        };
    }

    /**
     * @param backward Epic Fight's own word for the way: the backward key is held, or none
     * @param way      degrees from where the player looks to where he goes, -180 to 180; below 0 is to his left
     */
    public static DefenseMove of(boolean backward, float way) {
        if (backward) {
            return BACK;
        }
        if (Math.abs(way) < SLANTING_FROM) {
            return DASH;
        }
        if (Math.abs(way) < SIDEWAYS_FROM) {
            return way < 0.0F ? SLANT_LEFT : SLANT_RIGHT;
        }
        return way < 0.0F ? LEFT : RIGHT;
    }
}
