package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.client.book.window.FrameShape;
import com.sorcery.epicfightsorcery.client.book.window.LivingEdge;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;

/**
 * The colour of an open page: its accent, and the frame around it. Every tab has one ({@link BookTab#look}); the Style page
 * changes it with the player's fighting style ({@link StyleLook}).
 *
 * @param accent whatever a page draws in its own colour takes it from here
 * @param window the frame
 * @param row    its row on the sheets: the frame's eye and the tabs are there once in each colour
 */
record PageLook(UiAccent accent, BookWindow window, int row) {

    /** Rows on those sheets: the four tabs in their order, then the styles that have a colour of their own. */
    static final int ROWS = BookTab.COUNT + 3;

    /** @param edge see {@link BookWindow} */
    static PageLook of(UiAccent accent, int row, String windowFile, Function<Supplier<FrameShape>, LivingEdge> edge) {
        return new PageLook(accent, new BookWindow(windowFile, row, edge, false), row);
    }

    /** The Brawler's: a red frame and a red row, drawn in his colour ({@link BrawlerColour}). */
    static PageLook raspberry(int row, String windowFile, Function<Supplier<FrameShape>, LivingEdge> edge) {
        return new PageLook(UiAccent.BRAWLER, new BookWindow(windowFile, row, edge, true), row);
    }

    /** One of the sheets with a row for each colour, as this page draws it. */
    ResourceLocation sheet(ResourceLocation file) {
        return this.accent == UiAccent.BRAWLER ? BrawlerColour.raspberry(file) : file;
    }
}
