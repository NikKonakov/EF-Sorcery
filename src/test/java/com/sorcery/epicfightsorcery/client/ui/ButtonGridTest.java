package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;

/** Where the buttons of a {@link ButtonGrid} stand, and what a press does. */
class ButtonGridTest {

    /** Every letter is 6 pixels wide, as most of Minecraft's are. */
    private static final ToIntFunction<String> WIDTH = text -> 6 * text.length();

    private final List<String> pressed = new ArrayList<>();
    private String problem;

    private ButtonGrid.Button button(String words) {
        return new ButtonGrid.Button(words, "Does " + words, () -> this.problem, () -> false, () -> this.pressed.add(words));
    }

    @Test
    void theButtonsOfEveryRowStartAtTheSamePlaceAndNoneLiesOnAnother() {
        ButtonGrid grid = new ButtonGrid()
            .row("Path", List.of(button("Human"), button("Sorcerer")))
            .row("Switches", List.of(button("All goals"), button("Voices"), button("Charged")));
        List<ButtonGrid.Placed> placed = grid.placed(WIDTH);
        assertEquals(placed.get(0).box().x(), placed.get(2).box().x());
        UiSize size = grid.size(WIDTH);
        for (ButtonGrid.Placed one : placed) {
            HudBox box = one.box();
            assertEquals(box, box.around(new HudBox(box.x(), box.y(), 1, 1)));
            assertFalse(box.x() + box.width() > size.width() || box.y() + box.height() > size.height(), one + " sticks out of the window");
            for (ButtonGrid.Placed other : placed) {
                assertFalse(one != other && box.overlaps(other.box()), one + " lies on " + other);
            }
        }
    }

    @Test
    void aPointFindsTheButtonUnderIt() {
        ButtonGrid.Button human = button("Human");
        ButtonGrid.Button lag = button("Lag");
        ButtonGrid grid = new ButtonGrid().row("Path", List.of(human)).row("Stage", List.of(lag));
        for (ButtonGrid.Placed one : grid.placed(WIDTH)) {
            assertSame(one.button(), grid.at(one.box().x() + 1, one.box().y() + 1, WIDTH));
        }
        assertNull(grid.at(1, 1, WIDTH), "the name of a row is no button");
    }

    @Test
    void aRowThatIsNotThereTakesNoRoomAndMovesNoButton() {
        boolean[] more = {false};
        ButtonGrid grid = new ButtonGrid()
            .row("Rare", List.of(button("More")))
            .rowWhile(() -> more[0], "A long name", List.of(button("Voices")));
        HudBox closed = grid.placed(WIDTH).getFirst().box();
        UiSize low = grid.size(WIDTH);
        assertEquals(1, grid.placed(WIDTH).size());
        more[0] = true;
        assertEquals(2, grid.placed(WIDTH).size());
        assertEquals(closed, grid.placed(WIDTH).getFirst().box(), "the button that opens the row stays under the mouse");
        assertEquals(low.height() + ButtonGrid.BUTTON_HEIGHT + ButtonGrid.GAP, grid.size(WIDTH).height());
    }

    @Test
    void theProblemStandsUnderTheRowsAndMakesTheWindowNoWider() {
        String[] why = {""};
        ButtonGrid grid = new ButtonGrid().row("Dummy", List.of(button("Stands"), button("Can die"))).problem(() -> why[0]);
        UiSize before = grid.size(WIDTH);
        assertEquals(List.of(), grid.problemLines(WIDTH));
        why[0] = "No dummy here.";
        assertEquals(before, grid.size(WIDTH), "one line has its room from the start, so no button moves when it comes");
        why[0] = "No dummy on Peaceful: Minecraft removes it at once.";
        List<String> lines = grid.problemLines(WIDTH);
        assertEquals(why[0], String.join(" ", lines));
        for (String line : lines) {
            assertFalse(WIDTH.applyAsInt(line) > before.width() - 2 * ButtonGrid.PAD, line + " is too long");
        }
        assertEquals(before.width(), grid.size(WIDTH).width());
        assertFalse(grid.size(WIDTH).height() <= before.height());
    }

