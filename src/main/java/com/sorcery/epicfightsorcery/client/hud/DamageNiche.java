package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The cut-out in a gate's frame with the damage that the energy adds: the second impact of a fist, or the
 * extra damage of a weapon's blow. The number always stands there (the author, Dec 26: "its value is to be
 * shown always, without the dash, and when you activate it the cut-out lights up").
 * <p>
 * So that a number that is always there does not read as a blow that is always ready, the state is the
 * cut-out's and not the number's: gray while the Focus is too low, gold when it is enough, and the whole
 * cut-out burns while the next blow will really bring it. After the blow a line on the lower edge burns
 * down until the second impact lands.
 */
final class DamageNiche {
    private DamageNiche() {}

    static final int HEIGHT = 11;
    /** Between the cut-out's edges and what stands in it, both sides together. */
    private static final int AROUND = 4;
    /** Tunes how long the cut-out takes to light up, in seconds. */
    private static final float LIGHTS_UP_SECONDS = 0.12F;

    private static final int GROUND = 0xFF0B0812;
    private static final int EDGE_LIGHT = 0xFF463A5C;
    private static final int ON_LIGHT = 0xFF2A1604;

    /** How wide it is for this damage. Without the spark it is narrower, for the small forms of the low gate. */
    static int width(Font font, String damage, boolean spark) {
        // The font counts one free pixel behind the last letter.
        return font.width(damage) - 1 + AROUND + (spark ? GateArt.SPARK.width() + 1 : 0);
    }

    static void draw(GuiGraphics graphics, Font font, int x, int y, boolean spark, EnergyStatus status) {
        String damage = status.blows().damageText();
        int width = width(font, damage, spark);
        graphics.drawManaged(() -> cutOut(graphics::fill, x, y, width, status));
        if (spark) {
            GateArt.SPARK.draw(graphics, status.isReady() || status.press().flying() > 0.0F ? 0 : 1, x + 1, y + 1);
        }
        graphics.drawString(font, damage, x + width - AROUND / 2 - font.width(damage) + 1, y + 2, textColor(status), false);
    }

    /** The cut-out alone: dark with a shadow above, or full of light. */
    static void cutOut(Canvas canvas, int x, int y, int width, EnergyStatus status) {
        boolean lit = status.isArmed();
        int right = x + width;
        int bottom = y + HEIGHT;
        canvas.fill(x, y, right, bottom, lit ? GateArt.GOLD_DARK : EDGE_LIGHT);
        canvas.fill(x, y, right - 1, bottom - 1, lit ? GateArt.GOLD : GateArt.DARK);
        canvas.fill(x + 1, y + 1, right - 1, bottom - 1, GROUND);
        if (lit) {
            float share = status.calm() ? 1.0F : Math.min(1.0F, 0.4F + 0.6F * status.press().armed() / LIGHTS_UP_SECONDS);
            int end = x + 1 + Math.round((width - 2) * share);
            for (int row = 1; row < HEIGHT - 1; row++) {
                // Brightest a little above the middle.
                canvas.fill(x + 1, y + row, end, y + row + 1, GateBars.mix(GateArt.GOLD_LIGHT, GateArt.GOLD, Math.min(1.0F, Math.abs(row - 3) / 4.0F)));
            }
        } else if (status.press().flying() > 0.0F) {
            canvas.fill(x, bottom - 1, x + Math.max(1, Math.round(width * status.press().flying())), bottom + 1, GateArt.GOLD);
        }
    }

    static int textColor(EnergyStatus status) {
        return status.isArmed() ? ON_LIGHT : status.isReady() || status.press().flying() > 0.0F ? GateArt.GOLD : GateArt.GREY;
    }
}
