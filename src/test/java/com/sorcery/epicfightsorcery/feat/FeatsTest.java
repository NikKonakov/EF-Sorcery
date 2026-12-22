package com.sorcery.epicfightsorcery.feat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * The feat registry and the data half of a grant (roadmap step 2.3). The rules that need a
 * running game (Sorcerer only, no creative, the toast) are checked by the GameTest
 * {@code aFeatIsGrantedOnceAndOpensItsStep}.
 */
class FeatsTest {

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", path);
    }

    /** The three feats of the book and the four of the old technique ladder. */
    private static List<Feat> allSeven() {
        List<Feat> all = new java.util.ArrayList<>(Feats.ALL);
        all.addAll(Feats.OLD_TECHNIQUE);
        return all;
    }

    // =====================================================================
    // The list
    // =====================================================================

    @Test
    void theBookListsTheThreeFeatsThatCanBeEarnedInBookOrder() {
        // Plan decision 2.15: the four feats of the old technique ladder cannot be earned in
        // v0.1, so they are not in the list the book's Feats tab is built from.
        assertEquals(List.of(id("ce_guard"), id("ce_rush"), id("black_flash")), Feats.ids());
        assertEquals(3, Feats.ALL.size());
    }

    @Test
    void theFourFeatsOfTheOldTechniqueLadderStayInTheCode() {
        assertEquals(List.of(Feats.SPARK, Feats.CONTROL, Feats.MASTERY, Feats.MAXIMUM), Feats.OLD_TECHNIQUE);
        // The command still finds them, so an old save's feats can be granted and taken back.
        assertEquals(
            List.of(id("ce_guard"), id("ce_rush"), id("black_flash"), id("spark"), id("control"), id("mastery"), id("maximum")),
            Feats.everyId());
        for (Feat old : Feats.OLD_TECHNIQUE) {
            assertEquals(Optional.of(old), Feats.byId(old.id()));
            assertFalse(Feats.ALL.contains(old), old.id() + " must not be shown in the book");
        }
    }

    @Test
    void noTwoFeatsShareAnId() {
        Set<ResourceLocation> seen = new HashSet<>();
        for (ResourceLocation feat : Feats.everyId()) {
            assertTrue(seen.add(feat), feat + " is listed twice");
        }
        assertEquals(7, seen.size());
    }

    @Test
    void aFeatIsFoundByItsId() {
        assertEquals(Optional.of(Feats.CE_GUARD), Feats.byId(id("ce_guard")));
        assertEquals(Optional.of(Feats.MAXIMUM), Feats.byId(id("maximum")));
    }

    @Test
    void anUnknownIdFindsNothing() {
        assertEquals(Optional.empty(), Feats.byId(id("debug_feat")));
        // "ce_guard" typed without the namespace is read as "minecraft:ce_guard".
        assertEquals(Optional.empty(), Feats.byId(ResourceLocation.withDefaultNamespace("ce_guard")));
    }

    @Test
    void everyFeatOpensExactlyOneThing() {
        for (Feat feat : allSeven()) {
            assertTrue(feat.ceStep().isPresent() != feat.stage().isPresent(),
                feat.id() + " must open a CE step or a technique stage, and not both");
        }
    }

    @Test
    void everyCeStepButReinforcementAndEveryStageButNoneHasItsFeat() {
        Set<CeStep> steps = new HashSet<>();
        Set<TechniqueStage> stages = new HashSet<>();
        for (Feat feat : allSeven()) {
            feat.ceStep().ifPresent(steps::add);
            feat.stage().ifPresent(stages::add);
        }
        // Reinforcement comes with awakening, and "no stage yet" is where the ladder starts.
        assertEquals(Set.of(CeStep.CE_GUARD, CeStep.CE_RUSH, CeStep.BLACK_FLASH), steps);
        assertEquals(Set.of(TechniqueStage.SPARK, TechniqueStage.CONTROL, TechniqueStage.MASTERY, TechniqueStage.MAXIMUM), stages);
    }

    @Test
    void theNameKeyIsBuiltFromTheId() {
        assertEquals("feat.epicfight_sorcery.ce_guard", Feats.CE_GUARD.nameKey());
        assertEquals("feat.epicfight_sorcery.ce_guard.desc", Feats.CE_GUARD.descriptionKey());
        assertEquals(Feats.SPARK.nameKey(), Feat.nameKey(id("spark")));
    }

    // =====================================================================
    // Granting, the data half
    // =====================================================================

    @Test
    void aFeatIsGrantedOnce() {
        SorceryData data = new SorceryData();
        assertTrue(Feats.award(data, Feats.CE_GUARD), "the first grant");
        assertFalse(Feats.award(data, Feats.CE_GUARD), "the second grant");
        assertEquals(Set.of(id("ce_guard")), data.getFeats());
    }

    @Test
    void aCeFeatOpensItsCeStep() {
        SorceryData data = new SorceryData();
        data.awaken();
        Feats.award(data, Feats.CE_RUSH);
        assertTrue(data.hasCeStep(CeStep.CE_RUSH));
        assertFalse(data.hasCeStep(CeStep.CE_GUARD), "one feat opens one step");
        assertEquals(TechniqueStage.NONE, data.getTechniqueStage());
    }

    @Test
    void aLadderFeatRaisesTheTechniqueStage() {
        SorceryData data = new SorceryData();
        data.awaken();
        Feats.award(data, Feats.SPARK);
        assertEquals(TechniqueStage.SPARK, data.getTechniqueStage());
        Feats.award(data, Feats.CONTROL);
        assertEquals(TechniqueStage.CONTROL, data.getTechniqueStage());
    }

    @Test
    void aLadderFeatNeverLowersTheTechniqueStage() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setTechniqueStage(TechniqueStage.MASTERY);
        Feats.award(data, Feats.SPARK);
        assertEquals(TechniqueStage.MASTERY, data.getTechniqueStage());
    }

    @Test
    void aFeatRecordedWithoutItsStepOpensTheStepWhenGrantedAgain() {
        // The command of step 1.4 could record a feat without opening anything.
        SorceryData data = new SorceryData();
        data.grantFeat(id("ce_guard"));
        assertFalse(data.hasCeStep(CeStep.CE_GUARD));

        assertFalse(Feats.award(data, Feats.CE_GUARD), "the feat is not new");
        assertTrue(data.hasCeStep(CeStep.CE_GUARD), "but its step is open now");
    }

    @Test
    void aNewFeatSetsTheBooksUnseenMark() {
        SorceryData data = new SorceryData();
        data.markBookSeen();
        Feats.award(data, Feats.BLACK_FLASH);
        assertTrue(data.hasUnseenProgress());
    }
}
