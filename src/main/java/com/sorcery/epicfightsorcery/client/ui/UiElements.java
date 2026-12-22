package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Every element of the mod's interface, in one list. {@link UiBuilder#register} fills it while
 * the game starts; the arranging screen and the layers of the HUD are made from it.
 */
public final class UiElements {
    private UiElements() {}

    /** The player's elements first, then the test parts; by id within each, so the order is the same at every start. */
    private static final Comparator<UiElement> ORDER =
        Comparator.comparing(UiElement::isTestPart).thenComparing(UiElement::id);

    private static final List<UiElement> ALL = new ArrayList<>();

    static void add(UiElement element) {
        for (UiElement other : ALL) {
            if (other.id().equals(element.id())) {
                throw new IllegalStateException("there is already an interface element \"" + element.id() + "\"");
            }
        }
        ALL.add(element);
        ALL.sort(ORDER);
    }

    /** All of them, also the test parts while debug mode is off. */
    public static List<UiElement> all() {
        return List.copyOf(ALL);
    }

    /** The ones the arranging screen shows right now. */
    public static List<UiElement> listed() {
        return ALL.stream().filter(UiElement::isListed).toList();
    }
}
