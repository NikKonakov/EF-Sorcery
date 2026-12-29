package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.progress.book.BookMove.Group;
import com.sorcery.epicfightsorcery.progress.book.MoveOrder.Section;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Where a move stands is asked from the rules of the fight. So the tests name a move only where its place is the author's own word. */
class MoveOrderTest {

    private static List<GuideMove> moves(FightingStyle style) {
        return GuideMove.of(style, StyleStep.BLACK_FLASH, SpecialHit::breaksBlockByDefault);
    }

    private static GuideMove move(FightingStyle style, SpecialMove special) {
        return moves(style).stream().filter(move -> move.special() == special).findFirst().orElseThrow();
    }

    /** A new special that the key gives is in the guide by itself, once in every order. */
    @Test
    void everyMoveStandsOnceInEveryOrder() {
        for (FightingStyle style : FightingStyle.values()) {
            List<GuideMove> moves = moves(style);
            // A second way into a special has a line of its own, though it is none in the list of the style.
            Set<SpecialMove> specials = moves.stream().filter(move -> !move.isHit()).map(GuideMove::special).collect(Collectors.toSet());
            assertEquals(style == FightingStyle.DIVERGENT, specials.remove(SpecialMove.ANSWER_STANCE), style.name());
            assertEquals(new HashSet<>(SpecialRules.all(style)), specials, style.name());
            assertEquals(MovesPage.part(MovesPage.of(style), Group.HITS), moves.stream().filter(GuideMove::isHit).map(GuideMove::line).toList());
            for (MoveOrder order : MoveOrder.values()) {
                List<GuideMove> shown = order.sections(moves).stream().map(Section::moves).flatMap(List::stream).toList();
                assertEquals(moves.size(), shown.size(), style + ", " + order);
                assertEquals(new HashSet<>(moves), new HashSet<>(shown), style + ", " + order);
            }
        }
    }

    /** The answers with a sign of their own. The usual ones, such as "starter" and "a block stops it", have none. */
    private static final Set<MoveTrait> WITH_A_SIGN = EnumSet.of(MoveTrait.EXTENDER, MoveTrait.COUNTER, MoveTrait.ENDER, MoveTrait.BREAKS, MoveTrait.THROUGH, MoveTrait.CROWD);

    @Test
    void aSpecialShowsWhatItIsBesideItsHeading() {
        for (FightingStyle style : FightingStyle.values()) {
            for (MoveOrder order : MoveOrder.values()) {
                for (Section section : order.sections(moves(style))) {
                    for (GuideMove move : section.moves().stream().filter(move -> !move.isHit()).toList()) {
                        Set<MoveTrait> worthASign = EnumSet.of(move.purpose(), move.block());
                        if (move.crowd()) {
                            worthASign.add(MoveTrait.CROWD);
                        }
                        worthASign.retainAll(WITH_A_SIGN);
                        worthASign.remove(section.head());
                        List<MoveTrait> signs = order.signsOf(move);
                        assertEquals(Math.min(worthASign.size(), MoveOrder.MOST_SIGNS), signs.size(), order + ": " + move.line().id());
                        assertTrue(worthASign.containsAll(signs), order + ": " + move.line().id());
                    }
                }
            }
        }
        GuideMove counter = move(FightingStyle.STEP_IN, SpecialMove.COUNTER_BARRAGE);
        assertEquals(List.of(MoveTrait.COUNTER, MoveTrait.CROWD), MoveOrder.WHEN.signsOf(counter), "with three to show the one about the block goes");
        assertEquals(List.of(MoveTrait.BREAKS, MoveTrait.CROWD), MoveOrder.PURPOSE.signsOf(counter));
    }

    /** Under a heading that says "after a hit" the line does not say it again; under any other it does. */
    @Test
    void theMomentIsToldInFullWhereNoHeadingTellsIt() {
        GuideMove knee = move(FightingStyle.STEP_IN, SpecialMove.KNEE_UP);
        assertEquals("book.epicfight_sorcery.moves.when.after_combo", knee.whenKey(true));
        assertEquals("book.epicfight_sorcery.moves.when.after_combo.alone", knee.whenKey(false));
        GuideMove blow = move(FightingStyle.STEP_IN, SpecialMove.FINAL_BLOW);
        assertEquals("book.epicfight_sorcery.moves.when.standing", blow.whenKey(true));
        assertEquals("book.epicfight_sorcery.moves.when.standing", blow.whenKey(false));
        for (SpecialMove move : List.of(SpecialMove.LIVER_BLOW, SpecialMove.KNEE_UP)) {
            assertEquals(move == SpecialMove.LIVER_BLOW, move(FightingStyle.STEP_IN, move).isToTheSide(), move.id());
        }
        assertEquals("book.epicfight_sorcery.moves.when.side_or_dodge", move(FightingStyle.STEP_IN, SpecialMove.LIVER_BLOW).whenKey(true));
    }

