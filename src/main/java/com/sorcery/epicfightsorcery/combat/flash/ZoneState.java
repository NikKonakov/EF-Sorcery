package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.combat.flash.FlashMove.Situation;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The Zone of one player from one moment to the next: whether he is in it, how much of it is left, how many Black Flashes it has
 * had, and how long his gauge sleeps after it. {@link ZoneModel} has the arithmetic of one step; this class keeps what the next
 * step needs, so a whole Zone has a unit test ({@code ZoneStateTest}).
 * <p>
 * The Zone begins when the picture of the Black Flash moves again and not at the blow: a clock that ran while he stands still
 * would take time from him in which he can do nothing. For the same reason it stands while the picture of a further one does.
 * <p>
 * No Minecraft import. One object per player, used from the server thread only ({@link Zone}).
 */
public final class ZoneState {

    /** What one tick did. */
    public enum Turn {
        NOTHING,
        BEGINS,
        ENDS,
        /** The gauge takes again. */
        WAKES
    }

    /** After so many Black Flashes with one move in one Zone its key is crossed out on the seal of the special slot ({@code client/SealStamps}). */
    static final int USED_UP = 2;

    private int waitsTicks;
    private int opensTicks;
    private int ticksLeft;
    private int standsTicks;
    /** It stands because he winds up for such a move, and not because a picture does: then the next Black Flash goes on getting ready. */
    private boolean windsUp;
    private int whole;
    private int lasted;
    private int flashes;
    private int sleepTicks;
    /** For a tester: no time passes in it and nothing takes any. */
    private boolean isEndless;
    /** How many Black Flashes each move has landed in this Zone, the one that opened it counted. Empty stands for the ordinary attack. */
    private final Map<Optional<FlashMove>, Integer> used = new HashMap<>();

    /** He is in the Zone right now. */
    public boolean isIn() {
        return ticksLeft > 0;
    }

    /** A Black Flash has landed, and its Zone begins in a moment. */
    public boolean isComing() {
        return waitsTicks > 0;
    }

    public int ticksLeft() {
        return ticksLeft;
    }

    /** Ticks for which the clock still stands, because the picture of a further Black Flash does; 0 when it runs. */
    public int standsTicks() {
        return standsTicks;
    }

    /** Ticks from now until it ends when nothing happens to it. */
    public int ticksUntilItEnds() {
        return isEndless() ? Integer.MAX_VALUE : standsTicks + ticksLeft;
    }

    /** He is in a Zone that does not end by itself ({@link #neverEnds}). */
    public boolean isEndless() {
        return isEndless && isIn();
    }

    /** What the time that is left is measured against ({@link ZoneModel#whole}). */
    public int whole() {
        return whole;
    }

    /** Would a Black Flash with this move be the first one of that move in this Zone? */
    public boolean isNew(Optional<FlashMove> move) {
        return !used.containsKey(move);
    }

    /** The specials that have landed {@link #USED_UP} Black Flashes in the Zone he is in. For the picture only: no rule asks this. */
    public Set<FlashMove> usedUp() {
        Set<FlashMove> twice = EnumSet.noneOf(FlashMove.class);
        if (isIn()) {
            used.forEach((move, times) -> move.filter(any -> times >= USED_UP).ifPresent(twice::add));
        }
        return twice;
    }

    /** Black Flashes in this Zone, the one that opens it counted; 0 outside it. */
    public int flashes() {
        return flashes;
    }

    public boolean isAsleep() {
        return sleepTicks > 0;
    }

    public int sleepTicksLeft() {
        return sleepTicks;
    }

    /** It has had all the Black Flashes it can hold, so none can land and the gauge takes nothing. */
    public boolean isFull(ZoneTuning tuning) {
        return flashes > 0 && !isEndless && !ZoneModel.mayFlashAgain(flashes, tuning);
    }

    /** True when there is nothing to count down. */
    public boolean isAtRest() {
        return !isIn() && !isComing() && !isAsleep();
    }

