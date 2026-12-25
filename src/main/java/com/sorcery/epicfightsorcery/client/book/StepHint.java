package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.StepNode;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/** What the hint on the cursor says about a step or a goal, on every page that has them. */
final class StepHint {

    /** A page can add lines of its own below. */
    static HintBox of(Font font, UiAccent accent, StepNode node) {
        HintBox hint = new HintBox(font, accent);
        if (node.nameHidden()) {
            hint.add(LivingMarks.line(font, LivingMarks.IN_A_NAME, LivingMarks.FIRST_OF_HINT_NAME), 0);
        } else {
            hint.add(Component.translatable(node.nameKey()), colorOf(node.state()), 0);
        }
        if (node.descriptionKey() != null) {
            hint.add(Component.translatable(node.descriptionKey()), BookColors.TEXT, HintBox.GAP);
        }
        switch (node.goalView()) {
            case NONE -> {
            }
            case COUNTED -> addCountedGoal(font, hint, node);
            case WORDS -> hint.add(Component.translatable(node.goalKey()), BookColors.TEXT_DIM, HintBox.GAP);
            case MARKS -> hint.add(LivingMarks.line(font, LivingMarks.IN_A_GOAL, LivingMarks.FIRST_OF_HINT_GOAL), 0);
        }
        if (node.showsMinutes()) {
            hint.add(Component.translatable("book.epicfight_sorcery.style.minutes",
                    node.minutes(), node.minutesGoal()), BookColors.TEXT_DIM, HintBox.GAP);
        }
        return hint;
    }

    /** "Kills by the second impact: 0 of 5". A goal too long for one line gets its count on a line of its own. */
    private static void addCountedGoal(Font font, HintBox hint, StepNode node) {
        Component words = Component.translatable(node.goalKey());
        Component count = countOf(node);
        Component both = Component.translatable("book.epicfight_sorcery.style.goal_and_count", words, count);
        if (font.width(both) <= HintBox.TEXT_WIDTH) {
            hint.add(both, BookColors.TEXT, HintBox.GAP);
        } else {
            hint.add(words, BookColors.TEXT, HintBox.GAP);
            hint.add(count, BookColors.TEXT, 0);
        }
    }

    /** "3 of 5". */
    static Component countOf(StepNode node) {
        return Component.translatable("book.epicfight_sorcery.style.count", node.count(), node.goal());
    }

    static int colorOf(StepNode.State state) {
        return switch (state) {
            case EARNED -> BookColors.GREEN;
            case NEXT -> BookColors.GOLD;
            case LOCKED -> BookColors.TEXT_DIM;
        };
    }

    private StepHint() {
    }
}
