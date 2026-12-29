package com.sorcery.epicfightsorcery.client.hud;

/**
 * Where the crosshair lies, for every sign that is drawn round it ({@link ZoneArrows}, {@link FocusCueSign}): they ask here, so
 * that they never disagree. The crosshair never moves: in first person and in Epic Fight's camera over the shoulder it is the
 * middle of the screen, and what moves is his figure.
 * <p>
 * In the third person from straight behind no crosshair is drawn, and this place is the back of his own head. The signs are drawn
 * there all the same: on his head they are still seen, and a player who fights in that camera would otherwise get none.
 */
final class CrosshairPlace {
    private CrosshairPlace() {}

    /** The game's crosshair is 15 wide, and its middle is the eighth pixel. */
    private static final int CROSSHAIR = 15;

    /** The pixel in the middle of the crosshair, along a side of the interface that is so many pixels long. */
    static int middle(int guiSize) {
        return (guiSize - CROSSHAIR) / 2 + CROSSHAIR / 2;
    }
}
