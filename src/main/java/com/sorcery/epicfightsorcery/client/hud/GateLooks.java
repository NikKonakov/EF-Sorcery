package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The energy display as a dark gate, in three shapes the player can choose from: with a round
 * window, wide, and low (the author's pick of Dec 23 from drawings).
 * <p>
 * How to read all three: the purple bar is cursed energy, with a paper charm at the reserve. The blue bar
 * or ring is the Focus. Hatched is not enough for a blow yet, blue is enough, and the ice-colored piece is
 * what the next blow takes. The damage it adds is cut into the metal ({@link MetalNumber}). The eye is closed on
 * an empty Focus and open when a blow is ready. While the Focus is activated the eye is torn open
 * ({@link ArmedEye}), the number is full of light, and a golden line runs along the piece that the next blow
 * takes. The energy burns the higher the faster it is spent ({@link EnergyFire#burn}). The frame grows with the
 * player's steps ({@link GateFrame}).
 * <p>
 * Where the screen has too little room for a shape, the low gate stands in for it, and where even
 * that is too wide, it goes without the damage ({@link #sizeFor}).
 */
final class GateLooks {
    private GateLooks() {}

    /** The frames' horns stick out this far to the left and right, and the roofs this far above the beam. */
    private static final int SIDE = 2;
    private static final int ROOF = 9;
    /** The first row of the lower beam. */
    private static final int ROUND_LOWER_BEAM = 23;
    private static final int WIDE_LOWER_BEAM = 39;
    private static final int LOW_LOWER_BEAM = 32;

    /** The wide gate, horns included. */
    static final int WIDE_WIDTH = 104;
    static final int GATE_HEIGHT = 43;
    /** The gate with the round window: as low as the window lets it be. */
    static final int ROUND_WIDTH = 106;
    /** Its bar gets shorter where the room is less, down to about a third off: then the damage still has its place under it. */
    static final int ROUND_SMALLEST = 86;
    static final int ROUND_HEIGHT = 40;
    private static final int ROUND_BAR = 7;
    /** Where its beams end, behind the window. */
    private static final int ROUND_BEAMS = 72;
    /** The plate with the damage hangs from the lower beam: its rows, and where the number ends. */
    private static final int ROUND_PLATE = 16;
    private static final int ROUND_NUMBER_RIGHT = 64;
    /** The widest low gate with its free columns, and how narrow the gate itself gets before its outermost ornaments may leave the screen. */
    static final int LOW_LARGEST = 99;
    static final int LOW_SMALLEST = 62;
    /** A low gate narrower than this has no plate with the damage; and how wide that plate is. */
    static final int LOW_WITH_NUMBER = 80;
    private static final int LOW_PLATE = 24;
    /** Free on the right of the low gate: the ornaments of its right post reach further than the gap to the hotbar. */
    static final int LOW_FREE = GateFrame.BESIDE - CeHudLayout.GAP;
    static final int LOW_HEIGHT = 35;

    /** Tunes how long the eye twitches after a press in vain. */
    private static final float TWITCH_SECONDS = 0.35F;

    /** The width of the wide gate's arch and of the plate under it. */
    private static final int ARCH = 27;

    /** The width of the low gate's keystone, which stands in the middle of its beam. */
    private static final int LOW_KEYSTONE = GateArt.KEYSTONE.width();

    /** Where the wide gate's picture is cut: its bars are longer than the gate needs. */
    private static final int WIDE_SEAM = 20;

    /**
     * The size of a gate on a screen with this much room beside the hotbar. The ornaments beside its left post
     * have to be on the screen too.
     *
     * @param smallest the narrowest the shape can be
     * @param largest  the widest it gets
     */
    static UiSize sizeFor(int room, int smallest, int largest, int height) {
        if (room - GateFrame.BESIDE >= smallest) {
            return new UiSize(Math.min(largest, room - GateFrame.BESIDE), height);
        }
        return lowSizeFor(room);
    }

    /** The size of the low gate; its width is 0, "draw nothing", where not even the narrow form fits. */
    static UiSize lowSizeFor(int room) {
        if (room < CeHudLayout.MIN_WIDTH + 2 * SIDE) {
            return new UiSize(0, LOW_HEIGHT);
        }
        // On the narrowest screens the bars matter more than the outermost ornaments.
        int width = Math.max(Math.min(room, LOW_SMALLEST + LOW_FREE), room - GateFrame.BESIDE);
        return new UiSize(Math.min(LOW_LARGEST, width), LOW_HEIGHT);
    }

    // =====================================================================
    // The gate with the round window: energy is a bar, the Focus a ring round the eye
    // =====================================================================

    static void drawRound(GuiGraphics graphics, UiSize size) {
        if (size.height() != ROUND_HEIGHT) {
            drawLow(graphics, size);
            return;
        }
        EnergyStatus status = EnergyStatus.now();
        int left = SIDE + 6;
        // As many columns are left out of the bar, the beams and the place of the plate.
        int shorter = ROUND_WIDTH - size.width();
        int beams = ROUND_BEAMS - shorter;
        int width = 56 - shorter;
        int right = left + width;
        int top = ROOF + 5;
        graphics.drawManaged(() -> {
            graphics.fill(1, ROOF, beams + 2, ROUND_LOWER_BEAM + 2, GateArt.IRON_DARK);
            graphics.fill(left, top, right, top + ROUND_BAR, GateArt.TRACK);
            graphics.fill(right, top, right + 1, top + ROUND_BAR, GateFrame.METAL[0][0]);
        });
        GateFrame.left(graphics, status.growth(), beams, ROUND_LOWER_BEAM, beams, -1, 2, 38 - shorter, status.calm());
        energyBar(graphics, left, top, width, ROUND_BAR, status);
        burning(graphics, left, top, width, ROUND_BAR, status);
        graphics.drawManaged(() -> damagePlate(graphics::fill, size.width(), status));
        charm(graphics, left, top, width, status);
        roundWindow(graphics, size.width() - SIDE - FocusRing.SIZE / 2, 1 + FocusRing.SIZE / 2, status);
    }

    /** The metal under the bar with the damage in it. It ends behind the window and is as wide as the number needs. */
    static void damagePlate(Canvas canvas, int lookWidth, EnergyStatus status) {
        int number = MetalNumber.width(status.blows().damageText());
        int middle = ROUND_NUMBER_RIGHT - (ROUND_WIDTH - lookWidth) - number / 2;
        int left = middle - number / 2 - 5;
        int behindWindow = lookWidth - SIDE - FocusRing.SIZE / 2 - 5;
        for (int row = 0; row < ROUND_PLATE; row++) {
            // The lower corner is cut off, so that the plate runs into the ring.
            int from = left + Math.max(0, row - (ROUND_PLATE - 3)) * 2;
            canvas.fill(from - 1, ROUND_LOWER_BEAM + row, behindWindow, ROUND_LOWER_BEAM + row + 1, GateArt.IRON_DARK);
            if (row < ROUND_PLATE - 1) {
                canvas.fill(from, ROUND_LOWER_BEAM + row, behindWindow, ROUND_LOWER_BEAM + row + 1, MetalNumber.metal(status, row, ROUND_PLATE - 1, false));
                canvas.fill(from + 2, ROUND_LOWER_BEAM + row, behindWindow, ROUND_LOWER_BEAM + row + 1, MetalNumber.metal(status, row, ROUND_PLATE - 1, true));
            }
        }
        MetalNumber.draw(canvas, middle, ROUND_LOWER_BEAM + 3, status);
    }

    /** The round window with the eye and the ring of the Focus, its middle at (x, y). */
    private static void roundWindow(GuiGraphics graphics, int x, int y, EnergyStatus status) {
        window(graphics, x, y, status);
        GateFrame.style(graphics, GateFrame.RING, status.growth(), x, y, status.calm());
        inWindow(graphics, x, y, status);
    }

    /** The window alone: its frame is the look's. */
    static void window(GuiGraphics graphics, int x, int y, EnergyStatus status) {
        GateArt window = status.isFull() ? GateArt.ROUND_WINDOW_LIT : GateArt.ROUND_WINDOW;
        window.draw(graphics, x - window.width() / 2, y - window.height() / 2);
    }

    static void inWindow(GuiGraphics graphics, int x, int y, EnergyStatus status) {
        graphics.drawManaged(() -> FocusRing.draw(graphics::fill, x - FocusRing.SIZE / 2, y - FocusRing.SIZE / 2, status));
        eye(graphics, x - 1, y, status);
    }

    // =====================================================================
    // The wide gate: two bars and the eye in a pointed arch, the damage cut into the plate under it
    // =====================================================================

    static void drawWide(GuiGraphics graphics, UiSize size) {
        if (size.height() != GATE_HEIGHT) {
            drawLow(graphics, size);
            return;
        }
        EnergyStatus status = EnergyStatus.now();
        GateArt art = GateArt.WIDE;
        int leftOut = art.width() - WIDE_WIDTH;
        art.piece(graphics, 0, 0, 0, 0, WIDE_SEAM, art.height());
        art.piece(graphics, WIDE_SEAM, 0, WIDE_SEAM + leftOut, 0, WIDE_WIDTH - WIDE_SEAM, art.height());
        int archLeft = WIDE_WIDTH - SIDE - ARCH;
        // The bars reach to the arch: there is no dark field between them.
        graphics.fill(5, ROOF + 4, archLeft + 1, WIDE_LOWER_BEAM, GateArt.IRON_DARK);
        if (status.isFull()) {
            GateArt.WIDE_ARCH_LIT.draw(graphics, archLeft - 2, 0);
        }
        GateFrame.left(graphics, status.growth(), archLeft + 2, WIDE_LOWER_BEAM, archLeft - 1, -1, 3, archLeft - 4, status.calm());
        GateFrame.style(graphics, GateFrame.ARCH, status.growth(), archLeft, 0, status.calm());
        int left = SIDE + 6;
        int width = archLeft - 3 - left;
        track(graphics, left, ROOF + 5, width, 9);
        energyBar(graphics, left, ROOF + 5, width, 9, status);
        track(graphics, left, ROOF + 16, width, GateArt.FOCUS_HIGH.height());
        focusBar(graphics, GateArt.FOCUS_HIGH, left, ROOF + 16, width, status);
        burning(graphics, left, ROOF + 5, width, 9, status);
        charm(graphics, left, ROOF + 5, width, status);
        eye(graphics, archLeft + 13, ROOF + 12, status);
        graphics.drawManaged(() -> MetalNumber.plate(graphics::fill, archLeft + 2, ROOF + 20, archLeft + 25, ROOF + 32, archLeft + 14, status));
    }

    // =====================================================================
    // The low gate: two bars under a small eye in the keystone, the damage cut into the plate beside them
    // =====================================================================

    static void drawLow(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        int gate = size.width() - LOW_FREE;
        graphics.drawManaged(() -> lowMetal(graphics::fill, gate, status));
        GateFrame.left(graphics, status.growth(), gate - 2, LOW_LOWER_BEAM, gate - 3, gate - 1, 3, gate - 6, status.calm());

        int left = SIDE + 5;
        // On a narrow screen the bars matter more than the number.
        int plate = gate < LOW_WITH_NUMBER ? 0 : LOW_PLATE;
        int width = gate - 2 * left - (plate > 0 ? plate + 2 : 0);
        track(graphics, left, ROOF + 5, width, 7);
        energyBar(graphics, left, ROOF + 5, width, 7, status);
        track(graphics, left, ROOF + 14, width, GateArt.FOCUS_LOW.height());
        focusBar(graphics, GateArt.FOCUS_LOW, left, ROOF + 14, width, status);
        burning(graphics, left, ROOF + 5, width, 7, status);
        int reserve = CeHudLayout.reserveMarkColumn(status.reserve(), status.capacity(), width);
        if (reserve > 0) {
            GateArt.CHARM_SMALL.draw(graphics, left + reserve - 3, ROOF + 2);
        }

        int keystone = status.motion().flash() && !status.calm() ? GateArt.KEYSTONE_FLASH
            : status.isFull() ? GateArt.KEYSTONE_FULL
            : status.isReady() ? GateArt.KEYSTONE_OPEN
            : status.focus() > 0.0F ? 1 : 0;
        GateArt.KEYSTONE.draw(graphics, keystone, gate / 2 - LOW_KEYSTONE / 2, 0);
        GateFrame.style(graphics, GateFrame.KEYSTONE, status.growth(), gate / 2 - LOW_KEYSTONE / 2, 0, status.calm());
        if (status.isArmed()) {
            graphics.drawManaged(() -> ArmedEye.small(graphics::fill, gate / 2, 6, status));
        }
        if (plate > 0) {
            int right = gate - left + 1;
            graphics.drawManaged(() -> MetalNumber.plate(graphics::fill, right - plate, ROOF + 4, right, LOW_LOWER_BEAM - 2, right - plate / 2, status));
        }
    }

    /** The dark body of the low gate and the lower row of its lower beam; {@link GateFrame#left} draws the rest of its metal. */
    private static void lowMetal(Canvas canvas, int gate, EnergyStatus status) {
        canvas.fill(1, ROOF, gate - 1, LOW_LOWER_BEAM + 3, GateArt.IRON_DARK);
        canvas.fill(3, LOW_LOWER_BEAM + 1, gate - 3, LOW_LOWER_BEAM + 2, GateFrame.METAL[status.growth().energy().shown(status.calm())][2]);
    }

    // =====================================================================
    // The parts the gates share
    // =====================================================================

    /** An empty bar with its dark edge. */
    static void track(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, GateArt.IRON_DARK);
        graphics.fill(x, y, x + width, y + height, GateArt.TRACK);
    }

    /** The energy itself burns over the beam, the higher the faster it is spent; its tips stay below the top of the box. */
    private static void burning(GuiGraphics graphics, int x, int y, int width, int height, EnergyStatus status) {
        graphics.drawManaged(() -> EnergyFire.burn(graphics::fill, x, y, width, height, y, status.flow().level(), status.effort(), status.seconds(), status.calm()));
    }

    /** The fill of the cursed energy. It streams upwards; its upper row and its end are lighter. */
    static void energyBar(GuiGraphics graphics, int x, int y, int width, int height, EnergyStatus status) {
        int filled = Math.round(status.flow().level() * width);
        GateArt art = GateArt.ENERGY;
        int start = (int) (status.seconds() * 7.0F) % art.height();
        int first = Math.min(height, art.height() - start);
        if (filled > 0) {
            art.piece(graphics, x, y, 0, start, filled, first);
            art.piece(graphics, x, y + first, 0, 0, filled, height - first);
        }
        graphics.drawManaged(() -> {
            graphics.fill(x, y, x + filled, y + 1, GateArt.ENERGY_LIGHT);
            graphics.fill(x, y + height * 2 / 3, x + filled, y + height, 0x302A1060);
            graphics.fill(x, y, x + filled, y + height, EnergyFire.veil(status.flow(), status.calm()));
            EnergyFire.bar(graphics::fill, x, y, width, height,
                row -> row == 0 ? GateArt.ENERGY_LIGHT : row >= height * 2 / 3 ? PixelGrid.mix(GateArt.ENERGY_DEEP, GateArt.ENERGY_BASE, 0.4F) : GateArt.ENERGY_BASE,
                GateArt.TRACK, status.flow(), status.calm());
            EnergyFire.halo(graphics::fill, x, y, width, height, status.flow(), status.calm());
        });
        if (status.motion().charging()) {
            graphics.drawManaged(() -> GateBars.drops(graphics::fill, x, y + 2, filled, height - 1, status.seconds()));
        }
    }

    /** The fill of the Focus, each part in the color of its state, and everything that lies over it. */
    static void focusBar(GuiGraphics graphics, GateArt art, int x, int y, int width, EnergyStatus status) {
        FocusBlows blows = status.blows();
        int filled = CeHudLayout.filledPixels(status.focus(), width);
        int height = art.height();
        int from = 0;
        for (int part = 0; part < blows.parts() && from < filled; part++) {
            int to = Math.min(filled, Math.round((part + 1.0F) * width / blows.parts()));
            int state = part >= blows.ready() ? GateArt.FOCUS_NOT_YET
                : part == blows.ready() - 1 ? GateArt.FOCUS_NEXT : GateArt.FOCUS_READY;
            art.piece(graphics, x + from, y, from, state * height, to - from, height);
            from = to;
        }
        graphics.drawManaged(() -> GateBars.overFocus(graphics::fill, x, y, width, height, status));
    }

    /** The paper charm on the beam at the level cursed energy creeps back to, and its thread down to the bar. */
    private static void charm(GuiGraphics graphics, int barLeft, int barTop, int width, EnergyStatus status) {
        int column = CeHudLayout.reserveMarkColumn(status.reserve(), status.capacity(), width);
        if (column > 0) {
            GateArt.CHARM.draw(graphics, barLeft + column - 3, ROOF - 4);
            graphics.fill(barLeft + column, barTop, barLeft + column + 1, barTop + 2, GateArt.PAPER);
        }
    }

    /**
     * Closed on an empty Focus, open when a blow is ready, in between as far as the Focus is full. A blow lights
     * it up, also the last one. An activated Focus tears it open, and a press in vain makes it twitch.
     *
     * @param x its middle pixel
     */
    private static void eye(GuiGraphics graphics, int x, int y, EnergyStatus status) {
        if (status.isArmed()) {
            graphics.drawManaged(() -> ArmedEye.large(graphics::fill, x, y, status));
            return;
        }
        int number;
        int aside = 0;
        float refused = status.press().refused();
        if (refused >= 0.0F && refused < TWITCH_SECONDS && !status.calm()) {
            // It tries to open and cannot: half open and shut in turn, a pixel to each side.
            boolean opens = (int) (refused / TWITCH_SECONDS * 4.0F) % 2 == 0;
            number = opens ? 2 : 0;
            aside = opens ? 1 : -1;
        } else if (status.motion().flash() && !status.calm()) {
            number = GateArt.EYE_FLASH;
        } else if (status.isReady()) {
            number = status.isFull() ? GateArt.EYE_FULL : GateArt.EYE_OPEN;
        } else {
            number = !(status.focus() > 0.0F) ? 0 : status.focus() < 0.35F ? 1 : 2;
        }
        GateArt.EYE.draw(graphics, number, x - GateArt.EYE.width() / 2 + aside, y - GateArt.EYE.height() / 2);
    }
}
