package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.VanishView;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The moment in which the camera has its place for the next picture, whoever gave it: Minecraft, or Epic Fight's view over the
 * shoulder. {@code require = 0}: if another mod has rebuilt this method, the game still starts, and only the glide of
 * {@link VanishView} is missing then. {@code GameRendererMixinTest} looks for the place in the Minecraft the mod is built against.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Shadow
    @Final
    private Camera mainCamera;

    @Inject(method = "renderLevel", require = 0, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V"))
    private void sorcery$cameraIsPlaced(DeltaTracker ticks, CallbackInfo callback) {
        VanishView.afterCameraPlaced(this.mainCamera, ticks.getGameTimeDeltaPartialTick(true));
    }
}
