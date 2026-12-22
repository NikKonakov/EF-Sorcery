package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

/**
 * Where the player has put the movable parts of the HUD, kept between sessions.
 * <p>
 * A part asks here for its place and names the place it has when nobody moved it. The move
 * screen ({@code client/testui/HudMoveScreen}) writes new places. They are kept in the file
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

    /**
     * The left edge of a part.
     *
     * @param defaultX where it is when nobody moved it
     */
    public static int x(String id, int defaultX, int screenWidth, int partWidth) {
        HudSpots.Spot spot = spots().get(id);
        if (spot == null) {
            // The usual place goes through the same rule as a moved one: never off the screen.
            return HudSpots.onScreen(defaultX, screenWidth, partWidth);
        }
        return HudSpots.x(spot, screenWidth, partWidth);
    }

    /** The top edge of a part; {@code defaultY} is where it is when nobody moved it. */
    public static int y(String id, int defaultY, int screenHeight, int partHeight) {
        HudSpots.Spot spot = spots().get(id);
        if (spot == null) {
            return HudSpots.onScreen(defaultY, screenHeight, partHeight);
        }
        return HudSpots.y(spot, screenHeight, partHeight);
    }

    /** True when the player moved this part; false while it is at its usual place. */
    public static boolean isMoved(String id) {
        return spots().containsKey(id);
    }

    /** Puts a part's top left corner at these pixels, pulled back onto the screen if needed. Not written to the file yet. */
    public static void moveTo(String id, int left, int top, int screenWidth, int screenHeight, int partWidth, int partHeight) {
        spots().put(id, HudSpots.fromPixels(left, top, screenWidth, screenHeight, partWidth, partHeight));
    }

    /** Every part goes back to the place it has when nobody moved it. Not written to the file yet. */
    public static void reset() {
        spots().clear();
    }

    /** Writes the places to the file. A failure is logged and the places stay as they are for this session. */
    public static void save() {
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, HudSpots.write(spots()), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not write the HUD places to {}", file, e);
        }
    }

    private static Map<String, HudSpots.Spot> spots() {
        if (moved == null) {
            moved = read();
        }
        return moved;
    }

    private static Map<String, HudSpots.Spot> read() {
        Path file = file();
        try {
            if (Files.isRegularFile(file)) {
                return HudSpots.parse(Files.readString(file, StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException e) {
            // A file that cannot be read must never stop the HUD: every part is at its usual place.
            LOGGER.warn("Could not read the HUD places from {}; every part is at its usual place", file, e);
        }
        return new LinkedHashMap<>();
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
    }
}
