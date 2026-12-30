package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.StagePunches;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** The round looks, pixel by pixel: what a player reads from them has to be true. */
class RoundPicturesTest {

    private static final DivergentFistRules.Tuning TUNING = new DivergentFistRules.Tuning(
        BalanceProfile.BALANCED.defaults(), StagePunches.same(3.75F), 1.0F, 0.8F,
        new StyleLadderRules.Tuning(2, 4, 4, 6, 0, 2, 20, 3, 1.5F, 10, 30));
    private static final List<Function<EnergyStatus, PixelGrid>> ALL =
        List.of(RoundPictures::fire, RoundPictures::fist, RoundPictures::arcs);
    /** A weapon takes the whole Focus with any charge: no marks, and "ready" says nothing. */
    private static final FocusBlows WEAPON = new FocusBlows(1, 0.0F, 1, new FocusBlows.Share(0.0F, 0.6F), 4.0F);
    private static final int RED = 0xFFFF0000;

    private static FocusBlows fists(StyleStep step, float focus) {
        return FocusBlows.ofFists(step, focus, 1.0F, FightingStyleRules.Modifiers.PLAIN, TUNING);
    }

    private static EnergyStatus status(float energy, float focus, FocusBlows blows) {
        return new EnergyStatus(energy, 100.0F, 30.0F, focus, blows, new EnergyMotion.Now(false, false, focus, 1.0F),
            FocusPress.Now.NOTHING, 1234L, false, true, Growth.settled(1, 0), EnergyFlow.Now.still(energy / 100.0F), 0.0F);
    }

    private static EnergyStatus armed(float focus, FocusBlows blows) {
        return new EnergyStatus(57.0F, 100.0F, 30.0F, focus, blows, new EnergyMotion.Now(false, false, focus, 1.0F),
            new FocusPress.Now(1.0F, -1.0F, 0.0F), 1234L, false, true, Growth.settled(1, 0), EnergyFlow.Now.still(0.57F), 0.0F);
    }

    private static EnergyStatus moving(float focus, EnergyMotion.Now motion, boolean calm) {
        return new EnergyStatus(57.0F, 100.0F, 30.0F, focus, fists(StyleStep.ECHO, focus), motion, FocusPress.Now.NOTHING, 1234L, calm, true, Growth.settled(1, 0), EnergyFlow.Now.still(0.57F), 0.0F);
    }

    private static int count(PixelGrid grid, int color) {
        int found = 0;
        for (int y = -grid.margin(); y < grid.height() + grid.margin(); y++) {
            for (int x = -grid.margin(); x < grid.width() + grid.margin(); x++) {
                if (grid.at(x, y) == color) {
                    found++;
                }
            }
        }
        return found;
    }

    // ---------------------------------------------------------------
    // The energy
    // ---------------------------------------------------------------

    @Test
    void theFireIsAsHighAsThePoolIsFullAndNeverSinksWhileItGrows() {
        assertEquals(0, RoundPictures.fireTop(0.0F));
        assertEquals(12, RoundPictures.fireTop(0.5F));
        assertEquals(24, RoundPictures.fireTop(1.0F));
        int before = 0;
        for (float energy = 0.5F; energy < 100.0F; energy += 0.5F) {
            int top = RoundPictures.fireTop(energy / 100.0F);
            assertTrue(top >= Math.max(1, before) && top < 24, "a pool that is neither empty nor full looks like neither, at " + energy);
            before = top;
        }
    }

    /** The author: "by the flame one can tell how fast it is spent". */
    @Test
    void theFasterEnergyIsSpentTheMoreBurnsOutsideTheBand() {
        for (Function<EnergyStatus, PixelGrid> look : ALL) {
            PixelGrid rest = look.apply(burning(0.0F, 0L, false));
            int before = 0;
            for (float heat : new float[] {0.3F, 0.6F, 1.0F}) {
                int more = 0;
                for (long millis = 0L; millis < 2000L; millis += 100L) {
                    more += differing(look.apply(burning(heat, millis, false)), look.apply(burning(0.0F, millis, false)));
                }
                assertTrue(more > before, "heat " + heat);
                before = more;
            }
            // Lower and without a flicker for a player who wants no flashes; at the edge of the picture nothing is cut off.
            int calm = drawn(look.apply(burning(1.0F, 500L, true))) - drawn(rest);
            assertTrue(calm >= 0 && calm < drawn(look.apply(burning(1.0F, 500L, false))) - drawn(rest));
        }
    }

