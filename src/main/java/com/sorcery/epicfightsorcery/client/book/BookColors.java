package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.core.data.SorceryPath;

/**
 * The book's colours as 0xAARRGGBB, taken from the purple and gold of the
 * tab sprites. They are looks, not balance, so they are constants and not config.
 */
final class BookColors {

    static final int PANEL_BORDER = 0xFF7A5CC8;
    static final int RULE = 0xFF3A2F55;

    /** Behind text, so that no star shines through a letter. */
    static final int PLATE = 0xDC050409;

    static final int BOX = 0xFF161026;
    static final int BOX_HOVER = 0xFF2B2145;
    /** The ground of a box with a skill the player has chosen, so that it stands out from one he could choose. */
    static final int BOX_TAKEN = 0xFF5A4012;

    static final int TEXT = 0xFFE6E0F0;
    static final int TEXT_DIM = 0xFFA098B4;
    static final int GOLD = 0xFFE8C36A;
    static final int GREEN = 0xFF6FD98A;
    /** Where a style is weak. */
    static final int WEAK = 0xFFE07A6A;

    /** The living question marks. No other text of the book may use this violet. */
    static final int MARK = 0xFFD06BFF;
    static final int MARK_SHADE = 0xFF4B1470;

    /** The two numbers under the fire: the violet and the blue of the HUD bars, lighter, because this is text. */
    static final int CURSED_ENERGY = 0xFFB79CFF;
    static final int FOCUS = 0xFF6FB2FF;

    /** Each path has its colour: warm for Human, violet for Sorcerer, cold for Heavenly Restriction. */
    static int of(SorceryPath path) {
        return switch (path) {
            case HUMAN -> 0xFFF0B45A;
            case SORCERER -> 0xFFA97BFF;
            case HEAVENLY_RESTRICTION -> 0xFF6FB6F2;
        };
    }

    /** The lines of the diagram: behind the player, and still closed. */
    static final int LINK = 0xFF8F63F0;
    static final int LINK_CLOSED = 0xFF7A68B0;

    private BookColors() {
    }
}
