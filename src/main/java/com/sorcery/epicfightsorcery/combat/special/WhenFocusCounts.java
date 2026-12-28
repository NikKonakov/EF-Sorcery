package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignals;
import net.minecraft.server.level.ServerPlayer;

/**
 * Until when Focus counts in a special that runs already, by the kind of the move ({@link StrengthenedRules.Kind}). The author (Dec 27): whoever could begin
 * a heavy blow, wait and strengthen it at its very end would always do that. So: a move he can prepare for takes Focus only at its start; a quick one until
 * its blow lands; one with a follow-up until its blow for the move itself, and after it for the follow-up alone, which is dearer then
 * ({@link LatePress#times}). A press before the move counts as ever. A press that comes too late for a slow one is refused: he hears the dull knock, a tap
 * is dropped, and a key that stays down waits for what follows. Server only.
 */
public final class WhenFocusCounts {
    private WhenFocusCounts() {}

    /** Testers for whom Focus counts in every special until its blow and a while after it, as before this rule. */
    private static final Testers OFF_FOR_TEST = new Testers();

    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
    }

    /** Public for the GameTests and the book. Any side may ask. */
    public static StrengthenedRules.Kind kindOf(SpecialMove move) {
        return StrengthenedRules.kindOf(move, windUp(move), SorceryConfig.STRENGTHENED.slowFromSeconds.get());
    }

    /** With the older form of the Rising Knee nothing follows it ({@link KneeBlows}). */
    private static StrengthenedRules.Kind kindOf(ServerPlayer player, SpecialMove move) {
        return move == SpecialMove.KNEE_UP && KneeBlows.isOffForTest(player) ? StrengthenedRules.Kind.FAST : kindOf(move);
    }

    private static double windUp(SpecialMove move) {
        return SorceryConfig.SPECIAL.lengths(move.phases()).windUp();
    }

    /**
     * Of the special that runs. For a tester with {@link #isOffForTest} each takes Focus until its blow and a while after it.
     */
    static StrengthenedRules.Kind kindOf(ServerPlayer player, SpecialCast cast) {
        return isOffForTest(player) ? StrengthenedRules.Kind.WITH_A_FOLLOW_UP : kindOf(player, cast.move);
    }

    /** Ticks from its beginning in which this move takes Focus when it is a slow one. */
    static int ticksOfTheStart(SpecialCast cast) {
        return (int) StrengthenedRules.ticksOfTheStart(windUp(cast.move), SorceryConfig.STRENGTHENED.startShare.get());
    }

    /** The press came too late for a slow one ({@link PressDecision}). Once for each press: a key that stays down is asked in every tick. */
    static void refuses(ServerPlayer player, SpecialCast cast) {
        // After a kill the leap to the next enemy waits for it: then the press was never meant for this move.
        if (Chasing.of(player).nextEnemy().isPresent() || !LatePress.isRefused(player, cast)) {
            return;
        }
        FocusCharge.dropsThePress(player);
        FocusSignals.tooLate(player);
    }

    /** Real seconds after its blow in which a press still brings what follows it. A move with no follow-up has none: its blow is over. */
    static double lateSeconds(ServerPlayer player, SpecialCast cast) {
        return cast.move == null || kindOf(player, cast) == StrengthenedRules.Kind.WITH_A_FOLLOW_UP ? SorceryConfig.STRENGTHENED.lateSeconds.get() : 0.0;
    }

    /** The same in ticks, for {@link PressDecision}. */
    static int lateTicks(ServerPlayer player, SpecialCast cast) {
        return cast.form != null && cast.form.endsByItself() ? PressDecision.NEVER : (int) Math.round(lateSeconds(player, cast) * 20.0);
    }

    /** The leap that has begun, or would begin now, follows one that had hit before he called the Focus for it. */
    static boolean isCalledAfterTheHit(ServerPlayer player, SpecialCast before) {
        long since = FocusCharge.ticksSinceKeyDown(player);
        return !isOffForTest(player) && isOpenedByTheLeap(player, before) && since >= 0L && StrengthenedForm.now(player) - since > before.landedAt;
    }

    /** The same for a press in this moment. */
    static boolean wouldBeCalledAfterTheHit(ServerPlayer player, SpecialCast before) {
        return !isOffForTest(player) && isOpenedByTheLeap(player, before);
    }

    /** Out of an ordinary hit, a dodge or neutral a leap has the usual price, whatever he did before. */
    private static boolean isOpenedByTheLeap(ServerPlayer player, SpecialCast before) {
        ChaseState chase = Chasing.of(player);
        return before.move != null && before.move.isLeap() && before.landedAt != StrengthenedRules.NEVER && before.landedAt > chase.struckAt
            && chase.leapWaitingForEnergy().isPresent();
    }

    /** After its blow a press is for the follow-up alone, so where that can do nothing to him it takes nothing. Before this rule it gave the late impact. */
    static boolean isForTheFollowUpAlone(ServerPlayer player) {
        return !isOffForTest(player);
    }
}
