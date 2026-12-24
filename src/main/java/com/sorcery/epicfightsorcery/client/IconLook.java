package com.sorcery.epicfightsorcery.client;

/**
 * How an icon of the slot is made to stand out from the world behind it, as plain numbers. Colors are
 * whole numbers as Minecraft keeps them in a picture: alpha, blue, green, red, with red the lowest
 * byte.
 */
final class IconLook {
    private IconLook() {}

    /** From this opacity on a pixel belongs to the sign; below it is only a soft edge. */
    private static final int SOLID = 230;

    /** The shadow: how dark it is beside the sign, and over how many pixels it runs out. */
    private static final double SHADOW_DARKEST = 0.8;
    private static final double SHADOW_REACH = 5.0;
    private static final double SHADOW_FALL = 1.5;

    /** The same lightness without the color, for the eye: green counts most, blue least. */
    static int gray(int abgr) {
        int red = abgr & 255;
        int green = abgr >> 8 & 255;
        int blue = abgr >> 16 & 255;
        int light = Math.round(0.299F * red + 0.587F * green + 0.114F * blue);
        return abgr & 0xFF000000 | light << 16 | light << 8 | light;
    }

    /**
     * How far each pixel is from the sign, from the middle of one pixel to the middle of the other:
     * 0 on the sign itself. Whatever surrounds the sign is worked out from this.
     *
     * @param picture the icon, row by row
     * @param margin  the pixels added around the icon on every side
     * @return row by row, for the icon with its margin; infinite where the sign is more than the margin
     *     away, across or down
     */
    static double[] distances(int[] picture, int width, int height, int margin) {
        int wide = width + 2 * margin;
        int high = height + 2 * margin;
        double[] distances = new double[wide * high];
        for (int y = 0; y < high; y++) {
            for (int x = 0; x < wide; x++) {
                double nearest = Double.POSITIVE_INFINITY;
                for (int signY = Math.max(0, y - 2 * margin); signY <= Math.min(height - 1, y); signY++) {
                    for (int signX = Math.max(0, x - 2 * margin); signX <= Math.min(width - 1, x); signX++) {
                        if (picture[signY * width + signX] >>> 24 >= SOLID) {
                            double across = x - margin - signX;
                            double down = y - margin - signY;
                            nearest = Math.min(nearest, across * across + down * down);
                        }
                    }
                }
                distances[y * wide + x] = Math.sqrt(nearest);
            }
        }
        return distances;
    }

    /** The opacity of the soft shadow at this distance from the sign, 0 to 255. None on the sign. */
    static int shadow(double distance) {
        if (distance <= 0) {
            return 0;
        }
        double left = Math.clamp(1 - (distance - 1) / SHADOW_REACH, 0.0, 1.0);
        return (int) Math.round(255 * SHADOW_DARKEST * Math.pow(left, SHADOW_FALL));
    }
}
