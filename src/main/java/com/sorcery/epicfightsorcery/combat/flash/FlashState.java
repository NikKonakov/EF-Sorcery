package com.sorcery.epicfightsorcery.combat.flash;

import java.util.List;

/**
 * The gauge of Black Flash of one player from one moment to the next: its value, how long its lock still runs, how long
 * nothing has fed it, and which blows he used last. {@link FlashModel} has the arithmetic of one step; this class keeps
 * what the next step needs, so a whole fight has a unit test ({@code FlashStateTest}).
 * <p>
 * The value is also saved with the player ({@code SorceryData}), and death or a test command changes it there. So the game
 * says what is saved before every step ({@link #gaugeIs}) and saves what the step left ({@link #gauge}). The lock is not
 * saved: a gauge that comes back full begins its lock anew.
 * <p>
 * No Minecraft import. One object per player, used from the server thread only ({@code FlashGauge}).
 */
public final class FlashState {

    /** What one tick did to the lock. */
    public enum Turn {
        NOTHING,
        /** A full gauge has begun its lock. */
        LOCKED,
        /** The lock has run out unused, and part of the gauge is gone. */
        LOCK_OVER
    }

    /**
     * What one good action gave.
     *
     * @param gain     the share of the gauge it added before the gauge was cut off at full; 0 when the gauge took nothing
     * @param repeated the blow was among his last ones and gave less
     * @param chained  the first special after an ordinary attack of his that landed, and soon enough after it
     * @param locks    this action has filled the gauge: the lock begins
     */
    public record Fed(float gain, boolean repeated, boolean chained, boolean locks) {
        static final Fed NOTHING = new Fed(0.0F, false, false, false);
    }

    /** No ordinary attack of his has landed yet, or so long ago that the number no longer matters. */
    private static final int LONG_AGO = Integer.MAX_VALUE;

    private float gauge;
    private int lockTicksLeft;
    private int idleTicks;
    private int ticksSinceHit = LONG_AGO;
    private List<String> lastBlows = List.of();
    /** His last ordinary attack was among his last blows and gave a part only. */
    private boolean lastHitRepeated;
    private boolean inZone;
    private boolean asleep;
    private boolean zoneIsFull;
    private FlashModel.Refill refill = FlashModel.Refill.BY_BLOWS;
    /** For how long a gauge that fills by itself has done so. */
    private int restedTicks;

    /** The gauge, from 0 to 1. */
    public float gauge() {
        return gauge;
    }

    /** True while a full gauge is safe and one of his delivering moves is a Black Flash. */
    public boolean isLocked() {
        return lockTicksLeft > 0;
    }

    /** How many ticks the lock still runs; 0 when the gauge is not locked. */
    public int lockTicksLeft() {
        return lockTicksLeft;
    }

    /** True when there is nothing to count down and nothing remembered: a tick would change nothing. */
    public boolean isAtRest() {
        return gauge <= 0.0F && ticksSinceHit == LONG_AGO && lastBlows.isEmpty() && refill == FlashModel.Refill.BY_BLOWS;
    }

    /** His last blows, the newest last. For the test panel. */
    public List<String> lastBlows() {
        return lastBlows;
    }

    /**
     * The value that is saved with the player. When it differs from the one kept here, something outside has changed it
     * (his death, a test command), and it wins. A gauge that is no longer full has no lock.
     */
    public void gaugeIs(float saved) {
        gauge = Float.isNaN(saved) ? 0.0F : Math.max(0.0F, Math.min(1.0F, saved));
        if (gauge < 1.0F) {
            lockTicksLeft = 0;
        }
    }

    /**
     * What the Zone does to the gauge right now ({@link ZoneState}). Said before every action, as the saved value is.
     *
     * @param inZone     he is in the Zone: every piece counts more
     * @param asleep     it is over, and the gauge takes nothing for a while
     * @param zoneIsFull the Zone can hold no further Black Flash
     * @param refill     how the gauge fills
     */
    public void zoneIs(boolean inZone, boolean asleep, boolean zoneIsFull, FlashModel.Refill refill) {
        this.inZone = inZone;
        this.asleep = asleep;
        this.zoneIsFull = zoneIsFull;
        this.refill = refill;
        if (refill == FlashModel.Refill.BY_BLOWS) {
            restedTicks = 0;
        }
    }

    /**
     * A good action of his: a blow that landed, a parry, a blow he slipped. A locked gauge takes nothing, but the action is
     * remembered all the same: what he does in the lock decides what the next gauge gets.
     *
     * @param blow which blow it was, for "the same again": the clip of an ordinary attack, the name of a special. Means
     *             nothing for a defence and for the answer to a shot
     * @param times how many times as much it is worth to him; 1 without a vow
     */
    public Fed feed(FlashModel.Feed feed, String blow, FlashTuning tuning, float times) {
        boolean named = feed == FlashModel.Feed.HIT || feed == FlashModel.Feed.SPECIAL || feed == FlashModel.Feed.TIMED_HIT;
        boolean repeated = named && FlashModel.isRepeated(lastBlows, blow);
        boolean chained = feed == FlashModel.Feed.SPECIAL && ticksSinceHit <= Math.round(Math.max(0.0F, tuning.chainWindowSeconds()) * FlashModel.TICKS);
        if (named) {
            lastBlows = FlashModel.remember(lastBlows, blow, tuning);
        }
        if (feed == FlashModel.Feed.HIT || feed == FlashModel.Feed.TIMED_HIT) {
            ticksSinceHit = 0;
            lastHitRepeated = repeated;
        } else if (feed == FlashModel.Feed.SPECIAL) {
            // One special takes the series on: a second special right behind it follows no ordinary attack.
            ticksSinceHit = LONG_AGO;
        }
        idleTicks = 0;
        if (refill != FlashModel.Refill.BY_BLOWS || !FlashModel.takes(isLocked(), asleep, zoneIsFull)) {
            return Fed.NOTHING;
        }
        return grows(times * FlashModel.gain(feed, repeated, chained, inZone, tuning), repeated, chained, tuning);
    }

