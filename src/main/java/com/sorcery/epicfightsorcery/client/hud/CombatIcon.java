package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.slf4j.Logger;

/**
 * The combat icon: three cow skulls, one looking at the player and one to each side, with cursed
 * marks painted on the face of the middle one and the words "IN COMBAT" below. The author asked
 * for it on 2026-12-22 in place of the label in the corner of the screen.
 * <p>
 * It stands in the middle of the screen's width, between the crosshair and the top edge.
 * {@link CombatIndicator} says when there is a fight, {@link CombatIconMotion} how the icon
 * comes and goes, {@link CombatIconAsh} how it burns to ash at the end, and this class draws.
 * <p>
 * To change the drawing, change the picture and no code. {@code combat_icon.png} holds five
 * layers of the icon's full size, one below the other: the left skull, the right skull, the
 * middle one with the words, and on top of all three the light of the eyes and their flare at the
 * start of a fight. The words are part of the picture because Minecraft's own letters would be as
 * wide as the whole icon.
 */
final class CombatIcon {
    private CombatIcon() {}

    private static final Logger LOGGER = LogUtils.getLogger();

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
    static final int FLARE = 4;
    static final int LAYERS = 5;

    /**
     * Tunes how high the icon stands: its middle is at this share of the screen's height, where
     * the crosshair is at 0.5. At the smallest screen Minecraft allows (240 high) it fits
     * between two boss bars and the large title in the middle of the screen.
     */
    static final float HEIGHT_SHARE = 0.27F;
    /** Tunes how far inside the outer skulls start when they slide out from behind the middle one. */
    private static final int HIDDEN_BEHIND = 7;

    /** Tunes when the icon only fades: "Distortion Effects" in Minecraft's accessibility settings is below this. */
    private static final double LITTLE_MOTION = 0.5;
    /** Tunes how strong the flare of the eyes is for a player who asked for fewer flashes or less motion. */
    private static final float GENTLE_FLARE = 0.35F;

    private static final CombatIconMotion MOTION = new CombatIconMotion();
    /** The icon's pixels as ash. Made when it is needed and dropped with the icon, so a new resource pack counts. */
    private static CombatIconAsh ash;
    /** A clock that stands still while the game is paused, and the time it was asked last. */
    private static long clockMillis;
    private static long askedMillis;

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

    /** Longer than the fight itself: the eyes still blink and the icon burns down after it. */
    private static boolean isShown() {
        MOTION.update(CombatIndicator.isFighting(), isGentle(), now());
        if (!MOTION.isShown()) {
            ash = null;
        }
        return MOTION.isShown();
    }

    /** The game time does not run in a paused game, so the fight goes on after it, and so does the icon. */
    private static long now() {
        long millis = Util.getMillis();
        if (!Minecraft.getInstance().isPaused()) {
            clockMillis += millis - askedMillis;
        }
        askedMillis = millis;
        return clockMillis;
    }

    /** The player asked Minecraft for fewer flashes or less moving about: no blinking, no flying ash and a weak flare then. */
    private static boolean isGentle() {
        Options options = Minecraft.getInstance().options;
        return options.hideLightningFlash().get() || options.screenEffectScale().get() < LITTLE_MOTION;
    }

    private static void draw(GuiGraphics graphics, UiSize size) {
        CombatIconMotion.Look look = MOTION.lookAt(CombatIndicator.isFighting(), isGentle(), now());
        if (look.burnt() <= 0.0F) {
            drawWhole(graphics, look, look.opacity());
        } else if (isGentle()) {
            drawWhole(graphics, look, look.opacity() * (1.0F - look.burnt()));
        } else {
            if (ash == null) {
                ash = new CombatIconAsh(readPicture());
            }
            // drawManaged sends all the small rectangles to the graphics card at once.
            graphics.drawManaged(() -> ash.draw(graphics::fill, look.burnt()));
        }
    }

    private static void drawWhole(GuiGraphics graphics, CombatIconMotion.Look look, float opacity) {
        // The picture is drawn at once and not collected, so the blend mode and the opacity set
        // here are the ones it uses.
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1.0F, 1.0F, 1.0F, opacity);
        int inside = Math.round((1.0F - look.spread()) * HIDDEN_BEHIND);
        if (look.spread() > 0.0F) {
            // Before that they are behind the middle skull and would show through it while the icon fades in.
            layer(graphics, LEFT, inside);
            layer(graphics, RIGHT, -inside);
        }
        layer(graphics, MIDDLE, 0);
        graphics.setColor(1.0F, 1.0F, 1.0F, opacity * look.light());
        layer(graphics, LIGHT, 0);
        if (look.flare() > 0.0F) {
            graphics.setColor(1.0F, 1.0F, 1.0F, opacity * look.flare() * (isGentle() ? GENTLE_FLARE : 1.0F));
            layer(graphics, FLARE, 0);
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void layer(GuiGraphics graphics, int layer, int x) {
        // blit(picture, x, y, start in the picture, size to draw, size of the whole picture)
        graphics.blit(PICTURE, x, 0, 0.0F, (float) layer * HEIGHT, WIDTH, HEIGHT, WIDTH, LAYERS * HEIGHT);
    }

    /** The icon with dark eyes, for the ash. Without the picture it is empty, and the icon is gone at once. */
    private static PixelGrid readPicture() {
        PixelGrid icon = new PixelGrid(WIDTH, HEIGHT);
        try (InputStream file = Minecraft.getInstance().getResourceManager().getResourceOrThrow(PICTURE).open();
                NativeImage picture = NativeImage.read(file)) {
            for (int layer = LEFT; layer <= MIDDLE; layer++) {
                for (int y = 0; y < HEIGHT; y++) {
                    for (int x = 0; x < WIDTH; x++) {
                        // A resource pack may bring a larger picture of the same shape.
                        int color = argb(picture.getPixelRGBA(x * picture.getWidth() / WIDTH,
                            (layer * HEIGHT + y) * picture.getHeight() / (LAYERS * HEIGHT)));
                        int opacity = color >>> 24;
                        if (opacity != 0) {
                            icon.over(x, y, color, opacity / 255.0F);
                        }
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Cannot read the combat icon {}", PICTURE, e);
        }
        return icon;
    }

    /** NativeImage writes a color 0xAABBGGRR, the interface 0xAARRGGBB: red and blue change places. */
    private static int argb(int abgr) {
        return abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
    }
}
