package com.sorcery.epicfightsorcery.client.ui;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Where the movable parts of the HUD sit, as plain arithmetic and plain text, so
 * {@code HudSpotsTest} checks it without a game window.
 * <p>
 * A part's place is not kept in pixels of its top left corner. It is kept as the distance of the
 * part from the nearest side edge and from the nearest of top and bottom, each as a share of
 * the screen. Two things follow:
 * <ul>
 * <li>A part dragged into the bottom right corner stays in the bottom right corner when the
 *     window is resized or the "GUI Scale" option changes.</li>
 * <li>A part whose size changes while the game runs, as the test panel's does with every value
 *     that gets longer, keeps the corner nearest the screen's edge still and grows away from
 *     the edge.</li>
 * </ul>
 * Whatever the file says, a part is pulled back onto the screen when it is placed.
 * <p>
 * The places are kept in a small text file on the player's own computer, one line per part:
 * {@code panel = left 0.0125 top 0.2500}. They belong to the computer, not to a world, so they
 * are the same in every world.
 * <p>
 * A part also has a size the player can change (the author's request of 2026-12-22: the test
 * panel was too large): 1 is the size the part was designed at, 0.5 half of it. The size is
 * kept in the same file on a line of its own, {@code panel.size = 0.70}. A part with no such
 * line has the size it starts with, which each part names itself.
 * <p>
 * A part can be hidden, and the test panel can be set to its short view (his requests of the
 * same day). Both are kept in the same file as {@code panel.hidden = true} and
 * {@code panel.short = true}; a part with no such line is shown, in its full view. A part that is
 * hidden at first has {@code combat_frame.shown = true} once the player wants it. A window
 * minimized to its title bar has {@code panel.minimized = true}. A part that can look in several
 * ways has {@code bars.look = } and the id of the look the player chose, and a place for each
 * look the player moved, {@code bars@plain = left 0.0125 top 0.2500}. A line {@code bars = } from
 * before looks existed counts for every look that has no line of its own.
 */
public final class HudSpots {
    private HudSpots() {}

    /** The test panel with the mod's values ({@code client/testui}). */
    public static final String PANEL = "panel";
    /** The cursed energy bar and the Focus bar, which move as one block. */
    public static final String BARS = "bars";
    /** The combat icon. "combat" was the label it replaced on 2026-12-22: a place saved for that one is no longer used. */
    public static final String COMBAT_ICON = "combat_icon";
    /** The fight log: the last lines about hits, impacts, stuns and blocks ({@code client/testui/FightLogHud}). */
    public static final String LOG = "log";
    /** What the enemy the player fights does right now ({@code client/testui/EnemyStatusHud}). */
    public static final String ENEMY = "enemy";
    /** The red sign that a meter never runs out ({@code client/testui/TestSignHud}). */
    public static final String TEST_SIGN = "test_sign";
    /** The buttons for testing, which are there on F7 only ({@code client/testui/TestTools}). */
    public static final String TOOLS = "tools";

    /**
     * Tunes the smallest size a part can be given: 30%. At GUI scale 6, which the game picks on
     * a 2560x1440 screen, that is still nearly two screen pixels per letter pixel. At a small
     * GUI scale the letters stop being readable before that; the player sees it and turns the
     * size back up.
     */
    public static final float SMALLEST_SIZE = 0.3F;
    /** Tunes the largest size a part can be given: one and a half times its designed size. */
    public static final float LARGEST_SIZE = 1.5F;
    /** One turn of the mouse wheel changes a size by this many percent of the designed size. */
    private static final int SIZE_STEP_PERCENT = 10;

