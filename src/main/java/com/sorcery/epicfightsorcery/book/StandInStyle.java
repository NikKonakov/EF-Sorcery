package com.sorcery.epicfightsorcery.book;

import java.util.List;

/**
 * STAND-IN: made-up progress for the Style tab, until the four steps exist (block 2 of
 * {@code docs/plans/divergent-fist-v0.1.md}).
 * <p>
 * It is here so that the tab can be opened and looked at in every state: a click on the Style tab
 * while it is open goes to the next one. Nothing in it is real, saved or sent.
 * <p>
 * <b>To plug in the real values:</b> in {@link BookState#fromView} replace {@link #progress()} by a
 * {@link StyleProgress} built from the view, then delete this class. The compiler names the other
 * places that go with it: the click and the "Preview" line in {@code SorceryBookScreen}, and
 * {@code ClientBookState.refresh}. The text {@code book.epicfight_sorcery.style.preview} goes too.
 */
public final class StandInStyle {

    /** What the clicks walk through: the count grows, the padlocks open one by one, then every goal in words. */
    static final List<StyleProgress> STATES = List.of(
            new StyleProgress(0, 0, 5, 0, 60, false),
            new StyleProgress(0, 1, 5, 3, 60, false),
            new StyleProgress(0, 4, 5, 12, 60, false),
            new StyleProgress(1, 0, 6, 0, 60, false),
            new StyleProgress(2, 0, 1, 0, 60, false),
            new StyleProgress(3, 0, 0, 0, 0, false),
            new StyleProgress(0, 0, 5, 0, 60, true));

    private static int shown;

    public static StyleProgress progress() {
        return STATES.get(shown);
    }

    /** Goes to the next state; after the last one, back to the first. */
    public static void next() {
        shown = (shown + 1) % STATES.size();
    }

    /** For the line under the page: 1 for the first state. */
    public static int number() {
        return shown + 1;
    }

    public static int count() {
        return STATES.size();
    }

    private StandInStyle() {
    }
}
