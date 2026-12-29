package com.sorcery.epicfightsorcery.client.ui;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

/**
 * Where the player has put the movable parts of the HUD, how large they made them, which look
 * they chose and which parts they hid, kept between sessions.
 * <p>
 * A part asks here for its place and names the place it has when nobody moved it, and likewise
 * for its size; it also asks whether it is hidden. {@link UiElement} does all of that for every
 * element made with {@link UiBuilder}; the element itself asks only {@link #isShort}, when it has
 * a short view. {@link ArrangeScreen} writes all of these, for every player and not only in
 * debug mode (a player has to be able to move a part
 * another mod lies on). They are kept in the file
 * {@code config/epicfight_sorcery-hud-places.txt} on the player's own computer, so they are the
 * same in every world and on every server, and still there when the game is started again.
 * {@link HudSpots} has the arithmetic and the file's format. A part with several looks has a place
 * for each of them, kept under {@link HudSpots#placeId}; {@link UiElement} asks for the right one.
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
    /** The parts the player hid, those set to their short view, and the minimized windows. Read with the places too. */
    private static Set<String> hidden;
    /** The parts that are hidden at first and that the player wants to see. Read with the places too. */
    private static Set<String> shown;
    private static Set<String> shortView;
    private static Set<String> minimized;
    /** The parts that are hidden while the player did not ask for them ({@link UiBuilder#hiddenAtFirst}). Not in the file. */
    private static final Set<String> HIDDEN_AT_FIRST = new HashSet<>();
    /** The look the player chose for a part that has several, by its id. Read with the places too. */
    private static Map<String, String> looks;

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

    /**
     * Keeps the top right corner of a moved part where it was after its size changed. That is
     * where a window has its buttons, so the one that was pressed stays under the mouse. Without
     * this a part keeps the corner nearest the screen's edge: minimizing a window near the bottom
     * would throw its title bar down there. A part at its usual place needs nothing. Not written
     * to the file yet.
     *
     * @param before where the part was
     * @param after  where it is now
     */
    static void keepTopRight(String id, HudBox before, HudBox after, UiSize screen) {
        if (isMoved(id)) {
            holdTopRight(id, before, after, screen);
        }
    }

    /**
     * The same for a part at its usual place too, which counts as moved from then on: for a change that is pressed several
     * times in a row, like the view of a window's buttons, where the arrows would run from under the mouse at each press.
     */
    static void holdTopRight(String id, HudBox before, HudBox after, UiSize screen) {
        int left = before.x() + before.width() - after.width();
        if (after.x() != left || after.y() != before.y()) {
            moveTo(id, left, before.y(), screen.width(), screen.height(), after.width(), after.height());
        }
    }

    /**
     * The size the player gave this part, or null while they gave it none. 1 is the size the
     * part was designed at.
     */
    public static Float size(String id) {
        spots();
        return sized.get(id);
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

    /** This part starts hidden. Called while the interface is declared, before the file is read. */
    static void hideAtFirst(String id) {
        HIDDEN_AT_FIRST.add(id);
    }

    /**
     * True when the player hid this part, or did not ask for one that is hidden at first: the game does not draw it,
     * the F7 screen still shows a dim ghost of it.
     */
    public static boolean isHidden(String id) {
        spots();
        return hidden.contains(id) || HIDDEN_AT_FIRST.contains(id) && !shown.contains(id);
    }

    /** Hides a part or shows it again. Not written to the file yet. */
    public static void setHidden(String id, boolean nowHidden) {
        spots();
        if (HIDDEN_AT_FIRST.contains(id)) {
            hidden.remove(id);
            if (nowHidden) {
                shown.remove(id);
            } else {
                shown.add(id);
            }
        } else if (nowHidden) {
            hidden.add(id);
        } else {
            hidden.remove(id);
        }
    }

    /** True when the player set this part to its short view. Only a part with {@link UiBuilder#hasShortView} has one. */
    public static boolean isShort(String id) {
        spots();
        return shortView.contains(id);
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

    /** True when only the title bar of this window is shown. It keeps its place, its size and its view for later. */
    public static boolean isMinimized(String id) {
        spots();
        return minimized.contains(id);
    }

    /** Leaves only a window's title bar, or opens it again. Not written to the file yet. */
    public static void setMinimized(String id, boolean nowMinimized) {
        spots();
        if (nowMinimized) {
            minimized.add(id);
        } else {
            minimized.remove(id);
        }
    }

    /** The id of the look the player chose for this part, or null while they chose none. See {@link UiBuilder#look}. */
    public static String look(String id) {
        spots();
        return looks.get(id);
    }

    /** Gives a part this look, or with null the one it has when nobody chose. Not written to the file yet. */
    public static void setLook(String id, String lookId) {
        spots();
        if (lookId == null) {
            looks.remove(id);
        } else {
            looks.put(id, lookId);
        }
    }

    /** True when the player changed anything about this part: its place, its size, its look, hidden, short or minimized. */
    public static boolean isChanged(String id) {
        return spots().keySet().stream().anyMatch(place -> HudSpots.isPlaceOf(place, id)) || sized.containsKey(id) || hidden.contains(id) || shown.contains(id)
            || shortView.contains(id) || minimized.contains(id) || looks.containsKey(id);
    }

    /** One part goes back to how it is when nobody changed it, with all its looks. Not written to the file yet. */
    public static void reset(String id) {
        spots().keySet().removeIf(place -> HudSpots.isPlaceOf(place, id));
        sized.remove(id);
        hidden.remove(id);
        shown.remove(id);
        shortView.remove(id);
        minimized.remove(id);
        looks.remove(id);
    }

    /**
     * Every part goes back to the place and the size it has when nobody changed them, shown (but for one
     * that is hidden at first) and in its full view. Not written to the file yet.
     */
    public static void reset() {
        spots().clear();
        sized.clear();
        hidden.clear();
        shown.clear();
        shortView.clear();
        minimized.clear();
        looks.clear();
    }

    /** Writes places, sizes and the rest to the file. A failure is logged and everything stays as it is for this session. */
    public static void save() {
        try {
            spots();
            Path file = file();
            Files.createDirectories(file.getParent());
            Files.writeString(file, HudSpots.write(moved, sized, hidden, shown, shortView, minimized, looks), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not write the HUD places to {}", FILE_NAME, e);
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
        shown = new LinkedHashSet<>();
        shortView = new LinkedHashSet<>();
        minimized = new LinkedHashSet<>();
        looks = new LinkedHashMap<>();
        try {
            Path file = file();
            if (Files.isRegularFile(file)) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                moved = HudSpots.parse(text);
                // A file from before sizes and hiding existed has no such lines: every part
                // starts at its own size, shown, in its full view.
                sized = HudSpots.parseSizes(text);
                hidden = HudSpots.parseHidden(text);
                shown = HudSpots.parseShown(text);
                shortView = HudSpots.parseShort(text);
                minimized = HudSpots.parseMinimized(text);
                looks = HudSpots.parseLooks(text);
            }
        } catch (IOException | RuntimeException e) {
            // A file that cannot be read must never stop the HUD: every part is at its usual place.
            LOGGER.warn("Could not read the HUD places from {}; every part is at its usual place and size", FILE_NAME, e);
        }
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
    }
}
