package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.sorcery.epicfightsorcery.client.book.BookTab;
import com.sorcery.epicfightsorcery.client.book.window.WindowArea;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The names of the tab pictures are put together from ids, so a missing file breaks no build: the tab would be a pink square. */
class BookSpriteTest {

    @Test
    void everyTabAndTheGhostHaveTheirPicture() throws IOException {
        // "technique" is the picture of client/book/GhostTab.
        List<String> sprites = Stream.concat(Arrays.stream(BookTab.values()).map(tab -> tab.sprite().getPath()), Stream.of("book/tab_technique")).toList();
        for (String sprite : sprites) {
            String file = "/assets/epicfight_sorcery/textures/gui/sprites/" + sprite + ".png";
            try (InputStream in = BookSpriteTest.class.getResourceAsStream(file)) {
                assertNotNull(in, file + " is missing");
                BufferedImage picture = ImageIO.read(in);
                assertEquals(16, picture.getWidth(), file);
                assertEquals(16, picture.getHeight(), file);
            }
        }
    }

    /** The window's pictures and sheets, with the sizes that client/book/BookWindow and BookPictures cut them by, read from there. */
    @Test
    void theWindowsPicturesHaveTheSizesTheCodeCutsThemBy() throws IOException, ReflectiveOperationException {
        for (String page : List.of("path", "ce", "style", "feats", "style_base", "style_powerhouse", "style_trickster")) {
            assertSize("window_" + page, WindowArea.WIDTH, WindowArea.HEIGHT);
            assertSize("window_" + page + "_light", WindowArea.WIDTH, WindowArea.HEIGHT);
        }
        // A row for each colour of a page: the eyes with two streamers under them, and the tabs.
        int rows = size("PageLook", "ROWS");
        assertSize("window_parts", size("BookWindow", "PARTS_WIDTH"), size("BookWindow", "PARTS_HEIGHT"));
        assertEquals(size("BookWindow", "PARTS_HEIGHT"), rows * size("BookWindow", "EYE_HEIGHT") + 2 * size("BookWindow", "STREAMER_HEIGHT"));
        assertSize("tabs", 3 * size("BookPictures", "TAB_WIDTH"), rows * size("BookPictures", "TAB_HEIGHT"));
        assertSize("path_cards", 6 * size("BookPictures", "CARD_WIDTH"), SorceryPath.values().length * size("BookPictures", "CARD_HEIGHT"));
        assertSize("nodes", size("BookPictures", "NODES_WIDTH"), size("BookPictures", "NODES_HEIGHT"));
        // Three arrows, and under them four rows of medals beside the signs.
        assertSize("style_triangle", size("BookPictures", "TRIANGLE_WIDTH"), size("BookPictures", "TRIANGLE_HEIGHT"));
        assertEquals(size("BookPictures", "TRIANGLE_HEIGHT"), size("BookPictures", "MEDALS_Y") + 4 * size("BookPictures", "MEDAL"));
    }

    /** A number of the book's drawing code. It is private there, because nobody else in the mod needs it. */
    private static int size(String drawing, String name) throws ReflectiveOperationException {
        Field field = Class.forName(BookTab.class.getPackageName() + "." + drawing).getDeclaredField(name);
        field.setAccessible(true);
        return field.getInt(null);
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
