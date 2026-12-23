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
     * Tunes how much of the screen's width the panel aims to take at most while the player has
     * given it no size: a third. The panel lies over the game, so it must leave the fight
     * visible. At half the width, the first value, the author found it too large (2026-12-22).
     * It is an aim, not a promise: where no readable size keeps to it, as in the 427x240
     * development window at GUI scale 2, the smallest size is taken and the panel is wider.
     */
    public static final float WIDTH_SHARE = 1.0F / 3.0F;

    /** Tunes the smallest size the panel picks by itself where the GUI scale is 1 to 4: half. */
    public static final float SMALLEST_SCALE = 0.5F;

    /**
     * The fewest screen pixels one pixel of a letter may take at a GUI scale above 4. Two keeps
     * the letters as large as the game's own text at GUI scale 2, which is readable.
     */
    private static final int SMALLEST_SCREEN_PIXELS = 2;

    /**
     * The sizes the panel may pick by itself, largest first, 1 = full size.
     * <p>
     * Minecraft draws one GUI pixel as "GUI Scale" screen pixels. Only a size that keeps a GUI
     * pixel a whole number of screen pixels gives letters of even thickness, so at GUI scale 4
     * the sizes are 1, 3/4 and 1/2, and at GUI scale 2 they are 1 and 1/2.
     * <p>
     * The smallest is half size, or two screen pixels per GUI pixel where that is smaller: at
     * GUI scale 6, which the game picks by itself on a 2560x1440 screen, the sizes go down to
     * 1/3. The screen has only 427x240 GUI pixels there, and at half size the panel covered
     * nearly half of it.
     *
     * @param guiScale the "GUI Scale" in use: screen pixels per GUI pixel, 1 or more
     */
    public static float[] scalesFor(int guiScale) {
        int full = Math.max(1, guiScale);
        int smallest = Math.min((int) Math.ceil(full * SMALLEST_SCALE), SMALLEST_SCREEN_PIXELS);
        float[] scales = new float[full - smallest + 1];
        for (int i = 0; i < scales.length; i++) {
            scales[i] = (full - i) / (float) full;
        }
        return scales;
    }

    /**
     * Tunes the size the panel starts at while the player has not given it one: about 70% of
     * full size, and less on a screen where that takes more than {@link #WIDTH_SHARE}.
     */
    public static final float START_SIZE = 0.7F;

    /**
     * The sizes to try for a panel the player has not sized, largest first: those of
     * {@link #scalesFor} that are not above the starting size. The first is the even-lettered
     * size nearest to {@link #START_SIZE}, the smaller one when two are equally near: 3/4 at
     * GUI scale 4, 2/3 at GUI scales 3 and 6, 1/2 at GUI scale 2. The rest follow, for a
     * screen on which even that is too large.
     * <p>
     * After the even-lettered sizes come the steps of 10% below the last of them, down to
     * 30%, as long as a GUI pixel is still one and a half screen pixels. At GUI scale 4, which
     * the game picks on a 1920x1080 screen, that adds 40%: the letters are a little uneven
     * there, but at half size the real panel needs two columns and more than half the width.
     * At GUI scale 2 nothing is added: half size is one screen pixel already.
     */
    public static float[] startScales(int guiScale) {
        float[] crisp = crispStartScales(guiScale);
        int full = Math.max(1, guiScale);
        // The whole tenths below the last even-lettered size: 0.5 gives 40 and 30, 1/3 gives 30.
        int firstPercent = (int) Math.ceil(crisp[crisp.length - 1] * 100.0F - 0.001F) - 1;
        firstPercent -= firstPercent % 10;
        int count = 0;
        for (int percent = firstPercent; percent >= 30; percent -= 10) {
            if (percent / 100.0F * full >= SMALLEST_UNEVEN_SCREEN_PIXELS) {
                count++;
            }
        }
        float[] scales = new float[crisp.length + count];
        System.arraycopy(crisp, 0, scales, 0, crisp.length);
        for (int i = 0; i < count; i++) {
            scales[crisp.length + i] = (firstPercent - 10 * i) / 100.0F;
        }
        return scales;
    }

    /** The fewest screen pixels a GUI pixel may take at a size that does not keep the letters even. */
    private static final float SMALLEST_UNEVEN_SCREEN_PIXELS = 1.5F;

    private static float[] crispStartScales(int guiScale) {
        float[] all = scalesFor(guiScale);
        int nearest = 0;
        for (int i = 1; i < all.length; i++) {
            // "<=" prefers the later, smaller size on a tie. The tiny amount makes a tie a tie
            // in spite of rounding: 0.8 and 0.6 are both 0.1 from 0.7.
            if (Math.abs(all[i] - START_SIZE) <= Math.abs(all[nearest] - START_SIZE) + 0.0001F) {
                nearest = i;
            }
        }
        float[] scales = new float[all.length - nearest];
        System.arraycopy(all, nearest, scales, 0, scales.length);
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
     * @param chrome the panel's own height apart from the groups, such as its padding, unscaled
     */
    public static float pickScale(float[] scales, Sizer sizer, int screenWidth, int screenHeight, int margin, int chrome) {
        return pickScale(scales, sizer, screenWidth, screenHeight, margin, chrome, WIDTH_SHARE);
    }

    /**
     * The same with another share of the screen's width. A panel the player gave a size may
     * take the whole width ({@code widthShare} 1): the size is their choice, and the only rule
     * left is that the panel stays on the screen.
     *
     * @param widthShare how much of the screen's width the panel may take, 0 to 1
     */
    public static float pickScale(float[] scales, Sizer sizer, int screenWidth, int screenHeight, int margin, int chrome,
                                  float widthShare) {
        int maxWidth = Math.round(screenWidth * widthShare);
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
     * @param chrome       the panel's own height apart from the groups, such as its padding, unscaled
     */
    public static int columnRoom(int screenHeight, float scale, int margin, int chrome) {
        return (int) Math.floor((screenHeight - 2 * margin) / scale) - chrome;
    }

    /** A length in GUI pixels after scaling, rounded up so the last pixel row is never lost. */
    public static int scaled(int length, float scale) {
        // The tiny amount taken off keeps 400 x 1.2 at 480: as a float product it is 480.00003.
        return (int) Math.ceil(length * scale - 0.001F);
    }
}
