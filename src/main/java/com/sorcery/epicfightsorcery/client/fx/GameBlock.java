package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws a block of the game that does not stand in the world, with the green its grass has in this place. */
final class GameBlock {
    private GameBlock() {}

    private static final long SAME_PICTURE = 42L;

    /** @param pose the block goes from 0 to 1 in it @param place whose land gives grass and leaves their colour */
    static void draw(BlockState state, Level level, BlockPos place, PoseStack pose, MultiBufferSource buffers, int light) {
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        BakedModel model = blocks.getBlockModel(state);
        int color = Minecraft.getInstance().getBlockColors().getColor(state, level, place, 0);
        for (RenderType layer : model.getRenderTypes(state, RandomSource.create(SAME_PICTURE), ModelData.EMPTY)) {
            blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderTypeHelper.getEntityRenderType(layer, false)), state, model,
                (color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, layer);
        }
    }
}
