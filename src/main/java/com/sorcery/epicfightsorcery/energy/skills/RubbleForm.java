package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.DamageKey;

/**
 * The two forms of the Rubble. The author: "one block is the base form, the big chunk is the strengthened form". Each has a drawing of its own,
 * so the moments of the move stand here, in seconds of its clip, and the size and the place of the stone in blocks.
 * <p>
 * Plain Java, so that {@code RubbleRulesTest} can check the moments against each other.
 */
public enum RubbleForm {
    BLOCK("one block", DamageKey.RUBBLE_BLOCK, 0.80, 1.04F, 2.94F, 3.45F, 4.08F, 4.80F, 0.78, 2.18, 0.42, 0.42, 20.0F, 150.0F),
    CHUNK("the big chunk", DamageKey.RUBBLE_CHUNK, 1.50, 0.80F, 2.90F, 3.69F, 4.32F, 5.05F, 0.71, 2.41, 0.94, 0.47, 17.0F, 17.0F);

    private final String shownName;
    private final DamageKey damage;
    private final double tornAhead;
    private final float tears;
    private final float charges;
    private final float windsUp;
    private final float releases;
    private final float free;
    private final double leavesAhead;
    private final double leavesUp;
    private final double halfWidth;
    private final double halfHeight;
    private final float tilt;
    private final float turns;

    RubbleForm(String shownName, DamageKey damage, double tornAhead, float tears, float charges, float windsUp, float releases, float free,
               double leavesAhead, double leavesUp, double halfWidth, double halfHeight, float tilt, float turns) {
        this.shownName = shownName;
        this.damage = damage;
        this.tornAhead = tornAhead;
        this.tears = tears;
        this.charges = charges;
        this.windsUp = windsUp;
        this.releases = releases;
        this.free = free;
        this.leavesAhead = leavesAhead;
        this.leavesUp = leavesUp;
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;
        this.tilt = tilt;
        this.turns = turns;
    }

    /** As a tester reads it in the fight log and on the test panel. */
    public String shownName() {
        return this.shownName;
    }

    public DamageKey damage() {
        return this.damage;
    }

    /** Blocks ahead of him at which the ground gives. */
    public double tornAhead() {
        return this.tornAhead;
    }

    /** The second pull: the stone comes loose. */
    public float tears() {
        return this.tears;
    }

    /** It lies over his head and the cursed energy goes in; here he pays. */
    public float charges() {
        return this.charges;
    }

    /** He leans back for the throw, and from here on he cannot turn. */
    public float windsUp() {
        return this.windsUp;
    }

    public float releases() {
        return this.releases;
    }

    /** From here on he can do something else. */
    public float free() {
        return this.free;
    }

    /** Where the middle of the stone is when it leaves his hands: blocks ahead of his feet. */
    public double leavesAhead() {
        return this.leavesAhead;
    }

    /** The same, blocks above them. */
    public double leavesUp() {
        return this.leavesUp;
    }

    /** From its middle to its side, in blocks. */
    public double halfWidth() {
        return this.halfWidth;
    }

    public double halfHeight() {
        return this.halfHeight;
    }

    /** Degrees its front edge hangs down so many seconds after it has left his hands. */
    public float tilt(float seconds) {
        return this.tilt + this.turns * seconds;
    }
}
