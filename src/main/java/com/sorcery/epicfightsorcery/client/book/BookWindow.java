package com.sorcery.epicfightsorcery.client.book;

import java.io.IOException;
import java.io.InputStream;
import java.util.function.Function;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.window.FrameShape;
import com.sorcery.epicfightsorcery.client.book.window.LivingEdge;
import com.sorcery.epicfightsorcery.client.book.window.WindowArea;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * The window around one page of the book: a gothic frame of dark iron, bound with a shrine's rope
 * and closed with a paper charm (the author's choice out of three designs).
 * <p>
 * The frame is a picture, one for each {@link PageLook}. On it lie three things that move: the
 * eye that blinks, the two paper streamers, and the page's {@link LivingEdge}. The light of the
 * living edge is a second picture that holds how much each pixel answers to light; a strip of it is
 * drawn as strongly as the light shines there.
 */
final class BookWindow {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final ResourceLocation PARTS = BookPictures.picture("textures/gui/book/window_parts.png");
    private static final int PARTS_WIDTH = 68;
    private static final int PARTS_HEIGHT = 83;

    /** The eye in the arch: its place in the window, its size, and how far it is closed over one blink. */
    static final int EYE_X = 243;
    static final int EYE_Y = 25;
    static final int EYE_WIDTH = 17;
    static final int EYE_HEIGHT = 9;
    private static final int[] BLINK = {1, 2, 3, 3, 2, 1};
    private static final int BLINK_STEP = 60;
    /** Tunes how often the eye blinks. */
    private static final int BLINK_EVERY = 9000;

    /** The two streamers on the rope: their places, their size, and the time of one swing. */
    private static final int[] STREAMER_X = {197, 290};
    private static final int STREAMER_Y = 36;
    private static final int STREAMER_WIDTH = 16;
    private static final int STREAMER_HEIGHT = 10;
    private static final int STREAMERS_FROM = PageLook.ROWS * EYE_HEIGHT;
    private static final int SWING_MILLIS = 4200;

    private final ResourceLocation frame;
    private final ResourceLocation light;
    private final int row;
    private final boolean raspberry;
    private final Function<Supplier<FrameShape>, LivingEdge> makeEdge;
    /** Both made when they are first asked for, and kept until the game is closed. */
    private LivingEdge edge;
    private FrameShape shape;

    /**
     * @param file the frame's picture; the light's lies beside it with "_light" at the end of its name
     * @param row  the row of its colour on the sheets ({@link PageLook})
     * @param raspberry the red of the pictures is drawn in the Brawler's colour
     * @param edge makes what moves on the frame. It asks for the frame's shape only if it needs it: that reads two pictures
     */
    BookWindow(String file, int row, Function<Supplier<FrameShape>, LivingEdge> edge, boolean raspberry) {
        this.frame = BookPictures.picture(file);
        this.light = BookPictures.picture(file.replace(".png", "_light.png"));
        this.row = row;
        this.makeEdge = edge;
        this.raspberry = raspberry;
    }

    /** Flames and sparks around the window. Before the page. {@code left} and {@code top} are the page's corner. */
    void drawBehind(GuiGraphics graphics, int left, int top) {
        this.atWindow(graphics, left, top, () ->
                graphics.drawManaged(() -> this.edge().behind(graphics::fill, Util.getMillis())));
    }

    /** The frame and everything on it. After the page and before its text. */
    void drawFrame(GuiGraphics graphics, int left, int top) {
        long now = Util.getMillis();
        this.atWindow(graphics, left, top, () -> {
            graphics.blit(this.drawn(this.frame), 0, 0, 0.0F, 0.0F, WindowArea.WIDTH, WindowArea.HEIGHT, WindowArea.WIDTH, WindowArea.HEIGHT);
            this.drawStreamers(graphics, now);
            this.drawBlink(graphics, now);
            this.drawLight(graphics, now);
            graphics.drawManaged(() -> this.edge().onTop(graphics::fill, now));
        });
    }

    /** A lightning hits the frame. See {@link LivingEdge#struck}. */
    void struck(long seed, int x, int y, long when) {
        this.edge().struck(seed, x, y, when);
    }

    private void atWindow(GuiGraphics graphics, int left, int top, Runnable draw) {
        graphics.pose().pushPose();
        graphics.pose().translate(left - WindowArea.PAGE_X, top - WindowArea.PAGE_Y, 0.0F);
        draw.run();
        graphics.pose().popPose();
    }

    private ResourceLocation drawn(ResourceLocation picture) {
        return this.raspberry ? BrawlerColour.raspberry(picture) : picture;
    }

    private void drawStreamers(GuiGraphics graphics, long now) {
        for (int i = 0; i < STREAMER_X.length; i++) {
            double swing = Backdrop.breathe(now, SWING_MILLIS, i * 0.3);
            int lean = swing < 0.3 ? 0 : swing < 0.7 ? 1 : 2;
            graphics.blit(PARTS, STREAMER_X[i], STREAMER_Y, lean * (float) STREAMER_WIDTH,
                    STREAMERS_FROM + i * (float) STREAMER_HEIGHT, STREAMER_WIDTH, STREAMER_HEIGHT, PARTS_WIDTH, PARTS_HEIGHT);
        }
    }

    /** The open eye is part of the frame's picture; only a blink is drawn. */
    private void drawBlink(GuiGraphics graphics, long now) {
        int step = (int) (Math.floorMod(now, (long) BLINK_EVERY) / BLINK_STEP);
        if (step < BLINK.length) {
            graphics.blit(this.drawn(PARTS), EYE_X, EYE_Y, BLINK[step] * (float) EYE_WIDTH, this.row * (float) EYE_HEIGHT,
                    EYE_WIDTH, EYE_HEIGHT, PARTS_WIDTH, PARTS_HEIGHT);
        }
    }

    private void drawLight(GuiGraphics graphics, long now) {
        // A picture is drawn at once and not collected, so the blend mode set here is the one it uses.
        RenderSystem.enableBlend();
        this.edge().shine((x0, y0, x1, y1, strength) -> {
            graphics.setColor(1.0F, 1.0F, 1.0F, (float) strength);
            graphics.blit(this.drawn(this.light), x0, y0, x0, y0, x1 - x0, y1 - y0, WindowArea.WIDTH, WindowArea.HEIGHT);
        }, now);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private LivingEdge edge() {
        if (this.edge == null) {
            this.edge = this.makeEdge.apply(this::shape);
        }
        return this.edge;
    }

    /** The frame with the tabs on it, read from their pictures. */
    FrameShape shape() {
        if (this.shape == null) {
            this.shape = new FrameShape();
            forEachPixel(this.frame, WindowArea.WIDTH, WindowArea.HEIGHT, this.shape::add);
            BookPictures.addTabs(this.shape);
        }
        return this.shape;
    }

    /** What to do with a pixel of a picture that is not see-through. */
    @FunctionalInterface
    interface PixelUser {
        void use(int x, int y);
    }

    /** Goes through the solid pixels in a picture's upper left part. Without the picture there are none. */
    static void forEachPixel(ResourceLocation picture, int width, int height, PixelUser user) {
        try (InputStream file = Minecraft.getInstance().getResourceManager().getResourceOrThrow(picture).open();
                NativeImage image = NativeImage.read(file)) {
            for (int y = 0; y < Math.min(height, image.getHeight()); y++) {
                for (int x = 0; x < Math.min(width, image.getWidth()); x++) {
                    // The upper eight bits are the opacity.
                    if (image.getPixelRGBA(x, y) >>> 24 != 0) {
                        user.use(x, y);
                    }
                }
            }
        } catch (IOException e) {
            // The book still opens. Only the flames and cracks that follow this picture are missing.
            LOGGER.warn("Cannot read the book's picture {}", picture, e);
        }
    }
}
