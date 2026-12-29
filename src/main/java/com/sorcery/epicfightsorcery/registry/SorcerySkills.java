package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.special.StyleSpecialSkill;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import yesman.epicfight.registry.EpicFightRegistries;
import yesman.epicfight.skill.Skill;

/**
 * The mod's own Epic Fight skills. First use of this registry in the repo.
 * <p>
 * A skill needs three more files: its numbers in {@code data/<mod id>/skill_parameters/<name>.json},
 * its icon in {@code assets/<mod id>/textures/gui/skills/<category>/<name>.png}, and its name and
 * text in the language file as {@code skill.<mod id>.<name>} and {@code skill.<mod id>.<name>.tooltip}.
 */
public final class SorcerySkills {
    private SorcerySkills() {}

    public static final DeferredRegister<Skill> REGISTRY =
        DeferredRegister.create(EpicFightRegistries.Keys.SKILL, EpicFightSorcery.MOD_ID);

    /** {@code epicfight_sorcery:ce_guard}: the block of every Sorcerer. The id is in players' saves, so it never changes. */
    public static final DeferredHolder<Skill, CeGuardSkill> CE_GUARD =
        REGISTRY.register("ce_guard", key -> CeGuardSkill.createBuilder().build(key));

    /** {@code epicfight_sorcery:style_dodge}: the dash and the dodges of the bare-hand fighting styles. In players' saves too. */
    public static final DeferredHolder<Skill, StyleDodgeSkill> STYLE_DODGE =
        REGISTRY.register("style_dodge", key -> StyleDodgeSkill.createBuilder().build(key));

    /** {@code epicfight_sorcery:style_special}: the special moves of the bare-hand fighting styles, one skill for all of them. */
    public static final DeferredHolder<Skill, StyleSpecialSkill> STYLE_SPECIAL =
        REGISTRY.register("style_special", key -> new StyleSpecialSkill.Builder().build(key));
}
