package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.CooldownsShown.Cooling;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Which specials the slot and the small windows show in chains. */
class CooldownsShownTest {

    private static final SpecialCooldown LEAP = new SpecialCooldown(SpecialMove.CHASE_FORWARD, 1000, 240);
    private static final SpecialCooldown STORM = new SpecialCooldown(SpecialMove.CHASE_STORM, 1100, 240);

    private final CooldownsShown shown = new CooldownsShown();

    @Test
    void theNewestStandsFirst() {
        List<Cooling> both = shown.show(List.of(LEAP, STORM), 1200, 0.5F);
        assertEquals(List.of(new Cooling(SpecialMove.CHASE_STORM, 100.5, 139.5), new Cooling(SpecialMove.CHASE_FORWARD, 200.5, 39.5)), both);
    }

    @Test
    void oneThatIsOverStaysUntilItsChainsHaveFallen() {
        shown.show(List.of(LEAP), 1239, 0.0F);
        Cooling torn = shown.show(List.of(), 1243, 0.0F).getFirst();
        assertEquals(-3.0, torn.left());
        assertFalse(torn.waits());
        assertTrue(shown.show(List.of(), 1252, 0.0F).isEmpty());
    }

    /** The one that runs on is another move, so it does not take the place of the one that is over. */
    @Test
    void theChainsOfOneFallWhileAnotherStillWaits() {
        shown.show(List.of(LEAP, STORM), 1239, 0.0F);
        List<Cooling> both = shown.show(List.of(STORM), 1243, 0.0F);
        assertEquals(List.of(SpecialMove.CHASE_STORM, SpecialMove.CHASE_FORWARD), both.stream().map(Cooling::move).toList());
        assertTrue(both.getFirst().waits());
        assertFalse(both.getLast().waits());
    }

    @Test
    void oneThatIsEndedEarlyTearsAtOnce() {
        shown.show(List.of(LEAP), 1100, 0.0F);
        assertEquals(0.0, shown.show(List.of(), 1101, 0.0F).getFirst().left());
        assertEquals(-5.0, shown.show(List.of(), 1106, 0.0F).getFirst().left());
    }

    @Test
    void theSameMoveUsedAgainIsShownOnce() {
        shown.show(List.of(LEAP), 1239, 0.0F);
        SpecialCooldown again = new SpecialCooldown(SpecialMove.CHASE_FORWARD, 1242, 240);
        List<Cooling> one = shown.show(List.of(again), 1243, 0.0F);
        assertEquals(1, one.size());
        assertEquals(239.0, one.getFirst().left());
    }

    @Test
    void anotherPlayerKnowsNothingOfThem() {
        shown.show(List.of(LEAP), 1100, 0.0F);
        shown.forget();
        assertTrue(shown.show(List.of(), 1101, 0.0F).isEmpty());
    }
}
