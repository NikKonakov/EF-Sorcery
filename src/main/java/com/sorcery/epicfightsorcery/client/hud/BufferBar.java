package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The Buffer bar (design doc section 11, roadmap step 2.5). It shows how much charge a Sorcerer
 * holds for the next hit. Its twin {@link CePoolBar} shows the cursed energy that charge is paid from.
 * <p>
 * It is drawn with plain rectangles, in the shape of Epic Fight's thin stamina bar, so the mod
 * ships no texture for it and uses none of Epic Fight's. A Human has no bar.
 * <p>
 * The client only draws. The Buffer is decided on the server and arrives in the player data's
 * packet; this class reads the last copy with {@code SorceryPlayers.view}.
 */
public final class BufferBar {
    private BufferBar() {}

    // Colors are written as 0xAARRGGBB: opacity, red, green, blue. FF is fully opaque.

    /** Tunes the one-pixel frame around the bar. */
    private static final int FRAME_COLOR = 0xFF000000;
    /** Tunes the empty part of the bar. */
    private static final int EMPTY_COLOR = 0xFF1E1E2A;
    /** Tunes the filled part: the blue of cursed energy. */
    private static final int FILL_COLOR = 0xFF3D8BFF;
    /** Tunes the filled part of a completely full Buffer, so "ready" stands out. */
    private static final int FULL_COLOR = 0xFFB8DCFF;

    /** Called by Minecraft every frame as one layer of the HUD. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        // hideGui is F1. A spectator has no hotbar to stand next to.
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        SorceryView view = SorceryPlayers.view(player);
        if (!view.isSorcerer()) {
            return;
        }

        // Vanilla draws the offhand slot on the side opposite the main hand, and only while
        // something is in the offhand.
        boolean onLeftSide = player.getMainArm() == HumanoidArm.RIGHT;
        boolean offhandSlotShown = !player.getOffhandItem().isEmpty();
        int x = BufferBarLayout.x(graphics.guiWidth(), onLeftSide, offhandSlotShown);
        int y = BufferBarLayout.y(graphics.guiHeight());

        // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
        graphics.fill(x, y, x + BufferBarLayout.WIDTH, y + BufferBarLayout.HEIGHT, FRAME_COLOR);
        int innerLeft = x + 1;
        int innerRight = x + BufferBarLayout.WIDTH - 1;
        int innerTop = y + 1;
        int innerBottom = y + BufferBarLayout.HEIGHT - 1;
        graphics.fill(innerLeft, innerTop, innerRight, innerBottom, EMPTY_COLOR);

        // The bar fills from the bottom up.
        int filled = BufferBarLayout.filledPixels(view.buffer());
        if (filled > 0) {
            int color = filled == BufferBarLayout.INNER_HEIGHT ? FULL_COLOR : FILL_COLOR;
            graphics.fill(innerLeft, innerBottom - filled, innerRight, innerBottom, color);
        }
    }
}
