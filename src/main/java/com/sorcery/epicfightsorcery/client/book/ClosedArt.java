package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.book.window.PlaceFire;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * How a place that is closed for a Sorcerer looks in Epic Fight's skill screen: dark, in chains,
 * with a padlock, and burning with cursed energy. The author's request of Dec 25: the same chain
 * and padlock as on a closed path card, so that a player connects the two. No Minecraft classes.
 * <p>
 * Two shapes. The square of a slot is only 18 pixels wide: the card's chain would show one link
 * there, so it has small links, crossed (the author's pick), and a small padlock. A row of the
 * list of skills has room for the card's own links and padlock.
 * <p>
 * From the back to the front: {@link #drawGround}, the skill's icon, {@link #drawFlames} (on a row
 * before the icon), {@link #drawChains}. The icon and the name are the caller's.
 * <p>
 * The icon of a closed weapon skill in the fight gets only the chains ({@link #drawOnFightIcon}):
 * no fire, no dark ground and no swing, because nothing there may draw the eye from the enemy.
 */
public final class ClosedArt {

    /** The size of a slot's square and of a row, as Epic Fight has them. */
    public static final int SLOT = 18;
    public static final int ROW_WIDTH = 147;
    public static final int ROW_HEIGHT = 24;

    /** The colours of the ink outline and of a closed path card's inside. */
    public static final int INK = ChainArt.INK;
    private static final int GROUND = 0xFF120C22;
    private static final int LIT = 0xFF000000 | UiAccent.ENERGY.light();

    /**
     * One link of the small chain and the bar to the next, running down to the right. The letters are
     * the ones of {@link ChainArt}. {@link #cross} repeats it from corner to corner.
     */
    static final String[] SMALL_LINK = {
            "hh...",
            "h.m..",
            ".mdd.",
            "..dh.",
            "....m"};
    /** The same for the larger icon in the fight, with room for a hole in the link. */
    static final String[] LARGE_LINK = {
            "hhh.....",
            "h..h....",
            "h...m...",
            ".h...d..",
            "..m..d..",
            "...ddd..",
            "......h.",
            ".......m"};
    private static final ChainArt.Padlock SMALL_PADLOCK = new ChainArt.Padlock(new String[] {
            "..kkkkk..",
            ".khhhhmk.",
            ".khkkkdk.",
            ".khk.kdk.",
            ".khk.kdk."}, new String[] {
            "kkkkkkkkk",
            "kyyyyggok",
            "kygkkkgok",
            "kyggkggok",
            "kggggoook",
            "kkkkkkkkk"});
    /** Where the small padlock hangs, from the square's top: its body lies on the crossing. */
    private static final int SMALL_PADLOCK_Y = 4;
    private static final String[] SLOT_CROSS = cross(SMALL_LINK, -1, SLOT);

    /** The size of a weapon skill's icon in the fight, as Epic Fight has it. It has room for the card's padlock. */
    public static final int FIGHT_ICON = 32;
    private static final int FIGHT_PADLOCK_Y = 7;
    private static final String[] FIGHT_CROSS = cross(LARGE_LINK, 0, FIGHT_ICON);
    private static final ChainMotion STILL = new ChainMotion(1.0, 0.0, 0.0, true, true, 0.0, 0.0, ChainMotion.NO_SPARKS);

    /** On a row: the chain begins behind the icon and runs under the name, the padlock hangs near its end. */
    private static final int CHAIN_X = 23;
    private static final int CHAIN_Y = 16;
    private static final int PADLOCK_X = 133;
    private static final int PADLOCK_Y = 6;
    /** How far the row's chain goes along with a swing of the padlock. */
    private static final double PULL = 3.0;

    /** So many fires of each shape, so that closed places next to each other do not burn alike. */
    private static final int FIRES = 4;
    private static final ClosedArt[] SLOTS = new ClosedArt[FIRES];
    private static final ClosedArt[] ROWS = new ClosedArt[FIRES];

    private final int number;
    private final int width;
    private final int height;
    private final PlaceFire fire;

    private ClosedArt(int number, int width, int height, PlaceFire fire) {
        this.number = number;
        this.width = width;
        this.height = height;
        this.fire = fire;
    }

    /** @param number any number that stays the same for the slot; it picks the fire and when the padlock swings */
    public static ClosedArt slot(int number) {
        int which = Math.floorMod(number, FIRES);
        if (SLOTS[which] == null) {
            SLOTS[which] = new ClosedArt(which, SLOT, SLOT, new PlaceFire(SLOT, SLOT, 2.6, 5.4, 11L + 10L * which));
        }
        return SLOTS[which];
    }

    /** @param number any number that stays the same for the skill */
    public static ClosedArt row(int number) {
        int which = Math.floorMod(number, FIRES);
        if (ROWS[which] == null) {
            ROWS[which] = new ClosedArt(which, ROW_WIDTH, ROW_HEIGHT,
                    new PlaceFire(ROW_WIDTH, ROW_HEIGHT, 2.2, 5.0, 211L + 10L * which));
        }
        return ROWS[which];
    }

    /** The flames around the place and its dark ground, which hides what was drawn there before. */
    public void drawGround(Canvas canvas, int x, int y, long millis, boolean lit) {
        this.fire.drawAround(canvas, x, y, millis);
        canvas.fill(x, y, x + this.width, y + this.height, lit ? LIT : INK);
        canvas.fill(x + 1, y + 1, x + this.width - 1, y + this.height - 1, GROUND);
    }

    /** The flames that rise inside the place. */
    public void drawFlames(Canvas canvas, int x, int y, long millis) {
        this.fire.drawInside(canvas, x, y, millis);
    }

    /** The chains and the padlock. They stay inside the place. */
    public void drawChains(Canvas canvas, int x, int y, long millis) {
        ChainMotion motion = ChainMotion.at(this.number, ChainMotion.LONG_AGO, millis);
        if (this.width == SLOT) {
            Canvas slot = ChainArt.inside(canvas, x, y, SLOT, SLOT);
            ChainArt.drawRows(slot, SLOT_CROSS, x, y);
            ChainArt.drawLock(slot, SMALL_PADLOCK, x + SLOT / 2, y + SMALL_PADLOCK_Y, motion);
        } else {
            drawRowChain(ChainArt.inside(canvas, x + CHAIN_X, y, this.width - CHAIN_X, this.height), x, y, motion);
        }
    }

    /** The crossed chains and the padlock over an icon in the fight. They stay inside the icon. */
    public static void drawOnFightIcon(Canvas canvas, int x, int y) {
        ChainArt.drawRows(canvas, FIGHT_CROSS, x, y);
        ChainArt.drawLock(canvas, ChainArt.PADLOCK, x + FIGHT_ICON / 2, y + FIGHT_PADLOCK_Y, STILL);
    }

    /**
     * Two chains of such links from corner to corner of a square, with a dark outline, as rows of
     * characters. The second one is the first in a mirror and lies on top.
     *
     * @param first where the first link begins; below zero its corner is cut off, as if the chain went on
     */
    private static String[] cross(String[] chain, int first, int size) {
        char[][] metal = new char[size][size];
        int step = chain.length;
        for (boolean mirrored : new boolean[] {false, true}) {
            for (int start = first; start < size; start += step) {
                for (int row = 0; row < step; row++) {
                    for (int column = 0; column < step; column++) {
                        int x = start + column;
                        int y = start + row;
                        char letter = chain[row].charAt(column);
                        if (letter != '.' && x >= 0 && y >= 0 && x < size && y < size) {
                            metal[y][mirrored ? size - 1 - x : x] = letter;
                        }
                    }
                }
            }
        }
        return outlined(metal);
    }

    /** The metal as rows of characters, with a dark outline of one pixel around it. Every place that is 0 is empty. */
    static String[] outlined(char[][] metal) {
        int size = metal.length;
        String[] rows = new String[size];
        for (int y = 0; y < size; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < size; x++) {
                row.append(metal[y][x] != 0 ? metal[y][x] : touches(metal, x, y) ? 'k' : '.');
            }
            rows[y] = row.toString();
        }
        return rows;
    }

    /** True when one of the eight pixels around this one is metal: then the outline runs here. */
    private static boolean touches(char[][] metal, int x, int y) {
        for (int row = Math.max(0, y - 1); row <= Math.min(metal.length - 1, y + 1); row++) {
            for (int column = Math.max(0, x - 1); column <= Math.min(metal.length - 1, x + 1); column++) {
                if (metal[row][column] != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void drawRowChain(Canvas row, int x, int y, ChainMotion motion) {
        double pull = PULL * Math.sin(Math.toRadians(motion.angle()));
        // Counted from the padlock to both sides, and drawn from the ends to the padlock.
        for (int link = (PADLOCK_X - CHAIN_X) / ChainArt.LINK + 1; link >= 0; link--) {
            int away = link * ChainArt.LINK;
            double follow = pull * Math.max(0.0, 1.0 - away / ChainArt.FOLLOWS);
            ChainArt.drawLink(row, link, x + PADLOCK_X - away + follow, y + CHAIN_Y);
            ChainArt.drawLink(row, link, x + PADLOCK_X + away + follow, y + CHAIN_Y);
        }
        ChainArt.drawLock(row, ChainArt.PADLOCK, x + PADLOCK_X + 0.5 + pull, y + PADLOCK_Y, motion);
    }
}
