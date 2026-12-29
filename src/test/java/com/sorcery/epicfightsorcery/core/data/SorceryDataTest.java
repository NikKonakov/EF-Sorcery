package com.sorcery.epicfightsorcery.core.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import com.sorcery.epicfightsorcery.progress.tree.PointWell;
import com.sorcery.epicfightsorcery.progress.tree.SkillNode;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import com.sorcery.epicfightsorcery.progress.tree.SkillVariation;
import org.junit.jupiter.api.Test;

/**
 * Tests for the player data store. They run without starting the game.
 * <p>
 * The first group guards the three player-data bugs of the 2025 version that AGENTS.md lists:
 * a value saved under one key and loaded from another, a field that was not copied on respawn,
 * and (by design, not by a test here) timers on the wrong tick.
 * <p>
 * Some tests look at the private fields of {@link SorceryData} through reflection. That way a
 * field added later is checked too, without anyone having to remember to extend the test.
 */
class SorceryDataTest {

    /** Only tracks "changed since the last sync". It is no state of the player. */
    private static final Set<String> NOT_STATE = Set.of("progressDirty");

    private static final ResourceLocation FEAT = ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", "test_feat");

    // ---------------------------------------------------------------
    // Saving and loading
    // ---------------------------------------------------------------

    @Test
    void debugFillChangesEveryField() throws Exception {
        SorceryData fresh = new SorceryData();
        SorceryData filled = new SorceryData();
        filled.debugFill();

        for (Field field : stateFields()) {
            assertNotEquals(field.get(fresh), field.get(filled),
                "debugFill() leaves the field '" + field.getName() + "' at its default. Set it there, "
                    + "or the save test cannot tell whether the field is saved.");
        }
    }

    @Test
    void everyFieldSurvivesSaveAndLoad() throws Exception {
        SorceryData original = new SorceryData();
        original.debugFill();

        SorceryData loaded = saveAndLoad(original);

        for (Field field : stateFields()) {
            assertEquals(field.get(original), field.get(loaded),
                "The field '" + field.getName() + "' did not come back from the save. Add it to "
                    + "SorceryData.CODEC and to the constructor the codec uses.");
        }
    }

    @Test
    void aNewPlayerLoadsAsANewPlayer() throws Exception {
        SorceryData loaded = saveAndLoad(new SorceryData());
        SorceryData fresh = new SorceryData();

        for (Field field : stateFields()) {
            assertEquals(field.get(fresh), field.get(loaded), "field '" + field.getName() + "'");
        }
    }

    @Test
    void anEmptySaveLoadsAsANewPlayer() {
        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();

        assertEquals(SorceryPath.HUMAN, loaded.getPath());
        assertEquals(0.0F, loaded.getCursedEnergy());
        assertEquals(TechniqueStage.NONE, loaded.getTechniqueStage());
        assertTrue(loaded.getFeats().isEmpty());
    }

    @Test
    void aSaveFromBeforeTheRenameKeepsItsFocus() {
        // Focus was called Buffer and saved under "buffer" until December 2026.
        JsonObject oldSave = new JsonObject();
        oldSave.addProperty("path", "sorcerer");
        oldSave.addProperty("buffer", 0.75F);

        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, oldSave).getOrThrow();

