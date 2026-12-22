package com.sorcery.epicfightsorcery.testui;

import java.util.ArrayList;
import java.util.List;

/**
 * How the groups of the test panel are set next to each other, as plain arithmetic.
 * <p>
 * The panel has more lines than a screen is high at a large GUI scale. So the groups are laid
 * out in columns: a group goes under the one before it while it fits into the height the panel
 * may take, and otherwise starts a new column. A group is never split.
 */
public final class TestPanelLayout {
    private TestPanelLayout() {}

    /** Tunes the height of one line of text, in GUI pixels. Minecraft's letters are 8 high. */
    public static final int LINE_HEIGHT = 9;
    /** Tunes the free space between two groups in a column. */
    public static final int SECTION_GAP = 3;

    /** The height of a group: its title and its rows. */
    public static int sectionHeight(int rows) {
        return (1 + Math.max(0, rows)) * LINE_HEIGHT;
    }

    /**
     * The column of each group, counted from 0, in the order the groups are given.
     *
     * @param sectionHeights the height of each group
     * @param maxHeight      the height a column may have; a group higher than this still gets a
     *                       column of its own
     */
    public static List<Integer> columns(List<Integer> sectionHeights, int maxHeight) {
        List<Integer> columns = new ArrayList<>();
        int column = 0;
        int used = 0;
        for (int height : sectionHeights) {
            int needed = used == 0 ? height : used + SECTION_GAP + height;
            if (used > 0 && needed > maxHeight) {
                column++;
                used = height;
            } else {
                used = needed;
            }
            columns.add(column);
        }
        return columns;
    }

    /** The height of the highest column for this layout. */
    public static int height(List<Integer> sectionHeights, List<Integer> columns) {
        int highest = 0;
        int used = 0;
        int current = -1;
        for (int i = 0; i < sectionHeights.size(); i++) {
            if (columns.get(i) != current) {
                current = columns.get(i);
                used = sectionHeights.get(i);
            } else {
                used += SECTION_GAP + sectionHeights.get(i);
            }
            highest = Math.max(highest, used);
        }
        return highest;
    }

    // =====================================================================
    // A panel too large for the screen is drawn smaller
    // =====================================================================

    /**
     * Tunes the sizes the panel may be drawn at, largest first: full size, then smaller steps.
     * The drawing code takes the first one at which the whole panel is on the screen. Below
     * half size the letters cannot be read, so the list ends there.
     */
    public static final float[] SCALES = {1.0F, 0.85F, 0.75F, 0.66F, 0.5F};

    /**
     * The height a column of groups may have when the panel is drawn at this scale. A panel
     * drawn smaller has room for more lines, so its columns may be higher.
     *
     * @param screenHeight the screen's height in GUI pixels
     * @param scale        the size the panel is drawn at, 1 = full size
     * @param margin       the free space kept at the top and at the bottom of the screen
     * @param chrome       the panel's own height apart from the groups: padding and header, unscaled
     */
    public static int columnRoom(int screenHeight, float scale, int margin, int chrome) {
        return (int) Math.floor((screenHeight - 2 * margin) / scale) - chrome;
    }

    /** True when a panel of this unscaled size, drawn at this scale, is on the screen as a whole. */
    public static boolean fits(int width, int height, float scale, int screenWidth, int screenHeight, int margin) {
        return scaled(width, scale) <= screenWidth - 2 * margin && scaled(height, scale) <= screenHeight - 2 * margin;
    }

    /** A length in GUI pixels after scaling, rounded up so the last pixel row is never lost. */
    public static int scaled(int length, float scale) {
        return (int) Math.ceil(length * scale);
    }
}
