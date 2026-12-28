package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The table of the moves of the Zone. */
class ZoneMoveTest {

    @Test
    void everyStyleHasOneInPlaceOfItsSpecialOutOfARun() {
        for (FightingStyle style : FightingStyle.values()) {
            ZoneMove move = ZoneMove.of(style).orElseThrow();
            assertEquals(Optional.of(move.inPlaceOf()), SpecialRules.pick(style, Situation.RUNNING), style.id());
            assertEquals(Optional.of(move), ZoneMove.inPlaceOf(move.inPlaceOf()), style.id());
        }
        assertEquals(FightingStyle.values().length, ZoneMove.values().length);
    }

    /** Who stops while his special waits for the Focus gets the move of the Zone all the same, but for the Trickster. */
    @Test
    void onlyTheTricksterHasToRunStillWhenItBegins() {
        assertEquals(List.of(ZoneMove.SHADOW), Arrays.stream(ZoneMove.values()).filter(ZoneMove::onlyOutOfARun).toList());
        // The special that has begun knows of its run only for this one (SpecialCast.outOfARun).
        assertEquals(SpecialMove.CHASE_START, ZoneMove.SHADOW.inPlaceOf());
    }
}
