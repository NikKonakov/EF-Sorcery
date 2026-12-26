package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The plainest look of the energy display: two bars in a thin metal edge, and beside them the energy as a number over
 * the damage cut into the metal ({@link MetalNumber}). It has no eye; an activated Focus shows by an arrow head at each
 * end of its bar. The bars are those of the gates ({@link GateLooks}).
 * <p>
 * The edge round the bars and its left corners show the step of the energy, the column with the numbers and what
 * stands on it the step of the style ({@link Growth}).
 */
final class PlainLook {
    private PlainLook() {}

    /** The widest it gets, and its height. */
    static final int WIDTH = 82;
    static final int HEIGHT = 26;
    /** The column with the numbers, and how narrow the whole may be before it goes without. */
    private static final int COLUMN = 25;
    static final int WITH_NUMBERS = 58;

    private static final int LEFT = 3;
    private static final int ENERGY_TOP = 3;
    private static final int ENERGY_HEIGHT = 8;
    private static final int FOCUS_TOP = 12;
    private static final int COLUMN_GROUND = 0xFF2A2048;

    /** What stands on the upper left corner at each step of the energy, and what hangs from the lower one. */
    private static final String[][] ENERGY_ABOVE = {
        {},
        {"oo......", "olo.....", "okloo...", ".okkloo.", "..ojkkko", "...ooooo"},
        {"....o.....", "...oxo....", "...oxwo.o.", "o..owwooxo", "xo.owvoowo", "owoowvyowv", "owvowvyovy", ".owvvyyovy", "..ovvyyyoo", "...ooooo.."},
        {"....o.....", "...oxo....", "...oxwo.o.", "o..owwooxo", "xo.owvoowo", "owoowvyowv", "owvowvyovy", ".owvvyyovy", "..ovvyyyoo", "...ooooo.."}};
    private static final String[][] ENERGY_BELOW = {
        {},
        {"..oooo", ".oklko", "okjjjo", "ooooo."},
        {"..ooooo", ".owvyo.", "oxwvyo.", "owvyo..", ".ovo...", "..o...."},
        {"..oooooo", ".oxofggo", "oxwogvho", "owvyohho", ".ovyo.o.", "..oo...."}};
    /** A stone set in gold in the middle of the left edge: the last step of the energy. */
    private static final String[] ENERGY_STONE = {"ofgo", "ogxo", "ohho"};

    /** The same for the style on the column: a bone, a bone in the red thread with its knot, a crown with its drop. */
    private static final String[][] STYLE_ABOVE = {
        {},
        {"oo......", "obo.....", "obboo...", ".obbboo.", "..ocbbbo", "...ooooo"},
        {"oo......", "obo.....", "obboo...", ".obbboo.", "..ocrrbo", "...ooooo"},
        {".....o.....", "....ofo....", "...ofgho...", "oo.ogrgo.oo", "ofoogtgoofo", "oggogrgoggo", ".ohghhhgho.", "..ooooooo.."}};
    private static final String[][] STYLE_BELOW = {
        {},
        {},
        {"osrsso", "osooso", ".or.or", "..s..s"},
        {"ohggggho", ".ohgrho.", "..ohho..", "...oo..."}};

    /** The size on a screen with this much room beside the hotbar; the width is 0, "draw nothing", where not even short bars fit. */
    static UiSize sizeFor(int room) {
        // The corners reach over the edge; on the narrowest screens the bars matter more.
        int width = Math.max(Math.min(room, WITH_NUMBERS), Math.min(WIDTH, room - GateFrame.BESIDE));
        return new UiSize(width < CeHudLayout.MIN_WIDTH ? 0 : width, HEIGHT);
    }

    static void draw(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        int width = size.width();
        boolean numbers = width >= WITH_NUMBERS;
        int post = numbers ? width - COLUMN : width - 2;
        int bars = post - LEFT - 1;
        graphics.drawManaged(() -> edge(graphics::fill, width, post, status));
        GateLooks.track(graphics, LEFT, ENERGY_TOP, bars, ENERGY_HEIGHT);
        GateLooks.energyBar(graphics, LEFT, ENERGY_TOP, bars, ENERGY_HEIGHT, status);
        GateLooks.track(graphics, LEFT, FOCUS_TOP, bars, GateArt.FOCUS_HIGH.height());
        GateLooks.focusBar(graphics, GateArt.FOCUS_HIGH, LEFT, FOCUS_TOP, bars, status);
        int column = CeHudLayout.reserveMarkColumn(status.reserve(), status.capacity(), bars);
        graphics.drawManaged(() -> {
            if (status.isArmed()) {
                armedEnds(graphics::fill, LEFT, FOCUS_TOP, bars, GateArt.FOCUS_HIGH.height());
            }
            // Over the whole picture: nothing stands above this look.
            EnergyFire.burn(graphics::fill, LEFT, ENERGY_TOP, bars, ENERGY_HEIGHT, ENERGY_TOP + GateFrame.BESIDE, status.flow().level(),
                status.effort(), status.seconds(), status.calm());
            if (column > 0) {
                graphics.fill(LEFT + column, ENERGY_TOP, LEFT + column + 1, ENERGY_TOP + ENERGY_HEIGHT, GateArt.PAPER);
                Stamp.draw(graphics::fill, LEFT + column - 2, -2, false, 0.0F, "ooooo", "obbbo", "obrbo", "obbbo", "ooooo");
            }
        });
        if (numbers) {
            int middle = post + COLUMN / 2;
            energyNumber(graphics, middle, status);
            graphics.drawManaged(() -> MetalNumber.plate(graphics::fill, post + 1, FOCUS_TOP, width - 2, HEIGHT - 2, middle, status));
        }
        graphics.drawManaged(() -> ornaments(graphics::fill, width, status));
    }

