package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * A Sorcerer can always dash: when the dodge slot of Epic Fight is empty, its Step skill is put
 * into it. No command and no skill book is needed.
 * <p>
 * Why (the author's report of Dec 22): a Sorcerer who blocked a crowd of slimes for a while could
 * not get out of the block. Every blocked hit holds the player in place for a moment, the hits
 * of a mob in touch follow each other without a gap, and a block pushes nobody back. A dash is
 * the way out: Epic Fight lets a dodge start during the recoil of a blocked hit, and starting it
 * ends the guard ({@code Skill.executeOnServer}). It cannot start while the player is staggered
 * by a hit that got through or by a broken guard; Epic Fight keeps a pressed dodge for 8 ticks
 * and fires it as soon as it may.
 * <p>
 * Step is Epic Fight's short dash: Left Alt by default, 3 of the player's 15 stamina, so it is
 * not free. Nothing of it is changed here. {@code client/DashOutOfGuard} gives it its direction
 * when it is pressed out of a block.
 * <p>
 * Like {@link SorcererGuardSkill}, this class looks at every Sorcerer once a second, which
 * covers becoming a Sorcerer, logging in, respawning and old saves. It leaves alone a dodge slot
 * that already holds a skill (Roll or Step) and every Human. A Sorcerer who turns Human keeps
 * the skill. The charged dash punch (the dash attack of the combo, later CE Rush) is a different
 * thing and is not touched.
 */
public final class SorcererDodgeSkill {
    private SorcererDodgeSkill() {}

    /** Once a second is quick enough to feel instant and costs one comparison per player. */
    private static final int CHECK_EVERY_TICKS = 20;

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(SorcererDodgeSkill::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % CHECK_EVERY_TICKS == 0) {
            giveIfMissing(player);
        }
    }

    /**
     * Puts Epic Fight's Step into the player's dodge slot if the rule says so. Returns true when
     * it did. Public for the GameTest that proves it on a running server.
     */
    public static boolean giveIfMissing(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null) {
            return false;
        }
        SkillContainer slot = patch.getPlayerSkills().getSkillContainerFor(SkillSlots.DODGE);
        if (slot == null
                || !DashRules.shouldGiveDodgeSkill(SorceryPlayers.get(player).isSorcerer(), slot.getSkill() == null)) {
            return false;
        }
        if (!SorcererGuardSkill.putIntoSlot(player, patch, slot, EpicFightSkills.STEP.get())) {
            return false;
        }
        FightLog.note(player, "The Step skill (dash) was given: a Sorcerer always has a dodge.");
        return true;
    }
}
