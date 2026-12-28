package com.sorcery.epicfightsorcery.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The colour of the ground as the player sees it, for pieces of it that an effect draws. */
final class GroundColor {
    private GroundColor() {}

    /** The picture of grass and leaves is grey and gets its colour from the land: about so bright that grey is. */
    private static final double GREY = 0.62;

    /**
     * The colour this block has in this place, as red, green and blue.
     *
     * @param block the one that is really there ({@code combat/rules/FloorWave.blockAt})
     */
    static int of(Level level, BlockPos place, BlockState block) {
        int ofTheLand = Minecraft.getInstance().getBlockColors().getColor(block, level, place, 0);
        // A map paints grass lime, much brighter than the game does.
        return ofTheLand == -1 ? block.getMapColor(level, place).col : grey(ofTheLand >> 16) << 16 | grey(ofTheLand >> 8) << 8 | grey(ofTheLand);
    }

    private static int grey(int color) {
        return (int) ((color & 255) * GREY);
    }
}
