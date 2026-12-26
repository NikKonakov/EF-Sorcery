package com.sorcery.epicfightsorcery.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.hitstop.HitKind;
import org.junit.jupiter.api.Test;

/** The author's rule of Dec 25: which styles sound light and which heavy, and which blow sounds how strong. */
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
