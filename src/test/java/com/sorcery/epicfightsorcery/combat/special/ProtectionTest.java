package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.special.Protection.Clip;
import org.junit.jupiter.api.Test;

/**
 * The one rule of what gets at him in a special. The clip here: the attack begins at 0.7 s, the window of its blow closes at 1.1 s, the
 * picture of a blow with weight moves again at 1.2 s, and after a hit he is free from 1.5 s on.
 */
class ProtectionTest {

    private static final Clip PLAIN = new Clip(0.7F, 1.1F, 1.1F, false, false);
    private static final Clip HEAVY = new Clip(0.7F, 1.1F, 1.2F, true, false);
    private static final Clip FINAL_BLOW = new Clip(0.7F, 1.1F, 1.2F, true, true);

    private static Protection at(float time, Clip clip, BlowOutcome outcome, boolean lastBlowDone) {
        return Protection.at(time, clip, outcome, lastBlowDone, time >= 1.5F, false);
    }

    @Test
    void theWindUpCanBeBrokenOff() {
        assertEquals(Protection.NONE, at(0.0F, PLAIN, BlowOutcome.MISSED, false));
        assertEquals(Protection.NONE, at(0.69F, HEAVY, BlowOutcome.MISSED, false));
        assertEquals(Protection.NONE, at(-1.0F, PLAIN, BlowOutcome.MISSED, false), "another clip plays");
    }

    @Test
    void onceTheBlowHasBegunItComesButItsDamageCounts() {
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(0.7F, PLAIN, BlowOutcome.MISSED, false));
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(1.09F, HEAVY, BlowOutcome.MISSED, false));
        // A guard has stopped an earlier blow of the clip: the later ones still come.
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(0.9F, PLAIN, BlowOutcome.BLOCKED, false));
    }

    @Test
    void aMissGivesNothing() {
        assertEquals(Protection.NONE, at(1.1F, PLAIN, BlowOutcome.MISSED, false));
        assertEquals(Protection.NONE, at(1.15F, HEAVY, BlowOutcome.MISSED, false), "no picture stands after a miss");
        assertEquals(Protection.NONE, at(1.3F, HEAVY, BlowOutcome.BLOCKED, false));
    }

    @Test
    void aSpecialThatHasHitPlaysToItsEnd() {
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(1.0F, PLAIN, BlowOutcome.HIT, true));
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(1.49F, PLAIN, BlowOutcome.HIT, true));
        assertEquals(Protection.NONE, at(1.5F, PLAIN, BlowOutcome.HIT, true), "he is free and can defend himself");
        // An earlier blow of several has landed, the last one has not yet: nobody breaks him off between them.
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(0.3F, PLAIN, BlowOutcome.HIT, false));
    }

    @Test
    void whileThePictureOfAHeavyBlowStandsNothingHurtsHim() {
        assertEquals(Protection.UNTOUCHABLE, at(1.0F, HEAVY, BlowOutcome.HIT, true), "from the contact on");
        assertEquals(Protection.UNTOUCHABLE, at(1.19F, HEAVY, BlowOutcome.HIT, true));
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(1.2F, HEAVY, BlowOutcome.HIT, true), "the picture moves again");
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(1.0F, HEAVY, BlowOutcome.HIT, false), "only its last blow has the weight");
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(1.05F, PLAIN, BlowOutcome.HIT, true), "a blow without weight holds no picture of its own");
    }

    @Test
    void finalBlowIsNotBrokenOffFromThePressOn() {
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, at(0.0F, FINAL_BLOW, BlowOutcome.MISSED, false));
        assertEquals(Protection.NONE, at(1.1F, FINAL_BLOW, BlowOutcome.MISSED, false), "it has gone past");
        assertEquals(Protection.UNTOUCHABLE, at(1.15F, FINAL_BLOW, BlowOutcome.HIT, true));
    }

    @Test
    void anOrdinaryHitIsNotBrokenOffOnlyWhileItsBlowIsUnderWay() {
        assertEquals(Protection.NONE, Protection.ofAnOrdinaryHit(0.10F, 0.17F, 0.26F), "its wind-up");
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, Protection.ofAnOrdinaryHit(0.17F, 0.17F, 0.26F));
        assertEquals(Protection.CANNOT_BE_BROKEN_OFF, Protection.ofAnOrdinaryHit(0.25F, 0.17F, 0.26F));
        assertEquals(Protection.NONE, Protection.ofAnOrdinaryHit(0.26F, 0.17F, 0.26F), "after the contact, landed or not");
    }

    @Test
    void theSecondPartOfASpecialStaysAsItWas() {
        assertEquals(Protection.UNTOUCHABLE, Protection.at(0.2F, PLAIN, BlowOutcome.MISSED, false, false, true));
        assertEquals(Protection.UNTOUCHABLE, Protection.at(0.9F, PLAIN, BlowOutcome.HIT, false, false, true));
        assertEquals(Protection.NONE, Protection.at(-1.0F, PLAIN, BlowOutcome.HIT, false, false, true), "another clip plays");
    }
}
