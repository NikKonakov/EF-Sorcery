package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlowRules.Throw;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import org.junit.jupiter.api.Test;

class KillingBlowRulesTest {
    private static final double GRAVITY = 0.08;

    @Test
    void aDeadOneFliesHalfAsFarAgain() {
        assertEquals(4.5F, KillingBlowRules.blocks(3.0, 1.5F, Throw.AHEAD), 0.001F);
        assertEquals(3.0F, KillingBlowRules.blocks(3.0, 1.0F, Throw.AHEAD), 0.001F);
    }

    @Test
    void aBlowThatPushesNobodyHasALittleFlightOfItsOwn() {
        for (Throw way : Throw.values()) {
            float blocks = KillingBlowRules.blocks(0.0, 1.5F, way);
            assertTrue(blocks >= 1.0F && blocks <= 2.0F, way + " " + blocks);
            assertTrue(way.liftBlocks() > 0.0F, way + " lifts him");
        }
    }

    @Test
    void nobodyFliesOutOfThePicture() {
        assertEquals(KillingBlowRules.MOST, KillingBlowRules.blocks(6.0, 1.5F, Throw.AHEAD));
        assertEquals(0.0F, KillingBlowRules.blocks(6.0, 0.0F, Throw.AHEAD), "switched off");
    }

    /** On the floor it is the slide that a push is worked out with, and whoever is lifted goes further with the same push. */
    @Test
    void theAirCarriesFurtherThanTheFloor() {
        assertEquals(3.0, KillingBlowRules.flies(3.0, 0.0, GRAVITY), 0.01);
        // Final Blow: "with the lift he goes further, about four blocks".
        assertEquals(4.3, KillingBlowRules.flies(2.4, FightingStyleRules.liftSpeed(0.3F, GRAVITY), GRAVITY), 0.6);
    }

    @Test
    void thePushIsWhatTheFlightNeeds() {
        double up = FightingStyleRules.liftSpeed(0.4F, GRAVITY);
        float push = KillingBlowRules.pushFor(6.0F, up, GRAVITY, 0.0);
        assertEquals(6.0, KillingBlowRules.flies(push, up, GRAVITY), 0.001);
        assertTrue(KillingBlowRules.pushFor(6.0F, up, GRAVITY, 3.0) < push, "from high up he needs less");
    }

    /** Every blow that can kill has a way, and the ones from below and above are not thrown straight ahead. */
    @Test
    void everyBlowHasItsWay() {
        for (SpecialHit hit : SpecialHit.values()) {
            assertTrue(hit.whenItKills() != null, hit.key());
            if (hit.isSplash()) {
                assertEquals(Throw.FROM_ABOVE, hit.whenItKills(), hit.key());
            }
        }
        assertEquals(Throw.FROM_BELOW, SpecialHit.KNEE_UP.whenItKills());
        assertEquals(Throw.INTO_THE_BODY, SpecialHit.LIVER_BLOW.whenItKills());
        assertEquals(Throw.FROM_ABOVE, SpecialHit.HAMMER.whenItKills());
    }
}
