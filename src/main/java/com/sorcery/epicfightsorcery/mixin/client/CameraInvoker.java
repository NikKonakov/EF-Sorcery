package com.sorcery.epicfightsorcery.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Opens the method that moves the camera. There is an event for where it looks, and none for where it is. */
@Mixin(Camera.class)
public interface CameraInvoker {

    @Invoker("setPosition")
    void sorcery$setPosition(Vec3 place);
}