    @Test
    void aButtonWithAProblemSaysItAndDoesNothing() {
        ButtonGrid.Button button = button("Todo");
        button.press();
        assertEquals("Does Todo", button.explanation(ButtonGrid.View.WORDS));
        this.problem = "Needs a world with cheats on";
        button.press();
        assertEquals(this.problem, button.explanation(ButtonGrid.View.WORDS));
        assertEquals(List.of("Todo"), this.pressed);
    }

    @Test
    void aSignTakesThePlaceOfTheWordsAndTheHintStillSaysTheName() {
        UiSign sign = (graphics, x, y) -> { };
        ButtonGrid grid = new ButtonGrid().row(UiIcon.ENDLESS, List.of(button("Endless health").showing(sign), button("Food").showing(sign), button("Food")));
        List<HudBox> boxes = grid.placed(WIDTH).stream().map(ButtonGrid.Placed::box).toList();
        assertEquals(boxes.get(0).width(), boxes.get(1).width(), "signs are all of one width, however long the name is");
        assertEquals(ButtonGrid.BUTTON_HEIGHT, boxes.get(0).width(), "a button with a sign is a square");
        assertFalse(boxes.get(0).overlaps(boxes.get(1)) || boxes.get(1).overlaps(boxes.get(2)));
        this.problem = "Only for a Sorcerer";
        assertEquals("Endless health\nOnly for a Sorcerer", grid.placed(WIDTH).getFirst().button().explanation(ButtonGrid.View.WORDS));
        assertEquals("Only for a Sorcerer", grid.placed(WIDTH).getLast().button().explanation(ButtonGrid.View.WORDS));
    }

    @Test
    void aTabShowsItsOwnRowsAndNothingAboveThemMoves() {
        String[] open = {null};
        ButtonGrid.Button mode = button("On");
        ButtonGrid.Button style = button("Base");
        ButtonGrid.Button wide = button("A button wider than all the others");
        ButtonGrid grid = new ButtonGrid().tabs(() -> open[0], id -> open[0] = id)
            .row("Test mode", List.of(mode))
            .tab("set", "Set").row("Style", List.of(style))
            .tab("config", "Config").row("A very long name", List.of(wide)).row("Two", List.of(button("Two")));
        List<ButtonGrid.Placed> first = grid.placed(WIDTH);
        UiSize small = grid.size(WIDTH);
        assertSame(style, first.getLast().button(), "nobody has opened a tab yet, so the first one is");
        ButtonGrid.Placed config = first.stream().filter(one -> one.button().words().equals("Config")).findFirst().orElseThrow();
        config.button().press();
        List<ButtonGrid.Placed> second = grid.placed(WIDTH);
        assertEquals("config", open[0]);
        assertEquals(first.subList(0, 3), second.subList(0, 3), "test mode and the tabs stand where they stood");
        assertFalse(second.stream().anyMatch(one -> one.button() == style));
        assertEquals(small.width(), grid.size(WIDTH).width(), "every tab is as wide as the widest");
        open[0] = "a tab of an older build";
        assertEquals(first, grid.placed(WIDTH));
    }

    @Test
    void measuringTheWindowWritesEachNumberOutAFewTimesNotOnceForEveryOtherRowAndTab() {
        int[] written = {0};
        int numbers = 12;
        ButtonGrid grid = new ButtonGrid().tabs(() -> "numbers", id -> { })
            .tab("first", "First").row("Skills", List.of(button("Thorns")))
            .tab("numbers", "Numbers");
        for (int i = 0; i < numbers; i++) {
            grid.row(new UiDial("Rest " + i, "How long", () -> null, new UiDial.Range(0.0, 2.0, 0.1, 1.0), () -> 1.0, () -> true,
                number -> {
                    written[0]++;
                    return number + " s";
                }, number -> { }, () -> { }));
        }
        grid.tab("last", "Last").row("Skills", List.of(button("Voices"))).problem(() -> "Something is in the way");
        grid.size(WIDTH);
        // The F7 screen asks for the size several times a frame, so the cost of one must not grow with rows times rows.
        assertEquals(4 * numbers, written[0], "the widest of four forms of each number, once");
    }

