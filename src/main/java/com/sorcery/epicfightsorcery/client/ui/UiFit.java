package com.sorcery.epicfightsorcery.client.ui;

/**
 * How large an element's content is on a screen: its designed size and the size it is drawn at
 * (1 = as designed). Two numbers in one answer, because for the test panel the one depends on
 * the other: drawn smaller, it has room for more lines and needs fewer columns.
 */
public record UiFit(UiSize designed, float size) {

    /** The room the content takes on the screen, in GUI pixels. */
    UiSize drawn() {
        return new UiSize(HudSpots.scaled(this.designed.width(), this.size), HudSpots.scaled(this.designed.height(), this.size));
    }
}
