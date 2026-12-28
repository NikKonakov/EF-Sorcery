package com.sorcery.epicfightsorcery.effects.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import org.junit.jupiter.api.Test;

/** The author's rule: which styles sound light and which heavy, and which blow sounds how strong. */
class BlowSoundsTest {

    @Test
    void theFastStylesSoundLightAndTheOthersHeavy() {
        assertTrue(BlowSounds.isQuick(FightingStyle.STEP_IN));
        assertTrue(BlowSounds.isQuick(FightingStyle.FOLDING));
        assertFalse(BlowSounds.isQuick(FightingStyle.DIVERGENT));
        assertFalse(BlowSounds.isQuick(FightingStyle.BRACED));
    }

    @Test
    void theLastHitOfASeriesSoundsHeavierThanTheOnesBeforeIt() {
        assertEquals(BlowSounds.Strength.LIGHT, BlowSounds.strengthOf(HitKind.COMBO));
        assertEquals(BlowSounds.Strength.HEAVY, BlowSounds.strengthOf(HitKind.LAST));
        assertEquals(BlowSounds.Strength.HEAVY, BlowSounds.strengthOf(HitKind.SPRINT));
        assertEquals(BlowSounds.Strength.HEAVY, BlowSounds.strengthOf(HitKind.AIR));
        assertEquals(BlowSounds.Strength.SPECIAL, BlowSounds.strengthOf(HitKind.SPECIAL));
        assertEquals(BlowSounds.Strength.SPECIAL, BlowSounds.strengthOf(HitKind.HEAVY));
    }
}
