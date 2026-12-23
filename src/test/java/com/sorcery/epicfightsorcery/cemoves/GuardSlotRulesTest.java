package com.sorcery.epicfightsorcery.cemoves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.cemoves.GuardSlotRules.Step;
import org.junit.jupiter.api.Test;

/** Who has which skill in the guard slot, and which changes are refused. */
class GuardSlotRulesTest {

    @Test
    void aSorcererAlwaysEndsUpWithCeGuard() {
        assertEquals(Step.GIVE, GuardSlotRules.next(true, true, false), "an empty slot");
        assertEquals(Step.REMEMBER_AND_GIVE, GuardSlotRules.next(true, false, false), "Guard or Parrying, also in an old save");
        assertEquals(Step.NOTHING, GuardSlotRules.next(true, false, true));
    }

    @Test
    void aHumanNeverKeepsCeGuardAndIsLeftAloneOtherwise() {
        assertEquals(Step.GIVE_BACK, GuardSlotRules.next(false, false, true));
        assertEquals(Step.NOTHING, GuardSlotRules.next(false, true, false), "a Human without a guard skill learns one himself");
        assertEquals(Step.NOTHING, GuardSlotRules.next(false, false, false), "a Human's own choice");
    }

    @Test
    void onlyTakingCeGuardOutOfTheGuardSlotIsRefused() {
        assertTrue(GuardSlotRules.refuses(true, false, true, false, false));
        assertFalse(GuardSlotRules.refuses(false, false, true, false, false), "another slot");
        assertFalse(GuardSlotRules.refuses(true, true, false, true, false), "an empty slot, as while a save loads");
        assertFalse(GuardSlotRules.refuses(true, false, true, true, false), "Epic Fight reloads the same skill");
        assertFalse(GuardSlotRules.refuses(true, false, true, false, true), "the mod itself");
        assertFalse(GuardSlotRules.refuses(true, false, false, false, false), "a Human swaps one guard skill for another");
        assertTrue(GuardSlotRules.refuses(true, false, false, true, false), "a command puts CE Guard over a Human's own guard skill");
    }
}
