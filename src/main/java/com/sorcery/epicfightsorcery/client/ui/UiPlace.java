package com.sorcery.epicfightsorcery.client.ui;

/**
 * Where an element of the interface stands while the player has not moved it. An element names
 * its usual place once, with {@link UiBuilder#place}; everything after that (the player's own
 * place, saving it, keeping it on the screen) is the same for all elements.
 * <p>
 * The size that comes in is the size the element is drawn at, so an element the player made
 * larger still ends where its usual place says.
 */
@FunctionalInterface
public interface UiPlace {

    /** The top left corner of an element, in GUI pixels. */
    record Corner(int left, int top) {}

    Corner on(UiSize screen, UiSize element);

    /** This far from the left and the top edge of the screen. */
    static UiPlace topLeft(int fromLeft, int fromTop) {
        return (screen, element) -> new Corner(fromLeft, fromTop);
    }

    /** This far from the right and the top edge of the screen. */
    static UiPlace topRight(int fromRight, int fromTop) {
        return (screen, element) -> new Corner(screen.width() - element.width() - fromRight, fromTop);
    }

    /** This far from the left and the bottom edge of the screen. */
    static UiPlace bottomLeft(int fromLeft, int fromBottom) {
        return (screen, element) -> new Corner(fromLeft, screen.height() - element.height() - fromBottom);
    }

    /** This far from the right and the bottom edge of the screen. */
    static UiPlace bottomRight(int fromRight, int fromBottom) {
        return (screen, element) -> new Corner(
            screen.width() - element.width() - fromRight, screen.height() - element.height() - fromBottom);
    }

    /**
     * In the middle of the screen's width. Its own middle is at this share of the screen's height:
     * 0 is the top edge, 0.5 the crosshair, 1 the bottom edge.
     */
    static UiPlace middle(float heightShare) {
        return (screen, element) -> new Corner((screen.width() - element.width()) / 2,
            Math.round(screen.height() * heightShare - element.height() / 2.0F));
    }
}
