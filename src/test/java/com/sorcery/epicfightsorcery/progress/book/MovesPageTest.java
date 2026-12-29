package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.FollowUps;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.book.BookMove.Group;
import com.sorcery.epicfightsorcery.progress.book.BookMove.When;
import java.util.HashSet;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * The specials of the guide are asked from the rules, so no test names a move: that would be a
 * second list to keep. What is checked is the order, and that nothing the key gives is left out.
 */
class MovesPageTest {

    private static List<BookMove> specials(FightingStyle style) {
        return MovesPage.of(style).stream().filter(move -> move.group().special()).toList();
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
            // What is no other move than out of a jump has no second line.
            SpecialRules.pick(style, Situation.LONG_FALL).ifPresent(move ->
                assertEquals(!SpecialRules.pick(style, Situation.AIR).equals(Optional.of(move)), lists(style, move, When.AFTER_A_FALL), style + ": " + move));
        }
    }

    /** The page lists for Base at Lag what the key gives there, and all of it from Echo. */
    @Test
    void thePageOfBaseAtLagListsOnlyWhatIsOpen() {
        for (FightingStyle style : FightingStyle.values()) {
            for (StyleStep step : StyleStep.values()) {
                List<BookMove> open = MovesPage.of(style).stream().filter(move -> !move.group().special()
                    || Arrays.stream(SpecialMove.values()).noneMatch(special -> special.id().equals(move.id()) && !SpecialRules.isOpen(style, step, special))).toList();
                assertEquals(open, MovesPage.of(style, step), style + " at " + step);
            }
        }
        assertEquals(3, MovesPage.of(FightingStyle.DIVERGENT, StyleStep.LAG).stream().filter(move -> move.group().special()).map(BookMove::id).distinct().count());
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

    /** Whatever a style may do after a hit has a line, never two in one part of the page. The one after the last hit says so, unless it follows the ones before too. */
    @Test
    void whatFollowsAHitStandsInTheGuide() {
        for (FightingStyle style : FightingStyle.values()) {
            for (SpecialMove move : SpecialMove.values()) {
                if (!FollowUps.gives(style, move)) {
                    continue;
                }
                List<BookMove> lines = specials(style).stream().filter(line -> line.id().equals(move.id())).toList();
                assertTrue(!lines.isEmpty(), style + ": " + move);
                assertEquals(lines.size(), lines.stream().map(BookMove::group).distinct().count(), style + ": " + move);
            }
            FollowUps.of(style, ChaseRules.Opening.LAST, ChaseRules.Held.NONE).ifPresent(move ->
                assertTrue(lists(style, move, FollowUps.of(style, ChaseRules.Opening.COMBO, ChaseRules.Held.NONE).filter(move::equals).isPresent()
                    ? When.AFTER_COMBO : When.AFTER_LAST), style + ": " + move));
        }
    }

    private static boolean isOfAKeyFromStanding(BookMove line) {
        return line.when() == When.TO_THE_SIDE || line.when() == When.SNEAKING;
    }

    /** What "sneak" gives from standing, and a dodge to a side, is a line of its own beside the one after a hit. */
    @Test
    void whatAKeyGivesFromStandingStandsInTheGuide() {
        for (FightingStyle style : FightingStyle.values()) {
            Optional<SpecialMove> without = SpecialRules.pick(style, Situation.STANDING);
            SpecialRules.toTheSide(style).ifPresent(move -> assertTrue(lists(style, move, When.TO_THE_SIDE), style + ": " + move));
            SpecialRules.pick(style, Situation.STANDING, ChaseRules.Held.SNEAK).ifPresent(move ->
                assertEquals(!without.equals(Optional.of(move)), lists(style, move, When.SNEAKING), style + ": " + move));
        }
    }

    /** A leap that no hit opens has no line: the text of the first leap says how many come in a row. */
    @Test
    void everyLeapThatAHitOpensHasOneLine() {
        List<BookMove> leaps = specials(FightingStyle.FOLDING);
        for (SpecialMove leap : SpecialMove.values()) {
            if (!leap.isLeap() || PutAside.is(leap)) {
                continue;
            }
            assertEquals(MovesPage.needsALeap(leap) ? 0 : 1, leaps.stream().filter(line -> line.id().equals(leap.id()) && !isOfAKeyFromStanding(line)).count(), leap.id());
        }
    }

    /** A special before any hit is a starter; one that comes after a hit is not. The page shows them in the order of the parts. */
    @Test
    void everySpecialStandsInThePartItsMomentAllows() {
        for (FightingStyle style : FightingStyle.values()) {
            List<BookMove> specials = specials(style);
            for (BookMove move : specials) {
                if (move.group() != Group.COUNTERS) {
                    assertEquals(move.when().afterAHit(), move.group() != Group.STARTERS, style + ": " + move.id());
                }
            }
            List<Group> parts = specials.stream().map(BookMove::group).toList();
            assertEquals(parts.stream().sorted().toList(), parts, style + " is out of order");
        }
    }

    /** The word on the page and the cooldown are one thing: what prolongs a combo has to rest. Those that wait for a blow rest too. */
    @Test
    void theExtendersAreTheSpecialsWithACooldown() {
        for (FightingStyle style : FightingStyle.values()) {
            for (BookMove move : specials(style)) {
                boolean rests = SpecialCooldown.MOVES.stream().anyMatch(special -> !special.waitsForABlow() && special.id().equals(move.id()));
                assertEquals(rests && move.when().afterAHit(), move.group() == Group.EXTENDERS, style + ": " + move.id());
            }
        }
    }

    /** An extender keeps the enemy near, so no leap that throws him away can be one. */
    @Test
    void noExtenderThrowsTheEnemyAway() {
        List<BookMove> extenders = MovesPage.part(MovesPage.of(FightingStyle.FOLDING), Group.EXTENDERS);
        assertTrue(!extenders.isEmpty());
        for (SpecialMove leap : SpecialMove.values()) {
            if (extenders.stream().anyMatch(line -> line.id().equals(leap.id()))) {
                assertTrue(ChaseRules.leavesHimStanding(leap), leap.id());
            }
        }
    }

    /** Standing, running, in the air, and after the hits: in each part that is the order of {@link When}. */
    @Test
    void everySpecialHasItsMomentAndTheyComeInOrder() {
        for (FightingStyle style : FightingStyle.values()) {
            List<When> moments = specials(style).stream().map(BookMove::when).toList();
            assertEquals(SpecialRules.hasSpecials(style), !moments.isEmpty());
            assertTrue(!moments.contains(When.ALWAYS), style + " has a special without a moment");
            for (Group group : Group.values()) {
                List<When> own = MovesPage.part(MovesPage.of(style), group).stream().map(BookMove::when).toList();
                assertTrue(!group.special() || own.equals(own.stream().sorted().toList()), style + ", " + group + " is out of order");
            }
        }
    }

    @Test
    void everyStyleHasItsHitsAndTheMovesOfAll() {
        for (FightingStyle style : FightingStyle.values()) {
            List<BookMove> moves = MovesPage.of(style);
            assertEquals(List.of(When.IN_A_ROW, When.RUNNING, When.IN_THE_AIR),
                MovesPage.part(moves, Group.HITS).stream().map(BookMove::when).toList());
            assertEquals(List.of("charge", "block", "dash"),
                MovesPage.part(moves, Group.ENERGY).stream().map(BookMove::id).toList());
            assertEquals(moves.size(), new HashSet<>(moves).size(), style + " has a line twice");
        }
    }

    /** What the page says of the block and the dash is for one style. Every other move is the same for all. */
    @Test
    void onlyTheBlockAndTheDashHaveAWordForEachStyle() {
        for (FightingStyle style : FightingStyle.values()) {
            for (BookMove move : MovesPage.of(style)) {
                Optional<String> expected = move.id().equals("block") || move.id().equals("dash")
                    ? Optional.of("book.epicfight_sorcery.move." + move.id() + "." + style.id()) : Optional.empty();
                assertEquals(expected, MovesPage.styleKey(style, move), style + ": " + move.id());
            }
        }
    }

    /** A leap that only follows another leap counts among the moves of the style that chases, and for nobody else. */
    @Test
    void theLeapsWithoutALineAreThoseOfTheStyleThatChases() {
        for (FightingStyle style : FightingStyle.values()) {
            Set<String> leaps = MovesPage.leapsWithoutALine(style).map(BookMove::id).collect(Collectors.toSet());
            assertEquals(ChaseRules.chases(style), !leaps.isEmpty(), style.name());
            assertTrue(MovesPage.of(style).stream().map(BookMove::id).noneMatch(leaps::contains), style.name());
        }
    }
}
