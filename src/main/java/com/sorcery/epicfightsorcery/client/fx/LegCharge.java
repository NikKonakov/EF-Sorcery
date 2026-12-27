package com.sorcery.epicfightsorcery.client.fx;

import net.minecraft.util.Mth;

/**
 * How far the energy of a cursed jump has climbed up his legs: from the heels at the start of the charge to the hips at a full one (the author: "at first only
 * the heels sparkle a little, and with a full one the whole legs burn"). It only counts; {@link ChargedLegs} draws it.
 */
final class LegCharge {

    /** Below this share of a full charge nothing burns yet: only the heels sparkle. */
    static final double ONLY_THE_HEELS = 0.12;
    /** So much of the way from the sole to the hip is below the knee. */
    static final double KNEE = 0.53;
    /** Seconds for which the legs flash white as the charge gets full. */
    static final double FLASH_LASTS = 0.10;
    /** The legs burn on so long into the jump, and then go out from the hips downwards in so many seconds. */
    static final double STAYS = 0.45;
    static final double GOES = 0.30;
    private static final double NOT_YET = -1.0;

    private double level;
    private boolean isCharging;
    private double fullFrom = NOT_YET;
    private double overFrom = NOT_YET;

    /**
     * Asked in every picture.
     *
     * @param charges he charges now
     * @param charge  how far, 0 to 1, as the bar at the crosshair shows it
     * @param jumps   his legs carry him up
     * @param passed  seconds since the last picture
     */
    void goesOn(boolean charges, double charge, boolean jumps, double seconds, double passed) {
        if (charges) {
            // Within one charge it never sinks: what a client is told of it may lag behind the clip for a moment, and a second flash would be a lie.
            level = isCharging ? Math.max(level, charge) : charge;
            isCharging = true;
            fullFrom = level < 1.0 ? NOT_YET : fullFrom < 0.0 ? seconds : fullFrom;
            overFrom = NOT_YET;
            return;
        }
        isCharging = false;
        overFrom = overFrom < 0.0 ? seconds : overFrom;
        if (!jumps || seconds - overFrom >= STAYS) {
            level = Math.max(0.0, level - passed / GOES);
        }
    }

    double level() {
        return level;
    }

    /** Is this the moment in which the charge got full? */
    boolean flashes(double seconds) {
        return fullFrom >= 0.0 && seconds - fullFrom < FLASH_LASTS;
    }

    /** How much of the way from the sole to the hip burns, 0 to 1. */
    double climbed() {
        return Mth.clamp((level - ONLY_THE_HEELS) / (1.0 - ONLY_THE_HEELS), 0.0, 1.0);
    }

    /** How much of the part below the knee burns, from the sole. */
    double lower() {
        return Math.min(1.0, climbed() / KNEE);
    }

    /** How much of the thigh burns, from the knee. */
    double upper() {
        return Math.max(0.0, (climbed() - KNEE) / (1.0 - KNEE));
    }

    /** How large a tongue burns that stands at this share of the way up; the energy has to have passed it. */
    double burnsAt(double share) {
        return Mth.clamp((climbed() - share) / 0.15, 0.0, 1.0);
    }
}
