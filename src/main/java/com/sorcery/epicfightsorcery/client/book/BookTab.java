package com.sorcery.epicfightsorcery.client.book;

import java.util.Optional;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.EnergyBackdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.FeatsBackdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.PathBackdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.StyleBackdrop;
import net.minecraft.resources.ResourceLocation;

/**
 * The four tabs of the book, left to right (design doc section 11; Style since December 2026).
 * <p>
 * There is no Technique tab while no player can have an innate technique: {@link GhostTab} stands in
 * its place.
 */
public enum BookTab {

    PATH("path", new PathBackdrop()),
    CE("ce", new EnergyBackdrop()),
    /** Divergent Fist and its steps. */
    STYLE("style", new StyleBackdrop()),
    FEATS("feats", new FeatsBackdrop());

    private final String id;
    private final ResourceLocation sprite;
    private final Backdrop backdrop;

    BookTab(String id, Backdrop backdrop) {
        this.id = id;
        this.backdrop = backdrop;
        // A GUI sprite id is the file's path under textures/gui/sprites/, without ".png".
        this.sprite = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "book/tab_" + id);
    }

    /** The tab's picture. The Style tab has none yet and shows {@link PixelIcon#STEPS}. */
    public Optional<ResourceLocation> sprite() {
        return this == STYLE ? Optional.empty() : Optional.of(this.sprite);
    }

    /** The moving picture behind the tab's page. */
    Backdrop backdrop() {
        return this.backdrop;
    }

    public String titleKey() {
        return "book.epicfight_sorcery.tab." + this.id;
    }

    /** One line that says what the tab is for. It shows under the title when the mouse rests on the tab. */
    public String hintKey() {
        return this.titleKey() + ".hint";
    }
}
