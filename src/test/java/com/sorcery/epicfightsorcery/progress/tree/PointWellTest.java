package com.sorcery.epicfightsorcery.progress.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.tree.PointWell.Refusal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The rules of the skill tree: the points of each step, the two gates, and what a change of mind costs. */
class PointWellTest {

    private static final PointWell.Tuning TUNING = new PointWell.Tuning(List.of(1, 3, 5, 8, 10), 2, 3, 2);

    private static Optional<Refusal> refusal(SkillTree tree, SkillNode node, StyleStep step) {
        return PointWell.refusal(tree, node, step, TUNING, one -> true);
    }

    private static boolean isAllowed(SkillTree wanted, StyleStep step) {
        return PointWell.isAllowed(SkillTree.EMPTY, wanted, step, TUNING, one -> true, one -> true);
    }

    private static SkillTree used(SkillTree tree) {
        return tree.withFirstReshuffleUsed(true);
    }

    @Test
    void eachStepHasItsPoints() {
        assertEquals(List.of(1, 3, 5, 8, 10), List.of(StyleStep.values()).stream().map(step -> PointWell.points(step, TUNING)).toList());
        assertEquals(1, PointWell.pointsLeft(SkillTree.of(SkillNode.PIERCE, SkillNode.THORNS), StyleStep.ECHO, TUNING));
        assertEquals(0, PointWell.points(StyleStep.BLACK_FLASH, new PointWell.Tuning(List.of(1), 2, 3, 2)), "a list that is too short gives nothing");
    }

    @Test
    void eachStepOpensItsTierInEveryBranch() {
        SkillTree lowest = SkillTree.of(SkillNode.PIERCE, SkillNode.JUMP_AT_ENEMY, SkillNode.THORNS, SkillNode.BREAK_FREE, SkillNode.RUBBLE);
        for (StyleStep step : StyleStep.values()) {
            for (SkillNode node : SkillNode.values()) {
                Optional<Refusal> why = PointWell.refusal(lowest, node, step, new PointWell.Tuning(List.of(99, 99, 99, 99, 99), 0, 3, 2), one -> true);
                assertEquals(node.isBuilt() && !lowest.has(node) && node.tier() > step.ordinal() + 1, why.equals(Optional.of(Refusal.STEP)), node + " at " + step);
            }
        }
    }

    @Test
    void theOnePointOfTheFirstStepIsSoonSpent() {
        assertEquals(Optional.empty(), refusal(SkillTree.EMPTY, SkillNode.PIERCE, StyleStep.LAG));
        assertEquals(Optional.of(Refusal.NO_POINT), refusal(SkillTree.of(SkillNode.PIERCE), SkillNode.THORNS, StyleStep.LAG));
        assertEquals(Optional.empty(), refusal(SkillTree.of(SkillNode.PIERCE), SkillNode.PIERCE, StyleStep.LAG), "one he has already");
    }

    @Test
    void aDeepTierAsksForTwoPointsBelowItInItsOwnBranch() {
        SkillTree one = SkillTree.of(SkillNode.PIERCE, SkillNode.THORNS, SkillNode.BREAK_FREE);
        assertEquals(Optional.of(Refusal.TOO_DEEP), refusal(one, SkillNode.RUBBLE, StyleStep.RHYTHM), "points of another branch do not count");
        assertEquals(Optional.empty(), refusal(one, SkillNode.OUTBURST, StyleStep.RHYTHM));
        assertEquals(Optional.empty(), refusal(one.with(SkillNode.JUMP_AT_ENEMY), SkillNode.RUBBLE, StyleStep.RHYTHM));
        // The deeper nodes do not count as points below.
        assertFalse(isAllowed(SkillTree.of(SkillNode.PIERCE, SkillNode.RUBBLE, SkillNode.RUBBLE_CHUNK), StyleStep.BLACK_FLASH));
        assertTrue(isAllowed(SkillTree.of(SkillNode.PIERCE, SkillNode.JUMP_AT_ENEMY, SkillNode.RUBBLE, SkillNode.RUBBLE_CHUNK), StyleStep.MASTERY));
    }

    @Test
    void whatMakesASkillStrongerNeedsTheSkill() {
        SkillTree tree = SkillTree.of(SkillNode.PIERCE, SkillNode.JUMP_AT_ENEMY);
        assertEquals(Optional.of(Refusal.NEEDS_ANOTHER), refusal(tree, SkillNode.RUBBLE_CHUNK, StyleStep.MASTERY));
        assertEquals(tree, tree.with(SkillNode.RUBBLE).with(SkillNode.RUBBLE_CHUNK).without(SkillNode.RUBBLE), "it goes with the skill");
    }

