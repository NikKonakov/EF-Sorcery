package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignals;
import net.minecraft.server.level.ServerPlayer;

/**
 * Until when Focus counts in a special that runs already, by the kind of the move ({@link StrengthenedRules.Kind}). The author's reason: whoever could begin
 * a heavy blow, wait and strengthen it at its very end would always do that. So: a move he can prepare for takes Focus only at its start; a quick one until
 * its blow lands; one with a follow-up until its blow for the move itself, and after it for the follow-up alone, which is dearer then
 * ({@link LatePress#times}). A press before the move counts as ever. A press that comes too late for a slow one is refused: he hears the dull knock, a tap
 * is dropped, and a key that stays down waits for what follows. Server only.
 */
public final class WhenFocusCounts {
    private WhenFocusCounts() {}

    /** Public for the GameTests and the book. Any side may ask. */
    public static StrengthenedRules.Kind kindOf(SpecialMove move) {
        return StrengthenedRules.kindOf(move, windUp(move), SorceryConfig.STRENGTHENED.slowFromSeconds.get());
    }

    private static double windUp(SpecialMove move) {
        return SorceryConfig.SPECIAL.lengths(move.phases()).windUp();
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
    static double lateSeconds(SpecialCast cast) {
        return cast.move == null || kindOf(cast.move) == StrengthenedRules.Kind.WITH_A_FOLLOW_UP ? SorceryConfig.STRENGTHENED.lateSeconds.get() : 0.0;
    }

    /** The same in ticks, for {@link PressDecision}. */
    static int lateTicks(SpecialCast cast) {
        return cast.form != null && cast.form.endsByItself() ? PressDecision.NEVER : (int) Math.round(lateSeconds(cast) * 20.0);
    }

    /** The leap that has begun, or would begin now, follows one that had hit before he called the Focus for it. */
    static boolean isCalledAfterTheHit(ServerPlayer player, SpecialCast before) {
        long since = FocusCharge.ticksSinceKeyDown(player);
        return isOpenedByTheLeap(player, before) && since >= 0L && StrengthenedForm.now(player) - since > before.landedAt;
    }

    /** The same for a press in this moment. */
    static boolean wouldBeCalledAfterTheHit(ServerPlayer player, SpecialCast before) {
        return isOpenedByTheLeap(player, before);
    }

    /** Out of an ordinary hit, a dodge or neutral a leap has the usual price, whatever he did before. */
    private static boolean isOpenedByTheLeap(ServerPlayer player, SpecialCast before) {
        ChaseState chase = Chasing.of(player);
        return before.move != null && before.move.isLeap() && before.landedAt != StrengthenedRules.NEVER && before.landedAt > chase.struckAt
            && chase.leapWaitingForEnergy().isPresent();
    }
}