    // The words of the file.
    /** The ending of a line that holds a part's size: {@code panel.size = 0.70}. */
    private static final String SIZE_SUFFIX = ".size";
    /** The ending of a line that says a part is hidden: {@code panel.hidden = true}. */
    private static final String HIDDEN_SUFFIX = ".hidden";
    /** The ending of a line that says the player wants to see a part that is hidden at first: {@code combat_frame.shown = true}. */
    private static final String SHOWN_SUFFIX = ".shown";
    /** The ending of a line that says a part is in its short view: {@code panel.short = true}. */
    private static final String SHORT_SUFFIX = ".short";
    /** The ending of a line that says only a window's title bar is shown: {@code panel.minimized = true}. */
    private static final String MINIMIZED_SUFFIX = ".minimized";
    /** The ending of a line that says which of its looks a part has: {@code bars.look = plain}. */
    private static final String LOOK_SUFFIX = ".look";
    /** Between the id of a part and that of its look, in the line with the look's place. No id has this sign. */
    private static final String AT_LOOK = "@";
    /** An id in the file: small letters, digits and "_". */
    private static final Pattern WORD = Pattern.compile("[a-z0-9_]+");
    private static final String TRUE = "true";
    private static final String LEFT = "left";
    private static final String RIGHT = "right";
    private static final String TOP = "top";
    private static final String BOTTOM = "bottom";

    /**
     * A place: how far the part is from the edges it is nearest to.
     *
     * @param fx         the gap to the side edge, as a share of the screen's width, 0 to 1
     * @param fy         the gap to the top or bottom edge, as a share of the screen's height, 0 to 1
     * @param fromRight  true = the gap is between the part's right side and the screen's right edge
     * @param fromBottom true = the gap is between the part's bottom and the screen's bottom edge
     */
    public record Spot(float fx, float fy, boolean fromRight, boolean fromBottom) {
        public Spot {
            fx = clamp01(fx);
            fy = clamp01(fy);
        }
    }

    /** The left edge, in pixels, of a part this wide on a screen this wide. Always on the screen. */
    public static int x(Spot spot, int screenWidth, int partWidth) {
        int gap = Math.round(spot.fx() * screenWidth);
        return onScreen(spot.fromRight() ? screenWidth - partWidth - gap : gap, screenWidth, partWidth);
    }

    /** The top edge, in pixels, of a part this high on a screen this high. Always on the screen. */
    public static int y(Spot spot, int screenHeight, int partHeight) {
        int gap = Math.round(spot.fy() * screenHeight);
        return onScreen(spot.fromBottom() ? screenHeight - partHeight - gap : gap, screenHeight, partHeight);
    }

    /**
     * Pulls the start of a part back onto the screen: not before 0 and not so far that its end
     * is past the screen's end. A part larger than the screen starts at 0. Used for a moved
     * part and for the place a part has when nobody moved it.
     */
    public static int onScreen(int start, int screenSize, int partSize) {
        return Math.max(0, Math.min(start, screenSize - partSize));
    }

    /**
     * The spot of a part whose top left corner is at these pixels. Pixels outside the screen
     * are pulled back in. The part is tied to the side edge its middle is nearer to, and
     * likewise to the top or the bottom.
     */
    public static Spot fromPixels(int left, int top, int screenWidth, int screenHeight, int partWidth, int partHeight) {
        int x = onScreen(left, screenWidth, partWidth);
        int y = onScreen(top, screenHeight, partHeight);
        boolean fromRight = x + partWidth / 2.0F > screenWidth / 2.0F;
        boolean fromBottom = y + partHeight / 2.0F > screenHeight / 2.0F;
        return new Spot(
            share(fromRight ? screenWidth - partWidth - x : x, screenWidth),
            share(fromBottom ? screenHeight - partHeight - y : y, screenHeight),
            fromRight, fromBottom);
    }

    private static float share(int pixels, int screenSize) {
        return screenSize <= 0 ? 0.0F : clamp01(pixels / (float) screenSize);
    }

    /** True when the point is on a part at this place. Right and bottom edges are outside, as in Minecraft's rectangles. */
    public static boolean contains(int left, int top, int partWidth, int partHeight, double pointX, double pointY) {
        return pointX >= left && pointX < left + partWidth && pointY >= top && pointY < top + partHeight;
    }

    // =====================================================================
    // Sizes
    // =====================================================================

