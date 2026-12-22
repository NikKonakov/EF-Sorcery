package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

/**
 * Where the player has put the movable parts of the HUD, how large they made them and which
 * they hid, kept between sessions.
 * <p>
 * A part asks here for its place and names the place it has when nobody moved it, and likewise
 * for its size; it also asks whether it is hidden. The move screen
 * ({@code client/testui/HudMoveScreen}) writes all of these. They are kept in the file
 * {@code config/epicfight_sorcery-hud-places.txt} on the player's own computer, so they are the
 * same in every world and on every server, and still there when the game is started again.
 * {@link HudSpots} has the arithmetic and the file's format.
 * <p>
 * Client only, and only ever used from the thread that draws.
 */
public final class HudPositions {
    private HudPositions() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String FILE_NAME = "epicfight_sorcery-hud-places.txt";

    /** The places of the parts that were moved. Null until the file was read, which happens on first use. */
    private static Map<String, HudSpots.Spot> moved;
    /** The sizes of the parts that were given one. Read from the file together with the places. */
    private static Map<String, Float> sized;
    /** The parts the player hid, and the parts set to their short view. Read with the places too. */
    private static Set<String> hidden;
    private static Set<String> shortView;

    /**
     * False while the local player's debug mode is off. Then every part is at its usual place
     * and size and none is hidden, whatever the file says: what a tester arranged must never
     * move or hide the bars of a normal game. The file is kept and counts again once debug
     * mode is back on. {@code client/testui/TestUiClient} sets it every tick.
     */
    private static boolean applied;

    /** Says whether the saved places, sizes and hidden parts count right now; see {@link #applied}. */
    public static void setApplied(boolean nowApplied) {
        applied = nowApplied;
    }

    /**
     * The left edge of a part.
     *
     * @param defaultX where it is when nobody moved it
     */
    public static int x(String id, int defaultX, int screenWidth, int partWidth) {
        HudSpots.Spot spot = applied ? spots().get(id) : null;
        if (spot == null) {
            // The usual place goes through the same rule as a moved one: never off the screen.
            return HudSpots.onScreen(defaultX, screenWidth, partWidth);
        }
        return HudSpots.x(spot, screenWidth, partWidth);
    }

    /** The top edge of a part; {@code defaultY} is where it is when nobody moved it. */
    public static int y(String id, int defaultY, int screenHeight, int partHeight) {
        HudSpots.Spot spot = applied ? spots().get(id) : null;
        if (spot == null) {
            return HudSpots.onScreen(defaultY, screenHeight, partHeight);
        }
        return HudSpots.y(spot, screenHeight, partHeight);
    }

    /** True when the player moved this part; false while it is at its usual place. */
    public static boolean isMoved(String id) {
        return applied && spots().containsKey(id);
    }

    /** Puts a part's top left corner at these pixels, pulled back onto the screen if needed. Not written to the file yet. */
    public static void moveTo(String id, int left, int top, int screenWidth, int screenHeight, int partWidth, int partHeight) {
        spots().put(id, HudSpots.fromPixels(left, top, screenWidth, screenHeight, partWidth, partHeight));
    }

    /**
     * The size the player gave this part, or null while they gave it none. 1 is the size the
     * part was designed at.
     */
    public static Float size(String id) {
        spots();
        return applied ? sized.get(id) : null;
    }

    /** The size the player gave this part, or {@code startSize} while they gave it none. */
    public static float sizeOr(String id, float startSize) {
        Float size = size(id);
        return size == null ? startSize : size;
    }

    /** Gives a part a size, pulled inside the limits of {@link HudSpots}. Not written to the file yet. */
    public static void setSize(String id, float size) {
        spots();
        sized.put(id, HudSpots.clampSize(size));
    }

    /** True when the player hid this part: the game does not draw it, the move screen still shows where it is. */
    public static boolean isHidden(String id) {
        spots();
        return applied && hidden.contains(id);
    }

    /** Hides a part or shows it again. Not written to the file yet. */
    public static void setHidden(String id, boolean nowHidden) {
        spots();
        if (nowHidden) {
            hidden.add(id);
        } else {
            hidden.remove(id);
        }
    }

    /** True when the player set this part to its short view. Only the test panel has one. */
    public static boolean isShort(String id) {
        spots();
        return applied && shortView.contains(id);
    }

    /** Sets a part to its short view or back to the full one. Not written to the file yet. */
    public static void setShort(String id, boolean nowShort) {
        spots();
        if (nowShort) {
            shortView.add(id);
        } else {
            shortView.remove(id);
        }
    }

    /**
     * Every part goes back to the place and the size it has when nobody changed them, shown and
     * in its full view. Not written to the file yet.
     */
    public static void reset() {
        spots().clear();
        sized.clear();
        hidden.clear();
        shortView.clear();
    }

    /** Writes places, sizes and the rest to the file. A failure is logged and everything stays as it is for this session. */
    public static void save() {
        Path file = file();
        try {
            spots();
            Files.createDirectories(file.getParent());
            Files.writeString(file, HudSpots.write(moved, sized, hidden, shortView), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not write the HUD places to {}", file, e);
        }
    }

    /** The places, read from the file on first use. Sizes and the rest are read in the same moment. */
    private static Map<String, HudSpots.Spot> spots() {
        if (moved == null) {
            read();
        }
        return moved;
    }

    private static void read() {
        moved = new LinkedHashMap<>();
        sized = new LinkedHashMap<>();
        hidden = new LinkedHashSet<>();
        shortView = new LinkedHashSet<>();
        Path file = file();
        try {
            if (Files.isRegularFile(file)) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                moved = HudSpots.parse(text);
                // A file from before sizes and hiding existed has no such lines: every part
                // starts at its own size, shown, in its full view.
                sized = HudSpots.parseSizes(text);
                hidden = HudSpots.parseHidden(text);
                shortView = HudSpots.parseShort(text);
            }
        } catch (IOException | RuntimeException e) {
            // A file that cannot be read must never stop the HUD: every part is at its usual place.
            LOGGER.warn("Could not read the HUD places from {}; every part is at its usual place and size", file, e);
        }
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
    }
}
