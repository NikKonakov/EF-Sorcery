package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.EarlyPunch;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.skill.SkillSlots;

/**
 * Keeps a click for the next punch until the running hit lets it through.
 * <p>
 * When a key comes too early, Epic Fight notes it in {@code reserveKey} and tries it again in each of
 * the next 8 ticks. The number is written into the method, and no event or setting changes it. The
 * mixin runs at the end of that method and makes the note last longer, only for the attack key and only
 * during a ground hit of the mod's fighting styles ({@link EarlyPunch}).
 * <p>
 * It is in the list {@code client} of {@code epicfight_sorcery.mixins.json}: a dedicated server has no
 * {@code ControlEngine}. {@code remap = false}: the target is a class of Epic Fight, so its names are
 * never translated. {@code ControlEngineMixinTest} checks that the names below exist.
 */
@Mixin(value = ControlEngine.class, remap = false)
public abstract class ControlEngineMixin {

    @Shadow
    private int reserveCounter;

    @Shadow
    private LocalPlayerPatch playerpatch;

    @Inject(method = "reserveKey(Lyesman/epicfight/skill/SkillSlot;Lnet/minecraft/client/KeyMapping;)V", at = @At("TAIL"))
    private void sorcery$keepTheEarlyPunch(SkillSlot slot, KeyMapping key, CallbackInfo callback) {
        if (slot == SkillSlots.COMBO_ATTACKS) {
            this.reserveCounter = EarlyPunch.ticksToKeep(this.playerpatch, this.reserveCounter);
        }
    }
}
