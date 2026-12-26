package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * A small ornament written as rows of letters, one for each pixel: what the looks without a picture of their own
 * wear at each step ({@link Growth}). The letters: {@code o} the dark edge, {@code i j k l} iron from dark to light,
 * {@code b c d} bone from light to dark, {@code r s t} the red thread and its light, {@code f g h} gold from light to
 * dark, {@code v w x y} the violet of a crystal: middle, light, brightest, dark. Anything else is left free.
 */
final class Stamp {
    private Stamp() {}

    /**
     * @param mirrored the drawing is turned round from left to right
     * @param light    how strong the light of a new step lies on it, 0 to 1; its dark edge stays dark
     */
    static void draw(Canvas canvas, int left, int top, boolean mirrored, float light, String... rows) {
        for (int row = 0; row < rows.length; row++) {
            drawRow(canvas, left, top + row, mirrored, light, rows[row]);
        }
    }

    /** The same turned upside down: its last row is at the top. */
    static void hanging(Canvas canvas, int left, int top, boolean mirrored, float light, String... rows) {
        for (int row = 0; row < rows.length; row++) {
            drawRow(canvas, left, top + rows.length - 1 - row, mirrored, light, rows[row]);
        }
    }

    private static void drawRow(Canvas canvas, int left, int y, boolean mirrored, float light, String row) {
        for (int column = 0; column < row.length(); column++) {
            char letter = row.charAt(column);
            int color = color(letter);
            if (color != 0) {
                int x = left + (mirrored ? row.length() - 1 - column : column);
                canvas.fill(x, y, x + 1, y + 1, letter == 'o' ? color : PixelGrid.mix(color, GateArt.WHITE, light));
            }
        }
    }

    private static int color(char letter) {
        return switch (letter) {
            case 'o' -> GateArt.IRON_DARK;
            case 'i' -> 0xFF372759;
            case 'j' -> 0xFF4A3970;
            case 'k' -> 0xFF715E99;
            case 'l' -> 0xFFB1A2CF;
            case 'b' -> GateArt.CORD_LIGHT;
            case 'c' -> 0xFFBEAAB0;
            case 'd' -> 0xFF79617D;
            case 'r' -> 0xFFD63640;
            case 's' -> 0xFF8C1A2E;
            case 't' -> 0xFFFF867C;
            case 'f' -> GateArt.GOLD_LIGHT;
            case 'g' -> GateArt.GOLD;
            case 'h' -> GateArt.GOLD_DARK;
            case 'v' -> GateArt.ENERGY_BASE;
            case 'w' -> GateArt.ENERGY_LIGHT;
            case 'x' -> GateArt.ENERGY_BRIGHT;
            case 'y' -> 0xFF542AB0;
            default -> 0;
        };
    }
}