    @Test
    void aNumberIsPressedAndDraggedInStepsAndIsSetWhenTheMouseLetsGo() {
        List<Double> asked = new ArrayList<>();
        UiDial dial = new UiDial("Rest", "How long", () -> this.problem, new UiDial.Range(0.0, 2.0, 0.1, 1.0), () -> 1.0, () -> true,
            number -> number + " s", asked::add, () -> asked.add(-1.0));
        ButtonGrid grid = new ButtonGrid().row(dial);
        assertEquals(4, grid.placed(WIDTH).size());
        assertSame(dial, grid.dialWith(dial.bar));
        dial.more.press();
        dial.more.press();
        dial.more.press();
        assertEquals(List.of(1.1, 1.2, 1.3), asked, "quick presses add up, also before the server has answered");
        dial.hold(-50.0);
        assertEquals(0.0, dial.shown(), "beside the bar it goes to the end");
        dial.hold(500.0);
        assertEquals(2.0, dial.shown());
        assertEquals(3, asked.size(), "nothing is sent on the way");
        dial.letGo();
        dial.letGo();
        assertEquals(List.of(1.1, 1.2, 1.3, 2.0), asked);
        dial.more.press();
        assertEquals(4, asked.size(), "there is nothing after the end");
        this.problem = "Needs a world with cheats on";
        dial.hold(0.0);
        dial.letGo();
        dial.less.press();
        assertEquals(4, asked.size());
    }

    // =====================================================================
    // The three views
    // =====================================================================

    private static final UiSign SIGN = (graphics, x, y) -> { };

    private static ButtonGrid.Placed where(ButtonGrid grid, ButtonGrid.Button button) {
        return grid.placed(WIDTH).stream().filter(placed -> placed.button() == button).findFirst().orElseThrow();
    }

    @Test
    void aButtonWithASignGrowsByItBesideItsWordsAndIsASquareWithoutThem() {
        ButtonGrid.Button fire = button("Fire").signed(SIGN);
        String[] view = {ButtonGrid.View.WORDS.id()};
        ButtonGrid grid = new ButtonGrid().threeViews().row("Blows", List.of(fire));
        grid.viewIs(() -> view[0]);
        int words = where(grid, fire).box().width();
        assertEquals(6 * 4 + 2 * ButtonGrid.WORD_PAD, words);
        view[0] = ButtonGrid.View.SIGNS_AND_WORDS.id();
        assertEquals(words + ButtonGrid.SIGN_WIDTH + ButtonGrid.SIGN_GAP - ButtonGrid.WORD_PAD, where(grid, fire).box().width());
        view[0] = ButtonGrid.View.SIGNS.id();
        assertEquals(ButtonGrid.SIGN_WIDTH, where(grid, fire).box().width());
    }

    @Test
    void withSignsOnlyAGroupStandsInOneRow() {
        ButtonGrid.Button last = button("Rubble").signed(SIGN);
        String[] view = {ButtonGrid.View.WORDS.id()};
        ButtonGrid grid = new ButtonGrid().threeViews()
            .row("Skills", List.of(button("Outburst").signed(SIGN), button("Thorns").signed(SIGN)))
            .row("", List.of(button("Pierce").signed(SIGN), last))
            .row("Others", List.of(button("Dust").signed(SIGN)));
        grid.viewIs(() -> view[0]);
        int threeRows = grid.size(WIDTH).height();
        int second = where(grid, last).box().y();
        view[0] = ButtonGrid.View.SIGNS.id();
        assertEquals(threeRows - ButtonGrid.BUTTON_HEIGHT - ButtonGrid.GAP, grid.size(WIDTH).height());
        assertEquals(second - ButtonGrid.BUTTON_HEIGHT - ButtonGrid.GAP, where(grid, last).box().y(), "it stands in the row above");
        List<ButtonGrid.Placed> placed = grid.placed(WIDTH);
        for (ButtonGrid.Placed one : placed) {
            for (ButtonGrid.Placed other : placed) {
                assertFalse(one != other && one.box().overlaps(other.box()), one.button().words() + " lies on " + other.button().words());
            }
        }
    }

