package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules.Finisher;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules.HitSlot;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules.Modifiers;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.HashSet;
import java.util.List;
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
    void everyPlaceOfAComboListIsOneOrdinaryHit() {
        int size = FightingStyleRules.GROUND_COMBO_HITS + 2;
        List<OrdinaryHit> inOrder = List.of(OrdinaryHit.HIT_1, OrdinaryHit.HIT_2, OrdinaryHit.HIT_3, OrdinaryHit.HIT_4,
            OrdinaryHit.SPRINT, OrdinaryHit.AIR);
        for (int place = 0; place < size; place++) {
            assertEquals(Optional.of(inOrder.get(place)), OrdinaryHit.at(place, size));
        }
        assertEquals(Optional.empty(), OrdinaryHit.at(-1, size));
        assertEquals(Optional.empty(), OrdinaryHit.at(size, size));
        assertEquals(Optional.empty(), OrdinaryHit.at(-1, 0));
        // Three ground hits and six: the sprint and the air stay the last two.
        assertEquals(Optional.of(OrdinaryHit.SPRINT), OrdinaryHit.at(3, 5));
        assertEquals(Optional.of(OrdinaryHit.HIT_4), OrdinaryHit.at(5, 8));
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

    // ---- The last hit of the ground combo ----

    @Test
    void theFinisherIsTheLastGroundHitWhateverTheLengthOfTheCombo() {
        // The styles: four ground hits, the dash attack, the air attack.
        assertEquals(FightingStyleRules.GROUND_COMBO_HITS - 1, FightingStyleRules.finisherIndex(FightingStyleRules.GROUND_COMBO_HITS + 2));
        assertEquals(3, FightingStyleRules.finisherIndex(6));
        // Three ground hits.
        assertEquals(2, FightingStyleRules.finisherIndex(5));
        // One ground hit is its own finisher.
        assertEquals(0, FightingStyleRules.finisherIndex(3));
        // Only a dash and an air attack, or less: no ground hit, no finisher.
        assertEquals(-1, FightingStyleRules.finisherIndex(2));
        assertEquals(-1, FightingStyleRules.finisherIndex(0));
    }

    @Test
    void onlyItadorisLastHitBendsTheEnemy() {
        for (FightingStyle style : FightingStyle.values()) {
            assertEquals(style == FightingStyle.STEP_IN, FightingStyleRules.lastHitBends(style), style.name());
        }
    }

    @Test
    void aFinisherWithBrokenNumbersDoesNothing() {
        Finisher broken = new Finisher(Float.NaN, -3.0F);
        assertEquals(0.0F, broken.stunSeconds(), TINY);
        assertEquals(0.0F, broken.knockbackBlocks(), TINY);
        assertTrue(broken.isNone());
        assertTrue(new Finisher(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY).isNone());
        assertTrue(Finisher.NONE.isNone());

        Finisher stunOnly = new Finisher(0.5F, 0.0F);
        assertTrue(stunOnly.stuns());
        assertFalse(stunOnly.pushes());
        assertFalse(stunOnly.isNone());
        Finisher pushOnly = new Finisher(0.0F, 2.0F);
        assertFalse(pushOnly.stuns());
        assertTrue(pushOnly.pushes());
    }

    /**
     * Slides a mob over flat ordinary ground the way vanilla does: each tick it moves by its
     * speed, then keeps 0.6 x 0.91 of it; below 0.003 blocks per tick vanilla stops it.
     */
    private static float slide(float startSpeed) {
        float distance = 0.0F;
        float speed = startSpeed;
        while (speed >= 0.003F) {
            distance += speed;
            speed *= 0.6F * 0.91F;
        }
        return distance;
    }

    @Test
    void thePushStrengthCarriesAZombieTheConfiguredBlocks() {
        for (float blocks : new float[] {0.2F, 0.5F, 1.0F, 3.0F}) {
            float strength = FightingStyleRules.pushStrength(blocks, FightingStyleRules.REFERENCE_WEIGHT);
            // Within 2 centimetres: what is lost is the tail vanilla cuts off below 0.003.
            assertEquals(blocks, slide(strength), 0.02F, blocks + " blocks");
        }
    }

    @Test
    void aHeavierTargetIsPushedLessAndALighterOneMore() {
        float zombie = FightingStyleRules.pushStrength(1.0F, 40.0F);
        assertEquals(zombie / 5.0F, FightingStyleRules.pushStrength(1.0F, 200.0F), TINY);
        assertEquals(zombie * 2.0F, FightingStyleRules.pushStrength(1.0F, 20.0F), TINY);
        // A weight that is no weight counts as a zombie's.
        assertEquals(zombie, FightingStyleRules.pushStrength(1.0F, 0.0F), TINY);
        assertEquals(zombie, FightingStyleRules.pushStrength(1.0F, Float.NaN), TINY);
    }

    @Test
    void nobodyIsTooLightForAPush() {
        assertEquals(40.0F / 1.5F, FightingStyleRules.weightForAPush(2.0F, 1.5F), TINY, "the smallest slime");
        assertEquals(40.0F, FightingStyleRules.weightForAPush(2.0F, 1.0F), TINY, "as a zombie");
        assertEquals(40.0F, FightingStyleRules.weightForAPush(2.0F, 0.5F), TINY, "never less far than a zombie");
        assertEquals(200.0F, FightingStyleRules.weightForAPush(200.0F, 1.5F), TINY, "a golem keeps his weight");
        assertEquals(40.0F, FightingStyleRules.weightForAPush(Float.NaN, 1.5F), TINY, "no weight counts as a zombie's");
    }

    @Test
    void noPushComesOutOfNoDistanceAndThePushIsCapped() {
        assertEquals(0.0F, FightingStyleRules.pushStrength(0.0F, 40.0F), TINY);
        assertEquals(0.0F, FightingStyleRules.pushStrength(-1.0F, 40.0F), TINY);
        assertEquals(0.0F, FightingStyleRules.pushStrength(Float.NaN, 40.0F), TINY);
        assertEquals(0.0F, FightingStyleRules.pushStrength(Float.POSITIVE_INFINITY, 40.0F), TINY);
        assertEquals(FightingStyleRules.MAX_PUSH_STRENGTH, FightingStyleRules.pushStrength(10.0F, 1.0F), TINY);
    }

    @Test
    void theLiftIsTheSpeedThatRisesSoHigh() {
        // A player's jump: 0.42 blocks per tick, a block and a quarter high.
        assertEquals(0.42, FightingStyleRules.liftSpeed(1.2522F, 0.08), 0.001);
        assertEquals(1.5, rises(FightingStyleRules.liftSpeed(1.5F, 0.08)), 0.001);
        assertEquals(0.0, FightingStyleRules.liftSpeed(0.0F, 0.08), 0.0);
        assertEquals(0.0, FightingStyleRules.liftSpeed(Float.NaN, 0.08), 0.0);
        // Who has no gravity would fly on for ever.
        assertEquals(0.0, FightingStyleRules.liftSpeed(1.5F, 0.0), 0.0);
    }

    private static double rises(double speed) {
        double height = 0.0;
        for (; speed > 0.0; speed = (speed - 0.08) * 0.98) {
            height += speed;
        }
        return height;
    }

    // ---- The speed rule ----

    @Test
    void theComboListIsReadByPosition() {
        assertEquals(HitSlot.GROUND, FightingStyleRules.slotOf(0, 5));
        assertEquals(HitSlot.GROUND, FightingStyleRules.slotOf(2, 5));
        assertEquals(HitSlot.DASH, FightingStyleRules.slotOf(3, 5));
        assertEquals(HitSlot.AIR, FightingStyleRules.slotOf(4, 5));
        assertEquals(HitSlot.GROUND, FightingStyleRules.slotOf(3, 6));
        assertNull(FightingStyleRules.slotOf(5, 5));
        assertNull(FightingStyleRules.slotOf(-1, 5));
        assertNull(FightingStyleRules.slotOf(0, 1));
        // The finisher is always a ground hit.
        for (int size = 3; size <= 8; size++) {
            assertEquals(HitSlot.GROUND, FightingStyleRules.slotOf(FightingStyleRules.finisherIndex(size), size));
        }
    }

    @Test
    void onlyAGroundHitThatIgnoresAttackSpeedBreaksTheSpeedRule() {
        // A Divergent Fist punch: basis attack speed, no play speed of its own.
        assertTrue(FightingStyleRules.keepsSpeedRule(HitSlot.GROUND, true, false));
        // A lab clip as it is registered today: fixed play speed.
        assertFalse(FightingStyleRules.keepsSpeedRule(HitSlot.GROUND, false, true));
        assertFalse(FightingStyleRules.keepsSpeedRule(HitSlot.GROUND, true, true));
        assertFalse(FightingStyleRules.keepsSpeedRule(HitSlot.GROUND, false, false));
        // The dash and the air attack are left as Epic Fight has them.
        for (HitSlot free : new HitSlot[] {HitSlot.DASH, HitSlot.AIR, null}) {
            assertTrue(FightingStyleRules.keepsSpeedRule(free, true, false));
            assertTrue(FightingStyleRules.keepsSpeedRule(free, false, true));
        }
        assertTrue(FightingStyleRules.followsAttackSpeed(HitSlot.GROUND));
        assertFalse(FightingStyleRules.followsAttackSpeed(HitSlot.DASH));
        assertFalse(FightingStyleRules.followsAttackSpeed(null));
    }
}
