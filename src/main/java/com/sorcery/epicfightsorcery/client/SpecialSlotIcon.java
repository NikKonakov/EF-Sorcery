package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.special.SpecialIcons;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.skill.SkillContainer;

/**
 * Draws the slot of the special moves: the icon of the move a press gives now, in its own colors
 * while a press works and gray while it does not.
 * <p>
 * Epic Fight's own drawing is not used. In 21.17.3 it paints a skill that is ready blue, which makes
 * the four styles look alike, and leaves one that is not in full color. It could also draw a
 * cooldown, charges and a time left around the icon; the special moves have none of them. Since
 * nothing of it is called, a newer Epic Fight that draws its icons differently changes nothing here.
 */
public final class SpecialSlotIcon {
    private SpecialSlotIcon() {}

    /** The size of Epic Fight's slot, in pixels of the interface. */
    private static final int SIZE = 32;

    /** A gray icon is also darker and lets a little of the world through, so that it does not read as a white sign. */
    private static final float GRAY_LIGHT = 0.65F;
    private static final float GRAY_OPACITY = 0.85F;

    /** Called in every frame while the skill is in the slot. The slot's sliding in and out is in the pose already. */
    public static void draw(SkillContainer slot, GuiGraphics graphics, int x, int y) {
        // None for the moment between a weapon leaving the hand and the slot being emptied: the skill's own icon.
        ResourceLocation icon = SpecialMoves.moveShown(slot.getExecutor()).map(SpecialIcons::of)
            .orElseGet(slot.getSkill()::getSkillTexture);
        boolean works = !slot.isDisabled() && slot.getSkill().checkExecuteCondition(slot);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (!works) {
            graphics.setColor(GRAY_LIGHT, GRAY_LIGHT, GRAY_LIGHT, GRAY_OPACITY);
        }
        // The whole picture, whatever its size: from 0, 0 one whole of one whole.
        graphics.blit(works ? icon : grayOf(icon), x, y, SIZE, SIZE, 0.0F, 0.0F, 1, 1, 1, 1);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /** The gray copy of an icon, made the first time it is asked for. */
    private static ResourceLocation grayOf(ResourceLocation icon) {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        ResourceLocation gray = icon.withSuffix("/gray");
        if (textures.getTexture(gray, null) == null) {
            textures.register(gray, new GrayTexture(icon));
        }
        return gray;
    }
}
