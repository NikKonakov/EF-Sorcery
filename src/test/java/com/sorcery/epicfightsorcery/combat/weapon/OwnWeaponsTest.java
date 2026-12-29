package com.sorcery.epicfightsorcery.combat.weapon;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class OwnWeaponsTest {

    @Test
    void baseKnowsNoWeaponOfItsOwn() {
        assertTrue(OwnWeapons.of(FightingStyle.DIVERGENT).isEmpty());
    }

    @Test
    void theTricksterNeedsBothDaggersAndTheBrawlerOne() {
        assertTrue(OwnWeapons.isOwn(FightingStyle.FOLDING, WeaponKind.TWO_DAGGERS));
        assertFalse(OwnWeapons.isOwn(FightingStyle.FOLDING, WeaponKind.DAGGER));
        assertTrue(OwnWeapons.isOwn(FightingStyle.STEP_IN, WeaponKind.DAGGER));
        assertFalse(OwnWeapons.isOwn(FightingStyle.STEP_IN, WeaponKind.TWO_DAGGERS));
    }

    @Test
    void noWeaponBelongsToTwoStyles() {
        for (WeaponKind kind : WeaponKind.values()) {
            long owners = Arrays.stream(FightingStyle.values()).filter(style -> OwnWeapons.isOwn(style, kind)).count();
            assertTrue(owners == 1, kind + " belongs to " + owners + " styles");
        }
    }
}