    @Test
    void theGridGivesAButtonItsSignByItsTabAndItsWords() {
        String[] view = {ButtonGrid.View.SIGNS.id()};
        ButtonGrid.Button onFirst = button("Thorns");
        ButtonGrid grid = new ButtonGrid().threeViews()
            .signs((tab, words) -> tab.equals("second") && words.equals("Thorns") ? SIGN : null)
            .tabs(() -> "second", id -> { })
            .tab("first", "First").row("Skills", List.of(onFirst))
            .tab("second", "Second").row("Skills", List.of(button("Thorns"), button("Voices")));
        grid.viewIs(() -> view[0]);
        List<ButtonGrid.Placed> placed = grid.placed(WIDTH).stream().filter(one -> !one.button().words().equals("First") && !one.button().words().equals("Second")).toList();
        assertEquals(2, placed.size());
        assertEquals(ButtonGrid.SIGN_WIDTH, placed.get(0).box().width(), "the sign alone");
        assertEquals("Thorns\nDoes Thorns", grid.explanation(placed.get(0).button()), "and its name with the hint");
        assertEquals(WIDTH.applyAsInt("Voices") + 2 * ButtonGrid.WORD_PAD, placed.get(1).box().width(), "no sign for these words: they stay");
        // The same words on another tab have no sign there, and the feature's own button is taken as it is.
        assertEquals(null, onFirst.sign());
    }

    private ButtonGrid longTab(String[] view) {
        ButtonGrid grid = new ButtonGrid().threeViews().tabs(() -> "long", id -> { })
            .row("Always", List.of(button("Mode")))
            .tab("long", "Long");
        for (int i = 1; i <= 6; i++) {
            // Every row has a name: with signs alone none of them joins the row above.
            grid.row("Row " + i, List.of(button("One " + i).signed(SIGN), button("Two " + i).signed(SIGN)));
        }
        grid.tab("short", "Short").row("Row", List.of(button("Alone")));
        grid.viewIs(() -> view[0]);
        return grid;
    }

    private static List<String> words(ButtonGrid grid) {
        return grid.placed(WIDTH).stream().map(one -> one.button().words()).toList();
    }

    @Test
    void aTabWithMoreRowsThanRoomShowsAsManyAsFitAndTheWheelBringsTheOthersInEveryView() {
        for (ButtonGrid.View each : ButtonGrid.View.values()) {
            String[] view = {each.id()};
            ButtonGrid grid = longTab(view);
            UiSize whole = grid.size(WIDTH);
            assertFalse(grid.scrolls(), "everything has room until the window says otherwise");
            grid.roomForRows(4);
            assertEquals(true, grid.scrolls());
            UiSize cut = grid.size(WIDTH);
            assertEquals(whole.width(), cut.width(), each + ": the rows out of sight still count for the width");
            assertEquals(whole.height() - 2 * (ButtonGrid.BUTTON_HEIGHT + ButtonGrid.GAP), cut.height(), each + ": four rows of six");
            assertEquals(List.of("Mode", "Long", "Short", "One 1", "Two 1", "One 2", "Two 2", "One 3", "Two 3", "One 4", "Two 4"), words(grid));
            int firstRowTop = where(grid, grid.placed(WIDTH).get(3).button()).box().y();
            grid.scroll(1);
            assertEquals(List.of("Mode", "Long", "Short", "One 2", "Two 2", "One 3", "Two 3", "One 4", "Two 4", "One 5", "Two 5"), words(grid));
            ButtonGrid.Placed second = grid.placed(WIDTH).get(3);
            assertEquals(firstRowTop, second.box().y(), each + ": the second row stands where the first stood");
            assertSame(second.button(), grid.at(second.box().x() + 1, second.box().y() + 1, WIDTH), each + ": and is pressed there");
            // It stops at the last row and at the first.
            grid.scroll(5);
            assertEquals("Two 6", words(grid).getLast());
            assertEquals("One 3", words(grid).get(3));
            grid.scroll(-9);
            assertEquals("One 1", words(grid).get(3));
            assertEquals(cut, grid.size(WIDTH), each + ": the wheel changes no size");
        }
    }

