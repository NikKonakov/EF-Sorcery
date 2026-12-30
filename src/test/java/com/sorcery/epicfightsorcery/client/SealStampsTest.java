package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.SealStamps.Stamp;
import com.sorcery.epicfightsorcery.client.SealStamps.State;
import com.sorcery.epicfightsorcery.client.SealStamps.Way;
import com.sorcery.epicfightsorcery.client.SpecialFrame.Piece;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The stamps on the rim of the special's slot, {@link SealStamps}: they have to say the keys that really give a Black Flash. */
class SealStampsTest {

    @Test
    void eachStyleShowsTheKeysOfItsOwnSpecials() {
        assertEquals(EnumSet.of(Stamp.STAND, Stamp.SNEAK, Stamp.RUN), stamps(FightingStyle.DIVERGENT, false));
        assertEquals(EnumSet.of(Stamp.STAND, Stamp.SIDE, Stamp.SNEAK), stamps(FightingStyle.STEP_IN, false));
        assertEquals(EnumSet.of(Stamp.STAND, Stamp.SNEAK, Stamp.RUN), stamps(FightingStyle.BRACED, false));
        assertEquals(EnumSet.of(Stamp.STAND, Stamp.SIDE, Stamp.BACK), stamps(FightingStyle.FOLDING, false));
    }

    @Test
    void inTheZoneEveryStyleHasTheRunAndNoneHasMoreThanFourStamps() {
        for (FightingStyle style : FightingStyle.values()) {
            Set<Stamp> stamps = stamps(style, true);
            assertTrue(stamps.contains(Stamp.RUN), style + " has its Zone special on the run");
            assertTrue(stamps.size() <= 4, style + " has " + stamps);
        }
    }

    @Test
    void aStampIsCrossedOutOnlyWhenEverySpecialOnItsKeyIsUsedUp() {
        List<Way> ways = SealStamps.ways(FightingStyle.DIVERGENT, true);
        assertEquals(State.READY, SealStamps.states(ways, Set.of(FlashMove.FLYING_KICK), way -> true).get(Stamp.RUN), "the Zone special on the same key is left");
        assertEquals(State.CROSSED, SealStamps.states(ways, Set.of(FlashMove.FLYING_KICK, FlashMove.ZONE_BREACH), way -> true).get(Stamp.RUN));
        assertEquals(State.DIM, SealStamps.states(ways, Set.of(FlashMove.FLYING_KICK), way -> false).get(Stamp.RUN));
    }

    @Test
    void everyBlackFlashOfAStyleCanCrossOutAStamp() {
        Set<FlashMove> found = EnumSet.noneOf(FlashMove.class);
        for (FightingStyle style : FightingStyle.values()) {
            List<Way> ways = SealStamps.ways(style, true);
            for (FlashMove move : FlashMove.values()) {
                // With one way at a time, since two ways can share a key.
                if (ways.stream().anyMatch(way -> SealStamps.states(List.of(way), Set.of(move), any -> true).containsValue(State.CROSSED))) {
                    found.add(move);
                }
            }
        }
        // The hook at whoever shot comes out of the same stance as the barrage: its key goes by the barrage.
        assertEquals(EnumSet.of(FlashMove.COUNTER_SHOT), EnumSet.complementOf(EnumSet.copyOf(found)));
    }

    @Test
    void theRowStandsInTheMiddleAndUnderTheMovesThatRest() {
        for (FightingStyle style : FightingStyle.values()) {
            Map<Stamp, State> states = SealStamps.states(SealStamps.ways(style, true), Set.of(), way -> true);
            List<Piece> pieces = SealStamps.pieces(states);
            int left = pieces.stream().mapToInt(Piece::x).min().orElseThrow();
            int right = pieces.stream().mapToInt(piece -> piece.x() + piece.width()).max().orElseThrow();
            assertEquals(states.size() * (SealStamps.SIZE + 1) - 1, right - left);
            assertTrue(left >= 0 && right <= SpecialWindow.SIZE, style + ": the row is as wide as the window at most");
            assertTrue(pieces.stream().allMatch(piece -> piece.y() >= -SpecialCooldownView.GAP_TO_SLOT), style + ": it leaves the row of moves that rest alone");
        }
    }

    private static Set<Stamp> stamps(FightingStyle style, boolean isInZone) {
        return SealStamps.states(SealStamps.ways(style, isInZone), Set.of(), way -> true).keySet();
    }
}
