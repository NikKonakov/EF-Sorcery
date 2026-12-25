package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.cemoves.SorcererSkills;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.special.SpecialSlot;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillCategory;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * What the player at this computer cannot choose because of their path, and why. Any screen that
 * draws a closed slot or a forbidden skill asks here and has no rule of its own. It answers from
 * the list the server goes by ({@code cemoves/SorcererSlots}, and {@code special/SpecialSlot} for
 * the skill of a weapon); the server does the refusing.
 * <p>
 * An empty answer means "free". The text is ready to be shown to the player.
 */
public final class SkillLocks {
    private SkillLocks() {}

    private static final String WEAPON_SKILL_KEY = "message.epicfight_sorcery.weapon_skill_closed";

    /**
     * Why this player's slot is closed. Always empty for a Human. The slot of the weapon's skill
     * is closed while a weapon that has one is in the hand, and open for the special moves of
     * bare hands.
     */
    public static Optional<Component> whyClosed(SkillContainer slot) {
        if (!isSorcerer()) {
            return Optional.empty();
        }
        if (slot.getSlot() == SkillSlots.WEAPON_INNATE) {
            return SpecialSlot.isWeaponSkillClosed(slot.getExecutor()) ? Optional.of(Component.translatable(WEAPON_SKILL_KEY)) : Optional.empty();
        }
        return SorcererSkills.isLocked(slot) ? Optional.of(isLocked(slot.getSlot().category())) : Optional.empty();
    }

    /**
     * What a locked slot does for the player. A closed slot opens no page of its skill, so this is
     * told beside {@link #whyClosed}. Empty for the slot of a weapon's skill, which does nothing.
     */
    public static Optional<Component> aboutClosed(SkillContainer slot) {
        return SorcererSkills.isLocked(slot) ? Optional.of(Component.translatable(
            "gui.epicfight_sorcery." + slot.getSlot().category().toString().toLowerCase(Locale.ROOT) + "_locked.about")) : Optional.empty();
    }

    /**
     * Why this player cannot equip a skill, whatever slot is free: every slot of its kind is
     * closed, it is a skill that only a Sorcerer is given, or one that no Sorcerer may use.
     */
    public static Optional<Component> whyForbidden(Skill skill) {
        if (isSorcerer() && SorcererSkills.isForbidden(skill)) {
            return Optional.of(Component.translatable(SorcererSkills.FORBIDDEN_KEY));
        }
        return SorcererSkills.isOnlyForSorcerers(skill) || everySlotIsClosed(skill.getCategory())
            ? Optional.of(isLocked(skill.getCategory())) : Optional.empty();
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

    private static Component isLocked(SkillCategory category) {
        return Component.translatable(SorcererSkills.lockedKey(category));
    }
}
