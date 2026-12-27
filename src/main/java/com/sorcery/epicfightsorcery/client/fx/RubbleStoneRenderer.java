package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sorcery.epicfightsorcery.energy.RubbleAnimation;
import com.sorcery.epicfightsorcery.energy.RubbleForm;
import com.sorcery.epicfightsorcery.entity.RubbleStone;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Draws the stone of the Rubble as plain blocks of the ground it came from: in his hands where the clip carries it, and turning over in the air once
 * it is thrown. The cursed energy in it is drawn by {@link RubbleEnergy}.
 */
final class RubbleStoneRenderer extends EntityRenderer<RubbleStone> {

    /** One cube of the stone, in the size the clip is drawn in: its middle to his right, up and back, its edge, and degrees it is turned about the upright. */
    private record Cube(float right, float up, float back, float edge, float turned, boolean isEarth) {}

    static final float EDGE_OF_THE_BLOCK = 0.90F;
    static final float EDGE_IN_THE_CHUNK = 1.0F;
    /** Epic Fight draws a player so much smaller than his model, and the stone with him. */
    private static final float DRAWN = 0.9375F;

    private static final List<Cube> BLOCK = List.of(new Cube(0.0F, 0.0F, 0.0F, EDGE_OF_THE_BLOCK, 0.0F, false));
    /** Two by two blocks, and the earth that hangs on their lower side. */
    private static final List<Cube> CHUNK = List.of(
        stone(-0.5F, -0.5F), stone(0.5F, -0.5F), stone(-0.5F, 0.5F), stone(0.5F, 0.5F),
        earth(-0.51F, -0.56F, 0.55F, 0.42F, -4.0F), earth(0.50F, -0.57F, 0.60F, 0.40F, 1.0F), earth(-0.50F, -0.57F, 0.14F, 0.40F, -3.0F),
        earth(0.52F, -0.56F, 0.18F, 0.42F, 2.0F), earth(-0.52F, -0.58F, -0.26F, 0.38F, -2.0F), earth(0.50F, -0.57F, -0.22F, 0.40F, 3.0F),
        earth(0.04F, -0.46F, -0.76F, 0.44F, -3.0F), earth(-0.70F, -0.48F, -0.70F, 0.50F, -16.0F), earth(0.66F, -0.56F, -0.74F, 0.44F, 21.0F),
        earth(0.30F, -0.55F, -0.56F, 0.26F, 8.0F), earth(-0.84F, -0.59F, 0.30F, 0.28F, -5.0F), earth(0.86F, -0.64F, 0.02F, 0.28F, -18.0F),
        earth(-0.86F, -0.53F, -0.24F, 0.30F, 19.0F));

    private final BlockRenderDispatcher blocks;

    RubbleStoneRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    private static Cube stone(float right, float back) {
        return new Cube(right * EDGE_IN_THE_CHUNK, 0.0F, back * EDGE_IN_THE_CHUNK, EDGE_IN_THE_CHUNK, 0.0F, false);
    }

    private static Cube earth(float right, float up, float back, float edge, float turned) {
        return new Cube(right * EDGE_IN_THE_CHUNK, up * EDGE_IN_THE_CHUNK, back * EDGE_IN_THE_CHUNK, edge * EDGE_IN_THE_CHUNK, turned, true);
    }

    @Override
    public void render(RubbleStone stone, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        RubbleEnergy.isSeen(stone);
        pose.pushPose();
        if (puts(pose, stone, partialTick)) {
            draw(stone, pose, buffers, light);
        }
        pose.popPose();
        super.render(stone, yaw, partialTick, pose, buffers, light);
    }

    /**
     * Turns and moves a drawing that begins at the stone's position to where the stone is seen: x to the right, y up, z back, its middle at 0.
     *
     * @return false when there is nothing to see
     */
    static boolean puts(PoseStack pose, RubbleStone stone, float partialTick) {
        if (stone.stage() != RubbleStone.Stage.FLYING) {
            return isCarried(stone, partialTick, pose);
        }
        turnsOver(pose, stone.getYRot(), stone.form().tilt(stone.flightSeconds(partialTick)));
        return true;
    }

    /** Puts the drawing into his hands. @return false when he is in no such move as far as this side knows: then there is nothing to see */
    private static boolean isCarried(RubbleStone stone, float partialTick, PoseStack pose) {
        LivingEntityPatch<?> patch = stone.owner() == null ? null : EpicFightCapabilities.getEntityPatch(stone.owner(), LivingEntityPatch.class);
        AnimationPlayer playing = patch == null ? null : patch.getAnimator().getPlayerFor(null);
        if (playing == null || !(playing.getRealAnimation().get() instanceof RubbleAnimation clip)) {
            return false;
        }
        // The drawing stands at the stone, and he is what it has to follow.
        Vec3 toHisFeet = patch.getOriginal().getPosition(partialTick).subtract(stone.getPosition(partialTick));
        pose.translate(toHisFeet.x, toHisFeet.y, toHisFeet.z);
        if (playing.getElapsedTime() >= clip.form().releases() && !playing.getAnimation().get().isLinkAnimation()) {
            // His clip is a moment ahead of the word that it flies: it waits where it leaves his hands.
            RubbleForm form = clip.form();
            Vec3 leaves = SpecialPaths.ahead(patch.getYRot()).scale(form.leavesAhead());
            pose.translate(leaves.x, form.leavesUp(), leaves.z);
            turnsOver(pose, patch.getYRot(), form.tilt(0.0F));
            return true;
        }
        OpenMatrix4f hands = LimbPlace.fromHisFeet(patch, patch.getAnimator().getPose(partialTick), RubbleAnimation.STONE, partialTick);
        pose.mulPose(OpenMatrix4f.exportToMojangMatrix(hands));
        // In the joint z points up, in a block y does.
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        return true;
    }

    /** @param tilt degrees its front edge hangs down */
    private static void turnsOver(PoseStack pose, float yaw, float tilt) {
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-tilt));
        pose.scale(DRAWN, DRAWN, DRAWN);
    }

    private void draw(RubbleStone stone, PoseStack pose, MultiBufferSource buffers, int light) {
        BlockState ground = stone.ground();
        BlockState earth = ground.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : ground;
        for (Cube cube : stone.form() == RubbleForm.CHUNK ? CHUNK : BLOCK) {
            pose.pushPose();
            pose.translate(cube.right(), cube.up(), cube.back());
            pose.mulPose(Axis.YP.rotationDegrees(cube.turned()));
            pose.scale(cube.edge(), cube.edge(), cube.edge());
            pose.translate(-0.5F, -0.5F, -0.5F);
            blocks.renderSingleBlock(cube.isEarth() ? earth : ground, pose, buffers, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RubbleStone stone) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
