package com.sorcery.epicfightsorcery.client.ui;

/**
 * Where everything on the arranging screen's list stands, as plain arithmetic, so
 * {@code ArrangeLayoutTest} checks at every interface scale that no button lies on another one.
 * <p>
 * The list is one window with a title, a row for each element and two buttons at the bottom. In
 * a row the name and the description stand on the left; the buttons stand on the right, in
 * columns, so the same button is at the same place in every row. On a small screen fewer rows
 * are shown and the mouse wheel moves through them.
 *
 * @param x       the left edge of the window
 * @param y       the top edge
 * @param width   the width
 * @param rows    how many rows are shown at once
 * @param folded  true while only the title is shown
 */
public record ArrangeLayout(int x, int y, int width, int rows, boolean folded) {

    /** Tunes the widest the window gets. */
    static final int MAX_WIDTH = 320;
    /** Tunes the height of the title's part, of a row and of the bottom part. */
    static final int HEADER = 30;
    static final int ROW = 26;
    static final int FOOTER = 28;
    /** Tunes the free space between the window's edge and what is in it. */
    static final int PAD = 6;
    /** Tunes the free space between two buttons of a kind, and between two groups of buttons. */
    static final int GAP = 2;
    static final int GROUP_GAP = 8;
    /** Tunes the room for "150%" between the two buttons for the size. */
    static final int PERCENT = 30;
    /** Tunes the bar at the right edge that shows how far down the list is. */
    static final int SCROLL = 3;
    /**
     * Tunes the strip the open window leaves free at the top and the bottom of the screen: the
     * bars have their usual place there. The combat icon stands lower, behind the window, until
     * the player drags the window away.
     */
    static final int FREE_STRIP = 24;
    /**
     * Tunes how far above the bottom of the screen the open window tries to end while nobody
     * dragged it: the energy display stands there, with the arrows for its looks over it. On a
     * screen that is not high enough the window stands at the top.
     */
    static final int FREE_BOTTOM = 70;

    /**
     * Lays the list out.
     *
     * @param wantedX    where the player dragged the window's left edge, or null for the middle of the screen
     * @param wantedY    the same for the top edge
     * @param elements   how many elements there are to show
     */
    static ArrangeLayout of(int screenWidth, int screenHeight, Integer wantedX, Integer wantedY, int elements,
                            boolean folded) {
        int width = Math.min(MAX_WIDTH, screenWidth - 2 * PAD);
        int room = (screenHeight - 2 * FREE_STRIP - HEADER - FOOTER) / ROW;
        int rows = Math.max(1, Math.min(elements, room));
        int openHeight = HEADER + rows * ROW + FOOTER;
        int x = wantedX == null ? (screenWidth - width) / 2 : wantedX;
        int y = wantedY == null ? Math.min((screenHeight - openHeight) / 2, screenHeight - FREE_BOTTOM - openHeight) : wantedY;
        int height = folded ? HEADER : openHeight;
        // Wholly on the screen: the same rule as for an element.
        return new ArrangeLayout(HudSpots.onScreen(x, screenWidth, width), HudSpots.onScreen(y, screenHeight, height),
            width, rows, folded);
    }

    int height() {
        return folded ? HEADER : HEADER + rows * ROW + FOOTER;
    }

    boolean contains(double pointX, double pointY) {
        return HudSpots.contains(x, y, width, height(), pointX, pointY);
    }

    /** True when the window lies on any part of this rectangle. */
    boolean covers(HudBox box) {
        return new HudBox(x, y, width, height()).overlaps(box);
    }

    /** Where the folded window's top edge goes so that it does not lie on this rectangle: below it, or above it near the bottom. */
    static int titleBeside(HudBox box, int screenHeight) {
        int below = box.y() + box.height() + PAD;
        return below + HEADER <= screenHeight ? below : Math.max(0, box.y() - PAD - HEADER);
    }

    /** True on the title's part, which is the handle of the window. */
    boolean onHeader(double pointX, double pointY) {
        return HudSpots.contains(x, y, width, HEADER, pointX, pointY);
    }

    /** Which of the shown rows the point is in, from 0, or -1. */
    int rowAt(double pointX, double pointY) {
        if (folded || !HudSpots.contains(x, rowY(0), width, rows * ROW, pointX, pointY)) {
            return -1;
        }
        return (int) ((pointY - rowY(0)) / ROW);
    }

    /** The top edge of a shown row, counted from 0. */
    int rowY(int row) {
        return y + HEADER + row * ROW;
    }

    /** The top edge of the buttons in a row. */
    int rowButtonY(int row) {
        return rowY(row) + (ROW - UiButton.SIZE) / 2;
    }

    // The columns, from the right edge to the left.

    private int buttonsEnd() {
        return x + width - PAD - SCROLL - GAP;
    }

    int resetX() {
        return buttonsEnd() - UiButton.SIZE;
    }

    int eyeX() {
        return resetX() - GAP - UiButton.SIZE;
    }

    int largerX() {
        return eyeX() - GROUP_GAP - UiButton.SIZE;
    }

    /** The left edge of the room for the size in percent. */
    int percentX() {
        return largerX() - PERCENT;
    }

    int smallerX() {
        return percentX() - UiButton.SIZE;
    }

    /** The button for the short view, which few elements have: it stands before the others and takes from the text. */
    int viewX() {
        return smallerX() - GROUP_GAP - UiButton.SIZE;
    }

    /** The button that leaves only a window's title bar: before the one for the short view, also on a window without one. */
    int minimizeX() {
        return viewX() - GAP - UiButton.SIZE;
    }

    int textX() {
        return x + PAD + 2;
    }

    /** The room for the name and the description in a row with or without the buttons of a window and for the short view. */
    int textWidth(boolean window, boolean shortView) {
        return (window ? minimizeX() : shortView ? viewX() : smallerX()) - PAD - textX();
    }

    int foldX() {
        return resetX();
    }

    int foldY() {
        return y + (HEADER - UiButton.SIZE) / 2;
    }

    int footerY() {
        return y + height() - FOOTER + (FOOTER - UiButton.SIZE) / 2;
    }

    /** The first row to show so that the list neither starts before its first element nor ends after its last. */
    static int firstRow(int wanted, int elements, int rows) {
        return Math.max(0, Math.min(wanted, elements - rows));
    }
}
