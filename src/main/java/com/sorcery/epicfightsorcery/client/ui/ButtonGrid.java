package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Rows of buttons as the content of a window ({@link UiBuilder#buttonGrid}): a name on the left and
 * its buttons beside it. The buttons can be pressed while the mouse is free, on {@link ArrangeScreen}.
 * <p>
 * The feature says what each button does and whether it is lit. Where the buttons stand is worked
 * out here from the lengths of the words, as plain arithmetic, so {@code ButtonGridTest} checks it.
 * <p>
 * The rows after the first {@link #tab} stand on tabs, one of which is open; what comes before it is there on every tab. All tabs
 * are as wide as the widest one, so nothing moves under the mouse that changes between them. A row can also be a number, {@link UiDial}.
 * <p>
 * A row with more buttons than the screen has room for goes on in the next line ({@link #roomAcross}): the window is as wide as its
 * widest row, and one row too long for the screen would make every letter of the window smaller.
 * <p>
 * A grid with {@link #threeViews} can be looked at in three ways (the author: "more icons, not text... variations: text, icons and
 * text, icons"): a button with a sign ({@link Button#signed}) shows its words, its sign beside them, or the sign alone. The two
 * arrows of the window's title bar go through them, as through the looks of any other part. A button without a sign keeps its
 * words in all three, so nothing is lost while signs are missing.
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
    /** Tunes the free space between a sign and the words beside it. */
    static final int SIGN_GAP = 2;
    /** Tunes how far a sign sinks into the ground of its button while its switch is off, and while it cannot be pressed. */
    private static final int VEIL = 0x90000000;
    private static final int VEIL_OFF = 0xD0000000;
    /** Tunes the height of a line of the problem under the rows. */
    private static final int LINE = 10;
    /** Tunes how few rows of a tab the smallest window still shows: fewer could not be told from a broken window. */
    private static final int FEWEST_ROWS = 3;
    /** Tunes the width of the bar that shows which part of a long tab is in the window. It stands in the free edge at the right. */
    private static final int SCROLL_BAR = 2;

    /** The three ways to look at a grid with {@link #threeViews}. */
    public enum View {
        /**
         * The first one, which a player has who never chose: the sign beside its words, so that nobody has to find the arrows to see
         * a sign at all (the author, playing: "there are no icons in the test menu").
         */
        SIGNS_AND_WORDS("both"),
        WORDS("words"),
        /** A group stands in one row then, and the name comes when the mouse rests on a sign. */
        SIGNS("signs");

        private final String id;

        View(String id) {
            this.id = id;
        }

        /** What the choice is saved as, so it never changes. */
        public String id() {
            return this.id;
        }

        /** The key of its name in en_us.json. */
        String nameKey() {
            return "ui.epicfight_sorcery.grid.view." + this.id;
        }
    }

    /** What stands on a button. */
    enum Shows {
        WORDS,
        SIGN_AND_WORDS,
        SIGN
    }

    /**
     * One button.
     *
     * @param words      what stands on it, one or two words
     * @param sign       its sign, or null
     * @param signAlways the sign stands in place of the words in every view
     * @param hint       what pressing it does, shown when the mouse rests on it
     * @param problem    why it cannot be pressed now, or null when it can; shown in place of the hint
     * @param lit        true while what it stands for is on
     * @param action     what pressing it does
     */
    public record Button(String words, UiSign sign, boolean signAlways, String hint, Supplier<String> problem, BooleanSupplier lit, Runnable action) {

        public Button(String words, String hint, Supplier<String> problem, BooleanSupplier lit, Runnable action) {
            this(words, null, false, hint, problem, lit, action);
        }

        /** The same button with a sign on it in place of its words, in every view. Its hint has to say the name then. */
        public Button showing(UiSign sign) {
            return new Button(this.words, sign, true, this.hint, this.problem, this.lit, this.action);
        }

        /** The same button with a sign that the view of its grid shows beside its words or in place of them ({@link View}). */
        public Button signed(UiSign sign) {
            return new Button(this.words, sign, false, this.hint, this.problem, this.lit, this.action);
        }

        Shows shows(View view) {
            if (this.sign == null || !this.signAlways && view == View.WORDS) {
                return Shows.WORDS;
            }
            return this.signAlways || view == View.SIGNS ? Shows.SIGN : Shows.SIGN_AND_WORDS;
        }

        private int width(ToIntFunction<String> width, View view) {
            return switch (this.shows(view)) {
                case WORDS -> width.applyAsInt(this.words) + 2 * WORD_PAD;
                case SIGN_AND_WORDS -> SIGN_WIDTH + SIGN_GAP + width.applyAsInt(this.words) + WORD_PAD;
                case SIGN -> SIGN_WIDTH;
            };
        }

        boolean enabled() {
            return this.problem.get() == null;
        }

        /** What to show when the mouse rests on it. */
        String explanation(View view) {
            String why = this.problem.get();
            boolean onlyASign = this.shows(view) == Shows.SIGN;
            if (why != null) {
                // A sign has no word on it, so the name comes with the reason too.
                return onlyASign ? this.words + "\n" + why : why;
            }
            // A button that always shows its sign says its name in its hint; one that does so in this view only is named here.
            return onlyASign && !this.signAlways && !this.hint.startsWith(this.words) ? this.words + "\n" + this.hint : this.hint;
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
    private record Row(String name, UiIcon sign, UiDial dial, List<Button> buttons, BooleanSupplier there) {

        private int nameWidth(ToIntFunction<String> width) {
            return this.sign == null ? width.applyAsInt(this.name) : UiIcon.SIZE;
        }

        /** It has no name of its own: its buttons go on from the row above it. */
        private boolean goesOn() {
            return this.name.isEmpty() && this.sign == null && this.dial == null;
        }

        private boolean isAllSigns(View view) {
            return this.dial == null && this.buttons.stream().allMatch(button -> button.shows(view) == Shows.SIGN);
        }
    }

    /** @param id what it is remembered by */
    private record Tab(String id, Button button, List<Row> rows) {
    }

    /**
     * @param there the rows of a list that were there, and
     * @param view  how the grid was looked at, when
     * @param rows  these stood in the window for them
     */
    private record Standing(List<Row> there, View view, List<Row> rows) {

        private boolean isFor(List<Row> there, View view) {
            if (this.view != view || this.there.size() != there.size()) {
                return false;
            }
            for (int i = 0; i < there.size(); i++) {
                if (this.there.get(i) != there.get(i)) {
                    return false;
                }
            }
            return true;
        }
    }

    /** What is there on every tab. */
    private final List<Row> rows = new ArrayList<>();
    private final List<Tab> tabs = new ArrayList<>();
    private Supplier<String> openTab = () -> null;
    private Consumer<String> opens = id -> { };
    /**
     * How many rows of a tab have room in the window. A tab with more shows so many, and the mouse wheel brings the others
     * ({@link #scroll}); what is always there, the tabs and the line of the problem do not move.
     */
    private int roomForRows = Integer.MAX_VALUE;
    /**
     * How wide a row may be with the free edge at its right, in the grid's own pixels: a row with more buttons goes on in the next
     * line. {@link #fit} says it for the screen, a test for itself; until then no row is too long.
     */
    private int roomAcross = Integer.MAX_VALUE;
    /** How wide a text is, for {@link #roomAcross}: the rows are broken where nobody hands a font in. */
    private ToIntFunction<String> measured = text -> 0;
    /**
     * The rows of a list as they stand in the window, by the list. Kept from one {@link #roomAcross} to the next: breaking them
     * measures every button, and one frame asks for the rows dozens of times.
     */
    private final Map<List<Row>, Standing> standing = new IdentityHashMap<>();
    /** The first row of a tab that is in the window, by the tab's id: 0 until the wheel has moved it. */
    private final Map<String, Integer> firstRow = new HashMap<>();
    /** The button the mouse is on, or null. {@link ArrangeScreen} says it with every frame. */
    private Button hovered;

    /** Why the last press did nothing, or empty. Null for a grid that never says it. */
    private Supplier<String> problem;
    private boolean hasViews;
    /** The id of the view the player chose, or null. The window the grid stands in says it ({@code UiElement}). */
    private Supplier<String> chosenView = () -> null;

    /** Gives a button its sign by the tab it stands on and its words, or null for one that keeps its words. */
    @FunctionalInterface
    public interface Signs {
        /** @param tab the id of the tab, "" for a row that is there on every tab */
        UiSign of(String tab, String words);
    }

    private Signs signs = (tab, words) -> null;

    /**
     * Where the buttons of the rows after this call get their signs for the views, each one that has none of its own. So the
     * rows of a feature say nothing about signs: a new button stands in every view at once, with its words until it has a sign.
     */
    public ButtonGrid signs(Signs signs) {
        this.signs = signs;
        return this;
    }

    private List<Button> withTheirSigns(List<Button> buttons) {
        String tab = this.tabs.isEmpty() ? "" : this.tabs.getLast().id();
        return buttons.stream().map(button -> {
            UiSign sign = button.sign() == null ? this.signs.of(tab, button.words()) : null;
            return sign == null ? button : button.signed(sign);
        }).toList();
    }

    /** A row with its buttons, from left to right. The rows stand under each other in the order of the calls. */
    public ButtonGrid row(String name, List<Button> buttons) {
        return this.rowWhile(() -> true, name, buttons);
    }

    /** The same with a sign in place of the row's name. */
    public ButtonGrid row(UiIcon sign, List<Button> buttons) {
        this.building().add(new Row("", sign, null, List.copyOf(buttons), () -> true));
        return this;
    }

    /** A row with a number to set. */
    public ButtonGrid row(UiDial dial) {
        this.building().add(new Row(dial.name(), null, dial, dial.buttons(), () -> true));
        return this;
    }

    /**
     * Which tab is open is kept by the feature, so that it can last longer than the window.
     *
     * @param open  the id of the open one; an unknown one, or null, is the first
     * @param opens keeps the id of a tab the player has pressed
     */
    public ButtonGrid tabs(Supplier<String> open, Consumer<String> opens) {
        this.openTab = open;
        this.opens = opens;
        return this;
    }

    /**
     * Its buttons with a sign ({@link Button#signed}, {@link #signs}) can be looked at in three ways, {@link View}. The window it stands in gets
     * the two arrows for it and keeps the choice as its look.
     */
    public ButtonGrid threeViews() {
        this.hasViews = true;
        return this;
    }

    boolean hasViews() {
        return this.hasViews;
    }

    /** @param chosen the id of the view the player chose, or null; asked every frame */
    void viewIs(Supplier<String> chosen) {
        this.chosenView = chosen;
    }

    /** How it is looked at now: in words without the three views; with them the player's choice, or the first when they made none. */
    public View view() {
        if (!this.hasViews) {
            return View.WORDS;
        }
        String chosen = this.chosenView.get();
        for (View view : View.values()) {
            if (view.id().equals(chosen)) {
                return view;
            }
        }
        return View.values()[0];
    }

    /** What to show when the mouse rests on this button of the grid. */
    String explanation(Button button) {
        return button.explanation(this.view());
    }

    /** The rows after this call stand on a tab of this name. It has no hint: that would hide what the tab has just shown. */
    public ButtonGrid tab(String id, String name) {
        this.tabs.add(new Tab(id, new Button(name, "", () -> null, () -> this.open() != null && this.open().id().equals(id), () -> this.opens.accept(id)), new ArrayList<>()));
        return this;
    }

    public List<String> tabIds() {
        return this.tabs.stream().map(Tab::id).toList();
    }

    /** As if the player had pressed it. */
    public void openTab(String id) {
        this.opens.accept(id);
    }

    /** The tab that is open, or null for a grid without tabs. */
    private Tab open() {
        String id = this.openTab.get();
        return this.tabs.stream().filter(tab -> tab.id().equals(id)).findFirst().orElse(this.tabs.isEmpty() ? null : this.tabs.getFirst());
    }

    private List<Row> building() {
        return this.tabs.isEmpty() ? this.rows : this.tabs.getLast().rows();
    }

    /** A row that is there only while this is true, and takes no room otherwise. */
    public ButtonGrid rowWhile(BooleanSupplier there, String name, List<Button> buttons) {
        this.building().add(new Row(name, null, null, this.withTheirSigns(buttons), there));
        return this;
    }

    /** Under the rows, in red: why the last press did nothing. Asked every frame. */
    public ButtonGrid problem(Supplier<String> why) {
        this.problem = why;
        return this;
    }

    /**
     * The rows that are there now, as they stand in the window. With signs only, a row without a name stands in the row above it
     * when both are all signs: without words a group needs one row. A row too long for the screen goes on in a line of its own.
     */
    private List<Row> there(List<Row> rows) {
        List<Row> there = rows.stream().filter(row -> row.there().getAsBoolean()).toList();
        View view = this.view();
        Standing kept = this.standing.get(rows);
        if (kept == null || !kept.isFor(there, view)) {
            kept = new Standing(there, view, this.brokenToFit(rows, view == View.SIGNS ? joined(there, view) : there, view));
            this.standing.put(rows, kept);
        }
        return kept.rows();
    }

    private static List<Row> joined(List<Row> there, View view) {
        List<Row> joined = new ArrayList<>();
        for (Row row : there) {
            Row above = joined.isEmpty() ? null : joined.getLast();
            if (above != null && row.goesOn() && row.isAllSigns(view) && above.isAllSigns(view)) {
                joined.set(joined.size() - 1, new Row(above.name(), above.sign(), null, Stream.concat(above.buttons().stream(), row.buttons().stream()).toList(), () -> true));
            } else {
                joined.add(row);
            }
        }
        return joined;
    }

    /**
     * These rows with every one that is too long for {@link #roomAcross} broken into lines: the first keeps the row's name, the
     * others go on under its buttons as a row without a name does. A button stands alone in a line before it is cut, and a
     * number is never broken.
     *
     * @param all the list the rows are from: its names say where the buttons begin
     */
    private List<Row> brokenToFit(List<Row> all, List<Row> there, View view) {
        if (this.roomAcross == Integer.MAX_VALUE) {
            return there;
        }
        int room = this.roomAcross - PAD - buttonsLeft(all, this.measured);
        List<Row> broken = new ArrayList<>();
        for (Row row : there) {
            if (row.dial() != null) {
                broken.add(row);
                continue;
            }
            List<Button> line = new ArrayList<>();
            boolean first = true;
            int x = 0;
            for (Button button : row.buttons()) {
                int wide = button.width(this.measured, view);
                if (!line.isEmpty() && x + wide > room) {
                    broken.add(first ? new Row(row.name(), row.sign(), null, line, () -> true) : goingOn(line));
                    first = false;
                    line = new ArrayList<>();
                    x = 0;
                }
                line.add(button);
                x += wide + GAP;
            }
            broken.add(first ? row : goingOn(line));
        }
        return broken;
    }

    private static Row goingOn(List<Button> buttons) {
        return new Row("", null, null, buttons, () -> true);
    }

    /**
     * @param pixels how wide a row may be with the free edge at its right, in the grid's own pixels: {@link #fit} says it for
     *               the screen, a test for itself
     * @param width  how wide a text is; the same as for {@link #placed}
     */
    void roomAcross(int pixels, ToIntFunction<String> width) {
        this.roomAcross = pixels;
        this.measured = width;
        this.standing.clear();
    }

    /** How many rows this tab shows with everything above it. */
    private int height(Tab tab) {
        return there(this.rows).size() + (tab == null ? 0 : 1 + this.onScreen(tab).size());
    }

    // =====================================================================
    // A tab with more rows than the window has room for
    // =====================================================================

    /** The rows of a tab that are in the window now: all of them, or as many as have room, from the one the wheel has brought up. */
    private List<Row> onScreen(Tab tab) {
        List<Row> all = this.there(tab.rows());
        int from = this.firstOf(tab, all.size());
        return all.subList(from, (int) Math.min(all.size(), (long) from + this.roomForRows));
    }

    private int firstOf(Tab tab, int rows) {
        return Math.max(0, Math.min(this.firstRow.getOrDefault(tab.id(), 0), rows - this.roomForRows));
    }

    /** True while the open tab has more rows than the window has room for: the mouse wheel moves them then. */
    boolean scrolls() {
        Tab tab = this.open();
        return tab != null && this.there(tab.rows()).size() > this.roomForRows;
    }

    /** Moves the rows of the open tab, down for a positive number, and stops at its first and its last row. Each tab keeps its own place. */
    void scroll(int rows) {
        Tab tab = this.open();
        if (tab != null) {
            int all = this.there(tab.rows()).size();
            this.firstRow.put(tab.id(), Math.max(0, Math.min(this.firstOf(tab, all) + rows, all - this.roomForRows)));
        }
    }

    /** @param rows how many rows of a tab have room under the tabs: {@link #fit} says it for the screen, a test for itself */
    void roomForRows(int rows) {
        this.roomForRows = Math.max(FEWEST_ROWS, rows);
    }

    /** How many rows of a tab have room in so many pixels of height, under the rows that are always there and the tabs. */
    private int rowsIn(int height, int lines) {
        int rows = (height - 2 * PAD + GAP - (lines == 0 ? 0 : lines * LINE + GAP)) / (BUTTON_HEIGHT + GAP);
        return rows - this.there(this.rows).size() - 1;
    }

    void hover(Button button) {
        this.hovered = button;
    }

    // =====================================================================
    // Where everything stands
    // =====================================================================

    /** @param width how wide a text is, in pixels */
    List<Placed> placed(ToIntFunction<String> width) {
        return this.placed(this.open(), width);
    }

    private List<Placed> placed(Tab tab, ToIntFunction<String> width) {
        List<Placed> placed = new ArrayList<>();
        this.place(placed, this.rows, this.there(this.rows), 0, width);
        if (tab != null) {
            int row = there(this.rows).size();
            this.placeInARow(placed, this.tabs.stream().map(Tab::button).toList(), PAD, row, width);
            this.place(placed, tab.rows(), this.onScreen(tab), row + 1, width);
        }
        return placed;
    }

    /** Every button of a tab, also of the rows the wheel has moved out of the window: what the width of the window is measured by. */
    private List<Placed> placedWhole(Tab tab, ToIntFunction<String> width) {
        List<Placed> placed = new ArrayList<>();
        this.place(placed, this.rows, this.there(this.rows), 0, width);
        if (tab != null) {
            int row = there(this.rows).size();
            this.placeInARow(placed, this.tabs.stream().map(Tab::button).toList(), PAD, row, width);
            this.place(placed, tab.rows(), this.there(tab.rows()), row + 1, width);
        }
        return placed;
    }

    /**
     * @param shown the rows of these that are placed
     * @param first the place of the first of them in the window
     */
    private void place(List<Placed> placed, List<Row> rows, List<Row> shown, int first, ToIntFunction<String> width) {
        int left = buttonsLeft(rows, width);
        // Once for all rows: every number is written out to be measured, and this runs several times a frame.
        int numbers = dialNumbers(rows, width);
        for (int i = 0; i < shown.size(); i++) {
            UiDial dial = shown.get(i).dial();
            if (dial == null) {
                this.placeInARow(placed, shown.get(i).buttons(), left, first + i, width);
                continue;
            }
            int x = left;
            for (Button button : dial.buttons()) {
                x += button == dial.back ? numbers : 0;
                int wide = button == dial.bar ? UiDial.BAR : SIGN_WIDTH;
                placed.add(new Placed(button, new HudBox(x, rowTop(first + i), wide, BUTTON_HEIGHT)));
                x += wide + GAP;
            }
        }
    }

    /** Where the buttons of these rows begin: behind the names of all of them, also of those that are not there now, so the buttons do not move aside for them. */
    private static int buttonsLeft(List<Row> rows, ToIntFunction<String> width) {
        return PAD + rows.stream().mapToInt(row -> row.nameWidth(width)).max().orElse(0) + 2 * PAD;
    }

    /** How much room the numbers of these rows need: the same for all, so that their last buttons stand under each other. */
    private static int dialNumbers(List<Row> rows, ToIntFunction<String> width) {
        return rows.stream().filter(row -> row.dial() != null).mapToInt(row -> row.dial().numberWidth(width)).max().orElse(0) + 2 * GAP;
    }

    private void placeInARow(List<Placed> placed, List<Button> buttons, int left, int row, ToIntFunction<String> width) {
        int x = left;
        View view = this.view();
        for (Button button : buttons) {
            int wide = button.width(width, view);
            placed.add(new Placed(button, new HudBox(x, rowTop(row), wide, BUTTON_HEIGHT)));
            x += wide + GAP;
        }
    }

    UiSize size(ToIntFunction<String> width) {
        // The right edge is measured once and handed on: it places every button of every tab, and the F7 screen asks for the
        // size several times a frame.
        int right = this.right(width);
        return new UiSize(right + PAD, this.heightWith(this.open(), this.linesFor(right, width)));
    }

    /** How many lines the problem has room for: one also while there is none, or a window that grows could push its buttons up under the mouse. */
    private int linesFor(int right, ToIntFunction<String> width) {
        return this.problem == null ? 0 : Math.max(1, this.problemLines(right, width).size());
    }

    private int heightWith(Tab tab, int lines) {
        return rowTop(this.height(tab)) - GAP + PAD + (lines == 0 ? 0 : lines * LINE + GAP);
    }

    /** The same for all tabs. */
    private int right(ToIntFunction<String> width) {
        return (this.tabs.isEmpty() ? Stream.of((Tab) null) : this.tabs.stream()).flatMap(tab -> this.placedWhole(tab, width).stream())
            .mapToInt(placed -> placed.box().x() + placed.box().width()).max().orElse(0);
    }

    /** The problem, broken between its words so that it makes the window no wider. */
    List<String> problemLines(ToIntFunction<String> width) {
        return this.problem == null ? new ArrayList<>() : this.problemLines(this.right(width), width);
    }

    /** @param right the right edge of the buttons, {@link #right} */
    private List<String> problemLines(int right, ToIntFunction<String> width) {
        List<String> lines = new ArrayList<>();
        if (this.problem == null) {
            return lines;
        }
        int room = right - PAD;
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

    /** The number this button belongs to, or null. */
    UiDial dialWith(Button button) {
        return Stream.concat(this.rows.stream(), this.tabs.stream().flatMap(tab -> tab.rows().stream()))
            .filter(row -> row.dial() != null && row.buttons().stream().anyMatch(each -> each == button)).map(Row::dial).findFirst().orElse(null);
    }

    /** The left end of a button that is there now. */
    int leftOf(Button button) {
        return this.placed(font()::width).stream().filter(placed -> placed.button() == button).mapToInt(placed -> placed.box().x()).findFirst().orElse(0);
    }

    private static int rowTop(int row) {
        return PAD + row * (BUTTON_HEIGHT + GAP);
    }

    // =====================================================================
    // Drawing
    // =====================================================================

    /** While the player gave it no size it is drawn as large as a title bar, so its buttons can be hit at every interface scale. */
    UiFit fit(UiSize room, Float chosen) {
        ToIntFunction<String> width = font()::width;
        float wanted = chosen != null ? chosen : WindowFrame.scaleFor((int) Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
        // Before anything is measured: a row too long for the screen at this size goes on in the next line, so that only a
        // single button, a number or the tabs can still make the letters smaller.
        this.roomAcross((int) (room.width() / wanted), width);
        int right = this.right(width);
        int lines = this.linesFor(right, width);
        if (this.tabs.isEmpty()) {
            UiSize size = new UiSize(right + PAD, this.heightWith(null, lines));
            return new UiFit(size, HudSpots.fitSize(wanted, size.width(), size.height(), room.width(), room.height()));
        }
        // Only the width makes it smaller. A tab too high for the screen keeps its letters at a size that can be read and shows
        // as many rows as have room; the others come with the mouse wheel.
        float fits = HudSpots.fitSize(wanted, right + PAD, 0, room.width(), room.height());
        int high = (int) Math.floor(room.height() / fits);
        this.roomForRows(this.rowsIn(HudSpots.scaled(high, fits) > room.height() ? high - 1 : high, lines));
        return new UiFit(new UiSize(right + PAD, this.heightWith(this.open(), lines)), fits);
    }

    Button at(double x, double y) {
        return this.at(x, y, font()::width);
    }

    void draw(GuiGraphics graphics, UiSize size) {
        Font font = font();
        this.drawNames(graphics, font, this.there(this.rows), 0);
        Tab tab = this.open();
        if (tab != null) {
            int bar = there(this.rows).size();
            // The line the tabs stand on.
            graphics.fill(1, rowTop(bar) + BUTTON_HEIGHT - 1, size.width() - 1, rowTop(bar) + BUTTON_HEIGHT, UiTheme.BUTTON_EDGE);
            this.drawNames(graphics, font, this.onScreen(tab), bar + 1);
            this.drawWhereItIs(graphics, tab, size, bar + 1);
        }
        View view = this.view();
        for (Placed placed : this.placed(font::width)) {
            HudBox box = placed.box();
            boolean enabled = placed.button().enabled();
            boolean pointed = placed.button() == this.hovered;
            boolean lit = placed.button().lit().getAsBoolean();
            UiTheme.button(graphics, box.x(), box.y(), box.width(), box.height(), enabled, pointed);
            UiDial dial = this.dialWith(placed.button());
            if (dial != null) {
                dial.drawOn(graphics, placed.button(), box, pointed);
                if (placed.button() == dial.more) {
                    dial.drawNumber(graphics, font, box.x() + box.width() + GAP, box.y() + (BUTTON_HEIGHT - 8) / 2 + 1);
                }
                continue;
            }
            Shows shows = placed.button().shows(view);
            if (shows == Shows.SIGN) {
                drawSign(graphics, placed.button().sign(), box, enabled, pointed, lit);
                continue;
            }
            if (lit) {
                graphics.fill(box.x() + 1, box.y() + 1, box.x() + box.width() - 1, box.y() + box.height() - 1, UiTheme.BUTTON_LIT);
            }
            int words = box.x() + WORD_PAD;
            if (shows == Shows.SIGN_AND_WORDS) {
                if (lit) {
                    // The sign keeps a dark ground, as it has alone: a violet one would drown in a lit button.
                    graphics.fill(box.x() + 1, box.y() + 1, box.x() + 1 + UiIcon.SIZE, box.y() + box.height() - 1, UiTheme.BUTTON);
                }
                placed.button().sign().draw(graphics, box.x() + 1, box.y() + 1);
                if (!lit) {
                    // Off, the sign sinks into the button as it does alone; the words say the rest.
                    int ground = (!enabled ? UiTheme.BUTTON_OFF : pointed ? UiTheme.BUTTON_HOVER : UiTheme.BUTTON) & 0xFFFFFF;
                    graphics.fill(box.x() + 1, box.y() + 1, box.x() + 1 + UiIcon.SIZE, box.y() + box.height() - 1, (enabled ? VEIL : VEIL_OFF) | ground);
                }
                words = box.x() + SIGN_WIDTH + SIGN_GAP;
            }
            graphics.drawString(font, placed.button().words(), words, box.y() + (BUTTON_HEIGHT - 8) / 2 + 1,
                UiTheme.onButton(enabled, pointed || lit), false);
        }
        List<String> problemLines = this.problemLines(font::width);
        for (int i = 0; i < problemLines.size(); i++) {
            graphics.drawString(font, problemLines.get(i), PAD, rowTop(this.height(tab)) + PAD + i * LINE, UiTheme.RED, false);
        }
    }

    /** A thin bar at the right edge of a tab that has more rows than room: how much of it is in the window, and which part. */
    private void drawWhereItIs(GuiGraphics graphics, Tab tab, UiSize size, int first) {
        int all = this.there(tab.rows()).size();
        int shown = this.onScreen(tab).size();
        if (shown >= all) {
            return;
        }
        int top = rowTop(first);
        int high = rowTop(first + shown) - GAP - top;
        int from = top + high * this.firstOf(tab, all) / all;
        int to = top + high * (this.firstOf(tab, all) + shown) / all;
        graphics.fill(size.width() - SCROLL_BAR - 1, top, size.width() - 1, top + high, UiTheme.BUTTON_EDGE);
        graphics.fill(size.width() - SCROLL_BAR - 1, from, size.width() - 1, to, UiTheme.TEXT_DIM);
    }

    private void drawNames(GuiGraphics graphics, Font font, List<Row> shown, int first) {
        for (int i = 0; i < shown.size(); i++) {
            Row row = shown.get(i);
            if (row.sign() != null) {
                row.sign().draw(graphics, PAD, rowTop(first + i) + (BUTTON_HEIGHT - UiIcon.SIZE) / 2, UiTheme.TEXT_DIM);
            } else {
                graphics.drawString(font, row.name(), PAD, rowTop(first + i) + (BUTTON_HEIGHT - 8) / 2 + 1, UiTheme.TEXT_DIM, false);
            }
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
