package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.sorcery.epicfightsorcery.client.SpecialWindow.State;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** The window around a special's icon: what it says, and that every style has it, in its own color. */
class SpecialWindowTest {

    /** Of the whole circle of colors: about ten degrees. */
    private static final float HUE_OFF = 0.03F;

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
    void everyStyleHasOneWindowForEachStateAndASmallOne() throws IOException {
        for (FightingStyle style : FightingStyle.values()) {
            BufferedImage large = read(SpecialWindow.picture(style));
            assertEquals(State.values().length * SpecialWindow.SIZE, large.getWidth(), style.shownName());
            assertEquals(SpecialWindow.SIZE, large.getHeight(), style.shownName());
            BufferedImage small = read(SpecialWindow.smallPicture(style));
            assertEquals(SpecialCooldownView.SMALL, small.getWidth(), style.shownName());
            assertEquals(SpecialCooldownView.SMALL, small.getHeight(), style.shownName());
        }
    }

    /** The windows are the same window in other colors, and two styles never share one. The thread of a window that is ready is its most colorful part. */
    @Test
    void theThreadHasTheColorOfTheStyle() throws IOException {
        for (FightingStyle style : FightingStyle.values()) {
            float wanted = hue(UiAccent.of(style).base());
            assertEquals(wanted, hue(mostColorful(drawn(SpecialWindow.picture(style), style), SpecialWindow.SIZE)), HUE_OFF, style.shownName());
            assertEquals(wanted, hue(mostColorful(drawn(SpecialWindow.smallPicture(style), style), SpecialCooldownView.SMALL)), HUE_OFF, style.shownName());
        }
    }

    /** As it is seen: the Brawler's file is red and is turned as it is loaded ({@link BrawlerColour}). */
    private static BufferedImage drawn(ResourceLocation picture, FightingStyle style) throws IOException {
        BufferedImage image = read(picture);
        for (int i = 0; style == FightingStyle.STEP_IN && i < image.getWidth() * image.getHeight(); i++) {
            int x = i % image.getWidth();
            int y = i / image.getWidth();
            image.setRGB(x, y, redAndBlueChanged(IconLook.raspberry(redAndBlueChanged(image.getRGB(x, y)))));
        }
        return image;
    }

    /** Minecraft keeps the two the other way round. */
    private static int redAndBlueChanged(int color) {
        return color & 0xFF00FF00 | color >> 16 & 0xFF | (color & 0xFF) << 16;
    }

    private static int mostColorful(BufferedImage picture, int width) {
        int found = 0;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < picture.getHeight(); y++) {
                int color = picture.getRGB(x, y);
                if (color >>> 24 != 0 && spread(color) > spread(found)) {
                    found = color;
                }
            }
        }
        return found;
    }

    /** How far a color is from gray. */
    private static int spread(int color) {
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;
        return Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue));
    }

    private static float hue(int color) {
        return Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null)[0];
    }

    private static BufferedImage read(ResourceLocation picture) throws IOException {
        String path = "/assets/" + picture.getNamespace() + "/" + picture.getPath();
        try (InputStream in = SpecialWindowTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return ImageIO.read(in);
        }
    }
}
