package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.chat.Component;
import yesman.epicfight.skill.SkillCategory;

/**
 * Skill categories the addon adds to Epic Fight (roadmap step 1.5). A category is a kind of
 * skill; a slot ({@link SorcerySkillSlots}) is a place on the player that holds one skill of a
 * category.
 * <p>
 * Epic Fight keeps one list of categories for all mods, so every name carries the
 * {@code SORCERY_} prefix. The name of a constant is also its id, in lowercase.
 */
public enum SorcerySkillCategories implements SkillCategory {

    /**
     * The Sorcerer's technique, for example the Zone skill of step 4.3.
     * <ul>
     *   <li>Not saved by Epic Fight: the mod's own player data decides which technique a player
     *       has and puts the skill back in the slot.</li>
     *   <li>Synchronized: other players' clients learn which skill is in the slot.</li>
     *   <li>Not learnable: skill books, the {@code /epicfight skill} command and the skill
     *       editor screen cannot change it.</li>
     * </ul>
     */
    SORCERY_TECHNIQUE(false, true, false),
    ;

    private final boolean shouldSave;
    private final boolean shouldSynchronize;
    private final boolean learnable;
    private final int id;

    SorcerySkillCategories(boolean shouldSave, boolean shouldSynchronize, boolean learnable) {
        this.shouldSave = shouldSave;
        this.shouldSynchronize = shouldSynchronize;
        this.learnable = learnable;
        // Epic Fight hands out one number per category across all mods. It is not Java's ordinal().
        this.id = SkillCategory.ENUM_MANAGER.assign(this);
    }

    @Override
    public boolean shouldSave() {
        return shouldSave;
    }

    @Override
    public boolean shouldSynchronize() {
        return shouldSynchronize;
    }

    @Override
    public boolean learnable() {
        return learnable;
    }

    @Override
    public int universalOrdinal() {
        return id;
    }

    /**
     * The name shown for the category. Epic Fight's default looks the key up under its own
     * namespace ({@code skill.epicfight.category...}); this keeps the text in our lang file.
     */
    @Override
    public Component getTranslationKey() {
        return Component.translatable("skill." + EpicFightSorcery.MOD_ID + ".category." + name().toLowerCase(java.util.Locale.ROOT));
    }
}
