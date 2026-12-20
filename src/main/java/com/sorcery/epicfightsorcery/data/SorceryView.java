package com.sorcery.epicfightsorcery.data;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * What a client knows about one player: a read-only copy of what that client has to draw
 * (roadmap step 1.3). The server builds it and sends it; the client only stores and reads it.
 * <p>
 * It has three parts, by who is told:
 * <ul>
 *   <li>{@link Shown}: everyone who sees the player gets it. It holds only what their clients
 *       draw: the path, the technique stage, the two pose flags.</li>
 *   <li>{@link Own}: only the player's own client gets it. The numbers of the HUD and the
 *       "in combat" flag are in here, so another player's client never learns them.</li>
 *   <li>{@link Progress}: also only for the player's own client, and sent only when it
 *       changed, because it holds two lists. The book screen reads it.</li>
 * </ul>
 * Hidden values (Flow, Spark, combat time) are in none of the three on purpose, so a modified
 * client cannot read them.
 * <p>
 * A new value that clients must know goes into one of these three records, into the two
 * methods of {@code SorceryStatePayload} that write and read it, and into the method of
 * {@code SorceryData} or {@code SorceryPlayers} that builds the record. Nothing else is needed:
 * the player tick compares each record with the copy it sent last and sends it when the two
 * differ, and login, respawn, a portal and a player coming into view are already handled.
 *
 * @param shown    what everyone who sees the player is told
 * @param own      what only the player's own client is told; empty for other players
 * @param progress CE steps, feats and the book's flags, for the player's own client; empty for
 *                 other players
 */
public record SorceryView(Shown shown, Optional<Own> own, Optional<Progress> progress) {

    /** The view of a player nothing is known about yet: a plain Human. */
    public static final SorceryView DEFAULT = new SorceryView(Shown.DEFAULT, Optional.empty(), Optional.empty());

    /**
     * The part of the view that everyone who sees the player receives.
     *
     * @param path           the player's path
     * @param techniqueStage the stage on the technique ladder
     * @param divergentFist  true when the player's bare hands use the Divergent Fist moveset
     * @param inStance       true while the player winds up the battle-mode stance; clients draw
     *                       the stance pose from it
     */
    public record Shown(SorceryPath path, TechniqueStage techniqueStage, boolean divergentFist, boolean inStance) {
        /** A plain Human who is not in a stance. */
        public static final Shown DEFAULT = new Shown(SorceryPath.HUMAN, TechniqueStage.NONE, false, false);
    }

    /**
     * The part of the view that only the player's own client receives, every time it changes.
     *
     * @param cursedEnergy the cursed energy the player holds
     * @param buffer       the Buffer charge, 0 to 1 (the HUD bar)
     * @param inCombat     true while the server counts the player as in a real fight (the
     *                     combat indicator)
     */
    public record Own(float cursedEnergy, float buffer, boolean inCombat) {
    }

    /**
     * The part of the view that only the player's own client receives, when it changed. The
     * book screen reads it.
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

    /** What the clients of other players are sent: the shown part and nothing else. */
    public static SorceryView forWatchers(Shown shown) {
        return new SorceryView(shown, Optional.empty(), Optional.empty());
    }

    // ---- Short ways to read a value, so that callers need not know which part holds it ----

    public SorceryPath path() {
        return shown.path();
    }

    public TechniqueStage techniqueStage() {
        return shown.techniqueStage();
    }

    public boolean divergentFist() {
        return shown.divergentFist();
    }

    public boolean inStance() {
        return shown.inStance();
    }

    public boolean isSorcerer() {
        return shown.path() == SorceryPath.SORCERER;
    }

    /** The player's cursed energy. 0 for another player: only a player's own client is told the number. */
    public float cursedEnergy() {
        return own.map(Own::cursedEnergy).orElse(0.0F);
    }

    /** The player's Buffer, 0 to 1. 0 for another player: only a player's own client is told the number. */
    public float buffer() {
        return own.map(Own::buffer).orElse(0.0F);
    }

    /** True while the player is in a real fight. False for another player: nobody is told about other players' fights. */
    public boolean inCombat() {
        return own.map(Own::inCombat).orElse(false);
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
        return new SorceryView(shown, own, previous.progress);
    }
}
