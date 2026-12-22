package com.sorcery.epicfightsorcery.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The names of the tab pictures are put together from ids, so a missing file breaks no build: the tab would be a pink square. */
class BookSpriteTest {

    @Test
    void everyTabAndTheGhostHaveTheirPicture() throws IOException {
        // The ids of client/book/BookTab, and "technique" for client/book/GhostTab. Client code is not used here.
        for (String tab : List.of("path", "ce", "style", "feats", "technique")) {
            String file = "/assets/epicfight_sorcery/textures/gui/sprites/book/tab_" + tab + ".png";
            try (InputStream in = BookSpriteTest.class.getResourceAsStream(file)) {
                assertNotNull(in, file + " is missing");
                BufferedImage picture = ImageIO.read(in);
                assertEquals(16, picture.getWidth(), file);
                assertEquals(16, picture.getHeight(), file);
            }
        }
    }
}
