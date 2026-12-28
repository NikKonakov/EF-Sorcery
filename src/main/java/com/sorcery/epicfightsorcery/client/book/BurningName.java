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
 * <p>
 * The ordinary name of a special that is another move in the Zone burns too, reddish and with its own letters, as long as no Focus is called.
 */
final class BurningName {
    private static final int STILL = BurningWord.CHANGE + BurningWord.ROUND;

    private static final ResourceLocation FONT = ResourceLocation.withDefaultNamespace("textures/font/ascii.png");

    private final Font font;
    private final String before;
    /** Null for one that stays as it is with Focus: then this is only its fire of the Zone. */
    @Nullable
    private final String after;
    @Nullable
    private final BurningWord word;
    /** Worked out when it is first drawn: first the change, then the quiet fire, then the one that stands still. */
    private final int[][] pictures = new int[STILL + 1][];
    /** The ordinary name in the fire of the Zone; null when this one is the same move there. */
    @Nullable
    private final BurningWord inTheZone;
    /** One round of that fire, then the picture that stands still. */
    private final int[][] zonePictures = new int[BurningWord.ROUND + 1][];

    /**
     * @param after            null when nothing changes with Focus
     * @param changesInTheZone without Focus it is another move in the Zone
     * @param seed             another number for every name of the page
     */
    BurningName(Font font, Optional<FontLetters> letters, String before, @Nullable String after, boolean changesInTheZone, long seed) {
        this.font = font;
        this.before = before;
        this.after = after;
        // The widths agree only when the game writes with the same letters.
        this.word = letters.filter(known -> after != null && agree(font, known, before) && agree(font, known, after))
            .map(known -> new BurningWord(known.write(before), known.write(after), BookColors.TEXT & 0xFFFFFF, BurningWord.Fire.FOCUS, seed)).orElse(null);
        this.inTheZone = letters.filter(known -> changesInTheZone && agree(font, known, before))
            .map(known -> new BurningWord(known.write(before), known.write(before), BookColors.TEXT & 0xFFFFFF, BurningWord.Fire.ZONE, seed)).orElse(null);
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
        if (this.inTheZone != null && !isShown && (still || focus.change() == 0 || this.after == null)) {
            this.draw(graphics, this.inTheZone, this.zonePicture(still ? BurningWord.ROUND : focus.age()), x, y);
            return;
        }
        if (this.after == null) {
            return;
        }
        if (this.word == null || !isShown && (still || focus.change() == 0)) {
            graphics.drawString(this.font, this.now(isShown), x, y, isShown ? BookColors.FOCUS : BookColors.TEXT, false);
            return;
        }
        this.draw(graphics, this.word, this.picture(still ? STILL : focus.change() < BurningWord.CHANGE ? focus.change() : BurningWord.CHANGE + focus.burns()), x, y);
    }

    private void draw(GuiGraphics graphics, BurningWord word, int[] picture, int x, int y) {
        // Many small rectangles, collected first and sent to the graphics card in one go.
        graphics.drawManaged(() -> drawRuns(graphics, word, picture, x - BurningWord.SIDE, y - BurningWord.ABOVE));
    }

    private int[] zonePicture(int number) {
        if (this.zonePictures[number] == null) {
            this.zonePictures[number] = number == BurningWord.ROUND ? this.inTheZone.still() : this.inTheZone.quiet(number);
        }
        return this.zonePictures[number];
    }

    private int[] picture(int number) {
        if (this.pictures[number] == null) {
            this.pictures[number] = number == STILL ? this.word.still()
                : number < BurningWord.CHANGE ? this.word.change(number) : this.word.quiet(number - BurningWord.CHANGE);
        }
        return this.pictures[number];
    }

    /** Neighbouring pixels of one colour become one rectangle. */
    private static void drawRuns(GuiGraphics graphics, BurningWord word, int[] picture, int x, int y) {
        int width = word.width();
        for (int row = 0; row < word.height(); row++) {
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
