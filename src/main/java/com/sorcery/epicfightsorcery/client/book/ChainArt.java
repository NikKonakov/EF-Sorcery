package com.sorcery.epicfightsorcery.client.book;

import java.util.function.IntUnaryOperator;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * Draws the chains and the padlock over a closed path card, from rows of characters. No Minecraft
 * classes. {@link ChainMotion} says how they move.
 * <p>
 * One chain lies over the line under the card's name, the other hangs across the card's foot and
 * carries the padlock. Both keep off the text. Nothing is painted outside the card.
 * <p>
 * {@link ClosedArt} closes the places of Epic Fight's skill screen with the same links and padlock.
 */
final class ChainArt {

    /** The middle of the upper chain, from the card's top: the line under the name. */
    static final int UPPER_Y = 27;
    /** Where the lower chain leaves the card's sides, from the card's foot, and how deep its middle hangs when tight. */
    static final int LOWER_Y = 25;
    private static final double SAG = 3.0;

    /** From the middle of one link to the middle of the next. */
    static final int LINK = 7;
    /** Links this near to the padlock go along with its swing. */
    static final double FOLLOWS = 24.0;

    /** The outline of every link and padlock. */
    static final int INK = 0xFF1B1230;

    /** A link seen from the front, and one seen from its edge. */
    private static final String[] RING = {
            ".kkkkkkk.",
            "khhhhhhmk",
            "khkkkkkdk",
            "khkkkkkdk",
            "kmmmmmddk",
            ".kkkkkkk."};
    private static final String[] EDGE = {
            "kkkkkkk",
            "khhhmmk",
            "kmmdddk",
            "kkkkkkk"};

    private static final String[] SHACKLE = {
            "....kkkkkkk....",
            "...khhhhhmdk...",
            "..khhkkkkmddk..",
            "..khmk...kmdk..",
            "..khmk...kmdk..",
            "..khmk...kmdk..",
            "..khmk...kmdk..",
            "..khmk...kmdk..",
            "..khmk...kmdk.."};
    private static final String[] BODY = {
            ".kkkkkkkkkkkkk.",
            "kyyyyyggggggook",
            "kygggggggggggok",
            "kyggggkkkggggok",
            "kygggkkkkkgggok",
            "kyggggkkkggggok",
            "kygggggkgggggok",
            "kyggggkkkgggook",
            "kggggggggoooook",
            ".kkkkkkkkkkkkk."};
    /** A drawing of a padlock. The body hides the last two rows of the shackle. */
    record Padlock(String[] shackle, String[] body) {

        int width() {
            return this.body[0].length();
        }

        int bodyY() {
            return this.shackle.length - 2;
        }

        int height() {
            return this.bodyY() + this.body.length;
        }
    }

    static final Padlock PADLOCK = new Padlock(SHACKLE, BODY);
    /** The open shackle stands this much higher. */
    private static final int OPEN = 4;

    private static final int SPARKS = 8;

    static void draw(Canvas canvas, int left, int top, int width, int height, ChainMotion motion) {
        Canvas card = inside(canvas, left, top, width, height);
        double middle = left + width / 2.0;
        int half = width / 2;
        double outside = (1.0 - motion.reach()) * (half + LINK);
        // The upper chain comes in from both sides as well, and meets in the middle.
        for (int link = half / LINK + 1; link >= 0; link--) {
            double away = link * LINK;
            double upper = top + UPPER_Y + motion.slack() * 0.25 * hang(away / half) + fallen(motion, away / half);
            double apart = outside + flung(motion, link);
            drawLink(card, link, middle - away - apart, upper);
            drawLink(card, link, middle + away + apart, upper);
        }
        // The chain goes along with a swing, but not with a padlock that has come off it.
        double pull = motion.shut() ? Math.sin(Math.toRadians(motion.angle())) * 7.0 : 0.0;
        for (int link = half / LINK + 1; link >= 0; link--) {
            double away = link * LINK;
            double follow = pull * Math.max(0.0, 1.0 - away / FOLLOWS);
            double lower = top + height - LOWER_Y + (SAG + motion.slack()) * hang(away / half) + fallen(motion, away / half);
            double apart = outside + flung(motion, link);
            drawLink(card, link, middle - away - apart + follow, lower);
            drawLink(card, link, middle + away + apart + follow, lower);
        }
        if (motion.shown()) {
            double hook = top + height - LOWER_Y + SAG + motion.slack() - 1.0;
            drawLock(card, PADLOCK, middle + pull, hook - motion.drop(), motion);
        }
        if (motion.sparks() >= 0.0) {
            drawSparks(card, middle, top + height - LOWER_Y + 12, motion.sparks());
        }
    }

    /** The same canvas, but nothing is painted outside this rectangle. */
    static Canvas inside(Canvas canvas, int left, int top, int width, int height) {
        return (x0, y0, x1, y1, color) -> {
            int fromX = Math.max(x0, left);
            int fromY = Math.max(y0, top);
            int toX = Math.min(x1, left + width);
            int toY = Math.min(y1, top + height);
            if (fromX < toX && fromY < toY) {
                canvas.fill(fromX, fromY, toX, toY, color);
            }
        };
    }