    /**
     * The ordinary attack that has just landed was timed: it is worth the pieces of a timed hit, and those of the attack are in the
     * gauge already. The same blow again counts less here too.
     */
    public Fed timed(FlashTuning tuning, float times) {
        if (refill != FlashModel.Refill.BY_BLOWS || !FlashModel.takes(isLocked(), asleep, zoneIsFull)) {
            return Fed.NOTHING;
        }
        float more = FlashModel.gain(FlashModel.Feed.TIMED_HIT, lastHitRepeated, false, inZone, tuning)
            - FlashModel.gain(FlashModel.Feed.HIT, lastHitRepeated, false, inZone, tuning);
        idleTicks = 0;
        return grows(times * Math.max(0.0F, more), lastHitRepeated, false, tuning);
    }

    private Fed grows(float gain, boolean repeated, boolean chained, FlashTuning tuning) {
        float before = gauge;
        gauge = FlashModel.afterGain(before, gain);
        boolean locks = FlashModel.fills(before, gauge) && FlashModel.lockTicks(tuning) > 0;
        if (locks) {
            lockTicksLeft = FlashModel.lockTicks(tuning);
        }
        return new Fed(gain, repeated, chained, locks);
    }

    /**
     * A blow has hurt him.
     *
     * @param healthShareLost the damage as a share of his full health
     * @return how much of the gauge it took, 0 to 1
     */
    public float damaged(float healthShareLost, FlashTuning tuning) {
        if (refill != FlashModel.Refill.BY_BLOWS) {
            // In the Zone a blow takes time from that instead.
            return 0.0F;
        }
        float before = gauge;
        gauge = FlashModel.afterDamage(before, healthShareLost, isLocked(), tuning);
        if (gauge < 1.0F) {
            // Only where the setting lets damage through a lock: a gauge that is no longer full promises nothing.
            lockTicksLeft = 0;
        }
        return before - gauge;
    }

    /** One game tick has passed. */
    public Turn tick(FlashTuning tuning) {
        idleTicks = oneMore(idleTicks);
        ticksSinceHit = oneMore(ticksSinceHit);
        if (refill != FlashModel.Refill.BY_BLOWS) {
            return rests(tuning);
        }
        if (lockTicksLeft > 0) {
            lockTicksLeft--;
            return lockTicksLeft > 0 ? Turn.NOTHING : lockIsOver(tuning);
        }
        if (gauge >= 1.0F) {
            // Full with no lock running: it was saved full, or set full by a test command.
            lockTicksLeft = FlashModel.lockTicks(tuning);
            return lockTicksLeft > 0 ? Turn.LOCKED : lockIsOver(tuning);
        }
        gauge = FlashModel.drainTick(gauge, idleTicks, false, tuning);
        return Turn.NOTHING;
    }

    /** One tick in the Zone. A gauge that is ready there stays so until a Black Flash spends it or the Zone ends. */
    private Turn rests(FlashTuning tuning) {
        if (isLocked() || zoneIsFull || refill == FlashModel.Refill.STANDS) {
            return Turn.NOTHING;
        }
        restedTicks++;
        gauge = Math.max(gauge, FlashModel.rested(restedTicks, tuning));
        if (gauge < 1.0F) {
            return Turn.NOTHING;
        }
        // One tick less than a whole lock: no blow has filled it, so the very next one may be the Black Flash.
        lockTicksLeft = Math.max(1, FlashModel.lockTicks(tuning) - 1);
        return Turn.LOCKED;
    }

    /** What is left drains like any gauge, but only after the idle time has passed anew: he has just lost a half. */
    private Turn lockIsOver(FlashTuning tuning) {
        gauge = FlashModel.afterLock(tuning);
        idleTicks = 0;
        return Turn.LOCK_OVER;
    }

    /**
     * His Black Flash has landed: the gauge is empty and its lock is over. What he struck last is remembered, so that the next gauge is
     * not filled with the same blows.
     */
    public void spent() {
        gauge = 0.0F;
        lockTicksLeft = 0;
        idleTicks = 0;
        restedTicks = 0;
        ticksSinceHit = LONG_AGO;
    }

    /** He has left the fight for good, as by leaving battle mode: nothing is left, and nothing is remembered. */
    public void clear() {
        gauge = 0.0F;
        lockTicksLeft = 0;
        idleTicks = 0;
        ticksSinceHit = LONG_AGO;
        lastBlows = List.of();
        lastHitRepeated = false;
    }

    private static int oneMore(int ticks) {
        return ticks == LONG_AGO ? LONG_AGO : ticks + 1;
    }
}
