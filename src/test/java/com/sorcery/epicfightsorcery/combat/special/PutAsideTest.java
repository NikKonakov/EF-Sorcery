package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.progress.book.MovesPage;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A move that is put aside is nowhere: no key, no line in the book, no number. Plain Java, no Minecraft needed. */
class PutAsideTest {

    @Test
    void mahitosSweepIsPutAside() {
        assertTrue(PutAside.is(SpecialMove.CHASE_LOW) && PutAside.is(SpecialHit.CHASE_LOW) && PutAside.is(SpecialPhases.CHASE_LOW));
        assertFalse(PutAside.is(SpecialMove.CHASE_START));
    }

    @Test
    void itadorisCartwheelIsPutAside() {
        assertTrue(PutAside.is(SpecialMove.CARTWHEEL_KICK) && PutAside.is(SpecialHit.CARTWHEEL_KICK) && PutAside.is(SpecialPhases.CARTWHEEL_KICK));
    }

    @Test
    void basesRamIsPutAside() {
        assertTrue(PutAside.is(SpecialMove.GUARD_CRASH) && PutAside.is(SpecialHit.CRASH_RAM) && PutAside.is(SpecialPhases.GUARD_CRASH));
    }

    /** His jump onto the enemy's head has come back with Focus, so its blow has numbers again. */
    @Test
    void todosStompIsInUse() {
        assertFalse(PutAside.is(SpecialHit.ELBOW_STOMP));
        assertFalse(PutAside.is(SpecialMove.ELBOW_DROP) || PutAside.is(SpecialHit.ELBOW_DROP) || PutAside.is(SpecialPhases.ELBOW_DROP));
    }

    @Test
    void noKeyGivesItAndTheBookDoesNotNameIt() {
        List<SpecialMove> aside = Arrays.stream(SpecialMove.values()).filter(PutAside::is).toList();
        assertFalse(aside.isEmpty(), "nothing is put aside");
        for (SpecialMove move : aside) {
            for (FightingStyle style : FightingStyle.values()) {
                assertFalse(FollowUps.gives(style, move), move + " after a hit, " + style);
                for (Situation situation : Situation.values()) {
                    for (ChaseRules.Held held : ChaseRules.Held.values()) {
                        assertTrue(SpecialRules.pick(style, situation, held).filter(move::equals).isEmpty(), move + ", " + style + ", " + situation);
                    }
                }
                assertTrue(MovesPage.of(style).stream().noneMatch(line -> line.id().equals(move.id())), move + " stands in the book, " + style);
            }
        }
    }

    /** What is put aside belongs to no move that is still there, or that one would lose its numbers. */
    @Test
    void nobodyElseLosesItsNumbers() {
        for (SpecialHit hit : SpecialHit.values()) {
            assertEquals(PutAside.is(hit), DamageKey.of(hit) == null, hit.key());
        }
        assertNull(DamageKey.of(SpecialHit.CHASE_LOW));
        assertTrue(Arrays.stream(SpecialMove.values()).filter(move -> !PutAside.is(move) && move != SpecialMove.CHASE_START)
            .map(SpecialMove::phases).noneMatch(PutAside::is));
    }
}