    /** A size inside the limits. Something that is no number becomes 1, the designed size. */
    public static float clampSize(float size) {
        if (Float.isNaN(size)) {
            return 1.0F;
        }
        return Math.max(SMALLEST_SIZE, Math.min(LARGEST_SIZE, size));
    }

    /** A size as the whole percentage the F7 screen shows: 0.7 is 70. */
    public static int sizePercent(float size) {
        return Math.round(size * 100.0F);
    }

    /**
     * The size one turn of the mouse wheel leads to: the next multiple of 10% above the size
     * the part has now, or the next one below it, inside the limits. A part drawn at 75% goes
     * to 80% or to 70%, so every turn changes what is seen.
     *
     * @param current the size the part is drawn at now
     * @param larger  true for the next larger size, false for the next smaller one
     */
    public static float stepSize(float current, boolean larger) {
        int percent = sizePercent(clampSize(current));
        int next = larger
            ? (percent / SIZE_STEP_PERCENT + 1) * SIZE_STEP_PERCENT
            // Rounded up to a multiple of 10 first, so 75 goes to 70 and 70 goes to 60.
            : ((percent + SIZE_STEP_PERCENT - 1) / SIZE_STEP_PERCENT - 1) * SIZE_STEP_PERCENT;
        return clampSize(next / 100.0F);
    }

    /**
     * The sizes to try for a part the player gave a size, largest first: the wanted size, then
     * each multiple of 10% below it down to the smallest. A part too large for the screen at
     * the wanted size is drawn at the first of these that fits.
     */
    public static float[] sizesDownFrom(float wanted) {
        float first = clampSize(wanted);
        int below = (sizePercent(first) - 1) / SIZE_STEP_PERCENT * SIZE_STEP_PERCENT;
        int smallest = sizePercent(SMALLEST_SIZE);
        int count = below < smallest ? 0 : (below - smallest) / SIZE_STEP_PERCENT + 1;
        float[] sizes = new float[1 + count];
        sizes[0] = first;
        for (int i = 0; i < count; i++) {
            sizes[1 + i] = (below - i * SIZE_STEP_PERCENT) / 100.0F;
        }
        return sizes;
    }

    /**
     * The size a part of fixed shape is drawn at: the wanted size, or the largest of
     * {@link #sizesDownFrom} at which the whole part is on the screen. When not even the
     * smallest fits, the smallest is taken: it covers the least.
     *
     * @param partWidth  the part's width at its designed size
     * @param partHeight the part's height at its designed size
     */
    public static float fitSize(float wanted, int partWidth, int partHeight, int screenWidth, int screenHeight) {
        float[] sizes = sizesDownFrom(wanted);
        for (float size : sizes) {
            if (scaled(partWidth, size) <= screenWidth && scaled(partHeight, size) <= screenHeight) {
                return size;
            }
        }
        return sizes[sizes.length - 1];
    }

    /** A length in GUI pixels at a size, rounded up so the last pixel row is never lost. */
    public static int scaled(int length, float size) {
        // The tiny amount taken off keeps 400 x 1.2 at 480: as a float product it is 480.00003.
        return (int) Math.ceil(length * size - 0.001F);
    }

    // =====================================================================
    // The file
    // =====================================================================

    /** What a look's place is kept under: {@code bars@plain}. */
    static String placeId(String id, String lookId) {
        return id + AT_LOOK + lookId;
    }

    /** True when a place is kept for this part, whichever of its looks it is for. */
    static boolean isPlaceOf(String placeId, String id) {
        return placeId.equals(id) || placeId.startsWith(id + AT_LOOK);
    }

    /** The text of the file for these places and no sizes. */
    public static String write(Map<String, Spot> spots) {
        return write(spots, Map.of());
    }

    /**
     * The text of the file: one line per place and one line per size, each in its map's order.
     * A version of the mod from before sizes existed skips the size lines when it reads the file.
     */
    public static String write(Map<String, Spot> spots, Map<String, Float> sizes) {
        return write(spots, sizes, Set.of(), Set.of(), Set.of(), Set.of(), Map.of());
    }

