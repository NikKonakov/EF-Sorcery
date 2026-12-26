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
        assertEquals("Does Todo", button.explanation());
        this.problem = "Needs a world with cheats on";
        button.press();
        assertEquals(this.problem, button.explanation());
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
        assertEquals("Endless health\nOnly for a Sorcerer", grid.placed(WIDTH).getFirst().button().explanation());
        assertEquals("Only for a Sorcerer", grid.placed(WIDTH).getLast().button().explanation());
    }
}
