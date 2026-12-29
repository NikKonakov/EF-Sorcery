package com.sorcery.epicfightsorcery.client.fx;

/**
 * One effect in the world that the mod draws itself, from its first moment to its last. It is worked out new for every
 * picture out of the seconds since its beginning, so it runs as smoothly as the game and has nothing to move in a tick.
 */
@FunctionalInterface
interface DrawnEffect {

    /**
     * Draws the effect as it looks now.
     *
     * @param seconds     since it began
     * @param partialTick how far the picture is between the last tick and the next, 0 to 1
     * @return false when it is over; it is not asked again then
     */
    boolean draw(Brush brush, float seconds, float partialTick);
}
