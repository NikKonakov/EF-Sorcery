package com.sorcery.epicfightsorcery.client.book;

/**
 * The book's colours as 0xAARRGGBB, taken from the purple and gold of the
 * tab sprites. They are looks, not balance, so they are constants and not config.
 */
final class BookColors {

    static final int PANEL = 0xF0140F1E;
    static final int PANEL_BORDER = 0xFF7A5CC8;
    static final int RULE = 0xFF3A2F55;

    static final int BOX = 0xFF1E1730;
    static final int BOX_HOVER = 0xFF2B2145;
    static final int BOX_LOCKED = 0xFF120E1B;
    static final int BOX_BORDER = 0xFF4A3B78;

    static final int TEXT = 0xFFE6E0F0;
    static final int TEXT_DIM = 0xFF8E86A0;
    static final int GOLD = 0xFFE8C36A;
    static final int GREEN = 0xFF6FD98A;

    /** The living question marks. No other text of the book may use this violet. */
    static final int MARK = 0xFFD06BFF;
    static final int MARK_SHADE = 0xFF4B1470;

    /** Behind a hint: the page's colour, but not see-through. */
    static final int HINT = 0xFF140F1E;

    private BookColors() {
    }
}
