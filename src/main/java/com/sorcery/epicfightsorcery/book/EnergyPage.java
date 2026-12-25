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
 * Only what works in the game is named: the steps in {@link #BUILT}. {@link CeStep} knows two more,
 * CE Rush and Black Flash. When one of them is built, add it to that list: it then comes back to this
 * page, and its deed to the Trials page. It also needs a text for its goal and its deed, and room in the diagram;
 * {@code BookLangTest} and {@code SunArmsTest} fail until it has both.
 * <p>
 * The other arms are branches of the future. Nothing about them is decided, so nothing is written
 * down here either: a branch is a padlock and question marks, for everyone.
 */
public final class EnergyPage {

    /** The steps that work in the game, each reached through the one before it. */
    static final List<CeStep> BUILT = List.of(CeStep.REINFORCEMENT, CeStep.CE_GUARD);

    private static final int FUTURE_BRANCHES = 3;

    /** The nodes of the diagram. A node without a parent grows out of the fire. */
    public static List<StepNode> nodes(Set<CeStep> open) {
        List<StepNode> nodes = new ArrayList<>();
        for (int i = 0; i < BUILT.size(); i++) {
            nodes.add(node(i - 1, BUILT.get(i), open, i == 0 || open.contains(BUILT.get(i - 1))));
        }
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
