package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** The strokes on the stamina's frame: how many dodges are left, and how soon the next one is back. */
class DodgeMarksTest {

    private static final DodgeMarks.Motion.Now STILL = new DodgeMarks.Motion.Now(0, 0.0F, 0.0F);

    private static DodgeMarks marks(int left, int most, float next, boolean together, boolean enough) {
        return new DodgeMarks(left, most, next, together, 0.0F, DodgeMarks.NO_DASH, 0.0F, enough, UiAccent.STRIKE, STILL);
    }

    private static PixelGrid drawn(DodgeMarks marks) {
        PixelGrid grid = new PixelGrid(marks.width(), DodgeMarks.BOX_HEIGHT);
        marks.draw((x0, y0, x1, y1, color) -> {
            assertTrue(x0 >= 0 && y0 >= 0 && x1 <= marks.width() && y1 <= DodgeMarks.BOX_HEIGHT);
            grid.fill(x0, y0, x1, y1, color);
        }, 0, 0);
        return grid;
    }

    /** How many pixels of the picture have the light color of the style, which only a dodge that is there has. */
    private static int light(DodgeMarks marks) {
        return count(marks, 0xFF000000 | UiAccent.STRIKE.light());
    }

    private static int count(DodgeMarks marks, int color) {
        PixelGrid grid = drawn(marks);
        int count = 0;
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                count += grid.at(x, y) == color ? 1 : 0;
            }
        }
        return count;
    }

    @Test
    void oneStrokeIsLitForEachDodgeThatIsLeft() {
        int one = light(marks(1, 1, 0.0F, false, true));
        assertTrue(one > 0);
        assertEquals(2 * one, light(marks(2, 2, 0.0F, false, true)));
        assertEquals(one, light(marks(1, 2, 0.99F, false, true)), "almost back is not back");
        assertEquals(0, light(marks(0, 2, 0.99F, false, true)));
    }

    @Test
    void theyComeBackOneAfterTheOtherOrTogether() {
        DodgeMarks brawler = marks(0, 2, 0.4F, false, true);
        assertEquals(0.4F, brawler.filled(0));
        assertEquals(0.0F, brawler.filled(1));
        DodgeMarks trickster = marks(0, 2, 0.4F, true, true);
        assertEquals(0.4F, trickster.filled(0));
        assertEquals(0.4F, trickster.filled(1));
    }

    @Test
    void aSpentOneFillsFromBelow() {
        int[] empty = stroke(0.0F);
        int before = 0;
        for (float next : new float[] {0.3F, 0.6F, 0.9F}) {
            int[] now = stroke(next);
            int filled = 0;
            while (filled < now.length && now[now.length - 1 - filled] != empty[now.length - 1 - filled]) {
                filled++;
            }
            assertTrue(filled > before, "at " + next + " " + filled + " rows are filled");
            assertTrue(filled < now.length, "at " + next + " it looks full already");
            int above = now.length - filled;
            assertArrayEquals(Arrays.copyOf(empty, above), Arrays.copyOf(now, above), "above the filled part at " + next);
            before = filled;
        }
    }

    /** The colors of one stroke from its top row to its lowest, while the dodge it stands for comes back. */
    private static int[] stroke(float next) {
        PixelGrid grid = drawn(marks(0, 1, next, false, true));
        int[] column = new int[DodgeMarks.HEIGHT];
        for (int row = 0; row < DodgeMarks.HEIGHT; row++) {
            column[row] = grid.at(2 + (DodgeMarks.HEIGHT - 1) / 2 - row / 2, row + 1);
        }
        return column;
    }

    /** The seconds until the next one: with a rest of 4 to 5 seconds the filling alone says too little. */
    @Test
    void theSecondsStandInPlaceOfTheOneThatComesNext() {
        DodgeMarks waits = new DodgeMarks(1, 2, 0.4F, false, 2.4F, 0.4F, 2.4F, true, UiAccent.STRIKE, STILL);
        int filled = white(new DodgeMarks(1, 2, 0.4F, false, 0.0F, 0.4F, 0.0F, true, UiAccent.STRIKE, STILL));
        assertEquals(0, filled);
        int one = white(new DodgeMarks(1, 2, 0.4F, false, 2.4F, 1.0F, 0.0F, true, UiAccent.STRIKE, STILL));
        assertTrue(one > 0);
        assertEquals(2 * one, white(waits), "the dash has its own");
        assertEquals(one, white(new DodgeMarks(0, 2, 0.4F, true, 2.4F, DodgeMarks.NO_DASH, 0.0F, true, UiAccent.STRIKE, STILL)), "one for a pair that comes back together");
        assertEquals(one, white(new DodgeMarks(1, 2, 0.4F, false, 2.6F, 1.0F, 0.0F, true, UiAccent.STRIKE, STILL)), "the same second");
        assertEquals(0, white(new DodgeMarks(1, 2, 0.1F, false, 9.5F, 1.0F, 0.0F, true, UiAccent.STRIKE, STILL)), "two digits have no room");
        assertEquals(light(marks(1, 2, 0.4F, false, true)), light(new DodgeMarks(1, 2, 0.4F, false, 2.4F, DodgeMarks.NO_DASH, 0.0F, true, UiAccent.STRIKE, STILL)),
            "the one that is there looks as always");
    }

    /** How many pixels the numbers have. */
    private static int white(DodgeMarks marks) {
        return count(marks, 0xFFFFF6E0);
    }

    @Test
    void withTooLittleStaminaNoneLooksReady() {
        assertEquals(0, light(marks(2, 2, 0.0F, false, false)));
    }

    @Test
    void oneThatCameBackShinesForAMoment() {
        DodgeMarks.Motion motion = new DodgeMarks.Motion();
        assertEquals(0.0F, motion.update(2, DodgeMarks.NO_DASH, false, 1000L).shine(), "nothing was spent");
        assertEquals(0.0F, motion.update(1, DodgeMarks.NO_DASH, false, 1016L).shine());
        assertEquals(new DodgeMarks.Motion.Now(1, 1.0F, 0.0F), motion.update(2, DodgeMarks.NO_DASH, false, 9016L));
        assertEquals(0.0F, motion.update(2, DodgeMarks.NO_DASH, false, 9016L + DodgeMarks.Motion.SHINE_MILLIS).shine());
    }

    @Test
    void aPlayerWhoWantsNoFlashesSeesNoShine() {
        DodgeMarks.Motion motion = new DodgeMarks.Motion();
        motion.update(0, DodgeMarks.NO_DASH, true, 1000L);
        assertEquals(0.0F, motion.update(1, DodgeMarks.NO_DASH, true, 1016L).shine());
    }

    @Test
    void anotherStyleBringsNoOldNews() {
        DodgeMarks.Motion motion = new DodgeMarks.Motion();
        motion.update(0, DodgeMarks.NO_DASH, false, 1000L);
        motion.forget();
        assertEquals(0.0F, motion.update(2, DodgeMarks.NO_DASH, false, 1016L).shine());
    }

    @Test
    void theDashHasAMarkOfItsOwnBesideTheStrokes() {
        DodgeMarks without = marks(2, 2, 0.0F, false, true);
        DodgeMarks there = new DodgeMarks(2, 2, 0.0F, false, 0.0F, 1.0F, 0.0F, true, UiAccent.STRIKE, STILL);
        DodgeMarks spent = new DodgeMarks(2, 2, 0.0F, false, 0.0F, 0.5F, 0.0F, true, UiAccent.STRIKE, STILL);
        assertTrue(there.width() > without.width());
        assertTrue(light(there) > light(without));
        assertEquals(light(without), light(spent), "the strokes stay lit while the dash is away");
    }

    @Test
    void theDashShinesByItselfAndCountsAsMissing() {
        DodgeMarks.Motion motion = new DodgeMarks.Motion();
        motion.update(2, 1.0F, false, 1000L);
        motion.update(2, 0.1F, false, 1016L);
        DodgeMarks.Motion.Now back = motion.update(2, 1.0F, false, 5016L);
        assertEquals(1.0F, back.dashShine());
        assertEquals(0.0F, back.shine());
        assertTrue(new DodgeMarks(2, 2, 1.0F, false, 0.0F, 1.0F, 0.0F, true, UiAccent.STRIKE, STILL).allBack());
        assertTrue(!new DodgeMarks(2, 2, 1.0F, false, 0.0F, 0.9F, 0.0F, true, UiAccent.STRIKE, STILL).allBack());
        assertTrue(!marks(1, 2, 0.5F, false, true).allBack());
        assertTrue(marks(2, 2, 1.0F, false, true).allBack());
    }

    @Test
    void everyStyleHasItsOwnColor() {
        for (FightingStyle one : FightingStyle.values()) {
            for (FightingStyle other : FightingStyle.values()) {
                if (one != other) {
                    assertNotEquals(UiAccent.of(one), UiAccent.of(other));
                }
            }
        }
    }
}
