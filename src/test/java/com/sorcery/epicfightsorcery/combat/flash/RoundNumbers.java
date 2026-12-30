package com.sorcery.epicfightsorcery.combat.flash;

/**
 * Numbers that are easy to count with by hand, for the tests of the arithmetic: twelve pieces of a gauge, five punches
 * of energy, four Black Flashes in a Zone. They are not the ones of the game, which belong to a balance profile and
 * are pinned by {@code SorceryConfigTest}, so tuning a profile leaves these tests alone.
 */
final class RoundNumbers {
    static final FlashTuning GAUGE = new FlashTuning(12.0F, 1.0F, 2.0F, 2.0F, 3.0F, 4.0F, 1.0F, 0.33F, 6, 1.8F, 3.0F, 20.0F, 8.0F, 0.5F, true, 2.0F, 2.5F, 1.5F);
    static final StrikeTuning STRIKE = new StrikeTuning(5.0F, 1.5F, 2.0F, 4.0F, 8.0F, 10.0F, 1.5F, 1.5F, 2.0F, 3.0F,
        10.0F, 0.33F, 0.33F, 0.5F);
    static final ZoneTuning ZONE = new ZoneTuning(7.0F, 10.0F, 14.0F, 0.5F, 1.0F, 4, 1.2F, 1.0F, 1.0F);

    private RoundNumbers() {
    }
}
