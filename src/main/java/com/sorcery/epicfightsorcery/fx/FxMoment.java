package com.sorcery.epicfightsorcery.fx;

/**
 * What has just happened, for the picture of it ({@link SpecialFxPayload}). Only moments that
 * something sends stand here. A new one goes to the end, gets its method in {@link SpecialFx} and
 * raises the version in {@code network/SorceryPayloads}: a packet carries the place in this list.
 */
public enum FxMoment {
    /** A parry has moved cursed energy into the Focus. The strength is how much of a whole Focus it was. */
    FOCUS_FILLED
}
