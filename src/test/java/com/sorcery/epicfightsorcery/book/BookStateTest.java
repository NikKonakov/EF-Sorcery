package com.sorcery.epicfightsorcery.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.feat.Feat;
import com.sorcery.epicfightsorcery.feat.Feats;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * The book shows what the player data says. These tests build the book's snapshot from real
 * player data, the same way the game does: data, then the view sent to the client, then the book.
 */
class BookStateTest {

    private static final ResourceLocation CE_GUARD_FEAT =
        ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", "ce_guard");

    /**
     * What the Feats tab lists, in its order: only CE Guard for now. The feats of CE Rush and Black
     * Flash wait for their moves, and the four feats of the old technique ladder left the book
     * with the style ladder (build plan decision 2.15); they stay in the code.
     */
    private static final List<ResourceLocation> LISTED = Stream.of(Feats.CE_GUARD).map(Feat::id).toList();

    @Test
    void theFeatsOfTheOldTechniqueLadderAreNotListedInTheBook() {
        List<ResourceLocation> listed = bookOf(new SorceryData()).feats().stream().map(BookFeat::id).toList();
        for (Feat old : Feats.OLD_TECHNIQUE) {
            assertFalse(listed.contains(old.id()), old.id() + " is listed on the Feats tab");
        }
        // Not even for a player who was granted one of them, for example by a command.
        SorceryData data = new SorceryData();
        data.awaken();
        Feats.award(data, Feats.SPARK);
        assertEquals(LISTED, bookOf(data).feats().stream().map(BookFeat::id).toList());
    }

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
    void aNewPlayerSeesAHumanWithEveryFeatHidden() {
        BookState book = bookOf(new SorceryData());

        assertEquals(SorceryPath.HUMAN, book.path());
        assertFalse(book.pathChosen());
        assertFalse(book.isSorcerer());
        assertTrue(book.ceSteps().isEmpty());
        assertEquals(LISTED.size(), book.feats().size());
        assertEquals(0, book.doneFeatCount());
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
    void theFeatsTabListsTheFeatsInOrderAndMarksTheDoneOnes() {
        SorceryData data = new SorceryData();
        data.grantFeat(CE_GUARD_FEAT);
        // A feat the book does not list, as the test data of SorceryData.debugFill has. It is not shown.
        data.grantFeat(ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", "debug_feat"));

        BookState book = bookOf(data);

        assertEquals(LISTED, book.feats().stream().map(BookFeat::id).toList());
        assertEquals(1, book.doneFeatCount());
        assertTrue(book.feats().get(LISTED.indexOf(CE_GUARD_FEAT)).done());
    }

    /** CE Rush and Black Flash are not in the game yet. An operator's command can still give their feats. */
    @Test
    void aFeatForAMoveThatIsNotBuiltIsNeitherListedNorCounted() {
        SorceryData data = new SorceryData();
        data.awaken();
        Feats.award(data, Feats.CE_RUSH);
        Feats.award(data, Feats.BLACK_FLASH);

        BookState book = bookOf(data);

        assertEquals(LISTED, book.feats().stream().map(BookFeat::id).toList());
        assertEquals(0, book.doneFeatCount());
        assertTrue(data.getFeats().contains(Feats.CE_RUSH.id()), "the saved data keeps it");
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
        assertEquals(0, book.doneFeatCount());
        assertFalse(book.pathChosen());
        assertFalse(book.hasNew());
    }

    @Test
    void aSnapshotDoesNotChangeWhenTheSetItWasBuiltFromChanges() {
        Set<CeStep> steps = EnumSet.of(CeStep.REINFORCEMENT);
        BookState book = new BookState(SorceryPath.SORCERER, true, steps, StyleProgress.EMPTY, FightingStyle.DEFAULT, List.of(), false, false);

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
}
