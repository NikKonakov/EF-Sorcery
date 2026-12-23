package com.sorcery.epicfightsorcery.client.ui;

import java.util.function.Function;
import net.minecraft.network.chat.Component;

/**
 * One way an element can be drawn. An element made with {@link UiBuilder#look} has several, and
 * the player goes through them with two arrows on the arranging screen (the author's request of
 * 2026-12-23: he liked every new look of the energy display and wants to switch between them).
 * <p>
 * The looks of an element share its place, its size in percent and when it is shown. Each has its
 * own designed size and its own drawing.
 *
 * @param id           a word of the places file; the player's choice is saved as this word
 * @param nameKey      the key of its name in en_us.json
 * @param designedSize how large it is designed on a screen, as in {@link UiBuilder#size}
 * @param painter      how it is drawn
 */
record UiLook(String id, String nameKey, Function<UiSize, UiSize> designedSize, UiBuilder.Painter painter) {

    Component name() {
        return Component.translatable(this.nameKey);
    }
}
