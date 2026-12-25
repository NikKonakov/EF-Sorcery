package com.sorcery.epicfightsorcery.book;

import java.util.ArrayList;
import java.util.List;

import com.sorcery.epicfightsorcery.book.StepNode.GoalView;
import com.sorcery.epicfightsorcery.book.StepNode.State;
import com.sorcery.epicfightsorcery.data.CeStep;

/**
 * Decides what a player sees on the Trials page, in plain Java: a tree of deeds that says what to do
 * next. It grows from the awakening into three branches, and in each branch only the next deed is told.
 * <p>
 * A deed is named after what the player does. What it opens has a name of its own and a place on
 * another page. So the deeds of two branches are not listed here: they are the goals of
 * {@link StylePage#LADDER} and of {@link EnergyPage#BUILT}, with their state and their counts. A step
 * that is added there comes to this page by itself and needs only the texts of its deed
 * ({@link BookText#deedKey}).
 *
 * @param nodes    the tree; a node stands after the one it grows from
 * @param done     how many deeds are done
 * @param total    how many deeds this version has for this player
 * @param nearest  the place of the next deed that is closest to done, or -1 when none is left
 * @param trunk    how much of the trunk is done, 0 to 1
 * @param fists    how much of the branch on the left is done, 0 to 1
 * @param defense  how much of the branch on the right is done, 0 to 1
 */
