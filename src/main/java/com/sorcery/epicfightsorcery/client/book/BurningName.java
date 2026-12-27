package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * The name of a special on the Moves page that turns into the name it has with Focus and burns there ({@link BurningWord}). Where the letters cannot be
 * read, in another font or another script, the new name simply takes the old one's place, in the blue of the Focus.
 */
final class BurningName {
    private static final int STILL = BurningWord.CHANGE + BurningWord.ROUND;

    private static final ResourceLocation FONT = ResourceLocation.withDefaultNamespace("textures/font/ascii.png");

    private final Font font;
    private final String before;
    private final String after;
    @Nullable
    private final BurningWord word;
    /** Worked out when it is first drawn: first the change, then the quiet fire, then the one that stands still. */
    private final int[][] pictures = new int[STILL + 1][];

    /**
     * @param fire what the new name burns in
     * @param seed another number for every name of the page
     */
    BurningName(Font font, Optional<FontLetters> letters, String before, String after, BurningWord.Fire fire, long seed) {
        this.font = font;
        this.before = before;
        this.after = after;
        // The widths agree only when the game writes with the same letters.
        this.word = letters.filter(known -> agree(font, known, before) && agree(font, known, after))
            .map(known -> new BurningWord(known.write(before), known.write(after), BookColors.TEXT & 0xFFFFFF, fire, seed)).orElse(null);
    }

    /** The game's own letters. Empty when a resource pack brings a picture of another size. */
    static Optional<FontLetters> letters(ResourceManager files) {
        try (InputStream file = files.open(FONT); NativeImage picture = NativeImage.read(file)) {
            if (picture.getWidth() != FontLetters.SHEET || picture.getHeight() != FontLetters.SHEET) {
                return Optional.empty();
            }
            boolean[] lit = new boolean[FontLetters.SHEET * FontLetters.SHEET];
            for (int i = 0; i < lit.length; i++) {
                lit[i] = picture.getLuminanceOrAlpha(i % FontLetters.SHEET, i / FontLetters.SHEET) != 0;
            }
            return Optional.of(new FontLetters(lit));
        } catch (IOException missing) {
            return Optional.empty();
        }
    }

    private static boolean agree(Font font, FontLetters letters, String text) {
        return letters.knows(text) && letters.width(text) == font.width(text);
    }

    String now(boolean isShown) {
        return isShown ? this.after : this.before;
    }

    /** @param still the picture that stands still in place of the fire */
    void draw(GuiGraphics graphics, int x, int y, FocusShown focus, boolean still) {
        boolean isShown = focus.isShown(still);
        if (this.word == null || !isShown && (still || focus.change() == 0)) {
            graphics.drawString(this.font, this.now(isShown), x, y, isShown ? BookColors.FOCUS : BookColors.TEXT, false);
            return;
        }
        int[] picture = this.picture(still ? STILL : focus.change() < BurningWord.CHANGE ? focus.change() : BurningWord.CHANGE + focus.burns());
        // Many small rectangles, collected first and sent to the graphics card in one go.
        graphics.drawManaged(() -> this.drawRuns(graphics, picture, x - BurningWord.SIDE, y - BurningWord.ABOVE));
    }

    private int[] picture(int number) {
        if (this.pictures[number] == null) {
            this.pictures[number] = number == STILL ? this.word.still()
                : number < BurningWord.CHANGE ? this.word.change(number) : this.word.quiet(number - BurningWord.CHANGE);
        }
        return this.pictures[number];
    }

    /** Neighbouring pixels of one colour become one rectangle. */
    private void drawRuns(GuiGraphics graphics, int[] picture, int x, int y) {
        int width = this.word.width();
        for (int row = 0; row < this.word.height(); row++) {
            int column = 0;
            while (column < width) {
                int color = picture[row * width + column];
                int end = column + 1;
                while (end < width && picture[row * width + end] == color) {
                    end++;
                }
                if (color >>> 24 != 0) {
                    graphics.fill(x + column, y + row, x + end, y + row + 1, color);
                }
                column = end;
            }
        }
    }
}
