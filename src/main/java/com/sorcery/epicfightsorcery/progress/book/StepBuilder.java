package com.sorcery.epicfightsorcery.progress.book;

/**
 * Describes a step of the style in one readable line:
 * <pre>
 * StepBuilder.step("rhythm").after("echo").goal("special_kills").build()
 * StepBuilder.step("rhythm").after("echo").goal("special_kills").secret().build()
 * </pre>
 * {@link #after} is the line of the diagram that leads to the step. Two steps after the same one
 * make a fork; how many the page has room for is said in {@code client/book/SpiralTree}. Before the first real fork is added,
 * {@link StyleProgress} must learn to hold progress for each step: today it is one number.
 * <p>
 * The words themselves are in {@code en_us.json}, under {@code style_step.<id>} and
 * {@code style_goal.<goal id>}.
 */
public final class StepBuilder {

    private final String id;
    private final boolean nameless;
    private String after = "";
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

    /** A ??? step: until the player has it, the book shows neither its name nor that there is a way to it. */
    public static StepBuilder nameless(String id) {
        return new StepBuilder(id, true).secret();
    }

    /** The step that has to be earned first. Without it the step is the start of the diagram. */
    public StepBuilder after(String id) {
        this.after = id;
        return this;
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
        return new BookStep(this.id, this.after, this.goalId, this.secretGoal, this.nameless);
    }
}
