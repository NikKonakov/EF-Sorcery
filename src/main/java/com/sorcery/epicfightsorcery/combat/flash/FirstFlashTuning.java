package com.sorcery.epicfightsorcery.combat.flash;

/**
 * The numbers of the first Black Flash, the one that opens the step, as {@link FirstFlash} needs them. The game fills it from
 * the config section {@code blackFlash.step}.
 *
 * @param carrier       which blows may be the first Black Flash
 * @param risePerTry    what one whole try adds to the chance
 * @param certainAt     the try with this number is certain, whatever the tries before it weighed
 * @param gapSeconds    seconds of real fighting between two tries that count
 * @param sameBlowShare the share of a try that counts when it is the same kind of blow as his last try
 * @param opensZone     the first Black Flash opens the Zone like every later one
 */
public record FirstFlashTuning(
        FirstFlash.Carrier carrier, float risePerTry, int certainAt, float gapSeconds, float sameBlowShare, boolean opensZone) {

    /** The first values: about six to ten minutes of real fighting for most players, twenty at the very most. */
    public static final FirstFlashTuning START =
            new FirstFlashTuning(FirstFlash.Carrier.EITHER, 0.01F, 40, 30.0F, 0.33F, true);
}
