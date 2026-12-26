package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.book.CooldownArt.Place;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** What a player reads from the chains over a special on cooldown. */
class CooldownArtTest {

    private static final double WHOLE = 120.0;
    private static final int EDGE = 8;

    @Test
    void theNumberIsNeverZeroWhileTheMoveStillWaits() {
        assertEquals(6, CooldownArt.seconds(120.0));
        assertEquals(1, CooldownArt.seconds(20.0));
        assertEquals(1, CooldownArt.seconds(0.1));
    }

    @Test
    void theChainsStayInsideTheirPlaceAtEveryMoment() {
        for (Place place : Place.values()) {
            for (double since = 0.0; since < WHOLE + CooldownArt.OVER; since += 0.5) {
                int[] pixels = chains(place, since);
                assertEquals(0, count(pixels, place, true), place + " after " + since);
            }
        }
    }

    @Test
    void theChainsAreAcrossSoonAndGoneSoonAfterTheEnd() {
        for (Place place : Place.values()) {
            int across = count(chains(place, CooldownArt.ARRIVE), place, false);
            assertTrue(count(chains(place, 0.0), place, false) < across / 2, place + ": they come in from the corners");
            assertTrue(count(chains(place, WHOLE), place, false) > across * 3 / 4, place + ": loose, but still whole");
            assertEquals(0, count(chains(place, WHOLE + CooldownArt.FALLEN), place, false), place + ": fallen");
        }
    }

    @Test
    void theChainsHangLowerTowardsTheEnd() {
        for (Place place : Place.values()) {
            assertTrue(middleOfMetal(place, WHOLE - 1.0) > middleOfMetal(place, CooldownArt.ARRIVE), place.toString());
        }
    }

    /** Two digits, twice as large as the game's: the longest cooldown is 12 seconds. */
    @Test
    void thePlateHoldsTwoDigitsInsideTheSlot() {
        int[] box = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        CooldownArt.drawPlate((x0, y0, x1, y1, color) -> {
            box[0] = Math.min(box[0], x0);
            box[1] = Math.min(box[1], y0);
            box[2] = Math.max(box[2], x1);
            box[3] = Math.max(box[3], y1);
        }, 0, 0, 22);
        assertTrue(box[0] >= 0 && box[1] >= 0 && box[2] <= Place.SLOT.size && box[3] <= Place.SLOT.size, Arrays.toString(box));
    }

    private static int[] chains(Place place, double since) {
        int wide = place.size + 2 * EDGE;
        int[] pixels = new int[wide * wide];
        CooldownArt.drawChains((x0, y0, x1, y1, color) -> {
            for (int y = y0; y < y1; y++) {
                Arrays.fill(pixels, y * wide + x0, y * wide + x1, color);
            }
        }, place, EDGE, EDGE, since, WHOLE - since);
        return pixels;
    }

    private static int count(int[] pixels, Place place, boolean outside) {
        int wide = place.size + 2 * EDGE;
        int count = 0;
        for (int i = 0; i < pixels.length; i++) {
            int x = i % wide - EDGE;
            int y = i / wide - EDGE;
            boolean isOutside = x < 0 || y < 0 || x >= place.size || y >= place.size;
            if (pixels[i] != 0 && isOutside == outside) {
                count++;
            }
        }
        return count;
    }

    private static double middleOfMetal(Place place, double since) {
        int[] pixels = chains(place, since);
        int wide = place.size + 2 * EDGE;
        double sum = 0.0;
        int count = 0;
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] != 0) {
                sum += i / wide;
                count++;
            }
        }
        return sum / count;
    }
}