    /**
     * The whole file: places, sizes, which parts are hidden, in their short view, or minimized, and the chosen looks.
     *
     * @param hidden    the ids of the hidden parts
     * @param shown     the ids of the parts that are hidden at first and that the player wants to see
     * @param shortView the ids of the parts in their short view
     * @param minimized the ids of the windows of which only the title bar is shown
     * @param looks     the id of the chosen look by the id of its part
     */
    public static String write(Map<String, Spot> spots, Map<String, Float> sizes, Set<String> hidden, Set<String> shown,
                               Set<String> shortView, Set<String> minimized, Map<String, String> looks) {
        StringBuilder text = new StringBuilder("# EF Sorcery: where the movable HUD parts sit and how large they are. Written by the game; delete the file to reset.\n");
        for (Map.Entry<String, Spot> entry : spots.entrySet()) {
            // Locale.ROOT keeps the decimal point a point on every computer.
            Spot spot = entry.getValue();
            text.append(String.format(Locale.ROOT, "%s = %s %.4f %s %.4f%n", entry.getKey(),
                spot.fromRight() ? RIGHT : LEFT, spot.fx(), spot.fromBottom() ? BOTTOM : TOP, spot.fy()));
        }
        for (Map.Entry<String, Float> entry : sizes.entrySet()) {
            text.append(String.format(Locale.ROOT, "%s%s = %.2f%n", entry.getKey(), SIZE_SUFFIX, clampSize(entry.getValue())));
        }
        for (String id : hidden) {
            text.append(String.format(Locale.ROOT, "%s%s = %s%n", id, HIDDEN_SUFFIX, TRUE));
        }
        for (String id : shown) {
            text.append(String.format(Locale.ROOT, "%s%s = %s%n", id, SHOWN_SUFFIX, TRUE));
        }
        for (String id : shortView) {
            text.append(String.format(Locale.ROOT, "%s%s = %s%n", id, SHORT_SUFFIX, TRUE));
        }
        for (String id : minimized) {
            text.append(String.format(Locale.ROOT, "%s%s = %s%n", id, MINIMIZED_SUFFIX, TRUE));
        }
        for (Map.Entry<String, String> entry : looks.entrySet()) {
            text.append(String.format(Locale.ROOT, "%s%s = %s%n", entry.getKey(), LOOK_SUFFIX, entry.getValue()));
        }
        return text.toString();
    }

    /** The ids of the parts the file says are hidden: the lines like {@code panel.hidden = true}. */
    public static Set<String> parseHidden(String text) {
        return parseFlags(text, HIDDEN_SUFFIX);
    }

    /** The ids of the parts the player wants to see although they are hidden at first: the lines like {@code combat_frame.shown = true}. */
    public static Set<String> parseShown(String text) {
        return parseFlags(text, SHOWN_SUFFIX);
    }

    /** The ids of the parts the file says are in their short view: the lines like {@code panel.short = true}. */
    public static Set<String> parseShort(String text) {
        return parseFlags(text, SHORT_SUFFIX);
    }

    /** The ids of the windows the file says are minimized: the lines like {@code panel.minimized = true}. */
    public static Set<String> parseMinimized(String text) {
        return parseFlags(text, MINIMIZED_SUFFIX);
    }

