package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.CeGuardSkill;
import com.sorcery.epicfightsorcery.cemoves.GuardDebug;
import com.sorcery.epicfightsorcery.cemoves.ParryTimer;
import com.sorcery.epicfightsorcery.cemoves.ParryTimer.Verdict;
import com.sorcery.epicfightsorcery.cemoves.SorcererGuardSkill;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.data.reloader.SkillReloadListener;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.server.commands.PlayerSkillCommand;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;

/**
 * GameTests of CE Guard as a skill of its own (the author's request of Dec 23): the parry in the
 * first moment of a block, and the guard slot a Sorcerer cannot change. They run inside the real
 * dedicated server of the "server-start" check, like the ones in {@link SorceryGameTests}, which
 * explains how such a test works.
 * <p>
 * No key is pressed and no attack is animated. The guard is raised with the method the client's
 * request ends in ({@code SkillContainer.requestHold}), and a hit is handed to Epic Fight's own {@code tryHurt}, which asks the guard.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "ceguardgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class CeGuardGameTests {

    private CeGuardGameTests() {
    }

    /** A stand-in player with fresh Sorcery data and an empty guard slot, looking along +Z. */
    static ServerPlayer testPlayer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        // Gives a skill of an earlier test back, then empties the slot of the Human the player is now.
        SorcererGuardSkill.settle(player);
        slotOf(helper, player).setSkill(null);
        Vec3 place = helper.absoluteVec(new Vec3(1.5, 1.0, 0.5));
        player.moveTo(place.x, place.y, place.z, 0.0F, 0.0F);
        player.setYHeadRot(0.0F);
        player.getAbilities().invulnerable = false;
        return player;
    }

    static ServerPlayerPatch patchOf(GameTestHelper helper, ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        return patch;
    }

    private static SkillContainer slotOf(GameTestHelper helper, ServerPlayer player) {
        return patchOf(helper, player).getPlayerSkills().getSkillContainerFor(SkillSlots.GUARD);
    }

    /** Lets go of the guard and raises it again, as a new press of the button does. */
    static void raiseGuard(GameTestHelper helper, ServerPlayer player) {
        raiseGuard(helper, player, true);
    }

    /** What the server does with the client's two packets: the mod's word about the button, then Epic Fight's request, which carries no arguments. */
    private static void raiseGuard(GameTestHelper helper, ServerPlayer player, boolean newPress) {
        ServerPlayerPatch patch = patchOf(helper, player);
        patch.resetHolding();
        patch.toEpicFightMode(false);
        CeGuardSkill.announce(player, newPress);
        helper.assertTrue(slotOf(helper, player).requestHold(patch, null) && patch.isHoldingSkill(SorcerySkills.CE_GUARD.get()),
            "Epic Fight did not raise the guard with " + player.getMainHandItem());
    }

    static Verdict lastVerdict(ServerPlayer player) {
        return player.getData(SorceryAttachments.LAST_PARRY_CHECK).map(GuardDebug.LastParryCheck::result)
            .map(ParryTimer.Result::verdict).orElse(null);
    }

    /**
     * A bare-handed Sorcerer and a zombie in front of him. In the first moment of the block the
     * hit is parried: it is stopped, neither Focus nor stamina pays, and the zombie staggers and
     * slides away. After the window the same hit is a plain block that costs Focus and does
     * nothing to the zombie. A guard raised again at once has no window, and neither has one that
     * came up by itself while the button stayed down.
     */
    @GameTest(template = "empty")
    public static void theFirstMomentOfABlockParries(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_parry");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.unlockCeStep(CeStep.CE_GUARD);
        data.setFocus(0.5F);
        // An empty pool: what a parry moves out of it into the Focus is seen in ParryFollowUpGameTests.
        data.setCursedEnergy(0.0F);
        helper.assertTrue(SorcererGuardSkill.settle(player), "a Sorcerer with an empty guard slot was not given CE Guard");
        ServerPlayerPatch patch = patchOf(helper, player);
        patch.setStamina(patch.getMaxStamina());
        float stamina = patch.getStamina();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        zombie.setDeltaMovement(Vec3.ZERO);

        // Inside the window. Raising the guard itself is free.
        raiseGuard(helper, player);
        helper.assertTrue(data.getFocus() == 0.5F && patch.getStamina() == stamina, "raising the guard cost Focus or stamina");
        AttackResult parried = patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F);
        helper.assertTrue(!parried.resultType.dealtDamage(), "a parried hit got through");
        helper.assertTrue(lastVerdict(player) == Verdict.PARRIED, "a hit on the tick the guard went up was judged " + lastVerdict(player));
        helper.assertTrue(data.getFocus() == 0.5F && patch.getStamina() == stamina, "a parry cost Focus or stamina");
        if (SorceryConfig.GUARD_PARRY_STUN_SECONDS.get() > 0.0) {
            helper.assertTrue(TrainingDummy.isStunned(zombie), "a parried zombie does not stagger");
        }
        if (SorceryConfig.GUARD_PARRY_PUSH_BLOCKS.get() > 0.0) {
            helper.assertTrue(zombie.getDeltaMovement().z > 0.0, "a parried zombie is not pushed away: " + zombie.getDeltaMovement());
        }
        zombie.discard();

        // The same block again, one tick after its window.
        Zombie second = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        second.setDeltaMovement(Vec3.ZERO);
        int window = (int) Math.round(SorceryConfig.GUARD_PARRY_WINDOW_SECONDS.get() * 20.0);
        raiseGuard(helper, player);
        player.getData(SorceryAttachments.PARRY_TIMER).hit(player.level().getGameTime(), window); // uses this window up
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime() - window, 0, true);
        AttackResult blocked = patch.tryHurt(player.damageSources().mobAttack(second), 3.0F);
        helper.assertTrue(!blocked.resultType.dealtDamage(), "a blocked hit got through");
        helper.assertTrue(lastVerdict(player) == Verdict.RAISED_TOO_EARLY, "a hit after the window was judged " + lastVerdict(player));
        helper.assertTrue(data.getFocus() < 0.5F, "CE Guard did not pay for a plain block");
        helper.assertTrue(!TrainingDummy.isStunned(second) && second.getDeltaMovement().horizontalDistance() == 0.0,
            "a plain block did something to the attacker");

        // Raised again at once: still a block, not a parry.
        raiseGuard(helper, player);
        patch.tryHurt(player.damageSources().mobAttack(second), 3.0F);
        helper.assertTrue(lastVerdict(player) == Verdict.TAPPED, "a guard raised again at once was judged " + lastVerdict(player));

        // Up again by itself, although a parry has just ended every pause.
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime(), 0, true);
        player.getData(SorceryAttachments.PARRY_TIMER).hit(player.level().getGameTime(), window);
        raiseGuard(helper, player, false);
        patch.tryHurt(player.damageSources().mobAttack(second), 3.0F);
        helper.assertTrue(lastVerdict(player) == Verdict.KEPT_HELD, "a guard nobody pressed for was judged " + lastVerdict(player));

        // From behind nothing is parried and nothing is blocked.
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime(), 0, true);
        player.setYHeadRot(180.0F);
        helper.assertTrue(patch.tryHurt(player.damageSources().mobAttack(second), 3.0F).resultType.dealtDamage(),
            "a hit from behind was stopped");

        patch.resetHolding();
        second.discard();
        data.reset();
        SorcererGuardSkill.settle(player);
        helper.succeed();
    }

    /** An arrow is turned aside inside the window. A plain block lets it through, as Epic Fight's Guard does. The archer feels nothing. */
    @GameTest(template = "empty")
    public static void anArrowIsParriedButNotBlocked(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_parry_arrow");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        SorcererGuardSkill.settle(player);
        ServerPlayerPatch patch = patchOf(helper, player);
        Zombie archer = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        Arrow arrow = helper.spawn(EntityType.ARROW, new BlockPos(1, 2, 1));

        raiseGuard(helper, player);
        helper.assertTrue(!patch.tryHurt(player.damageSources().arrow(arrow, archer), 3.0F).resultType.dealtDamage(),
            "an arrow in the first moment of the block got through");
        helper.assertTrue(lastVerdict(player) == Verdict.PARRIED, "the arrow was judged " + lastVerdict(player));
        helper.assertTrue(!TrainingDummy.isStunned(archer), "the archer was staggered from a distance");

        // The parry used this block's window up, so the next arrow meets a plain block.
        helper.assertTrue(patch.tryHurt(player.damageSources().arrow(arrow, archer), 3.0F).resultType.dealtDamage(),
            "a plain block stopped an arrow");

        patch.resetHolding();
        arrow.discard();
        archer.discard();
        data.reset();
        SorcererGuardSkill.settle(player);
        helper.succeed();
    }

    /**
     * Nothing takes CE Guard out of a Sorcerer's guard slot: not the method Epic Fight's skill
     * screen and skill books end in, and not its three commands. The dodge slot stays open, and
     * a Human's guard slot too.
     */
    @GameTest(template = "empty")
    public static void aSorcerersGuardSlotIsLocked(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_guard_lock");
        SkillContainer guard = slotOf(helper, player);
        Skill ceGuard = SorcerySkills.CE_GUARD.get();

        helper.assertFalse(SorcererGuardSkill.settle(player), "a Human's guard slot was changed");
        helper.assertTrue(guard.setSkill(EpicFightSkills.PARRYING.get()), "a Human could not take Parrying");
        helper.assertFalse(guard.setSkill(ceGuard), "CE Guard took the place of a Human's own guard skill");
        helper.assertTrue(guard.setSkill(null), "a Human could not empty the slot");

        SorceryPlayers.get(player).awaken();
        helper.assertTrue(SorcererGuardSkill.settle(player) && guard.getSkill() == ceGuard, "a Sorcerer was not given CE Guard");
        helper.assertFalse(guard.setSkill(EpicFightSkills.PARRYING.get()), "Parrying could be put over CE Guard");
        helper.assertFalse(guard.setSkill(null), "the slot could be emptied");
        // Epic Fight reloads every skill this way when a player joins or data packs are read again.
        helper.assertTrue(guard.setSkill(ceGuard, true), "CE Guard could not be reloaded");

        CommandSourceStack console = helper.getLevel().getServer().createCommandSourceStack();
        try {
            PlayerSkillCommand.removeSkill(console, List.of(player), SkillSlots.GUARD, null);
            PlayerSkillCommand.clearSkill(console, List.of(player));
        } catch (CommandSyntaxException e) {
            helper.fail("Epic Fight's command failed in an unexpected way: " + e.getMessage());
        }
        boolean refused = false;
        try {
            PlayerSkillCommand.addSkill(console, List.of(player), SkillSlots.GUARD, EpicFightSkills.IMPACT_GUARD);
        } catch (CommandSyntaxException e) {
            refused = true;
        }
        helper.assertTrue(refused, "/epicfight skill add did not report a failure");
        helper.assertTrue(guard.getSkill() == ceGuard, "after Epic Fight's commands the guard slot holds " + guard.getSkill());

        SkillContainer dodge = patchOf(helper, player).getPlayerSkills().getSkillContainerFor(SkillSlots.DODGE);
        dodge.setSkill(null);
        helper.assertTrue(dodge.setSkill(EpicFightSkills.ROLL.get()), "the dodge slot is locked too");
        dodge.setSkill(null);

        SorceryPlayers.get(player).reset();
        SorcererGuardSkill.settle(player);
        helper.succeed();
    }

    /**
     * What the player had before comes back with the Human path: the skill, or an empty slot. An
     * old save, in which a Sorcerer still has Epic Fight's Guard, is taken over the same way. A
     * skill the player has lost meanwhile does not come back.
     */
    @GameTest(template = "empty")
    public static void theOldGuardSkillComesBackWithTheHumanPath(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_guard_paths");
        ServerPlayerPatch patch = patchOf(helper, player);
        SkillContainer guard = slotOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        Skill ceGuard = SorcerySkills.CE_GUARD.get();

        for (Skill before : List.of(EpicFightSkills.PARRYING.get(), EpicFightSkills.GUARD.get())) {
            guard.setSkill(before);
            patch.getPlayerSkills().addLearnedSkill(before);
            data.awaken();
            SorcererGuardSkill.settle(player);
            helper.assertTrue(guard.getSkill() == ceGuard, before + " was not replaced by CE Guard");
            helper.assertTrue(data.getGuardBeforeCeGuard().filter(before.getRegistryName()::equals).isPresent(), before + " was not remembered");
            data.setPath(SorceryPath.HUMAN);
            helper.assertTrue(SorcererGuardSkill.settle(player) && guard.getSkill() == before, before + " did not come back");
            helper.assertTrue(data.getGuardBeforeCeGuard().isEmpty(), "the given back skill is still remembered");
            helper.assertFalse(patch.getPlayerSkills().hasLearned(ceGuard), "a Human has CE Guard on the list of learned skills");
        }

        // Nothing before, nothing after.
        guard.setSkill(null);
        data.awaken();
        SorcererGuardSkill.settle(player);
        data.setPath(SorceryPath.HUMAN);
        SorcererGuardSkill.settle(player);
        helper.assertTrue(guard.getSkill() == null, "a Human who had no guard skill now has " + guard.getSkill());

        // Lost meanwhile.
        guard.setSkill(EpicFightSkills.PARRYING.get());
        data.awaken();
        SorcererGuardSkill.settle(player);
        patch.getPlayerSkills().removeLearnedSkill(EpicFightSkills.PARRYING.get());
        data.setPath(SorceryPath.HUMAN);
        SorcererGuardSkill.settle(player);
        helper.assertTrue(guard.getSkill() == null, "a skill the player no longer knows came back");

        data.reset();
        helper.succeed();
    }

    /**
     * A save with CE Guard in the slot is read back, also when Epic Fight reads its part before
     * the player is known to be a Sorcerer. A path change waits until the guard is down.
     */
    @GameTest(template = "empty")
    public static void ceGuardSurvivesASaveAndWaitsForTheGuardToDrop(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_guard_save");
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryPlayers.get(player).awaken();
        SorcererGuardSkill.settle(player);
        CompoundTag save = patch.getPlayerSkills().write(new CompoundTag());

        ServerPlayer loaded = testPlayer(helper, "sorcery_guard_save_loaded");
        patchOf(helper, loaded).getPlayerSkills().read(save);
        helper.assertTrue(slotOf(helper, loaded).getSkill() == SorcerySkills.CE_GUARD.get(), "CE Guard did not come back from the save");
        SorceryPlayers.get(loaded).awaken();
        helper.assertFalse(SorcererGuardSkill.settle(loaded), "the loaded Sorcerer's slot was not right");

        raiseGuard(helper, player);
        SorceryPlayers.get(player).setPath(SorceryPath.HUMAN);
        helper.assertFalse(SorcererGuardSkill.settle(player), "CE Guard was taken away while the guard was up");
        patch.resetHolding();
        helper.assertTrue(SorcererGuardSkill.settle(player), "CE Guard stayed with a Human");

        SorceryPlayers.get(loaded).reset();
        SorcererGuardSkill.settle(loaded);
        helper.succeed();
    }

    /** CE Guard blocks with bare hands and a sword, cannot be picked in the skill screen of creative mode, and has no skill book. */
    @GameTest(template = "empty")
    public static void ceGuardIsRegisteredAndNotForPicking(GameTestHelper helper) {
        CeGuardSkill ceGuard = SorcerySkills.CE_GUARD.get();
        helper.assertTrue(ceGuard.getAvailableWeaponCategories().containsAll(List.of(WeaponCategories.FIST, WeaponCategories.SWORD)),
            "CE Guard does not block with bare hands or with a sword");
        Collection<Skill> offered = SkillReloadListener.getSkills(skill -> skill.getCategory() == SkillSlots.GUARD.category());
        helper.assertTrue(offered.contains(EpicFightSkills.PARRYING.get()), "the list of guard skills lost Parrying");
        helper.assertFalse(offered.contains(ceGuard), "CE Guard is on the list of skills to pick");
        helper.assertTrue(ceGuard.getCreativeTab() != null, "Epic Fight would make a skill book for CE Guard");
        helper.succeed();
    }
}
