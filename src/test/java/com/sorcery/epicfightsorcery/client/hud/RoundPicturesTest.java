package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.config.BalanceProfile;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** The round looks, pixel by pixel: what a player reads from them has to be true. */
class RoundPicturesTest {

    private static final DivergentFistRules.Tuning TUNING = new DivergentFistRules.Tuning(
        BalanceProfile.BALANCED.defaults(), 1.0F, 0.8F,
        new StyleLadderRules.Tuning(1, 2, 3, 4, 0.9F, 20, 3, 1.5F, 10, 30));
    private static final List<Function<EnergyStatus, PixelGrid>> ALL =
        List.of(RoundPictures::fire, RoundPictures::fist, RoundPictures::arcs);
    /** A weapon takes the whole Focus with any charge: no marks, and "ready" says nothing. */
    private static final FocusBlows WEAPON = new FocusBlows(1, 0.0F, 1, new FocusBlows.Share(0.0F, 0.6F),
        new FocusBlows.Share(0.0F, 0.6F), 4.0F);
    private static final int RED = 0xFFFF0000;

    private static FocusBlows fists(StyleStep step, float focus) {
        return FocusBlows.ofFists(step, focus, 1.0F, FightingStyleRules.Modifiers.PLAIN, false, TUNING);
    }

    private static EnergyStatus status(float energy, float focus, FocusBlows blows) {
        return new EnergyStatus(energy, 100.0F, 30.0F, focus, blows, new EnergyMotion.Now(false, false, focus, 1.0F),
            1234L, false, 20.0F, true, StyleStep.ECHO, 0.0F);
    }

    private static EnergyStatus moving(float focus, EnergyMotion.Now motion, boolean calm) {
        return new EnergyStatus(57.0F, 100.0F, 30.0F, focus, fists(StyleStep.ECHO, focus), motion, 1234L, calm, 20.0F, true, StyleStep.ECHO, 0.0F);
    }

