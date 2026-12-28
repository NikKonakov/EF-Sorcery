package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.client.book.backdrop.StarTrail;
import com.sorcery.epicfightsorcery.client.book.window.StrikeEdge;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.progress.book.BookState;

/**
 * The Style page and the window where a style is chosen are in the colour of the style: the
 * frame, its lines and buttons, and the trail of stars in the galaxy.
 */
enum StyleLook {

    /** Before the first choice: dark red with a violet galaxy. */
    UNCHOSEN(BookTab.STYLE.look(), StarTrail.VIOLET),
    BASE(page(UiAccent.BASE, 0, "base"), StarTrail.BLUE),
    /** The frame of the tab in the Brawler's colour. */
    BRAWLER(PageLook.raspberry(BookTab.STYLE.ordinal(), "textures/gui/book/window_style.png", shape -> new StrikeEdge(UiAccent.BRAWLER, shape.get())), StarTrail.RASPBERRY),
    /** As it was before, for {@link BrawlerColour#RED}. */
    RED_BRAWLER(BookTab.STYLE.look(), StarTrail.RED),
    POWERHOUSE(page(UiAccent.POWERHOUSE, 1, "powerhouse"), StarTrail.AMBER),
    TRICKSTER(page(UiAccent.TRICKSTER, 2, "trickster"), StarTrail.MINT);

    private final PageLook page;
    private final StarTrail trail;

    StyleLook(PageLook page, StarTrail trail) {
        this.page = page;
        this.trail = trail;
    }

    /** @param place its place among the rows of the styles, which come after those of the tabs */
    private static PageLook page(UiAccent accent, int place, String name) {
        return PageLook.of(accent, BookTab.COUNT + place, "textures/gui/book/window_style_" + name + ".png", shape -> new StrikeEdge(accent, shape.get()));
    }

    PageLook page() {
        return this.page;
    }

    UiAccent accent() {
        return this.page.accent();
    }

    StarTrail trail() {
        return this.trail;
    }

    static StyleLook of(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> BASE;
            case STEP_IN -> BrawlerColour.RED.isOn() ? RED_BRAWLER : BRAWLER;
            case BRACED -> POWERHOUSE;
            case FOLDING -> TRICKSTER;
        };
    }

    /** The one of the Style page. A command can give a style without the choice in the book. */
    static StyleLook of(BookState book) {
        boolean hasOne = book.style().chosen() || book.fightingStyle() != FightingStyle.DEFAULT;
        return book.isSorcerer() && hasOne ? of(book.fightingStyle()) : UNCHOSEN;
    }
}
