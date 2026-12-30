package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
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
        assertEquals(1.0F, balanced.secondImpactPunchFactor());
        assertEquals(1.75F, balanced.timedHitEnergyFactor());
        assertEquals(0, balanced.extraFocusCells());
        assertEquals(1.0F, balanced.focusGainFactor());
        assertEquals(0.75F, balanced.ceGainOnHitDealt());
        assertEquals(0.35F, balanced.ceGainOnHitTaken());
        assertEquals(100.0, BalanceProfile.BALANCED.number(ProfileNumber.CE_CAPACITY));
        assertEquals(1.0, BalanceProfile.BALANCED.number(ProfileNumber.SKILL_PRICE_FACTOR));
        assertEquals(0.25, BalanceProfile.BALANCED.number(ProfileNumber.ZONE_ENTRY_SHARE));
        assertEquals(0.0, BalanceProfile.BALANCED.number(ProfileNumber.EXTRA_STAMINA));
        assertEquals(1.0, BalanceProfile.BALANCED.number(ProfileNumber.SPECIAL_STAMINA_FACTOR));

        BalanceProfile.Numbers canon = BalanceProfile.CANON.defaults();
        assertEquals(1.25F, canon.secondImpactPunchFactor());
        assertEquals(2.0F, canon.timedHitEnergyFactor());
        assertEquals(2, canon.extraFocusCells());
        assertEquals(1.65F, canon.focusGainFactor());
        assertEquals(1.3F, canon.ceGainOnHitDealt());
        assertEquals(0.65F, canon.ceGainOnHitTaken());
        assertEquals(140.0, BalanceProfile.CANON.number(ProfileNumber.CE_CAPACITY));
        assertEquals(0.55, BalanceProfile.CANON.number(ProfileNumber.SKILL_PRICE_FACTOR));
        assertEquals(0.5, BalanceProfile.CANON.number(ProfileNumber.ZONE_ENTRY_SHARE));
        assertEquals(5.0, BalanceProfile.CANON.number(ProfileNumber.EXTRA_STAMINA));
        assertEquals(0.6, BalanceProfile.CANON.number(ProfileNumber.SPECIAL_STAMINA_FACTOR));
    }


    @Test
    void inEveryProfileBeingHitGivesLessCursedEnergyThanHitting() {
        for (BalanceProfile profile : BalanceProfile.values()) {
            BalanceProfile.Numbers numbers = profile.defaults();
            assertTrue(numbers.ceGainOnHitTaken() < numbers.ceGainOnHitDealt(), profile.id());
            assertTrue(numbers.ceGainOnHitTaken() > 0.0F, profile.id());
        }
    }

    /** A new player hits like somebody who begins: each step of the ladder makes the same punch worth more, up to Epic Fight's own at the top of Balanced. */
    @Test
    void aPunchIsWorthMoreAtEveryStep() {
        for (BalanceProfile profile : BalanceProfile.values()) {
            double before = 0.0;
            for (StyleStep step : StyleStep.values()) {
                double now = profile.number(ProfileNumber.punchAt(step));
                assertTrue(now > before, profile.id() + ", " + step);
                before = now;
            }
        }
        assertEquals(1.0, BalanceProfile.BALANCED.number(ProfileNumber.punchAt(StyleStep.BLACK_FLASH)));
        assertEquals(1.0, BalanceProfile.CANON.number(ProfileNumber.punchAt(StyleStep.LAG)));
    }

    /** "Flasher" is the author's word for the profile in which Black Flash comes often. It is the same profile as Canon and not a third one. */
    @Test
    void flasherIsAnotherWordForCanon() {
        assertEquals(Optional.of(BalanceProfile.CANON), BalanceProfile.byId("flasher"));
        assertTrue(BalanceProfile.words().containsAll(List.of("balanced", "canon", "flasher")));
        for (ProfileNumber more : List.of(ProfileNumber.STRIKE_EXTRA_HITS, ProfileNumber.ZONE_MAX_FLASHES, ProfileNumber.ZONE_DURATION_FACTOR)) {
            assertTrue(BalanceProfile.CANON.number(more) > BalanceProfile.BALANCED.number(more), more.name());
        }
        for (ProfileNumber less : List.of(ProfileNumber.FIRST_FLASH_TRIES, ProfileNumber.GAUGE_PIECES, ProfileNumber.GAUGE_LOSS_FACTOR, ProfileNumber.ZONE_NEXT_FLASH,
            ProfileNumber.DAMAGE_TAKEN, ProfileNumber.BLOCK_COST, ProfileNumber.COOLDOWN)) {
            assertTrue(BalanceProfile.CANON.number(less) < BalanceProfile.BALANCED.number(less), less.name());
        }
    }

    @Test
    void inEveryProfileATimedHitIsWorthMoreThanASecondImpact() {
        // Both cost one cell. The one that asks for the right moment must pay more.
        for (BalanceProfile profile : BalanceProfile.values()) {
            BalanceProfile.Numbers numbers = profile.defaults();
            assertTrue(numbers.timedHitEnergyFactor() > numbers.secondImpactPunchFactor(), profile.id());
        }
    }

    @Test
    void everyStartValueIsAllowedInTheConfig() {
        for (BalanceProfile profile : BalanceProfile.values()) {
            for (ProfileNumber number : ProfileNumber.values()) {
                double value = profile.number(number);
                assertTrue(value >= number.least() && value <= number.most(), profile.id() + ", " + number);
            }
        }
    }

    /** Canon is the stronger player: more energy, and each piece of it buys more. */
    @Test
    void theEnergyOfCanonLastsLonger() {
        assertTrue(BalanceProfile.CANON.number(ProfileNumber.CE_CAPACITY) > BalanceProfile.BALANCED.number(ProfileNumber.CE_CAPACITY));
        assertTrue(BalanceProfile.CANON.number(ProfileNumber.SKILL_PRICE_FACTOR) < BalanceProfile.BALANCED.number(ProfileNumber.SKILL_PRICE_FACTOR));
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
        assertEquals("balanced: a cell of the Focus is worth 1 times a punch, 1.75 times in a timed hit. "
                + "The Focus has the cells of the step and fills at 1 times the usual speed. "
                + "A hit gives back 0.75 cursed energy per point of damage dealt "
                + "and 0.35 per point taken.",
            BalanceProfile.describe(BalanceProfile.BALANCED, BalanceProfile.BALANCED.defaults()));
        // The numbers of the running config are shown, not the defaults.
        assertTrue(BalanceProfile.describe(BalanceProfile.CANON, new BalanceProfile.Numbers(1.5F, 3, 1, 1, 1, 0.5F))
            .startsWith("canon: a cell of the Focus is worth 1.5 times a punch, 3 times in a timed hit. The Focus has 1 cells more"));
    }
}
