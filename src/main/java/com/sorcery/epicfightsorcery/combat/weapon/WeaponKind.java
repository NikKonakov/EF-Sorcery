package com.sorcery.epicfightsorcery.combat.weapon;

/**
 * The kinds of weapon the fighting styles tell apart. Epic Fight's categories do not say the same: it has none for an axe, takes a
 * mace for an axe, and splits long blades and shafts into several. {@link HeldKind} finds the kind of what a player holds.
 */
public enum WeaponKind {
    SWORD,
    DAGGER,
    TWO_DAGGERS,
    /** Longsword, tachi and uchigatana. */
    LONG_BLADE,
    GREATSWORD,
    AXE,
    MACE,
    /** Spear and trident. */
    SPEAR
}
