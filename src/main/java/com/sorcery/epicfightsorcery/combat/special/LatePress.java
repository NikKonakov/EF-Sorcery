package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import net.minecraft.server.level.ServerPlayer;

/**
 * Focus pressed when the special runs already, for whoever had no moment for it before: in the middle of a series the press before it is a timed hit.
 * Until when it counts goes by the kind of the move ({@link WhenFocusCounts}). One whose new part can still come gets it
 * ({@link StrengthenedForm#isInTime}); every other one, which has no new part or would have to look different from its first picture on, gets the late
 * second impact, before its blow only. What follows a blow is dearer when it is called after that blow ({@link #isLate}).
 * <p>
 * In a leap of the Trickster that another one follows, one press before its blow is for this leap and says that he goes on too ({@link LeapsGoOn});
 * after its blow it is for the next one alone. Server only.
 */
public final class LatePress {
    private LatePress() {}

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
        return isNew;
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

    /** The press in this one says that he goes on. */
    static boolean opensTheNextLeap(ServerPlayer player, SpecialCast cast) {
        return ChaseRules.goesOnByItself(cast.move) && LeapsGoOn.isOnFor(player);
    }

    /** Pressed in a leap that has its energy and has not hit yet: the same press says that he goes on. */
    static boolean isForTheNextLeapToo(ServerPlayer player, SpecialCast cast) {
        return cast.move != null && cast.withEnergy && cast.hits == 0 && opensTheNextLeap(player, cast);
    }

    /**
     * Is what he pays for now called after a blow that had met somebody? He knew then that he would not miss, so it costs {@link #cellsMore} on top, in every
     * style. The energy is worth no more for it ({@link #worth}).
     */
    static boolean isLate(SpecialCast cast) {
        return cast.energyCameAfterTheBlow || cast.calledAfterTheHit || cast.rushIsLate;
    }

    /** What was paid, without what the late press costs more. The Focus may have been too small to hold all of the price, so it is a part of what was paid. */
    static float worth(SpecialCast cast, float paid) {
        int cells = SpecialCharge.cells(cast);
        return isLate(cast) ? paid * cells / (cells + cellsMore()) : paid;
    }

    static float cellsMore() {
        return SorceryConfig.STRENGTHENED.lateCostsCells.get().floatValue();
    }
}
