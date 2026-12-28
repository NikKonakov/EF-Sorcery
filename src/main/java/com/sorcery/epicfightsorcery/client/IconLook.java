package com.sorcery.epicfightsorcery.client;

/**
 * How an icon of the slot is changed for its state, as plain numbers. Colors are whole numbers as
 * Minecraft keeps them in a picture: alpha, blue, green, red, with red the lowest byte.
 */
final class IconLook {
    private IconLook() {}

    private static final double HARDLY_A_COLOUR = 0.15;
    private static final double TO_ORANGE = 0.12;
    private static final double TO_MAGENTA = 0.45;

    /** The same lightness without the color, for the eye: green counts most, blue least. */
    static int gray(int abgr) {
        int red = abgr & 255;
        int green = abgr >> 8 & 255;
        int blue = abgr >> 16 & 255;
        int light = Math.round(0.299F * red + 0.587F * green + 0.114F * blue);
        return abgr & 0xFF000000 | light << 16 | light << 8 | light;
    }

    /** A color as the game writes it, alpha, red, green, blue, in the order a picture keeps it. */
    static int asThePictureKeepsIt(int argb) {
        return argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF;
    }

    /** Red turned to raspberry, as light and as strong as it was. Every other colour, grey and white stay. */
    static int raspberry(int abgr) {
        int red = abgr & 255;
        int green = abgr >> 8 & 255;
        int blue = abgr >> 16 & 255;
        int least = Math.min(green, blue);
        int strong = red - least;
        // On the colour circle: from a little over half way to magenta to where orange begins.
        boolean isRed = red > green && red > blue && strong > HARDLY_A_COLOUR * red && green - blue < strong * TO_ORANGE && blue - green < strong * TO_MAGENTA;
        return isRed ? abgr & 0xFF000000 | least + strong / 2 << 16 | least << 8 | red : abgr;
    }
}
