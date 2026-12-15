package com.example.efsorcery.vfx.client;

import com.example.efsorcery.vfx.SorceryVfx;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Full-screen 2D effects drawn as a GUI layer (registered in ClientVfxEvents):
 * - Black Flash, in three variants by who sees it:
 *   ATTACKER: one short dark frame, then a quick red vignette ("I landed it").
 *   VICTIM:   a longer, deeper dark frame, then a heavy red vignette with two heartbeat pulses ("something hit me").
 *   NEARBY:   no dark frame, only a faint red edge that fades fast and weakens with distance.
 * - Zone: a faint red vignette that pulses while the local player is in Zone.
 */
public final class ScreenFlash {
    public enum Role {
        // ticks, dark-frame ticks, dark-frame alpha, vignette peak
        NEARBY(8, 0.0F, 0.0F, 0.45F),
        ATTACKER(10, 2.0F, 0.85F, 0.9F),
        VICTIM(24, 3.0F, 0.92F, 1.0F);

        final int ticks;
        final float darkTicks;
        final float darkAlpha;
        final float vignettePeak;

        Role(int ticks, float darkTicks, float darkAlpha, float vignettePeak) {
            this.ticks = ticks;
            this.darkTicks = darkTicks;
            this.darkAlpha = darkAlpha;
            this.vignettePeak = vignettePeak;
        }
    }

    private static final ResourceLocation VIGNETTE = SorceryVfx.id("textures/misc/ce_vignette.png");

    private static Role role = Role.NEARBY;
    private static int flashAge = Integer.MAX_VALUE;
    private static float strength = 1.0F; // NEARBY only: distance falloff
    private static boolean zoneActive;

    private ScreenFlash() {}

    /**
     * Start a Black Flash screen effect. A weaker variant never cuts off a stronger one that is still running
     * (e.g. you are the victim and a second Black Flash lands nearby).
     */
    public static void blackFlash(Role newRole, float newStrength) {
        boolean running = flashAge < role.ticks;
        if (running && newRole.ordinal() < role.ordinal()) return;
        role = newRole;
        strength = Mth.clamp(newStrength, 0.0F, 1.0F);
        flashAge = 0;
    }

    public static void setZone(boolean active) {
        zoneActive = active;
    }

    static void tick() {
        if (flashAge < role.ticks) flashAge++;
    }

    static void clear() {
        flashAge = Integer.MAX_VALUE;
        zoneActive = false;
    }

    /** LayeredDraw.Layer signature in 1.21.1: (GuiGraphics, DeltaTracker). */
    public static void render(GuiGraphics gui, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        float scale = mc.options.screenEffectScale().get().floatValue() * SorceryClientConfig.screenFlash();
        if (scale <= 0.0F) return;

        int w = gui.guiWidth();
        int h = gui.guiHeight();
        float pt = delta.getGameTimeDeltaPartialTick(false);

        if (flashAge < role.ticks) {
            float age = flashAge + pt;
            if (age < role.darkTicks && SorceryClientConfig.darkFrame()) {
                // The "black" in Black Flash: a dark frame with a red cast.
                gui.fill(0, 0, w, h, argb(role.darkAlpha * scale, 0.06F, 0.0F, 0.0F));
            }
            float fade = 1.0F - Mth.clamp((age - role.darkTicks) / (role.ticks - role.darkTicks), 0.0F, 1.0F);
            float vignette = fade * role.vignettePeak;
            if (role == Role.VICTIM) {
                // Two heartbeat pulses on top of the fade, about 0.4 s apart.
                vignette *= 0.7F + 0.3F * (pulse(age, 6.0F) + pulse(age, 14.0F));
                // Slight darkening that lingers, so being hit feels heavier than hitting.
                gui.fill(0, 0, w, h, argb(0.25F * fade * scale, 0.0F, 0.0F, 0.0F));
            } else if (role == Role.NEARBY) {
                vignette *= strength;
            }
            drawVignette(gui, w, h, 1.0F, 0.05F, 0.08F, Math.min(1.0F, vignette) * scale);
        }

        if (zoneActive && mc.level != null) {
            float pulse = 0.5F + 0.5F * Mth.sin((mc.level.getGameTime() + pt) * 0.15F);
            drawVignette(gui, w, h, 0.7F, 0.0F, 0.05F, (0.15F + 0.1F * pulse) * scale);
        }
    }

    private static void drawVignette(GuiGraphics gui, int w, int h, float r, float g, float b, float a) {
        if (a <= 0.01F) return;
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.setColor(r, g, b, a);
        // Same call vanilla Gui.renderVignette uses.
        gui.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, w, h, w, h);
        gui.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** A short bump (0..1) centred on tick {@code at}, about 4 ticks wide. */
    private static float pulse(float age, float at) {
        float d = Math.abs(age - at) / 2.0F;
        return d >= 1.0F ? 0.0F : 1.0F - d * d;
    }

    private static int argb(float a, float r, float g, float b) {
        return ((int) (a * 255) << 24) | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }
}
