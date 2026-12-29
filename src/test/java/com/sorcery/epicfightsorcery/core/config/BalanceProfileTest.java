package com.sorcery.epicfightsorcery.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The balance profiles and the relations between their default numbers
 * (docs/archive/divergent-fist-v0.1.md, section 5 and decisions 1.5, 1.6, 1.9, 1.16).
 * No game is needed: the class under test is plain Java.
 */
class BalanceProfileTest {

    @Test
    void thereAreTwoProfilesAndBalancedIsTheFirst() {
        // Hardcore is planned and must not be selectable before it is built (decision 1.16).
        assertEquals(2, BalanceProfile.values().length);
        assertEquals(BalanceProfile.BALANCED, BalanceProfile.values()[0]);
        assertEquals(BalanceProfile.CANON, BalanceProfile.values()[1]);
        assertEquals(Optional.empty(), BalanceProfile.byId("hardcore"));
    }

    @Test
    void theDefaultNumbersAreTheOnesOfThePlan() {
        BalanceProfile.Numbers balanced = BalanceProfile.BALANCED.defaults();
        assertEquals(6.0F, balanced.energyLag());
        // The author asked for a little more than 8 after his first test.
        assertEquals(9.0F, balanced.energyEcho());
        assertEquals(10.0F, balanced.energyRhythm());
        assertEquals(12.0F, balanced.energyMastery());
        assertEquals(0.5F, balanced.ceGainOnHitDealt());
        assertEquals(0.25F, balanced.ceGainOnHitTaken());

        BalanceProfile.Numbers canon = BalanceProfile.CANON.defaults();
        assertEquals(10.0F, canon.energyLag());
        assertEquals(14.0F, canon.energyEcho());
        assertEquals(18.0F, canon.energyRhythm());
        assertEquals(22.0F, canon.energyMastery());
        assertEquals(1.0F, canon.ceGainOnHitDealt());
        assertEquals(0.5F, canon.ceGainOnHitTaken());
    }

    @Test
    void aStepCountedFromOneGivesItsEnergy() {
        BalanceProfile.Numbers balanced = BalanceProfile.BALANCED.defaults();
        assertEquals(6.0F, balanced.energyOfStep(1));
        assertEquals(9.0F, balanced.energyOfStep(2));
        assertEquals(10.0F, balanced.energyOfStep(3));
        assertEquals(12.0F, balanced.energyOfStep(4));
        // Out of range gives the nearest step instead of 0 or a crash.
        assertEquals(6.0F, balanced.energyOfStep(0));
        assertEquals(12.0F, balanced.energyOfStep(9));
    }

    @Test
    void inEveryProfileBeingHitGivesLessCursedEnergyThanHitting() {
        for (BalanceProfile profile : BalanceProfile.values()) {
            BalanceProfile.Numbers numbers = profile.defaults();
            assertTrue(numbers.ceGainOnHitTaken() < numbers.ceGainOnHitDealt(), profile.id());
            assertTrue(numbers.ceGainOnHitTaken() > 0.0F, profile.id());
        }
    }

    @Test
    void inEveryProfileALaterStepCarriesMoreEnergy() {
        for (BalanceProfile profile : BalanceProfile.values()) {
            BalanceProfile.Numbers numbers = profile.defaults();
            for (int step = 1; step < 4; step++) {
                assertTrue(numbers.energyOfStep(step) < numbers.energyOfStep(step + 1), profile.id() + ", step " + step);
            }
        }
    }

    @Test
    void aProfileIsFoundByItsCommandName() {
        assertEquals(Optional.of(BalanceProfile.BALANCED), BalanceProfile.byId("balanced"));
        assertEquals(Optional.of(BalanceProfile.CANON), BalanceProfile.byId(" Canon "));
        assertEquals(Optional.empty(), BalanceProfile.byId("pve"));
        assertEquals(Optional.empty(), BalanceProfile.byId(null));
    }

    @Test
    void theOneLineOfAProfileSaysItsNumbersAsThePlanWritesThem() {
        assertEquals("balanced: the second impacts of one full Focus deal 6 damage at Lag, 9 at Echo, 10 at Rhythm and 12 at Mastery. "
                + "A hit gives back 0.5 cursed energy per point of damage dealt "
                + "and 0.25 per point taken.",
            BalanceProfile.describe(BalanceProfile.BALANCED, BalanceProfile.BALANCED.defaults()));
        // The numbers of the running config are shown, not the defaults.
        assertTrue(BalanceProfile.describe(BalanceProfile.CANON, new BalanceProfile.Numbers(11.5F, 14, 18, 22, 1, 0.5F))
            .startsWith("canon: the second impacts of one full Focus deal 11.5 damage at Lag, 14 at Echo"));
    }
}
