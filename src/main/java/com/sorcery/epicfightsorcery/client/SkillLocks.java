package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.cemoves.SorcererSkills;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillCategory;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * What the player at this computer cannot choose because of their path, and why. Any screen that
 * draws a closed slot or a forbidden skill asks here and has no rule of its own. It answers from
 * the list the server goes by ({@code cemoves/SorcererSlots}); the server does the refusing.
 * <p>
 * An empty answer means "free". The text is ready to be shown to the player.
 */
public final class SkillLocks {
    private SkillLocks() {}

    /** Why this player's slot is closed. Always empty for a Human. */
    public static Optional<Component> whyClosed(SkillContainer slot) {
        return isSorcerer() && SorcererSkills.isLocked(slot) ? Optional.of(guardIsLocked()) : Optional.empty();
    }

    /**
     * Why this player cannot equip a skill, whatever slot is free: every slot of its kind is
     * closed, or it is a skill that only a Sorcerer is given.
     */
    public static Optional<Component> whyForbidden(Skill skill) {
        return SorcererSkills.isOnlyForSorcerers(skill) || everySlotIsClosed(skill.getCategory())
            ? Optional.of(guardIsLocked()) : Optional.empty();
    }

    private static boolean everySlotIsClosed(SkillCategory category) {
        LocalPlayerPatch patch = EpicFightCapabilities.getLocalPlayerPatch(Minecraft.getInstance().player);
        if (patch == null) {
            return false;
        }
        var slots = patch.getPlayerSkills().getSkillContainersFor(category);
        return !slots.isEmpty() && slots.stream().allMatch(slot -> whyClosed(slot).isPresent());
    }

    static boolean isSorcerer() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && SorceryPlayers.isSorcerer(player);
    }

    private static Component guardIsLocked() {
        return Component.translatable(SorcererSkills.LOCKED_KEY);
    }
}
