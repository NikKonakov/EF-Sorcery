package com.sorcery.epicfightsorcery.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.book.BookMove.Group;
import com.sorcery.epicfightsorcery.book.BookMove.When;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.FollowUps;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialRules;
import com.sorcery.epicfightsorcery.special.SpecialRules.Situation;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The specials of the guide are asked from the rules, so no test names a move: that would be a
 * second list to keep. What is checked is the order, and that nothing the key gives is left out.
 */
class MovesPageTest {

    private static List<BookMove> specials(FightingStyle style) {
        return MovesPage.part(MovesPage.of(style), Group.SPECIALS);
    }

    private static boolean lists(FightingStyle style, SpecialMove move, When when) {
        return specials(style).stream().anyMatch(line -> line.id().equals(move.id()) && line.when() == when);
    }

    @Test
    void whatTheKeyGivesStandsInTheGuideAtItsMoment() {
        for (FightingStyle style : FightingStyle.values()) {
            SpecialRules.pick(style, Situation.STANDING).ifPresent(move ->
                assertTrue(lists(style, move, When.STANDING), style + ": " + move));
            SpecialRules.pick(style, Situation.RUNNING).ifPresent(move ->
                assertTrue(lists(style, move, When.RUNNING), style + ": " + move));
            SpecialRules.pick(style, Situation.AIR).ifPresent(move ->
                assertTrue(lists(style, move, When.IN_THE_AIR), style + ": " + move));
        }
    }

    @Test
    void theLeapsStandWithTheHitTheyFollow() {
        for (FightingStyle style : FightingStyle.values()) {
            boolean chases = ChaseRules.chases(style);
            assertEquals(chases, lists(style, ChaseRules.after(ChaseRules.Opening.COMBO), When.AFTER_COMBO));
            assertEquals(chases, lists(style, ChaseRules.after(ChaseRules.Opening.LAST), When.AFTER_LAST));
            assertEquals(chases, lists(style, ChaseRules.after(ChaseRules.Opening.SPRINT), When.AFTER_SPRINT_OR_AIR));
            assertEquals(chases, lists(style, ChaseRules.after(ChaseRules.Opening.AIR), When.AFTER_SPRINT_OR_AIR));
        }
    }

    /** Whatever a style without a chase may do after a hit has one line: at the last hit, unless it follows the ones before too. */
    @Test
    void whatFollowsAHitStandsInTheGuide() {
        for (FightingStyle style : FightingStyle.values()) {
            for (SpecialMove move : SpecialMove.values()) {
                if (!FollowUps.gives(style, move)) {
                    continue;
                }
                assertEquals(1, specials(style).stream().filter(line -> line.id().equals(move.id())).count(), style + ": " + move);
            }
            FollowUps.of(style, ChaseRules.Opening.LAST, ChaseRules.Held.NONE).ifPresent(move ->
                assertTrue(lists(style, move, FollowUps.of(style, ChaseRules.Opening.COMBO, ChaseRules.Held.NONE).filter(move::equals).isPresent()
                    ? When.AFTER_COMBO : When.AFTER_LAST), style + ": " + move));
        }
    }

    /** A leap that no hit opens is listed all the same, with the leap it follows. */
    @Test
    void everyLeapOfTheChainIsListed() {
        List<BookMove> leaps = specials(FightingStyle.FOLDING);
        for (SpecialMove leap : MovesPage.leapsInOrder()) {
            assertEquals(1, leaps.stream().filter(line -> line.id().equals(leap.id())).count(), leap.id());
        }
        assertTrue(leaps.stream().filter(line -> line.when() == When.AFTER_LEAP).noneMatch(line -> MovesPage.leapsBefore(line).isEmpty()));
    }

    /** A leap may lead to the next one: the cursor names those before. */
    @Test
    void everyLeapIsNamedWhereItLeads() {
        List<BookMove> leaps = specials(FightingStyle.FOLDING);
        for (SpecialMove leap : SpecialMove.values()) {
            String next = ChaseRules.after(leap).id();
            boolean named = leaps.stream().filter(line -> line.id().equals(next))
                .anyMatch(line -> MovesPage.leapsBefore(line).contains(BookMove.nameKey(leap.id())));
            assertEquals(leap.isLeap() && ChaseRules.leavesHimStanding(leap), named, leap + " leads to " + next);
        }
        assertEquals(ChaseRules.after(ChaseRules.Opening.COMBO), MovesPage.leapsInOrder().getFirst());
    }

    /** Standing, running, in the air, and for a chase: after the hits. That is the order of {@link When}. */
    @Test
    void everySpecialHasItsMomentAndTheyComeInOrder() {
        for (FightingStyle style : FightingStyle.values()) {
            List<When> moments = specials(style).stream().map(BookMove::when).toList();
            assertEquals(SpecialRules.hasSpecials(style), !moments.isEmpty());
            assertTrue(!moments.contains(When.ALWAYS), style + " has a special without a moment");
            assertEquals(moments.stream().sorted().toList(), moments, style + " is out of order");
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
            assertEquals(moves.size(), new HashSet<>(moves).size(), style + " has a line twice");
        }
    }
}
