package com.sorcery.epicfightsorcery.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Every special move has an icon of its own. A missing file would show in game as a purple and black square. */
class SpecialIconsTest {

    private static final int SIZE = 34;

    private static BufferedImage picture(SpecialMove move) throws IOException {
        return read(SpecialIcons.of(move), move.id());
    }

    private static BufferedImage read(ResourceLocation icon, String of) throws IOException {
        String path = "/assets/" + icon.getNamespace() + "/" + icon.getPath();
        try (InputStream in = SpecialIconsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, of + " has no icon: " + path);
            return ImageIO.read(in);
        }
    }

    @Test
    void everyMoveHasAPictureOfItsOwn() throws IOException {
        Map<Integer, SpecialMove> seen = new HashMap<>();
        for (SpecialMove move : SpecialMove.values()) {
            if (move.strikesAs() != move) {
                assertEquals(SpecialIcons.of(move.strikesAs()), SpecialIcons.of(move), move + " is a second way into another special and shows its picture");
                continue;
            }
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
    void theGlideInTheZoneHasAPictureOfItsOwn() throws IOException {
        BufferedImage glide = read(SpecialIcons.zoneGlide(), "the glide");
        assertEquals(SIZE, glide.getWidth());
        assertEquals(SIZE, glide.getHeight());
        int[] pixels = glide.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
        assertFalse(Arrays.equals(pixels, picture(SpecialMove.SLIDE).getRGB(0, 0, SIZE, SIZE, null, 0, SIZE)), "it looks like the slide");
        assertFalse(Arrays.equals(pixels, read(SpecialIcons.withFocus(SpecialMove.SLIDE), "the sprint").getRGB(0, 0, SIZE, SIZE, null, 0, SIZE)), "it looks like the sprint");
    }

    @Test
    void theOneOfTheTricksterInTheZoneHasAPictureOfItsOwn() throws IOException {
        BufferedImage shadow = read(SpecialIcons.zoneShadow(), "the shadow");
        assertEquals(SIZE, shadow.getWidth());
        assertEquals(SIZE, shadow.getHeight());
        assertFalse(Arrays.equals(shadow.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE), picture(SpecialMove.CHASE_START).getRGB(0, 0, SIZE, SIZE, null, 0, SIZE)), "it looks like the leap");
    }

    @Test
    void everyStyleHasAnIconForItsZone() throws IOException {
        Set<Integer> seen = new HashSet<>();
        for (FightingStyle style : FightingStyle.values()) {
            BufferedImage icon = read(SpecialIcons.zone(style), "the Zone of " + style);
            assertEquals(SIZE, icon.getWidth(), style.id());
            assertEquals(SIZE, icon.getHeight(), style.id());
            assertTrue(seen.add(Arrays.hashCode(icon.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE))), style + " looks like another one");
        }
    }

    @Test
    void noPictureIsLeftOfAMoveThatIsGone() throws IOException {
        // From the project folder, where Gradle runs the tests: a list of files is not to be had from the classpath.
        ResourceLocation any = SpecialIcons.of(SpecialMove.values()[0]);
        Path folder = Path.of("src", "main", "resources", "assets", any.getNamespace(), any.getPath()).getParent();
        Set<String> moves = Arrays.stream(SpecialMove.values()).map(move -> move.strikesAs().id() + ".png").collect(Collectors.toSet());
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(moves, files.map(file -> file.getFileName().toString()).collect(Collectors.toSet()));
        }
    }
}
