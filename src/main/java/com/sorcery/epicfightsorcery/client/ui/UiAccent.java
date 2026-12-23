package com.sorcery.epicfightsorcery.client.ui;

/**
 * A colour in five steps, from nearly black to nearly white. A screen or a page takes one, and its
 * frame, lines and light all come from it. So the player knows a page by its colour before reading
 * its title. The author's wish of 2026-12-22: "every screen a little different in colour".
 * <p>
 * Colour is never the only sign: each page of the book also has its own seal and its own movement,
 * for players who do not tell these colours apart. The steps differ in lightness for the same reason.
 * <p>
 * The colours are written 0xRRGGBB, without opacity. The textures of the book's window are painted
 * in the same ones ({@code textures/gui/book/}), so a change here needs new textures as well.
 */
public enum UiAccent {

    /** Moon silver: calm, for a beginning. */
    MOON(0x0F1D2A, 0x27485E, 0x5F97AE, 0xAEDBE4, 0xF0FCFF),
    /** Violet: cursed energy. */
    ENERGY(0x1A0A42, 0x43209A, 0x7D45EF, 0xB58BFF, 0xF2E8FF),
    /** Dark red: a fight. The darkest of the four. */
    STRIKE(0x2A040C, 0x6A0E20, 0xC2243C, 0xF8776E, 0xFFE4D8),
    /** Gold: deeds. The lightest of the four. */
    DEEDS(0x2E1A05, 0x7D4D14, 0xDC9F34, 0xFBD77C, 0xFFF6D4);

    private final int deep;
    private final int dark;
    private final int base;
    private final int light;
    private final int shine;

    UiAccent(int deep, int dark, int base, int light, int shine) {
        this.deep = deep;
        this.dark = dark;
        this.base = base;
        this.light = light;
        this.shine = shine;
    }

    public int deep() {
        return this.deep;
    }

    public int dark() {
        return this.dark;
    }

    public int base() {
        return this.base;
    }

    public int light() {
        return this.light;
    }

    public int shine() {
        return this.shine;
    }
}
