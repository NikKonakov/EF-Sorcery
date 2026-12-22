package com.sorcery.epicfightsorcery.book;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.TechniqueStage;

/**
 * The lang keys of the texts for a path, a CE step and a technique stage. The
 * book shows the first two; the line above the hotbar names the stage. A
 * stage's description is on no page since the Style tab took the place of the old ladder. The
 * keys of a style step are in {@link BookStep}.
 * <p>
 * The three enums live in the {@code data} package and know nothing about the
 * book, so the key names are built here. Every key is in
 * {@code assets/epicfight_sorcery/lang/en_us.json}; {@code BookLangTest}
 * fails if one is missing.
 */
public final class BookText {

    /** For example "book.epicfight_sorcery.path.sorcerer". */
    public static String nameKey(SorceryPath path) {
        return "book.epicfight_sorcery.path." + path.id();
    }

    public static String descriptionKey(SorceryPath path) {
        return nameKey(path) + ".desc";
    }

    /** For example "book.epicfight_sorcery.ce_step.ce_guard". */
    public static String nameKey(CeStep step) {
        return "book.epicfight_sorcery.ce_step." + step.id();
    }

    public static String descriptionKey(CeStep step) {
        return nameKey(step) + ".desc";
    }

    /** What a player has to do for a step that is not open yet. Only the steps on the page have this text. */
    public static String goalKey(CeStep step) {
        return nameKey(step) + ".goal";
    }

    /** For example "book.epicfight_sorcery.stage.spark". */
    public static String nameKey(TechniqueStage stage) {
        return "book.epicfight_sorcery.stage." + stage.id();
    }

    public static String descriptionKey(TechniqueStage stage) {
        return nameKey(stage) + ".desc";
    }

    private BookText() {
    }
}
