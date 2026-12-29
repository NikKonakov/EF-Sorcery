package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * What every element of the interface gets from {@link UiBuilder}, without a game window. The
 * places are kept in memory only: these tests never save.
 */
class UiBuilderTest {

    private static final float TINY = 0.0001F;
    private static final UiSize SCREEN = new UiSize(640, 360);
    private static final String ID = "builder_test";

    @AfterEach
    void forget() {
        HudPositions.reset();
    }

    /** An element 100 x 20 in the bottom right corner, 4 from both edges. */
    private static UiBuilder simple() {
        return UiBuilder.element(ID).name("a").size(100, 20).place(UiPlace.bottomRight(4, 4)).draw((graphics, size) -> { });
    }

    @Test
    void anElementStandsAtItsUsualPlaceUntilThePlayerMovesIt() {
        UiElement element = simple().build();
        assertEquals(new HudBox(536, 336, 100, 20), element.box(SCREEN));
        assertFalse(HudPositions.isChanged(ID));

        HudPositions.moveTo(ID, 10, 30, SCREEN.width(), SCREEN.height(), 100, 20);
        assertEquals(new HudBox(10, 30, 100, 20), element.box(SCREEN));
        assertTrue(HudPositions.isChanged(ID));

        HudPositions.reset(ID);
        assertEquals(new HudBox(536, 336, 100, 20), element.box(SCREEN));
        assertFalse(HudPositions.isChanged(ID));
    }

    @Test
    void anElementNeverLiesOnTheBarItKeepsClearOf() {
        HudBox bar = new HudBox(500, 340, 118, 4);
        UiElement element = simple().clearOf(screen -> bar).build();
        assertEquals(new HudBox(536, 319, 100, 20), element.box(SCREEN), "its usual place is on the bar");

        HudPositions.moveTo(ID, 450, 330, SCREEN.width(), SCREEN.height(), 100, 20);
        assertEquals(new HudBox(450, 319, 100, 20), element.box(SCREEN), "the player dropped it there");
        HudPositions.moveTo(ID, 300, 330, SCREEN.width(), SCREEN.height(), 100, 20);
        assertEquals(new HudBox(300, 330, 100, 20), element.box(SCREEN), "beside the bar it stays");
        HudPositions.moveTo(ID, 450, 319, SCREEN.width(), SCREEN.height(), 100, 20);
        assertEquals(new HudBox(450, 319, 100, 20), element.box(SCREEN), "what stands right above it is not moved again");

        HudBox high = new HudBox(0, 5, 118, 4);
        assertEquals(new HudBox(0, 10, 100, 20), new HudBox(0, 0, 100, 20).clearOf(high), "no room above, so below");
    }

    @Test
    void anElementMadeLargerStaysAtItsCornerAndOnTheScreen() {
        UiElement element = simple().build();
        HudPositions.setSize(ID, 1.5F);
        assertEquals(new HudBox(486, 326, 150, 30), element.box(SCREEN));
        // A usual place off the screen is pulled back in.
        UiElement outside = UiBuilder.element(ID).name("a").size(100, 20)
            .place((screen, size) -> new UiPlace.Corner(9000, -50)).draw((graphics, size) -> { }).build();
        assertEquals(new HudBox(490, 0, 150, 30), outside.box(SCREEN));
    }

    @Test
    void anElementInTheMiddleStaysCenteredAtEverySize() {
        UiElement element = UiBuilder.element(ID).name("a").size(100, 20)
            .place(UiPlace.middle(0.25F)).draw((graphics, size) -> { }).build();
        assertEquals(new HudBox(270, 80, 100, 20), element.box(SCREEN));
        HudPositions.setSize(ID, 1.5F);
        assertEquals(new HudBox(245, 75, 150, 30), element.box(SCREEN));
        HudPositions.setSize(ID, 0.5F);
        assertEquals(new HudBox(295, 85, 50, 10), element.box(SCREEN));
    }

    @Test
    void resettingOneElementLeavesTheOthers() {
        HudPositions.setSize(ID, 0.5F);
        HudPositions.setHidden("other", true);
        HudPositions.reset(ID);
        assertFalse(HudPositions.isChanged(ID));
        assertTrue(HudPositions.isHidden("other"));
    }

