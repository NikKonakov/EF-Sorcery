package com.sorcery.epicfightsorcery.client.ui;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * A number a player sets with the mouse, as one row of a {@link ButtonGrid}: a button for less, a bar to press or to drag along,
 * a button for more, the number in words, and a button that gives back the usual one. A number that is not the usual one is
 * written in gold with a point before it, and a notch in the bar always shows where the usual one is.
 * <p>
 * The feature says what the number is and what happens with a new one. The new one may come back only a moment later, from the
 * server: until then the row shows what was asked for, so that quick presses add up.
 */
public final class UiDial {

    /** Tunes how long the bar is, and how wide its handle. */
    static final int BAR = 66;
    private static final int HANDLE = 4;
    /** Tunes how long the row believes in a number it has asked for. */
    private static final long BELIEVES_MILLIS = 1000L;
    /** The point before a number that is not the usual one, and the free space round it. */
    private static final int POINT = 3;
    private static final int POINT_ROOM = POINT + 6;
    /** Two numbers this close are the same one. */
    private static final double SAME = 1.0E-6;

    /**
     * What the number can be.
     *
     * @param step how much a press of a button changes; the bar goes in these steps too
     */
    public record Range(double min, double max, double step, double usual) {

        /** The nearest number a player can set. */
        double nearest(double wanted) {
            double inside = Math.max(this.min, Math.min(this.max, wanted));
            double stepped = Math.round(inside / this.step) * this.step;
            // Four digits are enough for every step, and so 0.1 three times is 0.3 and not 0.30000000000000004.
            return Math.max(this.min, Math.min(this.max, Math.round(stepped * 10000.0) / 10000.0));
        }

        /** Where the number stands on the bar, 0 to 1. */
        double place(double number) {
            return Math.max(0.0, Math.min(1.0, (number - this.min) / (this.max - this.min)));
        }
    }

    private final String name;
    private final Range range;
    private final DoubleSupplier number;
    private final Supplier<Boolean> isUsual;
    private final DoubleFunction<String> words;
    private final DoubleConsumer set;

    final ButtonGrid.Button less;
    final ButtonGrid.Button bar;
    final ButtonGrid.Button more;
    final ButtonGrid.Button back;

    private double asked;
    private long askedAt = Long.MIN_VALUE / 2;
    private boolean held;

    /**
     * @param hint    what the number means, shown when the mouse rests on the row
     * @param problem why it cannot be changed now, or null when it can
     * @param number  the number now
     * @param isUsual whether everything behind it is as usual
     * @param words   the number as a player reads it, with its unit
     * @param set     what a new number does
     * @param usual   gives back the usual one
     */
    public UiDial(String name, String hint, Supplier<String> problem, Range range, DoubleSupplier number, Supplier<Boolean> isUsual,
            DoubleFunction<String> words, DoubleConsumer set, Runnable usual) {
        this.name = name;
        this.range = range;
        this.number = number;
        this.isUsual = isUsual;
        this.words = words;
        this.set = set;
        this.less = new ButtonGrid.Button(name, hint, problem, () -> false, () -> this.ask(this.shown() - range.step()));
        this.bar = new ButtonGrid.Button(name, hint, problem, () -> false, () -> { });
        this.more = new ButtonGrid.Button(name, hint, problem, () -> false, () -> this.ask(this.shown() + range.step()));
        this.back = new ButtonGrid.Button(name, name + "\nBack to the usual number", () -> isUsual.get() ? name + " is as usual" : problem.get(),
            () -> false, () -> {
                this.believe(range.usual());
                usual.run();
            });
    }

    String name() {
        return this.name;
    }

    List<ButtonGrid.Button> buttons() {
        return List.of(this.less, this.bar, this.more, this.back);
    }

    private void believe(double wanted) {
        this.asked = wanted;
        this.askedAt = Util.getMillis();
    }

    private void ask(double wanted) {
        double nearest = this.range.nearest(wanted);
        // At the end of the bar there is nothing to ask for.
        if (Math.abs(nearest - this.shown()) > SAME || this.held) {
            this.believe(nearest);
            this.set.accept(nearest);
        }
    }

    /** The number to show: the one asked for, until it had the time to arrive. */
    double shown() {
        return this.held || Util.getMillis() - this.askedAt < BELIEVES_MILLIS ? this.asked : this.number.getAsDouble();
    }

    private boolean isUsualNow() {
        return this.held || Util.getMillis() - this.askedAt < BELIEVES_MILLIS ? Math.abs(this.asked - this.range.usual()) < SAME : this.isUsual.get();
    }

    // =====================================================================
    // The mouse on the bar
    // =====================================================================

    /** The mouse is down on the bar, or moves with its button down. @param x from the left end of the bar */
    void hold(double x) {
        if (this.bar.enabled()) {
            this.held = true;
            this.asked = this.range.nearest(this.range.min() + (x - HANDLE / 2.0) / (BAR - HANDLE) * (this.range.max() - this.range.min()));
        }
    }

    /** The mouse lets go: only now the number is set, so that dragging does not send every number on the way. */
    void letGo() {
        if (this.held) {
            this.ask(this.asked);
            this.held = false;
        }
    }

    // =====================================================================
    // Drawing
    // =====================================================================

    /** How wide the number can become. */
    int numberWidth(ToIntFunction<String> width) {
        // The smallest one too: below zero it has a minus sign.
        return POINT_ROOM + Math.max(Math.max(width.applyAsInt(this.words.apply(this.range.max())), width.applyAsInt(this.words.apply(this.range.min()))),
            Math.max(width.applyAsInt(this.words.apply(this.range.usual())),
                width.applyAsInt(this.words.apply(this.range.nearest(this.range.usual() + this.range.step())))));
    }

    /** What stands on one of its buttons. The ground and the edge are drawn already. */
    void drawOn(GuiGraphics graphics, ButtonGrid.Button button, HudBox box, boolean pointed) {
        boolean enabled = button.enabled();
        if (button != this.bar) {
            UiIcon icon = button == this.less ? UiIcon.SMALLER : button == this.more ? UiIcon.LARGER : UiIcon.RESET;
            icon.draw(graphics, box.x() + 1, box.y() + 1, UiTheme.onButton(enabled, pointed));
            return;
        }
        int inside = box.width() - HANDLE;
        int handle = box.x() + (int) Math.round(this.range.place(this.shown()) * inside);
        int top = box.y() + 1;
        int bottom = box.y() + box.height() - 1;
        if (enabled) {
            graphics.fill(box.x() + 1, top, handle + 1, bottom, UiTheme.BUTTON_LIT);
        }
        int notch = box.x() + (int) Math.round(this.range.place(this.range.usual()) * inside) + HANDLE / 2;
        graphics.fill(notch, top, notch + 1, top + 3, UiTheme.TEXT_DIM);
        graphics.fill(notch, bottom - 3, notch + 1, bottom, UiTheme.TEXT_DIM);
        graphics.fill(handle, box.y(), handle + HANDLE, box.y() + box.height(), UiTheme.onButton(enabled, pointed || this.held));
    }

    /** The number, with its left edge here. */
    void drawNumber(GuiGraphics graphics, Font font, int x, int y) {
        boolean usual = this.isUsualNow();
        if (!usual) {
            graphics.fill(x + 3, y + 2, x + 3 + POINT, y + 2 + POINT, UiTheme.GOLD);
        }
        graphics.drawString(font, this.words.apply(this.shown()), x + POINT_ROOM, y, usual ? UiTheme.TEXT : UiTheme.GOLD, false);
    }
}
