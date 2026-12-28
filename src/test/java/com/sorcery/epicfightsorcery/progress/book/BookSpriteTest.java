package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.sorcery.epicfightsorcery.client.book.window.WindowArea;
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

    /** The window's pictures and sheets, with the sizes that client/book/BookWindow and BookPictures cut them by. */
    @Test
    void theWindowsPicturesHaveTheSizesTheCodeCutsThemBy() throws IOException {
        for (String page : List.of("path", "ce", "style", "feats", "style_base", "style_powerhouse", "style_trickster")) {
            assertSize("window_" + page, WindowArea.WIDTH, WindowArea.HEIGHT);
            assertSize("window_" + page + "_light", WindowArea.WIDTH, WindowArea.HEIGHT);
        }
        // A row for each colour of a page (client/book/PageLook): seven eyes and two streamers, seven rows of tabs.
        assertSize("window_parts", 68, 7 * 9 + 2 * 10);
        assertSize("tabs", 3 * 36, 7 * 34);
        assertSize("path_cards", 6 * 97, 3 * 122);
        assertSize("nodes", 128, 87);
        // Three arrows, and under them four rows of medals beside the signs.
        assertSize("style_triangle", 224, 3 * 56 + 4 * 48);
    }

    private static void assertSize(String name, int width, int height) throws IOException {
        String file = "/assets/epicfight_sorcery/textures/gui/book/" + name + ".png";
        try (InputStream in = BookSpriteTest.class.getResourceAsStream(file)) {
            assertNotNull(in, file + " is missing");
            BufferedImage picture = ImageIO.read(in);
            assertEquals(width, picture.getWidth(), file);
            assertEquals(height, picture.getHeight(), file);
        }
    }
}
