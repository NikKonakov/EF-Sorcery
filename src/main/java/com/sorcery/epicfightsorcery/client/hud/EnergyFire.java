package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import java.util.function.IntUnaryOperator;

/**
 * The living end of the cursed energy (the author, Dec 26: "at its end there is a fire that burns, and this end
 * sways a little; it does not run to and fro, it is as if it were filling"). Every look draws its band with these
 * colors: the end is uneven by a pixel and a small fire stands on it. A piece that came is light and makes the fire
 * flare; a piece that went stands apart for a moment and burns away. The more energy there is, the lighter it is,
 * and a full pool flashes once and then glows.
 */
final class EnergyFire {
    private EnergyFire() {}

    /** Tunes how far the end sways, in pixels to each side, and how fast. */
    private static final float SWAY = 1.1F;
    private static final float SWAY_SPEED = 1.3F;
    /** Tunes how far the tongues reach beyond the end at rest, in pixels, and how much farther in a flare. */
    private static final float TONGUE = 2.4F;
    private static final float FLARE = 3.0F;
    /** The tallest the fire over a bar gets: there is no more room. */
    static final int TALLEST_FLAME = 6;
    /** Tunes the dark gap between the fill and a piece that broke off. */
    private static final float GAP = 1.5F;

    /** Tunes how dark nearly nothing is, how light nearly everything, and the glow of a full pool; how long that flash lasts. */
    private static final int LITTLE = 0xFF35187E;
    private static final float DARKEST = 0.5F;
    private static final float LIGHTEST = 0.4F;
    private static final float GLOW = 0.3F;
    private static final float FLASH = 0.6F;
    private static final float FLASH_SECONDS = 0.4F;

    private static final int ASH = 0xFF4B3A66;
    private static final int EMBER = 0xFFFFD9F2;

    /** What lies over the whole fill, as a see-through color: dark with little energy, light with much, a glow when it is full. */
    static int veil(EnergyFlow.Now flow, boolean calm) {
        float level = flow.level();
        if (flow.full() >= 0.0F) {
            return veil(GateArt.ENERGY_BRIGHT, GLOW + FLASH * flash(flow, calm));
        }
        return level < 0.5F ? veil(LITTLE, (0.5F - level) * 2.0F * DARKEST) : veil(GateArt.ENERGY_LIGHT, (level - 0.5F) * 2.0F * LIGHTEST);
    }

    private static int veil(int color, float share) {
        return Math.round(share * 255.0F) << 24 | color & 0xFFFFFF;
    }

    /** 1 when the pool became full just now, falling to 0. */
    private static float flash(EnergyFlow.Now flow, boolean calm) {
        return calm || flow.full() < 0.0F ? 0.0F : Math.max(0.0F, 1.0F - flow.full() / FLASH_SECONDS);
    }

    /** The light round a full bar: it lies on the bar's frame. */
    static void halo(Canvas canvas, int x, int y, int width, int height, EnergyFlow.Now flow, boolean calm) {
        if (flow.full() < 0.0F) {
            return;
        }
        int color = veil(GateArt.ENERGY_LIGHT, 0.45F + 0.55F * flash(flow, calm));
        canvas.fill(x, y - 1, x + width, y, color);
        canvas.fill(x, y + height, x + width, y + height + 1, color);
        canvas.fill(x - 1, y, x, y + height, color);
        canvas.fill(x + width, y, x + width + 1, y + height, color);
    }

