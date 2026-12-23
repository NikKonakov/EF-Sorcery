package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the strip of {@link WindowsScreen} and its buttons are, as plain arithmetic, so
 * {@code WindowStripTest} checks that no button lies on another and that no title bar is
 * covered. The strip is what the taskbar is in Windows: one button for every window, also for
 * the hidden ones, with a line of help above them.
 *
 * @param box     the strip
 * @param buttons each window's button, in the order the widths were given
 */
record WindowStrip(HudBox box, List<HudBox> buttons) {

    static final int PAD = 6;
    static final int GAP = 4;
    /** Tunes the room for the line of help. */
    static final int HELP = 12;
    /** Tunes the room left free under the strip: the hotbar, the hearts and the armor are there. */
    static final int ABOVE_HOTBAR = 52;
    /** How far from the edge of the screen it stands at a side or at the top. */
    private static final int EDGE = 4;

    /**
     * Lays the strip out in the middle above the hotbar. Where it would lie on a title bar, it
     * goes to a side or to the top of the screen, so a window dropped there can still be reached.
     *
     * @param helpWidth the width of the line of help
     * @param widths    the width of each button; they go on in a second row when the screen is too narrow
     * @param bars      the title bars on the screen
     */
    static WindowStrip of(UiSize screen, int helpWidth, List<Integer> widths, List<HudBox> bars) {
        int room = screen.width() - 2 * PAD;
        List<int[]> corners = new ArrayList<>();
        int left = 0;
        int top = 0;
        int widest = Math.min(helpWidth, room);
        for (int width : widths) {
            if (left > 0 && left + width > room) {
                left = 0;
                top += UiButton.SIZE + GAP;
            }
            corners.add(new int[] {left, top});
            widest = Math.max(widest, left + width);
            left += width + GAP;
        }
        int width = widest + 2 * PAD;
        int height = 2 * PAD + HELP + top + UiButton.SIZE;
        HudBox box = null;
        for (int wantedY : new int[] {screen.height() - ABOVE_HOTBAR - height, EDGE}) {
            for (int wantedX : new int[] {(screen.width() - width) / 2, EDGE, screen.width() - EDGE - width}) {
                HudBox place = new HudBox(HudSpots.onScreen(wantedX, screen.width(), width),
                    HudSpots.onScreen(wantedY, screen.height(), height), width, height);
                // The usual place, unless another one is free of title bars and it is not.
                if (box == null || coversAny(box, bars) && !coversAny(place, bars)) {
                    box = place;
                }
            }
        }
        List<HudBox> buttons = new ArrayList<>();
        for (int i = 0; i < corners.size(); i++) {
            buttons.add(new HudBox(box.x() + PAD + corners.get(i)[0], box.y() + PAD + HELP + corners.get(i)[1],
                widths.get(i), UiButton.SIZE));
        }
        return new WindowStrip(box, List.copyOf(buttons));
    }

    private static boolean coversAny(HudBox box, List<HudBox> bars) {
        return bars.stream().anyMatch(box::overlaps);
    }
}
