package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The picture of the four styles in {@link StyleChoiceScreen} and in {@link StylesView} (the author's design of Dec 25): Base in the middle, the other
 * three at the corners of a triangle, as in rock, paper, scissors. From each corner an arrow with two swords goes to the
 * style it beats: Trickster beats Powerhouse, Powerhouse beats Brawler, Brawler beats Trickster. The arrows are drawn into
 * the texture, so the other way round needs a new one. Beside each corner hangs a charm with the enemy it is good against.
 * <p>
 * All places are counted from the page's corner.
 */
final class StyleTriangle {

    /**
     * Where the parts of one style lie: the middle of its medal and of its name, the corners of its arrow and its charm.
     * Base has neither of these.
     */
    private record Place(int x, int y, int nameX, int nameY, int arrowX, int arrowY, int signX, int signY) {
    }

    private static final Place BASE = new Place(99, 94, 99, 117, 0, 0, 0, 0);
    private static final Place BRAWLER = new Place(29, 131, 29, 154, 42, 64, 4, 79);
    private static final Place POWERHOUSE = new Place(169, 131, 161, 154, 56, 126, 166, 79);
    private static final Place TRICKSTER = new Place(99, 44, 52, 38, 112, 61, 118, 23);

    /** The light around a medal: half its width, its rings, and how much stronger each one is than the one around it, of 255. */
    private static final int GLOW = 33;
    private static final int GLOW_RINGS = 6;
    private static final int GLOW_STRENGTH = 10;
    private static final int SOLID = 0xFF000000;

    private static Place of(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> BASE;
            case STEP_IN -> BRAWLER;
            case BRACED -> POWERHOUSE;
            case FOLDING -> TRICKSTER;
        };
    }

    static int x(FightingStyle style) {
        return of(style).x();
    }

    static int y(FightingStyle style) {
        return of(style).y();
    }

    /** False for the one in the middle: it beats nobody, and nobody beats it. */
    static boolean isCorner(FightingStyle style) {
        return style != FightingStyle.DIVERGENT;
    }

    /** The style this one beats, as the arrows show it; empty for the one in the middle. */
    static Optional<FightingStyle> beats(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> Optional.empty();
            case STEP_IN -> Optional.of(FightingStyle.FOLDING);
            case BRACED -> Optional.of(FightingStyle.STEP_IN);
            case FOLDING -> Optional.of(FightingStyle.BRACED);
        };
    }

    /**
     * Everything behind the medals, which are buttons. The pose begins at the page's corner, here and in {@link #drawNames}.
     *
     * @param lit the styles that shine: the one under the mouse and the chosen one
     */
    static void draw(GuiGraphics graphics, Predicate<FightingStyle> lit) {
        for (FightingStyle style : FightingStyle.values()) {
            Place place = of(style);
            boolean shines = lit.test(style);
            if (shines) {
                drawGlow(graphics, place.x(), place.y(), StyleLook.of(style).accent().base());
            }
            if (isCorner(style)) {
                BookPictures.styleArrow(graphics, place.arrowX(), place.arrowY(), style, shines);
                BookPictures.styleSign(graphics, place.signX(), place.signY(), style, shines);
            }
        }
    }

    /** After the medals, because the name of Base lies over the edge of its own. */
    static void drawNames(GuiGraphics graphics, Font font, Predicate<FightingStyle> lit) {
        for (FightingStyle style : FightingStyle.values()) {
            Component name = StyleSign.nameOf(style);
            int width = font.width(name);
            int x = of(style).nameX() - width / 2;
            int y = of(style).nameY();
            graphics.fill(x - 2, y - 1, x + width + 1, y + font.lineHeight, BookColors.PLATE);
            graphics.drawString(font, name, x, y, lit.test(style) ? SOLID | StyleLook.of(style).accent().shine() : BookColors.TEXT_DIM, false);
        }
    }

    /** Discs inside each other, drawn in strips. */
    private static void drawGlow(GuiGraphics graphics, int middleX, int middleY, int rgb) {
        graphics.drawManaged(() -> {
            for (int ring = 0; ring < GLOW_RINGS; ring++) {
                double radius = GLOW * (1.0 - ring / (GLOW_RINGS + 6.0));
                int color = GLOW_STRENGTH * (ring + 1) << 24 | rgb;
                for (int row = (int) -radius; row <= radius; row++) {
                    int half = (int) Math.round(Math.sqrt(radius * radius - row * row));
                    graphics.fill(middleX - half, middleY + row, middleX + half, middleY + row + 1, color);
                }
            }
        });
    }

    private StyleTriangle() {
    }
}
