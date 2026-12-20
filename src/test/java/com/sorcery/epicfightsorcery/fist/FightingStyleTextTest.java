package com.sorcery.epicfightsorcery.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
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
                + "Attack speed x1.15, fist damage x0.90, second impact x1.00.",
            FightingStyleText.describe(FightingStyle.STEP_IN, new Modifiers(1.15F, 0.9F, 1.0F)));
    }

    @Test
    void theDefaultStyleSaysThatItChangesNothing() {
        assertEquals(
            "Divergent Fist (divergent). The plain Divergent Fist combo: jab, straight, finisher. It changes no numbers.",
            FightingStyleText.describe(FightingStyle.DIVERGENT, Modifiers.PLAIN));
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
}
