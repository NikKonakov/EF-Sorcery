package com.sorcery.epicfightsorcery.combat.flash;

/**
 * Both sides. The last blow of a player's special was a Black Flash ({@code combat/special/BlackFlash}), and his clip waits as long as the picture stands.
 *
 * @param seconds how long it waits from the end of the attack on; 0 for every other special
 * @param heardAt the moment of the clip at which this side heard of it. Each side has its own: when the attack was over by then, the wait
 *                begins there ({@code combat/fist/PhaseClock})
 */
public record FlashImpact(float seconds, float heardAt) {
    public static final FlashImpact NONE = new FlashImpact(0.0F, 0.0F);

    /** Has the special delivered one? */
    public boolean isThere() {
        return seconds > 0.0F;
    }
}
