package com.sorcery.epicfightsorcery.combat.flash;

/**
 * When each part of an ordinary Black Flash begins, counted from the touch. The picture asks here, and a sound for the same part asks here too,
 * so that both come together.
 * <p>
 * Everything follows from how long the two are held, which can be set ({@code BlackFlash.freezeSeconds()}); a client is told it with the blow
 * ({@code HitStopPayload.milliseconds}). The hard pictures before the touch are not here: how long they last is a choice of the player's own
 * computer ({@code client/fx/BlackFlashSparks}).
 * <p>
 * Plain Java with no Minecraft import, proven by {@code FlashPhasesTest}.
 */
public final class FlashPhases {
    private FlashPhases() {}

    /** One part of it. */
    public enum Phase {
        /** Not touched yet: the sparks and the hard pictures. */
        BEFORE,
        /** The energy goes straight through him, and a part of it comes back. */
        THROUGH,
        /** Rings stand across the blow. Only when it throws him. */
        RINGS,
        /** The two are let go, and he flies. Only when it throws him. */
        THROW,
        /** It throws nobody: the energy goes through him and down into the ground, until the two are let go. */
        GROUND,
        /** It threw nobody, and the two are let go. */
        OVER
    }

    /** The author's picture has the rings one second after the touch, of 1.4 in which the two are held. */
    private static final double RINGS_AFTER = 1.0 / 1.4;
    /** With the freeze switched off nobody is held, and the picture alone stands so long. */
    private static final double WITHOUT_A_FREEZE = 0.4;

    /** Seconds from the touch until the picture ends. @param held seconds the two are held, 0 = not at all */
    public static double lasts(double held) {
        return held > 0.0 ? held : WITHOUT_A_FREEZE;
    }

    /** Seconds from the touch until the rings open. */
    public static double ringsAt(double held) {
        return lasts(held) * RINGS_AFTER;
    }

    /** What is seen so many seconds after the touch. @param throwsHim whether this blow throws the one it met */
    public static Phase at(double seconds, double held, boolean throwsHim) {
        if (seconds < 0.0) {
            return Phase.BEFORE;
        }
        if (!throwsHim) {
            return seconds < lasts(held) ? Phase.GROUND : Phase.OVER;
        }
        return seconds < ringsAt(held) ? Phase.THROUGH : seconds < lasts(held) ? Phase.RINGS : Phase.THROW;
    }
}