    private static int count(PixelGrid grid, int color) {
        int found = 0;
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                if (grid.at(x, y) == color) {
                    found++;
                }
            }
        }
        return found;
    }

    // ---------------------------------------------------------------
    // The energy in full Focus charges
    // ---------------------------------------------------------------

    @Test
    void energyIsCountedInFullFocusCharges() {
        EnergyParts parts = EnergyParts.of(status(57.0F, 0.0F, FocusBlows.NONE));
        assertEquals(5, parts.count());
        assertEquals(2, parts.whole());
        assertEquals(0.85F, parts.begun(), 0.001F);
        assertEquals(2, EnergyParts.of(status(40.0F, 0.0F, FocusBlows.NONE)).whole());
        assertEquals(0.0F, EnergyParts.of(status(40.0F, 0.0F, FocusBlows.NONE)).begun(), 0.001F);
        assertEquals(5, EnergyParts.of(status(100.0F, 0.0F, FocusBlows.NONE)).whole());
        assertTrue(EnergyParts.of(status(0.0F, 0.0F, FocusBlows.NONE)).isEmpty());
        // More than the pool holds, for example after the config was changed.
        assertTrue(EnergyParts.of(status(140.0F, 0.0F, FocusBlows.NONE)).isFull());
    }

    @Test
    void aPriceThatDoesNotDivideThePoolLeavesASmallerLastPart() {
        EnergyParts parts = new EnergyParts(100.0F / 30.0F, 3.1F);
        assertEquals(4, parts.count());
        assertEquals(3, parts.whole());
        assertEquals(1.0F, parts.line(4), 0.0001F);
        assertEquals(4, new EnergyParts(100.0F / 30.0F, 100.0F / 30.0F).whole());
        // One part only, because a charge costs more than the pool holds: its height is that of the pool.
        assertEquals(12, RoundPictures.fireTop(new EnergyParts(0.625F, 0.3125F), 24 / 0.625F));
    }

    @Test
    void withoutAPriceOrAPoolTheEnergyIsOnePart() {
        EnergyStatus joining = new EnergyStatus(57.0F, 0.0F, 0.0F, 0.0F, FocusBlows.NONE,
            new EnergyMotion.Now(false, false, 0.0F, 1.0F), 0L, false, 0.0F, true, StyleStep.LAG, 0.0F);
        assertTrue(EnergyParts.of(joining).isEmpty());
        assertEquals(1, EnergyParts.of(joining).count());
        ALL.forEach(look -> look.apply(joining));
        assertFalse(new EnergyParts(100.0F, 40.0F).hasLines());
    }

    @Test
    void anUnfinishedPartNeverLooksFinished() {
        for (float energy = 0.5F; energy < 100.0F; energy += 0.5F) {
            EnergyParts parts = EnergyParts.of(status(energy, 0.0F, FocusBlows.NONE));
            float upTo = parts.upTo(100.0F);
            assertTrue(upTo > 0.0F && upTo <= 1.0F, "at " + energy);
            if (parts.begun() > 0.001F) {
                assertTrue(upTo < parts.line(parts.whole() + 1) - 0.02F, "at " + energy);
            }
            int top = RoundPictures.fireTop(parts, 4.8F);
            assertTrue(top >= 1 && top < 24, "at " + energy);
        }
    }

    @Test
    void theFireNeverSinksWhileTheEnergyGrows() {
        int before = 0;
        for (float energy = 0.0F; energy <= 100.0F; energy += 0.25F) {
            int top = RoundPictures.fireTop(EnergyParts.of(status(energy, 0.0F, FocusBlows.NONE)), 4.8F);
            assertTrue(top >= before, "at " + energy);
            before = top;
        }
        assertEquals(24, before);
    }

    // ---------------------------------------------------------------
    // The punches
    // ---------------------------------------------------------------

    @Test
    void thereIsOneDiamondForEachPunchThatIsReady() {
        assertEquals(List.of(), RoundPictures.diamondsAt(fists(StyleStep.LAG, 0.89F)));
        assertEquals(List.of(0.9F), RoundPictures.diamondsAt(fists(StyleStep.LAG, 0.95F)));
        assertEquals(List.of(0.5F), RoundPictures.diamondsAt(fists(StyleStep.ECHO, 0.85F)));
        assertEquals(List.of(0.25F, 0.5F, 0.75F, 1.0F), RoundPictures.diamondsAt(fists(StyleStep.MASTERY, 1.0F)));
        assertEquals(List.of(), RoundPictures.diamondsAt(WEAPON));

        // Every diamond is a cross of five white pixels, in the ring and on the arc.
        for (StyleStep step : StyleStep.values()) {
            for (float focus = 0.05F; focus <= 1.0F; focus += 0.05F) {
                FocusBlows blows = fists(step, focus);
                EnergyStatus status = status(57.0F, focus, blows);
                assertEquals(5 * blows.ready(), count(RoundPictures.fire(status), GateArt.WHITE), step + " at " + focus);
                assertEquals(5 * blows.ready(), count(RoundPictures.arcs(status), GateArt.WHITE), step + " at " + focus);
            }
        }
    }

    @Test
    void theFistLightsUpOnlyWhenAPunchIsReady() {
        int middle = RoundPictures.RING_SIZE / 2;
        int asleep = RoundPictures.fist(status(57.0F, 0.45F, fists(StyleStep.ECHO, 0.45F))).at(middle - 5, middle + 2);
        int ready = RoundPictures.fist(status(57.0F, 0.85F, fists(StyleStep.ECHO, 0.85F))).at(middle - 5, middle + 2);
        int full = RoundPictures.fist(status(57.0F, 1.0F, fists(StyleStep.ECHO, 1.0F))).at(middle - 5, middle + 2);
        assertNotEquals(asleep, ready);
        assertEquals(GateArt.WHITE, full);
        assertNotEquals(ready, full);
    }

    @Test
    void theGoldenLineIsThereWhileThereIsABlow() {
        for (Function<EnergyStatus, PixelGrid> look : ALL) {
            assertEquals(0, count(look.apply(status(57.0F, 0.45F, fists(StyleStep.ECHO, 0.45F))), GateArt.GOLD));
            int half = count(look.apply(status(57.0F, 0.85F, fists(StyleStep.ECHO, 0.85F))), GateArt.GOLD);
            int quarter = count(look.apply(status(57.0F, 1.0F, fists(StyleStep.MASTERY, 1.0F))), GateArt.GOLD);
            assertTrue(quarter > 0 && half > quarter, "a punch of a half is a longer line than one of a quarter");
            assertTrue(count(look.apply(status(57.0F, 0.6F, WEAPON)), GateArt.GOLD) > half, "a weapon takes everything");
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

    @Test
    void nothingStandsAtTheCrosshair() {
        // Vanilla's crosshair is 15 wide; the bar of the attack strength lies under it.
        EnergyStatus charging = moving(1.0F, new EnergyMotion.Now(true, false, 1.0F, 1.0F), false);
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
            int[] painted = new int[grid.width() * grid.height()];
            List<Integer> widths = new ArrayList<>();
            grid.draw((x0, y0, x1, y1, color) -> {
                widths.add(x1 - x0);
                for (int x = x0; x < x1; x++) {
                    assertEquals(0, painted[y0 * grid.width() + x], "nothing is painted twice");
                    painted[y0 * grid.width() + x] = color;
                }
            }, 0, 0);
            for (int y = 0; y < grid.height(); y++) {
                for (int x = 0; x < grid.width(); x++) {
                    assertEquals(grid.at(x, y), painted[y * grid.width() + x]);
                }
            }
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
