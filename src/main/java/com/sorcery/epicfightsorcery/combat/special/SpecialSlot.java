package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Keeps {@link StyleSpecialSkill} in Epic Fight's slot for a weapon's skill while a Sorcerer's bare
 * hands swing in a style that has specials (today every one has).
 * <p>
 * Epic Fight fills that slot when the held item changes and reads the item itself for it. An
 * empty hand has no skill there, so it switches the slot off. The style can also change with
 * nothing in the hand. So the slot is compared in every player tick; the two look-ups are cheap,
 * and nothing is sent unless something is wrong. A sword that comes into the hand puts its own skill into the
 * slot by itself.
 * <p>
 * That skill of a weapon is closed to a Sorcerer (the author's word, config
 * {@code skills.weaponSkills}): it is taken out again in the same tick, and the slot is as it is
 * for a Human's empty hand. A Human gets it back at once ({@link #giveWeaponSkillBack}).
 */
public final class SpecialSlot {
    private SpecialSlot() {}

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(SpecialSlot::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SpecialSlot::onRespawn);
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendAgain(player);
        }
    }

    /**
     * Has the next tick fill the slot and tell the client. After a death Epic Fight copies the slot
     * for the new player on the server only; the client begins with an empty one, so comparing on
     * the server would find nothing wrong and the key would stay dead. Public for a GameTest.
     */
    public static void sendAgain(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        SkillContainer slot = patch == null ? null : patch.getSkill(SkillSlots.WEAPON_INNATE);
        if (slot != null && slot.getSkill() == SorcerySkills.STYLE_SPECIAL.get()) {
            slot.setSkill(null);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            settle(player);
        }
    }

    /**
     * Puts the slot right if it is not. Returns true when it changed something. Public for the
     * GameTests, whose stand-in players have no ticks of their own.
     */
    public static boolean settle(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        SkillContainer slot = patch == null ? null : patch.getSkill(SkillSlots.WEAPON_INNATE);
        if (slot == null) {
            return false;
        }
        Skill ours = SorcerySkills.STYLE_SPECIAL.get();
        boolean wanted = SpecialPress.styleInHand(patch).filter(SpecialRules::hasSpecials).isPresent();
        // A weapon's skill stays where it is open to the player. One that is being held down, for a charge, is let go first.
        boolean staysWithTheWeapon = slot.getSkill() != ours && (!closesWeaponSkills(player) || patch.isHoldingSkill(slot.getSkill()));
        if (wanted ? slot.getSkill() == ours && !slot.isDisabled() : !slot.hasSkill() || staysWithTheWeapon) {
            return false;
        }
        if (slot.hasSkill() && slot.getSkill() != ours && slot.isActivated()) {
            // A skill that is switched on, such as the longsword's stance, puts the player's clips back when it is switched off.
            slot.getSkill().cancelOnServer(slot, null);
        }
        slot.setSkill(wanted ? ours : null);
        slot.setDisabled(!wanted);
        // The client takes the skill over and switches the slot on with the same packet.
        EpicFightNetworkManager.sendToPlayer(slot.createSyncPacketToLocalPlayer(), player);
        EpicFightNetworkManager.sendToAllPlayerTrackingThisEntity(slot.createSyncPacketToRemotePlayer(), player);
        return true;
    }

    /** True when this player may not use the skill of a weapon. Works on the server and on clients. */
    public static boolean closesWeaponSkills(Player player) {
        return SorceryPlayers.isSorcerer(player) && !SorceryConfig.GUARD.skillsWeaponSkills.get();
    }

    /**
     * True when the weapon in this player's hand has a skill that is closed to him, for a screen
     * that shows the slot. Works on the server and on clients.
     */
    public static boolean isWeaponSkillClosed(PlayerPatch<?> patch) {
        return closedWeaponSkill(patch).isPresent();
    }

    /** That skill. It is not in the slot any more, so a screen that draws it asks here. */
    public static Optional<Skill> closedWeaponSkill(PlayerPatch<?> patch) {
        if (!closesWeaponSkills(patch.getOriginal())) {
            return Optional.empty();
        }
        return Optional.ofNullable(patch.getPrimaryItemCapability()
            .getInnateSkill(patch, patch.getOriginal().getItemInHand(patch.getPrimaryHand())));
    }

    /**
     * Has Epic Fight fill the slot from the weapon in the hand, as it does when a weapon is taken
     * into the hand, and tell the clients. For a player who has just turned Human.
     */
    public static void giveWeaponSkillBack(ServerPlayerPatch patch) {
        patch.getPrimaryItemCapability().changeWeaponInnateSkill(patch, patch.getOriginal().getItemInHand(patch.getPrimaryHand()));
    }
}
