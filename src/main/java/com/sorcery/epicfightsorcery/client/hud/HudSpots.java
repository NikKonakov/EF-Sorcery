package com.sorcery.epicfightsorcery.client.hud;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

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
 */
public final class HudSpots {
    private HudSpots() {}

    /** The test panel with the mod's values ({@code client/testui}). */
    public static final String PANEL = "panel";
    /** The cursed energy bar and the Buffer bar, which move as one block. */
    public static final String BARS = "bars";
    /** The "IN COMBAT" label. */
    public static final String COMBAT = "combat";

    // The words of the file.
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
    // The file
    // =====================================================================

    /** The text of the file for these places, one line per part, in the map's order. */
    public static String write(Map<String, Spot> spots) {
        StringBuilder text = new StringBuilder("# EF Sorcery: where the movable HUD parts sit. Written by the game; delete the file to reset.\n");
        for (Map.Entry<String, Spot> entry : spots.entrySet()) {
            // Locale.ROOT keeps the decimal point a point on every computer.
            Spot spot = entry.getValue();
            text.append(String.format(Locale.ROOT, "%s = %s %.4f %s %.4f%n", entry.getKey(),
                spot.fromRight() ? RIGHT : LEFT, spot.fx(), spot.fromBottom() ? BOTTOM : TOP, spot.fy()));
        }
        return text.toString();
    }

    /**
     * Reads the file's text. A line that cannot be read is skipped, so a damaged file loses one
     * place and not all of them, and never stops the game.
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
