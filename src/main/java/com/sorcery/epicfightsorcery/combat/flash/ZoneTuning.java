package com.sorcery.epicfightsorcery.combat.flash;

/**
 * The numbers of the Zone, as {@link ZoneModel} needs them. The game fills it from the config section
 * {@code blackFlash.zone}.
 *
 * @param shortSeconds       the Zone a move out of his series opens
 * @param middleSeconds      the Zone a move out of his defence opens
 * @param longSeconds        the Zone his signature blow opens
 * @param nextShare          what a further Black Flash adds when its move has landed one in this Zone before, as a share of the Zone that move
 *                           would have opened
 * @param newShare           the same when its move is new in this Zone
 * @param maxFlashes         how many Black Flashes one Zone can hold, the one that opened it counted
 * @param damageFactor       what every blow of his is multiplied by in the Zone
 * @param secondsLostPerBlow what a blow that hurts him takes off the Zone
 * @param sleepShare         how long the gauge sleeps afterwards, as a share of the time the Zone lasted
 */
public record ZoneTuning(
    float shortSeconds,
    float middleSeconds,
    float longSeconds,
    float nextShare,
    float newShare,
    int maxFlashes,
    float damageFactor,
    float secondsLostPerBlow,
    float sleepShare) {

    /** The first values: plain numbers to start from. */
    public static final ZoneTuning START = new ZoneTuning(7.0F, 10.0F, 14.0F, 0.5F, 1.0F, 4, 1.2F, 1.0F, 1.0F);

    /** The same numbers with no reward for a new move: every further Black Flash adds what a repeated one does. */
    public ZoneTuning allAlike() {
        return new ZoneTuning(shortSeconds, middleSeconds, longSeconds, nextShare, nextShare, maxFlashes, damageFactor, secondsLostPerBlow, sleepShare);
    }
}
