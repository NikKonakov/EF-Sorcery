package com.sorcery.epicfightsorcery.special;

import java.util.Optional;
import java.util.OptionalInt;
import javax.annotation.Nullable;

/**
 * One player's chase on the server: how many leaps it has had, whether the Focus was charged, and
 * which leap the key would give at this moment. {@link Chasing} tells it what happens in the game;
 * the choices are in {@link ChaseRules}.
 * <p>
 * A chase begins with an ordinary hit that lands, with a blow the player dodged, or with the slow
 * leap from standing. It is over
 * after its last leap, after a leap that hit nobody, after a blow the player takes, or when no hit
 * has landed for a while. Ordinary hits in between do not count as leaps.
 * <p>
 * Plain Java without a Minecraft import. Time is the level's game time in ticks. Kept in
 * {@code SorceryAttachments.CHASE}: unsaved and gone after a death or a relog.
 */
public final class ChaseState {
    private int leaps;
    @Nullable private SpecialMove last;
    private boolean charged;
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

    /** An ordinary hit of the style landed. */
    void hitLanded(ChaseRules.Opening opening, boolean sentEnergy, float focusLeft, long now, ChaseRules.Limits limits) {
        settle(now, limits);
        if (over) {
            return;
        }
        lastHitAt = now;
        charged |= ChaseRules.isCharged(sentEnergy, focusLeft, limits);
        boolean byKey = limits.movementKeys() && opening == ChaseRules.Opening.COMBO;
        next = ChaseRules.goesOn(leaps, charged, limits)
            ? new LeapChoice(ChaseRules.pick(opening, last), byKey, Optional.ofNullable(last)) : null;
    }

    /**
     * A leap begins. Returns its number in the chase, or 0 for the slow leap when it belongs to
     * none, because the last chase ended a moment ago.
     *
     * @param focus the Focus now, before this leap takes its part of it
     */
    int leapBegins(SpecialMove leap, float focus, long now, ChaseRules.Limits limits) {
        settle(now, limits);
        next = null;
        if (over) {
            return 0;
        }
        leaps++;
        charged |= ChaseRules.isCharged(false, focus, limits);
        last = leap;
        lastLeapAt = now;
        return leaps;
    }

    /** The leap has hit somebody. Asked for each target of it; the second one changes nothing. */
    void leapLanded(long now, ChaseRules.Limits limits) {
        if (over || last == null) {
            return;
        }
        lastHitAt = now;
        // Not "charged" by the energy it sent: a leap takes also the last scrap of the Focus.
        if (ChaseRules.goesOn(leaps, charged, limits)) {
            next = new LeapChoice(ChaseRules.after(last), false, Optional.of(last));
        } else {
            end();
        }
    }

    /** A blow went past the player: the way at that enemy is open, forward only. Nobody was hit, so nothing is charged by it. */
    void enemyMissed(long now, ChaseRules.Limits limits) {
        settle(now, limits);
        if (over) {
            return;
        }
        lastHitAt = now;
        next = ChaseRules.goesOn(leaps, charged, limits)
            ? new LeapChoice(SpecialMove.CHASE_FORWARD, false, Optional.ofNullable(last)) : null;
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

    /** The clip in which the hit landed is over: too late for a leap, but the chase goes on. */
    void tooLate() {
        next = null;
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
        charged = false;
        over = false;
        next = null;
    }

    /** What the key gives now without a movement key, or null when no leap may follow. */
    @Nullable
    public SpecialMove next() {
        return next == null ? null : next.fits();
    }

    /** What the key gives now, for whichever movement key is held; null when no leap may follow. */
    @Nullable
    LeapChoice choice() {
        return next;
    }

    /** Leaps so far, the one that is running included. */
    public int leaps() {
        return leaps;
    }

    public boolean isCharged() {
        return charged;
    }

    public boolean isOver() {
        return over;
    }
}
