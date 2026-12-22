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
    // A panel too large for its share of the screen is drawn smaller
    // =====================================================================

    /**
     * Tunes how much of the screen's width the panel may take: half. The panel lies over the
     * game, so it must leave the fight visible and leave room to be dragged somewhere.
     */
    public static final float WIDTH_SHARE = 0.5F;

    /** Tunes the smallest size the panel is drawn at: half. Below that the letters cannot be read. */
    public static final float SMALLEST_SCALE = 0.5F;

    /**
     * The sizes the panel may be drawn at, largest first, 1 = full size.
     * <p>
     * Minecraft draws one GUI pixel as "GUI Scale" screen pixels. Only a size that keeps a GUI
     * pixel a whole number of screen pixels gives letters of even thickness, so at GUI scale 4
     * the sizes are 1, 3/4 and 1/2, and at GUI scale 2 they are 1 and 1/2.
     *
     * @param guiScale the "GUI Scale" in use: screen pixels per GUI pixel, 1 or more
     */
    public static float[] scalesFor(int guiScale) {
        int full = Math.max(1, guiScale);
        int smallest = (int) Math.ceil(full * SMALLEST_SCALE);
        float[] scales = new float[full - smallest + 1];
        for (int i = 0; i < scales.length; i++) {
            scales[i] = (full - i) / (float) full;
        }
        return scales;
    }

    /** Measures the panel for a column height: answers its width and height in unscaled GUI pixels. */
    @FunctionalInterface
    public interface Sizer {
        int[] size(int columnRoom);
    }

    /**
     * The size the panel is drawn at on this screen: the largest of {@code scales} at which the
     * panel takes no more than {@link #WIDTH_SHARE} of the screen's width and is not higher than
     * the screen. A smaller panel may have higher columns, so it is measured again for every
     * size. When no size does it, the smallest is taken: it covers the least.
     *
     * @param scales largest first, as {@link #scalesFor} gives them
     * @param sizer  measures the panel for a column height
     * @param margin the free space kept at each edge of the screen
     * @param chrome the panel's own height apart from the groups: padding and header, unscaled
     */
    public static float pickScale(float[] scales, Sizer sizer, int screenWidth, int screenHeight, int margin, int chrome) {
        int maxWidth = Math.round(screenWidth * WIDTH_SHARE);
        int maxHeight = screenHeight - 2 * margin;
        for (float scale : scales) {
            int[] size = sizer.size(columnRoom(screenHeight, scale, margin, chrome));
            if (scaled(size[0], scale) <= maxWidth && scaled(size[1], scale) <= maxHeight) {
                return scale;
            }
        }
        return scales[scales.length - 1];
    }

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

    /** A length in GUI pixels after scaling, rounded up so the last pixel row is never lost. */
    public static int scaled(int length, float scale) {
        return (int) Math.ceil(length * scale);
    }
}
