package com.sorcery.epicfightsorcery.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules.Finisher;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules.Modifiers;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The lines the /sorcery command prints about a fighting style. */
class FightingStyleTextTest {

    @Test
    void theLineNamesTheStyleItsHitAndItsNumbers() {
        assertEquals(
            "Step-in (itadori). The second hit of the bare-hand combo is the short straight with a step forward. "
                + "Attack speed x1.15, fist damage x0.90, second impact x1.00. "
                + "Last hit of the combo: stuns 0.5 s, pushes 0.2 blocks.",
            FightingStyleText.describe(FightingStyle.STEP_IN, new Modifiers(1.15F, 0.9F, 1.0F), new Finisher(0.5F, 0.2F)));
    }

    @Test
    void theDefaultStyleSaysThatItChangesNothing() {
        assertEquals(
            "Divergent Fist (divergent). The plain Divergent Fist combo: jab, straight, finisher. It changes no numbers. "
                + "Last hit of the combo: stuns 0.6 s, pushes 1.0 blocks.",
            FightingStyleText.describe(FightingStyle.DIVERGENT, Modifiers.PLAIN, new Finisher(0.6F, 1.0F)));
    }

    @Test
    void everyStyleNamesItsCommandIdAndHasItsOwnWords() {
        Set<String> moves = new HashSet<>();
        for (FightingStyle style : FightingStyle.values()) {
            assertTrue(FightingStyleText.name(style).endsWith("(" + style.id() + ")"),
                "the name of " + style + " does not end with the id the command takes");
            assertTrue(moves.add(FightingStyleText.moves(style)), "two styles describe their moves with the same words");
        }
    }

    @Test
    void theWordsMatchTheHitEachStyleSwaps() {
        String[] ordinal = {"first", "second", "third"};
        for (FightingStyle style : FightingStyle.values()) {
            int slot = FightingStyleRules.swappedComboHit(style);
            if (slot >= 0) {
                assertTrue(FightingStyleText.moves(style).contains("The " + ordinal[slot] + " hit"),
                    "the words for " + style + " name another hit than the rule swaps");
            }
        }
    }

    @Test
    void theFinisherSentenceSaysWhatIsSwitchedOff() {
        assertEquals("Last hit of the combo: as the clip has it, no stun or push of the style.",
            FightingStyleText.finisher(Finisher.NONE));
        assertEquals("Last hit of the combo: keeps the clip's own stun, pushes 2.0 blocks.",
            FightingStyleText.finisher(new Finisher(0.0F, 2.0F)));
        assertEquals("Last hit of the combo: stuns 1.0 s, does not push.",
            FightingStyleText.finisher(new Finisher(1.0F, 0.0F)));
    }

    @Test
    void theChatLineOfALastHitSaysWhatHappenedToTheTarget() {
        Finisher heavy = new Finisher(1.0F, 3.0F);
        assertEquals("[hits] Last hit of the combo, Braced (todo): stun 1.0 s, push 3.0 blocks.",
            FightingStyleText.finished(FightingStyle.BRACED, heavy, true, true, false));
        // The training dummy is held in place, and the line says so instead of leaving the tester to wonder.
        assertEquals("[dummy] Last hit of the combo, Braced (todo): stun 1.0 s, push 3.0 blocks "
                + "(the dummy is held in place; hit a zombie to see the push).",
            FightingStyleText.finished(FightingStyle.BRACED, heavy, true, true, true));
        // A target that cannot be stunned is not pushed either.
        assertEquals("[hits] Last hit of the combo, Braced (todo): no stun, this target cannot be stunned, so no push either.",
            FightingStyleText.finished(FightingStyle.BRACED, heavy, false, false, false));
        // A style with no stun of its own.
        assertEquals("[hits] Last hit of the combo, Folding (mahito): the clip's own stun, push 0.5 blocks.",
            FightingStyleText.finished(FightingStyle.FOLDING, new Finisher(0.0F, 0.5F), false, true, false));
        assertEquals("[hits] Last hit of the combo, Step-in (itadori): stun 0.5 s.",
            FightingStyleText.finished(FightingStyle.STEP_IN, new Finisher(0.5F, 0.0F), true, false, false));
    }
}
