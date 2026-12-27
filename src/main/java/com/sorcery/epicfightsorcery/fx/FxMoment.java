package com.sorcery.epicfightsorcery.fx;

/**
 * What has just happened, for the picture of it ({@link SpecialFxPayload}). A new one goes to the end,
 * gets its method in {@link SpecialFx} and raises the version in {@code network/SorceryPayloads}: a
 * packet carries the place in this list.
 */
public enum FxMoment {
    /** A parry has moved cursed energy into the Focus. The strength is how much of a whole Focus it was. */
    FOCUS_FILLED,
    /**
     * A foot has pushed off so hard that the floor cracks under it. The place lies in the block under the foot, and the
     * reach is how many blocks crack. The one moment here without cursed energy.
     */
    FLOOR_CRACKED,
    /** The stance is complete, also one that charged nothing: the energy round his body runs into his fists. */
    ENERGY_GATHERED,
    /** Cursed energy bursts out of both fists, on the plain style's way into the stance. */
    ENERGY_BREAKS_OUT,
    /** A player has reached a new step of his style. */
    NEW_STEP,
    /** The hold of a Black Flash is over and the first target flies far. */
    FLASH_THROWS,
    /** The hold is over and the ground breaks under the first target, who stays where he is. The reach is how far. */
    FLASH_BREAKS_GROUND,
    /** The first target carries the mark of a Black Flash from now on, for the length of the moment; 0 = he carries none. */
    FLASH_MARKS,
    /** A dash or a dodge was a perfect one. The first target is whose blow went past. */
    DODGED_IN_TIME,
    /** The energy of a blow leaves the back of whom it met. The place is his middle; direction, reach and both widths are those of the rule. */
    BURSTS_THROUGH,
    /** No light blow breaks the player off, for the length of the moment; sent again as long as that goes on, and with 0 when it is over. */
    STEADY
}
