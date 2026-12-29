package com.sorcery.epicfightsorcery.combat.weapon;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Map;
import java.util.Set;

/**
 * Which weapons a fighting style knows. With one of its own a Sorcerer fights in the series of his style
 * ({@code registry/SorceryWeaponHits}); with every other weapon he fights as Epic Fight has it. Base knows none: the plain style is
 * Epic Fight's own way with all of them.
 * <p>
 * Plain Java without a Minecraft import, so {@code OwnWeaponsTest} proves it without the game.
 */
public final class OwnWeapons {
    private OwnWeapons() {}

    private static final Map<FightingStyle, Set<WeaponKind>> OWN = Map.of(
        FightingStyle.DIVERGENT, Set.of(),
        FightingStyle.STEP_IN, Set.of(WeaponKind.SWORD, WeaponKind.DAGGER),
        FightingStyle.BRACED, Set.of(WeaponKind.GREATSWORD, WeaponKind.AXE, WeaponKind.MACE),
        FightingStyle.FOLDING, Set.of(WeaponKind.SPEAR, WeaponKind.LONG_BLADE, WeaponKind.TWO_DAGGERS));

    public static Set<WeaponKind> of(FightingStyle style) {
        return OWN.get(style);
    }

    public static boolean isOwn(FightingStyle style, WeaponKind kind) {
        return of(style).contains(kind);
    }
}