    /**
     * The color of one place of the band near its end.
     *
     * @param past    how many pixels it lies beyond the level, below 0 on the fill
     * @param across  its row or lane across the band, in pixels
     * @param normal  what the band shows there when it is full
     * @param empty   what it shows when it is empty
     * @param length  the length of the whole band in pixels
     */
    static int at(float past, int across, int normal, int empty, float length, EnergyFlow.Now flow, float seconds, boolean calm) {
        float light = calm ? flow.light() * 0.5F : flow.light();
        float moves = calm ? 0.0F : seconds;
        boolean ended = flow.level() <= 0.0F || flow.level() >= 1.0F;
        float sway = ended ? 0.0F : SWAY * (2.0F * noise(across * 0.75F, moves * SWAY_SPEED) - 1.0F);
        float beyond = past - sway;
        if (beyond < 0.0F) {
            int veil = veil(flow, calm);
            int color = PixelGrid.mix(normal, veil, (veil >>> 24) / 255.0F);
            if (light > 0.0F && past >= (flow.lightFrom() - flow.level()) * length) {
                color = PixelGrid.mix(color, GateArt.ENERGY_BRIGHT, 0.85F * light);
            }
            return !ended && beyond >= -1.0F ? PixelGrid.mix(GateArt.ENERGY_LIGHT, GateArt.ENERGY_BRIGHT, 0.35F + 0.65F * light) : color;
        }
        float piece = (flow.burnsTo() - flow.level()) * length;
        if (flow.burnt() < 1.0F && past >= GAP && past < piece + GAP) {
            // It is eaten from both ends and in spots: what is left is light, its edge glows, then ash.
            float eaten = flow.burnt() * 1.25F - noise(past * 0.45F + 7.0F, across * 0.6F + 3.0F);
            if (eaten < 0.0F) {
                return PixelGrid.mix(eaten > -0.12F && !calm ? EMBER : GateArt.ENERGY_LIGHT, GateArt.ENERGY_DEEP, flow.burnt() * 0.8F);
            }
            return eaten < 0.18F ? ASH : empty;
        }
        if (ended || flow.burnt() < 1.0F && past < GAP) {
            return empty;
        }
        float tongue = (TONGUE + FLARE * light) * noise(across * 0.9F + 11.0F, moves * 3.4F);
        return beyond < tongue ? PixelGrid.mix(empty, GateArt.ENERGY_BASE, beyond < tongue * 0.5F ? 0.75F : 0.4F) : empty;
    }

    /** The end of a straight band: every column from the first one that is not plain fill. */
    static void bar(Canvas canvas, int x, int y, int width, int height, IntUnaryOperator fill, int empty, EnergyFlow.Now flow, float seconds, boolean calm) {
        float level = flow.level() * width;
        int from = Math.max(0, (int) Math.min(level - 2.0F, flow.light() > 0.0F ? flow.lightFrom() * width : level));
        int to = Math.min(width, (int) (Math.max(level, flow.burnsTo() * width) + TONGUE + FLARE + 2.0F));
        for (int row = 0; row < height; row++) {
            for (int column = from; column < to; column++) {
                canvas.fill(x + column, y + row, x + column + 1, y + row + 1,
                    at(column + 0.5F - level, row, fill.applyAsInt(row), empty, width, flow, seconds, calm));
            }
        }
    }

    /** The fire over the end of a bar, standing on the row above {@code y}: small at rest, tall for a moment when energy came. */
    static void flame(Canvas canvas, int x, int y, int width, EnergyFlow.Now flow, float seconds, boolean calm) {
        float level = flow.level() * width;
        if (level <= 0.5F) {
            return;
        }
        float moves = calm ? 0.0F : seconds;
        float light = calm ? flow.light() * 0.4F : flow.light();
        float middle = Math.min(width - 3.0F, level - 2.0F);
        for (int column = Math.max(0, (int) middle - 6); column < Math.min(width, (int) middle + 7); column++) {
            float height = 0.0F;
            for (int tongue = -1; tongue <= 1; tongue++) {
                float tall = (tongue == 0 ? 2.9F : 1.7F) * (0.65F + 0.6F * noise(tongue * 3.7F + 5.0F, moves * 2.6F)) * (1.0F + 0.8F * light);
                float swing = 0.7F * (float) Math.sin(moves * 2.6F + tongue * 2.0F);
                tall = Math.min(tall, TALLEST_FLAME + 0.4F - 1.3F * Math.abs(tongue));
                height = Math.max(height, tall - Math.abs(column - middle - tongue * 3.0F - swing) * (1.6F - 0.3F * light));
            }
            int top = Math.min(TALLEST_FLAME, Math.round(height));
            for (int up = 0; up < top; up++) {
                float part = (up + 0.5F) / top;
                int color = part < 0.35F ? GateArt.ENERGY_LIGHT : part < 0.75F ? GateArt.ENERGY_BASE : GateArt.ENERGY_DEEP;
                canvas.fill(x + column, y - up - 1, x + column + 1, y - up, PixelGrid.mix(color, GateArt.ENERGY_BRIGHT, 0.4F * light));
            }
        }
    }

    /** The same uneven chance that makes the fire of the round looks. */
    private static float noise(float x, float y) {
        return RoundPictures.noise(x, y, 11);
    }
}
