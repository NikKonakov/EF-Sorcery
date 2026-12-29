package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.BlowContact.Under;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Every blow of every special is asked: does it sound as strong as it is? */
class BlowContactTest {

    /** From so much damage or push on a blow has to be felt in the low end. */
    private static final double STRONG_DAMAGE = 3.5;
    private static final double STRONG_PUSH = 3.5;

    private static final Set<BlowContact> OF_A_LIGHT_STYLE = EnumSet.of(BlowContact.SHIN, BlowContact.LIGHT_SOLE, BlowContact.LEAPING_FIST, BlowContact.BONE);
    private static final Set<BlowContact> OF_A_HEAVY_STYLE = EnumSet.of(BlowContact.BELLY, BlowContact.CHEST, BlowContact.INTO_THE_FLOOR, BlowContact.RAM);

    @Test
    void aStrongBlowHasSomethingDeepUnderIt() {
        List<SpecialHit> hollow = new ArrayList<>();
        for (SpecialHit hit : SpecialHit.values()) {
            boolean strong = hit.soundsHeavy() || hit.defaultDamage() >= STRONG_DAMAGE || hit.defaultPush() >= STRONG_PUSH;
            if (strong && BlowContact.under(hit) == Under.NOTHING && hit != SpecialHit.FINAL_BLOW) {
                hollow.add(hit);
            }
        }
        assertEquals(List.of(), hollow);
    }

    /** What fells its enemy never lands like one more special fist of the light styles; that sound is for the short blows inside a series. */
    @Test
    void whatFellsAnEnemyInALightStyleHasAContactOfItsOwn() {
        List<SpecialHit> alike = new ArrayList<>();
        for (SpecialHit hit : SpecialHit.values()) {
            boolean light = hit.style() == FightingStyle.STEP_IN || hit.style() == FightingStyle.FOLDING;
            if (light && hit.soundsHeavy() && BlowContact.of(hit) == BlowContact.OF_THE_STYLE) {
                alike.add(hit);
            }
        }
        assertEquals(List.of(), alike);
    }

    @Test
    void aLightStyleStaysDryAndAHeavyOneDeep() {
        for (SpecialHit hit : SpecialHit.values()) {
            boolean light = hit.style() == FightingStyle.STEP_IN || hit.style() == FightingStyle.FOLDING;
            BlowContact contact = BlowContact.of(hit);
            assertTrue(!(light ? OF_A_HEAVY_STYLE : OF_A_LIGHT_STYLE).contains(contact), hit + " of " + hit.style() + " lands with " + contact);
        }
    }

    @Test
    void theOrdinaryHitOfASeriesInsideASpecialHasNothingUnderIt() {
        for (SpecialHit hit : List.of(SpecialHit.RETURN_RIGHT_JAB, SpecialHit.COUNTER_PUNCH, SpecialHit.SLIDE_TOUCH, SpecialHit.LIVER_BLOW, SpecialHit.CHASE_STORM_KICK)) {
            assertEquals(Under.NOTHING, BlowContact.under(hit), hit.toString());
        }
    }

    /** A blow that breaks the floor does not begin like a short hook. */
    @Test
    void whatComesDownWithAllHisWeightTearsTheAir() {
        for (SpecialHit hit : List.of(SpecialHit.GROUND_BLOW, SpecialHit.HAMMER, SpecialHit.ELBOW_DROP, SpecialHit.AXE_KICK, SpecialHit.CRASH_RAM, SpecialHit.BACK_KICK)) {
            assertTrue(BlowContact.tearsTheAir(hit), hit.toString());
        }
        for (SpecialHit hit : List.of(SpecialHit.LIVER_BLOW, SpecialHit.KNEE_UP, SpecialHit.TWO_HAND_PUSH, SpecialHit.CHASE_FORWARD)) {
            assertTrue(!BlowContact.tearsTheAir(hit), hit.toString());
        }
    }

    @Test
    void aLegIsToldFromAFist() {
        assertTrue(BlowContact.isAKick(SpecialHit.SLIDE_KICK));
        assertTrue(BlowContact.isAKick(SpecialHit.AXE_KICK));
        assertTrue(BlowContact.isAKick(SpecialHit.CHASE_LOW));
        assertTrue(!BlowContact.isAKick(SpecialHit.KNEE_UP));
        assertTrue(!BlowContact.isAKick(SpecialHit.ZONE_GLIDE));
        assertTrue(!BlowContact.isAKick(SpecialHit.CHASE_HEADBUTT));
    }
}