    /** How far a link of a torn chain has fallen. The links in the middle, where it snapped, go first. */
    private static double fallen(ChainMotion motion, double way) {
        return ChainMotion.FALL * motion.torn() * motion.torn() * (1.3 - 0.6 * Math.min(1.0, way));
    }

    /** How far a link of a torn chain has flown to its side. */
    private static double flung(ChainMotion motion, int link) {
        return link == 0 ? 0.0 : 30.0 * motion.torn();
    }

    /** How deep a hanging chain is at a part of the way from its middle, 1, to its end, 0. */
    private static double hang(double way) {
        return Math.max(0.0, 1.0 - way * way);
    }

    static void drawLink(Canvas canvas, int number, double x, double y) {
        String[] rows = number % 2 == 0 ? RING : EDGE;
        int left = (int) Math.round(x - rows[0].length() / 2.0);
        int top = (int) Math.round(y - rows.length / 2.0);
        drawRows(canvas, rows, left, top);
    }

    /** A drawing of characters, one for each pixel. */
    static void drawRows(Canvas canvas, String[] rows, int left, int top) {
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            drawRow(canvas, left, top + row, line.length(), column -> color(line.charAt(column)));
        }
    }

    /** One row of pixels; neighbours of one colour become one rectangle. A colour of 0 is nothing. */
    private static void drawRow(Canvas canvas, int left, int y, int length, IntUnaryOperator colorAt) {
        int start = 0;
        int color = 0;
        for (int i = 0; i <= length; i++) {
            int here = i < length ? colorAt.applyAsInt(i) : 0;
            if (here != color) {
                if (color != 0) {
                    canvas.fill(left + start, y, left + i, y + 1, color);
                }
                start = i;
                color = here;
            }
        }
    }

    /** Turns the padlock around the top of its shackle and keeps its pixels square. */
    static void drawLock(Canvas canvas, Padlock lock, double hookX, double hookY, ChainMotion motion) {
        double turn = Math.toRadians(motion.angle());
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        int open = motion.shut() ? 0 : OPEN;
        int x0 = (int) Math.floor(hookX);
        int y0 = (int) Math.round(hookY);
        for (int i = -OPEN - 2; i <= lock.height() + 2; i++) {
            int dy = i;
            drawRow(canvas, x0 - lock.width(), y0 + dy, 2 * lock.width() + 1, at -> {
                // For each pixel of the screen: which pixel of the drawing is there?
                // Asked for the middle of the pixel, so that a very small turn changes nothing.
                int dx = at - lock.width();
                double column = dx * cos - (dy + 0.5) * sin + lock.width() / 2.0;
                double row = dx * sin + (dy + 0.5) * cos;
                return lockColor(lock, (int) Math.floor(column), (int) Math.floor(row), open);
            });
        }
    }

    private static int lockColor(Padlock lock, int column, int row, int open) {
        if (column < 0 || column >= lock.width()) {
            return 0;
        }
        int inBody = row - lock.bodyY();
        if (inBody >= 0 && inBody < lock.body().length && lock.body()[inBody].charAt(column) != '.') {
            return color(lock.body()[inBody].charAt(column));
        }
        // The open shackle stands higher. Its left leg still reaches into the padlock, its right leg ends in the air.
        String[] shackle = lock.shackle();
        int inShackle = row + open;
        if (open > 0 && column < lock.width() / 2 && row < lock.bodyY() + 1) {
            inShackle = Math.min(inShackle, shackle.length - 1);
        }
        return inShackle >= 0 && inShackle < shackle.length ? color(shackle[inShackle].charAt(column)) : 0;
    }

    private static void drawSparks(Canvas canvas, double x, double y, double way) {
        int alpha = (int) (255.0 * (1.0 - way)) << 24;
        for (int i = 0; i < SPARKS; i++) {
            double angle = (i + 0.5) / SPARKS * 2.0 * Math.PI;
            double away = 9.0 + 11.0 * Math.sqrt(way);
            int sparkX = (int) Math.round(x + Math.cos(angle) * away);
            int sparkY = (int) Math.round(y + Math.sin(angle) * away * 0.7);
            canvas.fill(sparkX, sparkY, sparkX + 1, sparkY + 1, alpha | 0xFFE9A8);
        }
    }

    /** The ink outline of the paper charms, violet iron for the chain, gold for the padlock. */
    private static int color(char sign) {
        return switch (sign) {
            case 'k' -> INK;
            case 'h' -> 0xFFD9D0F0;
            case 'm' -> 0xFF9A8CC4;
            case 'd' -> 0xFF5E5088;
            case 'y' -> 0xFFFFE9A8;
            case 'g' -> 0xFFE8B84A;
            case 'o' -> 0xFFB07A22;
            default -> 0;
        };
    }

    private ChainArt() {
    }
}
