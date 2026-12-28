package com.sorcery.epicfightsorcery.combat.special;

/**
 * How long somebody stands and charges before a special of the Zone ({@link ZoneForm}). The setting says how long it takes from the press until he sets out, and only
 * the part of the clip in which he hardly moves is played slower or faster for it: the stamp before it and the push after it stay as quick as they are drawn. Plain
 * Java without a Minecraft import.
 *
 * @param from    seconds in the clip: he stands
 * @param until   he has stood
 * @param setsOut he is off
 */
public record StancePace(float from, float until, float setsOut) {

    /** However short the setting, the stance is seen for a moment. */
    static final float SHORTEST = 0.10F;

    /**
     * Seconds of the stance.
     *
     * @param windUp seconds from the press until he sets out, as set
     * @param drawn  the same as drawn
     */
    float stands(float windUp, float drawn) {
        return Math.max(SHORTEST, windUp - (drawn - (until - from)));
    }

    /**
     * How fast the clip has to run before he sets out.
     *
     * @param at     the moment of the clip
     * @param tick   real seconds from then on
     * @param stands seconds of the stance ({@link #stands})
     * @return seconds of the clip for each real one; a tick at the border of the stance lies in both speeds
     */
    float speed(float at, float tick, float stands) {
        float slow = (until - from) / stands;
        float time = at;
        float left = tick;
        if (time < from) {
            float before = Math.min(left, from - time);
            time += before;
            left -= before;
        }
        if (left > 0.0F && time < until) {
            float meanwhile = Math.min(left, (until - time) / slow);
            time += meanwhile * slow;
            left -= meanwhile;
        }
        return (time + left - at) / tick;
    }
}
