package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * Draws the chain on a small closed button: it lies along the button's foot, so that the word stays
 * readable, and carries the padlock of the path cards, which hangs below. The links and the padlock
 * are {@link ChainArt}'s, their motion is {@link ChainMotion}. No Minecraft classes.
 */
final class ButtonChain {

    /** How far the chain stands over the button's sides, and how far below it anything is drawn. */
    static final int SIDE = 3;
    static final int BELOW = 26;
    private static final double SAG = 1.0;
    /** How far the chain goes along with a swing of the padlock. */
    private static final double PULL = 3.0;
    /** How far the links of a torn chain fly apart in a second. */
    private static final double FLIES = 30.0;

    static void draw(Canvas canvas, int x, int y, int width, int height, ChainMotion motion) {
        Canvas place = ChainArt.inside(canvas, x - SIDE, y, width + 2 * SIDE, height + BELOW);
        double half = width / 2.0;
        double middle = x + half;
        double foot = y + height;
        double pull = motion.shut() ? PULL * Math.sin(Math.toRadians(motion.angle())) : 0.0;
        double outside = (1.0 - motion.reach()) * (half + ChainArt.LINK);
        double fallen = ChainMotion.FALL * motion.torn() * motion.torn();
        // From the ends to the padlock, so that the link it hangs on lies on top.
        for (int link = (int) half / ChainArt.LINK + 1; link >= 0; link--) {
            double away = link * ChainArt.LINK;
            double follow = pull * Math.max(0.0, 1.0 - away / ChainArt.FOLLOWS);
            double apart = away + outside + (link == 0 ? 0.0 : FLIES * motion.torn());
            double linkY = foot + fallen + Math.max(0.0, 1.0 - away / half) * (SAG + motion.slack() * 0.5);
            ChainArt.drawLink(place, link, middle - apart + follow, linkY);
            ChainArt.drawLink(place, link, middle + apart + follow, linkY);
        }
        if (motion.shown()) {
            ChainArt.drawLock(place, ChainArt.PADLOCK, middle + pull, foot + SAG - motion.drop(), motion);
        }
    }

    private ButtonChain() {
    }
}
