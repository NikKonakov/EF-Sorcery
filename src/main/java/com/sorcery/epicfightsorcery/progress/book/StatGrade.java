package com.sorcery.epicfightsorcery.progress.book;

/**
 * The letter scale of the technique stat circle with its colours
 * (design doc section 8, "Scale and colors"). A higher letter is better.
 */
public enum StatGrade {

    E("E", 1, 0xFFE8483F),        // red
    D("D", 2, 0xFFFF9A3C),        // orange
    C("C", 3, 0xFFFFE94A),        // yellow
    B("B", 4, 0xFFA8E63C),        // lime
    A("A", 5, 0xFF3CCB5A),        // green
    S("S", 6, 0xFFFFC83D),        // gold
    /** "No limit". It sits outside the point budget, so it counts as 0 points. */
    INFINITE("\u221E", 0, 0xFFB05CFF); // purple

    /** The most points one stat can cost: an S. The circle's outer ring. */
    public static final int MAX_POINTS = 6;

    private final String letter;
    private final int points;
    private final int color;

    StatGrade(String letter, int points, int color) {
        this.letter = letter;
        this.points = points;
        this.color = color;
    }

    public String letter() {
        return this.letter;
    }

    /** Cost in the technique's point budget: E = 1 up to S = 6. */
    public int points() {
        return this.points;
    }

    /** Colour as 0xAARRGGBB, ready for GuiGraphics. */
    public int color() {
        return this.color;
    }

    /** How far from the centre this grade sits on the circle, in points. */
    public int ringPoints() {
        return this == INFINITE ? MAX_POINTS + 1 : this.points;
    }
}
