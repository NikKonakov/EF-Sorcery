package com.sorcery.epicfightsorcery.special;

/**
 * The arithmetic of the strengthened specials ({@link StrengthenedForm}): until when a press still counts, and how the price is split. Plain Java
 * without a Minecraft import, so {@code StrengthenedRulesTest} proves it without the game.
 */
public final class StrengthenedRules {
    private StrengthenedRules() {}

    /** Not since anything: no blow has landed yet. */
    public static final long NEVER = -1L;
    private static final int TICKS_PER_SECOND = 20;

    /** Does a press in this tick still count for a blow that landed then? @param landedAt game time of the blow, or {@link #NEVER} */
    public static boolean isInTime(long now, long landedAt, double lateSeconds) {
        return landedAt != NEVER && now >= landedAt && now - landedAt <= Math.round(lateSeconds * TICKS_PER_SECOND);
    }

    /** Ticks from now until what follows a blow by so much, also after a press that came late. Never in this very tick. */
    public static int ticksLeft(int delay, long now, long landedAt) {
        return (int) Math.max(1L, delay - Math.max(0L, now - landedAt));
    }

    /**
     * The part of the price that a blow of Return Blow takes and its echo carries: each of the first two the same, the last one the rest.
     *
     * @param blow 0, 1 or 2
     * @param jab  the part of one of the first two, 0 to 0.5
     */
    public static float echoPart(int blow, float jab) {
        float each = Math.min(0.5F, Math.max(0.0F, jab));
        return blow < 2 ? each : 1.0F - 2.0F * each;
    }
}
