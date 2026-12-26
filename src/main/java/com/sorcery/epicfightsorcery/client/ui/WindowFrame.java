package com.sorcery.epicfightsorcery.client.ui;

import java.util.List;

/**
 * Where the title bar of a window and its buttons are, as plain arithmetic, so
 * {@code WindowFrameTest} checks at every interface scale that a button can be hit.
 * <p>
 * The bar has a size of its own. A window's content can be drawn at a third of its designed
 * size to leave the fight visible, and a button that shrank with it could not be clicked. So
 * the bar is the same height on every window, whatever size its content has, and is worked out
 * from the "GUI Scale" option alone. Lengths in "bar pixels" below are before that scaling;
 * everything else is in GUI pixels.
 *
 * @param box       the whole window; while minimized or hidden it is only the bar
 * @param scale     the size the bar is drawn at: GUI pixels per bar pixel
 * @param minimized true while only the bar is shown
 * @param buttons   the buttons on it, from left to right; the last one touches the right edge. They
 *                  can be pressed, and are drawn, only while F7 is open
 */
record WindowFrame(HudBox box, float scale, boolean minimized, List<PartButton> buttons) {

    /** Tunes the height of the bar, and the width and height of a button on it, in bar pixels. */
    static final int BAR = 14;
    /** Tunes the free space beside the title, in bar pixels. */
    static final int PAD = 4;
    /**
     * Tunes how small the bar gets: a pixel of its letters and signs is never less than this many
     * pixels of the screen. With 2 a button is 28 screen pixels wide or more.
     */
    private static final int FEWEST_SCREEN_PIXELS = 2;

    /**
     * The size the bar is drawn at: about half of Minecraft's own letters where the "GUI
     * Scale" is 4 or more, and larger below that. Always a whole number of screen pixels, which
     * keeps the letters even.
     *
     * @param guiScale the "GUI Scale" in use: screen pixels per GUI pixel
     */
    static float scaleFor(int guiScale) {
        int full = Math.max(1, guiScale);
        return Math.max(FEWEST_SCREEN_PIXELS, Math.round(full / 2.0F)) / (float) full;
    }

    /** The bar's height in GUI pixels. */
    static int barHeight(float scale) {
        return HudSpots.scaled(BAR, scale);
    }

    /**
     * The size of a window around this content. The bar needs room for the title and the buttons,
     * so a narrow content gets a wider window.
     *
     * @param titleWidth the width of the title's text, in bar pixels
     */
    static UiSize outer(UiSize content, float scale, int titleWidth, int buttons, boolean minimized) {
        int narrowest = HudSpots.scaled(titleWidth + 2 * PAD + buttons * BAR, scale);
        // A minimized window keeps its width, so its buttons stay where they were.
        return new UiSize(Math.max(content.width(), narrowest), barHeight(scale) + (minimized ? 0 : content.height()));
    }

    /** The title bar, which is the handle of the window. */
    HudBox bar() {
        return new HudBox(this.box.x(), this.box.y(), this.box.width(), barHeight(this.scale));
    }

    /** The window's width and height in bar pixels: the frame is drawn in these. */
    int widthInBar() {
        return (int) Math.floor(this.box.width() / this.scale + 0.001F);
    }

    int heightInBar() {
        return (int) Math.floor(this.box.height() / this.scale + 0.001F);
    }

    /** The left edge of a button, counted from the window's left edge in bar pixels. */
    int buttonLeft(int index) {
        return this.widthInBar() - (this.buttons.size() - index) * BAR;
    }

    /** Where this button is on the screen: at least all of it. */
    HudBox buttonBox(PartButton button) {
        int left = (int) Math.floor(this.box.x() + this.buttonLeft(this.buttons.indexOf(button)) * this.scale);
        return new HudBox(left, this.box.y(), (int) Math.ceil(BAR * this.scale), this.bar().height());
    }

    /** The button at this point of the screen, or null. */
    PartButton buttonAt(double pointX, double pointY) {
        if (!this.bar().contains(pointX, pointY)) {
            return null;
        }
        int index = (int) Math.floor(((pointX - this.box.x()) / this.scale - this.buttonLeft(0)) / BAR);
        // The sliver right of the last button, less than a bar pixel, belongs to it.
        return index < 0 ? null : this.buttons.get(Math.min(index, this.buttons.size() - 1));
    }
}
