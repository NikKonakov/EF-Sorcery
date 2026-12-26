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
 * mixin runs at the end of that method and makes the note last longer during a ground hit or a special of the mod's
 * fighting styles. Before Epic Fight tries the note again, it lets go of one that has become pointless, and keeps
 * one that waits for the end of a special after which the series goes on. All of these rules are in {@link EarlyPunch}.
 * <p>
 * It is in the list {@code client} of {@code epicfight_sorcery.mixins.json}: a dedicated server has no
 * {@code ControlEngine}. {@code remap = false}: the target is a class of Epic Fight, so its names are
 * never translated. Like {@link ClientAnimatorMixin} it must fit the Epic Fight the mod is built against;
 * {@code ControlEngineMixinTest} fails in the build when an update has renamed something here.
 */
@Mixin(value = ControlEngine.class, remap = false)
public abstract class ControlEngineMixin {

    @Shadow
    private int reserveCounter;

    @Shadow
    private SkillSlot reservedOrHoldingSkillSlot;

    @Shadow
    private LocalPlayerPatch playerpatch;

    @Inject(method = "reserveKey(Lyesman/epicfight/skill/SkillSlot;Lnet/minecraft/client/KeyMapping;)V", at = @At("TAIL"))
    private void sorcery$keepTheEarlyPunch(SkillSlot slot, KeyMapping key, CallbackInfo callback) {
        this.reserveCounter = EarlyPunch.ticksToKeep(this.playerpatch, slot == SkillSlots.COMBO_ATTACKS, this.reserveCounter);
    }

    @Inject(method = "handleEpicFightKeyMappings()V", at = @At("HEAD"))
    private void sorcery$keepOrLetGo(CallbackInfo callback) {
        this.reserveCounter = EarlyPunch.ticksLeft(this.playerpatch, this.reservedOrHoldingSkillSlot, this.reserveCounter);
    }
}