    /**
     * A Black Flash has landed. The first one opens a Zone, a further one lengthens it.
     *
     * @param move       the special that delivered it; empty for an ordinary attack, which counts as a move of his series
     * @param afterTicks how long the picture of the two stands: until then a new Zone waits, and the clock of one that runs stands
     */
    public void flashLanded(Optional<FlashMove> move, int afterTicks, ZoneTuning tuning) {
        Situation situation = move.map(FlashMove::situation).orElse(Situation.SERIES);
        if (isEndless()) {
            // It has nothing to gain: only the picture stands.
            standsTicks = Math.max(standsTicks, afterTicks);
            windsUp = false;
            return;
        }
        if (isIn()) {
            flashes++;
            ticksLeft = ZoneModel.afterNextFlash(ticksLeft, situation, used.merge(move, 1, Integer::sum) == 1, tuning);
            whole = ZoneModel.whole(whole, ticksLeft);
            standsTicks = Math.max(standsTicks, afterTicks);
            windsUp = false;
            return;
        }
        opensTicks = ZoneModel.openTicks(situation, tuning);
        if (opensTicks <= 0) {
            // A Zone of no length is none, and one that will not come must not hold the next.
            waitsTicks = 0;
            return;
        }
        flashes = 1;
        used.clear();
        used.put(move, 1);
        sleepTicks = 0;
        // At least one tick: the Zone begins with a tick and never in the middle of a blow.
        waitsTicks = Math.max(1, afterTicks);
    }

    /** The clock stands for so many ticks: he winds up for a move that may lengthen the Zone. {@link #goesOn} ends that sooner. */
    public void waits(int ticks) {
        if (isIn()) {
            standsTicks = Math.max(standsTicks, ticks);
            windsUp = true;
        }
    }

    /** Its clock stands for the picture of a Black Flash, and everything else of the Zone with it. */
    public boolean standsForAPicture() {
        return standsTicks > 0 && !windsUp;
    }

    /** The clock runs again. @param gone ticks it has stood for nothing: they are taken off now, and the Zone ends in the next tick when it had no more */
    public void goesOn(int gone) {
        standsTicks = 0;
        if (isIn()) {
            ticksLeft = Math.max(1, ticksLeft - (isEndless ? 0 : Math.max(0, gone)));
        }
    }

    /**
     * For a tester ({@link ZoneForTest}). As long as it is so, the Zone he is in or that is coming has all of its time, blows take none of it, and it
     * holds any number of Black Flashes. Once it is not, the Zone runs out as one that has just begun.
     */
    public void neverEnds(boolean isSo) {
        isEndless = isSo;
        if (isEndless()) {
            ticksLeft = opensTicks;
            whole = opensTicks;
            flashes = 1;
        }
    }

    /** @return true when this blow has taken time from the Zone */
    public boolean blowTaken(ZoneTuning tuning) {
        if (!isIn() || isEndless) {
            return false;
        }
        int before = ticksLeft;
        // It ends in the next tick and not here, so that the end is noticed in one place.
        ticksLeft = Math.max(1, ZoneModel.afterBlowTaken(ticksLeft, tuning));
        return ticksLeft < before;
    }

    /** One game tick has passed. */
    public Turn tick(ZoneTuning tuning) {
        if (waitsTicks > 0) {
            waitsTicks--;
            if (waitsTicks > 0) {
                return Turn.NOTHING;
            }
            ticksLeft = opensTicks;
            whole = opensTicks;
            lasted = 0;
            return Turn.BEGINS;
        }
        if (standsTicks > 0) {
            standsTicks--;
            return Turn.NOTHING;
        }
        if (isEndless()) {
            return Turn.NOTHING;
        }
        if (ticksLeft > 0) {
            ticksLeft--;
            lasted++;
            if (ticksLeft > 0) {
                return Turn.NOTHING;
            }
            sleepTicks = ZoneModel.sleepTicks(lasted, tuning);
            whole = 0;
            flashes = 0;
            return Turn.ENDS;
        }
        if (sleepTicks > 0) {
            sleepTicks--;
            return sleepTicks > 0 ? Turn.NOTHING : Turn.WAKES;
        }
        return Turn.NOTHING;
    }

    /** He has left battle mode: the Zone is over at once, and the gauge sleeps as after any other. A Zone that was still to come does not. */
    public void breaksOff(ZoneTuning tuning) {
        if (ticksLeft > 0) {
            sleepTicks = ZoneModel.sleepTicks(lasted, tuning);
        }
        waitsTicks = 0;
        ticksLeft = 0;
        standsTicks = 0;
        whole = 0;
        flashes = 0;
    }

    /** He has died, or a tester has taken the Zone away: no Zone, and no sleep after it either. */
    public void clear() {
        waitsTicks = 0;
        opensTicks = 0;
        ticksLeft = 0;
        standsTicks = 0;
        whole = 0;
        lasted = 0;
        flashes = 0;
        sleepTicks = 0;
    }
}
