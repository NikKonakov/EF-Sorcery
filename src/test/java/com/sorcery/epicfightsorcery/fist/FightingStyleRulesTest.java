package com.sorcery.epicfightsorcery.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules.Modifiers;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The rules of the bare-hand fighting styles, without a running game. */
class FightingStyleRulesTest {

    private static final float TINY = 0.0001F;

    @Test
    void everyStyleHasItsOwnIdAndIsFoundByIt() {
        Set<String> ids = new HashSet<>();
        for (FightingStyle style : FightingStyle.values()) {
            assertTrue(ids.add(style.id()), "two styles share the id " + style.id());
            assertEquals(Optional.of(style), FightingStyle.byId(style.id()));
        }
        assertEquals(Optional.empty(), FightingStyle.byId("no_such_style"));
        assertEquals(Optional.empty(), FightingStyle.byId(null));
    }

    @Test
    void aNewPlayerFightsInTheDivergentStyle() {
        assertEquals(FightingStyle.DIVERGENT, FightingStyle.DEFAULT);
        assertEquals("divergent", FightingStyle.DEFAULT.id());
    }

    @Test
    void aStyleIsInUseOnlyWhenBareHandsUseDivergentFist() {
        assertEquals(Optional.of(FightingStyle.BRACED), FightingStyleRules.inUse(true, FightingStyle.BRACED));
        assertEquals(Optional.empty(), FightingStyleRules.inUse(false, FightingStyle.BRACED));
        // A save without a style, or a broken one, falls back to the default style.
        assertEquals(Optional.of(FightingStyle.DIVERGENT), FightingStyleRules.inUse(true, null));
    }

    @Test
    void theDivergentStyleChangesNoNumberWhateverTheConfigSays() {
        Modifiers configured = new Modifiers(2.0F, 3.0F, 4.0F);
        assertTrue(FightingStyleRules.modifiersOf(FightingStyle.DIVERGENT, configured).isPlain());
        assertEquals(configured, FightingStyleRules.modifiersOf(FightingStyle.STEP_IN, configured));
    }

    @Test
    void aBrokenMultiplierCountsAsOne() {
        Modifiers broken = new Modifiers(0.0F, -2.0F, Float.NaN);
        assertTrue(broken.isPlain());
        assertEquals(1.0F, new Modifiers(Float.POSITIVE_INFINITY, 1.0F, 1.0F).attackSpeed(), TINY);
        assertFalse(new Modifiers(1.15F, 0.9F, 1.0F).isPlain());
    }

    @Test
    void theMultipliersScaleSpeedFistDamageAndTheSecondImpact() {
        Modifiers heavy = new Modifiers(0.85F, 1.25F, 1.5F);
        assertEquals(3.4F, FightingStyleRules.attackSpeed(4.0F, heavy), TINY);
        assertEquals(6.0F, FightingStyleRules.impactDamage(4.0F, heavy), TINY);
        assertEquals(1.25F, heavy.fistDamage(), TINY);
        // Nothing negative comes out of a negative input.
        assertEquals(0.0F, FightingStyleRules.impactDamage(-1.0F, heavy), TINY);
        assertEquals(0.0F, FightingStyleRules.attackSpeed(-1.0F, heavy), TINY);
    }

    @Test
    void eachStyleSwapsExactlyOneHitOfTheGroundCombo() {
        assertEquals(-1, FightingStyleRules.swappedComboHit(FightingStyle.DIVERGENT));
        Set<Integer> slots = new HashSet<>();
        for (FightingStyle style : FightingStyle.values()) {
            if (style == FightingStyle.DIVERGENT) {
                continue;
            }
            int slot = FightingStyleRules.swappedComboHit(style);
            assertTrue(slot >= 0 && slot < FightingStyleRules.GROUND_COMBO_HITS, style + " swaps a hit outside the ground combo");
            assertTrue(slots.add(slot), "two styles swap the same hit, so they would look alike");
        }
    }
}
