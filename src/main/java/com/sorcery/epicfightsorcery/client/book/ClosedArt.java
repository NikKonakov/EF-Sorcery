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
 */
public final class ClosedArt {

    /** The size of a slot's square and of a row, as Epic Fight has them. */
    public static final int SLOT = 18;
    public static final int ROW_WIDTH = 147;
    public static final int ROW_HEIGHT = 24;

    /** The colours of the ink outline and of a closed path card's inside. */
    public static final int INK = 0xFF1B1230;
    private static final int GROUND = 0xFF120C22;
    private static final int LIT = 0xFF000000 | UiAccent.ENERGY.light();

    /** Two small chains from corner to corner. The letters are the ones of {@link ChainArt}. */
    private static final String[] CROSS = {
            "kmkk..........kkmk",
            "mddk..........kddm",
            "kdhkk........kkhdk",
            "kkkmkkk....kkkmkkk",
            "..kkhhkk..kkhhkk..",
            "...khkmkkkkmkhk...",
            "...kkmddkkddmkk...",
            "....kkdhkkhdkk....",
            ".....kkkmmkkk.....",
            ".....kkhhhhkk.....",
            "....kkmkhhkmkk....",
            "....kddmkkmddk....",
            "...kkhdkkkkdhkk...",
            ".kkkmkkk..kkkmkkk.",
            "kkhhkk......kkhhkk",
            "kmkhk........khkmk",
            "ddmkk........kkmdd",
            "hdkk..........kkdh"};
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

    /** On a row: the chain begins behind the icon and runs under the name, the padlock hangs near its end. */
    private static final int CHAIN_X = 23;
    private static final int CHAIN_Y = 16;
    private static final int PADLOCK_X = 133;
    private static final int PADLOCK_Y = 6;
    /** How far the row's chain goes along with a swing, and how near to the padlock a link has to be for it. */
    private static final double PULL = 3.0;
    private static final double FOLLOWS = 24.0;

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
            ChainArt.drawRows(slot, CROSS, x, y);
            ChainArt.drawLock(slot, SMALL_PADLOCK, x + SLOT / 2, y + SMALL_PADLOCK_Y, motion);
        } else {
            drawRowChain(ChainArt.inside(canvas, x + CHAIN_X, y, this.width - CHAIN_X, this.height), x, y, motion);
        }
    }

    private static void drawRowChain(Canvas row, int x, int y, ChainMotion motion) {
        double pull = PULL * Math.sin(Math.toRadians(motion.angle()));
        // Counted from the padlock to both sides, and drawn from the ends to the padlock.
        for (int link = (PADLOCK_X - CHAIN_X) / ChainArt.LINK + 1; link >= 0; link--) {
            int away = link * ChainArt.LINK;
            double follow = pull * Math.max(0.0, 1.0 - away / FOLLOWS);
            ChainArt.drawLink(row, link, x + PADLOCK_X - away + follow, y + CHAIN_Y);
            ChainArt.drawLink(row, link, x + PADLOCK_X + away + follow, y + CHAIN_Y);
        }
        ChainArt.drawLock(row, ChainArt.PADLOCK, x + PADLOCK_X + 0.5 + pull, y + PADLOCK_Y, motion);
    }
}
