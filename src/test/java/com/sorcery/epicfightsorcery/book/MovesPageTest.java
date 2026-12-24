package com.sorcery.epicfightsorcery.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.book.BookMove.Group;
import com.sorcery.epicfightsorcery.book.BookMove.When;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialRules;
import com.sorcery.epicfightsorcery.special.SpecialRules.Situation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The guide in the book is written by hand. These tests hold it against the rules the game plays by. */
class MovesPageTest {

    private static final Map<Situation, When> MOMENTS = Map.of(
        Situation.STANDING, When.STANDING, Situation.RUNNING, When.RUNNING, Situation.AIR, When.IN_THE_AIR);

    private static List<BookMove> specials(FightingStyle style) {
        return MovesPage.part(MovesPage.of(style), Group.SPECIALS);
    }

    private static When whenOf(FightingStyle style, SpecialMove move) {
        return specials(style).stream().filter(line -> line.id().equals(move.id())).findFirst()
            .orElseThrow(() -> new AssertionError(move + " is missing in the guide of " + style)).when();
    }

    @Test
    void theGuideNamesTheMomentTheRulesGive() {
        for (FightingStyle style : FightingStyle.values()) {
            for (Map.Entry<Situation, When> moment : MOMENTS.entrySet()) {
                SpecialRules.pick(style, moment.getKey()).ifPresent(move -> {
                    // The slow leap comes standing and running alike; what matters is that no hit has landed.
                    When expected = move == SpecialMove.CHASE_START ? When.NO_HIT : moment.getValue();
                    assertEquals(expected, whenOf(style, move), style + " " + moment.getKey());
                });
            }
        }
    }

    @Test
    void theLeapsStandWithTheHitTheyFollow() {
        assertEquals(When.AFTER_COMBO, whenOf(FightingStyle.FOLDING, ChaseRules.after(ChaseRules.Opening.COMBO)));
        assertEquals(When.AFTER_SPRINT, whenOf(FightingStyle.FOLDING, ChaseRules.after(ChaseRules.Opening.SPRINT)));
        assertEquals(When.AFTER_AIR, whenOf(FightingStyle.FOLDING, ChaseRules.after(ChaseRules.Opening.AIR)));
    }

    /** A new special that nobody writes into the guide fails here. */
    @Test
    void everySpecialStandsInOneGuide() {
        List<String> written = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            specials(style).forEach(line -> written.add(line.id()));
        }
        assertEquals(SpecialMove.values().length, written.size());
        for (SpecialMove move : SpecialMove.values()) {
            assertTrue(written.contains(move.id()), move + " is in no guide");
        }
    }

    @Test
    void everyStyleHasItsHitsAndTheMovesOfAll() {
        for (FightingStyle style : FightingStyle.values()) {
            List<BookMove> moves = MovesPage.of(style);
            assertEquals(List.of(When.IN_A_ROW, When.RUNNING, When.IN_THE_AIR),
                MovesPage.part(moves, Group.HITS).stream().map(BookMove::when).toList());
            assertEquals(List.of("charge", "block", "parry", "dash"),
                MovesPage.part(moves, Group.ENERGY).stream().map(BookMove::id).toList());
            assertEquals(moves.size(), new HashSet<>(moves).size());
        }
    }
}
