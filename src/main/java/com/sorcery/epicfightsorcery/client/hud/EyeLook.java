package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The look with everything round the eye (the author's pick of Dec 26): the window of the round gate in the middle, the
 * cursed energy in two arcs round it that fill from below on both sides at once, and the damage cut into the metal
 * under it. The energy burns outwards while it is spent.
 * <p>
 * The metal of the arcs shows the step of the energy, the plate and what stands on top the step of the style, as in
 * every look ({@link GateFrame}).
 */
final class EyeLook {
    private EyeLook() {}

    /** The window's middle in the look's box. */
    private static final int MIDDLE = 28;
    /** Free on the right, for the fire: it is not to lie on the hearts. */
    private static final int FREE = 9;
    static final int WIDTH = 2 * MIDDLE + FREE;
    static final int HEIGHT = 63;

    /** The picture reaches this far beyond the middle on every side, with the fire at its highest. */
    private static final int REACH = 40;

    // The rings, as distances from the middle.
    private static final float GROUND_FROM = 18.5F;
    private static final float BAND_FROM = 20.2F;
    private static final float BAND_TO = 24.8F;
    private static final float RIM_FROM = 25.4F;
    private static final float RIM_TO = 26.8F;
    private static final float GROUND_TO = 27.6F;
    /** The lit outer and the dark inner edge of the band. */
    private static final float BAND_LIGHT = 23.6F;
    private static final float BAND_DARK = 21.4F;

    /** Where the arcs begin and end, as an angle: 0 is straight down and 0.5 straight up, on either side. */
    private static final float BEGIN = 0.085F;
    private static final float END = 0.48F;
    /** The length of one arc along its middle, in pixels. */
    private static final float LENGTH = (END - BEGIN) * 2.0F * (float) Math.PI * (BAND_FROM + BAND_TO) / 2.0F;
    private static final int BAND_DEEP = 0xFF5A2FC0;

    // The plate with the damage: a piece of a ring, cut off straight on both sides.
    private static final int PLATE_TOP = 18;
    private static final float PLATE_FROM = 19.8F;
    private static final float PLATE_TO = 34.2F;
    private static final float PLATE_HALF = 16.5F;
    private static final int PLATE_ROWS = 17;
    private static final int NUMBER_TOP = 22;

    static void draw(GuiGraphics graphics, UiSize size) {
        if (size.height() != HEIGHT) {
            GateLooks.drawLow(graphics, size);
            return;
        }
        EnergyStatus status = EnergyStatus.now();
        PixelGrid arcs = arcs(status);
        graphics.drawManaged(() -> arcs.draw(graphics::fill, MIDDLE - REACH, MIDDLE - REACH));
        GateLooks.window(graphics, MIDDLE, MIDDLE, status);
        GateLooks.inWindow(graphics, MIDDLE, MIDDLE, status);
        ornaments(graphics, status);
        PixelGrid plate = plate(status);
        graphics.drawManaged(() -> {
            plate.draw(graphics::fill, MIDDLE - REACH, MIDDLE - REACH);
            MetalNumber.draw(graphics::fill, MIDDLE, MIDDLE + NUMBER_TOP, status);
        });
    }

    private static void ornaments(GuiGraphics graphics, EnergyStatus status) {
        Growth.Rung energy = status.growth().energy();
        // The plain posts of the first step, and the horn of the second, belong to a straight beam.
        if (energy.shown(status.calm()) > 0) {
            GateFrame.part(graphics, GateFrame.CORNER_BOTTOM, energy, MIDDLE - 26, MIDDLE - 21, status.calm());
        }
        if (energy.shown(status.calm()) > 1) {
            GateFrame.part(graphics, GateFrame.CORNER_TOP, energy, MIDDLE - 27, MIDDLE - 20, status.calm());
        }
        GateFrame.style(graphics, GateFrame.RING_TOP, status.growth(), MIDDLE, MIDDLE - 8, status.calm());
    }

    /** The two arcs with their metal, and the fire outside them. Its middle is at ({@link #REACH}, {@link #REACH}). */
    static PixelGrid arcs(EnergyStatus status) {
        PixelGrid grid = new PixelGrid(2 * REACH, 2 * REACH);
        float reserve = CeHudLayout.reserveMarkColumn(status.reserve(), status.capacity(), Math.round(LENGTH)) + 0.5F;
        float moves = status.calm() ? 0.0F : status.seconds();
        for (int y = -REACH; y < REACH; y++) {
            for (int x = -REACH; x < REACH; x++) {
                float distance = (float) Math.hypot(x + 0.5, y + 0.5);
                if (distance < GROUND_FROM) {
                    continue;
                }
                // The same on both sides.
                float angle = (float) (Math.atan2(Math.abs(x + 0.5), y + 0.5) / (2.0 * Math.PI));
                float along = (angle - BEGIN) / (END - BEGIN) * LENGTH;
                int color = distance <= GROUND_TO ? ring(status, distance, angle, along, y, reserve) : 0;
                if (along >= 0.0F && distance >= BAND_FROM) {
                    // Both sides burn, but not like mirror images.
                    int burns = burning(status, distance, along, x < 0 ? along : along + 2.0F * LENGTH, moves, color);
                    color = burns == 0 ? color : burns;
                }
                if (color != 0) {
                    grid.set(x + REACH, y + REACH, color);
                }
            }
        }
        return grid;
    }

    private static int ring(EnergyStatus status, float distance, float angle, float along, int row, float reserve) {
        if (distance > RIM_FROM && distance < RIM_TO && angle > BEGIN * 0.8F) {
            Growth.Rung step = status.growth().energy();
            // Lit from above.
            int metal = GateFrame.METAL[step.shown(status.calm())][row < -12 ? 0 : row < 12 ? 1 : 2];
            return PixelGrid.mix(metal, GateArt.WHITE, step.light(status.calm()));
        }
        if (distance < BAND_FROM || distance > BAND_TO || along < 0.0F || along > LENGTH) {
            return GateArt.IRON_DARK;
        }
        if (reserve > 1.0F && Math.abs(along - reserve) < 0.7F) {
            return GateArt.PAPER;
        }
        int full = distance > BAND_LIGHT ? GateArt.ENERGY_LIGHT : distance > BAND_DARK ? GateArt.ENERGY_BASE : BAND_DEEP;
        return EnergyFire.at(along - status.flow().level() * LENGTH, Math.round(distance - BAND_FROM), full, GateArt.TRACK, LENGTH, status.flow(), status.calm());
    }

    /** @param place where along the fire this is, different on the two sides; 0 comes back where nothing burns */
    private static int burning(EnergyStatus status, float distance, float along, float place, float moves, int below) {
        float heat = status.effort();
        float beforeEnd = status.flow().level() * LENGTH - along;
        if (beforeEnd < 2.0F) {
            return 0;
        }
        if (distance <= BAND_TO) {
            return EnergyFire.isStreak(place, distance, moves, heat) ? PixelGrid.mix(below, GateArt.ENERGY_BRIGHT, 0.2F + 0.45F * heat) : 0;
        }
        float tall = EnergyFire.tongue(place, moves, heat) * Math.min(1.0F, beforeEnd / 5.0F) * Math.min(1.0F, along / 5.0F + 0.2F) * (status.calm() ? 0.5F : 1.0F);
        float up = distance - BAND_TO;
        return up < tall ? EnergyFire.tongueColor(up / tall, heat) : 0;
    }

    /** The metal under the window. In the same grid as the arcs, over them. */
    static PixelGrid plate(EnergyStatus status) {
        PixelGrid grid = new PixelGrid(2 * REACH, 2 * REACH);
        for (int y = PLATE_TOP - 3; y < REACH; y++) {
            // A little narrower towards the bottom.
            float half = PLATE_HALF - (y - PLATE_TOP) * 0.12F;
            for (int x = -REACH; x < REACH; x++) {
                float distance = (float) Math.hypot(x + 0.5, y + 0.5);
                float aside = Math.abs(x + 0.5F);
                if (distance < PLATE_FROM - 1.2F || distance > PLATE_TO + 1.2F || aside > half + 1.2F) {
                    continue;
                }
                boolean edge = distance < PLATE_FROM || distance > PLATE_TO || aside > half;
                int row = distance < PLATE_FROM + 1.2F ? 0 : distance > PLATE_TO - 1.6F ? PLATE_ROWS - 1 : distance < PLATE_FROM + 2.2F ? 1 : 2;
                grid.set(x + REACH, y + REACH, edge ? GateArt.IRON_DARK : MetalNumber.metal(status, row, PLATE_ROWS, aside < half - 2.0F));
            }
        }
        return grid;
    }
}
