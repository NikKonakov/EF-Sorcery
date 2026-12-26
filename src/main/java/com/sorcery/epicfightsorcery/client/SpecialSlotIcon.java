package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.special.SpecialIcons;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.skill.SkillContainer;

/**
 * Draws the slot of the special moves: the icon of the move a press gives now, with the movement
 * key that is held, in its own colors while a press works and gray while it does not. A soft shadow behind it keeps the sign readable on
 * grass, stone and lava.
 * <p>
 * Epic Fight's own drawing is not used. In 21.17.3 it paints a skill that is ready blue, which makes
 * the four styles look alike, and leaves one that is not in full color. It could also draw a
 * cooldown, charges and a time left around the icon; the special moves have none of them. Since
 * nothing of it is called, a newer Epic Fight that draws its icons differently changes nothing here.
 */
public final class SpecialSlotIcon {
    private SpecialSlotIcon() {}

    /** The sign with its dark edge: one pixel more than Epic Fight's slot of 32 on every side. */
    private static final int SIGN = 34;
    private static final int SIGN_OVER = 1;

    /** The room for the shadow around the sign, on every side. */
    private static final int MARGIN = 7;

    /** Black with a little violet, as the edge of the signs. */
    private static final int SHADOW_COLOR = 0x0D0608;

    /** A gray icon is also darker, so that it does not read as a white sign. */
    private static final float GRAY_LIGHT = 0.8F;

    /** Called in every frame while the skill is in the slot. The slot's sliding in and out is in the pose already. */
    public static void draw(SkillContainer slot, GuiGraphics graphics, int x, int y) {
        // None for the moment between a weapon leaving the hand and the slot being emptied: the skill's own icon.
        ResourceLocation icon = SpecialMoves.moveShown(slot.getExecutor(), HeldKeys.now()).map(SpecialIcons::of)
            .orElseGet(slot.getSkill()::getSkillTexture);
        boolean works = !slot.isDisabled() && SpecialMoves.moveNow(slot.getExecutor(), HeldKeys.now()).isPresent();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        ResourceLocation shadow = DerivedTexture.of(icon, "shadow", SpecialSlotIcon::shadow);
        blit(graphics, shadow, x - SIGN_OVER - MARGIN, y - SIGN_OVER - MARGIN, SIGN + 2 * MARGIN);
        if (!works) {
            graphics.setColor(GRAY_LIGHT, GRAY_LIGHT, GRAY_LIGHT, 1.0F);
        }
        ResourceLocation sign = works ? icon : DerivedTexture.of(icon, "gray", SpecialSlotIcon::gray);
        blit(graphics, sign, x - SIGN_OVER, y - SIGN_OVER, SIGN);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /** The whole picture, whatever its size: from 0, 0 one whole of one whole. */
    private static void blit(GuiGraphics graphics, ResourceLocation picture, int x, int y, int size) {
        graphics.blit(picture, x, y, size, size, 0.0F, 0.0F, 1, 1, 1, 1);
    }

    private static NativeImage gray(NativeImage icon) {
        icon.applyToAllPixels(IconLook::gray);
        return icon;
    }

    /** The shadow alone, on a picture larger than the icon by the margin. The sign itself never moves for it. */
    private static NativeImage shadow(NativeImage icon) {
        // A resource pack may bring a larger picture; the shadow keeps its size on the screen.
        double scale = (double) icon.getWidth() / SIGN;
        int margin = (int) Math.round(MARGIN * scale);
        double[] distances = IconLook.distances(icon.getPixelsRGBA(), icon.getWidth(), icon.getHeight(), margin);
        NativeImage shadow = new NativeImage(icon.getWidth() + 2 * margin, icon.getHeight() + 2 * margin, false);
        for (int i = 0; i < distances.length; i++) {
            int opacity = IconLook.shadow(distances[i] / scale);
            shadow.setPixelRGBA(i % shadow.getWidth(), i / shadow.getWidth(), opacity << 24 | SHADOW_COLOR);
        }
        return shadow;
    }
}
