package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** What Rhythm asks for, proven without the game: kills with each special of the style. */
class SpecialKillsTest {

    private static final List<SpecialMove> BASE = List.of(SpecialMove.TWO_HAND_PUSH, SpecialMove.FLYING_KICK, SpecialMove.AXE_KICK,
        SpecialMove.RETURN_BLOW);

    private static Map<String, Integer> kills(int push, int flyingKick, int axeKick, int returnBlow) {
        Map<String, Integer> kills = new HashMap<>();
        kills.put(SpecialMove.TWO_HAND_PUSH.id(), push);
        kills.put(SpecialMove.FLYING_KICK.id(), flyingKick);
        kills.put(SpecialMove.AXE_KICK.id(), axeKick);
        kills.put(SpecialMove.RETURN_BLOW.id(), returnBlow);
        return kills;
    }

    @Test
    void theListIsTheStylesOwnAndBaseHasItsFive() {
        assertEquals(List.of(SpecialMove.TWO_HAND_PUSH, SpecialMove.FLYING_KICK, SpecialMove.AXE_KICK, SpecialMove.RETURN_BLOW,
                SpecialMove.BACK_KICK), SpecialRules.all(FightingStyle.DIVERGENT),
            "Base: the push from standing, the flying kick out of a run, the axe kick in the air, in a series Return Blow and the back kick to a side");
        for (FightingStyle style : FightingStyle.values()) {
            List<SpecialMove> all = SpecialRules.all(style);
            assertEquals(all.stream().distinct().toList(), all, style + ": a special is asked for twice");
            assertFalse(all.isEmpty(), style + " has no special to kill with");
        }
        assertFalse(SpecialRules.all(FightingStyle.DIVERGENT).contains(SpecialMove.GUARD_CRASH), "a move that is put aside is asked for");
    }

    @Test
    void eachSpecialCountsForItselfAndNoFurtherThanItsGoal() {
        List<SpecialKills.Row> rows = SpecialKills.rows(BASE, kills(7, 1, 0, 3), 3);

        assertEquals(List.of(3, 1, 0, 3), rows.stream().map(SpecialKills.Row::done).toList(),
            "seven kills with the push are worth three, and help no other special");
        assertEquals(7, SpecialKills.done(rows));
        assertTrue(rows.get(0).isDone() && rows.get(3).isDone());
        assertFalse(rows.get(1).isDone() || rows.get(2).isDone());
        assertEquals(12, SpecialKills.done(SpecialKills.rows(BASE, kills(3, 3, 3, 3), 3)));
    }

    @Test
    void aSpecialNobodyKilledWithHasNoneAndAStrangeNumberIsNoHarm() {
        List<SpecialKills.Row> rows = SpecialKills.rows(BASE, Map.of(SpecialMove.AXE_KICK.id(), -4, "a_special_that_left_the_game", 9), 0);

        assertEquals(0, SpecialKills.done(rows), "kills of a special that is not the style's count for nothing");
        assertEquals(1, rows.get(0).goal(), "a goal of zero is one kill");
    }

    @Test
    void aFifthSpecialIsAskedForFromTheDayItComes() {
        List<SpecialMove> five = List.of(SpecialMove.TWO_HAND_PUSH, SpecialMove.FLYING_KICK, SpecialMove.AXE_KICK, SpecialMove.RETURN_BLOW,
            SpecialMove.LIVER_BLOW);
        List<SpecialKills.Row> rows = SpecialKills.rows(five, kills(3, 3, 3, 3), 3);

        assertEquals(12, SpecialKills.done(rows), "nobody loses a kill");
        assertFalse(rows.get(4).isDone(), "the new special starts at nothing");
    }

    @Test
    void theNewestSpecialGetsTheKillWhenHeDiesSoonEnough() {
        List<SpecialKills.Row> rows = SpecialKills.rows(BASE, kills(3, 0, 0, 0), 3);

        assertEquals(SpecialKills.Outcome.COUNTS, SpecialKills.outcome(rows, SpecialMove.FLYING_KICK, 1000, 1000, 100), "he died of the blow");
        assertEquals(SpecialKills.Outcome.COUNTS, SpecialKills.outcome(rows, SpecialMove.FLYING_KICK, 1000, 1100, 100), "a fall five seconds later");
        assertEquals(SpecialKills.Outcome.TOO_LATE, SpecialKills.outcome(rows, SpecialMove.FLYING_KICK, 1000, 1101, 100));
        assertEquals(SpecialKills.Outcome.TOO_LATE, SpecialKills.outcome(rows, SpecialMove.FLYING_KICK, 1000, 999, 100), "a clock that ran back");
        assertEquals(SpecialKills.Outcome.COUNTS, SpecialKills.outcome(rows, SpecialMove.FLYING_KICK, 1000, 1000, 0), "no time at all: the blow itself");
        assertEquals(SpecialKills.Outcome.HAS_ENOUGH, SpecialKills.outcome(rows, SpecialMove.TWO_HAND_PUSH, 1000, 1000, 100));
        assertEquals(SpecialKills.Outcome.NOT_OF_THE_STYLE, SpecialKills.outcome(rows, SpecialMove.FINAL_BLOW, 1000, 1000, 100));
    }
}
