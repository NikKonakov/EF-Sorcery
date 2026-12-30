package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.HumanSkills;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.skill.PlayerSkills;
import yesman.epicfight.world.entity.DeathHarvestOrb;

/**
 * GameTests of the skills that come and go with the path ({@code combat/guard/SorcererSkills}): what a
 * Sorcerer is given, and that a Human has what was equipped before.
 * They ask Epic Fight's own object for a player what its slots hold and which skills it
 * lists as learned. The rule for every case is in {@code SkillSlotRulesTest}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "skillslotgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class SkillSlotGameTests {

    private static final List<SkillSlots> USED = List.of(SkillSlots.GUARD, SkillSlots.DODGE, SkillSlots.PASSIVE1, SkillSlots.PASSIVE2, SkillSlots.MOVER);

    private SkillSlotGameTests() {
    }

    /** A Human with fresh Sorcery data, no skill in any slot and none learned. */
    private static ServerPlayer human(GameTestHelper helper, String name) {
        ServerPlayer player = TestPlayers.standIn(helper, name);
        SorceryPlayers.get(player).setHumanSkills(Optional.empty());
        // The guard slot of a Sorcerer from an earlier run is open once settle has made him Human.
        SorcererSkills.settle(player);
        skills(helper, player).clearContainersAndLearnedSkills(true);
        return player;
    }

    private static PlayerSkills skills(GameTestHelper helper, ServerPlayer player) {
        return CeGuardGameTests.patchOf(helper, player).getPlayerSkills();
    }

    private static void equip(GameTestHelper helper, ServerPlayer player, SkillSlots slot, Skill skill) {
        helper.assertTrue(skills(helper, player).getSkillContainerFor(slot).setSkill(skill), skill + " could not be put into " + slot);
        skills(helper, player).addLearnedSkill(skill);
    }

    /** Fails unless the slots of {@link #USED} hold exactly these skills, null for an empty slot. */
    private static void assertHolds(GameTestHelper helper, ServerPlayer player, String when, Skill... expected) {
        List<Skill> held = USED.stream().map(slot -> skills(helper, player).getSkillContainerFor(slot).getSkill()).toList();
        helper.assertTrue(held.equals(Arrays.asList(expected)), when + ": the slots hold " + held + " and not " + Arrays.toString(expected));
    }

    private static void becomeSorcerer(ServerPlayer player) {
        SorceryPlayers.get(player).awaken();
        SorcererSkills.settle(player);
    }

    private static void becomeHuman(ServerPlayer player) {
        SorceryPlayers.get(player).setPath(SorceryPath.HUMAN);
        SorcererSkills.settle(player);
    }

    /**
     * A player with no skills gets CE Guard and the dash and dodge of the style as a Sorcerer, and has
     * neither of them as a Human again: not in a slot and not on the list of learned skills.
     */
    @GameTest(template = "empty")
    public static void aHumanKeepsNothingTheModGave(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_nothing");
        helper.assertFalse(SorcererSkills.settle(player), "a Human's slots were changed");
        assertHolds(helper, player, "a Human", null, null, null, null, null);

        SorceryPlayers.get(player).awaken();
        helper.assertTrue(SorcererSkills.settle(player), "a Sorcerer with empty slots was given nothing");
        assertHolds(helper, player, "a Sorcerer", SorcerySkills.CE_GUARD.get(), SorcerySkills.STYLE_DODGE.get(), null, null, null);
        helper.assertFalse(SorcererSkills.settle(player), "the skills were given a second time");

        becomeHuman(player);
        assertHolds(helper, player, "Human again", null, null, null, null, null);
        helper.assertTrue(skills(helper, player).listAcquiredSkills().findAny().isEmpty(), "a Human still knows a skill of the mod");
        helper.assertTrue(SorceryPlayers.get(player).getHumanSkills().isEmpty(), "the skills given back are still written down");
        helper.succeed();
    }

    /**
     * Whatever a Sorcerer did with the slots, the skills from before are back in their places. What
     * he learned meanwhile stays learned. The slots of the guard and of the dodge take nothing else.
     */
    @GameTest(template = "empty")
    public static void everySkillFromBeforeComesBackWithTheHumanPath(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_before");
        Skill parrying = EpicFightSkills.PARRYING.get();
        Skill roll = EpicFightSkills.ROLL.get();
        Skill berserker = EpicFightSkills.BERSERKER.get();
        Skill endurance = EpicFightSkills.ENDURANCE.get();
        equip(helper, player, SkillSlots.GUARD, parrying);
        equip(helper, player, SkillSlots.DODGE, roll);
        equip(helper, player, SkillSlots.PASSIVE1, berserker);

        becomeSorcerer(player);
        assertHolds(helper, player, "a Sorcerer", SorcerySkills.CE_GUARD.get(), SorcerySkills.STYLE_DODGE.get(), berserker, null, null);
        helper.assertFalse(skills(helper, player).getSkillContainerFor(SkillSlots.DODGE).setSkill(EpicFightSkills.STEP.get()),
            "a Sorcerer could put another dodge into the locked slot");
        skills(helper, player).addLearnedSkill(EpicFightSkills.STEP.get());
        // As in the skill screen: another passive skill, and the old one in the next slot.
        equip(helper, player, SkillSlots.PASSIVE1, endurance);
        equip(helper, player, SkillSlots.PASSIVE2, berserker);

        becomeHuman(player);
        assertHolds(helper, player, "Human again", parrying, roll, berserker, null, null);
        helper.assertTrue(skills(helper, player).getSkillContainer(berserker) == skills(helper, player).getSkillContainerFor(SkillSlots.PASSIVE1),
            "Epic Fight looks for the passive skill in the wrong slot");
        for (Skill own : List.of(parrying, roll, berserker, endurance, EpicFightSkills.STEP.get())) {
            helper.assertTrue(skills(helper, player).hasLearned(own), own + " is no longer learned");
        }
        helper.assertFalse(skills(helper, player).hasLearned(SorcerySkills.CE_GUARD.get())
            || skills(helper, player).hasLearned(SorcerySkills.STYLE_DODGE.get()), "a Human has a Sorcerer's skill on the list of learned skills");

        // And once more: the second way back is as good as the first.
        becomeSorcerer(player);
        becomeHuman(player);
        assertHolds(helper, player, "Human for the second time", parrying, roll, berserker, null, null);
        helper.succeed();
    }

    /**
     * A dash the player knew before is his: it leaves the slot he had left empty and stays learned.
     * What a Sorcerer put into an empty slot himself stays there.
     */
    @GameTest(template = "empty")
    public static void whatThePlayerLearnedHimselfStaysHis(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_own");
        skills(helper, player).addLearnedSkill(EpicFightSkills.STEP.get());
        becomeSorcerer(player);
        equip(helper, player, SkillSlots.PASSIVE1, EpicFightSkills.ENDURANCE.get());
        becomeHuman(player);
        assertHolds(helper, player, "he knew Step and had not equipped it", null, null, EpicFightSkills.ENDURANCE.get(), null, null);
        helper.assertTrue(skills(helper, player).hasLearned(EpicFightSkills.STEP.get()), "a skill of his own was taken off the list");

        equip(helper, player, SkillSlots.DODGE, EpicFightSkills.STEP.get());
        becomeSorcerer(player);
        becomeHuman(player);
        assertHolds(helper, player, "he had Step equipped", null, EpicFightSkills.STEP.get(), EpicFightSkills.ENDURANCE.get(), null, null);
        helper.succeed();
    }

    /**
     * A world whose rules take skills away on death: the dead Sorcerer is given the mod's skills
     * again, and as a Human the lost ones stay lost.
     */
    @GameTest(template = "empty")
    public static void whatADeathTookStaysLost(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_death");
        equip(helper, player, SkillSlots.GUARD, EpicFightSkills.PARRYING.get());
        equip(helper, player, SkillSlots.DODGE, EpicFightSkills.STEP.get());
        becomeSorcerer(player);

        // What the new player object starts with after such a death: no skill at all. The two locked slots refuse to be emptied, so theirs are still there.
        skills(helper, player).clearContainersAndLearnedSkills(true);
        SorcererSkills.settle(player);
        assertHolds(helper, player, "after the death", SorcerySkills.CE_GUARD.get(), SorcerySkills.STYLE_DODGE.get(), null, null, null);

        becomeHuman(player);
        assertHolds(helper, player, "Human after the death", null, null, null, null, null);
        helper.assertTrue(skills(helper, player).listAcquiredSkills().findAny().isEmpty(), "a lost skill is known again");
        helper.succeed();
    }

    /**
     * Leaving the world as a Sorcerer and joining it again: both parts of the save, Epic Fight's
     * slots and the mod's own data, are written and read back, then the player turns Human.
     */
    @GameTest(template = "empty")
    public static void theSkillsFromBeforeSurviveASave(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_save");
        equip(helper, player, SkillSlots.PASSIVE2, EpicFightSkills.BERSERKER.get());
        becomeSorcerer(player);
        CompoundTag slots = skills(helper, player).write(new CompoundTag());
        Tag data = SorceryData.CODEC.encodeStart(NbtOps.INSTANCE, SorceryPlayers.get(player)).getOrThrow();

        ServerPlayer loaded = human(helper, "sorcery_slots_save_loaded");
        // Epic Fight's part may be read first, when the path is not known yet.
        skills(helper, loaded).read(slots);
        loaded.setData(SorceryAttachments.PLAYER_DATA, SorceryData.CODEC.parse(NbtOps.INSTANCE, data).getOrThrow());
        helper.assertFalse(SorcererSkills.settle(loaded), "the loaded Sorcerer's slots were not right");
        assertHolds(helper, loaded, "the loaded Sorcerer", SorcerySkills.CE_GUARD.get(), SorcerySkills.STYLE_DODGE.get(), null, EpicFightSkills.BERSERKER.get(), null);

        becomeHuman(loaded);
        assertHolds(helper, loaded, "Human after a save", null, null, null, EpicFightSkills.BERSERKER.get(), null);
        helper.assertFalse(skills(helper, loaded).hasLearned(SorcerySkills.STYLE_DODGE.get()), "the dash stayed learned after a save");
        becomeHuman(player);
        helper.succeed();
    }

    /**
     * A save of a Sorcerer from before the mod wrote the slots down: only a guard skill is
     * remembered. The dodge in the slot counts as the player's own, because nobody can tell any more
     * whether the mod had lent it: the Sorcerer gets the dash of the style in its place, and the
     * Human has it again.
     */
    @GameTest(template = "empty")
    public static void anOldSaveGivesTheGuardSkillAndTheDodgeBack(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_old_save");
        PlayerSkills skills = skills(helper, player);
        skills.getSkillContainerFor(SkillSlots.GUARD).setSkill(SorcerySkills.CE_GUARD.get());
        skills.addLearnedSkill(EpicFightSkills.PARRYING.get());
        equip(helper, player, SkillSlots.DODGE, EpicFightSkills.STEP.get());
        CompoundTag oldSave = new CompoundTag();
        oldSave.putString("path", "sorcerer");
        oldSave.putString("guard_before_ce_guard", "epicfight:parrying");
        player.setData(SorceryAttachments.PLAYER_DATA, SorceryData.CODEC.parse(NbtOps.INSTANCE, oldSave).getOrThrow());

        SorcererSkills.settle(player);
        assertHolds(helper, player, "a Sorcerer from an old save", SorcerySkills.CE_GUARD.get(), SorcerySkills.STYLE_DODGE.get(), null, null, null);
        becomeHuman(player);
        assertHolds(helper, player, "Human after an old save", EpicFightSkills.PARRYING.get(), EpicFightSkills.STEP.get(), null, null, null);
        helper.assertTrue(skills.hasLearned(EpicFightSkills.STEP.get()), "a skill that may be his own was taken off the list");
        helper.succeed();
    }

    /**
     * The passive skills the config forbids leave the slots of a Sorcerer, the others stay, and
     * none of them can be put in again. As a Human he has them back. Emergency Escape is one of them (the author:
     * getting out of a stun costs a Sorcerer cursed energy).
     */
    @GameTest(template = "empty")
    public static void aForbiddenSkillWaitsForTheHuman(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_forbidden");
        Skill berserker = EpicFightSkills.BERSERKER.get();
        equip(helper, player, SkillSlots.PASSIVE2, berserker);
        SkillContainer first = skills(helper, player).getSkillContainerFor(SkillSlots.PASSIVE1);
        for (Skill forbidden : List.of(EpicFightSkills.FORBIDDEN_STRENGTH.get(), EpicFightSkills.STAMINA_PILLAGER.get(), EpicFightSkills.ADRENALINE_FIEND.get(),
                EpicFightSkills.EMERGENCY_ESCAPE.get(), EpicFightSkills.HYPERVITALITY.get(), EpicFightSkills.TECHNICIAN.get())) {
            first.setSkill(null);
            equip(helper, player, SkillSlots.PASSIVE1, forbidden);

            becomeSorcerer(player);
            assertHolds(helper, player, "a Sorcerer who had " + forbidden, SorcerySkills.CE_GUARD.get(), SorcerySkills.STYLE_DODGE.get(), null, berserker, null);
            helper.assertTrue(skills(helper, player).hasLearned(forbidden), forbidden + " was unlearned");
            helper.assertFalse(first.setSkill(forbidden), forbidden + " could be equipped by a Sorcerer");
            helper.assertTrue(first.setSkill(EpicFightSkills.ENDURANCE.get()), "a skill that is not forbidden was refused");

            becomeHuman(player);
            assertHolds(helper, player, "Human again", null, null, forbidden, berserker, null);
        }
        helper.succeed();
    }

    /**
     * The four of Epic Fight's skills that share a key with a Sorcerer's own moves, or do what those do. Whatever a Human
     * had of them leaves the slot, stays learned, and cannot be put in again: the skill screen, a skill book and Epic Fight's command all end in the
     * call that is refused here. As a Human he has it back.
     */
    @GameTest(template = "empty")
    public static void theLeapsAndTheStrikesOfEpicFightAreClosedToASorcerer(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_leaps");
        Map<Skill, SkillSlots> closed = Map.of(
            EpicFightSkills.DEMOLITION_LEAP.get(), SkillSlots.MOVER, EpicFightSkills.PHANTOM_ASCENT.get(), SkillSlots.MOVER,
            EpicFightSkills.REVELATION.get(), SkillSlots.IDENTITY, EpicFightSkills.METEOR_SLAM.get(), SkillSlots.IDENTITY);
        closed.forEach((skill, slot) -> {
            SkillContainer holds = skills(helper, player).getSkillContainerFor(slot);
            equip(helper, player, slot, skill);

            becomeSorcerer(player);
            helper.assertFalse(holds.hasSkill(), "a Sorcerer still has " + skill);
            helper.assertTrue(skills(helper, player).hasLearned(skill), skill + " was unlearned");
            helper.assertFalse(holds.setSkill(skill), skill + " could be equipped by a Sorcerer");
            helper.assertFalse(holds.hasSkill(), skill + " was refused and is in the slot");

            becomeHuman(player);
            helper.assertTrue(holds.getSkill() == skill, "Human again, the slot holds " + holds.getSkill() + " and not " + skill);
            holds.setSkill(null);
        });
        helper.succeed();
    }

    /**
     * A Sorcerer's save from before the ban, with a forbidden skill in a slot. The game reads the
     * path first, then Epic Fight's slots, and only then connects the player: nothing may be sent
     * to him while it reads, and the skill has to be noticed, or the Human would not have it back.
     */
    @GameTest(template = "empty")
    public static void aSaveWithAForbiddenSkillLoads(GameTestHelper helper) {
        Skill forbidden = EpicFightSkills.FORBIDDEN_STRENGTH.get();
        ServerPlayer player = human(helper, "sorcery_slots_forbidden_save");
        equip(helper, player, SkillSlots.PASSIVE1, forbidden);
        CompoundTag slots = skills(helper, player).write(new CompoundTag());
        skills(helper, player).clearContainersAndLearnedSkills(true);

        SorceryPlayers.get(player).awaken();
        ServerGamePacketListenerImpl connection = player.connection;
        player.connection = null;
        try {
            skills(helper, player).read(slots);
        } finally {
            player.connection = connection;
        }
        SorcererSkills.settle(player);
        assertHolds(helper, player, "the loaded Sorcerer", SorcerySkills.CE_GUARD.get(), SorcerySkills.STYLE_DODGE.get(), null, null, null);
        becomeHuman(player);
        assertHolds(helper, player, "Human after a save", null, null, forbidden, null, null);
        helper.succeed();
    }

    /**
     * With a sword in the hand Epic Fight's slot for the weapon's skill is empty for a Sorcerer, so
     * the key begins nothing; the skill is back as soon as he is Human, with the sword still in the
     * hand. With {@code skills.weaponSkills} on he keeps it.
     */
    @GameTest(template = "empty")
    public static void theSkillOfAWeaponIsClosedToASorcerer(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_weapon");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SkillContainer slot = patch.getSkill(SkillSlots.WEAPON_INNATE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        // What Epic Fight does when a weapon comes into the hand; a stand-in player has no ticks for it.
        SpecialSlot.giveWeaponSkillBack(patch);
        SpecialSlot.settle(player);
        Skill ofTheSword = slot.getSkill();
        helper.assertTrue(ofTheSword != null && !slot.isDisabled(), "a Human's sword has no skill");
        helper.assertFalse(SpecialSlot.isWeaponSkillClosed(patch), "the skill is shown as closed to a Human");

        becomeSorcerer(player);
        helper.assertTrue(SpecialSlot.settle(player), "nothing changed for a Sorcerer with a sword");
        helper.assertTrue(!slot.hasSkill() && slot.isDisabled(), "a Sorcerer's sword has " + slot.getSkill());
        helper.assertTrue(SpecialSlot.isWeaponSkillClosed(patch), "the skill is not shown as closed");
        helper.assertFalse(slot.requestCasting(patch, new CompoundTag()), "the key still begins the skill of the sword");
        helper.assertFalse(SpecialSlot.settle(player), "the empty slot is changed again");

        // Epic Fight's orb of the passive skill Death Harvest arrives after two seconds and charges the skill in this slot.
        DeathHarvestOrb orb = new DeathHarvestOrb(player, player.getX(), player.getY(), player.getZ(), 1);
        orb.tickCount = 41;
        orb.tick();
        helper.assertTrue(orb.isRemoved(), "an orb still flies to a slot with nothing to charge");

        becomeHuman(player);
        SpecialSlot.settle(player);
        helper.assertTrue(slot.getSkill() == ofTheSword && !slot.isDisabled(), "Human again, the sword has " + slot.getSkill());

        // Set for this test only. Tests share the server's one thread, so no other test sees it.
        SorceryConfig.GUARD.skillsWeaponSkills.set(true);
        try {
            becomeSorcerer(player);
            helper.assertFalse(SpecialSlot.settle(player), "the skill was taken although the config allows it");
            helper.assertTrue(slot.getSkill() == ofTheSword, "the sword lost its skill although the config allows it");
        } finally {
            SorceryConfig.GUARD.skillsWeaponSkills.set(false);
        }
        becomeHuman(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.succeed();
    }

    /** Nothing is taken out of a slot while a skill is held; the change happens when it is let go. */
    @GameTest(template = "empty")
    public static void thePathWaitsForARaisedGuard(GameTestHelper helper) {
        ServerPlayer player = human(helper, "sorcery_slots_guard_up");
        becomeSorcerer(player);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        CeGuardGameTests.raiseGuard(helper, player);
        becomeHuman(player);
        assertHolds(helper, player, "with the guard up", SorcerySkills.CE_GUARD.get(), SorcerySkills.STYLE_DODGE.get(), null, null, null);
        helper.assertTrue(SorceryPlayers.get(player).getHumanSkills().map(HumanSkills::equipped).filter(Map::isEmpty).isPresent(),
            "what waits for the Human was forgotten");
        patch.resetHolding();
        SorcererSkills.settle(player);
        assertHolds(helper, player, "with the guard down", null, null, null, null, null);
        helper.succeed();
    }
}
