package com.sorcery.epicfightsorcery.progress.vow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The slot of an Ancient Vow: what goes into it, and what the button in the book leads to. */
class VowsTest {
    private static final Optional<AncientVow> EMPTY = Optional.empty();

    @Test
    void theFirstOneGoesIntoTheSlotAndTheNextDoesNot() {
        Vows first = Vows.NONE.withFound(AncientVow.ASH_AND_BLOOD);
        assertTrue(first.keeps(AncientVow.ASH_AND_BLOOD));
        Vows both = first.withFound(AncientVow.STILL_CORE);
        assertEquals(Set.of(AncientVow.STILL_CORE, AncientVow.ASH_AND_BLOOD), both.found());
        assertTrue(both.keeps(AncientVow.ASH_AND_BLOOD));
        assertEquals(EMPTY, first.withKept(EMPTY).withFound(AncientVow.STILL_CORE).kept(), "an empty slot he chose stays empty");
    }

    @Test
    void oneHeHasNotFoundIsNeverKept() {
        assertEquals(EMPTY, Vows.NONE.withKept(Optional.of(AncientVow.STILL_CORE)).kept());
        assertEquals(EMPTY, new Vows(Set.of(AncientVow.STILL_CORE), Optional.of(AncientVow.WEIGHTLESSNESS)).kept());
    }

    @Test
    void theButtonGoesThroughAllHeHasFoundAndThenToNone() {
        Vows vows = new Vows(Set.of(AncientVow.STILL_CORE, AncientVow.WEIGHTLESSNESS), EMPTY);
        assertEquals(Optional.of(AncientVow.STILL_CORE), vows.next());
        vows = vows.withKept(vows.next());
        assertEquals(Optional.of(AncientVow.WEIGHTLESSNESS), vows.next());
        assertEquals(EMPTY, vows.withKept(vows.next()).next());
        assertEquals(EMPTY, Vows.NONE.next());
    }

    @Test
    void aSaveWithAVowOfAnotherVersionKeepsTheRest() {
        Vows vows = Vows.ofIds(List.of("still_core", "of_another_version"), "of_another_version");
        assertEquals(new Vows(Set.of(AncientVow.STILL_CORE), EMPTY), vows);
        assertEquals(List.of("still_core"), vows.foundIds());
        assertEquals("", vows.keptId());
    }
}
