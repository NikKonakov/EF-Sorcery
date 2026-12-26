package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** How the combat icon burns to ash, pixel by pixel, without a game window. */
class CombatIconAshTest {

    private static final int BONE = 0xFFECDAB4;
    private static final int LINE = 0xFF150A10;
    private static final int WIDTH = 41;
    private static final int HEIGHT = 18;
    /** One frame of the burning at 60 frames per second. */
    private static final float FRAME = 1000.0F / 60.0F / CombatIconMotion.BURNS_MILLIS;

    private final PixelGrid icon = new PixelGrid(WIDTH, HEIGHT);
    private final CombatIconAsh ash;

    CombatIconAshTest() {
        // Not a full block, so that an empty pixel of the icon is seen to stay empty.
        this.icon.fill(3, 2, 38, 17, BONE);
        this.icon.fill(18, 8, 22, 12, 0);
        this.ash = new CombatIconAsh(this.icon);
    }

    /** Flakes rise above the icon; this keeps their places above 0. */
    private static int place(int x, int y) {
        return (y + 100) * 1000 + x;
    }

    /** What is drawn at this moment: place to color. */
    private Map<Integer, Integer> at(float way) {
        Map<Integer, Integer> dots = new HashMap<>();
        this.ash.draw((left, top, right, bottom, color) -> {
            assertEquals(1, right - left);
            assertEquals(1, bottom - top);
            dots.put(place(left, top), color);
        }, way);
        return dots;
    }

    /** How much of the icon there is: the opacities of all flakes together, also of two on one place. */
    private long solidness(float way) {
        long[] sum = {0L};
        this.ash.draw((left, top, right, bottom, color) -> sum[0] += color >>> 24, way);
        return sum[0];
    }

    @Test
    void atTheStartItIsTheIconItself() {
        Map<Integer, Integer> dots = this.at(0.0F);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                assertEquals(this.icon.at(x, y), dots.getOrDefault(place(x, y), 0), "x " + x + ", y " + y);
            }
        }
    }

    @Test
    void atTheEndNothingIsLeftAndJustBeforeAlmostNothing() {
        assertEquals(0L, this.solidness(1.0F));
        assertTrue(this.solidness(1.0F - FRAME) < this.solidness(0.0F) / 200);
    }

    @Test
    void itThinsOutWithoutAJump() {
        long whole = this.solidness(0.0F);
        long before = whole;
        for (float way = 0.0F; way < 1.0F; way += FRAME) {
            long now = this.solidness(way);
            assertTrue(now <= before, "more of it at " + way);
            assertTrue(now >= before - whole / 12, "a jump at " + way);
            before = now;
        }
    }

    @Test
    void theRightSideGoesFirstAndTheWindCarriesTheFlakesToTheRight() {
        Map<Integer, Integer> dots = this.at(0.3F);
        int left = 0;
        int right = 0;
        int flown = 0;
        for (int place : dots.keySet()) {
            int x = place % 1000;
            if (dots.get(place) == BONE) {
                left += x < WIDTH / 2 ? 1 : 0;
                right += x > WIDTH / 2 ? 1 : 0;
            }
            flown += x >= WIDTH ? 1 : 0;
            assertTrue(x >= 3, "a flake flies against the wind");
        }
        assertTrue(left > 2 * right, "still whole: " + left + " left, " + right + " right");
        assertTrue(flown > 20, "beside the icon: " + flown);
    }

    @Test
    void theFlakesGlowFirstAndAreGrayAtTheEnd() {
        // Two thirds through the burning everything flies, and most of it has cooled down.
        int warm = 0;
        int gray = 0;
        for (int color : this.at(0.68F).values()) {
            int red = color >> 16 & 0xFF;
            int blue = color & 0xFF;
            warm += red - blue > 60 ? 1 : 0;
            gray += red - blue <= 60 ? 1 : 0;
        }
        assertTrue(gray > 50 && gray > 2 * warm, gray + " gray, " + warm + " warm");
        long glowing = this.at(0.3F).values().stream().filter(color -> (color >> 16 & 0xFF) - (color & 0xFF) > 100).count();
        assertTrue(glowing > 60, "glowing: " + glowing);
    }

    @Test
    void theDarkLinesBurnLessBrightlyThanTheBone() {
        PixelGrid lines = new PixelGrid(WIDTH, HEIGHT);
        lines.fill(3, 2, 38, 17, LINE);
        lines.fill(18, 8, 22, 12, 0);
        int[] brightest = {0, 0};
        CombatIconAsh[] both = {this.ash, new CombatIconAsh(lines)};
        for (int i = 0; i < both.length; i++) {
            int icon = i;
            both[i].draw((left, top, right, bottom, color) -> {
                // Beside the icon there are only flakes, no bone that still stands.
                if (left >= 38) {
                    brightest[icon] = Math.max(brightest[icon], color >> 8 & 0xFF);
                }
            }, 0.25F);
        }
        assertTrue(brightest[1] > 0 && brightest[1] < brightest[0], "bone " + brightest[0] + ", lines " + brightest[1]);
    }
}
