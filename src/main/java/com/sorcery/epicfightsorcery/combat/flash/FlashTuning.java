package com.sorcery.epicfightsorcery.combat.flash;

/**
 * The numbers of the Black Flash gauge, as {@link FlashModel} needs them. The game fills it from the config section
 * {@code blackFlash.gauge}; a test fills it by hand.
 *
 * @param piecesToFull       how many pieces make a full gauge
 * @param pieceHit           pieces for an ordinary attack that lands
 * @param pieceSpecial       pieces for a special move that lands
 * @param pieceDefence       pieces for a parry, or for a dodge that let a real blow pass
 * @param pieceTimedHit      pieces for a timed hit
 * @param pieceShotAnswer    pieces for the answer to a shot that lands: the hardest thing to bring about
 * @param pieceChain         pieces on top when a series is taken into a special without a pause
 * @param repeatShare        the share a blow gives that was among his last {@code memory} blows
 * @param memory             how many of his last blows count as "the same again". More than a series is long, or the same series
 *                           repeated would always be fresh
 * @param lossPerHealthShare gauge lost per share of his health one blow takes: 1.8 means a blow worth a third of his hearts costs 60%
 * @param graceSeconds       seconds without a feeding action before the gauge drains
 * @param drainSeconds       seconds a full gauge needs to drain to nothing
 * @param lockSeconds        seconds a full gauge is safe from time and from damage
 * @param afterLock          what is left of the gauge when the lock ends unused
 * @param lockedAgainstDamage true when a locked gauge is safe from damage too, false when only time cannot lower it
 * @param zoneFactor         how many times faster blows fill the gauge in the Zone, where a tester lets them
 * @param zoneRestSeconds    seconds in the Zone after a Black Flash until the next one is ready
 * @param chainWindowSeconds       how long after an ordinary attack of his that landed a special still counts as taken out of the series:
 *                           the pause after a blow and the special's wind-up fit into it
 */
public record FlashTuning(
    float piecesToFull,
    float pieceHit,
    float pieceSpecial,
    float pieceDefence,
    float pieceTimedHit,
    float pieceShotAnswer,
    float pieceChain,
    float repeatShare,
    int memory,
    float lossPerHealthShare,
    float graceSeconds,
    float drainSeconds,
    float lockSeconds,
    float afterLock,
    boolean lockedAgainstDamage,
    float zoneFactor,
    float zoneRestSeconds,
    float chainWindowSeconds) {

    /** The start values of the config, in the profile Balanced and before its factor for the loss. */
    public static final FlashTuning START = new FlashTuning(14.0F, 1.0F, 2.0F, 2.0F, 3.0F, 4.0F, 1.0F, 0.33F, 6, 1.8F, 3.0F, 20.0F, 8.0F, 0.5F, true, 2.0F, 3.0F, 1.5F);
}
