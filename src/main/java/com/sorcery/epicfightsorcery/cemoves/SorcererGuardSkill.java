package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * A Sorcerer can always guard: when the guard slot of Epic Fight is empty, the basic Guard skill
 * is put into it. No command and no skill book is needed (the author's report of Dec 20: without
 * the skill a Sorcerer could not block at all, and nothing in the game told him why).
 * <p>
 * In Epic Fight, guarding is a skill a player has to learn; a new player has none. This class
 * looks at every Sorcerer once a second, which covers every way the slot can be empty without a
 * separate hook for each: becoming a Sorcerer (book, awakening, command), logging in, respawning
 * when the world's rules take skills away on death, and an old save from before this class.
 * <p>
 * What it leaves alone: a guard slot that already holds a skill (Guard, Parrying, Impact Guard),
 * and every Human. A Sorcerer who turns Human keeps the skill.
 */
public final class SorcererGuardSkill {
    private SorcererGuardSkill() {}

    /** Once a second is quick enough to feel instant and costs one comparison per player. */
    private static final int CHECK_EVERY_TICKS = 20;

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(SorcererGuardSkill::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % CHECK_EVERY_TICKS == 0) {
            giveIfMissing(player);
        }
    }

    /**
     * Puts Epic Fight's Guard into the player's guard slot if the rule says so. Returns true when
     * it did. The steps are the ones of Epic Fight's own {@code /epicfight skill add} command
     * ({@code server/commands/PlayerSkillCommand.java}): set the skill, mark it as learned, and
     * tell the player's client and the clients that see the player.
     */
    static boolean giveIfMissing(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null) {
            return false;
        }
        SkillContainer slot = patch.getPlayerSkills().getSkillContainerFor(SkillSlots.GUARD);
        if (slot == null
                || !CeGuardRules.shouldGiveGuardSkill(SorceryPlayers.get(player).isSorcerer(), slot.getSkill() == null)) {
            return false;
        }
        Skill guard = EpicFightSkills.GUARD.get();
        if (!slot.setSkill(guard)) {
            return false;
        }
        if (guard.getCategory().learnable()) {
            patch.getPlayerSkills().addLearnedSkill(guard);
        }
        EpicFightNetworkManager.sendToPlayer(slot.createSyncPacketToLocalPlayer(), player);
        EpicFightNetworkManager.sendToAllPlayerTrackingThisEntity(slot.createSyncPacketToRemotePlayer(), player);
        FightLog.note(player, "The Guard skill was given: a Sorcerer always has one.");
        return true;
    }
}