    @Test
    void aNodeThatDoesNothingTakesNoPoint() {
        assertEquals(Optional.of(Refusal.NOT_BUILT), refusal(SkillTree.EMPTY, SkillNode.CURSED_SENSE, StyleStep.BLACK_FLASH));
        assertEquals(Optional.of(Refusal.SWITCHED_OFF), PointWell.refusal(SkillTree.EMPTY, SkillNode.PIERCE, StyleStep.LAG, TUNING, one -> false));
        assertFalse(isAllowed(SkillTree.of(SkillNode.CURSED_SENSE), StyleStep.BLACK_FLASH));
        assertFalse(isAllowed(SkillTree.of(SkillNode.PIERCE, SkillNode.JUMP_AT_ENEMY, SkillNode.RUBBLE).with(SkillVariation.SHRAPNEL_KICK), StyleStep.BLACK_FLASH), "a variation without code");
        SkillTree has = SkillTree.of(SkillNode.PIERCE);
        assertFalse(PointWell.isAllowed(SkillTree.EMPTY, has, StyleStep.LAG, TUNING, one -> false, one -> true));
        assertTrue(PointWell.isAllowed(has, has, StyleStep.LAG, TUNING, one -> false, one -> true), "what he has already may stay");
    }

    @Test
    void morePointsThanTheStepHasAreNotTaken() {
        assertTrue(isAllowed(SkillTree.of(SkillNode.PIERCE), StyleStep.LAG));
        assertFalse(isAllowed(SkillTree.of(SkillNode.PIERCE, SkillNode.THORNS), StyleStep.LAG));
        assertTrue(isAllowed(SkillTree.EMPTY, StyleStep.LAG));
    }

    @Test
    void aFreePointCostsNothingEvenLater() {
        PointWell.Change change = PointWell.change(used(SkillTree.of(SkillNode.PIERCE)), used(SkillTree.of(SkillNode.PIERCE, SkillNode.THORNS)), TUNING);
        assertEquals(Set.of(SkillNode.THORNS), change.added());
        assertFalse(change.isReshuffle());
        assertEquals(0, change.levels());
    }

    @Test
    void theFirstReshuffleIsFreeAndLaterOnesCostLevels() {
        SkillTree before = SkillTree.of(SkillNode.PIERCE, SkillNode.THORNS, SkillNode.RICOCHET);
        SkillTree after = SkillTree.of(SkillNode.CURSED_SPRINT, SkillNode.BREAK_FREE, SkillNode.RICOCHET).with(SkillVariation.REDIRECT);
        PointWell.Change first = PointWell.change(before, after, TUNING);
        assertTrue(first.isReshuffle());
        assertEquals(0, first.levels());
        PointWell.Change later = PointWell.change(used(before), used(after), TUNING);
        assertEquals(Set.of(SkillNode.PIERCE, SkillNode.THORNS), later.removed());
        assertEquals(Set.of(SkillNode.RICOCHET), later.variations());
        assertEquals(2 * 3 + 2, later.levels(), "two moved points and one variation");
    }

    @Test
    void theVariationOfANewNodeIsNoChangeOfMind() {
        SkillTree after = used(SkillTree.of(SkillNode.RICOCHET).with(SkillVariation.REDIRECT));
        PointWell.Change change = PointWell.change(used(SkillTree.EMPTY), after, TUNING);
        assertFalse(change.isReshuffle());
        assertEquals(0, change.levels());
        assertTrue(PointWell.change(after, after, TUNING).isNothing());
    }

    @Test
    void whoeverIsSetBackKeepsHisLowestNodes() {
        SkillTree full = used(SkillTree.of(SkillNode.PIERCE, SkillNode.JUMP_AT_ENEMY, SkillNode.RUBBLE, SkillNode.RUBBLE_CHUNK, SkillNode.REBOUND));
        assertEquals(full, PointWell.fitted(full, StyleStep.BLACK_FLASH, TUNING));
        assertEquals(used(SkillTree.of(SkillNode.PIERCE, SkillNode.JUMP_AT_ENEMY)), PointWell.fitted(full, StyleStep.ECHO, TUNING));
        assertEquals(used(SkillTree.of(SkillNode.PIERCE)), PointWell.fitted(full, StyleStep.LAG, TUNING));
    }
}
