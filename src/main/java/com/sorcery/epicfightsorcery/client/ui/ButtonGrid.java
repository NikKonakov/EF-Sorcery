package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Rows of buttons as the content of a window ({@link UiBuilder#buttonGrid}): a name on the left and
 * its buttons beside it. The buttons can be pressed while the mouse is free, on {@link ArrangeScreen}.
 * <p>
 * The feature says what each button does and whether it is lit. Where the buttons stand is worked
 * out here from the lengths of the words, as plain arithmetic, so {@code ButtonGridTest} checks it.
 */
public final class ButtonGrid {

    /** Tunes the height of a button: the same as a window's title bar, so it is as easy to hit. */
    static final int BUTTON_HEIGHT = WindowFrame.BAR;
    /** Tunes the free space around the rows, between two rows and two buttons, and beside the words on a button. */
    static final int PAD = 4;
    static final int GAP = 2;
    static final int WORD_PAD = 4;

    /**
     * One button.
     *
     * @param words   what stands on it, one or two words
     * @param hint    what pressing it does, shown when the mouse rests on it
     * @param problem why it cannot be pressed now, or null when it can; shown in place of the hint
     * @param lit     true while what it stands for is on
     * @param action  what pressing it does
     */
    public record Button(String words, String hint, Supplier<String> problem, BooleanSupplier lit, Runnable action) {

        boolean enabled() {
            return this.problem.get() == null;
        }

        /** What to show when the mouse rests on it. */
        String explanation() {
            String why = this.problem.get();
            return why == null ? this.hint : why;
        }

        void press() {
            if (this.enabled()) {
                this.action.run();
            }
        }
    }

    /** A button and where it stands, in the grid's own pixels. */
    record Placed(Button button, HudBox box) {
    }

    private record Row(String name, List<Button> buttons) {
    }

    private final List<Row> rows = new ArrayList<>();
    /** The button the mouse is on, or null. {@link ArrangeScreen} says it with every frame. */
    private Button hovered;

    /** A row with its buttons, from left to right. The rows stand under each other in the order of the calls. */
    public ButtonGrid row(String name, List<Button> buttons) {
        this.rows.add(new Row(name, List.copyOf(buttons)));
        return this;
    }

    void hover(Button button) {
        this.hovered = button;
    }

    // =====================================================================
    // Where everything stands
    // =====================================================================

    /** @param width how wide a text is, in pixels */
    List<Placed> placed(ToIntFunction<String> width) {
        List<Placed> placed = new ArrayList<>();
        int left = PAD + this.rows.stream().mapToInt(row -> width.applyAsInt(row.name())).max().orElse(0) + 2 * PAD;
        for (int i = 0; i < this.rows.size(); i++) {
            int x = left;
            for (Button button : this.rows.get(i).buttons()) {
                int wide = width.applyAsInt(button.words()) + 2 * WORD_PAD;
                placed.add(new Placed(button, new HudBox(x, rowTop(i), wide, BUTTON_HEIGHT)));
                x += wide + GAP;
            }
        }
        return placed;
    }

    UiSize size(ToIntFunction<String> width) {
        int right = this.placed(width).stream().mapToInt(placed -> placed.box().x() + placed.box().width()).max().orElse(0);
        return new UiSize(right + PAD, rowTop(this.rows.size()) - GAP + PAD);
    }

    /** The button at this point of the grid, or null. */
    Button at(double x, double y, ToIntFunction<String> width) {
        for (Placed placed : this.placed(width)) {
            if (placed.box().contains(x, y)) {
                return placed.button();
            }
        }
        return null;
    }

    private static int rowTop(int row) {
        return PAD + row * (BUTTON_HEIGHT + GAP);
    }

    // =====================================================================
    // Drawing
    // =====================================================================

    /** While the player gave it no size it is drawn as large as a title bar, so its buttons can be hit at every interface scale. */
    UiFit fit(UiSize room, Float chosen) {
        UiSize size = this.size(font()::width);
        float wanted = chosen != null ? chosen : WindowFrame.scaleFor((int) Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
        return new UiFit(size, HudSpots.fitSize(wanted, size.width(), size.height(), room.width(), room.height()));
    }

    Button at(double x, double y) {
        return this.at(x, y, font()::width);
    }

    void draw(GuiGraphics graphics, UiSize size) {
        Font font = font();
        for (int i = 0; i < this.rows.size(); i++) {
            graphics.drawString(font, this.rows.get(i).name(), PAD, rowTop(i) + (BUTTON_HEIGHT - 8) / 2 + 1, UiTheme.TEXT_DIM, false);
        }
        for (Placed placed : this.placed(font::width)) {
            HudBox box = placed.box();
            boolean enabled = placed.button().enabled();
            boolean pointed = placed.button() == this.hovered;
            boolean lit = placed.button().lit().getAsBoolean();
            UiTheme.button(graphics, box.x(), box.y(), box.width(), box.height(), enabled, pointed);
            if (lit) {
                graphics.fill(box.x() + 1, box.y() + 1, box.x() + box.width() - 1, box.y() + box.height() - 1, UiTheme.BUTTON_LIT);
            }
            graphics.drawString(font, placed.button().words(), box.x() + WORD_PAD, box.y() + (BUTTON_HEIGHT - 8) / 2 + 1,
                UiTheme.onButton(enabled, pointed || lit), false);
        }
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }
}
