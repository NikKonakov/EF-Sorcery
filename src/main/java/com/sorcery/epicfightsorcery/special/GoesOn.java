package com.sorcery.epicfightsorcery.special;

/**
 * What a player may already begin after a special that has hit, while he still lands: what goes on with the fight comes a moment
 * before everything else, so that the landing is seen by whoever stops there and holds up nobody who fights on (the author,
 * Dec 26). A clip says which of the two it lets in ({@link SpecialAnimation#goesOnWith}), and the settings say from when
 * ({@link SpecialPhases#goesOnSeconds}). After a block or a miss nothing comes early.
 */
public enum GoesOn {
    /** The next leap of Mahito's chase. */
    LEAP,
    /** The next ordinary hit, a dodge and a block. No step, no jump and no other special. */
    SERIES
}
