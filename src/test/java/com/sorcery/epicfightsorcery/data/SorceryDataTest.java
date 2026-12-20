package com.sorcery.epicfightsorcery.data;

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
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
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

    /** The flag that only tracks "the progress part changed since the last sync". It is not player state. */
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
    void brokenValuesInASaveFallBackInsteadOfFailing() {
        JsonObject save = new JsonObject();
        save.addProperty("path", "a_path_from_the_future");
        save.addProperty("cursed_energy", "not a number");
        save.addProperty("technique_stage", "a_stage_from_the_future");
        save.addProperty("buffer", 7.5F);
        save.addProperty("flow", -3.0F);
        save.addProperty("zone_chains", 3);

        SorceryData loaded = SorceryData.CODEC.parse(JsonOps.INSTANCE, save).getOrThrow();

        assertEquals(SorceryPath.HUMAN, loaded.getPath());
        assertEquals(0.0F, loaded.getCursedEnergy());
        assertEquals(TechniqueStage.NONE, loaded.getTechniqueStage());
        assertEquals(1.0F, loaded.getBuffer(), "a meter above 100% is cut to 100%");
        assertEquals(0.0F, loaded.getFlow(), "a meter below 0% is raised to 0%");
        assertEquals(0, loaded.getZoneChains(), "chains without a running Zone make no sense");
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

        assertEquals(0.0F, afterDeath.getBuffer());
        assertEquals(0.0F, afterDeath.getFlow());
        assertEquals(0.0F, afterDeath.getSpark());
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

        data.setBuffer(5.0F);
        data.setFlow(-1.0F);
        data.setSpark(Float.NaN);

        assertEquals(1.0F, data.getBuffer());
        assertEquals(0.0F, data.getFlow());
        assertEquals(0.0F, data.getSpark());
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

    @Test
    void resetGoesBackToANewPlayer() throws Exception {
        SorceryData data = new SorceryData();
        data.debugFill();

        data.reset();

        SorceryData fresh = new SorceryData();
        for (Field field : stateFields()) {
            assertEquals(field.get(fresh), field.get(data), "reset() leaves the field '" + field.getName() + "' set");
        }
    }

    // ---------------------------------------------------------------
    // Sync flags and the client view
    // ---------------------------------------------------------------

    @Test
    void aChangedNumberShowsInTheOwnPartAndNeedsNoFlag() {
        SorceryData data = new SorceryData();
        SorceryView.Own before = data.toOwn(false);

        data.setCursedEnergy(10.0F);

        // The sync compares the part it would send with the copy it sent last, so a changed
        // number is found without any flag.
        assertNotEquals(before, data.toOwn(false), "the own part must differ after cursed energy changed");
        assertFalse(data.needsProgressSync(), "cursed energy is not part of the progress block");

        SorceryView.Own sent = data.toOwn(false);
        data.setCursedEnergy(10.0F);
        assertEquals(sent, data.toOwn(false), "setting the same value again changes nothing, so nothing is sent");
    }

    @Test
    void aNewFeatAsksForAProgressSync() {
        SorceryData data = new SorceryData();
        SorceryView.Shown shownBefore = data.toShown(false);

        data.grantFeat(FEAT);

        assertTrue(data.needsProgressSync());
        assertEquals(shownBefore, data.toShown(false), "other players do not get the feat list");
    }

    @Test
    void hiddenMetersNeverReachAClient() {
        SorceryData data = new SorceryData();
        SorceryView before = data.toView(true);

        data.setFlow(0.9F);
        data.setSpark(0.9F);
        data.addCombatTicks(TechniqueStage.NONE, 100);

        assertFalse(data.needsProgressSync(), "Flow, Spark and combat time are hidden from clients");
        assertEquals(before, data.toView(true), "Flow, Spark and combat time are in no part of the view");
    }

    @Test
    void otherPlayersGetOnlyWhatTheirClientsDraw() {
        SorceryData data = new SorceryData();
        data.debugFill();

        SorceryView forOthers = data.toView(false);
        SorceryView forSelf = data.toView(true);

        assertEquals(SorceryPath.SORCERER, forOthers.path());
        assertEquals(data.getTechniqueStage(), forOthers.techniqueStage());
        assertTrue(forOthers.divergentFist());
        assertTrue(forOthers.own().isEmpty(), "another player's cursed energy and Buffer are not sent");
        assertEquals(0.0F, forOthers.cursedEnergy(), "a number that was not sent reads as 0");
        assertEquals(0.0F, forOthers.buffer(), "a number that was not sent reads as 0");
        assertTrue(forOthers.progress().isEmpty());

        assertEquals(data.getCursedEnergy(), forSelf.cursedEnergy());
        assertEquals(data.getBuffer(), forSelf.buffer());
        assertTrue(forSelf.progress().isPresent());
        assertEquals(data.getCeSteps(), forSelf.progress().get().ceSteps());
        assertEquals(data.getFeats(), forSelf.progress().get().feats());
        assertTrue(forSelf.progress().get().relicEaten());
        assertTrue(forSelf.progress().get().pathChosen());
    }

    @Test
    void theStanceIsShownToEveryoneAndTheFightOnlyToThePlayer() {
        SorceryData data = new SorceryData();
        data.awaken();

        // Neither is saved; the caller says them. Each lands in the part of the view named here.
        assertTrue(data.toShown(true).inStance());
        assertFalse(data.toShown(false).inStance());
        assertTrue(data.toOwn(true).inCombat());
        assertFalse(data.toOwn(false).inCombat());

        SorceryView watched = SorceryView.forWatchers(data.toShown(true));
        assertTrue(watched.inStance(), "everyone who sees the player draws the stance pose");
        assertFalse(watched.inCombat(), "nobody is told about another player's fight");
    }

    @Test
    void aViewIsASnapshot() {
        SorceryData data = new SorceryData();
        SorceryView before = data.toView(true);

        data.grantFeat(FEAT);

        assertTrue(before.progress().get().feats().isEmpty(), "a view built earlier must not change later");
    }

    @Test
    void anUpdateWithoutProgressKeepsTheProgressTheClientHas() {
        SorceryData data = new SorceryData();
        data.debugFill();
        SorceryView full = data.toView(true);
        data.setCursedEnergy(1.0F);
        // What the player's own client gets when only a number changed: no progress part.
        SorceryView update = new SorceryView(data.toShown(false), Optional.of(data.toOwn(false)), Optional.empty());

        SorceryView merged = update.keepProgressFrom(full);

        assertEquals(1.0F, merged.cursedEnergy(), "the new value wins");
        assertEquals(full.progress(), merged.progress(), "the old progress is kept");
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

        SorceryView.Progress progress = data.toView(true).progress().get();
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

        SorceryView.Progress otherProgress = other.toView(true).progress().get();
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
    }

    @Test
    void aFeatCanBeTakenBack() {
        SorceryData data = new SorceryData();
        data.grantFeat(FEAT);
        data.clearSyncFlags();

        assertTrue(data.revokeFeat(FEAT));
        assertFalse(data.hasFeat(FEAT));
        assertTrue(data.needsProgressSync());
        assertFalse(data.revokeFeat(FEAT), "there is nothing to take back the second time");
    }

    @Test
    void aMissingValueIsRefusedAtOnce() {
        // A null stored here would only fail later, when the player is saved, and the whole
        // attachment would be lost. Failing at the call shows the real culprit.
        SorceryData data = new SorceryData();

        assertThrows(NullPointerException.class, () -> data.setPath(null));
        assertThrows(NullPointerException.class, () -> data.setTechniqueStage(null));
        assertThrows(NullPointerException.class, () -> data.grantFeat(null));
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
