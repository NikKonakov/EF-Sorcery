package com.sorcery.epicfightsorcery.progress.tree;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The rules of the skill tree, as plain arithmetic without a player: how many points a step gives, which node a point may go into, and
 * what a change of mind costs. The book asks for its draft, and the server asks the same again when the draft is confirmed
 * ({@link SkillTreeChanges}), so what the page allows is what the server takes.
 * <p>
 * The rules:
 * <ul>
 *   <li>Each step of the style ladder has a number of points for the whole tree, not for one branch.</li>
 *   <li>Step N opens tier N in all three branches.</li>
 *   <li>From tier {@value #DEEP_FROM} on a branch asks for some points in its two lowest tiers first.</li>
 *   <li>A node without code, or one this server has switched off, takes no point.</li>
 *   <li>Placing a free point costs nothing. Taking one out of a node is a reshuffle, and so is another variation of a node he keeps.
 *       The first reshuffle is free; later ones cost levels of experience.</li>
 * </ul>
 */
public final class PointWell {
    private PointWell() {}

    /** The first tier that asks for points below it. */
    public static final int DEEP_FROM = 3;

    /**
     * The numbers of the config.
     *
     * @param points             points of each step, in the order of {@link StyleStep}
     * @param pointsBelow        points a branch needs in its tiers below {@link #DEEP_FROM} before a deeper one opens
     * @param levelsPerPoint     levels of experience for each node given up
     * @param levelsPerVariation levels of experience for each other variation of a node he keeps
     */
    public record Tuning(List<Integer> points, int pointsBelow, int levelsPerPoint, int levelsPerVariation) {
        public Tuning {
            points = List.copyOf(points);
        }
    }

    /** Why no point goes into a node. */
    public enum Refusal {
        /** The skill has no code yet. */
        NOT_BUILT,
        /** Whoever runs the server has switched the skill off. */
        SWITCHED_OFF,
        /** A later step opens this tier. */
        STEP,
        /** Too few points in the lower tiers of its branch. */
        TOO_DEEP,
        /** The skill it makes stronger is missing. */
        NEEDS_ANOTHER,
        /** Every point is spent. */
        NO_POINT
    }

    /**
     * What lies between two choices.
     *
     * @param removed    nodes given up: each is one moved point
     * @param added      nodes that are new
     * @param variations nodes he keeps whose variation is another one now
     * @param levels     what it costs in levels of experience
     */
    public record Change(Set<SkillNode> removed, Set<SkillNode> added, Set<SkillNode> variations, int levels) {
        public boolean isNothing() {
            return this.removed.isEmpty() && this.added.isEmpty() && this.variations.isEmpty();
        }

        /** Is something taken back that was chosen before? Free points put to use are none. */
        public boolean isReshuffle() {
            return !this.removed.isEmpty() || !this.variations.isEmpty();
        }
    }

    /** All points a player has at this step, spent or not. */
    public static int points(StyleStep step, Tuning tuning) {
        return step.ordinal() < tuning.points().size() ? Math.max(0, tuning.points().get(step.ordinal())) : 0;
    }

    /** Below 0 only for a choice that does not fit its step. */
    public static int pointsLeft(SkillTree tree, StyleStep step, Tuning tuning) {
        return points(step, tuning) - tree.nodes().size();
    }

    /** The highest tier this step opens. */
    public static int tierOf(StyleStep step) {
        return Math.min(SkillNode.TIERS, step.ordinal() + 1);
    }

    /** The points of a branch that count for its deeper tiers. */
    public static int pointsBelow(SkillTree tree, TreeBranch branch) {
        return (int) tree.nodes().stream().filter(node -> node.branch() == branch && node.tier() < DEEP_FROM).count();
    }

    /**
     * Why this node may not be bought now; empty when it may, and for one he has already.
     *
     * @param isOn is this skill switched on at this server?
     */
    public static Optional<Refusal> refusal(SkillTree tree, SkillNode node, StyleStep step, Tuning tuning, Predicate<SkillNode> isOn) {
        if (tree.has(node)) {
            return Optional.empty();
        }
        Optional<Refusal> closed = closed(tree, node, step, tuning, isOn);
        return closed.isPresent() || pointsLeft(tree, step, tuning) > 0 ? closed : Optional.of(Refusal.NO_POINT);
    }

    /** The same for the place of the node in the tree alone, whether or not a point is left. */
    private static Optional<Refusal> closed(SkillTree tree, SkillNode node, StyleStep step, Tuning tuning, Predicate<SkillNode> isOn) {
        if (!node.isBuilt()) {
            return Optional.of(Refusal.NOT_BUILT);
        }
        if (!isOn.test(node)) {
            return Optional.of(Refusal.SWITCHED_OFF);
        }
        if (node.tier() > tierOf(step)) {
            return Optional.of(Refusal.STEP);
        }
        if (node.tier() >= DEEP_FROM && pointsBelow(tree, node.branch()) < tuning.pointsBelow()) {
            return Optional.of(Refusal.TOO_DEEP);
        }
        return node.needs().filter(first -> !tree.has(first)).map(first -> Refusal.NEEDS_ANOTHER);
    }

    /**
     * May a player at this step have exactly this choice? The order in which he took the nodes does not matter.
     *
     * @param before what he has now: a node or a variation he keeps from it stays allowed when the server has switched it off since,
     *               or nothing could be confirmed any more until he has given it up
     */
    public static boolean isAllowed(SkillTree before, SkillTree wanted, StyleStep step, Tuning tuning, Predicate<SkillNode> isOn,
                                    Predicate<SkillVariation> isVariationOn) {
        return pointsLeft(wanted, step, tuning) >= 0
            && wanted.nodes().stream().allMatch(node -> closed(wanted, node, step, tuning, one -> before.has(one) || isOn.test(one)).isEmpty())
            && wanted.variations().stream().allMatch(variation -> before.has(variation) || variation.isBuilt() && isVariationOn.test(variation));
    }

    /** What has to happen to come from one choice to the other, and what it costs. */
    public static Change change(SkillTree before, SkillTree after, Tuning tuning) {
        EnumSet<SkillNode> removed = EnumSet.noneOf(SkillNode.class);
        before.nodes().stream().filter(node -> !after.has(node)).forEach(removed::add);
        EnumSet<SkillNode> added = EnumSet.noneOf(SkillNode.class);
        after.nodes().stream().filter(node -> !before.has(node)).forEach(added::add);
        EnumSet<SkillNode> variations = EnumSet.noneOf(SkillNode.class);
        after.nodes().stream().filter(node -> before.has(node) && !before.variationOf(node).equals(after.variationOf(node))).forEach(variations::add);
        int levels = before.firstReshuffleUsed() ? removed.size() * tuning.levelsPerPoint() + variations.size() * tuning.levelsPerVariation() : 0;
        return new Change(removed, added, variations, levels);
    }

    /**
     * What is left of a choice at a lower step: the lowest tiers first, as far as the points go. For a player who is set back
     * by a command, since the ladder itself never goes down.
     */
    public static SkillTree fitted(SkillTree tree, StyleStep step, Tuning tuning) {
        SkillTree fits = new SkillTree(Set.of(), Set.of(), tree.vows(), tree.firstReshuffleUsed());
        for (SkillNode node : tree.nodes().stream().sorted(Comparator.comparingInt(SkillNode::tier)).toList()) {
            if (refusal(fits, node, step, tuning, one -> true).isEmpty()) {
                fits = fits.with(node);
            }
        }
        return new SkillTree(fits.nodes(), tree.variations(), tree.vows(), tree.firstReshuffleUsed());
    }
}