    @Test
    void theSizeStaysInsideTheElementsOwnLimits() {
        UiElement element = simple().sizeLimits(0.8F, 1.2F).build();
        assertEquals(1.0F, element.size(SCREEN), TINY);
        assertTrue(element.canStep(SCREEN, true));
        HudPositions.setSize(ID, 1.5F);
        assertEquals(1.2F, element.size(SCREEN), TINY);
        assertFalse(element.canStep(SCREEN, true), "the button for larger does nothing at the limit");
        assertTrue(element.canStep(SCREEN, false));
        HudPositions.setSize(ID, 0.3F);
        assertEquals(0.8F, element.size(SCREEN), TINY);
        assertFalse(element.canStep(SCREEN, false));
        assertEquals(0.9F, element.step(0.8F, true), TINY);
    }

    @Test
    void theButtonForLargerIsOffWhenTheScreenHasNoRoom() {
        UiElement element = simple().build();
        // 100 wide on a screen 105 wide: 110% would not fit.
        UiSize narrow = new UiSize(105, 360);
        assertFalse(element.canStep(narrow, true));
        assertTrue(element.canStep(narrow, false));
    }

    @Test
    void anElementWithNoRoomHasNoBox() {
        UiElement element = UiBuilder.element(ID).name("a").size(screen -> new UiSize(0, 20))
            .place(UiPlace.topLeft(0, 0)).draw((graphics, size) -> { }).build();
        assertNull(element.box(SCREEN));
    }

    @Test
    void anElementWithARuleForItsSizeIsDrawnAsTheRuleSays() {
        // The rule starts at half size and has nothing to draw on a narrow screen.
        UiElement element = UiBuilder.element(ID).name("a").place(UiPlace.topRight(4, 4))
            .fit((room, chosen) -> room.width() < 200 ? null : new UiFit(new UiSize(101, 20), chosen == null ? 0.5F : chosen))
            .draw((graphics, size) -> { }).build();
        assertEquals(new HudBox(585, 4, 51, 10), element.box(SCREEN));
        assertEquals(0.5F, element.size(SCREEN), TINY);
        HudPositions.setSize(ID, 1.0F);
        assertEquals(new HudBox(535, 4, 101, 20), element.box(SCREEN));
        assertNull(element.box(new UiSize(100, 100)));
        assertEquals(1.0F, element.size(new UiSize(100, 100)), TINY);
    }

    /** Two looks in the bottom right corner: "wide", 100 x 20, and "low", 60 x 30. */
    private static UiBuilder withLooks() {
        return UiBuilder.element(ID).name("a").place(UiPlace.bottomRight(4, 4))
            .look("wide", "c", 100, 20, (graphics, size) -> { })
            .look("low", "d", 60, 30, (graphics, size) -> { });
    }

    @Test
    void anElementWithLooksStartsWithTheFirstAndTakesTheChosenOnesSize() {
        UiElement element = withLooks().build();
        assertTrue(element.hasLooks());
        assertEquals(0, element.lookIndex());
        assertEquals(new HudBox(536, 336, 100, 20), element.box(SCREEN));

        HudPositions.setLook(ID, "low");
        assertEquals(1, element.lookIndex());
        assertEquals(new HudBox(576, 326, 60, 30), element.box(SCREEN));
        assertTrue(HudPositions.isChanged(ID));

        // The size belongs to the element, not to the look.
        HudPositions.setSize(ID, 1.5F);
        assertEquals(new HudBox(546, 311, 90, 45), element.box(SCREEN));
        HudPositions.setLook(ID, null);
        assertEquals(new HudBox(486, 326, 150, 30), element.box(SCREEN));

        HudPositions.setLook(ID, "low");
        HudPositions.reset(ID);
        assertEquals(0, element.lookIndex());
        assertFalse(HudPositions.isChanged(ID));
    }

    @Test
    void eachLookHasAPlaceOfItsOwn() {
        UiElement element = withLooks()
            .look("ring", "e", screen -> new UiSize(80, 80), UiPlace.middle(0.5F), (graphics, size) -> { }).build();
        // Dragged in one look, the others stay.
        element.moveTo(10, 20, SCREEN);
        assertEquals(new HudBox(10, 20, 100, 20), element.box(SCREEN));
        assertTrue(element.isMoved());
        HudPositions.setLook(ID, "low");
        assertEquals(new HudBox(576, 326, 60, 30), element.box(SCREEN));
        assertFalse(element.isMoved());
        // A look can belong somewhere else.
        HudPositions.setLook(ID, "ring");
        assertEquals(new HudBox(280, 140, 80, 80), element.box(SCREEN));

        // The button puts the whole element back, not only the look it has now.
        element.moveTo(0, 0, SCREEN);
        HudPositions.reset(ID);
        assertFalse(HudPositions.isChanged(ID));
        assertEquals(new HudBox(536, 336, 100, 20), element.box(SCREEN));
    }

