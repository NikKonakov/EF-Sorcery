package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookState;
import com.sorcery.epicfightsorcery.client.book.backdrop.StarTrail;
import com.sorcery.epicfightsorcery.client.book.window.StrikeEdge;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.data.FightingStyle;

/**
 * The Style page and the window where a style is chosen are in the colour of the style (the author's wish of Dec 25): the
 * frame, its lines and buttons, and the trail of stars in the galaxy.
 */
enum StyleLook {

    /** Before the first choice: dark red with a violet galaxy. */
    UNCHOSEN(BookTab.STYLE.look(), StarTrail.VIOLET),
    BASE(page(UiAccent.BASE, 0, "base"), StarTrail.BLUE),
    /** Red is the Brawler's colour, and the frame already has it. */
    BRAWLER(BookTab.STYLE.look(), StarTrail.RED),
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
            case STEP_IN -> BRAWLER;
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