    @Test
    void theFireStaysOffTheHeartsAndAwayFromTheEndOfTheBand() {
        for (long millis = 0L; millis < 3000L; millis += 70L) {
            for (Function<EnergyStatus, PixelGrid> look : List.<Function<EnergyStatus, PixelGrid>>of(RoundPictures::fire, RoundPictures::fist)) {
                PixelGrid ring = look.apply(burning(1.0F, millis, false));
                for (int y = -ring.margin(); y < ring.height() + ring.margin(); y++) {
                    for (int x = ring.width() + CeHudLayout.GAP; x < ring.width() + ring.margin(); x++) {
                        assertEquals(0, ring.at(x, y), "on the hearts at " + millis);
                    }
                }
            }
            // The fist's energy is at 57%: nothing burns on the left above that.
            assertEquals(0, ringAt(RoundPictures.fist(burning(1.0F, millis, false)), 0.7F, 21.5F));
        }
    }

    private static EnergyStatus burning(float heat, long millis, boolean calm) {
        return new EnergyStatus(57.0F, 100.0F, 30.0F, 0.4F, FocusBlows.NONE, new EnergyMotion.Now(false, false, 0.4F, 1.0F),
            FocusPress.Now.NOTHING, millis, calm, true, Growth.settled(1, 1), EnergyFlow.Now.still(0.57F), heat);
    }

    private static int drawn(PixelGrid grid) {
        return (grid.width() + 2 * grid.margin()) * (grid.height() + 2 * grid.margin()) - count(grid, 0);
    }

    @Test
    void thePaperStandsAtTheReserveAndIsGoneWithoutOne() {
        for (Function<EnergyStatus, PixelGrid> look : ALL) {
            // The paper has a red sign; at the first step nothing else is red.
            for (float reserve : new float[] {0.0F, 100.0F}) {
                assertEquals(0, count(look.apply(reserve(reserve)), 0xFFD63640), "a reserve of " + reserve);
            }
            for (float reserve = 5.0F; reserve < 100.0F; reserve += 5.0F) {
                assertEquals(1, count(look.apply(reserve(reserve)), 0xFFD63640), "a reserve of " + reserve);
            }
        }
    }

    private static EnergyStatus reserve(float reserve) {
        return new EnergyStatus(57.0F, 100.0F, reserve, 0.0F, FocusBlows.NONE, new EnergyMotion.Now(false, false, 0.0F, 1.0F),
            FocusPress.Now.NOTHING, 1234L, false, true, Growth.settled(0, 0), EnergyFlow.Now.still(0.57F), 0.0F);
    }

    /** The author: "if there is much of it, it gets lighter". A half full pool is not dim, as it was for a while. */
    @Test
    void theMoreEnergyTheLighterItIs() {
        int[] amounts = {10, 50, 90, 100};
        for (Function<EnergyStatus, PixelGrid> look : ALL) {
            PixelGrid empty = look.apply(status(0.0F, 0.0F, FocusBlows.NONE));
            float before = 0.0F;
            for (int amount : amounts) {
                float light = lightOfWhatDiffers(look.apply(status(amount, 0.0F, FocusBlows.NONE)), empty);
                assertTrue(light > before, amount + " is not lighter in look " + ALL.indexOf(look) + ": " + light + " after " + before);
                before = light;
            }
        }
    }

    private static final int END = PixelGrid.mix(GateArt.ENERGY_LIGHT, GateArt.ENERGY_BRIGHT, 0.35F);