    @Test
    void theArrowsStandAboveTheHighestLookOfTheSameCorner() {
        UiElement element = withLooks()
            .look("ring", "e", screen -> new UiSize(80, 80), UiPlace.middle(0.5F), (graphics, size) -> { }).build();
        // "wide" begins at 336, "low" in the same corner at 326; the ring stands somewhere else.
        assertEquals(326, element.topOfLooks(SCREEN, element.box(SCREEN)));
        HudPositions.setLook(ID, "low");
        assertEquals(326, element.topOfLooks(SCREEN, element.box(SCREEN)));
        HudPositions.setLook(ID, "ring");
        assertEquals(140, element.topOfLooks(SCREEN, element.box(SCREEN)));
    }

    @Test
    void aPlaceFromBeforeLooksExistedStillCounts() {
        UiElement element = withLooks()
            .look("ring", "e", screen -> new UiSize(80, 80), UiPlace.middle(0.5F), (graphics, size) -> { }).build();
        HudPositions.moveTo(ID, 0, 100, 640, 360, 100, 20);
        assertEquals(new HudBox(0, 100, 100, 20), element.box(SCREEN));
        assertTrue(element.isMoved());
        HudPositions.setLook(ID, "low");
        assertEquals(0, element.box(SCREEN).x());
        // The place of the bars says nothing about a ring round the crosshair.
        HudPositions.setLook(ID, "ring");
        assertEquals(new HudBox(280, 140, 80, 80), element.box(SCREEN));

        // Moving one look leaves the old place to the others.
        HudPositions.setLook(ID, "low");
        element.moveTo(300, 200, SCREEN);
        HudPositions.setLook(ID, null);
        assertEquals(new HudBox(0, 100, 100, 20), element.box(SCREEN));
        HudPositions.reset(ID);
        assertFalse(element.isMoved());
    }

    @Test
    void aLookTheModNoLongerHasFallsBackToTheFirst() {
        UiElement element = withLooks().build();
        HudPositions.setLook(ID, "taken_out");
        assertEquals(0, element.lookIndex());
        assertEquals(new HudBox(536, 336, 100, 20), element.box(SCREEN));
    }

    @Test
    void aFormerLookLeadsToTheOneThatTookItsPlace() {
        UiElement element = withLooks().formerLook("taken_out", "low").build();
        HudPositions.setLook(ID, "taken_out");
        assertEquals(1, element.lookIndex());
        // The next press of an arrow goes on from there and saves a look that exists.
        element.changeLook(false);
        assertEquals(0, element.lookIndex());
        assertThrows(IllegalStateException.class, () -> withLooks().formerLook("taken_out", "nowhere").build());
        assertThrows(IllegalStateException.class, () -> withLooks().formerLook("low", "wide").build());
    }

    @Test
    void theArrowsGoThroughTheLooksInACircle() {
        // With two looks both arrows would lead to the same one.
        UiElement element = withLooks().look("round", "e", 40, 40, (graphics, size) -> { }).build();
        int looks = element.lookCount();
        assertEquals(3, looks);
        for (int press = 1; press <= looks; press++) {
            element.changeLook(true);
            assertEquals(press % looks, element.lookIndex(), "to the right, press " + press);
        }
        element.changeLook(false);
        assertEquals(looks - 1, element.lookIndex(), "from the first to the left comes the last");
        assertTrue(HudPositions.isChanged(ID));
        element.changeLook(true);
        assertFalse(HudPositions.isChanged(ID), "the first look is the usual one, so nothing is kept for it");
    }

    @Test
    void anElementWithOneDrawingHasNoLooksToChoose() {
        assertFalse(simple().build().hasLooks());
        assertFalse(UiBuilder.element(ID).name("a").place(UiPlace.topLeft(0, 0))
            .look("only", "c", 10, 10, (graphics, size) -> { }).build().hasLooks());
    }

