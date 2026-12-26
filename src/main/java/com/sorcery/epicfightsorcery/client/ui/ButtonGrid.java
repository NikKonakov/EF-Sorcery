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
    /** A sign and the button's edge round it: a square. */
    static final int SIGN_WIDTH = UiIcon.SIZE + 2;
    /** Tunes how far a sign sinks into the ground of its button while its switch is off, and while it cannot be pressed. */
    private static final int VEIL = 0x90000000;
    private static final int VEIL_OFF = 0xD0000000;
    /** Tunes the height of a line of the problem under the rows. */
    private static final int LINE = 10;

    /**
     * One button.
     *
     * @param words   what stands on it, one or two words
     * @param sign    a sign that stands on it in place of the words, or null
     * @param hint    what pressing it does, shown when the mouse rests on it
     * @param problem why it cannot be pressed now, or null when it can; shown in place of the hint
     * @param lit     true while what it stands for is on
     * @param action  what pressing it does
     */
    public record Button(String words, UiSign sign, String hint, Supplier<String> problem, BooleanSupplier lit, Runnable action) {

        public Button(String words, String hint, Supplier<String> problem, BooleanSupplier lit, Runnable action) {
            this(words, null, hint, problem, lit, action);
        }

        /** The same button with a sign on it in place of its words, all of one width. Its hint has to say the name then. */
        public Button showing(UiSign sign) {
            return new Button(this.words, sign, this.hint, this.problem, this.lit, this.action);
        }

        private int width(ToIntFunction<String> width) {
            return this.sign == null ? width.applyAsInt(this.words) + 2 * WORD_PAD : SIGN_WIDTH;
        }

        boolean enabled() {
            return this.problem.get() == null;
        }

        /** What to show when the mouse rests on it. */
        String explanation() {
            String why = this.problem.get();
            // A sign has no word on it, so the name comes with the reason too.
            return why == null ? this.hint : this.sign == null ? why : this.words + "\n" + why;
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

    /** @param sign stands in place of the name, or null */
    private record Row(String name, UiIcon sign, List<Button> buttons, BooleanSupplier there) {

        private int nameWidth(ToIntFunction<String> width) {
            return this.sign == null ? width.applyAsInt(this.name) : UiIcon.SIZE;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    /** The button the mouse is on, or null. {@link ArrangeScreen} says it with every frame. */
    private Button hovered;

    /** Why the last press did nothing, or empty. Null for a grid that never says it. */
    private Supplier<String> problem;

    /** A row with its buttons, from left to right. The rows stand under each other in the order of the calls. */
    public ButtonGrid row(String name, List<Button> buttons) {
        return this.rowWhile(() -> true, name, buttons);
    }

    /** The same with a sign in place of the row's name. */
    public ButtonGrid row(UiIcon sign, List<Button> buttons) {
        this.rows.add(new Row("", sign, List.copyOf(buttons), () -> true));
        return this;
    }

    /** A row that is there only while this is true, and takes no room otherwise. */
    public ButtonGrid rowWhile(BooleanSupplier there, String name, List<Button> buttons) {
        this.rows.add(new Row(name, null, List.copyOf(buttons), there));
        return this;
    }

    /** Under the rows, in red: why the last press did nothing. Asked every frame. */
    public ButtonGrid problem(Supplier<String> why) {
        this.problem = why;
        return this;
    }

    private List<Row> shownRows() {
        return this.rows.stream().filter(row -> row.there().getAsBoolean()).toList();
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
        // The names of all rows, also of those that are not there now: the buttons do not move aside for them.
        int left = PAD + this.rows.stream().mapToInt(row -> row.nameWidth(width)).max().orElse(0) + 2 * PAD;
        List<Row> shown = this.shownRows();
        for (int i = 0; i < shown.size(); i++) {
            int x = left;
            for (Button button : shown.get(i).buttons()) {
                int wide = button.width(width);
                placed.add(new Placed(button, new HudBox(x, rowTop(i), wide, BUTTON_HEIGHT)));
                x += wide + GAP;
            }
        }
        return placed;
    }

    UiSize size(ToIntFunction<String> width) {
        // One line has its room also while there is no problem: a window that grows can push its buttons up under the mouse.
        int lines = this.problem == null ? 0 : Math.max(1, this.problemLines(width).size());
        return new UiSize(this.right(width) + PAD, rowTop(this.shownRows().size()) - GAP + PAD + (lines == 0 ? 0 : lines * LINE + GAP));
    }

    private int right(ToIntFunction<String> width) {
        return this.placed(width).stream().mapToInt(placed -> placed.box().x() + placed.box().width()).max().orElse(0);
    }

    /** The problem, broken between its words so that it makes the window no wider. */
    List<String> problemLines(ToIntFunction<String> width) {
        List<String> lines = new ArrayList<>();
        if (this.problem == null) {
            return lines;
        }
        int room = this.right(width) - PAD;
        for (String word : this.problem.get().split("\\s+")) {
            String longer = lines.isEmpty() ? word : lines.getLast() + " " + word;
            if (!lines.isEmpty() && width.applyAsInt(longer) <= room) {
                lines.set(lines.size() - 1, longer);
            } else if (!word.isEmpty()) {
                lines.add(word);
            }
        }
        return lines;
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
        List<Row> shown = this.shownRows();
        for (int i = 0; i < shown.size(); i++) {
            Row row = shown.get(i);
            if (row.sign() != null) {
                row.sign().draw(graphics, PAD, rowTop(i) + (BUTTON_HEIGHT - UiIcon.SIZE) / 2, UiTheme.TEXT_DIM);
            } else {
                graphics.drawString(font, row.name(), PAD, rowTop(i) + (BUTTON_HEIGHT - 8) / 2 + 1, UiTheme.TEXT_DIM, false);
            }
        }
        for (Placed placed : this.placed(font::width)) {
            HudBox box = placed.box();
            boolean enabled = placed.button().enabled();
            boolean pointed = placed.button() == this.hovered;
            boolean lit = placed.button().lit().getAsBoolean();
            UiTheme.button(graphics, box.x(), box.y(), box.width(), box.height(), enabled, pointed);
            if (placed.button().sign() != null) {
                drawSign(graphics, placed.button().sign(), box, enabled, pointed, lit);
                continue;
            }
            if (lit) {
                graphics.fill(box.x() + 1, box.y() + 1, box.x() + box.width() - 1, box.y() + box.height() - 1, UiTheme.BUTTON_LIT);
            }
            graphics.drawString(font, placed.button().words(), box.x() + WORD_PAD, box.y() + (BUTTON_HEIGHT - 8) / 2 + 1,
                UiTheme.onButton(enabled, pointed || lit), false);
        }
        List<String> problemLines = this.problemLines(font::width);
        for (int i = 0; i < problemLines.size(); i++) {
            graphics.drawString(font, problemLines.get(i), PAD, rowTop(shown.size()) + PAD + i * LINE, UiTheme.RED, false);
        }
    }

    /**
     * On: the sign in its full colors in a bright frame. Off: it is dim, in the edge of every button. So the frame tells it
     * too, not the color alone. The ground stays dark in both, or a violet sign would drown in it.
     */
    private static void drawSign(GuiGraphics graphics, UiSign sign, HudBox box, boolean enabled, boolean pointed, boolean lit) {
        sign.draw(graphics, box.x() + 1, box.y() + 1);
        if (lit) {
            graphics.renderOutline(box.x(), box.y(), box.width(), box.height(), pointed ? UiTheme.GOLD : UiTheme.TEXT);
        } else if (!pointed || !enabled) {
            int ground = (enabled ? UiTheme.BUTTON : UiTheme.BUTTON_OFF) & 0xFFFFFF;
            graphics.fill(box.x() + 1, box.y() + 1, box.x() + box.width() - 1, box.y() + box.height() - 1, (enabled ? VEIL : VEIL_OFF) | ground);
        }
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }
}
