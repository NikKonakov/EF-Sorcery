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
 * @param buffer         the Buffer charge, 0 to 1 (the HUD bar)
 * @param techniqueStage the stage on the technique ladder
 * @param divergentFist  true when the player's bare hands use the Divergent Fist moveset
 * @param fightingStyle  the fighting style of those bare hands; clients need it for every player
 *                       they see, because it decides which moves Epic Fight shows
 * @param progress       only for your own player: CE steps, feats, the relic flag, the path
 *                       choice flag and the "unseen progress" flag. Empty for other players.
 */
public record SorceryView(SorceryPath path, float cursedEnergy, float buffer, TechniqueStage techniqueStage,
                          boolean divergentFist, FightingStyle fightingStyle, Optional<Progress> progress) {

    /** The view of a player nothing is known about yet: a plain Human. */
    public static final SorceryView DEFAULT =
        new SorceryView(SorceryPath.HUMAN, 0.0F, 0.0F, TechniqueStage.NONE, false, FightingStyle.DEFAULT, Optional.empty());

    /**
     * The part of the view that only the player's own client receives. The book screen reads it.
     *
     * @param ceSteps    the unlocked CE steps
     * @param feats      the feats done, oldest first
     * @param relicEaten true once the player has eaten a Cursed Relic
     * @param pathChosen true once the player has used the book's one-time path choice
     * @param unseenProgress true while the book has progress the player has not looked at (the "!" icon)
     */
    public record Progress(Set<CeStep> ceSteps, Set<ResourceLocation> feats, boolean relicEaten, boolean pathChosen,
                           boolean unseenProgress) {
        /** Copies both sets, so a later change to the server data cannot change a view that was already built. */
        public Progress {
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
        return new SorceryView(path, cursedEnergy, buffer, techniqueStage, divergentFist, fightingStyle, previous.progress);
    }
}
