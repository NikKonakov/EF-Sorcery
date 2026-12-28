package com.sorcery.epicfightsorcery.client.ui;

import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;

/**
 * A colour in five steps, from nearly black to nearly white. A screen or a page takes one, and its
 * frame, lines and light all come from it. So the player knows a page by its colour before reading
 * its title. The author: "every screen a little different in colour".
 * <p>
 * Colour is never the only sign: each page of the book also has its own seal and its own movement,
 * for players who do not tell these colours apart. The steps differ in lightness for the same reason.
 * <p>
 * The Style page alone has several: it takes the colour of the player's fighting style.
 * <p>
 * The colours are written 0xRRGGBB, without opacity. The textures of the book's window are painted
 * in the same ones ({@code textures/gui/book/}), so a change here needs new textures as well.
 */
public enum UiAccent {

    /** Moon silver: calm, for a beginning. */
    MOON(0x0F1D2A, 0x27485E, 0x5F97AE, 0xAEDBE4, 0xF0FCFF),
    /** Violet: cursed energy. */
    ENERGY(0x1A0A42, 0x43209A, 0x7D45EF, 0xB58BFF, 0xF2E8FF),
    /** Dark red: a fight. The darkest of all. */
    STRIKE(0x2A040C, 0x6A0E20, 0xC2243C, 0xF8776E, 0xFFE4D8),
    /** Gold: deeds. The lightest of the four pages. */
    DEEDS(0x2E1A05, 0x7D4D14, 0xDC9F34, 0xFBD77C, 0xFFF6D4),
    /** Steel blue: the fighting style Base. Paler than the blue of the Focus, which can show on the screen at the same time. */
    BASE(0x111830, 0x343F70, 0x8A9CD8, 0xBAC8F2, 0xEEF2FF),
    /** Raspberry: the Brawler. Not red, which is the Black Flash. */
    BRAWLER(0x2A0418, 0x6A0E40, 0xC82A80, 0xF880BC, 0xFFE2F0),
    /** Amber: the Powerhouse. */
    POWERHOUSE(0x2E1603, 0x86500C, 0xF09A1C, 0xFFC850, 0xFFF4D0),
    /** Mint: the Trickster. */
    TRICKSTER(0x04241D, 0x0E6B55, 0x22CFA8, 0x78F2D2, 0xE8FFF8);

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

    /** The colour of a fighting style, the same on its page in the book and in a fight. */
    public static UiAccent of(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> BASE;
            case STEP_IN -> BrawlerColour.RED.isOn() ? STRIKE : BRAWLER;
            case BRACED -> POWERHOUSE;
            case FOLDING -> TRICKSTER;
        };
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
