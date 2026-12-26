package com.sorcery.epicfightsorcery.client;

/**
 * How an icon of the slot is changed for its state, as plain numbers. Colors are whole numbers as
 * Minecraft keeps them in a picture: alpha, blue, green, red, with red the lowest byte.
 */
final class IconLook {
    private IconLook() {}

    /** The same lightness without the color, for the eye: green counts most, blue least. */
    static int gray(int abgr) {
        int red = abgr & 255;
        int green = abgr >> 8 & 255;
        int blue = abgr >> 16 & 255;
        int light = Math.round(0.299F * red + 0.587F * green + 0.114F * blue);
        return abgr & 0xFF000000 | light << 16 | light << 8 | light;
    }
}
