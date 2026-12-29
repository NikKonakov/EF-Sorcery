package com.sorcery.epicfightsorcery.client.fx;

/**
 * Counts the Black Flashes that come right after one another. In a Zone they follow every few seconds, and each is drawn a little smaller than the one
 * before ({@link FlashLook#share}), so that they do not fill the picture. Plain Java, proven by {@code FlashLookTest}.
 */
final class FlashSeries {

    private int fighter;
    private double last = Double.NEGATIVE_INFINITY;
    private int before;

    /**
     * One more has landed.
     *
     * @param id  whose it is; one of somebody else begins a new count
     * @param now in seconds; a new world may begin at 0 again
     * @return how many of his came right before it
     */
    int another(int id, double now) {
        before = id == fighter && now >= last && now - last < FlashLook.SOON_AFTER ? before + 1 : 0;
        fighter = id;
        last = now;
        return before;
    }
}
