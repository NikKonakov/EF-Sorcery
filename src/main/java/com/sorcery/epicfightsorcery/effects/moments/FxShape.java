package com.sorcery.epicfightsorcery.effects.moments;

/**
 * The shape in which a move spreads, its energy or the air and the dust it tears along, for the picture of it. As in {@link FxMoment},
 * a shape is added at the end with the first move that sends it.
 */
public enum FxShape {
    /** The energy stays with the player. */
    NONE,
    /** The arm or the leg that strikes tears the air along its way. */
    LIMB,
    /** The whole body goes: lines of torn air stay behind it. */
    BODY,
    /** It goes over the floor and ploughs it. */
    FLOOR,
    /** Both palms press the air before them, as wide as a man. */
    WALL
}
