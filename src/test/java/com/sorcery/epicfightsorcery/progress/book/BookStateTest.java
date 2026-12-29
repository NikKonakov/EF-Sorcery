package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.feat.Feats;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * The book shows what the player data says. These tests build the book's snapshot from real
 * player data, the same way the game does: data, then the view sent to the client, then the book.
 */
class BookStateTest {

    private static final ResourceLocation CE_GUARD_FEAT =
        ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", "ce_guard");

    @Test
    void theStepRhythmCallsUntilAStyleIsChosen() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setStyleStep(StyleStep.ECHO);
        assertFalse(bookOf(data).styleCalls());
        data.setStyleStep(StyleStep.RHYTHM);
        assertTrue(bookOf(data).styleCalls());
        // The test command changes the style, and that is not the player's choice.
        data.setFightingStyle(FightingStyle.BRACED);
        assertTrue(bookOf(data).styleCalls());
        data.setStyleChosen(true);
        assertFalse(bookOf(data).styleCalls());
        assertTrue(bookOf(data).style().chosen());
        data.setStyleStep(StyleStep.MASTERY);
        assertFalse(bookOf(data).styleCalls());
    }

    /** What the player's own client would show for this data. */
    private static BookState bookOf(SorceryData data) {
        return BookState.fromView(data.toView());
    }

    @Test
    void aNewPlayerSeesAHumanWhoHasDoneNothing() {
        BookState book = bookOf(new SorceryData());

        assertEquals(SorceryPath.HUMAN, book.path());
        assertFalse(book.pathChosen());
        assertFalse(book.isSorcerer());
        assertTrue(book.ceSteps().isEmpty());
        assertFalse(book.relicEaten());
        assertTrue(book.hasNew(), "a new player gets the \"!\" icon until they open the book once");
    }

    @Test
    void theBookOfAPlayerNothingIsKnownAboutHasNoStyleNumbers() {
        assertEquals(StyleProgress.EMPTY, BookState.fromView(SorceryView.DEFAULT).style());
        assertEquals(StyleProgress.EMPTY, BookState.EMPTY.style());
        // What other players' clients get has no progress part, so no numbers either.
        SorceryData echo = new SorceryData();
        echo.awaken();
        echo.setStyleStep(StyleStep.ECHO);
        echo.setStyleCount(3);
        assertEquals(StyleProgress.EMPTY, BookState.fromView(echo.toUpdate().forWatchers()).style());
    }

    @Test
    void theBookShowsTheStepAndTheNumbersOfTheNextGoalTheServerSent() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setStyleStep(StyleStep.ECHO);
        data.setStyleCount(4);
        data.setStyleCombatTicks(StyleStep.ECHO, 12 * 60 * 20);
        // goal 6, 60 combat minutes, and the goals of the later steps stay hidden.
        BookState book = BookState.fromView(data.toView(6, 60, false));
        assertEquals(new StyleProgress(1, 4, 6, 12, 60, false, false), book.style());
        assertTrue(BookState.fromView(data.toView(6, 60, true)).style().showAll());
    }

    @Test
    void theBookKnowsHowManyKillsEachSpecialStillNeeds() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setStyleStep(StyleStep.ECHO);
        BookState book = BookState.fromView(data.toView(6, 60, false, List.of(
            new SorceryView.SpecialCount(SpecialMove.AXE_KICK.id(), 1, 3),
            new SorceryView.SpecialCount("a_special_of_a_newer_server", 0, 3),
            new SorceryView.SpecialCount(SpecialMove.BACK_KICK.id(), 3, 3))));

        assertEquals(List.of(new StyleProgress.SpecialGoal(SpecialMove.AXE_KICK, 1, 3), new StyleProgress.SpecialGoal(SpecialMove.BACK_KICK, 3, 3)),
            book.style().specials());
        assertEquals(2, book.style().specials().get(0).left());
        assertEquals(0, book.style().specials().get(1).left());
        assertTrue(BookState.fromView(data.toView(6, 60, false)).style().specials().isEmpty());
    }

    @Test
    void theViewOfAPlayerNothingIsKnownAboutGivesTheSameAsEmpty() {
        BookState book = BookState.fromView(SorceryView.DEFAULT);

        assertEquals(BookState.EMPTY.path(), book.path());
        assertEquals(BookState.EMPTY.pathChosen(), book.pathChosen());
        assertEquals(BookState.EMPTY.ceSteps(), book.ceSteps());
        assertEquals(BookState.EMPTY.hasNew(), book.hasNew());
    }

    @Test
    void anAwakenedSorcererHasReinforcement() {
        SorceryData data = new SorceryData();
        data.awaken();

        BookState book = bookOf(data);

        assertTrue(book.isSorcerer());
        assertEquals(Set.of(CeStep.REINFORCEMENT), book.ceSteps());
        assertFalse(book.pathChosen(), "awakening is not the book's one-time choice");
    }

    @Test
    void theBookKnowsThatTheRelicWasEaten() {
        SorceryData data = new SorceryData();
        data.setRelicEaten(true);
        assertTrue(bookOf(data).relicEaten());
    }

    @Test
    void newProgressShowsTheBadgeUntilTheBookIsOpened() {
        SorceryData data = new SorceryData();
        data.markBookSeen();
        assertFalse(bookOf(data).hasNew());

        data.grantFeat(CE_GUARD_FEAT);
        assertTrue(bookOf(data).hasNew());

        data.markBookSeen();
        assertFalse(bookOf(data).hasNew());
    }

    /** The book shows the awakening once: at the first opening after it, whatever else has happened by then. */
    @Test
    void theAwakeningIsNewUntilTheBookIsOpened() {
        SorceryData data = new SorceryData();
        data.setPathChosen(true); // chose Human, and ate a relic later
        assertFalse(bookOf(data).awakeningUnseen());

        data.awaken();
        data.grantFeat(CE_GUARD_FEAT);
        assertTrue(bookOf(data).awakeningUnseen());

        data.markBookSeen();
        data.grantFeat(Feats.SPARK.id());
        data.awaken(); // nothing changes for a player who is a Sorcerer already
        assertFalse(bookOf(data).awakeningUnseen());
    }

    @Test
    void whatOtherPlayersGetCarriesNoProgress() {
        SorceryData data = new SorceryData();
        data.debugFill();

        // toUpdate().forWatchers() is what other players' clients receive: no CE steps, no feats, no flags.
        BookState book = BookState.fromView(data.toUpdate().forWatchers());

        assertTrue(book.isSorcerer());
        assertTrue(book.ceSteps().isEmpty());
        assertFalse(book.relicEaten());
        assertFalse(book.pathChosen());
        assertFalse(book.hasNew());
    }

    @Test
    void aSnapshotDoesNotChangeWhenTheSetItWasBuiltFromChanges() {
        Set<CeStep> steps = EnumSet.of(CeStep.REINFORCEMENT);
        BookState book = new BookState(SorceryPath.SORCERER, true, steps, StyleProgress.EMPTY, FightingStyle.DEFAULT,
            false, false, false);

        steps.add(CeStep.CE_GUARD);

        assertEquals(Set.of(CeStep.REINFORCEMENT), book.ceSteps());
    }

    /** The guide to the moves shows this style, so a change of style has to reach the open book. */
    @Test
    void theBookKnowsTheFightingStyle() {
        assertEquals(FightingStyle.DEFAULT, BookState.EMPTY.fightingStyle());
        SorceryData data = new SorceryData();
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            BookState book = BookState.fromView(data.toView());
            assertEquals(style, book.fightingStyle());
            // An open book redraws its page when the snapshot is no longer equal to the one it shows.
            data.setFightingStyle(FightingStyle.values()[(style.ordinal() + 1) % FightingStyle.values().length]);
            assertNotEquals(book, BookState.fromView(data.toView()));
        }
    }

    /** A newer server may know more steps than this client. */
    @Test
    void aStepBeyondTheLastIsTheLast() {
        StyleStep[] steps = StyleStep.values();
        for (int step = 0; step <= steps.length + 1; step++) {
            BookState book = new BookState(SorceryPath.SORCERER, true, Set.of(), new StyleProgress(step, 0, 0, 0, 0, false, false),
                FightingStyle.DEFAULT, false, false, false);
            assertEquals(steps[Math.min(step, steps.length - 1)], book.styleStep());
        }
    }
}
