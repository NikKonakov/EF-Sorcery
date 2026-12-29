package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;

/**
 * The colours of the effects, from the darkest edge to the bright middle, as they are in the effects' texture. The small blocks
 * that fly about bring their colour from here.
 * <p>
 * A colour says which energy it is, the shape says who strikes: blue is the Focus, violet is cursed energy, and a blow
 * without either is white with an edge in the colour of its style. Base has steel, so that nobody takes it for the Focus.
 */
enum EffectColors {
    BASE(0x43536B, 0x8797AC, 0xB2C2D4, 0xE1E7EE, 0xFFFFFF),
    /** Raspberry and not red, which is the Black Flash; its light steps are nearly white, so that nobody takes it for the violet of cursed energy. */
    BRAWLER(0xB8146A, 0xE0489A, 0xFF86C0, 0xFFD0E6, 0xFFFFFF),
    /** The red of before, for {@link BrawlerColour#RED}. */
    RED_BRAWLER(0xC4182F, 0xE8545C, 0xFF7A78, 0xFFCCCB, 0xFFFFFF),
    POWERHOUSE(0xC87408, 0xEAA834, 0xFFC850, 0xFFEABC, 0xFFFFFF),
    TRICKSTER(0x0B8E74, 0x4ECCAE, 0x78F2D2, 0xCBFAED, 0xFFFFFF),
    FOCUS(0x0B2A78, 0x1D56C8, 0x2F7BEA, 0x74C2FF, 0xEAFBFF),
    CURSED_ENERGY(0x24104F, 0x6032C4, 0x7D45EF, 0xB58BFF, 0xF2E8FF),
    /** No energy at all: what a body can do by itself. */
    WHITE(0x3A3350, 0x857D9B, 0xBDB6CE, 0xE6E1F0, 0xFFFFFF),
    /** The lock of a timed hit. */
    GOLD(0x5E3206, 0xB07A1E, 0xE59A1F, 0xF4C84E, 0xFFF6CC),
    /** A curse on a mob. */
    CURSE(0x2A040C, 0x6A0E20, 0xC2243C, 0xF0564F, 0xFFC9B8),
    /** Black Flash, and nothing else in the mod. */
    BLACK_FLASH(0x08040A, 0x3A0412, 0xD0142C, 0xFF4A44, 0xFFE9E2),
    /** The player's own body: his heart, and the side a blow came from. */
    BLOOD(0x2A040C, 0x6A0E20, 0xC2243C, 0xF0564F, 0xFFC9B8),
    /** What is left when the energy is gone. */
    ASH(0x2A2733, 0x5B5668, 0x8C8799, 0xC3BFCC, 0xF1EFF5),
    /** A new step. */
    STEP_YELLOW(0x7A4E08, 0xD08A10, 0xF7C21E, 0xFFE45C, 0xFFFCD6),
    STEP_GREEN(0x0F5A1E, 0x1E9A34, 0x4ED34A, 0xA6F56A, 0xF2FFD8);

    private final int[] fromDark;

    EffectColors(int... fromDark) {
        this.fromDark = fromDark;
    }

    static EffectColors of(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> BASE;
            case STEP_IN -> BrawlerColour.RED.isOn() ? RED_BRAWLER : BRAWLER;
            case BRACED -> POWERHOUSE;
            case FOLDING -> TRICKSTER;
        };
    }

    /** @param brightness from 0, the edge, to 4, the middle; what is beyond is taken as the nearest one */
    int at(int brightness) {
        return fromDark[Math.clamp(brightness, 0, fromDark.length - 1)];
    }
}