        assertEquals(0.75F, loaded.getFocus());
    }

    @Test
    void theNewKeyWinsOverTheOldOneAndTheOldOneIsNotWrittenAgain() {
        JsonObject save = new JsonObject();
        save.addProperty("buffer", 0.75F);
        save.addProperty("focus", 0.25F);

        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow();
        JsonObject written = SorceryData.CODEC.encodeStart(JsonOps.INSTANCE, loaded).getOrThrow().getAsJsonObject();

        assertEquals(0.25F, loaded.getFocus());
        assertTrue(written.has("focus"), "Focus is saved under the key 'focus'");
        assertFalse(written.has("buffer"), "the old key 'buffer' is only read, never written");
    }

    @Test
    void aBrokenOldKeyDoesNotLockThePlayerOut() {
        JsonObject save = new JsonObject();
        save.addProperty("buffer", "not a number");

        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow();

        assertEquals(0.0F, loaded.getFocus());
    }

    @Test
    void brokenValuesInASaveFallBackInsteadOfFailing() {
        JsonObject save = new JsonObject();
        save.addProperty("path", "a_path_from_the_future");
        save.addProperty("cursed_energy", "not a number");
        save.addProperty("technique_stage", "a_stage_from_the_future");
        save.addProperty("focus", 7.5F);
        save.addProperty("flow", -3.0F);
        save.addProperty("zone_chains", 3);

        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow();

        assertEquals(SorceryPath.HUMAN, loaded.getPath());
        assertEquals(0.0F, loaded.getCursedEnergy());
        assertEquals(TechniqueStage.NONE, loaded.getTechniqueStage());
        assertEquals(1.0F, loaded.getFocus(), "a meter above 100% is cut to 100%");
        assertEquals(0.0F, loaded.getFlow(), "a meter below 0% is raised to 0%");
        assertEquals(0, loaded.getZoneChains(), "chains without a running Zone make no sense");
    }

    // ---------------------------------------------------------------
    // The style ladder in the save
    // ---------------------------------------------------------------

    @Test
    void aSaveFromBeforeTheStyleLadderStartsAtLagOrAtEcho() {
        // Plan rule: Control or higher becomes Echo, everything earlier becomes Lag.
        for (TechniqueStage stage : TechniqueStage.values()) {
            JsonObject oldSave = new JsonObject();
            oldSave.addProperty("path", "sorcerer");
            oldSave.addProperty("technique_stage", stage.id());
            oldSave.addProperty("technique_kills", 3);

            SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, oldSave).getOrThrow();

            StyleStep expected = stage.isAtLeast(TechniqueStage.CONTROL) ? StyleStep.ECHO : StyleStep.LAG;
            assertEquals(expected, loaded.getStyleStep(), "old stage " + stage.id());
            assertEquals(0, loaded.getStyleCount(), "the old kill counter is not the new one");
            assertEquals(stage, loaded.getTechniqueStage(), "the old stage still loads");
            assertEquals(3, loaded.getTechniqueKills(), "and so does its counter");
        }
    }

    @Test
    void aSavedStepWinsOverTheOldStage() {
        JsonObject save = new JsonObject();
        save.addProperty("technique_stage", "control");
        save.addProperty("style_step", "lag");

        assertEquals(StyleStep.LAG, SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow().getStyleStep());
    }

    @Test
    void theStepIsAlwaysWrittenSoTheOldStageIsAskedOnlyOnce() {
        JsonObject oldSave = new JsonObject();
        oldSave.addProperty("technique_stage", "control");
        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, oldSave).getOrThrow();
        // The player loses the step again by a command; the next load must not lift it back to Echo.
        loaded.setStyleStep(StyleStep.LAG);

        JsonObject written = SorceryData.CODEC.encodeStart(JsonOps.INSTANCE, loaded).getOrThrow().getAsJsonObject();

        assertEquals("lag", written.get("style_step").getAsString());
        assertEquals(StyleStep.LAG, SorceryData.CODEC.parse(JsonOps.INSTANCE, written).getOrThrow().getStyleStep());
    }

    @Test
    void brokenStyleValuesInASaveFallBackInsteadOfFailing() {
        JsonObject save = new JsonObject();
        save.addProperty("style_step", "a_step_from_the_future");
        save.addProperty("style_count", -4);
        JsonObject ticks = new JsonObject();
        ticks.addProperty("a_step_from_the_future", 500);
        ticks.addProperty("echo", -20);
        ticks.addProperty("lag", 1200);
        save.add("style_combat_ticks", ticks);

        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow();

        assertEquals(StyleStep.LAG, loaded.getStyleStep());
        assertEquals(0, loaded.getStyleCount());
        assertEquals(1200, loaded.getStyleCombatTicks(StyleStep.LAG));
        assertEquals(0, loaded.getStyleCombatTicks(StyleStep.ECHO));

        JsonObject garbage = new JsonObject();
        garbage.addProperty("style_step", 7);
        garbage.addProperty("style_count", "many");
        garbage.addProperty("style_combat_ticks", "long");
        assertEquals(StyleStep.LAG, SorceryData.CODEC.parse(JsonOps.INSTANCE, garbage).getOrThrow().getStyleStep());
    }

    @Test
    void loadedDataDoesNotAskForASync() {
        SorceryData original = new SorceryData();
        original.debugFill();

        assertFalse(saveAndLoad(original).needsProgressSync(), "login sends the data anyway; loading must not send it twice");
    }

    // ---------------------------------------------------------------
    // Death
    // ---------------------------------------------------------------

    @Test
    void deathClearsTheMetersAndKeepsProgress() {
        SorceryData data = new SorceryData();
        data.debugFill();

        // What NeoForge does on respawn: copy through the codec, then our Clone handler clears.
        SorceryData afterDeath = saveAndLoad(data);
        afterDeath.clearOnDeath();

        assertEquals(0.0F, afterDeath.getFocus());
        assertEquals(0.0F, afterDeath.getFlow());
        assertFalse(afterDeath.isInZone());
        assertEquals(0, afterDeath.getZoneTicksLeft());
        assertEquals(0, afterDeath.getZoneChains());

        assertEquals(SorceryPath.SORCERER, afterDeath.getPath(), "a Sorcerer stays a Sorcerer after death");
        assertEquals(data.getCursedEnergy(), afterDeath.getCursedEnergy());
        assertEquals(data.hasEatenRelic(), afterDeath.hasEatenRelic());
        assertEquals(data.hasChosenPath(), afterDeath.hasChosenPath());
        assertEquals(data.getCeSteps(), afterDeath.getCeSteps());
        assertEquals(data.getTechniqueStage(), afterDeath.getTechniqueStage());
        assertEquals(data.getFeats(), afterDeath.getFeats());
        assertEquals(data.hasUnseenProgress(), afterDeath.hasUnseenProgress());
        for (TechniqueStage stage : TechniqueStage.values()) {
            assertEquals(data.getCombatTicks(stage), afterDeath.getCombatTicks(stage), "combat time in " + stage.id());
        }
    }

    // ---------------------------------------------------------------
    // Rules of the setters
    // ---------------------------------------------------------------

    @Test
    void aNewPlayerIsAHumanWithNothing() {
        SorceryData data = new SorceryData();

        assertEquals(SorceryPath.HUMAN, data.getPath());
        assertFalse(data.isSorcerer());
        assertFalse(data.usesDivergentFist());
        assertEquals(0.0F, data.getCursedEnergy());
        assertFalse(data.hasEatenRelic());
        assertTrue(data.getCeSteps().isEmpty());
        assertEquals(TechniqueStage.NONE, data.getTechniqueStage());
        assertTrue(data.getFeats().isEmpty());
        assertTrue(data.hasUnseenProgress(), "the book has not been opened yet");
        assertFalse(data.needsProgressSync());
    }

    @Test
    void onlyTheFirstAwakeningSaysThatHeBecameASorcerer() {
        SorceryData data = new SorceryData();
        assertTrue(data.awaken(), "a Human who awakens becomes a Sorcerer by it");
        assertFalse(data.awaken(), "a Sorcerer who is awakened again was one already: no second first Focus");
    }

    @Test
    void theFirstFocusIsFullAndAGiftUntilAnyOfItIsGone() {
        SorceryData data = new SorceryData();
        data.awaken();
        assertFalse(data.hasFocusGift(), "awakening alone gives no Focus: who calls it gives the gift");

        data.giveFirstFocus();
        assertEquals(1.0F, data.getFocus());
        assertTrue(data.hasFocusGift());

        // A relog: the gift is saved, or the bar would drain after it.
        SorceryData loaded = saveAndLoad(data);
        assertTrue(loaded.hasFocusGift());
        assertEquals(1.0F, loaded.getFocus());

        // Setting it to what it is takes nothing away.
        loaded.setFocus(1.0F);
        assertTrue(loaded.hasFocusGift());
        // A blow took a part of it: from now on it is a Focus like every other, also when it is full again.
        loaded.setFocus(0.5F);
        assertFalse(loaded.hasFocusGift());
        loaded.setFocus(1.0F);
        assertFalse(loaded.hasFocusGift());
    }

    @Test
    void deathEndsTheGiftAndKeepsWhatHeKnowsOfTheKey() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.giveFirstFocus();
        data.setKnowsEnergyKey(true);

        SorceryData afterDeath = saveAndLoad(data);
        afterDeath.clearOnDeath();

        assertEquals(0.0F, afterDeath.getFocus());
        assertFalse(afterDeath.hasFocusGift(), "the Focus is empty after a death, and nothing is left to keep from draining");
        assertTrue(afterDeath.knowsEnergyKey(), "he does not forget the key by dying");

        afterDeath.reset();
        assertFalse(afterDeath.knowsEnergyKey(), "a reset is a brand new player");
    }

    @Test
    void awakeningGivesThePathAndReinforcementButNoStage() {
        SorceryData data = new SorceryData();

        data.awaken();

        assertTrue(data.isSorcerer());
        assertTrue(data.usesDivergentFist());
        assertTrue(data.hasCeStep(CeStep.REINFORCEMENT));
        assertFalse(data.hasChosenPath(), "awakening is not the book's path choice");
        assertEquals(1, data.getCeSteps().size());
        assertEquals(TechniqueStage.NONE, data.getTechniqueStage());
    }

    @Test
    void aFeatIsGrantedOnlyOnce() {
        SorceryData data = new SorceryData();

        assertFalse(data.hasFeat(FEAT));
        assertTrue(data.grantFeat(FEAT), "the first grant reports true");
        assertFalse(data.grantFeat(FEAT), "the second grant reports false");
        assertEquals(1, data.getFeats().size());
        assertTrue(data.hasFeat(FEAT));
    }

    @Test
    void aCeStepIsUnlockedOnlyOnce() {
        SorceryData data = new SorceryData();

        assertTrue(data.unlockCeStep(CeStep.CE_GUARD));
        assertFalse(data.unlockCeStep(CeStep.CE_GUARD));
    }

    @Test
    void metersStayBetweenZeroAndOne() {
        SorceryData data = new SorceryData();

        data.setFocus(5.0F);
        data.setFlow(-1.0F);

        assertEquals(1.0F, data.getFocus());
        assertEquals(0.0F, data.getFlow());

        data.setFlow(Float.NaN);
        assertEquals(0.0F, data.getFlow());
    }

    @Test
    void theMetersKeepWhatTheyAreGiven() {
        SorceryData data = new SorceryData();

        data.setFlow(0.25F);
        data.setZone(40, 2);

        assertEquals(0.25F, data.getFlow());
        assertEquals(40, data.getZoneTicksLeft());
    }

    @Test
    void cursedEnergyIsNeverNegative() {
        SorceryData data = new SorceryData();

        data.setCursedEnergy(-10.0F);

        assertEquals(0.0F, data.getCursedEnergy());
    }

    @Test
    void endingTheZoneAlsoResetsItsChains() {
        SorceryData data = new SorceryData();
        data.setZone(144, 3);
        assertTrue(data.isInZone());
        assertEquals(3, data.getZoneChains());

        data.setZone(0, 3);

        assertFalse(data.isInZone());
        assertEquals(0, data.getZoneChains());
    }

    @Test
    void combatTimeAddsUpPerStage() {
        SorceryData data = new SorceryData();

        data.addCombatTicks(TechniqueStage.SPARK, 600);
        data.addCombatTicks(TechniqueStage.SPARK, 600);

        assertEquals(1200, data.getCombatTicks(TechniqueStage.SPARK));
        assertEquals(1.0F, data.getCombatMinutes(TechniqueStage.SPARK));
        assertEquals(0, data.getCombatTicks(TechniqueStage.CONTROL), "other stages are not touched");
    }

    // ---------------------------------------------------------------
    // The style ladder
    // ---------------------------------------------------------------

    @Test
    void aNewStepStartsItsCounterFromZeroAndIsNewInTheBook() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.markBookSeen();
        data.setStyleCount(4);
        data.clearSyncFlags();

        data.setStyleStep(StyleStep.ECHO);

        assertEquals(StyleStep.ECHO, data.getStyleStep());
        assertEquals(0, data.getStyleCount(), "each goal counts only while it is the next one");
        assertTrue(data.hasUnseenProgress());
        assertEquals(StyleStep.ECHO, data.toUpdate().forWatchers().styleStep(), "everyone who sees the player is told the step");
        assertTrue(data.needsProgressSync());
    }

    @Test
    void goingDownAStepIsNotNewInTheBook() {
        SorceryData data = new SorceryData();
        data.setStyleStep(StyleStep.RHYTHM);
        data.markBookSeen();

        data.setStyleStep(StyleStep.LAG);

        assertFalse(data.hasUnseenProgress());
    }

    @Test
    void theCounterIsToldToTheOwnClientOnly() {
        SorceryData data = new SorceryData();
        data.clearSyncFlags();

        data.setStyleCount(2);

        assertTrue(data.needsProgressSync());
        assertEquals(new SorceryData().toUpdate().forWatchers(), data.toUpdate().forWatchers(), "other players are not told how far someone is");
        assertEquals(2, data.toView(5, 60, false).progress().orElseThrow().style().count());

        data.clearSyncFlags();
        data.setStyleCount(2);
        assertFalse(data.needsProgressSync(), "the same number again is no news");
        data.setStyleCount(-3);
        assertEquals(0, data.getStyleCount());
    }

    @Test
    void combatTimeOfTheStyleAddsUpPerStepAndIsToldByTheMinute() {
        SorceryData data = new SorceryData();
        data.clearSyncFlags();

        data.addStyleCombatTicks(StyleStep.LAG, 600);
        assertFalse(data.needsProgressSync(), "half a minute is not shown yet");
        data.addStyleCombatTicks(StyleStep.LAG, 600);
        assertTrue(data.needsProgressSync(), "a full minute at the step the player is on is shown");

        assertEquals(1200, data.getStyleCombatTicks(StyleStep.LAG));
        assertEquals(1.0F, data.getStyleCombatMinutes(StyleStep.LAG));
        assertEquals(0, data.getStyleCombatTicks(StyleStep.ECHO), "other steps are not touched");
        assertEquals(0, data.getCombatTicks(TechniqueStage.NONE), "and neither is the clock of the old ladder");

        data.clearSyncFlags();
        data.addStyleCombatTicks(StyleStep.LAG, 600);
        assertFalse(data.needsProgressSync(), "one minute and a half is still one minute");

        data.addStyleCombatTicks(StyleStep.ECHO, 5 * SorceryData.TICKS_PER_MINUTE);
        assertFalse(data.needsProgressSync(), "time at another step than the player's is not shown");
    }

    @Test
    void theViewCarriesTheStepForEveryoneAndTheNextGoalForTheOwnClient() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setStyleStep(StyleStep.ECHO);
        data.setStyleCount(3);
        data.setStyleCombatTicks(StyleStep.ECHO, 12 * SorceryData.TICKS_PER_MINUTE + 700);
        data.setStyleCombatTicks(StyleStep.LAG, 44 * SorceryData.TICKS_PER_MINUTE);

        SorceryView forSelf = data.toView(6, 60, false);
        SorceryView forOthers = data.toUpdate().forWatchers();

        assertEquals(StyleStep.ECHO, forSelf.styleStep());
        assertEquals(StyleStep.ECHO, forOthers.styleStep());
        assertEquals(new SorceryView.Style(3, 6, 12, 60, false, false), forSelf.progress().orElseThrow().style(),
            "the minutes are those of the step the player is on, rounded down");
        assertTrue(forOthers.progress().isEmpty());
        // The short form, for code that does not show the ladder: no goals.
        assertEquals(new SorceryView.Style(3, 0, 12, 0, false, false), data.toView().progress().orElseThrow().style());
    }

    @Test
    void theKillsWithEachSpecialAreSavedAndANewStepForgetsThem() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setStyleStep(StyleStep.ECHO);
        data.clearSyncFlags();
        data.addSpecialKill("flying_kick");
        data.addSpecialKill("flying_kick");
        data.addSpecialKill("axe_kick");
        assertTrue(data.needsProgressSync(), "the book shows the kills grow, so the client has to be told");

        SorceryData loaded = saveAndLoad(data);
        assertEquals(StyleStep.ECHO, loaded.getStyleStep());
        assertEquals(Map.of("flying_kick", 2, "axe_kick", 1), loaded.getSpecialKills());
        loaded.clearOnDeath();
        assertEquals(Map.of("flying_kick", 2, "axe_kick", 1), loaded.getSpecialKills(), "a death takes no kill away");

        loaded.setStyleStep(StyleStep.RHYTHM);
        assertTrue(loaded.getSpecialKills().isEmpty(), "the step they were for is open: the next goal starts from nothing");
    }

    @Test
    void aSaveFromBeforeTheKillsWithSpecialsKeepsItsStep() {
        for (StyleStep step : StyleStep.values()) {
            JsonObject save = new JsonObject();
            save.addProperty("style_step", step.id());
            // At Echo this used to be the hits of a clean series.
            save.addProperty("style_count", 4);

            SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow();

            assertEquals(step, loaded.getStyleStep(), "nobody loses a step");
            assertTrue(loaded.getSpecialKills().isEmpty(), step.id());
            assertEquals(step == StyleStep.ECHO ? 0 : 4, loaded.getStyleCount(), step.id() + ": at Echo the count is the sum of the kills");
        }

        JsonObject strange = new JsonObject();
        strange.addProperty("style_step", "echo");
        JsonObject kills = new JsonObject();
        kills.addProperty("axe_kick", -3);
        kills.addProperty("return_blow", 2);
        strange.add("special_kills", kills);
        assertEquals(Map.of("return_blow", 2), SorceryData.CODEC.parse(JsonOps.INSTANCE, strange).getOrThrow().getSpecialKills());

        JsonObject garbage = new JsonObject();
        garbage.addProperty("style_step", "echo");
        garbage.addProperty("special_kills", "many");
        SorceryData fromGarbage = SorceryData.CODEC.parse(JsonOps.INSTANCE, garbage).getOrThrow();
        assertEquals(StyleStep.ECHO, fromGarbage.getStyleStep());
        assertTrue(fromGarbage.getSpecialKills().isEmpty());
    }

    @Test
    void theStyleLadderIsProgressAndSurvivesDeath() {
        SorceryData data = new SorceryData();
        data.debugFill();

        SorceryData afterDeath = saveAndLoad(data);
        afterDeath.clearOnDeath();

        assertEquals(StyleStep.RHYTHM, afterDeath.getStyleStep());
        assertEquals(4, afterDeath.getStyleCount());
        for (StyleStep step : StyleStep.values()) {
            assertEquals(data.getStyleCombatTicks(step), afterDeath.getStyleCombatTicks(step), step.id());
        }
    }

    @Test
    void killsByTheTechniqueAreProgressAndStayHidden() {
        SorceryData data = new SorceryData();
        data.clearSyncFlags();

        data.setTechniqueKills(4);
        assertEquals(4, data.getTechniqueKills());
        assertFalse(data.needsProgressSync());
        assertEquals(new SorceryData().toView(), data.toView(), "the kill count is hidden from clients, like combat time");

        data.clearOnDeath();
        assertEquals(4, data.getTechniqueKills(), "death keeps all progress");

        data.setTechniqueKills(-2);
        assertEquals(0, data.getTechniqueKills(), "a count is never negative");
    }

    @Test
    void theFightingStyleIsSavedKeptOnDeathAndShownToEveryone() {
        SorceryData data = new SorceryData();
        assertEquals(FightingStyle.DEFAULT, data.getFightingStyle(), "a new player has the default style");
        data.clearSyncFlags();

        data.setFightingStyle(FightingStyle.STEP_IN);
        assertFalse(data.needsProgressSync());
        assertEquals(FightingStyle.STEP_IN, data.toUpdate().forWatchers().fightingStyle(), "other players see the moves, so every watcher is told");

        data.clearOnDeath();
        assertEquals(FightingStyle.STEP_IN, data.getFightingStyle(), "death keeps the style");
        assertEquals(FightingStyle.STEP_IN, saveAndLoad(data).getFightingStyle());
    }

    @Test
    void theChoiceOfAStyleIsSavedKeptOnDeathAndToldToTheOwnClientOnly() {
        SorceryData data = new SorceryData();
        data.setStyleStep(StyleStep.RHYTHM);
        assertFalse(data.isStyleChosen());
        data.clearSyncFlags();

        data.setStyleChosen(true);
        assertTrue(data.needsProgressSync());
        assertTrue(data.toUpdate().progress().isEmpty(), "nobody else is told");
        assertTrue(data.toView().progress().get().style().chosen());

        data.clearOnDeath();
        assertTrue(data.isStyleChosen());
        assertTrue(saveAndLoad(data).isStyleChosen());
        assertFalse(saveAndLoad(new SorceryData()).isStyleChosen());
    }

    @Test
    void belowRhythmTheChoiceIsOpenAgain() {
        SorceryData data = new SorceryData();
        data.setStyleStep(StyleStep.RHYTHM);
        data.setStyleChosen(true);
        data.setStyleStep(StyleStep.MASTERY);
        assertTrue(data.isStyleChosen());
        data.setStyleStep(StyleStep.RHYTHM);
        assertTrue(data.isStyleChosen());
        data.setStyleStep(StyleStep.ECHO);
        assertFalse(data.isStyleChosen());
        data.setStyleStep(StyleStep.RHYTHM);
        assertFalse(data.isStyleChosen());
    }

    /** Whoever played before the tree has all his points free: nothing says which skills he would have chosen. */
    @Test
    void aSaveFromBeforeTheTreeStartsWithAllPointsFree() {
        JsonObject save = new JsonObject();
        save.addProperty("path", "sorcerer");
        save.addProperty("style_step", StyleStep.RHYTHM.id());
        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow();
        assertEquals(SkillTree.EMPTY, loaded.getSkillTree());
        assertEquals(5, PointWell.pointsLeft(loaded.getSkillTree(), loaded.getStyleStep(), new PointWell.Tuning(List.of(1, 3, 5, 8, 10), 2, 3, 2)));
    }

    /** The tree is progress: death keeps it, only the own client hears of it, and a node this version does not know costs nothing else. */
    @Test
    void theTreeSurvivesDeathAndAnUnknownNode() {
        SkillTree tree = SkillTree.of(SkillNode.RUBBLE, SkillNode.RICOCHET).with(SkillVariation.REDIRECT).withFirstReshuffleUsed(true);
        SorceryData data = new SorceryData();
        data.awaken();
        data.setSkillTree(tree);
        data.clearOnDeath();
        assertEquals(tree, saveAndLoad(data).getSkillTree());
        JsonObject save = SorceryData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow().getAsJsonObject();
        save.getAsJsonObject("skill_tree").getAsJsonArray("nodes").add("from_a_later_version");
        assertEquals(tree, SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow().getSkillTree());
    }

    @Test
    void aSaveFromBeforeTheChoiceKeepsItsStyleAndMayStillChoose() {
        for (StyleStep step : StyleStep.values()) {
            JsonObject save = new JsonObject();
            save.addProperty("path", "sorcerer");
            save.addProperty("style_step", step.id());
            save.addProperty("fighting_style", FightingStyle.STEP_IN.id());
            save.addProperty("unseen_progress", false);

            SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow();

            assertEquals(FightingStyle.STEP_IN, loaded.getFightingStyle());
            assertFalse(loaded.isStyleChosen());
            assertEquals(step.isAtLeast(StyleStep.RHYTHM), loaded.hasUnseenProgress(), "the \"!\" at " + step.id());
            // Asked once: the key is written from now on, and the book stays read.
            loaded.markBookSeen();
            assertFalse(saveAndLoad(loaded).hasUnseenProgress());
        }
    }

    @Test
    void resetGoesBackToANewPlayer() throws Exception {
        SorceryData data = new SorceryData();
        data.debugFill();

        data.reset();

        SorceryData fresh = new SorceryData();
        for (Field field : stateFields()) {
            if (Set.of("humanSkills", "guardBeforeCeGuard").contains(field.getName())) {
                continue; // Not Sorcery progress: the Epic Fight skills that are given back to a Human. See the next test.
            }
            assertEquals(field.get(fresh), field.get(data), "reset() leaves the field '" + field.getName() + "' set");
        }
    }

    @Test
    void theSkillsFromBeforeAreKeptUntilTheyAreGivenBack() {
        SorceryData data = new SorceryData();
        HumanSkills skills = new HumanSkills(Map.of("guard", ResourceLocation.fromNamespaceAndPath("epicfight", "parrying"),
            "passive1", ResourceLocation.fromNamespaceAndPath("epicfight", "berserker")),
            Set.of(ResourceLocation.fromNamespaceAndPath("epicfight", "step")));
        assertTrue(data.getHumanSkills().isEmpty());

        data.setHumanSkills(Optional.of(skills));
        data.clearOnDeath();
        data.reset();
        assertEquals(skills, saveAndLoad(data).getHumanSkills().orElseThrow(), "death, reset and a save keep them");

        data.setHumanSkills(Optional.empty());
        assertTrue(saveAndLoad(data).getHumanSkills().isEmpty());
    }

    /** "Nothing was equipped" is an answer too, and not the same as "not looked at yet". */
    @Test
    void emptySlotsAreWrittenDownToo() {
        SorceryData data = new SorceryData();
        data.setHumanSkills(Optional.of(new HumanSkills(Map.of(), Set.of())));

        assertTrue(saveAndLoad(data).getHumanSkills().isPresent());
    }

    @Test
    void aSaveThatRemembersOnlyTheGuardSkillLoads() {
        JsonObject oldSave = new JsonObject();
        oldSave.addProperty("path", "sorcerer");
        oldSave.addProperty("guard_before_ce_guard", "epicfight:parrying");

        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, oldSave).getOrThrow();
        assertTrue(loaded.getHumanSkills().isEmpty());
        assertEquals("epicfight:parrying", loaded.getGuardBeforeCeGuard().orElseThrow().toString());

        loaded.setHumanSkills(Optional.empty());
        assertTrue(loaded.getGuardBeforeCeGuard().isEmpty(), "taken over once");
    }

    @Test
    void aBrokenSkillInTheSaveCostsOnlyItself() {
        JsonObject equipped = new JsonObject();
        equipped.addProperty("guard", "not a valid id!");
        equipped.addProperty("dodge", "epicfight:roll");
        JsonObject skills = new JsonObject();
        skills.add("equipped", equipped);
        JsonObject save = new JsonObject();
        save.addProperty("path", "sorcerer");
        save.add("human_skills", skills);

        HumanSkills loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow().getHumanSkills().orElseThrow();

        assertEquals(Map.of("dodge", ResourceLocation.fromNamespaceAndPath("epicfight", "roll")), loaded.equipped());
        assertTrue(loaded.lent().isEmpty());
    }

    @Test
    void aSaveFromBeforeCeGuardWasASkillLoads() {
        JsonObject oldSave = new JsonObject();
        oldSave.addProperty("path", "sorcerer");
        oldSave.addProperty("path_chosen", true);

        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, oldSave).getOrThrow();

        assertTrue(loaded.isSorcerer());
        assertTrue(loaded.hasChosenPath());
        assertTrue(loaded.getGuardBeforeCeGuard().isEmpty());
        assertTrue(loaded.getHumanSkills().isEmpty());
    }

    // ---------------------------------------------------------------
    // The sync mark and the client view
    // ---------------------------------------------------------------

    @Test
    void aChangedNumberIsInTheOwnUpdateAndNotInWhatOthersAreTold() {
        SorceryData data = new SorceryData();
        SorceryView before = data.toUpdate();

        data.setCursedEnergy(10.0F);

        assertNotEquals(before, data.toUpdate());
        assertEquals(before.forWatchers(), data.toUpdate().forWatchers());
        assertFalse(data.needsProgressSync(), "cursed energy is not part of the progress block");
    }

    @Test
    void aNewFeatAsksForAProgressSync() {
        SorceryData data = new SorceryData();

        data.grantFeat(FEAT);

        assertTrue(data.needsProgressSync());
        assertEquals(new SorceryData().toUpdate().forWatchers(), data.toUpdate().forWatchers(), "other players do not get the feat list");
    }

    @Test
    void combatTimeIsInNoView() {
        SorceryData data = new SorceryData();
        SorceryView before = data.toView();

        data.addCombatTicks(TechniqueStage.NONE, 100);

        assertFalse(data.needsProgressSync());
        assertEquals(before, data.toView(), "combat time is hidden from clients");
    }

    @Test
    void theViewForOtherPlayersHasNoNumbersAndNoProgress() {
        SorceryData data = new SorceryData();
        data.debugFill();

        SorceryView forOthers = data.toUpdate().forWatchers();
        SorceryView forSelf = data.toView();

        assertTrue(forOthers.progress().isEmpty());
        assertTrue(forOthers.own().isEmpty(), "how much energy and Focus somebody has is not for other players");
        assertEquals(SorceryPath.SORCERER, forOthers.path());
        assertEquals(data.getTechniqueStage(), forOthers.techniqueStage());
        assertTrue(forOthers.divergentFist());

        assertEquals(data.getCursedEnergy(), forSelf.cursedEnergy());
        assertEquals(data.getFocus(), forSelf.focus());
        assertTrue(forSelf.progress().isPresent());
        assertEquals(data.getCeSteps(), forSelf.progress().get().ceSteps());
        assertEquals(data.getFeats(), forSelf.progress().get().feats());
        assertTrue(forSelf.progress().get().relicEaten());
        assertTrue(forSelf.progress().get().pathChosen());
    }

    @Test
    void aViewIsASnapshot() {
        SorceryData data = new SorceryData();
        SorceryView before = data.toView();

        data.grantFeat(FEAT);

        assertTrue(before.progress().get().feats().isEmpty(), "a view built earlier must not change later");
    }

    @Test
    void anUpdateWithoutProgressKeepsTheProgressTheClientHas() {
        SorceryData data = new SorceryData();
        data.debugFill();
        SorceryView full = data.toView();
        data.setCursedEnergy(1.0F);
        SorceryView update = data.toUpdate();

        SorceryView merged = update.keepProgressFrom(full);

        assertEquals(1.0F, merged.cursedEnergy(), "the new value wins");
        assertEquals(full.progress(), merged.progress(), "the old progress is kept");
    }

    @Test
    void anUpdateWithProgressBringsItsOwn() {
        SorceryData data = new SorceryData();
        SorceryView before = data.toView();
        data.grantFeat(FEAT);
        SorceryView now = data.toView();

        assertEquals(now, now.keepProgressFrom(before));
    }

    // ---------------------------------------------------------------
    // The three yes/no flags, and the book's "unseen progress"
    // ---------------------------------------------------------------

    @Test
    void theYesNoFlagsAreNotMixedUpBySaveOrView() {
        // debugFill() sets all flags to true, so a swap of two of them would pass the save test.
        // Here each flag differs from its neighbours: path choice yes, relic no, unseen no.
        SorceryData data = new SorceryData();
        data.setPathChosen(true);
        data.setRelicEaten(false);
        data.markBookSeen();

        SorceryData loaded = saveAndLoad(data);
        assertTrue(loaded.hasChosenPath());
        assertFalse(loaded.hasEatenRelic());
        assertFalse(loaded.hasUnseenProgress());

        SorceryView.Progress progress = data.toView().progress().get();
        assertTrue(progress.pathChosen());
        assertFalse(progress.relicEaten());
        assertFalse(progress.unseenProgress());

        // And the other way round: path choice no, relic yes, unseen yes.
        SorceryData other = new SorceryData();
        other.setRelicEaten(true);
        other.grantFeat(FEAT);

        SorceryData otherLoaded = saveAndLoad(other);
        assertFalse(otherLoaded.hasChosenPath());
        assertTrue(otherLoaded.hasEatenRelic());
        assertTrue(otherLoaded.hasUnseenProgress());

        SorceryView.Progress otherProgress = other.toView().progress().get();
        assertFalse(otherProgress.pathChosen());
        assertTrue(otherProgress.relicEaten());
        assertTrue(otherProgress.unseenProgress());
    }

    @Test
    void newProgressIsUnseenUntilTheBookIsOpened() {
        SorceryData data = new SorceryData();
        assertTrue(data.hasUnseenProgress(), "a new player has not opened the book yet: the icon is their hint");
        data.markBookSeen();
        assertFalse(data.hasUnseenProgress());

        data.unlockCeStep(CeStep.CE_GUARD);
        assertTrue(data.hasUnseenProgress(), "a new CE step");
        data.markBookSeen();
        assertFalse(data.hasUnseenProgress());

        data.grantFeat(FEAT);
        assertTrue(data.hasUnseenProgress(), "a new feat");
        data.markBookSeen();

        data.setTechniqueStage(TechniqueStage.SPARK);
        assertTrue(data.hasUnseenProgress(), "a higher technique stage");
        data.markBookSeen();

        data.clearSyncFlags();
        data.markBookSeen();
        assertFalse(data.needsProgressSync(), "marking a seen book as seen again changes nothing");
    }

    @Test
    void whatIsNotNewDoesNotShowTheBadge() {
        SorceryData data = new SorceryData();
        data.setTechniqueStage(TechniqueStage.CONTROL);
        data.grantFeat(FEAT);
        data.unlockCeStep(CeStep.CE_GUARD);
        data.markBookSeen();

        data.grantFeat(FEAT);
        data.unlockCeStep(CeStep.CE_GUARD);
        data.setTechniqueStage(TechniqueStage.SPARK);
        data.setCursedEnergy(5.0F);
        data.setPathChosen(true);
        data.setRelicEaten(true);

        assertFalse(data.hasUnseenProgress(),
            "a repeated feat or step, a lower stage, cursed energy and the two flags are not book news");
    }

    @Test
    void markingTheBookSeenAsksForAProgressSync() {
        SorceryData data = new SorceryData();

        data.markBookSeen();

        assertTrue(data.needsProgressSync(), "the client must learn that the \"!\" icon can go");

        data.clearSyncFlags();
        data.markBookSeen();
        assertFalse(data.needsProgressSync(), "nothing was new");
    }

    @Test
    void aMissingValueIsRefusedAtOnce() {
        // A null stored here would only fail later, when the player is saved, and the whole
        // attachment would be lost. Failing at the call shows the real culprit.
        SorceryData data = new SorceryData();

        assertThrows(NullPointerException.class, () -> data.setPath(null));
        assertThrows(NullPointerException.class, () -> data.setTechniqueStage(null));
        assertThrows(NullPointerException.class, () -> data.setStyleStep(null));
        assertThrows(NullPointerException.class, () -> data.grantFeat(null));
        assertThrows(NullPointerException.class, () -> data.setFightingStyle(null));
    }

    @Test
    void cursedEnergyIsNeverInfinite() {
        SorceryData data = new SorceryData();

        data.setCursedEnergy(Float.POSITIVE_INFINITY);

        assertEquals(0.0F, data.getCursedEnergy());
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    /** Writes the data the way the game saves it and reads it back, here as JSON instead of NBT. */
    private static SorceryData saveAndLoad(SorceryData data) {
        JsonElement saved = SorceryData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        return SorceryData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
    }

    /** Every field of SorceryData that holds player state, made readable for the test. */
    private static List<Field> stateFields() {
        List<Field> fields = new ArrayList<>();
        for (Field field : SorceryData.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || NOT_STATE.contains(field.getName())) {
                continue;
            }
            field.setAccessible(true);
            fields.add(field);
        }
        assertFalse(fields.isEmpty());
        return fields;
    }
}