    @Test
    void aRowTooLongForTheScreenGoesOnInTheNextLineAndMakesTheWindowNoWider() {
        List<ButtonGrid.Button> many = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            many.add(button("Button " + i));
        }
        ButtonGrid grid = new ButtonGrid().row("Fight", many).row("Zone", List.of(button("Under")));
        UiSize whole = grid.size(WIDTH);
        int oneRow = where(grid, many.getFirst()).box().y();
        assertEquals(oneRow, where(grid, many.getLast()).box().y(), "nothing is broken until the screen says how wide it is");

        // Each button is 8 letters and two edges wide, 56 pixels, and the buttons begin behind "Fight" at 42: three have room in 220.
        grid.roomAcross(220, WIDTH);
        UiSize broken = grid.size(WIDTH);
        assertEquals(true, broken.width() <= 220, "the window has room on the screen: " + broken.width());
        assertEquals(whole.height() + 2 * (ButtonGrid.BUTTON_HEIGHT + ButtonGrid.GAP), broken.height(), "seven buttons stand in three lines");
        int step = ButtonGrid.BUTTON_HEIGHT + ButtonGrid.GAP;
        for (int i = 0; i < many.size(); i++) {
            HudBox box = where(grid, many.get(i)).box();
            assertEquals(oneRow + i / 3 * step, box.y(), "button " + (i + 1) + " stands in line " + (i / 3 + 1));
            assertEquals(where(grid, many.get(i % 3)).box().x(), box.x(), "a line that goes on begins under the first button, not under the name");
            assertEquals(true, box.x() + box.width() + ButtonGrid.PAD <= 220, "button " + (i + 1) + " ends before the free edge");
            assertSame(many.get(i), grid.at(box.x() + 1, box.y() + 1, WIDTH), "and is pressed where it stands");
        }
        assertEquals(oneRow + 3 * step, where(grid, grid.placed(WIDTH).getLast().button()).box().y(), "the row after it stands under its last line");

