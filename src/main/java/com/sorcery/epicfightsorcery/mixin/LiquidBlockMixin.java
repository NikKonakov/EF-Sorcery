package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.energy.skills.SurfaceStride;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A fluid is a floor for a player with the {@link SurfaceStride}. The game's own way, {@code canStandOnFluid}, is no event and stands him half in the water. */
@Mixin(LiquidBlock.class)
public abstract class LiquidBlockMixin {

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void sorcery$carriesHim(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> callback) {
        if (SurfaceStride.isFloorFor(context, level, pos, state.getFluidState())) {
            callback.setReturnValue(SurfaceStride.floor());
        }
    }
}
