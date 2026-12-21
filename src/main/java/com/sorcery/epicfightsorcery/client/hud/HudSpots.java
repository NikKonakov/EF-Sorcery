package com.sorcery.epicfightsorcery.client.hud;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Where the movable parts of the HUD sit, as plain arithmetic and plain text, so
 * {@code HudSpotsTest} checks it without a game window.
 * <p>
 * A part's place is not kept in pixels. It is kept as two shares between 0 and 1: how far the
 * part is from the left edge to the right edge, and from the top to the bottom, of the room it
 * can move in (the screen minus its own size). So a part dragged into the bottom right corner
 * stays in the bottom right corner when the window is resized or the "GUI Scale" option
 * changes, and no part can end up outside the screen.
 * <p>
 * The places are kept in a small text file on the player's own computer, one line per part:
 * {@code panel = 0.0125 0.2500}. They belong to the computer, not to a world, so they are the
 * same in every world.
 */
public final class HudSpots {
    private HudSpots() {}

    /** The test panel with the mod's values ({@code client/testui}). */
    public static final String PANEL = "panel";
    /** The cursed energy bar and the Focus bar, which move as one block. */
    public static final String BARS = "bars";
    /** The "IN COMBAT" label. */
    public static final String COMBAT = "combat";

    /**
     * A place as two shares of the free room.
     *
     * @param fx 0 = at the left edge, 1 = at the right edge
     * @param fy 0 = at the top edge, 1 = at the bottom edge
     */
    public record Spot(float fx, float fy) {
        public Spot {
            fx = clamp01(fx);
            fy = clamp01(fy);
        }
    }

    /** The left edge, in pixels, of a part this wide on a screen this wide. */
    public static int x(Spot spot, int screenWidth, int partWidth) {
        return Math.round(spot.fx() * Math.max(0, screenWidth - partWidth));
    }

    /** The top edge, in pixels, of a part this high on a screen this high. */
    public static int y(Spot spot, int screenHeight, int partHeight) {
        return Math.round(spot.fy() * Math.max(0, screenHeight - partHeight));
    }

    /**
     * The spot of a part whose top left corner is at these pixels. Pixels outside the screen
     * are pulled back in. A part as large as the screen has no room to move and sits at 0.
     */
    public static Spot fromPixels(int left, int top, int screenWidth, int screenHeight, int partWidth, int partHeight) {
        return new Spot(share(left, screenWidth - partWidth), share(top, screenHeight - partHeight));
    }

    private static float share(int pixels, int room) {
        return room <= 0 ? 0.0F : clamp01(pixels / (float) room);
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
            text.append(String.format(Locale.ROOT, "%s = %.4f %.4f%n", entry.getKey(), entry.getValue().fx(), entry.getValue().fy()));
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
            if (id.isEmpty() || numbers.length != 2) {
                continue;
            }
            try {
                float fx = Float.parseFloat(numbers[0]);
                float fy = Float.parseFloat(numbers[1]);
                if (Float.isNaN(fx) || Float.isNaN(fy)) {
                    continue;
                }
                spots.put(id, new Spot(fx, fy));
            } catch (NumberFormatException e) {
                // Not two numbers: skip the line.
            }
        }
        return spots;
    }

    private static float clamp01(float value) {
        // The comparison is false for NaN, which then ends as 0.
        return value > 0.0F ? Math.min(1.0F, value) : 0.0F;
    }
}
