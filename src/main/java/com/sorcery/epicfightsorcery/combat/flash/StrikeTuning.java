package com.sorcery.epicfightsorcery.combat.flash;

/**
 * The numbers of the blow itself, as {@link FlashStrike} needs them. The game fills it from the config section
 * {@code blackFlash.strike}.
 *
 * @param extraHits           the cursed energy that lands with the fist, in plain punches of the style
 * @param enderDamageFactor   how many times that energy an ender carries: its Black Flash hurts more and nothing follows it
 * @param nearFlightBlocks    how far an extender's Black Flash sends him: near enough to go on at once
 * @param extraFlightBlocks   how much farther an ender's enemy flies than this blow throws him anyway
 * @param maxFlightBlocks     the farthest he flies
 * @param longRushFlightBlocks how far he flies from the Trickster's long rush: the farthest of all
 * @param heavySlideBlocks    how far a body slides that does not fly: a golem, a boss
 * @param longRushFactor      how many times longer the recovery is after the Trickster's long rush
 * @param recoverySeconds     how long he lies after landing
 * @param wallRecoverySeconds the same when a wall stopped him
 * @param markSeconds         how long the debuffs hang on him after he is up
 * @param markSlower          the share of his speed the mark takes
 * @param markWeaker          the share of his blows' damage the mark takes
 * @param markBossShare       the share of the mark's time a boss carries
 */
public record StrikeTuning(
    float extraHits,
    float enderDamageFactor,
    float nearFlightBlocks,
    float extraFlightBlocks,
    float maxFlightBlocks,
    float longRushFlightBlocks,
    float heavySlideBlocks,
    float longRushFactor,
    float recoverySeconds,
    float wallRecoverySeconds,
    float markSeconds,
    float markSlower,
    float markWeaker,
    float markBossShare) {

    /** The start values of the config, in the profile Balanced. */
    public static final StrikeTuning START = new StrikeTuning(4.0F, 1.5F, 2.0F, 4.0F, 8.0F, 10.0F, 1.5F, 1.5F, 2.0F, 3.0F, 10.0F, 0.33F, 0.33F, 0.5F);
}
