package com.sorcery.epicfightsorcery.combat.guard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.guard.SkillSlotRules.Hold;
import com.sorcery.epicfightsorcery.combat.guard.SkillSlotRules.SlotRule;
import com.sorcery.epicfightsorcery.core.data.HumanSkills;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** From Human to Sorcerer and back: what each skill slot holds. The rule only; the running game is in {@code SkillSlotGameTests}. */
class SkillSlotRulesTest {

    private static final ResourceLocation CE_GUARD = id("ce_guard");
    private static final ResourceLocation PARRYING = id("parrying");
    private static final ResourceLocation STEP = id("step");
    private static final ResourceLocation ROLL = id("roll");
    private static final ResourceLocation BERSERKER = id("berserker");
    private static final ResourceLocation ENDURANCE = id("endurance");
    private static final ResourceLocation BANNED = id("forbidden_strength");
    private static final ResourceLocation OWN_DASH = id("own_dash");

    /** One slot of each kind: guard locked, dodge lent. */
    private static final SkillSlotRules RULES = new SkillSlotRules(Map.of(
        "guard", new SlotRule(Hold.LOCKED, CE_GUARD), "dodge", new SlotRule(Hold.LENT, STEP)), Set.of());

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("test", name);
    }

    private static HumanSkills wereEquipped(Map<String, ResourceLocation> equipped) {
        return new HumanSkills(equipped, Set.of());
    }

    @Test
    void aSorcererGetsTheLockedSkillAlwaysAndTheLentOneIntoAnEmptySlot() {
        assertEquals(Map.of("guard", CE_GUARD, "dodge", STEP), RULES.asSorcerer(Map.of()));
        assertEquals(Map.of("guard", CE_GUARD, "dodge", ROLL, "passive1", BERSERKER),
            RULES.asSorcerer(Map.of("guard", PARRYING, "dodge", ROLL, "passive1", BERSERKER)));
    }

    @Test
    void whatIsRightIsNotChanged() {
        Map<String, ResourceLocation> right = Map.of("guard", CE_GUARD, "dodge", STEP);
        assertEquals(right, RULES.asSorcerer(right));
    }

    @Test
    void everySkillFromBeforeComesBack() {
        Map<String, ResourceLocation> before = Map.of("guard", PARRYING, "dodge", ROLL, "passive1", BERSERKER, "passive2", ENDURANCE);
        // As a Sorcerer he took another dodge, moved one passive skill and dropped the other.
        Map<String, ResourceLocation> held = Map.of("guard", CE_GUARD, "dodge", STEP, "passive1", ENDURANCE);

        assertEquals(before, RULES.asHuman(held, wereEquipped(before), skill -> true));
    }

    @Test
    void whatTheModGaveGoes() {
        HumanSkills nothing = wereEquipped(Map.of()).withLent(CE_GUARD).withLent(STEP);
        assertEquals(Map.of(), RULES.asHuman(Map.of("guard", CE_GUARD, "dodge", STEP), nothing, skill -> true));
        assertEquals(Set.of(CE_GUARD, STEP), RULES.forgottenByAHuman(nothing));
    }

    @Test
    void aDashHeKnewButHadNotEquippedLeavesTheSlotAndStaysLearned() {
        HumanSkills knewStep = wereEquipped(Map.of());
        assertEquals(Map.of(), RULES.asHuman(Map.of("guard", CE_GUARD, "dodge", STEP), knewStep, skill -> true));
        assertFalse(RULES.forgottenByAHuman(knewStep).contains(STEP));
    }

    @Test
    void whatHePutIntoAnEmptySlotHimselfStays() {
        HumanSkills nothing = wereEquipped(Map.of()).withLent(STEP);
        assertEquals(Map.of("dodge", ROLL, "passive1", BERSERKER),
            RULES.asHuman(Map.of("guard", CE_GUARD, "dodge", ROLL, "passive1", BERSERKER), nothing, skill -> true));
    }

    @Test
    void aSkillHeLostMeanwhileStaysLost() {
        HumanSkills before = wereEquipped(Map.of("guard", PARRYING, "dodge", ROLL));
        assertEquals(Map.of("dodge", ROLL), RULES.asHuman(Map.of("guard", CE_GUARD, "dodge", STEP), before, skill -> !skill.equals(PARRYING)));
        // Step was his, was lost, and is on the list again only because the mod lent it.
        HumanSkills lostStep = wereEquipped(Map.of("dodge", STEP)).withLent(STEP);
        assertEquals(Map.of(), RULES.asHuman(Map.of("guard", CE_GUARD, "dodge", STEP), lostStep, skill -> true));
    }

    @Test
    void aSkillThatMovedIsNotInTwoSlots() {
        HumanSkills before = wereEquipped(Map.of("passive1", BERSERKER));
        assertEquals(Map.of("passive1", BERSERKER),
            RULES.asHuman(Map.of("passive1", ENDURANCE, "passive2", BERSERKER), before, skill -> true));
    }

    @Test
    void aNewSorcerersSlotsAreWrittenDownAsTheyAre() {
        Map<String, ResourceLocation> held = Map.of("guard", PARRYING, "dodge", STEP);
        assertEquals(wereEquipped(held), RULES.remember(held, Map.of()), "his own Step is his");
    }

    @Test
    void anOldSaveLeavesTheSkillsOfTheModOut() {
        Map<String, ResourceLocation> held = Map.of("guard", CE_GUARD, "dodge", STEP, "passive1", BERSERKER);
        assertEquals(wereEquipped(Map.of("guard", PARRYING, "passive1", BERSERKER)), RULES.remember(held, Map.of("guard", PARRYING)));
        assertEquals(wereEquipped(Map.of("dodge", ROLL)), RULES.remember(Map.of("guard", CE_GUARD, "dodge", ROLL), Map.of()));
    }

    @Test
    void theLockedSlotRefusesEveryOtherSkill() {
        assertTrue(RULES.refuses("guard", CE_GUARD, PARRYING));
        assertTrue(RULES.refuses("guard", CE_GUARD, null), "emptying it");
        assertTrue(RULES.refuses("guard", PARRYING, CE_GUARD), "a command puts CE Guard over a Human's own guard skill");
        assertFalse(RULES.refuses("guard", null, CE_GUARD), "an empty slot, as while a save loads");
        assertFalse(RULES.refuses("guard", CE_GUARD, CE_GUARD), "Epic Fight reloads the same skill");
        assertFalse(RULES.refuses("guard", PARRYING, null), "a Human swaps or drops his own");
        assertFalse(RULES.refuses("dodge", STEP, ROLL), "a lent skill may be swapped");
        assertFalse(RULES.refuses("passive1", BERSERKER, null), "a slot the mod has no skill for");
    }

    @Test
    void moreThanTheLimitGoesButNeverWhatWasThereBefore() {
        List<String> passive = List.of("passive1", "passive2", "passive3");
        Map<String, ResourceLocation> next = Map.of("dodge", ROLL, "passive1", BERSERKER, "passive3", ENDURANCE);

        assertEquals(next, SkillSlotRules.atMost(2, passive, next, wereEquipped(Map.of("passive1", BERSERKER))));
        assertEquals(Map.of("dodge", ROLL, "passive1", BERSERKER),
            SkillSlotRules.atMost(1, passive, next, wereEquipped(Map.of("passive1", BERSERKER))));
        assertEquals(Map.of("dodge", ROLL, "passive3", ENDURANCE),
            SkillSlotRules.atMost(1, passive, next, wereEquipped(Map.of("passive3", ENDURANCE))));
        assertEquals(next, SkillSlotRules.atMost(1, passive, next, wereEquipped(Map.of("passive1", BERSERKER, "passive3", ENDURANCE))));
    }

    // ---------------------------------------------------------------
    // Other lists for the same rule: a forbidden skill, and the locked dodge slot of SorcererSlots
    // ---------------------------------------------------------------

    @Test
    void aForbiddenSkillGoesAndComesBack() {
        SkillSlotRules rules = RULES.withForbidden(Set.of(BANNED));
        Map<String, ResourceLocation> before = Map.of("dodge", ROLL, "passive1", BANNED, "passive2", BERSERKER);

        Map<String, ResourceLocation> sorcerer = rules.asSorcerer(before);
        assertEquals(Map.of("guard", CE_GUARD, "dodge", ROLL, "passive2", BERSERKER), sorcerer);
        assertTrue(rules.forbids(BANNED));
        assertFalse(rules.forbids(BERSERKER));
        assertFalse(rules.forbids(null));

        assertEquals(before, rules.asHuman(sorcerer, rules.remember(before, Map.of()), skill -> true));
    }

    @Test
    void theModDoesNotLendAForbiddenSkillAndItsLockedOneCannotBeForbidden() {
        SkillSlotRules rules = RULES.withForbidden(Set.of(STEP, CE_GUARD));

        assertEquals(Map.of("guard", CE_GUARD), rules.asSorcerer(Map.of("dodge", STEP)));
        assertTrue(rules.forbids(STEP));
        assertFalse(rules.forbids(CE_GUARD));
    }

    @Test
    void aLockedDodgeSlotFollowsTheSameRule() {
        SkillSlotRules rules = new SkillSlotRules(Map.of("dodge", new SlotRule(Hold.LOCKED, OWN_DASH)), Set.of());
        Map<String, ResourceLocation> before = Map.of("dodge", ROLL);

        assertEquals(Map.of("dodge", OWN_DASH), rules.asSorcerer(before));
        assertTrue(rules.refuses("dodge", OWN_DASH, ROLL));
        assertEquals(before, rules.asHuman(Map.of("dodge", OWN_DASH), rules.remember(before, Map.of()), skill -> true));
    }

    /** An old save does not say what was lent. The guard of the mod is no Human's all the same. */
    @Test
    void theSkillOfALockedSlotGoesAlsoWhenNobodyNotedThatItWasLent() {
        assertEquals(Set.of(CE_GUARD), RULES.forgottenByAHuman(wereEquipped(Map.of())));
    }
}
