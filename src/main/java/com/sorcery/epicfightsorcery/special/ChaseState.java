package com.sorcery.epicfightsorcery.special;

import java.util.Optional;
import java.util.OptionalInt;
import javax.annotation.Nullable;

/**
 * One player's chase on the server: how many leaps it has had, whether the next one can be paid, and
 * which leap the key would give at this moment. {@link Chasing} tells it what happens in the game;
 * the choices are in {@link ChaseRules}.
 * <p>
 * A chase begins with an ordinary hit that lands, with a blow the player dodged, or with the slow
 * leap from standing. It is over
 * after its last leap, after a leap that hit nobody, after a blow the player takes, or when no hit
 * has landed for a while. Ordinary hits in between do not count as leaps.
 * <p>
 * <b>Every leap is paid for itself</b> (the new rules of the Focus, Dec 25). The plain leaps, one with the
 * config's defaults, need nothing. Each leap after them opens only while the energy key is on and the Focus
 * holds a leap's share, and is asked again when it begins. Until Dec 25 a Focus that was charged once opened
 * all the leaps of the chase, so one short press gave three leaps and paid for one.
 * <p>
 * Plain Java without a Minecraft import. Time is the level's game time in ticks. Kept in
 * {@code SorceryAttachments.CHASE}: unsaved and gone after a death or a relog.
 */
public final class ChaseState {
    private int leaps;
    @Nullable private SpecialMove last;
    /** The next leap can be paid now: the key is on and the Focus holds a leap's share. {@link Chasing} says so every tick. */
    private boolean paid;
    /** How many leaps need no payment, as the config last said. */
    private int plainLeaps = 1;
    private boolean over;
    private long lastHitAt;
    private long lastLeapAt;
    /** What the key gives now; null = no leap may follow. */
    @Nullable private LeapChoice next;

    // For Chasing only: whose blow has just been dodged, the clip in which the hit landed, the recoil clip of a parry that has just
    // been made (in any style; it belongs to no chase), and what the player's client knows of both.
    OptionalInt strikerId = OptionalInt.empty();
    @Nullable String openInClip;
    @Nullable String parryClip;
    @Nullable LeapChoice sentNext;
    @Nullable String sentParryClip;

    /**
     * Can the next leap be paid at this moment? Told every tick, because the key goes on and off and the
     * Focus changes while the way for a leap is open.
     *
     * @param canPay the energy key is on and the Focus holds a leap's share ({@link ChaseRules#canPay})
     */
    void energy(boolean canPay, ChaseRules.Limits limits) {
        paid = canPay;
        plainLeaps = Math.min(limits.leapsUncharged(), limits.leaps());
    }

    /** An ordinary hit of the style landed. */
    void hitLanded(ChaseRules.Opening opening, boolean canPay, long now, ChaseRules.Limits limits) {
        settle(now, limits);
        energy(canPay, limits);
        if (over) {
            return;
        }
        lastHitAt = now;
        boolean byKey = limits.movementKeys() && (opening == ChaseRules.Opening.COMBO || opening == ChaseRules.Opening.LAST);
        // The way is open for as many leaps as a chase has. Whether the next one is given is asked when the key asks: choice().
        next = leaps < limits.leaps() ? new LeapChoice(ChaseRules.pick(opening, last), byKey, Optional.ofNullable(last)) : null;
    }

    /**
     * A leap begins. Returns its number in the chase, or 0 for the special out of standing or a run when it belongs to
     * none: the last chase ended a moment ago, or this leap would have to be paid and is not.
     *
     * @param canPay the energy key was on when it began, and the Focus held a leap's share: this leap carries
     *               energy and takes its share when it lands
     */
    int leapBegins(SpecialMove leap, boolean canPay, long now, ChaseRules.Limits limits) {
        settle(now, limits);
        energy(canPay, limits);
        next = null;
        if (!over && !ChaseRules.goesOn(leaps, canPay, limits)) {
            // The special out of standing or a run, pressed in a chase that has had its plain leaps: it is no way round the price.
            end();
        }
        if (over) {
            return 0;
        }
        leaps++;
        last = leap;
        lastLeapAt = now;
        return leaps;
    }

    /**
     * The leap has hit somebody. Asked for each target of it; the second one changes nothing.
     *
     * @param stands he keeps his feet: another leap can reach him. Thrown away he is out of reach, and no leap follows
     */
    void leapLanded(boolean stands, boolean canPay, long now, ChaseRules.Limits limits) {
        energy(canPay, limits);
        if (over || last == null) {
            return;
        }
        lastHitAt = now;
        if (leaps >= limits.leaps()) {
            end();
        } else if (stands) {
            next = new LeapChoice(ChaseRules.after(last), false, Optional.of(last));
        }
    }

    /** A blow went past the player: the way at that enemy is open, forward only. */
    void enemyMissed(boolean canPay, long now, ChaseRules.Limits limits) {
        settle(now, limits);
        energy(canPay, limits);
        if (over) {
            return;
        }
        lastHitAt = now;
        next = leaps < limits.leaps() ? new LeapChoice(SpecialMove.CHASE_FORWARD, false, Optional.ofNullable(last)) : null;
    }

    /** A leap hit nobody, a blow reached the player, or the last leap is done. */
    void end() {
        next = null;
        if (leaps > 0) {
            // A new one has to wait: see settle.
            over = true;
        } else {
            clear();
        }
    }

    /**
     * The clip in which the hit landed is over: too late for a leap. The chase goes on, unless its next leap
     * had to be paid and could not be: then it is over, as it was after the one leap of an empty Focus.
     */
    void tooLate() {
        next = null;
        if (leaps > 0 && leaps >= plainLeaps && !paid) {
            end();
        }
    }

    /** Time passes: an old chase is forgotten. */
    void settle(long now, ChaseRules.Limits limits) {
        if (isForgotten(now, limits)) {
            clear();
        }
    }

    /** Has nothing happened for so long that the next hit begins a new chase? Changes nothing. */
    boolean isForgotten(long now, ChaseRules.Limits limits) {
        return now - (over ? lastLeapAt : Math.max(lastHitAt, lastLeapAt)) > limits.pauseTicks();
    }

    private void clear() {
        leaps = 0;
        last = null;
        over = false;
        next = null;
    }

    /** What the key gives now without a movement key, or null when no leap may follow. */
    @Nullable
    public SpecialMove next() {
        LeapChoice given = choice();
        return given == null ? null : given.fits();
    }

    /**
     * What the key gives now, for whichever movement key is held; null when no leap may follow: the way is
     * not open, or the next leap has to be paid and cannot be at this moment.
     */
    @Nullable
    LeapChoice choice() {
        return next != null && (leaps < plainLeaps || paid) ? next : null;
    }

    /** Is the way open for a leap, paid for or not? {@link Chasing} closes it in time also while the leap cannot be paid. */
    boolean isWayOpen() {
        return next != null;
    }

    /** Leaps so far, the one that is running included. */
    public int leaps() {
        return leaps;
    }

    /** The next leap can be paid at this moment. For the fight log and the test panel. */
    public boolean canPayNext() {
        return paid;
    }

    public boolean isOver() {
        return over;
    }
}
