package com.sorcery.epicfightsorcery.data;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * What a client knows about one player: a read-only copy of the parts of {@link SorceryData}
 * that a client has to draw (roadmap step 1.3).
 * <p>
 * The server builds it with {@link SorceryData#toView} and sends it; the client only stores and
 * reads it. Hidden values (Flow, Spark, combat time) are not in here on purpose, so a modified
 * client cannot read them.
 *
 * @param path           the player's path
 * @param cursedEnergy   the cursed energy the player holds
 * @param focus         the Focus charge, 0 to 1 (the HUD bar)
 * @param techniqueStage the stage on the old technique ladder; the fists no longer read it
 * @param divergentFist  true when the player's bare hands use the Divergent Fist moveset
 * @param fightingStyle  the fighting style of those bare hands; clients need it for every player
 *                       they see, because it decides which moves Epic Fight shows
 * @param styleStep      the step on the style ladder (Lag, Echo, Rhythm, Mastery)
 * @param progress       only for your own player: CE steps, feats, the relic flag, the path
 *                       choice flag and the "unseen progress" flag. Empty for other players.
 */
public record SorceryView(SorceryPath path, float cursedEnergy, float focus, TechniqueStage techniqueStage,
                          boolean divergentFist, FightingStyle fightingStyle, StyleStep styleStep,
                          Optional<Progress> progress) {

    /** The view of a player nothing is known about yet: a plain Human. */
    public static final SorceryView DEFAULT =
        new SorceryView(SorceryPath.HUMAN, 0.0F, 0.0F, TechniqueStage.NONE, false, FightingStyle.DEFAULT, StyleStep.LAG,
            Optional.empty());

    /** A view at the first step of the style ladder, for code and tests that do not care about the ladder. */
    public SorceryView(SorceryPath path, float cursedEnergy, float focus, TechniqueStage techniqueStage,
                       boolean divergentFist, FightingStyle fightingStyle, Optional<Progress> progress) {
        this(path, cursedEnergy, focus, techniqueStage, divergentFist, fightingStyle, StyleStep.LAG, progress);
    }

    /**
     * The numbers of the style ladder that the player's own client gets. They are the numbers
     * of the next goal only: what the steps after it ask for is not in here, so a client cannot
     * read ahead (plan decision 4.9).
     *
     * @param count             how much of the next step's goal is done
     * @param goal              how much it asks for; 0 when there is no next step
     * @param combatMinutes     whole minutes of real combat at the step the player is on
     * @param combatMinutesGoal how many such minutes also open the next step
     * @param showAll           true lets the book show the words of every goal at once, for testing
     */
    public record Style(int count, int goal, int combatMinutes, int combatMinutesGoal, boolean showAll) {
        /** Nothing known: no count and no goal. */
        public static final Style NONE = new Style(0, 0, 0, 0, false);
    }

    /**
     * The part of the view that only the player's own client receives. The book screen reads it.
     *
     * @param ceSteps    the unlocked CE steps
     * @param feats      the feats done, oldest first
     * @param relicEaten true once the player has eaten a Cursed Relic
     * @param pathChosen true once the player has used the book's one-time path choice
     * @param unseenProgress true while the book has progress the player has not looked at (the "!" icon)
     * @param awakeningUnseen true from the awakening until the book is opened, which then shows it once
     * @param style      the numbers of the style ladder's next goal
     */
    public record Progress(Set<CeStep> ceSteps, Set<ResourceLocation> feats, boolean relicEaten, boolean pathChosen,
                           boolean unseenProgress, boolean awakeningUnseen, Style style) {

        /** Progress with no numbers of the style ladder, for code and tests that do not care about it. */
        public Progress(Set<CeStep> ceSteps, Set<ResourceLocation> feats, boolean relicEaten, boolean pathChosen,
                        boolean unseenProgress) {
            this(ceSteps, feats, relicEaten, pathChosen, unseenProgress, false, Style.NONE);
        }
        /** Copies both sets, so a later change to the server data cannot change a view that was already built. */
        public Progress {
            style = style == null ? Style.NONE : style;
            ceSteps = copyOfSteps(ceSteps);
            feats = Collections.unmodifiableSet(new LinkedHashSet<>(feats));
        }

        private static Set<CeStep> copyOfSteps(Set<CeStep> steps) {
            // EnumSet.copyOf fails on an empty list, so start empty and add.
            EnumSet<CeStep> copy = EnumSet.noneOf(CeStep.class);
            copy.addAll(steps);
            return Collections.unmodifiableSet(copy);
        }
    }

    public boolean isSorcerer() {
        return path == SorceryPath.SORCERER;
    }

    /**
     * Returns this view, keeping the progress of {@code previous} when this one has none.
     * <p>
     * The server sends the progress part only when it changed. An update without it must not
     * wipe the progress the client already has.
     */
    public SorceryView keepProgressFrom(SorceryView previous) {
        if (progress.isPresent() || previous.progress.isEmpty()) {
            return this;
        }
        return new SorceryView(path, cursedEnergy, focus, techniqueStage, divergentFist, fightingStyle, styleStep,
            previous.progress);
    }
}
