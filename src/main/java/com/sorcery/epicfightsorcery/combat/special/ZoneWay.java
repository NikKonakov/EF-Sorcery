package com.sorcery.epicfightsorcery.combat.special;

/**
 * The way of a special of the Zone ({@link ZoneForm}) from the moment he sets out: as many blocks as set, in the time of the drawing. Up to that moment he goes as
 * drawn. Plain Java without a Minecraft import.
 *
 * @param setsOut     seconds in the clip
 * @param drawnBlocks from then to its last picture, as drawn
 */
public record ZoneWay(float setsOut, float drawnBlocks) {

    /**
     * How far he goes between two moments of the clip.
     *
     * @param drawn  blocks as drawn
     * @param until  the later moment, in seconds
     * @param blocks the whole way as set
     */
    float stretched(float drawn, float until, double blocks) {
        return until <= setsOut ? drawn : (float) (drawn * blocks / drawnBlocks);
    }
}
