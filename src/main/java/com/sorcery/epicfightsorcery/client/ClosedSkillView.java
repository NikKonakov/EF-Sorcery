package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.client.book.ClosedArt;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.client.gui.screen.SkillEditScreen;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Draws a closed slot and a forbidden skill in Epic Fight's skill screen, over what Epic Fight has
 * drawn there: chains, a padlock and cursed fire ({@link ClosedArt}). In a fight it draws the
 * closed skill of a weapon, with the chains alone. It decides nothing. What is
 * closed, and why, is answered by {@link SkillLocks}, and which skill a weapon loses by {@link SpecialSlot}. At the end of a button's own drawing the
 * mixin {@code SkillRowButtonMixin} calls this class, and {@code SkillSlotButtonMixin} does so
 * through {@link GuardSkillLock}, which adds the text under the mouse.
 */
public final class ClosedSkillView {
    private ClosedSkillView() {}

    /** Epic Fight's icon size on this screen, and how its textures are cut. */
    private static final int ICON = 16;
    private static final int TEXTURE = 128;
    /** Where Epic Fight puts the icon and the name on a row. */
    private static final int ROW_ICON_X = 5;
    private static final int ROW_ICON_Y = 4;
    private static final int ROW_NAME_X = 26;
    private static final int ROW_NAME_Y = 2;

    /** How strong the icon behind the chains is. */
    private static final float ICON_STRENGTH = 0.6F;
    /** In a fight the icon has no dark ground behind it, so it is stronger there, and a little gray. */
    private static final float FIGHT_STRENGTH = 0.9F;
    private static final float FIGHT_LIGHT = 0.85F;
    private static final int NAME = 0xFFB9AECF;

    /** One of the squares at the left edge. */
    public static void drawSlot(GuiGraphics graphics, AbstractWidget square, SkillContainer slot) {
        int x = square.getX();
        int y = square.getY();
        long millis = Util.getMillis();
        ClosedArt art = ClosedArt.slot(slot.getSlotId());
        // drawManaged sends the many small rectangles to the graphics card in one go.
        graphics.drawManaged(() -> art.drawGround(graphics::fill, x, y, millis, square.isHovered()));
        drawIcon(graphics, slot.isEmpty() ? SkillEditScreen.EMPTY_SKILL_SLOT_ICON : slot.getSkill().getSkillTexture(), x + 1, y + 1, ICON, 1.0F, ICON_STRENGTH);
        graphics.drawManaged(() -> {
            art.drawFlames(graphics::fill, x, y, millis);
            art.drawChains(graphics::fill, x, y, millis);
        });
    }

    /** One row of the list of skills. */
    public static void drawRow(GuiGraphics graphics, AbstractWidget row, Skill skill) {
        int x = row.getX();
        int y = row.getY();
        long millis = Util.getMillis();
        ClosedArt art = ClosedArt.row(skill.getTranslationKey().hashCode());
        int iconX = x + ROW_ICON_X;
        int iconY = y + ROW_ICON_Y;
        graphics.drawManaged(() -> {
            art.drawGround(graphics::fill, x, y, millis, row.isHoveredOrFocused());
            art.drawFlames(graphics::fill, x, y, millis);
            graphics.fill(iconX - 1, iconY - 1, iconX + ICON + 1, iconY + ICON + 1, ClosedArt.INK);
        });
        drawIcon(graphics, skill.getSkillTexture(), iconX, iconY, ICON, 1.0F, ICON_STRENGTH);
        graphics.drawString(Minecraft.getInstance().font, row.getMessage(), x + ROW_NAME_X, y + ROW_NAME_Y, NAME, false);
        graphics.drawManaged(() -> art.drawChains(graphics::fill, x, y, millis));
    }

    /**
     * In a fight, at the place of the weapon skill's icon: the skill the weapon would have, gray, in
     * chains. Nothing while the slot is open, or for the moment in which it still holds a skill.
     */
    public static void drawWeaponSkill(GuiGraphics graphics, int x, int y) {
        LocalPlayerPatch patch = EpicFightCapabilities.getLocalPlayerPatch(Minecraft.getInstance().player);
        if (patch == null || !patch.getSkill(SkillSlots.WEAPON_INNATE).isEmpty()) {
            return;
        }
        SpecialSlot.closedWeaponSkill(patch).ifPresent(skill -> {
            drawIcon(graphics, skill.getSkillTexture(), x, y, ClosedArt.FIGHT_ICON, FIGHT_LIGHT, FIGHT_STRENGTH);
            graphics.drawManaged(() -> ClosedArt.drawOnFightIcon(graphics::fill, x, y));
        });
    }

    private static void drawIcon(GuiGraphics graphics, ResourceLocation icon, int x, int y, int size, float light, float strength) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(light, light, light, strength);
        graphics.blit(icon, x, y, size, size, 0, 0, TEXTURE, TEXTURE, TEXTURE, TEXTURE);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}
