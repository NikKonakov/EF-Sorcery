package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.registry.GameRegistries;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The start and the end of the Zone are heard once each, and never where only the player is a new one. */
class ZoneEdgesTest {

    @BeforeAll
    static void theGameHasItsRegistries() {
        GameRegistries.begin();
    }

    private final ZoneEdges.Watch watch = new ZoneEdges.Watch();
    private final List<SoundMoment> heard = new ArrayList<>();

    private void ticks(int count, boolean isAlive, boolean inZone) {
        for (int i = 0; i < count; i++) {
            SoundMoment edge = watch.tick(false, isAlive, inZone);
            if (edge != null) {
                heard.add(edge);
            }
        }
    }

    private void newPlayer(boolean inZone) {
        SoundMoment edge = watch.tick(true, true, inZone);
        if (edge != null) {
            heard.add(edge);
        }
    }

    private void isKnown() {
        newPlayer(false);
        ticks(ZoneEdges.Watch.NEW_PLAYER_TICKS, true, false);
    }

    @Test
    void aZoneIsHeardToBeginAndToEnd() {
        isKnown();
        ticks(200, true, true);
        assertEquals(List.of(SoundMoment.ZONE_BEGINS), heard);
        ticks(200, true, false);
        assertEquals(List.of(SoundMoment.ZONE_BEGINS, SoundMoment.ZONE_ENDS), heard);
        ticks(5, true, true);
        assertEquals(3, heard.size(), "the next Zone");
    }

    @Test
    void aPortalInTheZoneIsSilentAndItsEndIsStillHeard() {
        isKnown();
        ticks(50, true, true);
        newPlayer(false);
        ticks(5, true, false);
        ticks(50, true, true);
        assertEquals(List.of(SoundMoment.ZONE_BEGINS), heard);
        ticks(5, true, false);
        assertEquals(List.of(SoundMoment.ZONE_BEGINS, SoundMoment.ZONE_ENDS), heard);
    }

    @Test
    void aWorldThatIsLoadedInTheZoneDoesNotBeginIt() {
        newPlayer(false);
        ticks(3, true, false);
        ticks(100, true, true);
        assertEquals(List.of(), heard);
    }

    @Test
    void aDeathIsNoEndThatIsHeard() {
        isKnown();
        ticks(50, true, true);
        ticks(10, false, true);
        ticks(10, false, false);
        newPlayer(false);
        ticks(100, true, false);
        assertEquals(List.of(SoundMoment.ZONE_BEGINS), heard);
    }
}
