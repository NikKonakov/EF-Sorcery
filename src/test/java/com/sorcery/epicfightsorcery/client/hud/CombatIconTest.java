package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The combat icon's picture and its place on the screen, without a game window. */
class CombatIconTest {

    private static final UiSize ICON = new UiSize(CombatIcon.WIDTH, CombatIcon.HEIGHT);

    private static BufferedImage picture() throws IOException {
        try (InputStream in = CombatIconTest.class.getResourceAsStream("/assets/epicfight_sorcery/textures/gui/combat_icon.png")) {
            assertNotNull(in, "combat_icon.png is missing");
            return ImageIO.read(in);
        }
    }

    /** The pixel of a layer, or 0 where it is empty. */
    private static int pixel(BufferedImage picture, int layer, int x, int y) {
        int color = picture.getRGB(x, layer * CombatIcon.HEIGHT + y);
        return color >>> 24 == 0 ? 0 : color;
    }

    @Test
    void thePictureHasTheSizeTheCodeCutsItBy() throws IOException {
        BufferedImage picture = picture();
        assertEquals(CombatIcon.WIDTH, picture.getWidth());
        assertEquals(CombatIcon.LAYERS * CombatIcon.HEIGHT, picture.getHeight());
    }

    @Test
    void theOuterSkullsAreMirroredAndEveryLayerHasADrawing() throws IOException {
        BufferedImage picture = picture();
        int[] drawn = new int[CombatIcon.LAYERS];
        for (int y = 0; y < CombatIcon.HEIGHT; y++) {
            for (int x = 0; x < CombatIcon.WIDTH; x++) {
                assertEquals(pixel(picture, CombatIcon.LEFT, x, y), pixel(picture, CombatIcon.RIGHT, CombatIcon.WIDTH - 1 - x, y),
                    "x " + x + ", y " + y);
                for (int layer = 0; layer < CombatIcon.LAYERS; layer++) {
                    if (pixel(picture, layer, x, y) != 0) {
                        drawn[layer]++;
                    }
                }
            }
        }
        for (int layer = 0; layer < CombatIcon.LAYERS; layer++) {
            assertTrue(drawn[layer] > 0, "layer " + layer + " is empty");
        }
    }

    /** The light lies on the skulls: a glow beside them would hang in the air. */
    @Test
    void theLightLiesOnTheDrawing() throws IOException {
        BufferedImage picture = picture();
        for (int y = 0; y < CombatIcon.HEIGHT; y++) {
            for (int x = 0; x < CombatIcon.WIDTH; x++) {
                if (pixel(picture, CombatIcon.LIGHT, x, y) != 0) {
                    assertTrue(pixel(picture, CombatIcon.LEFT, x, y) != 0 || pixel(picture, CombatIcon.RIGHT, x, y) != 0
                        || pixel(picture, CombatIcon.MIDDLE, x, y) != 0, "x " + x + ", y " + y);
                }
            }
        }
    }

    @Test
    void itStandsBetweenTheBossBarsAndTheMiddleOfTheScreen() {
        // The smallest screen Minecraft allows, and usual ones at small and large interface sizes.
        int[][] screens = {{320, 240}, {427, 240}, {480, 270}, {640, 360}, {960, 540}, {1920, 1080}};
        for (int[] pixels : screens) {
            UiSize screen = new UiSize(pixels[0], pixels[1]);
            UiPlace.Corner corner = UiPlace.middle(CombatIcon.HEIGHT_SHARE).on(screen, ICON);
            String where = screen.toString();
            assertEquals(screen.width() / 2.0F, corner.left() + CombatIcon.WIDTH / 2.0F, 1.0F, where);
            // Vanilla: the second boss bar ends 36 below the top, the large title starts 40 above the middle.
            assertTrue(corner.top() >= 36, where + " covers a boss bar: " + corner.top());
            assertTrue(corner.top() + CombatIcon.HEIGHT <= screen.height() / 2 - 40, where + " covers the title: " + corner.top());
        }
    }
}
