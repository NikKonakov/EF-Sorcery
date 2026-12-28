package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Where the Brawler comes out after he has vanished, how the view follows him, and how his stance waits on. Plain arithmetic, no Minecraft needed. */
class VanishRulesTest {

    private static final float CLOSE = 0.0001F;

    /** Right behind the enemy when there is room, then further and further round him, and in front of him only when nothing else is free. */
    @Test
    void heLooksForAPlaceFromBehindTheEnemyToTheFront() {
        assertEquals(0, VanishRules.PLACES_ROUND_HIM.getFirst());
        assertEquals(180, VanishRules.PLACES_ROUND_HIM.getLast());
        assertEquals(VanishRules.PLACES_ROUND_HIM.size(), new HashSet<>(VanishRules.PLACES_ROUND_HIM).size());
        int before = 0;
        for (int degrees : VanishRules.PLACES_ROUND_HIM) {
            assertTrue(Math.abs(degrees) >= before, degrees + " comes too late");
            before = Math.abs(degrees);
        }
    }

    @Test
    void behindAWideEnemyHeStandsFurtherOff() {
        assertEquals(1.42, VanishRules.fromTheMiddle(VanishRules.FROM_THE_ENEMY, 0.6), CLOSE);
        assertEquals(1.42, VanishRules.fromTheMiddle(VanishRules.FROM_THE_ENEMY, 0.4), CLOSE);
        assertEquals(1.82, VanishRules.fromTheMiddle(VanishRules.FROM_THE_ENEMY, 1.4), CLOSE);
    }

    @Test
    void theViewGoesTheWholeWayAndNeverBack() {
        assertEquals(0.0F, VanishRules.viewDone(-1.0F), CLOSE);
        assertEquals(0.0F, VanishRules.viewDone(0.0F), CLOSE);
        assertEquals(0.5F, VanishRules.viewDone(VanishRules.VIEW_SECONDS / 2.0F), CLOSE);
        assertEquals(1.0F, VanishRules.viewDone(VanishRules.VIEW_SECONDS), CLOSE);
        assertEquals(1.0F, VanishRules.viewDone(9.0F), CLOSE);
        float before = 0.0F;
        for (float seconds = 0.0F; seconds < 0.3F; seconds += 0.01F) {
            assertTrue(VanishRules.viewDone(seconds) >= before);
            before = VanishRules.viewDone(seconds);
        }
    }

    /** Every place behind the enemy comes before any beside him, and on each side the furthest one first. */
    @Test
    void theLungeWantsAsMuchRoomAsItGets() {
        List<VanishRules.Place> places = VanishRules.PLACES_FOR_A_LUNGE;
        assertEquals(new VanishRules.Place(0, 3.5), places.getFirst());
        for (int next = 1; next < places.size(); next++) {
            VanishRules.Place before = places.get(next - 1);
            VanishRules.Place now = places.get(next);
            assertTrue(now.degrees() != before.degrees() || now.blocks() < before.blocks(), now + " comes too late");
            assertTrue(now.degrees() != 0 || before.degrees() == 0, now + " comes too late");
            // The fist reaches 1.2 blocks.
            assertTrue(now.blocks() >= 1.2, now + " is inside of him");
        }
    }

    /** The last round of the wait is as short as what is left of it. */
    @Test
    void aLongerWaitEndsWhenItShould() {
        assertEquals(0.30F, VanishRules.waitsOnFrom(2.0F, 0.30F, 1.25F, 1.26F), CLOSE, "more than a whole round is left");
        assertEquals(0.775F, VanishRules.waitsOnFrom(0.63F, 0.30F, 1.25F, 1.26F), CLOSE, "half a round");
        assertEquals(1.25F, VanishRules.waitsOnFrom(0.0F, 0.30F, 1.25F, 1.26F), CLOSE, "nothing");
        assertEquals(1.25F, VanishRules.waitsOnFrom(1.0F, 0.30F, 1.25F, 0.0F), CLOSE, "a stance that takes no time");
    }
}
