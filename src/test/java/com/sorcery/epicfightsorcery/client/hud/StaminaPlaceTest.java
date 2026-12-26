package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import org.junit.jupiter.api.Test;

/** The right corner of the screen: hotbar, empty slot, stamina, dodges and the special's icon do not lie on each other. */
class StaminaPlaceTest {

    /** Epic Fight's own places, counted from the right lower corner, 4 lower in battle mode. */
    private static final int BAR_X = 120;
    private static final int BAR_Y = 10 - 4;
    private static final int HEIGHT = 270;
    /** The plate of the Brawler, who has the most marks. */
    private static final int PLATE = 33;

    private static int hotbarEnds(int width, boolean emptySlot) {
        return width / 2 + CeHudLayout.HOTBAR_HALF_WIDTH + (emptySlot ? EmptySlotPlace.GAP + EmptySlotPlace.WIDTH : 0);
    }

    /** The window of the special, and over it the small ones: 44 wide, 24 more above. */
    private static HudBox special(int width) {
        return new HudBox(width - 48, HEIGHT - 50 - 24, 44, 44 + 24);
    }

    private static StaminaPlace place(int width, boolean emptySlot) {
        return StaminaPlace.on(new UiSize(width, HEIGHT), width - BAR_X, HEIGHT - BAR_Y, hotbarEnds(width, emptySlot), PLATE, special(width));
    }

    @Test
    void onAWideScreenItStandsWhereEpicFightPutsIt() {
        StaminaPlace place = place(640, true);
        assertEquals(640 - BAR_X, place.left());
        assertEquals(StaminaBar.WIDTH, place.width());
        assertTrue(place.isPlateOnFrame());
    }

    @Test
    void nothingLiesOnAnythingElse() {
        for (int width = 370; width <= 1000; width++) {
            for (boolean slot : new boolean[] {false, true}) {
                StaminaPlace place = place(width, slot);
                assertTrue(place.box(HEIGHT - BAR_Y).x() >= hotbarEnds(width, slot), "beside the hotbar at " + width);
                assertEquals(width - 2, place.left() + place.width(), "its right end stays");
                HudBox plate = new HudBox(place.left() + place.plateLeft(), HEIGHT - BAR_Y + place.plateTop(), PLATE, StaminaPlace.PLATE_HEIGHT);
                assertFalse(plate.overlaps(special(width)), "clear of the special at " + width);
                assertTrue(plate.y() >= 0 && plate.x() >= 0 && plate.x() + PLATE <= width);
            }
        }
    }

    @Test
    void theUsualWindowsKeepThePlateOnTheFrame() {
        for (int width : new int[] {427, 480, 640}) {
            assertTrue(place(width, true).isPlateOnFrame(), "at " + width);
        }
    }

    @Test
    void atTheTopOfTheScreenThePlateHangsUnderTheBar() {
        for (int top = 0; top < 40; top++) {
            StaminaPlace place = StaminaPlace.on(new UiSize(480, HEIGHT), 20, top, hotbarEnds(480, true), PLATE, special(480));
            assertTrue(top + place.plateTop() >= StaminaPlace.ORNAMENTS, "at " + top);
            assertTrue(place.plateTop() < -StaminaPlace.PLATE_HEIGHT || place.plateTop() >= StaminaBar.HEIGHT + StaminaPlace.FRAME_BELOW);
        }
    }

    @Test
    void aBarThePlayerMovedKeepsItsLength() {
        assertEquals(new StaminaPlace(180, StaminaBar.WIDTH, 0, 0), StaminaPlace.barOn(new UiSize(480, HEIGHT), 180, 100, hotbarEnds(480, true)));
        // Left of the hotbar's end by his own wish.
        assertEquals(10, StaminaPlace.barOn(new UiSize(480, HEIGHT), 10, HEIGHT - 6, hotbarEnds(480, true)).left());
    }

    @Test
    void thePlateIsAsWideAsItsMarks() {
        DodgeMarks brawler = new DodgeMarks(2, 2, 1.0F, false, 0.0F, 1.0F, 0.0F, true, UiAccent.STRIKE, new DodgeMarks.Motion.Now(0, 0.0F, 0.0F));
        assertEquals(PLATE, StaminaFrame.plateWidth(brawler));
        for (int step = 0; step < Growth.STEPS; step++) {
            PixelGrid grid = new PixelGrid(PLATE + 2, StaminaPlace.PLATE_HEIGHT + 1);
            StaminaFrame.plate((x0, y0, x1, y1, color) -> {
                assertTrue(x0 >= 0 && y0 >= 0 && x1 <= grid.width() && y1 <= grid.height());
                grid.fill(x0, y0, x1, y1, color);
            }, 1, 1, PLATE, Growth.Rung.settled(step), false);
            assertEquals(GateArt.IRON_DARK, grid.at(1 + PLATE / 2, 1 + StaminaPlace.PLATE_HEIGHT / 2), "a dark field for the strokes");
        }
    }
}
