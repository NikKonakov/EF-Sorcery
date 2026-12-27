package com.sorcery.epicfightsorcery.client.book;

/**
 * The letters of Minecraft's own font as pixels, for a name whose letters themselves move ({@link BurningWord}). They come from the font's picture, with the
 * widths the game works out from it. It knows the plain English letters only. No Minecraft classes, so that it can be tested without the game.
 *
 * @param lit the picture row by row: true where a letter is
 */
record FontLetters(boolean[] lit) {
    static final int HEIGHT = 8;
    static final int SHEET = 128;
    private static final int LETTERS_IN_A_ROW = 16;
    private static final int CELL = SHEET / LETTERS_IN_A_ROW;
    private static final char FIRST = '!';
    private static final char LAST = '~';
    private static final int SPACE = 4;

    boolean knows(String text) {
        return text.chars().allMatch(letter -> letter == ' ' || letter >= FIRST && letter <= LAST);
    }

    /** As wide as the game draws it, the empty column after the last letter included. */
    int width(String text) {
        return text.chars().map(this::width).sum();
    }

    private int width(int letter) {
        if (letter == ' ') {
            return SPACE;
        }
        for (int column = CELL - 1; column >= 0; column--) {
            for (int row = 0; row < HEIGHT; row++) {
                if (this.isLit(letter, column, row)) {
                    return column + 2;
                }
            }
        }
        return 1;
    }

    private boolean isLit(int letter, int column, int row) {
        return this.lit[(letter / LETTERS_IN_A_ROW * CELL + row) * SHEET + letter % LETTERS_IN_A_ROW * CELL + column];
    }

    /** The text row by row, {@link #HEIGHT} rows. */
    boolean[] write(String text) {
        int width = this.width(text);
        boolean[] written = new boolean[width * HEIGHT];
        int x = 0;
        for (int letter : text.chars().toArray()) {
            for (int i = 0; letter != ' ' && i < (this.width(letter) - 1) * HEIGHT; i++) {
                int column = i / HEIGHT;
                written[i % HEIGHT * width + x + column] = this.isLit(letter, column, i % HEIGHT);
            }
            x += this.width(letter);
        }
        return written;
    }
}