    /**
     * The looks the player chose: the lines like {@code bars.look = plain}. Whether the mod still
     * has a look of that name is not known here; {@link UiElement} falls back to the first one.
     */
    public static Map<String, String> parseLooks(String text) {
        Map<String, String> looks = new LinkedHashMap<>();
        if (text == null) {
            return looks;
        }
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            int equals = trimmed.indexOf('=');
            if (trimmed.startsWith("#") || equals <= 0) {
                continue;
            }
            String key = trimmed.substring(0, equals).trim();
            String look = trimmed.substring(equals + 1).trim();
            if (key.endsWith(LOOK_SUFFIX) && key.length() > LOOK_SUFFIX.length() && WORD.matcher(look).matches()) {
                looks.put(key.substring(0, key.length() - LOOK_SUFFIX.length()), look);
            }
        }
        return looks;
    }

    /** The ids with a line "id + suffix = true". Any other value, and any line that cannot be read, counts as no. */
    private static Set<String> parseFlags(String text, String suffix) {
        Set<String> ids = new LinkedHashSet<>();
        if (text == null) {
            return ids;
        }
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            int equals = trimmed.indexOf('=');
            if (trimmed.isEmpty() || trimmed.startsWith("#") || equals <= 0) {
                continue;
            }
            String key = trimmed.substring(0, equals).trim();
            if (key.endsWith(suffix) && key.length() > suffix.length()
                    && trimmed.substring(equals + 1).trim().equals(TRUE)) {
                ids.add(key.substring(0, key.length() - suffix.length()));
            }
        }
        return ids;
    }

    /**
     * Reads the sizes from the file's text: the lines like {@code panel.size = 0.70}. A file
     * from before sizes existed has none, and every part then has the size it starts with. A
     * line that cannot be read is skipped; a size outside the limits is pulled inside them.
     */
    public static Map<String, Float> parseSizes(String text) {
        Map<String, Float> sizes = new LinkedHashMap<>();
        if (text == null) {
            return sizes;
        }
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            int equals = trimmed.indexOf('=');
            if (trimmed.isEmpty() || trimmed.startsWith("#") || equals <= 0) {
                continue;
            }
            String key = trimmed.substring(0, equals).trim();
            if (!key.endsWith(SIZE_SUFFIX) || key.length() == SIZE_SUFFIX.length()) {
                continue;
            }
            try {
                float size = Float.parseFloat(trimmed.substring(equals + 1).trim());
                if (Float.isNaN(size)) {
                    continue;
                }
                sizes.put(key.substring(0, key.length() - SIZE_SUFFIX.length()), clampSize(size));
            } catch (NumberFormatException e) {
                // Not a number where one belongs: skip the line.
            }
        }
        return sizes;
    }

    /**
     * Reads the places from the file's text. A line that cannot be read is skipped, so a damaged
     * file loses one place and not all of them, and never stops the game. The lines that hold a
     * size are not places and are skipped here; {@link #parseSizes} reads them.
     */
    public static Map<String, Spot> parse(String text) {
        Map<String, Spot> spots = new LinkedHashMap<>();
        if (text == null) {
            return spots;
        }
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            int equals = trimmed.indexOf('=');
            if (trimmed.isEmpty() || trimmed.startsWith("#") || equals <= 0) {
                continue;
            }
            String id = trimmed.substring(0, equals).trim();
            // "panel.size", "panel.hidden" and the like are not places. No part's id has a dot.
            if (id.indexOf('.') >= 0) {
                continue;
            }
            String[] numbers = trimmed.substring(equals + 1).trim().split("\\s+");
            // Four words: which side edge, the share, top or bottom, the share.
            if (id.isEmpty() || numbers.length != 4
                    || !(numbers[0].equals(LEFT) || numbers[0].equals(RIGHT))
                    || !(numbers[2].equals(TOP) || numbers[2].equals(BOTTOM))) {
                continue;
            }
            try {
                float fx = Float.parseFloat(numbers[1]);
                float fy = Float.parseFloat(numbers[3]);
                if (Float.isNaN(fx) || Float.isNaN(fy)) {
                    continue;
                }
                spots.put(id, new Spot(fx, fy, numbers[0].equals(RIGHT), numbers[2].equals(BOTTOM)));
            } catch (NumberFormatException e) {
                // Not a number where one belongs: skip the line.
            }
        }
        return spots;
    }

    private static float clamp01(float value) {
        // The comparison is false for NaN, which then ends as 0.
        return value > 0.0F ? Math.min(1.0F, value) : 0.0F;
    }
}
