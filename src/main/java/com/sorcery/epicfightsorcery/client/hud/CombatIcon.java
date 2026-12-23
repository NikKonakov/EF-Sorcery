package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The combat icon: three cow skulls, one looking at the player and one to each side, with cursed
 * marks painted on the face of the middle one and the words "IN COMBAT" below. The author asked
 * for it on 2026-12-22 in place of the label in the corner of the screen.
 * <p>
 * It stands in the middle of the screen's width, between the crosshair and the top edge.
 * {@link CombatIndicator} says when there is a fight, {@link CombatIconMotion} how the icon
 * comes and goes, and this class draws.
 * <p>
 * To change the drawing, change the picture and no code. {@code combat_icon.png} holds four
 * layers of the icon's full size, one below the other: the left skull, the right skull, the
 * middle one with the words, and the light on top of all three. The words are part of the
 * picture because Minecraft's own letters would be as wide as the whole icon.
 */
final class CombatIcon {
    private CombatIcon() {}

    private static final ResourceLocation PICTURE =
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "textures/gui/combat_icon.png");

    /** The size of the icon, and of one layer of the picture. */
    static final int WIDTH = 41;
    static final int HEIGHT = 25;
    /** The layers, in their order in the picture. */
    static final int LEFT = 0;
    static final int RIGHT = 1;
    static final int MIDDLE = 2;
    static final int LIGHT = 3;
    static final int LAYERS = 4;

    /**
     * Tunes how high the icon stands: its middle is at this share of the screen's height, where
     * the crosshair is at 0.5. At the smallest screen Minecraft allows (240 high) it fits
     * between two boss bars and the large title in the middle of the screen.
     */
    static final float HEIGHT_SHARE = 0.27F;
    /** Tunes how far inside the outer skulls start when they slide out from behind the middle one. */
    private static final int HIDDEN_BEHIND = 7;

    private static final CombatIconMotion MOTION = new CombatIconMotion();

    static void register() {
        // Not the id "combat" of the old label: the player's saved place, size and "hidden" were
        // choices about a label in the corner, and would put this icon there.
        UiBuilder.element(HudSpots.COMBAT_ICON)
            .name("ui.epicfight_sorcery.combat_icon")
            .about("ui.epicfight_sorcery.combat_icon.about")
            .size(WIDTH, HEIGHT)
            .place(UiPlace.middle(HEIGHT_SHARE))
            .shownWhen(CombatIcon::isShown)
            // Not over everything: the list of players and the large title lie over the icon.
            .above(VanillaGuiLayers.CROSSHAIR)
            // On a small screen the lines of the F3 screen reach the middle.
            .stepsAsideForF3()
            .draw(CombatIcon::draw)
            .register();
    }

    /** Longer than the fight itself: the icon still fades after it. */
    private static boolean isShown() {
        MOTION.update(CombatIndicator.isFighting(), Util.getMillis());
        return MOTION.isShown();
    }

    private static void draw(GuiGraphics graphics, UiSize size) {
        CombatIconMotion.Look look = MOTION.lookAt(CombatIndicator.isFighting(), Util.getMillis());
        // The picture is drawn at once and not collected, so the blend mode and the opacity set
        // here are the ones it uses.
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1.0F, 1.0F, 1.0F, look.opacity());
        int inside = Math.round((1.0F - look.spread()) * HIDDEN_BEHIND);
        if (look.spread() > 0.0F) {
            // Before that they are behind the middle skull and would show through it while the icon fades in.
            layer(graphics, LEFT, inside);
            layer(graphics, RIGHT, -inside);
        }
        layer(graphics, MIDDLE, 0);
        graphics.setColor(1.0F, 1.0F, 1.0F, look.opacity() * look.light());
        layer(graphics, LIGHT, 0);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void layer(GuiGraphics graphics, int layer, int x) {
        // blit(picture, x, y, start in the picture, size to draw, size of the whole picture)
        graphics.blit(PICTURE, x, 0, 0.0F, (float) layer * HEIGHT, WIDTH, HEIGHT, WIDTH, LAYERS * HEIGHT);
    }
}
