package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/**
 * Focus pressed when the special runs already, for whoever had no moment for it before: in the middle of a series the press before it is a timed hit.
 * It counts for every special until its last blow. One whose new part can still come gets it ({@link StrengthenedForm#isInTime}); every other one, which
 * has no new part or would have to look different from its first picture on, gets the late second impact. It costs more ({@link #times}).
 * <p>
 * It does not count for a leap of the Trickster that another one follows: there the press already says that he goes on ({@link LeapsGoOn}), and he needs
 * the Focus for that. Server only.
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

    private static long at(ServerPlayer player) {
        return StrengthenedForm.now(player) - FocusCharge.ticksSinceKeyDown(player);
    }

    /** No new part can come any more, or it has none: may the energy still go into its blow? @param time in its clip when the Focus is there */
    static boolean mayJoinTheBlow(ServerPlayer player, SpecialCast cast, float time) {
        return cast.move != null && !cast.withEnergy && !opensTheNextLeap(player, cast) && !Strengthened.leavesItToTheBlackFlash(player, cast)
            && Strengthened.isBeforeItsBlow(cast, time);
    }

    /** The press in this one says that he goes on. */
    static boolean opensTheNextLeap(ServerPlayer player, SpecialCast cast) {
        return ChaseRules.goesOnByItself(cast.move) && LeapsGoOn.isOnFor(player);
    }

    /**
     * How many times the usual price it is. Only a leap of the Trickster has a price that can grow: every other special takes all of the Focus at this
     * step. His push-off needs two leaps already; where only the rush out of it was called, that one costs more.
     */
    static float times(SpecialCast cast) {
        return cast.askedInTime || cast.move == null || !cast.move.isLeap() || cast.move == SpecialMove.CHASE_OFF && !cast.rushIsLate ? 1.0F
            : SorceryConfig.STRENGTHENED.lateCostsTimes.get().floatValue();
    }
}
