package com.sorcery.epicfightsorcery.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import yesman.epicfight.client.gui.screen.SkillBookScreen;
import yesman.epicfight.skill.Skill;

/** Lets {@code client/GuardSkillLock} read which skill an open skill book is about; the field is protected. */
@Mixin(value = SkillBookScreen.class, remap = false)
public interface SkillBookScreenAccessor {

    @Accessor("skill")
    Skill sorcery$skill();
}
