package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/**
 * Focus pressed when the special runs already, for whoever had no moment for it before: in the middle of a series the press before it is a timed hit.
 * Until when it counts goes by the kind of the move ({@link WhenFocusCounts}). One whose new part can still come gets it
 * ({@link StrengthenedForm#isInTime}); every other one, which has no new part or would have to look different from its first picture on, gets the late
 * second impact, before its blow only. What follows a blow is dearer when it is called after that blow ({@link #times}).
 * <p>
 * In a leap of the Trickster that another one follows, one press before its blow is for this leap and says that he goes on too ({@link LeapsGoOn});
 * after its blow it is for the next one alone. Server only.
 */
public final class LatePress {
    private LatePress() {}

    /** Testers whose Focus counts only when it was pressed before the special. By their ids, so that a death changes nothing. */
    private static final Set<UUID> OFF_FOR_TEST = new HashSet<>();

    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.contains(player.getUUID());
    }

    public static void toggleForTest(ServerPlayer player) {
        if (!OFF_FOR_TEST.remove(player.getUUID())) {
            OFF_FOR_TEST.add(player.getUUID());
        }
    }

    /** The special begins: from now on only a new press counts. */
    static void begins(ServerPlayer player, SpecialCast cast) {
        cast.keyWasOn = FocusCharge.asksEnergy(player);
        cast.beganAt = StrengthenedForm.now(player);
    }

    /** Has the key gone down since the tick before? Asked once a tick. A short press that waits keeps it on, so a second one shows only by its time. */
    static boolean isNew(ServerPlayer player, SpecialCast cast) {
        boolean keyOn = FocusCharge.asksEnergy(player);
        boolean isNew = keyOn && (!cast.keyWasOn || FocusCharge.ticksSinceKeyDown(player) >= 0L && at(player) > cast.beganAt);
        cast.keyWasOn = keyOn;
        return isNew && !isOffForTest(player);
    }

    /** The Focus is too low for this press. @return true once for each press: a held key is asked in every tick */
    static boolean isRefused(ServerPlayer player, SpecialCast cast) {
        boolean first = cast.refusedPress != at(player);
        cast.refusedPress = at(player);
        return first;
    }

    /** Game time at which the key last went down for a press of this kind; now for one that tells no time. */
    static long at(ServerPlayer player) {
        return StrengthenedForm.now(player) - Math.max(0L, FocusCharge.ticksSinceKeyDown(player));
    }

    /** No new part can come any more, or it has none: may the energy still go into its blow? @param time in its clip when the Focus is there */
    static boolean mayJoinTheBlow(ServerPlayer player, SpecialCast cast, float time) {
        return cast.move != null && !cast.withEnergy && mayTakeItItself(player, cast, time) && !Strengthened.leavesItToTheBlackFlash(player, cast)
            && Strengthened.isBeforeItsBlow(cast, time);
    }

    /** A leap that another one follows takes the energy for itself too, as long as none of its blows has come ({@link WhenFocusCounts}). */
    private static boolean mayTakeItItself(ServerPlayer player, SpecialCast cast, float time) {
        return !opensTheNextLeap(player, cast) || !WhenFocusCounts.isOffForTest(player) && cast.hits == 0
            && SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation leap && time < leap.phases[0].contact;
    }

    /** The press in this one says that he goes on. */
    static boolean opensTheNextLeap(ServerPlayer player, SpecialCast cast) {
        return ChaseRules.goesOnByItself(cast.move) && LeapsGoOn.isOnFor(player);
    }

    /** Pressed in a leap that has its energy and has not hit yet: the same press says that he goes on. */
    static boolean isForTheNextLeapToo(ServerPlayer player, SpecialCast cast) {
        return cast.move != null && cast.withEnergy && cast.hits == 0 && opensTheNextLeap(player, cast) && !WhenFocusCounts.isOffForTest(player);
    }

    /**
     * How many times the usual price it is: more for a press that came after the blow, because he knew then that it had met somebody. Only a leap of the
     * Trickster has a price that can grow: every other special takes all of the Focus at this step. His push-off needs two leaps already; where only the rush
     * out of it was called, that one costs more.
     */
    static float times(SpecialCast cast) {
        return cast.move != null && cast.move.isLeap() && (cast.calledAfterTheHit || cast.rushIsLate
            || cast.everyLatePressCostsMore && !cast.askedInTime && cast.move != SpecialMove.CHASE_OFF) ? howMuchMore() : 1.0F;
    }

    static float howMuchMore() {
        return SorceryConfig.STRENGTHENED.lateCostsTimes.get().floatValue();
    }
}
