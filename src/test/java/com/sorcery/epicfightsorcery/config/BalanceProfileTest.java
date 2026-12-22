package com.sorcery.epicfightsorcery.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The balance profiles and the relations between their default numbers
 * (docs/plans/divergent-fist-v0.1.md, section 5 and decisions 1.5, 1.6, 1.8, 1.9, 1.16).
 * No game is needed: the class under test is plain Java.
 */
class BalanceProfileTest {

    /** A Sorcerer's plain punch: a fist of 1, plus Reinforcement's 2, times 1.25. */
    private static final float PUNCH = 3.75F;
    /** {@code focus.ceCostFull}: what charging an empty Focus to full costs. */
    private static final float CE_COST_OF_FULL_FOCUS = 20.0F;
    /** The largest {@code fistDamage} of a fighting style: Todo's Braced style. */
    private static final float STRONGEST_STYLE_FIST = 1.25F;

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
        // 9 since 2026-12-22: the author asked for a little more after his test 1 (it was 8).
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

    /**
     * The author's rule (decision 1.8): a charge never pays for itself. One full Focus costs
     * 20 cursed energy and pays for as many punches as its step has impacts (1 to 4). Those
     * punches must give back less than the 20, in every profile, at every step and in the
     * style with the strongest fist. The second impacts themselves give nothing back
     * (decision 1.7), so the punches are the whole return.
     * <p>
     * The tightest case is Canon, four punches, Braced: 4 x 3.75 x 1.25 x 1.0 = 18.75.
     */
    @Test
    void aChargeNeverPaysForItself() {
        for (BalanceProfile profile : BalanceProfile.values()) {
            for (int punches = 1; punches <= 4; punches++) {
                for (float styleFist : new float[] {0.9F, 1.0F, STRONGEST_STYLE_FIST}) {
                    float back = punches * PUNCH * styleFist * profile.defaults().ceGainOnHitDealt();
                    assertTrue(back < CE_COST_OF_FULL_FOCUS,
                        profile.id() + ", " + punches + " punches, fist x" + styleFist + ": " + back + " cursed energy back");
                }
            }
        }
        assertEquals(18.75F, 4 * PUNCH * STRONGEST_STYLE_FIST * BalanceProfile.CANON.defaults().ceGainOnHitDealt(), 0.0001F);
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
