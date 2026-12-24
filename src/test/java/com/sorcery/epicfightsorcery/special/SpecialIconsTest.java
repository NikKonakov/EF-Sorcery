package com.sorcery.epicfightsorcery.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Every special move has an icon of its own. A missing file would show in game as a purple and black square. */
class SpecialIconsTest {

    private static final int SIZE = 32;

    private static BufferedImage picture(SpecialMove move) throws IOException {
        ResourceLocation icon = SpecialIcons.of(move);
        String path = "/assets/" + icon.getNamespace() + "/" + icon.getPath();
        try (InputStream in = SpecialIconsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, move + " has no icon: " + path);
            return ImageIO.read(in);
        }
    }

    @Test
    void everyMoveHasAPictureOfItsOwn() throws IOException {
        Map<Integer, SpecialMove> seen = new HashMap<>();
        for (SpecialMove move : SpecialMove.values()) {
            BufferedImage icon = picture(move);
            assertEquals(SIZE, icon.getWidth(), move.id());
            assertEquals(SIZE, icon.getHeight(), move.id());
            int[] pixels = icon.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
            // The slot has no background: something is drawn, and something is left open.
            assertTrue(Arrays.stream(pixels).anyMatch(argb -> argb >>> 24 == 255), move + " is empty");
            assertTrue(Arrays.stream(pixels).anyMatch(argb -> argb >>> 24 == 0), move + " has a background");
            SpecialMove twin = seen.put(Arrays.hashCode(pixels), move);
            assertTrue(twin == null, move + " looks like " + twin);
        }
    }

    @Test
    void noPictureIsLeftOfAMoveThatIsGone() throws IOException {
        // From the project folder, where Gradle runs the tests: a list of files is not to be had from the classpath.
        ResourceLocation any = SpecialIcons.of(SpecialMove.values()[0]);
        Path folder = Path.of("src", "main", "resources", "assets", any.getNamespace(), any.getPath()).getParent();
        Set<String> moves = Arrays.stream(SpecialMove.values()).map(move -> move.id() + ".png").collect(Collectors.toSet());
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(moves, files.map(file -> file.getFileName().toString()).collect(Collectors.toSet()));
        }
    }
}
