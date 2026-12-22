package com.sorcery.epicfightsorcery.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.sorcery.epicfightsorcery.book.StepNode.GoalView;
import com.sorcery.epicfightsorcery.book.StepNode.State;
import com.sorcery.epicfightsorcery.data.CeStep;

/**
 * Decides what a player sees around the fire on the Cursed Energy page, in plain Java.
 * <p>
 * Only what works in the game is named: Reinforcement and CE Guard. {@link CeStep} knows two more
 * steps, CE Rush and Black Flash; they come back to this page when they are built.
 * <p>
 * The other arms are branches of the future. Nothing about them is decided, so nothing is written
 * down here either: a branch is a padlock and question marks, for everyone.
 */
public final class EnergyPage {

    private static final int FUTURE_BRANCHES = 3;

    /** The nodes of the diagram. A node without a parent grows out of the fire. */
    public static List<StepNode> nodes(Set<CeStep> open) {
        List<StepNode> nodes = new ArrayList<>();
        nodes.add(node(-1, CeStep.REINFORCEMENT, open, true));
        nodes.add(node(0, CeStep.CE_GUARD, open, open.contains(CeStep.REINFORCEMENT)));
        for (int i = 0; i < FUTURE_BRANCHES; i++) {
            nodes.add(new StepNode(-1, State.LOCKED, null, null, GoalView.MARKS, null, 0, 0, 0, 0));
        }
        return List.copyOf(nodes);
    }

    private static StepNode node(int parent, CeStep step, Set<CeStep> open, boolean reachable) {
        if (open.contains(step)) {
            return new StepNode(parent, State.EARNED, BookText.nameKey(step), BookText.descriptionKey(step),
                    GoalView.NONE, null, 0, 0, 0, 0);
        }
        if (!reachable) {
            return new StepNode(parent, State.LOCKED, BookText.nameKey(step), null, GoalView.MARKS, null, 0, 0, 0, 0);
        }
        return new StepNode(parent, State.NEXT, BookText.nameKey(step), null,
                GoalView.WORDS, BookText.goalKey(step), 0, 0, 0, 0);
    }

    private EnergyPage() {
    }
}
