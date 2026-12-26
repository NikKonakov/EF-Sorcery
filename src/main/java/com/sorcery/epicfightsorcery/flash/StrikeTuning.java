package com.sorcery.epicfightsorcery.flash;

/**
 * The numbers of the blow itself, as {@link FlashStrike} needs them. The game fills it from the config section
 * {@code blackFlash.strike}.
 *
 * @param extraHits           the cursed energy that lands with the fist, in plain punches of the style
 * @param enderDamageFactor   how many times that energy an ender carries: its Black Flash hurts more and nothing follows it
 * @param freezeSeconds       how long the picture of the two stands at the first Black Flash
 * @param nextFreezeSeconds   the same for a further Black Flash in the same Zone
 * @param overHeaviest        a Black Flash holds the picture at least this many times as long as the heaviest special does
 * @param nearFlightBlocks    how far a starter's or an extender's Black Flash sends him: near enough to go on at once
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
 * @param starterLikeExtender a starter's Black Flash keeps the enemy near like an extender's; false: it throws like an ender's
 */
public record StrikeTuning(
    float extraHits,
    float enderDamageFactor,
    float freezeSeconds,
    float nextFreezeSeconds,
    float overHeaviest,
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
    float markBossShare,
    boolean starterLikeExtender) {

    /** The first values: plain numbers to start from. */
    public static final StrikeTuning START = new StrikeTuning(5.0F, 1.5F, 0.8F, 0.5F, 1.3F, 2.0F, 4.0F, 8.0F, 10.0F, 1.5F, 1.5F, 2.0F, 3.0F, 10.0F, 0.33F, 0.33F, 0.5F, true);
}