    /** The mean brightness of the pixels that are not the same in the two pictures, without the line at the end of the energy: that is as light at every amount. */
    private static float lightOfWhatDiffers(PixelGrid grid, PixelGrid empty) {
        float sum = 0.0F;
        int pixels = 0;
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                int color = grid.at(x, y);
                if (color != empty.at(x, y) && color != END) {
                    sum += (color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF);
                    pixels++;
                }
            }
        }
        return sum / pixels;
    }

    @Test
    void whileAWorldIsJoinedThereIsNoPoolAndNothingBreaks() {
        EnergyStatus joining = new EnergyStatus(57.0F, 0.0F, 0.0F, 0.0F, FocusBlows.NONE,
            new EnergyMotion.Now(false, false, 0.0F, 1.0F), FocusPress.Now.NOTHING, 0L, false, true, Growth.settled(0, 0), EnergyFlow.Now.still(0.0F), 0.0F);
        ALL.forEach(look -> assertEquals(0, count(look.apply(joining), GateArt.ENERGY_BASE)));
    }

    // ---------------------------------------------------------------
    // The steps
    // ---------------------------------------------------------------

    /** The author: "I go to another step and the interface does not change." */
    @Test
    void everyStepOfTheStyleHasItsOwnMetalOnAnEmptyFocus() {
        for (Function<EnergyStatus, PixelGrid> look : ALL) {
            for (int step = 1; step < Growth.STEPS; step++) {
                assertTrue(differing(look.apply(grown(Growth.settled(step, 0))), look.apply(grown(Growth.settled(step - 1, 0)))) >= 4, "step " + step);
            }
        }
        // By the crosshair the left arc is the energy's, so its step shows there.
        for (int step = 1; step < Growth.STEPS; step++) {
            assertTrue(differing(RoundPictures.arcs(grown(Growth.settled(0, step))), RoundPictures.arcs(grown(Growth.settled(0, step - 1)))) >= 4, "step " + step);
        }
    }

    private static EnergyStatus grown(Growth growth) {
        return new EnergyStatus(57.0F, 100.0F, 30.0F, 0.0F, FocusBlows.NONE, new EnergyMotion.Now(false, false, 0.0F, 1.0F),
            FocusPress.Now.NOTHING, 1234L, false, true, growth, EnergyFlow.Now.still(0.57F), 0.0F);
    }

    private static int differing(PixelGrid one, PixelGrid other) {
        int count = 0;
        for (int y = -one.margin(); y < one.height() + one.margin(); y++) {
            for (int x = -one.margin(); x < one.width() + one.margin(); x++) {
                count += one.at(x, y) == other.at(x, y) ? 0 : 1;
            }
        }
        return count;
    }

    // ---------------------------------------------------------------
    // The punches
    // ---------------------------------------------------------------

    /** The Focus of the round looks at one place of its band, by the color it has on the outer third. */
    private static int ringAt(PixelGrid ring, float turn, float distance) {
        int x = (int) Math.floor(RoundPictures.RING_SIZE / 2.0F + Math.sin(turn * 2.0 * Math.PI) * distance);
        int y = (int) Math.floor(RoundPictures.RING_SIZE / 2.0F - Math.cos(turn * 2.0 * Math.PI) * distance);
        return ring.at(x, y);
    }

    @Test
    void readyNextAndNotYetHaveTheirOwnColorsAsOnTheGates() {
        // 85% on Rhythm: two of three are ready, the third is still filling.
        PixelGrid ring = RoundPictures.fire(status(57.0F, 0.85F, fists(StyleStep.RHYTHM, 0.85F)));
        int ready = ringAt(ring, 0.17F, 14.7F);
        int next = ringAt(ring, 0.52F, 14.7F);
        int notYet = ringAt(ring, 0.77F, 14.7F);
        int empty = ringAt(ring, 0.93F, 14.7F);
        assertEquals(GateArt.FOCUS_BLUE, ready);
        assertTrue((next >> 8 & 0xFF) > (ready >> 8 & 0xFF) + 50, "what the next blow takes is the lightest");
        assertTrue((notYet >> 16 & 0xFF) + (notYet >> 8 & 0xFF) + (notYet & 0xFF) < (ready >> 16 & 0xFF) + (ready >> 8 & 0xFF) + (ready & 0xFF));
        assertEquals(GateArt.TRACK, empty);
        // A cord stands where each blow fires.
        for (StyleStep step : new StyleStep[] {StyleStep.ECHO, StyleStep.RHYTHM, StyleStep.MASTERY}) {
            FocusBlows blows = fists(step, 0.0F);
            PixelGrid none = RoundPictures.fire(status(57.0F, 0.0F, blows));
            for (float mark : blows.marks()) {
                assertEquals(GateArt.CORD_LIGHT, ringAt(none, mark, 14.7F), step + " at " + mark);
            }
        }
    }

    @Test
    void theFistLightsUpOnlyWhenAPunchIsReady() {
        int middle = RoundPictures.RING_SIZE / 2;
        int asleep = RoundPictures.fist(status(57.0F, 0.2F, fists(StyleStep.ECHO, 0.2F))).at(middle - 5, middle + 2);
        int ready = RoundPictures.fist(status(57.0F, 0.85F, fists(StyleStep.ECHO, 0.85F))).at(middle - 5, middle + 2);
        int full = RoundPictures.fist(status(57.0F, 1.0F, fists(StyleStep.ECHO, 1.0F))).at(middle - 5, middle + 2);
        assertNotEquals(asleep, ready);
        assertEquals(GateArt.WHITE, full);
        assertNotEquals(ready, full);
    }

    @Test
    void theGoldenLineIsThereWhileTheNextBlowTakesEnergy() {
        for (Function<EnergyStatus, PixelGrid> look : ALL) {
            assertEquals(0, count(look.apply(status(57.0F, 0.85F, fists(StyleStep.ECHO, 0.85F))), GateArt.GOLD));
            int half = count(look.apply(armed(0.85F, fists(StyleStep.ECHO, 0.85F))), GateArt.GOLD);
            int quarter = count(look.apply(armed(1.0F, fists(StyleStep.MASTERY, 1.0F))), GateArt.GOLD);
            assertTrue(quarter > 0 && half > quarter, "a punch of a half is a longer line than one of a quarter");
            assertTrue(count(look.apply(armed(0.6F, WEAPON)), GateArt.GOLD) > half, "a weapon takes everything");
        }
    }

    // ---------------------------------------------------------------
    // What moves
    // ---------------------------------------------------------------

    @Test
    void theSpentPieceIsWhiteOnlyWhereFlashesAreAllowed() {
        EnergyMotion.Now blow = new EnergyMotion.Now(false, true, 0.9F, 0.0F);
        for (Function<EnergyStatus, PixelGrid> look : ALL) {
            assertTrue(count(look.apply(moving(0.4F, blow, false)), GateArt.WHITE) > 10);
            assertEquals(0, count(look.apply(moving(0.4F, blow, true)), GateArt.WHITE));
        }
    }

    @Test
    void theGlowOfAFullFocusGoesOutWithoutFlashes() {
        EnergyMotion.Now still = new EnergyMotion.Now(false, false, 1.0F, 1.0F);
        assertNotEquals(0, RoundPictures.fire(moving(1.0F, still, false)).at(1, RoundPictures.RING_SIZE / 2));
        assertEquals(0, RoundPictures.fire(moving(1.0F, still, true)).at(1, RoundPictures.RING_SIZE / 2));
    }

    /** For a player who turned flashes off, too: then nothing glows, and the shape alone has to say it. */
    @Test
    void anActivatedFocusLooksDifferentFromAReadyAndFromAFullOne() {
        for (Function<EnergyStatus, PixelGrid> look : ALL) {
            for (float focus : new float[] {0.6F, 1.0F}) {
                for (boolean calm : new boolean[] {false, true}) {
                    EnergyMotion.Now still = new EnergyMotion.Now(false, false, focus, 1.0F);
                    PixelGrid ready = look.apply(moving(focus, still, calm));
                    PixelGrid armed = look.apply(new EnergyStatus(57.0F, 100.0F, 30.0F, focus, fists(StyleStep.ECHO, focus), still,
                        new FocusPress.Now(1.0F, -1.0F, 0.0F), 1234L, calm, true, Growth.settled(1, 0), EnergyFlow.Now.still(0.57F), 0.0F));
                    int changed = 0;
                    for (int y = 0; y < ready.height(); y++) {
                        for (int x = 0; x < ready.width(); x++) {
                            changed += ready.at(x, y) != armed.at(x, y) ? 1 : 0;
                        }
                    }
                    assertTrue(changed >= 50, changed + " pixels at " + focus);
                }
            }
        }
    }

    @Test
    void nothingStandsAtTheCrosshair() {
        // Vanilla's crosshair is 15 wide; the bar of the attack strength lies under it.
        EnergyStatus charging = new EnergyStatus(57.0F, 100.0F, 30.0F, 1.0F, fists(StyleStep.ECHO, 1.0F),
            new EnergyMotion.Now(true, false, 1.0F, 1.0F), new FocusPress.Now(1.0F, -1.0F, 0.0F), 1234L, false, true, Growth.settled(1, 0), EnergyFlow.Now.still(0.57F), 0.0F);
        PixelGrid arcs = RoundPictures.arcs(charging);
        for (int y = 0; y < arcs.height(); y++) {
            for (int x = arcs.width() / 2 - 20; x < arcs.width() / 2 + 20; x++) {
                assertEquals(0, arcs.at(x, y));
            }
        }
    }

    // ---------------------------------------------------------------
    // The picture and the canvas
    // ---------------------------------------------------------------

    @Test
    void whatIsPaintedIsThePicture() {
        for (Function<EnergyStatus, PixelGrid> look : ALL) {
            PixelGrid grid = look.apply(moving(1.0F, new EnergyMotion.Now(true, false, 1.0F, 1.0F), false));
            PixelGrid painted = new PixelGrid(grid.width(), grid.height(), grid.margin());
            List<Integer> widths = new ArrayList<>();
            grid.draw((x0, y0, x1, y1, color) -> {
                widths.add(x1 - x0);
                for (int x = x0; x < x1; x++) {
                    assertEquals(0, painted.at(x, y0), "nothing is painted twice");
                }
                painted.fill(x0, y0, x1, y1, color);
            }, 0, 0);
            assertEquals(0, differing(grid, painted));
            assertTrue(widths.size() < 1200, widths.size() + " rectangles for one frame");
        }
    }

    @Test
    void aPictureKeepsWithinItsEdges() {
        PixelGrid grid = new PixelGrid(2, 2);
        grid.set(-1, 0, RED);
        grid.set(2, 1, RED);
        grid.over(0, 5, RED, 1.0F);
        assertEquals(0, count(grid, RED));
        grid.set(1, 1, 0xFF000000);
        grid.over(1, 1, RED, 1.0F);
        assertEquals(RED, grid.at(1, 1));
        grid.over(0, 0, RED, 0.5F);
        assertEquals(0x80FF0000, grid.at(0, 0));
    }
}