public record TrialsPage(List<TreeNode> nodes, int done, int total, int nearest, double trunk, double fists,
                         double defense) {

    private static final String BRANCH = "book.epicfight_sorcery.trials.branch.";
    private static final String STYLE_PAGE = "book.epicfight_sorcery.tab.style";
    private static final String ENERGY_PAGE = "book.epicfight_sorcery.tab.ce";

    /** The deeds of the trunk: how a player becomes a Sorcerer. The last one is no deed but a choice in this book. */
    static final String CURSED_MEAL = "cursed_meal";
    static final String BACK_FROM_THE_BRINK = "back_from_the_brink";
    static final String CHOSEN_PATH = "chosen_path";

    /** Places for the Nether, the ancient city and the End. Nothing is behind them in this version. */
    private static final int WORLD = 3;

    public static TrialsPage of(BookState player) {
        List<TreeNode> trunk = trunk(player);
        int fork = trunk.size() - 1;
        List<TreeNode> nodes = new ArrayList<>(trunk);

        List<TreeNode> fists = fists(player, fork, nodes.size());
        nodes.addAll(fists);
        for (int i = 0; i < WORLD; i++) {
            nodes.add(beyond(i == 0 ? fork : nodes.size() - 1, i == 0 ? BRANCH + "world" : null));
        }
        List<TreeNode> defense = defense(player, fork, nodes.size());
        nodes.addAll(defense);
        // The branch goes on in a later version.
        nodes.add(beyond(nodes.size() - 1, null));

        return new TrialsPage(List.copyOf(nodes),
                (int) nodes.stream().filter(node -> isDeed(node) && isDone(node)).count(),
                (int) nodes.stream().filter(TrialsPage::isDeed).count(),
                nearest(nodes), share(trunk), share(fists), share(defense));
    }

    public boolean allDone() {
        return this.done == this.total;
    }

    // ------------------------------------------------------------------ The three parts with deeds

    private static List<TreeNode> trunk(BookState player) {
        if (player.isSorcerer() && !player.relicEaten()) {
            // This player chose the path in the book. A Sorcerer cannot eat a relic, so there is nothing left to do.
            return List.of(node(-1, State.EARNED, GoalView.WORDS, CHOSEN_PATH, null, null));
        }
        // A Human who ate the relic and then chose Sorcerer in the book shows the second deed as done:
        // the saved data does not tell the two ways apart.
        TreeNode meal = node(-1, player.relicEaten() ? State.EARNED : State.NEXT, GoalView.WORDS, CURSED_MEAL, null, null);
        State brink = player.isSorcerer() ? State.EARNED : player.relicEaten() ? State.NEXT : State.LOCKED;
        TreeNode awakening = node(0, brink, brink == State.LOCKED ? GoalView.MARKS : GoalView.WORDS, BACK_FROM_THE_BRINK,
                BookText.nameKey(CeStep.REINFORCEMENT), ENERGY_PAGE);
        return List.of(meal, awakening);
    }

    /** One deed for each step of the style that has a goal. */
    private static List<TreeNode> fists(BookState player, int fork, int place) {
        List<StepNode> steps = StylePage.nodes(player.style());
        List<TreeNode> branch = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            BookStep step = StylePage.LADDER.get(i);
            if (step.hasGoal()) {
                branch.add(deed(player, steps.get(i), branch.isEmpty() ? fork : place + branch.size() - 1,
                        branch.isEmpty() ? BRANCH + "fists" : null, BookText.deedKey(step), step.nameKey(), STYLE_PAGE));
            }
        }
        return branch;
    }

    /** One deed for each step of cursed energy after the first one, which comes with the awakening. */
    private static List<TreeNode> defense(BookState player, int fork, int place) {
        List<StepNode> steps = EnergyPage.nodes(player.ceSteps());
        List<TreeNode> branch = new ArrayList<>();
        for (int i = 1; i < EnergyPage.BUILT.size(); i++) {
            CeStep step = EnergyPage.BUILT.get(i);
            branch.add(deed(player, steps.get(i), branch.isEmpty() ? fork : place + branch.size() - 1,
                    branch.isEmpty() ? BRANCH + "defense" : null, BookText.deedKey(step), BookText.nameKey(step), ENERGY_PAGE));
        }
        return branch;
    }

    // ------------------------------------------------------------------ Nodes

    /** The deed that opens a step of another page. It stands where the step stands, and has its count. */
    private static TreeNode deed(BookState player, StepNode opens, int parent, String branch, String nameKey,
                                 String opensName, String page) {
        // A Human has done none of them, and none is next: the awakening comes first.
        State state = player.isSorcerer() ? opens.state() : State.LOCKED;
        GoalView view = switch (state) {
            case EARNED -> GoalView.WORDS;
            case NEXT, LOCKED -> player.isSorcerer() ? opens.goalView() : GoalView.MARKS;
        };
        // The name of a deed says what to do. So it is hidden as long as the goal is.
        boolean told = view != GoalView.MARKS;
        boolean next = state == State.NEXT;
        StepNode step = new StepNode(parent, state, told ? nameKey : null, null, view, told ? nameKey + ".desc" : null,
                next ? opens.count() : 0, next ? opens.goal() : 0, next ? opens.minutes() : 0, next ? opens.minutesGoal() : 0);
        return new TreeNode(step, branch, told ? opensName : null, told ? page : null, false);
    }

    /** A deed of the trunk. */
    private static TreeNode node(int parent, State state, GoalView view, String id, String opensName, String page) {
        boolean told = view != GoalView.MARKS;
        String key = BookText.deedKey(id);
        return new TreeNode(new StepNode(parent, state, told ? key : null, null, view, told ? key + ".desc" : null,
                0, 0, 0, 0), null, told ? opensName : null, told ? page : null, false);
    }

    private static TreeNode beyond(int parent, String branch) {
        return new TreeNode(new StepNode(parent, State.LOCKED, null, null, GoalView.MARKS, null, 0, 0, 0, 0),
                branch, null, null, true);
    }

    // ------------------------------------------------------------------ Counting

    private static boolean isDone(TreeNode node) {
        return node.step().state() == State.EARNED;
    }

    private static boolean isDeed(TreeNode node) {
        return !node.beyond() && !BookText.deedKey(CHOSEN_PATH).equals(node.step().nameKey());
    }

    private static double share(List<TreeNode> part) {
        return part.isEmpty() ? 0.0 : part.stream().filter(TrialsPage::isDone).count() / (double) part.size();
    }

    /** The furthest of the next deeds. With equal progress the first one, so a new Sorcerer starts with the fists. */
    private static int nearest(List<TreeNode> nodes) {
        int best = -1;
        for (int i = 0; i < nodes.size(); i++) {
            TreeNode node = nodes.get(i);
            if (node.step().state() == State.NEXT && (best < 0 || node.share() > nodes.get(best).share())) {
                best = i;
            }
        }
        return best;
    }
}
