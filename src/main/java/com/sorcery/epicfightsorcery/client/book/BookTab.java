package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.resources.ResourceLocation;

/** The four tabs of the book, left to right (design doc section 11). */
public enum BookTab {

    PATH("path"),
    CE("ce"),
    TECHNIQUE("technique"),
    FEATS("feats");

    private final String id;
    private final ResourceLocation sprite;

    BookTab(String id) {
        this.id = id;
        // A GUI sprite id is the file's path under textures/gui/sprites/, without ".png".
        this.sprite = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "book/tab_" + id);
    }

    public ResourceLocation sprite() {
        return this.sprite;
    }

    public String titleKey() {
        return "book.epicfight_sorcery.tab." + this.id;
    }
}
