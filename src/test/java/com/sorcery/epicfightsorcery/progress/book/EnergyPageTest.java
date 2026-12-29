package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.progress.book.StepNode.GoalView;
import com.sorcery.epicfightsorcery.progress.book.StepNode.State;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The Cursed Energy page names what works in the game and nothing else. */
class EnergyPageTest {

    private static final int REINFORCEMENT = 0;
    private static final int CE_GUARD = 1;

    private static List<StepNode> branches(List<StepNode> nodes) {
        return nodes.subList(CE_GUARD + 1, nodes.size());
    }

    @Test
    void anAwakenedSorcererHasReinforcementAndTheGuardComesNext() {
        List<StepNode> nodes = EnergyPage.nodes(Set.of(CeStep.REINFORCEMENT));

        assertEquals(State.EARNED, nodes.get(REINFORCEMENT).state());
        assertEquals("book.epicfight_sorcery.ce_step.reinforcement.desc", nodes.get(REINFORCEMENT).descriptionKey());
        assertEquals(State.NEXT, nodes.get(CE_GUARD).state());
        assertEquals(GoalView.WORDS, nodes.get(CE_GUARD).goalView());
        assertEquals("book.epicfight_sorcery.ce_step.ce_guard.goal", nodes.get(CE_GUARD).goalKey());
        assertNull(nodes.get(CE_GUARD).descriptionKey());
    }

    /** An awakened Sorcerer always has Reinforcement, so this is for a hand-made save. */
    @Test
    void withoutReinforcementTheGuardKeepsItsGoalToItself() {
        List<StepNode> nodes = EnergyPage.nodes(Set.of());

        assertEquals(State.NEXT, nodes.get(REINFORCEMENT).state());
        assertEquals(State.LOCKED, nodes.get(CE_GUARD).state());
        assertEquals(GoalView.MARKS, nodes.get(CE_GUARD).goalView());
        assertNull(nodes.get(CE_GUARD).goalKey());
    }

    @Test
    void anOpenGuardSaysWhatItDoes() {
        StepNode guard = EnergyPage.nodes(Set.of(CeStep.REINFORCEMENT, CeStep.CE_GUARD)).get(CE_GUARD);

        assertEquals(State.EARNED, guard.state());
        assertEquals("book.epicfight_sorcery.ce_step.ce_guard.desc", guard.descriptionKey());
        assertNull(guard.goalKey());
    }

    /** The enum and the saved data keep CE Rush and Black Flash; the page must not show them, open or not. */
    @Test
    void stepsThatAreNotBuiltAreNotOnThePage() {
        for (Set<CeStep> open : List.of(Set.<CeStep>of(), Set.of(CeStep.values()))) {
            List<String> names = EnergyPage.nodes(open).stream().map(StepNode::nameKey).filter(Objects::nonNull).toList();

            assertEquals(List.of("book.epicfight_sorcery.ce_step.reinforcement", "book.epicfight_sorcery.ce_step.ce_guard"), names);
        }
    }

    @Test
    void aBranchOfTheFutureHoldsNothingAndNeverOpens() {
        for (Set<CeStep> open : List.of(Set.<CeStep>of(), Set.of(CeStep.values()))) {
            List<StepNode> branches = branches(EnergyPage.nodes(open));

            assertTrue(branches.size() > 1);
            for (StepNode branch : branches) {
                assertEquals(new StepNode(-1, State.LOCKED, null, null, GoalView.MARKS, null, 0, 0, 0, 0), branch);
            }
        }
    }

    @Test
    void theGuardGrowsFromReinforcement() {
        for (Set<CeStep> open : List.of(Set.<CeStep>of(), Set.of(CeStep.REINFORCEMENT), Set.of(CeStep.values()))) {
            List<StepNode> nodes = EnergyPage.nodes(open);
            assertEquals(-1, nodes.get(REINFORCEMENT).parent());
            assertEquals(REINFORCEMENT, nodes.get(CE_GUARD).parent());
        }
    }
}
