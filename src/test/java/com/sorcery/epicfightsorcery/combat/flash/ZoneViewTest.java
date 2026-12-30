package com.sorcery.epicfightsorcery.combat.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** What everybody is told about a Zone: right at every moment, although a message goes out only when something happens to it. */
class ZoneViewTest {

    private static final ZoneTuning T = RoundNumbers.ZONE;
    private static final float CLOSE = 0.0001F;
    private static final long NOW = 1000L;

    private static ZoneState begun() {
        ZoneState zone = new ZoneState();
        zone.flashLanded(Optional.empty(), 0, T);
        zone.tick(T);
        return zone;
    }

    @Test
    void oneMessageIsEnoughForAsLongAsNothingHappens() {
        ZoneState zone = begun();
        ZoneView told = ZoneView.of(zone, NOW);
        assertTrue(told.isOn());
        assertEquals(7.0F, told.secondsLeft(NOW), CLOSE);
        assertEquals(1.0F, told.left(NOW), CLOSE);
        for (int tick = 1; tick < zone.whole(); tick++) {
            zone.tick(T);
            assertEquals(told, ZoneView.of(zone, NOW + tick), "tick " + tick);
        }
        assertEquals(3.475F, told.secondsLeft(NOW + 70.5), CLOSE, "between two ticks too");
        assertEquals(0.5F, told.left(NOW + 70), CLOSE);
        zone.tick(T);
        assertEquals(ZoneView.NONE, ZoneView.of(zone, NOW + 140));
        assertEquals(0.0F, told.secondsLeft(NOW + 200), 0.0F, "a message that is late takes nothing below 0");
    }

    @Test
    void aBlowTakesItsSecondAtOnce() {
        ZoneState zone = begun();
        ZoneView told = ZoneView.of(zone, NOW);
        zone.blowTaken(T);
        assertEquals(told.secondsLeft(NOW) - T.secondsLostPerBlow(), ZoneView.of(zone, NOW).secondsLeft(NOW), CLOSE);
    }

    @Test
    void inThePictureOfAFurtherBlackFlashTheClockStands() {
        ZoneState zone = begun();
        zone.flashLanded(Optional.empty(), 10, T);
        ZoneView told = ZoneView.of(zone, NOW);
        assertEquals(10.5F, told.secondsLeft(NOW), CLOSE);
        for (int tick = 1; tick < 10; tick++) {
            zone.tick(T);
            assertEquals(told, ZoneView.of(zone, NOW + tick), "tick " + tick);
            assertEquals(10.5F, told.secondsLeft(NOW + tick), CLOSE);
        }
        zone.tick(T);
        ZoneView runs = ZoneView.of(zone, NOW + 10);
        assertNotEquals(told, runs);
        for (long now = NOW + 10; now < NOW + 200; now += 7) {
            assertEquals(told.secondsLeft(now), runs.secondsLeft(now), CLOSE, "the message after it changes nothing that is seen");
        }
    }

    @Test
    void outsideItThereIsNothing() {
        ZoneState coming = new ZoneState();
        coming.flashLanded(Optional.empty(), 16, T);
        assertEquals(ZoneView.NONE, ZoneView.of(coming, NOW), "it begins when the picture moves again");
        assertFalse(ZoneView.NONE.isOn());
        assertFalse(ZoneView.of(begun(), NOW).isEndless(), "only a tester's Zone has no end");
        assertEquals(0.0F, ZoneView.NONE.secondsLeft(NOW), 0.0F);
        assertEquals(0.0F, ZoneView.NONE.left(NOW), 0.0F);
    }
}
