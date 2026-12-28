package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.List;
import java.util.function.Function;
import javax.annotation.Nullable;

/**
 * When the game looks ahead for a Black Flash, and for how long the feet of the enemy stand then: plain arithmetic for
 * {@code combat/special/FlashCheck}.
 * <p>
 * The question comes a little before the blow and not at the press: the enemy may walk off in a long wind-up, and what is seen before the
 * blow must not promise what does not come. It cannot come earlier either, because the quickest delivering special winds up for less than
 * half a second.
 * <p>
 * Plain Java without a Minecraft import.
 */
public final class FlashForesight {
    private FlashForesight() {}

    /** The first question comes so many seconds before the blow. */
    public static final float EARLIEST = 0.4F;
    /** With nobody there yet it is asked again up to here. Later than this there is no time left to see anything. */
    public static final float LATEST = 0.2F;
    /** The feet stand at most so many ticks, whatever becomes of the blow. */
    public static final int LONGEST_HOLD = 12;

    private static final float HAIR = 0.001F;

    /** Is this the time to look whether somebody is there? @param seconds real seconds until the blow can land */
    public static boolean asks(float seconds) {
        return seconds <= EARLIEST + HAIR && seconds >= LATEST - HAIR;
    }

    /**
     * For the screen of a player whose energy is there: would this special be a Black Flash if he pressed now? What stands on the screen has to be true when the
     * blow lands, and a heavy one lands long after the press. The frame of the special's slot and the list of his moves both ask here.
     *
     * @param flash   his gauge as his own game knows it
     * @param move    null for the last hit of his series, which comes when the series has got there
     * @param running the blows of the special he is in, until he is free again; empty when he is in none. That one was pressed in time, and only that
     *                one: every other would still have its whole wind-up before it
     * @param lengths how long the phases of a special last
     */
    public static boolean isPromised(FlashView flash, long now, @Nullable SpecialMove move, FightingStyle style, List<SpecialHit> running,
                                     Function<SpecialPhases, Lengths> lengths) {
        if (move == null) {
            return flash.isLocked(now);
        }
        return FlashMove.leadsToOne(move, style) && flash.isLocked(isRunning(move, running) ? now : now + ticks(untilItHasLanded(move, lengths)));
    }

    /** Is this the special he is in? The long rush belongs to the kick he flipped off with. */
    private static boolean isRunning(SpecialMove move, List<SpecialHit> running) {
        return running.stream().anyMatch(move.hits()::contains) || move == SpecialMove.CHASE_OFF && running.contains(SpecialHit.CHASE_RUSH);
    }

    /** Seconds from the press until the blow that can be one has landed, at the latest. 0 for a stance: there the enemy says when. */
    private static float untilItHasLanded(SpecialMove move, Function<SpecialPhases, Lengths> lengths) {
        Lengths his = lengths.apply(move.phases());
        if (move.waitsForABlow()) {
            return 0.0F;
        }
        float itsOwn = his.windUp() + his.attack();
        if (move != SpecialMove.CHASE_OFF) {
            return itsOwn;
        }
        // Not the kick is the one: he flips off the enemy, and the long rush comes back at him.
        Lengths rush = lengths.apply(SpecialPhases.CHASE_RUSH);
        return itsOwn + his.endlagHit() + rush.windUp() + rush.attack();
    }

    /** Whole ticks until the blow. */
    public static int ticks(float seconds) {
        return Math.max(1, (int) Math.ceil(seconds * FlashModel.TICKS - HAIR));
    }

    /**
     * How long the feet stand: until the blow has landed or gone past.
     *
     * @param seconds until the blow can land
     * @param window  for how long it can land after that
     */
    public static int holdTicks(float seconds, float window) {
        return Math.min(LONGEST_HOLD, ticks(seconds + Math.max(0.0F, window)) + 1);
    }
}
