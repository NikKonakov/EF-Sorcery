package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.BareHandGuard;
import java.lang.ref.WeakReference;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The sign of a Sorcerer's guard, in the place of Epic Fight's shield with "x1.4" on it: crossed arms, or a shield
 * when he blocks with a weapon (the author, Dec 26). It comes with the first blocked blow. Cracks run through it, the
 * more the nearer the guard is to breaking ({@link GuardCracks}); a broken guard makes it fall apart, and a guard
 * that was lowered in time lets the cracks close. It keeps its full color in every state.
 */
public final class GuardSign {
    private GuardSign() {}

    /**
     * The picture. A row each for the arms and the shield; in a row the four steps of the cracks, the light of the
     * cracks of steps 1 to 3, and the ten pieces of the broken sign.
     */
    private static final ResourceLocation PICTURE =
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "textures/gui/hud/guard_sign.png");
    static final int PICTURE_WIDTH = 512;
    static final int PICTURE_HEIGHT = 64;
    static final int CELL = 26;
    static final int GLINTS = GuardCracks.LAST + 1;
    static final int PIECES = GLINTS + GuardCracks.LAST;
    /** Epic Fight's place for an icon is 24 wide: the frame reaches one pixel over it. */
    private static final int OVER = 1;

    /** Tunes where each piece flies: pixels per second to the right and down at the start, and how fast it then falls. */
    static final float[][] FLIGHT = {{-21, -48}, {0, -45}, {20, -41}, {-13, -29}, {10, -31}, {-23, -24}, {-9, -17}, {16, -12}, {-17, -10}, {7, -11}};
    private static final float FALL = 190.0F;

    private static final GuardCracks CRACKS = new GuardCracks();
    private static GuardCracks.Now now = GuardCracks.Now.NOTHING;
    /** Whose guard {@link #CRACKS} has seen. */
    private static WeakReference<Player> seen = new WeakReference<>(null);

    /**
     * Epic Fight asks this in every frame, before it draws.
     *
     * @param breaking the clip of a broken guard plays
     */
    public static boolean isSeen(SkillContainer guard, boolean breaking) {
        PlayerPatch<?> patch = guard.getExecutor();
        Player player = patch.getOriginal();
        if (seen.get() != player) {
            seen = new WeakReference<>(player);
            CRACKS.forget();
        }
        now = CRACKS.update(guard.getDataManager().getDataValue(EpicFightSkillDataKeys.PENALTY), patch.getStamina(), breaking, Util.getMillis());
        return now.seen();
    }

    /** From the corner of Epic Fight's place for an icon. */
    public static void draw(SkillContainer guard, GuiGraphics graphics, int x, int y) {
        int row = BareHandGuard.blocksWithArms(guard.getExecutor().getPrimaryItemCapability()) ? 0 : 1;
        int left = x - OVER;
        int top = y - OVER;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (now.falling() >= 0.0F) {
            float seconds = now.falling() * GuardCracks.FALL_MILLIS / 1000.0F;
            for (int piece = 0; piece < FLIGHT.length; piece++) {
                // The second half of the fall: they fade.
                cell(graphics, PIECES + piece, row, left + Math.round(FLIGHT[piece][0] * seconds),
                    top + Math.round(FLIGHT[piece][1] * seconds + FALL * seconds * seconds / 2.0F), Math.min(1.0F, 2.0F - 2.0F * now.falling()));
            }
        } else {
            int step = (int) now.cracks();
            cell(graphics, step, row, left, top, 1.0F);
            if (now.cracks() > step) {
                cell(graphics, step + 1, row, left, top, now.cracks() - step);
            }
            if (now.glint() > 0.0F && step > GuardCracks.WHOLE && !Minecraft.getInstance().options.hideLightningFlash().get()) {
                cell(graphics, GLINTS + step - 1, row, left, top, now.glint());
            }
        }
        RenderSystem.disableBlend();
    }

    private static void cell(GuiGraphics graphics, int column, int row, int x, int y, float strength) {
        graphics.setColor(1.0F, 1.0F, 1.0F, strength);
        graphics.blit(PICTURE, x, y, (float) (column * CELL), (float) (row * CELL), CELL, CELL, PICTURE_WIDTH, PICTURE_HEIGHT);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
