package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.List;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class PauseBalanceTest {

    /** One picture at 60 a second. */
    private static final float PICTURE = 1.0F / 60.0F;

    private static PauseBalance onTwoFeet(FightingStyle style, float stood) {
        return PauseBalance.of(style, stood, 0.0F, 1.0F, 1.0F);
    }

    private static List<Vector3f> blocks(PauseBalance balance) {
        return List.of(balance.weight(), balance.struck(), balance.right(), balance.left());
    }

    private static List<Vector3f> degrees(PauseBalance balance) {
        return List.of(balance.hips(), balance.chest(), balance.head());
    }

    @Test
    void nothingJumpsFromTheFirstMomentOn() {
        for (FightingStyle style : FightingStyle.values()) {
            for (float oneLeg : new float[] {0.0F, 1.0F}) {
                PauseBalance before = PauseBalance.of(style, 0.0F, oneLeg, 1.0F, 1.0F);
                blocks(before).forEach(way -> assertEquals(0.0F, way.length(), 1.0E-5F, style + " has moved before he stands"));
                degrees(before).forEach(turn -> assertEquals(0.0F, turn.length(), 1.0E-4F, style + " has turned before he stands"));
                for (float stood = PICTURE; stood < BlowPauseRules.LONGEST; stood += PICTURE) {
                    PauseBalance now = PauseBalance.of(style, stood, oneLeg, 1.0F, 1.0F);
                    for (int part = 0; part < blocks(now).size(); part++) {
                        assertTrue(blocks(now).get(part).distance(blocks(before).get(part)) < 0.055F, style + " part " + part + " at " + stood);
                    }
                    for (int part = 0; part < degrees(now).size(); part++) {
                        assertTrue(degrees(now).get(part).distance(degrees(before).get(part)) < 4.2F, style + " turn " + part + " at " + stood);
                    }
                    before = now;
                }
            }
        }
    }

    @Test
    void heHasHisBalanceBackAtTheEndAndOnlyBracedStaysDown() {
        for (FightingStyle style : FightingStyle.values()) {
            for (float stood : new float[] {PauseBalance.OVER, 1.0F, BlowPauseRules.LONGEST}) {
                PauseBalance end = onTwoFeet(style, stood);
                if (style == FightingStyle.BRACED) {
                    assertEquals(onTwoFeet(style, 0.3F).weight().y, end.weight().y, 1.0E-5F);
                    assertTrue(end.weight().y < -0.03F);
                } else {
                    assertEquals(0.0F, end.weight().length() + end.chest().length() + end.right().length() + end.left().length(), 1.0E-3F, style + " at " + stood);
                }
            }
        }
    }

    @Test
    void behindAKickHeTipsOverTheLegHeStandsOnAndTheArmsGoTheOtherWay() {
        float first = 0.1F;
        PauseBalance onTheRight = PauseBalance.of(FightingStyle.DIVERGENT, first, 1.0F, 1.0F, 1.0F);
        PauseBalance onTheLeft = PauseBalance.of(FightingStyle.DIVERGENT, first, 1.0F, -1.0F, 1.0F);
        assertTrue(onTheRight.weight().x > 0.05F && onTheLeft.weight().x < -0.05F);
        assertTrue(onTheRight.hips().z > 0.0F && onTheRight.chest().z < 0.0F, "the chest leans against the hips");
        assertTrue(onTheRight.right().y < 0.0F && onTheRight.left().y > 0.0F);
        assertTrue(PauseBalance.of(FightingStyle.DIVERGENT, 0.32F, 1.0F, 1.0F, 1.0F).weight().x < -0.02F, "he comes back past the middle");
        assertEquals(0.0F, onTwoFeet(FightingStyle.DIVERGENT, first).weight().x, 1.0E-5F);
    }

    @Test
    void theWeightGoesOnWithTheBlow() {
        assertTrue(onTwoFeet(FightingStyle.STEP_IN, 0.15F).weight().z > 0.05F);
        assertTrue(onTwoFeet(FightingStyle.FOLDING, 0.12F).weight().z > 0.05F);
        assertTrue(onTwoFeet(FightingStyle.FOLDING, 0.34F).weight().z < -0.03F, "too far, and back too far");
        assertTrue(onTwoFeet(FightingStyle.STEP_IN, 0.34F).weight().z < 0.01F, "once, and he is back");
    }

    /** The author, of the Trickster's backflip: "he sways again". He has landed there, and stands. */
    @Test
    void whoeverHasLandedDoesNotSway() {
        for (float stood = 0.0F; stood <= PauseBalance.OVER; stood += 0.05F) {
            PauseBalance landed = PauseBalance.of(FightingStyle.FOLDING, stood, 0.0F, 1.0F, PauseBalance.HAS_LANDED);
            for (Vector3f part : new Vector3f[] {landed.weight(), landed.hips(), landed.chest(), landed.head(), landed.struck(), landed.right(), landed.left()}) {
                assertEquals(0.0F, part.length(), 1.0E-6F, "after " + stood);
            }
        }
    }

    @Test
    void onlyAKickThrowsFoldingAllTheWay() {
        float first = 0.12F;
        PauseBalance kicked = PauseBalance.of(FightingStyle.FOLDING, first, 0.0F, 1.0F, PauseBalance.THREW_A_LEG);
        PauseBalance punched = PauseBalance.of(FightingStyle.FOLDING, first, 0.0F, 1.0F, PauseBalance.STRUCK_WITH_A_FIST);
        PauseBalance parried = PauseBalance.of(FightingStyle.FOLDING, first, 0.0F, 1.0F, PauseBalance.KNOCKED_ASIDE);
        assertEquals(0.5F * kicked.chest().x, punched.chest().x, 1.0E-4F);
        assertTrue(parried.weight().z > 0.0F && parried.weight().z < punched.weight().z);
        for (FightingStyle style : FightingStyle.values()) {
            if (style != FightingStyle.FOLDING) {
                assertEquals(PauseBalance.of(style, first, 0.0F, 1.0F, 1.0F), PauseBalance.of(style, first, 0.0F, 1.0F, 0.33F), style + " asks how wild it was");
            }
        }
    }
}