    @Test
    void aMistakeInALookIsNamed() {
        assertThrows(IllegalArgumentException.class, () -> withLooks().look("Two words", "e", 1, 1, (graphics, size) -> { }));
        assertThrows(IllegalStateException.class, () -> withLooks().look("low", "e", 1, 1, (graphics, size) -> { }).build(), "the same id twice");
        assertThrows(IllegalStateException.class, () -> withLooks().size(1, 1).build(), "looks and a size");
        assertThrows(IllegalStateException.class, () -> withLooks().draw((graphics, size) -> { }).build(), "looks and a drawing");
        assertThrows(IllegalStateException.class, () -> withLooks().wholeScreen("another_part").build());
        String message = assertThrows(IllegalStateException.class, () -> withLooks().look("bare", null, 1, 1, null).build()).getMessage();
        assertTrue(message.contains("bare"), message);
    }

    @Test
    void aWholeScreenElementHasNoPlaceAndNoSizeToChange() {
        UiElement frame = UiBuilder.element(ID).name("a").wholeScreen("another_part").draw((graphics, size) -> { }).build();
        assertFalse(frame.hasPlace());
        assertFalse(frame.canStep(SCREEN, true));
        assertEquals(new HudBox(0, 0, 640, 360), frame.box(SCREEN));
    }

    @Test
    void theUsualPlacesAreTheFourCorners() {
        UiSize size = new UiSize(100, 20);
        assertEquals(new UiPlace.Corner(3, 5), UiPlace.topLeft(3, 5).on(SCREEN, size));
        assertEquals(new UiPlace.Corner(537, 5), UiPlace.topRight(3, 5).on(SCREEN, size));
        assertEquals(new UiPlace.Corner(3, 335), UiPlace.bottomLeft(3, 5).on(SCREEN, size));
        assertEquals(new UiPlace.Corner(537, 335), UiPlace.bottomRight(3, 5).on(SCREEN, size));
    }

    @Test
    void aMistakeInADeclarationIsNamed() {
        // A dot or a space would break the line of the places file.
        assertThrows(IllegalArgumentException.class, () -> UiBuilder.element("my.timer"));
        assertThrows(IllegalArgumentException.class, () -> UiBuilder.element("My timer"));
        assertThrows(IllegalArgumentException.class, () -> UiBuilder.element(null));
        String message = assertThrows(IllegalStateException.class,
            () -> UiBuilder.element(ID).name("a").size(1, 1).draw((graphics, size) -> { }).build()).getMessage();
        assertTrue(message.contains(ID) && message.contains("place"), message);
        assertThrows(IllegalStateException.class, () -> UiBuilder.element(ID).build());
        assertThrows(IllegalStateException.class, () -> UiBuilder.element(ID).name("a").place(UiPlace.topLeft(0, 0)).size(1, 1).build());
        assertThrows(IllegalStateException.class, () -> simple().fit((room, chosen) -> null).build(), "a size and a rule for it");
        assertThrows(IllegalStateException.class,
            () -> UiBuilder.element(ID).name("a").wholeScreen("another_part").window().draw((graphics, size) -> { }).build());
    }

    @Test
    void theRegisterRefusesASecondElementWithTheSameIdAndKeepsTestPartsLast() {
        boolean[] debugMode = {false};
        UiElement test = UiBuilder.element("a_test_part").name("a").testPart(() -> debugMode[0]).wholeScreen("another_part").draw((graphics, size) -> { }).register();
        UiElement player = UiBuilder.element("z_player_part").name("a").wholeScreen("another_part").draw((graphics, size) -> { }).register();
        assertThrows(IllegalStateException.class, () -> UiBuilder.element("z_player_part").name("a").wholeScreen("another_part").draw((graphics, size) -> { }).register());

        assertTrue(UiElements.all().indexOf(player) < UiElements.all().indexOf(test));
        assertFalse(UiElements.listed().contains(test), "a test part is not listed while debug mode is off");
        debugMode[0] = true;
        assertTrue(UiElements.listed().contains(test));
    }

    @Test
    void everySignIsASquareOfItsSize() {
        for (UiIcon icon : UiIcon.values()) {
            assertEquals(UiIcon.SIZE, icon.rows().length, icon.name());
            for (String row : icon.rows()) {
                assertEquals(UiIcon.SIZE, row.length(), icon.name());
                assertTrue(row.matches("[.#]+"), icon.name());
            }
        }
    }
}
