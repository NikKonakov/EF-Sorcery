package com.sorcery.epicfightsorcery.client.book;

import java.util.function.Function;
import java.util.function.Supplier;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.EnergyBackdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.FeatsBackdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.PathBackdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.StyleBackdrop;
import com.sorcery.epicfightsorcery.client.book.window.EmberEdge;
import com.sorcery.epicfightsorcery.client.book.window.FireEdge;
import com.sorcery.epicfightsorcery.client.book.window.FrameShape;
import com.sorcery.epicfightsorcery.client.book.window.LivingEdge;
import com.sorcery.epicfightsorcery.client.book.window.MoonEdge;
import com.sorcery.epicfightsorcery.client.book.window.StrikeEdge;
import com.sorcery.epicfightsorcery.client.book.window.WindowArea;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import net.minecraft.resources.ResourceLocation;

/**
 * The four tabs of the book, left to right (design doc section 11; Style since December 2026).
 * <p>
 * There is no Technique tab while no player can have an innate technique: {@link GhostTab} stands in
 * its place.
 */
public enum BookTab {

    PATH("path", new PathBackdrop(), UiAccent.MOON, "textures/gui/book/window_path.png",
            shape -> new MoonEdge(UiAccent.MOON)),
    CE("ce", new EnergyBackdrop(), UiAccent.ENERGY, "textures/gui/book/window_ce.png",
            shape -> new FireEdge(UiAccent.ENERGY, shape.get(), WindowArea.PAGE_X + GhostTab.left())),
    /** Divergent Fist and its steps. */
    STYLE("style", new StyleBackdrop(), UiAccent.STRIKE, "textures/gui/book/window_style.png",
            shape -> new StrikeEdge(UiAccent.STRIKE, shape.get(), GhostTab::calm)),
    /** The Trials page. It was called Feats at first; the files and texts still have that id. */
    FEATS("feats", new FeatsBackdrop(), UiAccent.DEEDS, "textures/gui/book/window_feats.png",
            shape -> new EmberEdge(UiAccent.DEEDS, shape.get(), WindowArea.PAGE_X + GhostTab.left(), TrialsView::lightAt));

    /** How many there are, for whoever needs only the number and not the tabs' pictures. A new tab counts here too. */
    static final int COUNT = 4;

    private final String id;
    private final ResourceLocation sprite;
    private final Backdrop backdrop;
    private final UiAccent accent;
    private final BookWindow window;

    BookTab(String id, Backdrop backdrop, UiAccent accent, String windowFile, Function<Supplier<FrameShape>, LivingEdge> edge) {
        this.id = id;
        this.backdrop = backdrop;
        this.accent = accent;
        this.window = new BookWindow(windowFile, this.ordinal(), edge);
        // A GUI sprite id is the file's path under textures/gui/sprites/, without ".png".
        this.sprite = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "book/tab_" + id);
    }

    /** The tab's picture: a paper charm with the tab's sign in ink. */
    public ResourceLocation sprite() {
        return this.sprite;
    }

    /** The moving picture behind the tab's page. */
    Backdrop backdrop() {
        return this.backdrop;
    }

    /** The colour of the tab's page. Whatever a page draws in its own colour takes it from here. */
    UiAccent accent() {
        return this.accent;
    }

    /** The frame around the tab's page. */
    BookWindow window() {
        return this.window;
    }

    public String titleKey() {
        return "book.epicfight_sorcery.tab." + this.id;
    }

    /** One line that says what the tab is for. It shows under the title when the mouse rests on the tab. */
    public String hintKey() {
        return this.titleKey() + ".hint";
    }
}
