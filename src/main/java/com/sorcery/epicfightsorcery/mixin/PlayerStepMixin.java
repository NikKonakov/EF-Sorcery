package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.effects.sound.StyleSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game's own step is silent where the step of the clip is heard ({@link StyleSteps}). Only the sound: what a step tells
 * a sculk sensor goes on. NeoForge's event for sounds does not say that a sound is a step.
 */
@Mixin(Player.class)
public abstract class PlayerStepMixin {

    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
    private void sorcery$theClipTreads(BlockPos pos, BlockState block, CallbackInfo callback) {
        if (StyleSteps.replaceTheGamesStep((Player) (Object) this)) {
            callback.cancel();
        }
    }
}
