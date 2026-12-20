package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The cursed energy bar and number: how much cursed energy a Sorcerer holds in total. It stands
 * next to the {@link BufferBar}, which shows only the part already charged for the next hit.
 * <p>
 * Without it a player cannot see why the Charge key stops working: the Buffer is paid from this
 * pool. The bar shows the pool against its capacity, a small mark on its frame shows the reserve
 * the pool creeps back to out of combat, and the number above says the exact amount.
 * <p>
 * The client only draws. The amount arrives in the player data's packet. The capacity and the
 * reserve are server config values, which NeoForge sends to every client that joins.
 */
public final class CePoolBar {
    private CePoolBar() {}

    // Colors are written as 0xAARRGGBB: opacity, red, green, blue. FF is fully opaque.

    /** Tunes the one-pixel frame around the bar. */
    private static final int FRAME_COLOR = 0xFF000000;
    /** Tunes the empty part of the bar. */
    private static final int EMPTY_COLOR = 0xFF1E1E2A;
    /** Tunes the filled part: violet, so it cannot be mixed up with the blue Buffer bar. */
    private static final int FILL_COLOR = 0xFF8A5CFF;
    /** Tunes the reserve mark on the frame. */
    private static final int RESERVE_MARK_COLOR = 0xFFE0D4FF;
    /** Tunes the number. The same violet, a little lighter so it reads on dark ground. */
    private static final int TEXT_COLOR = 0xFFB9A0FF;

    /** Called by Minecraft every frame as one layer of the HUD. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        // The same rules as the Buffer bar: hidden with F1, for a spectator and for a Human.
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        SorceryView view = SorceryPlayers.view(player);
        if (!view.isSorcerer()) {
            return;
        }

        // A server config has no values for a moment while a world is joined. Then the bar is
        // drawn empty and without a mark; the number does not need the config.
        boolean configReady = SorceryConfig.SPEC.isLoaded();
        float capacity = configReady ? SorceryConfig.CE_CAPACITY.get().floatValue() : 0.0F;
        float reserve = configReady ? SorceryConfig.CE_RESERVE.get().floatValue() : 0.0F;

        boolean onLeftSide = player.getMainArm() == HumanoidArm.RIGHT;
        boolean offhandSlotShown = !player.getOffhandItem().isEmpty();
        int bufferBarX = BufferBarLayout.x(graphics.guiWidth(), onLeftSide, offhandSlotShown);
        int x = CePoolBarLayout.x(bufferBarX, onLeftSide);
        int y = BufferBarLayout.y(graphics.guiHeight());

        // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
        graphics.fill(x, y, x + BufferBarLayout.WIDTH, y + BufferBarLayout.HEIGHT, FRAME_COLOR);
        int innerLeft = x + 1;
        int innerRight = x + BufferBarLayout.WIDTH - 1;
        int innerTop = y + 1;
        int innerBottom = y + BufferBarLayout.HEIGHT - 1;
        graphics.fill(innerLeft, innerTop, innerRight, innerBottom, EMPTY_COLOR);

        // The bar fills from the bottom up.
        int filled = CePoolBarLayout.filledPixels(view.cursedEnergy(), capacity);
        if (filled > 0) {
            graphics.fill(innerLeft, innerBottom - filled, innerRight, innerBottom, FILL_COLOR);
        }

        // The reserve mark: one light pixel on each side of the frame, so it never hides the fill.
        int markRow = CePoolBarLayout.reserveMarkRow(reserve, capacity);
        if (markRow > 0) {
            int markY = innerBottom - markRow;
            graphics.fill(x, markY, innerLeft, markY + 1, RESERVE_MARK_COLOR);
            graphics.fill(innerRight, markY, x + BufferBarLayout.WIDTH, markY + 1, RESERVE_MARK_COLOR);
        }

        // The exact amount, above the two bars. The last argument draws the usual dark shadow.
        String text = CePoolBarLayout.text(view.cursedEnergy());
        int textX = CePoolBarLayout.textX(bufferBarX, minecraft.font.width(text), onLeftSide);
        graphics.drawString(minecraft.font, text, textX, CePoolBarLayout.textY(y), TEXT_COLOR, true);
    }
}
