package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import java.util.function.IntUnaryOperator;

/**
 * The cursed energy as a fire (the author, Dec 26: "the bars burn the more, the faster energy is spent; by the flame one
 * can tell how fast"). Every look draws its band with these colors and lets the same tongues rise from it: up from a
 * bar, outwards from a ring. At rest nothing burns, and the band ends in a straight light edge, so the amount can
 * always be read. A piece that came is light; a piece that went stands apart for a moment and burns away. The more
 * energy there is, the lighter it is, and a full pool flashes once and then glows.
 */
final class EnergyFire {
    private EnergyFire() {}

    /** Below this nothing burns. */
    private static final float NO_HEAT = 0.02F;
    /** The last pixels of a burning fill stay calm: its end is the amount. */
    private static final int CALM_END = 2;
    /** From the middle of one tongue to the next. */
    private static final float TONGUE_APART = 4.2F;
    /** Tunes the smallest tongues, and what the fastest spending adds, in pixels. */
    private static final float TONGUE = 4.0F;
    private static final float TALLER_TONGUE = 7.7F;
    /** The tallest the small fire at the end of a bar gets: there is no more room. */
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
    static int at(float past, int across, int normal, int empty, float length, EnergyFlow.Now flow, boolean calm) {
        float light = calm ? flow.light() * 0.5F : flow.light();
        boolean ended = flow.level() <= 0.0F || flow.level() >= 1.0F;
        if (past < 0.0F) {
            int veil = veil(flow, calm);
            int color = PixelGrid.mix(normal, veil, (veil >>> 24) / 255.0F);
            if (light > 0.0F && past >= (flow.lightFrom() - flow.level()) * length) {
                color = PixelGrid.mix(color, GateArt.ENERGY_BRIGHT, 0.85F * light);
            }
            return !ended && past >= -1.0F ? PixelGrid.mix(GateArt.ENERGY_LIGHT, GateArt.ENERGY_BRIGHT, 0.35F + 0.65F * light) : color;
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
        return empty;
    }

    /** The end of a straight band: every column from the first one that is not plain fill. */
    static void bar(Canvas canvas, int x, int y, int width, int height, IntUnaryOperator fill, int empty, EnergyFlow.Now flow, boolean calm) {
        float level = flow.level() * width;
        int from = Math.max(0, (int) Math.min(level - 2.0F, flow.light() > 0.0F ? flow.lightFrom() * width : level));
        int to = Math.min(width, (int) (Math.max(level, flow.burnsTo() * width) + GAP + 1.0F));
        for (int row = 0; row < height; row++) {
            for (int column = from; column < to; column++) {
                canvas.fill(x + column, y + row, x + column + 1, y + row + 1,
                    at(column + 0.5F - level, row, fill.applyAsInt(row), empty, width, flow, calm));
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

    /**
     * The energy itself burns: tongues rise from the upper edge of the fill, the higher the faster energy is spent
     * (the author, Dec 26: "by the flame one can tell how fast it is spent"). At rest nothing burns, and the last
     * pixels of the fill stay calm, so the amount can always be read.
     *
     * @param room how many rows are free above the bar
     * @param heat how fast energy is spent, 0 to 1 ({@link BlowEffort})
     */
    static void burn(Canvas canvas, int x, int y, int width, int height, int room, float share, float heat, float seconds, boolean calm) {
        if (heat <= NO_HEAT) {
            return;
        }
        float moves = calm ? 0.0F : seconds;
        int burning = Math.round(share * width) - CALM_END;
        for (int column = 0; column < burning; column++) {
            for (int row = 0; row < height; row++) {
                if (isStreak(column, row, moves, heat)) {
                    canvas.fill(x + column, y + row, x + column + 1, y + row + 1, veil(GateArt.ENERGY_BRIGHT, 0.2F + 0.45F * heat));
                }
            }
            float tall = Math.min(room, tongue(column, moves, heat) * Math.min(1.0F, (burning - column) / 4.0F) * (calm ? 0.5F : 1.0F));
            for (int up = 0; up < Math.round(tall); up++) {
                canvas.fill(x + column, y - up - 1, x + column + 1, y - up, tongueColor((up + 0.5F) / tall, heat));
            }
        }
    }

    /** How high the fire stands at a place along the fill, in pixels: pointed tongues of uneven height. */
    static float tongue(float along, float moves, float heat) {
        if (heat <= NO_HEAT) {
            return 0.0F;
        }
        float high = 0.0F;
        int nearest = (int) Math.floor(along / TONGUE_APART);
        for (int number = nearest - 1; number <= nearest + 1; number++) {
            float middle = (number + 0.5F) * TONGUE_APART + 1.4F * (float) Math.sin(number * 2.7F + moves * 7.0F);
            float tall = (TONGUE + TALLER_TONGUE * heat) * (0.45F + 0.75F * RoundPictures.noise(number * 1.7F, moves * 6.0F, 13)) * Math.min(1.0F, heat * 2.8F);
            high = Math.max(high, tall - Math.abs(along - middle) * (1.5F + 1.3F * heat));
        }
        return high;
    }

    /** @param up 0 at the foot of a tongue, 1 at its tip */
    static int tongueColor(float up, float heat) {
        return up < 0.22F && heat > 0.5F ? GateArt.ENERGY_BRIGHT : up < 0.5F ? GateArt.ENERGY_LIGHT : up < 0.8F ? GateArt.ENERGY_BASE : GateArt.ENERGY_DEEP;
    }

    /** Whether a streak of heat runs through this pixel of the fill. */
    static boolean isStreak(float along, float across, float moves, float heat) {
        return heat > NO_HEAT && RoundPictures.noise(along / 1.7F, across / 3.0F + moves * 9.0F, 17) > 0.95F - 0.5F * heat;
    }

    /** The same uneven chance that makes the fire of the round looks. */
    private static float noise(float x, float y) {
        return RoundPictures.noise(x, y, 11);
    }
}
