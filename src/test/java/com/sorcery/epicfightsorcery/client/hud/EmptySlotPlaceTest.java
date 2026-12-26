package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Where the empty slot stands beside the hotbar, and that it lies on nothing that is drawn there. */
class EmptySlotPlaceTest {

    private static final UiSize CELL = new UiSize(EmptySlotPlace.WIDTH, EmptySlotPlace.HEIGHT);
    /** A full HD screen at the automatic GUI scale, a 1280 x 720 window at scale 3, and one at scale 4. */
    private static final UiSize[] SCREENS = {new UiSize(480, 270), new UiSize(427, 240), new UiSize(320, 180)};

    /** Epic Fight's stamina bar with its own settings, where it is seen in battle mode. */
    private static HudBox stamina(UiSize screen) {
        return new HudBox(screen.width() - 120, screen.height() - 6, 118, 4);
    }

    /** Vanilla's hotbar with its frame around the last slot, which reaches one pixel further. */
    private static HudBox hotbar(UiSize screen) {
        return new HudBox(screen.width() / 2 - 92, screen.height() - 23, 184, 23);
    }

    private static HudBox cell(UiSize screen, boolean offhand, boolean indicator) {
        UiPlace.Corner corner = EmptySlotPlace.on(screen, CELL, offhand, indicator);
        return new HudBox(corner.left(), corner.top(), CELL.width(), CELL.height()).clearOf(stamina(screen));
    }

    @Test
    void itLiesOnNothingAndIsOnTheScreen() {
        for (UiSize screen : SCREENS) {
            int right = screen.width() / 2 + 91;
            // Minecraft's off hand slot for a left-handed player, and the attack indicator set to "Hotbar" for a right-handed one.
            HudBox offhandSlot = new HudBox(right, screen.height() - 23, 29, 24);
            HudBox indicator = new HudBox(right + 6, screen.height() - 20, 18, 18);
            assertFree(screen, cell(screen, false, false));
            assertFree(screen, cell(screen, true, false), offhandSlot);
            assertFree(screen, cell(screen, false, true), indicator);
        }
    }

    private static void assertFree(UiSize screen, HudBox cell, HudBox... besides) {
        assertFalse(cell.overlaps(hotbar(screen)), screen + ": it lies on the hotbar");
        assertFalse(cell.overlaps(stamina(screen)), screen + ": it lies on the stamina bar");
        for (HudBox other : besides) {
            assertFalse(cell.overlaps(other), screen + ": it lies on " + other);
        }
        assertTrue(cell.x() + cell.width() <= screen.width() && cell.y() + cell.height() <= screen.height(), screen + ": it leaves the screen");
    }

    @Test
    void onAnOrdinaryScreenItStandsInLineWithTheHotbar() {
        HudBox cell = cell(SCREENS[0], false, false);
        assertEquals(hotbar(SCREENS[0]).x() + hotbar(SCREENS[0]).width(), cell.x(), "it touches the frame of the ninth slot");
        assertEquals(SCREENS[0].height(), cell.y() + cell.height());
    }

    private static BufferedImage picture() throws IOException {
        try (InputStream in = EmptySlotPlaceTest.class.getResourceAsStream("/assets/epicfight_sorcery/textures/gui/hud/empty_slot.png")) {
            assertNotNull(in, "empty_slot.png is missing");
            return ImageIO.read(in);
        }
    }

    @Test
    void thePictureHasACellAtRestAndAChosenOneInAFrame() throws IOException {
        BufferedImage picture = picture();
        assertEquals(EmptySlotPlace.WIDTH, picture.getWidth());
        assertEquals(EmptySlotCell.PICTURE_CELLS * EmptySlotCell.PICTURE_HEIGHT, picture.getHeight());
        int last = EmptySlotCell.PICTURE_HEIGHT - 1;
        for (int x = 0; x < picture.getWidth(); x++) {
            assertEquals(0, picture.getRGB(x, 0) >>> 24, "at rest there is no frame, at " + x);
            // A slot moved with F7 shows the lower line too, so it has to be there.
            int chosen = EmptySlotCell.PICTURE_HEIGHT;
            assertEquals(255, picture.getRGB(x, chosen) >>> 24, "the frame has a gap at " + x);
            assertEquals(picture.getRGB(x, chosen), picture.getRGB(x, chosen + last), "the outer line below, at " + x);
            assertEquals(picture.getRGB(x, chosen + 1), picture.getRGB(x, chosen + last - 1), "the inner line below, at " + x);
        }
    }
}
