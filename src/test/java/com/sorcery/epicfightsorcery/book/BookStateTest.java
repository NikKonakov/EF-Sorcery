package com.sorcery.epicfightsorcery.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import com.sorcery.epicfightsorcery.feat.Feats;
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

    /** What the player's own client would show for this data. */
    private static BookState bookOf(SorceryData data) {
        return BookState.fromView(data.toView(true));
    }

    @Test
    void aNewPlayerSeesAHumanWithEveryFeatHidden() {
        BookState book = bookOf(new SorceryData());

        assertEquals(SorceryPath.HUMAN, book.path());
        assertFalse(book.pathChosen());
        assertFalse(book.isSorcerer());
        assertTrue(book.ceSteps().isEmpty());
        assertEquals(TechniqueStage.NONE, book.stage());
        assertEquals(Feats.ALL.size(), book.feats().size());
        assertEquals(0, book.doneFeatCount());
        assertTrue(book.hasNew(), "a new player gets the \"!\" icon until they open the book once");
    }

    @Test
    void theViewOfAPlayerNothingIsKnownAboutGivesTheSameAsEmpty() {
        BookState book = BookState.fromView(SorceryView.DEFAULT);

        assertEquals(BookState.EMPTY.path(), book.path());
        assertEquals(BookState.EMPTY.pathChosen(), book.pathChosen());
        assertEquals(BookState.EMPTY.ceSteps(), book.ceSteps());
        assertEquals(BookState.EMPTY.stage(), book.stage());
        assertEquals(BookState.EMPTY.hasNew(), book.hasNew());
    }

    @Test
    void anAwakenedSorcererHasReinforcementAndNoStage() {
        SorceryData data = new SorceryData();
        data.awaken();

        BookState book = bookOf(data);

        assertTrue(book.isSorcerer());
        assertEquals(Set.of(CeStep.REINFORCEMENT), book.ceSteps());
        assertEquals(TechniqueStage.NONE, book.stage());
        assertFalse(book.pathChosen(), "awakening is not the book's one-time choice");
    }

    @Test
    void theFeatsTabListsEveryFeatInOrderAndMarksTheDoneOnes() {
        SorceryData data = new SorceryData();
        data.grantFeat(CE_GUARD_FEAT);
        // A feat the book does not list, as the test data of SorceryData.debugFill has. It is not shown.
        data.grantFeat(ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", "debug_feat"));

        BookState book = bookOf(data);

        assertEquals(Feats.ALL.size(), book.feats().size());
        for (int i = 0; i < Feats.ALL.size(); i++) {
            assertEquals(Feats.ALL.get(i).id(), book.feats().get(i).id());
        }
        assertEquals(1, book.doneFeatCount());
        assertTrue(book.feats().get(Feats.ids().indexOf(CE_GUARD_FEAT)).done());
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

    @Test
    void theLadderMarksTheStagesUpToTheCurrentOne() {
        BookState book = new BookState(SorceryPath.SORCERER, false, Set.of(), TechniqueStage.CONTROL, List.of(), false);

        assertFalse(book.hasReached(TechniqueStage.NONE), "the starting stage is never drawn as reached");
        assertTrue(book.hasReached(TechniqueStage.SPARK));
        assertTrue(book.hasReached(TechniqueStage.CONTROL));
        assertFalse(book.hasReached(TechniqueStage.MASTERY));
        assertFalse(book.hasReached(TechniqueStage.MAXIMUM));

        BookState fresh = new BookState(SorceryPath.SORCERER, false, Set.of(), TechniqueStage.NONE, List.of(), false);
        assertFalse(fresh.hasReached(TechniqueStage.SPARK));
    }

    @Test
    void whatOtherPlayersGetCarriesNoProgress() {
        SorceryData data = new SorceryData();
        data.debugFill();

        // toView(false) is what other players' clients receive: no CE steps, no feats, no flags.
        BookState book = BookState.fromView(data.toView(false));

        assertTrue(book.isSorcerer());
        assertTrue(book.ceSteps().isEmpty());
        assertEquals(0, book.doneFeatCount());
        assertFalse(book.pathChosen());
        assertFalse(book.hasNew());
    }

    @Test
    void aSnapshotDoesNotChangeWhenTheSetItWasBuiltFromChanges() {
        Set<CeStep> steps = EnumSet.of(CeStep.REINFORCEMENT);
        BookState book = new BookState(SorceryPath.SORCERER, true, steps, TechniqueStage.NONE, List.of(), false);

        steps.add(CeStep.CE_GUARD);

        assertEquals(Set.of(CeStep.REINFORCEMENT), book.ceSteps());
    }
}
