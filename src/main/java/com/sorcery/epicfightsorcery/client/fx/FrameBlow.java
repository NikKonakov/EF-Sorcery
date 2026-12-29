package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import java.util.Arrays;
import java.util.Optional;

/**
 * The blows with an impact frame ({@link ImpactFrame}), one for each style, and the two tones of it. The author has named the four. Each can become
 * a Black Flash too, and is drawn as one then.
 * <p>
 * No tone is red: red belongs to the Black Flash alone, also when the Brawler's own colour is set to red. Plain Java, proven by {@code FrameBlowTest}.
 */
enum FrameBlow {
    BASE(SpecialHit.FLYING_KICK, 0xE6EDF4, 0x18222F),
    BRAWLER(SpecialHit.FINAL_BLOW, 0xFFE2F1, 0x42093A),
    POWERHOUSE(SpecialHit.DROPKICK, 0xFFF0CC, 0x3A2604),
    TRICKSTER(SpecialHit.CHASE_HEADBUTT, 0xDCFBF2, 0x05322A);

    /** Seconds it stands: about four pictures of sixty in a second. */
    static final double LASTS = 0.07;
    /** So many blocks round the blow, and what that may be at least and at most as a share of the height of the screen. */
    private static final double BLOCKS = 1.5;
    private static final double LEAST = 0.20;
    private static final double MOST = 0.40;

    private final SpecialHit blow;
    private final int paper;
    private final int ink;

    FrameBlow(SpecialHit blow, int paper, int ink) {
        this.blow = blow;
        this.paper = paper;
        this.ink = ink;
    }

    /** Empty for a blow without one. */
    static Optional<FrameBlow> of(SpecialHit blow) {
        return Arrays.stream(values()).filter(frame -> frame.blow == blow).findFirst();
    }

    SpecialHit blow() {
        return blow;
    }

    int paper() {
        return paper;
    }

    int ink() {
        return ink;
    }

    /**
     * How far it reaches round the blow, as a share of the height of the screen.
     *
     * @param before how far before the eyes the blow is, in blocks
     * @param zoom   how large a block one block away is, as in the game's own projection
     */
    static double reach(double before, double zoom) {
        return Math.clamp(BLOCKS * zoom / (2.0 * Math.max(before, 0.1)), LEAST, MOST);
    }
}