        grid.roomAcross(2000, WIDTH);
        assertEquals(whole, grid.size(WIDTH), "on a screen with room it is one row again");
    }

    @Test
    void aButtonWiderThanTheScreenStandsAloneAndARowOfANumberIsNeverBroken() {
        UiDial dial = new UiDial("Rest", "How long", () -> null, new UiDial.Range(0.0, 2.0, 0.1, 1.0), () -> 1.0, () -> true,
            number -> number + " s", number -> { }, () -> { });
        ButtonGrid grid = new ButtonGrid()
            .row("Row", List.of(button("A"), button("A button with a very long name"), button("B")))
            .row(dial);
        int dialTop = where(grid, dial.bar).box().y();
        grid.roomAcross(60, WIDTH);
        List<ButtonGrid.Placed> placed = grid.placed(WIDTH);
        assertEquals(3, placed.stream().limit(3).map(one -> one.box().y()).distinct().count(), "each of the three in a line of its own");
        int step = ButtonGrid.BUTTON_HEIGHT + ButtonGrid.GAP;
        assertEquals(1, dial.buttons().stream().map(each -> where(grid, each).box().y()).distinct().count(), "the number's buttons stay in one row");
        assertEquals(dialTop + 2 * step, where(grid, dial.bar).box().y());
    }

    @Test
    void theWheelMovesTheLinesOfABrokenRowAndSignsAloneNeedFewerLines() {
        String[] view = {ButtonGrid.View.SIGNS_AND_WORDS.id()};
        ButtonGrid grid = new ButtonGrid().threeViews().tabs(() -> "one", id -> { }).tab("one", "One");
        grid.viewIs(() -> view[0]);
        List<ButtonGrid.Button> many = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            many.add(button("Button " + i).signed(SIGN));
        }
        grid.row("Fight", many);
        // With its sign a button is 16 pixels wider than its 8 letters and one edge: 68. Two have room.
        grid.roomAcross(42 + 2 * 70 + ButtonGrid.PAD, WIDTH);
        assertFalse(grid.scrolls());
        grid.roomForRows(3);
        assertEquals(true, grid.scrolls(), "four lines of one row are more than three");
        assertEquals(List.of("One", "Button 1", "Button 2", "Button 3", "Button 4", "Button 5", "Button 6"), words(grid));
        grid.scroll(1);
        assertEquals(List.of("One", "Button 3", "Button 4", "Button 5", "Button 6", "Button 7", "Button 8"), words(grid));

        view[0] = ButtonGrid.View.SIGNS.id();
        assertFalse(grid.scrolls(), "eight squares have room in one line");
        assertEquals(1, many.stream().map(each -> where(grid, each).box().y()).distinct().count());
    }

    @Test
    void aTabThatHasRoomDoesNotMoveAndEachTabKeepsItsOwnPlace() {
        String[] open = {"long"};
        ButtonGrid grid = new ButtonGrid().tabs(() -> open[0], id -> open[0] = id).tab("long", "Long");
        for (int i = 1; i <= 6; i++) {
            grid.row("Row " + i, List.of(button("One " + i)));
        }
        grid.tab("short", "Short").row("Row", List.of(button("Alone")));
        grid.roomForRows(4);
        grid.scroll(2);
        assertEquals("One 3", words(grid).get(2));
        open[0] = "short";
        assertFalse(grid.scrolls());
        grid.scroll(1);
        assertEquals(List.of("Long", "Short", "Alone"), words(grid));
        open[0] = "long";
        assertEquals("One 3", words(grid).get(2), "the long tab is where the wheel left it");
    }

    @Test
    void aButtonWithoutASignKeepsItsWordsAndItsRow() {
        ButtonGrid.Button plain = button("Voices");
        String[] view = {ButtonGrid.View.SIGNS.id()};
        ButtonGrid grid = new ButtonGrid().threeViews()
            .row("Fight", List.of(button("Hits").signed(SIGN)))
            .row("", List.of(plain));
        grid.viewIs(() -> view[0]);
        assertEquals(6 * 6 + 2 * ButtonGrid.WORD_PAD, where(grid, plain).box().width());
        assertEquals(ButtonGrid.BUTTON_HEIGHT + ButtonGrid.GAP, where(grid, plain).box().y() - grid.placed(WIDTH).getFirst().box().y(), "a row of words does not join");
    }

    @Test
    void aSignThatStandsAloneIsNamedWhenTheMouseRestsOnIt() {
        ButtonGrid.Button fire = button("Fire").signed(SIGN);
        String[] view = {ButtonGrid.View.WORDS.id()};
        ButtonGrid grid = new ButtonGrid().threeViews().row("Blows", List.of(fire));
        grid.viewIs(() -> view[0]);
        assertEquals("Does Fire", grid.explanation(fire));
        view[0] = ButtonGrid.View.SIGNS.id();
        assertEquals("Fire\nDoes Fire", grid.explanation(fire));
        this.problem = "Needs a world with cheats on";
        assertEquals("Fire\nNeeds a world with cheats on", grid.explanation(fire));
    }

    @Test
    void aGridShowsSignsBesideTheWordsUntilAViewIsChosenAndAfterAnUnknownOne() {
        String[] view = {"signs"};
        ButtonGrid plain = new ButtonGrid().row("Blows", List.of(button("Fire").signed(SIGN)));
        plain.viewIs(() -> view[0]);
        assertEquals(ButtonGrid.View.WORDS, plain.view(), "a grid without the three views has none");
        ButtonGrid grid = new ButtonGrid().threeViews();
        grid.viewIs(() -> view[0]);
        assertEquals(ButtonGrid.View.SIGNS, grid.view());
        view[0] = "words";
        assertEquals(ButtonGrid.View.WORDS, grid.view());
        view[0] = "pictures";
        assertEquals(ButtonGrid.View.SIGNS_AND_WORDS, grid.view());
        view[0] = null;
        assertEquals(ButtonGrid.View.SIGNS_AND_WORDS, grid.view(), "nobody chose: the signs are there without the arrows");
        assertEquals(ButtonGrid.View.SIGNS_AND_WORDS, ButtonGrid.View.values()[0], "a window keeps its first look as no choice at all");
    }
}
