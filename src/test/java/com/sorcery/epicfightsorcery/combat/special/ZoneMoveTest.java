package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The table of the Zone specials. */
class ZoneMoveTest {

    @Test
    void everyStyleHasOneInPlaceOfItsSpecialOutOfARun() {
        for (FightingStyle style : FightingStyle.values()) {
            ZoneMove move = ZoneMove.of(style).orElseThrow();
            assertEquals(Optional.of(move.inPlaceOf()), SpecialRules.pick(style, Situation.RUNNING), style.id());
            assertEquals(Optional.of(move), ZoneMove.inPlaceOf(move.inPlaceOf()), style.id());
        }
        assertEquals(FightingStyle.values().length, ZoneMove.values().length);
        assertEquals(EnumSet.of(SpecialMove.FLYING_KICK, SpecialMove.SLIDE, SpecialMove.DROPKICK, SpecialMove.CHASE_START),
            Arrays.stream(SpecialMove.values()).filter(SpecialMove::hasAFormInTheZone).collect(Collectors.toCollection(() -> EnumSet.noneOf(SpecialMove.class))));
    }

    /** Who stops while his special waits for the Focus gets the Zone special all the same, but for the Trickster. */
    @Test
    void onlyTheTricksterHasToRunStillWhenItBegins() {
        assertEquals(List.of(ZoneMove.SHADOW), Arrays.stream(ZoneMove.values()).filter(ZoneMove::onlyOutOfARun).toList());
        // The special that has begun knows of its run only for this one (SpecialCast.outOfARun).
        assertEquals(SpecialMove.CHASE_START, ZoneMove.SHADOW.inPlaceOf());
    }


}
