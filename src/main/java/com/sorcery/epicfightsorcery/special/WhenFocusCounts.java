package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.ce.FocusSignals;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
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

    /** Testers for whom Focus counts in every special until its blow and a while after it, as before this rule. By their ids, so that a death changes nothing. */
    private static final Set<UUID> OFF_FOR_TEST = new HashSet<>();

    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.contains(player.getUUID());
    }

    public static void toggleForTest(ServerPlayer player) {
        if (!OFF_FOR_TEST.remove(player.getUUID())) {
            OFF_FOR_TEST.add(player.getUUID());
        }
    }

    /** Public for the GameTests and the book. Any side may ask. */
    public static StrengthenedRules.Kind kindOf(SpecialMove move) {
        return StrengthenedRules.kindOf(move, windUp(move), SorceryConfig.STRENGTHENED.slowFromSeconds.get());
    }

    private static double windUp(SpecialMove move) {
        return SorceryConfig.SPECIAL.lengths(move.phases()).windUp();
    }

    /**
     * Is the start of this slow move over by then, and its blow not here yet? Then a press comes too late, and none is taken.
     *
     * @param time      in its clip
     * @param pressedAt game time of the press
     */
    static boolean isTooLate(ServerPlayer player, SpecialCast cast, float time, long pressedAt) {
        return cast.move != null && !isOffForTest(player) && kindOf(cast.move) == StrengthenedRules.Kind.SLOW
            && pressedAt - cast.beganAt > StrengthenedRules.ticksOfTheStart(windUp(cast.move), SorceryConfig.STRENGTHENED.startShare.get())
            && Strengthened.isBeforeItsBlow(cast, time);
    }

    /** He has pressed all the same. Once for each press: a key that stays down is asked in every tick. */
    static void refuses(ServerPlayer player, SpecialCast cast) {
        // Before that step no special takes any, with a full gauge it is a Black Flash, and after a kill the leap to the next enemy waits for it: then the
        // press was never meant for this move.
        boolean isForIt = !cast.withEnergy && !Strengthened.leavesItToTheBlackFlash(player, cast) && Chasing.of(player).nextEnemy().isEmpty()
            && SorceryPlayers.get(player).getStyleStep().isAtLeast(SorceryConfig.SPECIAL.energyFrom());
        if (!isForIt || !LatePress.isRefused(player, cast)) {
            return;
        }
        FocusCharge.dropsThePress(player);
        FocusSignals.tooLate(player);
    }

    /** Real seconds after its blow in which a press still brings what follows it. A move with no follow-up has none: its blow is over. */
    static double lateSeconds(ServerPlayer player, SpecialCast cast) {
        return isOffForTest(player) || cast.move == null || kindOf(cast.move) == StrengthenedRules.Kind.WITH_A_FOLLOW_UP ? SorceryConfig.STRENGTHENED.lateSeconds.get() : 0.0;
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