    /** The energy the player holds, over the plate. A number too long for the column is left out. */
    private static void energyNumber(GuiGraphics graphics, int middle, EnergyStatus status) {
        Font font = Minecraft.getInstance().font;
        String number = Integer.toString(CeHudLayout.wholeNumber(status.energy()));
        // The font counts one free pixel behind the last letter.
        int width = font.width(number) - 1;
        if (width <= COLUMN - 4) {
            graphics.drawString(font, number, middle - width / 2, ENERGY_TOP, status.isPoolFull() ? GateArt.ENERGY_BRIGHT : GateArt.ENERGY_LIGHT, false);
        }
    }

    /** The metal edge: round the bars in the energy's metal, round the column in the style's. */
    private static void edge(Canvas canvas, int width, int post, EnergyStatus status) {
        canvas.fill(0, 0, width, HEIGHT, GateArt.IRON_DARK);
        Growth.Rung energy = status.growth().energy();
        Growth.Rung style = status.growth().style();
        int above = metal(energy, 0, status);
        int beside = metal(energy, 1, status);
        canvas.fill(1, 1, post, 2, above);
        canvas.fill(1, 2, 2, HEIGHT - 1, beside);
        canvas.fill(1, HEIGHT - 2, post, HEIGHT - 1, beside);
        int right = width - 1;
        int styleBeside = metal(style, 1, status);
        canvas.fill(post, 1, right, 2, metal(style, 0, status));
        canvas.fill(post, HEIGHT - 2, right, HEIGHT - 1, styleBeside);
        canvas.fill(right - 1, 2, right, HEIGHT - 1, styleBeside);
        canvas.fill(post, 2, post + 1, HEIGHT - 1, styleBeside);
        if (right - 1 > post + 1) {
            canvas.fill(post + 1, 2, right - 1, HEIGHT - 2, COLUMN_GROUND);
        }
    }

    private static int metal(Growth.Rung rung, int shade, EnergyStatus status) {
        return PixelGrid.mix(GateFrame.METAL[rung.shown(status.calm())][shade], GateArt.WHITE, rung.light(status.calm()));
    }

    /** What the player's steps set on the corners. */
    static void ornaments(Canvas canvas, int width, EnergyStatus status) {
        Growth.Rung energy = status.growth().energy();
        int step = energy.shown(status.calm());
        float light = energy.light(status.calm());
        Stamp.draw(canvas, -4, step == 1 ? -5 : -7, false, light, ENERGY_ABOVE[step]);
        if (step > 0) {
            // It ends where the bars begin.
            Stamp.draw(canvas, LEFT - ENERGY_BELOW[step][0].length(), HEIGHT - (step == 1 ? 4 : 5), false, light, ENERGY_BELOW[step]);
        }
        if (step == Growth.STEPS - 1) {
            Stamp.draw(canvas, -1, HEIGHT / 2 - 2, false, light, ENERGY_STONE);
        }
        Growth.Rung style = status.growth().style();
        step = style.shown(status.calm());
        light = style.light(status.calm());
        boolean crown = step == Growth.STEPS - 1;
        Stamp.draw(canvas, crown ? width - 17 : width - 4, crown ? -6 : -5, !crown, light, STYLE_ABOVE[step]);
        Stamp.draw(canvas, crown ? width - 16 : width - 14, HEIGHT - 2, false, light, STYLE_BELOW[step]);
    }

    /** An activated Focus: an arrow head at each end of its bar that shows into it. */
    static void armedEnds(Canvas canvas, int x, int y, int width, int height) {
        for (int row = 0; row < height; row++) {
            int length = 1 + Math.min(row, height - 1 - row);
            canvas.fill(x, y + row, x + length, y + row + 1, GateArt.ICE);
            canvas.fill(x + width - length, y + row, x + width, y + row + 1, GateArt.ICE);
        }
    }
}
