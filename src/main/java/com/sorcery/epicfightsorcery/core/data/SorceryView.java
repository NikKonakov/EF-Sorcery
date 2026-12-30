package com.sorcery.epicfightsorcery.core.data;

import com.sorcery.epicfightsorcery.combat.flash.FlashView;
import com.sorcery.epicfightsorcery.combat.flash.ZoneView;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * What a client knows about one player: a read-only copy of the parts of the player's state
 * that a client has to draw (roadmap step 1.3).
 * <p>
 * It has three parts, by who is told:
 * <ul>
 *   <li>the values of the record itself: everyone who sees the player. Only what their clients
 *       draw, such as the fighting style, which decides the moves Epic Fight shows, and the Zone;</li>
 *   <li>{@link Own}: only the player's own client, every time it changes. The numbers of the HUD
 *       and "in combat", so that another player's client never learns them;</li>
 *   <li>{@link Progress}: also only the player's own client, and only when it changed, because
 *       it holds two lists. The book reads it.</li>
 * </ul>
 * Hidden values (such as the exact combat time) are in none of them on purpose, so a modified
 * client cannot read them.
 * <p>
 * The server builds the view in {@code SorceryPlayers} and the player tick sends it whenever it
 * differs from the one sent last ({@link SyncPlan}). So a new value needs a place here, in the two
 * codec methods of {@code SorceryStatePayload} and in {@link SorceryData#toUpdate} or
 * {@link #withUnsaved}, and no packet and no "did I send this" memory of its own.
 *
 * @param path           the player's path
 * @param techniqueStage the stage on the old technique ladder; the fists no longer read it
 * @param divergentFist  true when the player's bare hands use the Divergent Fist moveset
 * @param fightingStyle  the fighting style of those bare hands
 * @param styleStep      the step on the style ladder (Lag, Echo, Rhythm, Mastery, Black Flash)
 * @param entry          while the player winds up the battle-mode stance, which of his style's ways into it the server
 *                       drew, counted from 1; clients draw it ({@code client/EntryIntoStance}). 0 = no stance
 * @param energy         what is seen of the Focus he is about to spend; clients draw it as fire ({@code client/fx/LimbFire})
 * @param flashShown     what is seen of his gauge of Black Flash; clients draw it as bolts on his fists ({@code client/fx/FlashSigns})
 * @param zone           his Zone after a Black Flash and how long it still lasts: everybody near sees that on him
 * @param skillKey       his next move may be a skill of cursed energy; clients draw it as a faint fire of his body ({@code client/fx/BurningBody})
 * @param energyPays     cursed energy pays for the next blow he blocks; clients draw it as a wall before his guard ({@code client/fx/EnergyWall})
 * @param jump           the pushes off the air he has left and the enemy he jumps at, for the signs on his legs, his fist and that enemy
 * @param own            the numbers of the HUD; empty for other players
 * @param progress       CE steps, feats and the book's flags; empty for other players
 */
public record SorceryView(SorceryPath path, TechniqueStage techniqueStage, boolean divergentFist, FightingStyle fightingStyle,
                          StyleStep styleStep, int entry, EnergyShown energy, FlashShown flashShown, ZoneView zone, boolean skillKey, boolean energyPays, JumpShown jump, Optional<Own> own, Optional<Progress> progress) {

    /** The view of a player nothing is known about yet: a plain Human. */
    public static final SorceryView DEFAULT = new SorceryView(SorceryPath.HUMAN, TechniqueStage.NONE, false, FightingStyle.DEFAULT,
        StyleStep.LAG, 0, EnergyShown.NONE, FlashShown.NONE, ZoneView.NONE, false, false, JumpShown.NONE, Optional.empty(), Optional.empty());

    /**
     * The numbers that only the player's own client gets.
     *
     * @param cursedEnergy the cursed energy the player holds
     * @param focus        the Focus charge, 0 to 1
     * @param inCombat     true while the server counts the player as in a real fight (the combat icon)
     * @param opponents    how many he is fighting now
     * @param flash        the gauge of Black Flash and its lock (the bolts in the corners of the screen)
     */
    public record Own(float cursedEnergy, float focus, boolean inCombat, int opponents, FlashView flash) {
        /** The numbers of a player whose gauge of Black Flash is empty. */
        public Own(float cursedEnergy, float focus, boolean inCombat) {
            this(cursedEnergy, focus, inCombat, 0, FlashView.NONE);
        }

        public Own {
            flash = flash == null ? FlashView.NONE : flash;
        }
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
     * @param chosen            true once the player has chosen a fighting style in the book
     * @param specials          when the next step asks for kills with the specials: each of them with its count, in the
     *                          style's order. Empty for every other goal
     */
    public record Style(int count, int goal, int combatMinutes, int combatMinutesGoal, boolean showAll, boolean chosen,
                        List<SpecialCount> specials) {
        /** Nothing known: no count and no goal. */
        public static final Style NONE = new Style(0, 0, 0, 0, false, false);

        /** A goal that asks for no kills with specials. */
        public Style(int count, int goal, int combatMinutes, int combatMinutesGoal, boolean showAll, boolean chosen) {
            this(count, goal, combatMinutes, combatMinutesGoal, showAll, chosen, List.of());
        }

        public Style {
            specials = List.copyOf(specials);
        }
    }

    /**
     * One special the next step asks kills with: the book's row "special, done, goal".
     *
     * @param specialId the special's id ({@code combat/special/SpecialMove.id}); the book has its name under {@code BookMove.nameKey}
     * @param done      kills that count, never more than {@code goal}
     * @param goal      kills this special needs
     */
    public record SpecialCount(String specialId, int done, int goal) {}

    /**
     * The part of the view that only the player's own client receives. The book screen reads it.
     *
     * @param ceSteps    the unlocked CE steps
     * @param feats      the feats done, oldest first
     * @param relicEaten true once the player has eaten a Cursed Relic
     * @param pathChosen true once the player has used the book's one-time path choice
     * @param unseenProgress true while the book has progress the player has not looked at (the "!" icon)
     * @param awakeningUnseen true from the awakening until the book is opened, which then shows it once
     * @param style      the numbers of the style ladder's next goal, and whether the style was chosen
     * @param skillTree  what he has chosen in the skill tree
     */
    public record Progress(Set<CeStep> ceSteps, Set<ResourceLocation> feats, boolean relicEaten, boolean pathChosen,
                           boolean unseenProgress, boolean awakeningUnseen, Style style, SkillTree skillTree) {

        /** Progress with no numbers of the style ladder, for code and tests that do not care about it. */
        public Progress(Set<CeStep> ceSteps, Set<ResourceLocation> feats, boolean relicEaten, boolean pathChosen,
                        boolean unseenProgress) {
            this(ceSteps, feats, relicEaten, pathChosen, unseenProgress, false, Style.NONE, SkillTree.EMPTY);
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

    /** True while the player winds up the battle-mode stance. */
    public boolean inStance() {
        return entry > 0;
    }

    /** True while the player is in the Zone after a Black Flash. How long it still lasts: {@link ZoneView#secondsLeft}. */
    public boolean inZone() {
        return zone.isOn();
    }

    /** The player's cursed energy. 0 for another player: only a player's own client is told the number. */
    public float cursedEnergy() {
        return own.map(Own::cursedEnergy).orElse(0.0F);
    }

    /** The player's Focus, 0 to 1. 0 for another player, for the same reason. */
    public float focus() {
        return own.map(Own::focus).orElse(0.0F);
    }

    /** True while the player is in a real fight. False for another player: nobody is told about others' fights. */
    public boolean inCombat() {
        return own.map(Own::inCombat).orElse(false);
    }

    /** The player's gauge of Black Flash. Nothing for another player: what is seen of his is {@link #flashShown}. */
    public FlashView flash() {
        return own.map(Own::flash).orElse(FlashView.NONE);
    }

    /** This view with the six values that are worked out on the server and not stored in {@link SorceryData}. */
    public SorceryView withUnsaved(int nowEntry, EnergyShown nowShown, boolean nowInCombat, boolean nowSkillKey, boolean nowEnergyPays, JumpShown nowJump) {
        return new SorceryView(path, techniqueStage, divergentFist, fightingStyle, styleStep, nowEntry, nowShown, flashShown, zone, nowSkillKey, nowEnergyPays, nowJump,
            own.map(numbers -> new Own(numbers.cursedEnergy(), numbers.focus(), nowInCombat, numbers.opponents(), numbers.flash())), progress);
    }

    /**
     * This view with the gauge of Black Flash as it is now. The gauge itself is stored, but its lock is not, and the two
     * make one picture, so the game hands both over together ({@code combat/flash/FlashGauge.view}).
     */
    public SorceryView withFlash(FlashView nowFlash, FlashShown nowShown, ZoneView nowZone) {
        return new SorceryView(path, techniqueStage, divergentFist, fightingStyle, styleStep, entry, energy, nowShown, nowZone, skillKey, energyPays, jump,
            own.map(numbers -> new Own(numbers.cursedEnergy(), numbers.focus(), numbers.inCombat(), numbers.opponents(), nowFlash)), progress);
    }

    /** This view with the number of those he is fighting, which is not stored either. */
    public SorceryView withOpponents(int now) {
        return new SorceryView(path, techniqueStage, divergentFist, fightingStyle, styleStep, entry, energy, flashShown, zone, skillKey, energyPays, jump,
            own.map(numbers -> new Own(numbers.cursedEnergy(), numbers.focus(), numbers.inCombat(), now, numbers.flash())), progress);
    }

    /** The same view with this progress. */
    public SorceryView withProgress(Optional<Progress> newProgress) {
        return new SorceryView(path, techniqueStage, divergentFist, fightingStyle, styleStep, entry, energy, flashShown, zone, skillKey, energyPays, jump, own, newProgress);
    }

    /** What the clients of other players are sent: this view without the two parts that are the player's own. */
    public SorceryView forWatchers() {
        return new SorceryView(path, techniqueStage, divergentFist, fightingStyle, styleStep, entry, energy, flashShown, zone, skillKey, energyPays, jump, Optional.empty(), Optional.empty());
    }

    /**
     * Returns this view, keeping the progress of {@code previous} when this one has none.
     * <p>
     * The server sends the progress part only when it changed. An update without it must not
     * wipe the progress the client already has.
     */
    public SorceryView keepProgressFrom(SorceryView previous) {
        return progress.isPresent() ? this : withProgress(previous.progress);
    }
}
