package com.sorcery.epicfightsorcery.client;

/** How long ago a key went down, counted in the ticks it is asked in ({@link KeyDownTime}). Plain Java. */
final class PressedKey {
    private int now;
    private int downSince;
    private int lastDown = -2;

    /** Once a tick. */
    void tick(boolean isDown) {
        now++;
        if (isDown) {
            if (lastDown < now - 1) {
                downSince = now;
            }
            lastDown = now;
        }
    }

    /** Of the press that is still down, or came up in this tick; 0 for one that went down and up between two ticks. */
    int ticksAgo() {
        return lastDown >= now - 1 ? now - downSince : 0;
    }
}