    @Test
    void aSignNeverRepeatsTheHeadingAndThereAreFew() {
        for (FightingStyle style : FightingStyle.values()) {
            for (MoveOrder order : MoveOrder.values()) {
                for (Section section : order.sections(moves(style))) {
                    for (GuideMove move : section.moves()) {
                        List<MoveTrait> signs = order.signsOf(move);
                        assertFalse(signs.contains(section.head()), order + ": " + move.line().id());
                        assertTrue(signs.size() <= MoveOrder.MOST_SIGNS && (!move.isHit() || signs.isEmpty()), order + ": " + move.line().id());
                    }
                }
            }
        }
    }

    /** The headings of the author: from neutral only, in a combo only, or both. */
    @Test
    void theMomentIsWhatItsLinesSay() {
        for (FightingStyle style : FightingStyle.values()) {
            for (GuideMove move : moves(style)) {
                boolean afterAHit = move.lines().stream().anyMatch(line -> line.when().afterAHit());
                boolean fromNeutral = move.lines().stream().anyMatch(line -> !line.when().afterAHit());
                assertEquals(afterAHit && fromNeutral ? MoveTrait.BOTH : afterAHit ? MoveTrait.COMBO : MoveTrait.NEUTRAL, move.moment(), move.line().id());
            }
        }
        assertEquals(MoveTrait.NEUTRAL, move(FightingStyle.STEP_IN, SpecialMove.FINAL_BLOW).moment());
    }

    /** The hint of these two headings says that the move needs a rest. */
    @Test
    void extendersAndCountersAreTheMovesWithACooldown() {
        for (FightingStyle style : FightingStyle.values()) {
            for (GuideMove move : moves(style)) {
                boolean rests = !move.isHit() && SpecialCooldown.rests(move.special());
                assertEquals(rests, move.purpose() == MoveTrait.EXTENDER || move.purpose() == MoveTrait.COUNTER, move.line().id());
            }
        }
    }

    @Test
    void theBlockIsAskedFromTheLastBlowAndTheSetting() {
        for (FightingStyle style : FightingStyle.values()) {
            for (GuideMove move : moves(style)) {
                boolean breaks = !move.isHit() && move.special().hits().getLast().breaksBlockByDefault();
                assertEquals(!breaks, move.block() == MoveTrait.STOPPED, move.line().id());
            }
            assertTrue(GuideMove.of(style, StyleStep.BLACK_FLASH, hit -> false).stream().allMatch(move -> move.block() == MoveTrait.STOPPED), "the setting switches it off");
        }
        assertEquals(MoveTrait.THROUGH, move(FightingStyle.STEP_IN, SpecialMove.FINAL_BLOW).block());
        assertEquals(MoveTrait.BREAKS, move(FightingStyle.STEP_IN, SpecialMove.KNEE_UP).block());
        assertEquals(MoveTrait.STOPPED, move(FightingStyle.STEP_IN, SpecialMove.AIR_KICK).block());
        assertEquals(MoveTrait.BREAKS, move(FightingStyle.FOLDING, SpecialMove.CHASE_HEADBUTT).block(), "whoever blocks it falls");
    }

    /** The Powerhouse is for a crowd and the Brawler for a duel, though his counter meets everybody in front of him. */
    @Test
    void thePowerhouseHasTheMostForACrowdAndTheBrawlerTheLeast() {
        for (FightingStyle style : FightingStyle.values()) {
            assertTrue(forACrowd(style) <= forACrowd(FightingStyle.BRACED), style.name());
            assertTrue(forACrowd(style) >= forACrowd(FightingStyle.STEP_IN), style.name());
        }
        assertTrue(forACrowd(FightingStyle.STEP_IN) < forACrowd(FightingStyle.BRACED));
        assertTrue(move(FightingStyle.STEP_IN, SpecialMove.COUNTER_BARRAGE).crowd());
    }

    private static long forACrowd(FightingStyle style) {
        return moves(style).stream().filter(GuideMove::crowd).count();
    }
}
