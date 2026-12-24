package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.client.SpecialSlotIcon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.skill.SkillCategories;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.weaponinnate.WeaponInnateSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The key for the special moves. Epic Fight gives a weapon one skill of its own ("weapon innate
 * skill") with a key of its own: by default the attack button held down a moment longer. A
 * Sorcerer's bare hands get this skill there, so the specials need no new key (build plan,
 * decision 2.4). {@link SpecialSlot} puts it into the slot.
 * <p>
 * It costs no stamina and has no cooldown. What limits it is the time a special takes and, for its
 * energy, the Focus. Which move comes is decided on the server ({@link SpecialMoves#start}).
 */
public class StyleSpecialSkill extends WeaponInnateSkill {

    /** Epic Fight's builder, filled in. The resource is "none", the default. */
    public static class Builder extends WeaponInnateSkill.Builder<Builder> {
        public Builder() {
            super(StyleSpecialSkill::new);
            this.setCategory(SkillCategories.WEAPON_INNATE);
        }
    }

    public StyleSpecialSkill(Builder builder) {
        super(builder);
    }

    /**
     * Epic Fight's own version asks the held item for its skill. An empty hand is no item and has
     * none, so the bare hands are asked here. Runs on the client before it sends the key press and
     * again on the server. When the answer is no, Epic Fight keeps the press for 8 ticks and asks
     * again: pressed a little early, the special still comes.
     */
    @Override
    public boolean canExecute(SkillContainer container) {
        return checkExecuteCondition(container) && SpecialMoves.mayFollow(container.getExecutor());
    }

    /** Also decides whether the icon is drawn bright: is there a move for what the player does now? */
    @Override
    public boolean checkExecuteCondition(SkillContainer container) {
        return SpecialMoves.moveNow(container.getExecutor()).isPresent();
    }

    /**
     * The icon of the move the key gives now. Epic Fight calls this only on a client, in every frame,
     * and draws the picture gray while {@link #checkExecuteCondition} says no.
     */
    @Override
    public ResourceLocation getSkillTexture() {
        return SpecialSlotIcon.now().orElseGet(super::getSkillTexture);
    }

    /** Epic Fight allows no skill in the air; the elbow drop and Mahito's leap down are two. {@link SpecialRules#situation} has the rest. */
    @Override
    public boolean isExecutableState(PlayerPatch<?> executor) {
        return !executor.getOriginal().isSpectator() && executor.getEntityState().canUseSkill();
    }

    @Override
    public void executeOnServer(SkillContainer container, CompoundTag arguments) {
        // First Epic Fight's part: it lowers a raised guard and tells the player's client.
        super.executeOnServer(container, arguments);
        SpecialMoves.start(container.getServerExecutor());
    }
}
