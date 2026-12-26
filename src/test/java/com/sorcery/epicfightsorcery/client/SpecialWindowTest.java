package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.sorcery.epicfightsorcery.client.SpecialWindow.State;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The window around a special's icon: what it says, and that its picture has one part for each thing it can say. */
class SpecialWindowTest {

    @Test
    void itIsLitAfterAMoveHasBegunAndThenSaysWhetherAPressWorks() {
        assertEquals(State.USED, SpecialWindow.stateOf(0, false));
        assertEquals(State.USED, SpecialWindow.stateOf(SpecialWindow.LIT - 1, true));
        assertEquals(State.READY, SpecialWindow.stateOf(SpecialWindow.LIT, true));
        assertEquals(State.OFF, SpecialWindow.stateOf(SpecialWindow.LIT, false));
        // After a death the player's age is smaller than the mark.
        assertEquals(State.READY, SpecialWindow.stateOf(-200, true));
    }

    @Test
    void thePictureHoldsOneWindowForEachState() throws IOException {
        String path = "/assets/epicfight_sorcery/textures/gui/skills/weapon_innate/special_window.png";
        try (InputStream in = SpecialWindowTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            BufferedImage picture = ImageIO.read(in);
            assertEquals(State.values().length * SpecialWindow.SIZE, picture.getWidth());
            assertEquals(SpecialWindow.SIZE, picture.getHeight());
        }
    }
}
