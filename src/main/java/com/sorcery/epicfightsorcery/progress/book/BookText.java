package com.sorcery.epicfightsorcery.progress.book;

import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.TechniqueStage;

/**
 * The lang keys of the texts for a path, a CE step, a fighting style and a technique stage. The
 * book shows the first three; the line above the hotbar names the stage. A
 * stage's description is on no page since the Style tab took the place of the old ladder. The
 * keys of a style step are in {@link BookStep}.
 * <p>
 * The four enums live in the {@code data} package and know nothing about the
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

    /** For example "book.epicfight_sorcery.fighting_style.todo". The book names a fighting style only with this. */
    public static String nameKey(FightingStyle style) {
        return "book.epicfight_sorcery.fighting_style." + style.id();
    }

    /** How the style fights, for the window where a style is chosen. */
    public static String descriptionKey(FightingStyle style) {
        return nameKey(style) + ".desc";
    }

    /** Which enemies the style is good against, in the same window. */
    public static String againstKey(FightingStyle style) {
        return nameKey(style) + ".against";
    }

    /** Which enemies the style is weak against, on the page that tells the four apart. */
    public static String weakKey(FightingStyle style) {
        return nameKey(style) + ".weak";
    }

    /**
     * The name of a deed on the Trials page, for example "feat.epicfight_sorcery.cursed_meal". What to do
     * for it stands under the same key with ".desc" at the end. The toast at the end of a feat uses the
     * same key ({@code progress/feat/Feat.nameKey}), so a deed has one name.
     */
    static String deedKey(String id) {
        return "feat.epicfight_sorcery." + id;
    }

    /** The deed that opens a step of the style. What the player is told then names the step itself ({@code combat/fist/StyleLadder}). */
    static String deedKey(BookStep step) {
        return deedKey("style_step_" + step.id());
    }

    /** The deed that opens a step of cursed energy: its feat, which has the step's own id. */
    static String deedKey(CeStep step) {
        return deedKey(step.id());
    }

    /** @param id of a skill of cursed energy, {@code energy/skills/EnergySkill.id} */
    public static String skillKey(String id) {
        return "book.epicfight_sorcery.energy_skill." + id;
    }

    /** What sets a skill of cursed energy off. */
    public static String skillHowKey(String id) {
        return skillKey(id) + ".how";
    }

    private BookText() {
    }
}
