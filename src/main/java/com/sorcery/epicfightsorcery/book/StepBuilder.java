package com.sorcery.epicfightsorcery.book;

/**
 * Describes a step of the style ladder in one readable line:
 * <pre>
 * StepBuilder.step("rhythm").goal("clean_series").build()
 * StepBuilder.step("rhythm").goal("clean_series").secret().build()
 * </pre>
 * The words themselves are in {@code en_us.json}, under {@code style_step.<id>} and
 * {@code style_goal.<goal id>}.
 */
public final class StepBuilder {

    private final String id;
    private final boolean nameless;
    private String goalId = "";
    private boolean secretGoal;

    private StepBuilder(String id, boolean nameless) {
        this.id = id;
        this.nameless = nameless;
    }

    /** A step with a name. */
    public static StepBuilder step(String id) {
        return new StepBuilder(id, false);
    }

    /** The ??? line: the book shows neither its name nor its goal, and no player can earn it. */
    public static StepBuilder nameless() {
        return new StepBuilder("nameless", true).secret();
    }

    /** What the player has to do to earn the step. */
    public StepBuilder goal(String goalId) {
        this.goalId = goalId;
        return this;
    }

    /**
     * Keeps the goal secret: the book shows question marks in its place, also when it is the
     * player's next goal, and turns them into words only after the player has done it.
     */
    public StepBuilder secret() {
        this.secretGoal = true;
        return this;
    }

    public BookStep build() {
        return new BookStep(this.id, this.goalId, this.secretGoal, this.nameless);
    }
}
