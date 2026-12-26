package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.data.StyleStep;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** The step of the style ladder can be read from every look, also when there is no Focus to cut into parts. */
class StepSignTest {

    private static final int LIT = 0xFF000000 | UiAccent.STRIKE.base();
    private static final List<BiConsumer<PixelGrid, EnergyStatus>> SHAPES = List.of(
        (grid, status) -> StepSign.column(grid::fill, 1, 1, StepSign.SEAL, status),
        (grid, status) -> StepSign.column(grid::fill, 1, 1, StepSign.SEAL + 1, status),
        (grid, status) -> StepSign.row(grid::fill, 1, 1, status),
        (grid, status) -> StepSign.byTheRing(grid::fill, status));

    /** Everything is the same but the step: also the parts of the Focus, as with a weapon in hand. */
    private static EnergyStatus status(StyleStep step, float news, boolean calm) {
        return new EnergyStatus(57.0F, 100.0F, 30.0F, 0.0F, FocusBlows.NONE,
            new EnergyMotion.Now(false, false, 0.0F, 1.0F), FocusPress.Now.NOTHING, 1234L, calm, true, step, news, EnergyFlow.Now.still(0.57F));
    }

    private static List<Integer> pixels(PixelGrid grid) {
        List<Integer> all = new ArrayList<>();
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                all.add(grid.at(x, y));
            }
        }
        return all;
    }

    private static List<Integer> painted(BiConsumer<PixelGrid, EnergyStatus> shape, EnergyStatus status) {
        PixelGrid grid = new PixelGrid(RoundPictures.RING_SIZE, RoundPictures.RING_SIZE);
        shape.accept(grid, status);
        return pixels(grid);
    }

    private static long count(List<Integer> pixels, int color) {
        return pixels.stream().filter(pixel -> pixel == color).count();
    }

    @Test
    void oneSealIsLitForEachStep() {
        for (BiConsumer<PixelGrid, EnergyStatus> shape : SHAPES) {
            long one = count(painted(shape, status(StyleStep.LAG, 0.0F, false)), LIT);
            assertTrue(one >= StepSign.SEAL);
            for (StyleStep step : StyleStep.values()) {
                assertEquals(one * (step.place() + 1), count(painted(shape, status(step, 0.0F, false)), LIT), step.id());
            }
        }
    }

    @Test
    void theRoundLooksShowTheStepOnAnEmptyFocus() {
        List<Function<EnergyStatus, PixelGrid>> looks = List.of(RoundPictures::fire, RoundPictures::fist, RoundPictures::arcs);
        for (Function<EnergyStatus, PixelGrid> look : looks) {
            long one = count(pixels(look.apply(status(StyleStep.LAG, 0.0F, false))), LIT);
            assertEquals(StepSign.SEAL, one, "a seal is cut off or hidden");
            for (StyleStep step : StyleStep.values()) {
                assertEquals(one * (step.place() + 1), count(pixels(look.apply(status(step, 0.0F, false))), LIT), step.id());
            }
        }
    }

    @Test
    void everyGateHasTheSealsInsideItsOwnSize() {
        List<UiSize> sizes = new ArrayList<>(List.of(new UiSize(GateLooks.ROUND_WIDTH, GateLooks.GATE_HEIGHT),
            new UiSize(GateLooks.WIDE_SMALLEST, GateLooks.GATE_HEIGHT)));
        for (int room = 28; room <= GateLooks.LOW_LARGEST; room++) {
            sizes.add(GateLooks.lowSizeFor(room));
        }
        for (UiSize size : sizes) {
            assertTrue(size.width() > 0);
            // The picture is exactly as big as the look, so what is outside of it does not count as lit.
            PixelGrid lag = new PixelGrid(size.width(), size.height());
            GateLooks.seals(lag::fill, size, status(StyleStep.LAG, 0.0F, false));
            long one = count(pixels(lag), LIT);
            assertTrue(one >= StepSign.SEAL);
            for (StyleStep step : StyleStep.values()) {
                PixelGrid gate = new PixelGrid(size.width(), size.height());
                GateLooks.seals(gate::fill, size, status(step, 0.0F, false));
                assertEquals(one * (step.place() + 1), count(pixels(gate), LIT), size + ", " + step.id());
            }
        }
    }

    @Test
    void theRowFitsOverTheNarrowestPlainBars() {
        assertTrue(StepSign.LENGTH <= CeHudLayout.MIN_WIDTH);
    }

    @Test
    void theSealsShineWhenTheStepIsNewButNotForAPlayerWhoWantsNoFlashes() {
        for (BiConsumer<PixelGrid, EnergyStatus> shape : SHAPES) {
            List<Integer> usual = painted(shape, status(StyleStep.ECHO, 0.0F, false));
            assertNotEquals(usual, painted(shape, status(StyleStep.ECHO, 1.0F, false)));
            assertTrue(painted(shape, status(StyleStep.ECHO, 1.0F, false)).contains(GateArt.WHITE));
            assertEquals(usual, painted(shape, status(StyleStep.ECHO, 1.0F, true)));
        }
        assertFalse(painted(SHAPES.get(0), status(StyleStep.MASTERY, 0.0F, false)).contains(GateArt.WHITE));
    }
}
