package com.sorcery.epicfightsorcery.client.book.backdrop;

/**
 * The colours of the galaxy behind the Style page: the trail of stars takes the shades of the player's fighting style.
 * The far stars around it keep theirs.
 *
 * @param inner  0xRRGGBB, the stars near the middle. From here outwards the shades get darker, except in {@link #VIOLET}
 * @param near   the next ones
 * @param far    the next ones
 * @param outer  the stars at the ends of the arms
 * @param core   the soft light in the middle
 * @param strength how brightly the trail shines, 1 for the violet one. The styles' trails are brighter, so that a glance tells the colour
 */
public record StarTrail(int inner, int near, int far, int outer, int core, double strength) {

    /** Cursed energy: before a style is chosen. */
    public static final StarTrail VIOLET = new StarTrail(0x9A5CFF, 0x6D3BE0, 0x4A56D8, 0x3A7AD0, 0x4B22A8, 1.0);
    public static final StarTrail BLUE = new StarTrail(0xE4EAFF, 0xBAC8F2, 0x8A9CD8, 0x4C5C9C, 0x303C70, 1.25);
    public static final StarTrail RED = new StarTrail(0xFFC2B8, 0xFF7A78, 0xEA2F45, 0xA01C34, 0x7A1024, 1.5);
    public static final StarTrail RASPBERRY = new StarTrail(0xFFC8E0, 0xFF86C0, 0xE03A92, 0x9A1C68, 0x741050, 1.5);
    public static final StarTrail AMBER = new StarTrail(0xFFF2B0, 0xFFD060, 0xF0A01C, 0xB06C10, 0x6E4406, 1.25);
    public static final StarTrail MINT = new StarTrail(0xC9FFEF, 0x78F2D2, 0x22CFA8, 0x168E7C, 0x0C5A4C, 1.25);

    /** @param out how far out on an arm a star stands, 0 to 1 */
    int at(double out) {
        return out < 0.25 ? this.inner : out < 0.5 ? this.near : out < 0.75 ? this.far : this.outer;
    }

    /** One trail on the way to another. @param way 0 for this one, 1 for the other */
    public StarTrail towards(StarTrail other, double way) {
        if (way <= 0.0 || way >= 1.0) {
            return way <= 0.0 ? this : other;
        }
        return new StarTrail(mix(this.inner, other.inner, way), mix(this.near, other.near, way), mix(this.far, other.far, way),
                mix(this.outer, other.outer, way), mix(this.core, other.core, way), this.strength + (other.strength - this.strength) * way);
    }

    private static int mix(int from, int to, double way) {
        int mixed = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int begins = from >> shift & 255;
            mixed |= (int) Math.round(begins + ((to >> shift & 255) - begins) * way) << shift;
        }
        return mixed;
    }
}
