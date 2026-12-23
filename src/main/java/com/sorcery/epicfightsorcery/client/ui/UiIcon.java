package com.sorcery.epicfightsorcery.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The small one-color signs on the interface's buttons, drawn from rows of characters: one
 * character is one GUI pixel. A new sign is a new entry here; every row has the same length.
 */
public enum UiIcon {

    SMALLER(
        "............",
        "............",
        "............",
        "............",
        "............",
        ".##########.",
        ".##########.",
        "............",
        "............",
        "............",
        "............",
        "............"),
    LARGER(
        "............",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        ".##########.",
        ".##########.",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        ".....##.....",
        "............"),
    /** An arrow to the left: the look before this one. */
    PREVIOUS(
        "............",
        "............",
        "......##....",
        ".....##.....",
        "....##......",
        "...##.......",
        "...##.......",
        "....##......",
        ".....##.....",
        "......##....",
        "............",
        "............"),
    /** An arrow to the right: the look after this one. */
    NEXT(
        "............",
        "............",
        "....##......",
        ".....##.....",
        "......##....",
        ".......##...",
        ".......##...",
        "......##....",
        ".....##.....",
        "....##......",
        "............",
        "............"),
    /** A closed padlock: this cannot be changed. */
    LOCKED(
        "............",
        "....####....",
        "...##..##...",
        "...#....#...",
        "...#....#...",
        "..########..",
        "..########..",
        "..###..###..",
        "..###..###..",
        "..########..",
        "..########..",
        "............"),
    /** An open eye: the element is seen in the game. */
    SHOWN(
        "............",
        "............",
        "....####....",
        "..##....##..",
        ".#...##...#.",
        "#...####...#",
        "#...####...#",
        ".#...##...#.",
        "..##....##..",
        "....####....",
        "............",
        "............"),
    /** The same eye crossed out: the element is hidden. */
    HIDDEN(
        "..........##",
        ".........##.",
        "....######..",
        "..##...##...",
        ".#....##..#.",
        "#....##....#",
        "#...##.....#",
        ".#.##.....#.",
        "..##....##..",
        ".######.....",
        "##..........",
        "#..........."),
    /** An arrow turning back: as it was at the start. */
    RESET(
        "............",
        "...#........",
        "..##........",
        ".#######....",
        "..##....##..",
        "...#.....##.",
        "..........#.",
        "..........#.",
        ".#.......##.",
        ".##.....##..",
        "..#######...",
        "............"),
    /** A line at the bottom: only the title bar stays. */
    MINIMIZE(
        "............",
        "............",
        "............",
        "............",
        "............",
        "............",
        "............",
        "............",
        "..########..",
        "..########..",
        "............",
        "............"),
    /** An empty window: opens it again. */
    RESTORE(
        "............",
        "............",
        "..########..",
        "..########..",
        "..#......#..",
        "..#......#..",
        "..#......#..",
        "..#......#..",
        "..#......#..",
        "..########..",
        "............",
        "............"),
    /** A cross: nothing of the window stays. */
    CLOSE(
        "............",
        "............",
        "..##....##..",
        "...##..##...",
        "....####....",
        ".....##.....",
        ".....##.....",
        "....####....",
        "...##..##...",
        "..##....##..",
        "............",
        "............"),
    /** Makes something shorter: a window its short view, the list on F7 only its title. */
    FOLD(
        "............",
        "............",
        "............",
        ".....##.....",
        "....####....",
        "...##..##...",
        "..##....##..",
        ".##......##.",
        "............",
        "............",
        "............",
        "............"),
    /** Makes it long again. */
    UNFOLD(
        "............",
        "............",
        "............",
        "............",
        ".##......##.",
        "..##....##..",
        "...##..##...",
        "....####....",
        ".....##.....",
        "............",
        "............",
        "............");

    /** Every sign is a square of this many pixels. */
    public static final int SIZE = 12;

    private final String[] rows;

    UiIcon(String... rows) {
        this.rows = rows;
    }

    /** For the test: the rows as they are written above. */
    String[] rows() {
        return this.rows.clone();
    }

    /** Draws the sign with its top left corner here. */
    public void draw(GuiGraphics graphics, int x, int y, int color) {
        for (int row = 0; row < this.rows.length; row++) {
            String line = this.rows[row];
            int start = line.indexOf('#');
            while (start >= 0) {
                // Neighboring characters become one rectangle.
                int end = line.indexOf('.', start);
                if (end < 0) {
                    end = line.length();
                }
                graphics.fill(x + start, y + row, x + end, y + row + 1, color);
                start = line.indexOf('#', end);
            }
        }
    }
}
