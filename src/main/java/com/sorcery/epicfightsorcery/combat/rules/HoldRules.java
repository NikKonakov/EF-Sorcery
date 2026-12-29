package com.sorcery.epicfightsorcery.combat.rules;

import java.util.UUID;

/**
 * How long one enemy may be held in a stun, and when he gets his turn (an
 * enemy is held while the answer to him runs, and never for ever). One object per enemy, kept by
 * {@link HoldStun}, which has the game's side of it.
 * <p>
 * The rules:
 * <ul>
 *   <li>Only a <b>contact</b> begins a hold: his blow was blocked or parried, or a punch landed on him.</li>
 *   <li>The next attack of the same player, begun while he is held, <b>prolongs</b> the hold until that
 *       attack lands. Each contact allows this once: an attack that does not land leads to no other.</li>
 *   <li>A special may still end the series out of the pause after the <b>last hit</b>: begun while that hit's stun
 *       runs, it prolongs it until it lands, and his turn waits that long. An ordinary punch does not.</li>
 *   <li>A hold that comes from a <b>defence</b>, not from a hit of the series, is prolonged only by such a hit or a counter
 *       ({@link #byDefence}). A special begun in it finds him free again before it lands. Otherwise a parry would give a whole
 *       heavy blow for nothing, and to wait would be worth more than to attack.</li>
 *   <li>A blow after which the attack <b>goes on</b> is a contact too: a special with another blow to come, a leap
 *       of the Trickster's chase. It even takes back a turn, because the series is not over after all.</li>
 *   <li>All holds in a row together have a <b>limit</b>. After it, after the last hit of a series and after the
 *       last blow of a special it is <b>his turn</b>: for a moment nothing here holds him. After the limit
 *       nothing takes the turn back, and no stun of this mod reaches into it ({@link #mostTicks}).</li>
 *   <li>Whoever was <b>thrown</b> on his back is not thrown again before he has stood free for as long as a turn, or
 *       his own blow has arrived. A punch or a stun in that time begins it anew. Otherwise the same throw again and
 *       again, with punches in between, would keep him from striking.</li>
 *   <li>When his own blow arrives he has <b>acted</b>: his turn is over, and the count starts again.</li>
 * </ul>
 * Every hold is a number of ticks that was fixed when it began. Nobody has to end it, so it also ends when
 * the attack is broken off, or the player dies, leaves or changes the style.
 * <p>
 * Plain Java with no Minecraft import, so {@code HoldRulesTest} can prove the rules without a game.
 */
public final class HoldRules {

    /**
     * The numbers of the config section {@code hold}, in ticks.
     *
     * @param inARow the most ticks of hold before he gets his turn, at least 1
     * @param turn   how long his turn is, at least 1
     */
    public record Limits(int inARow, int turn) {
        public Limits {
            inARow = Math.max(1, inARow);
            turn = Math.max(1, turn);
        }
    }

    /** Long ago, and far enough from the smallest number that adding to it is safe. */
    private static final long NEVER = Long.MIN_VALUE / 2;

    /** The hold ends when the game's clock reaches this tick. */
    private long heldUntil = NEVER;
    /** Something else stuns him until this tick: a late hit, a special, a knockdown. */
    private long stunnedUntil = NEVER;
    /** Ticks he was held since he last had a chance to act, counted to the end of the hold that runs. */
    private int heldInARow;
    /** His turn ends at this tick. It begins when {@link #heldUntil} is reached. {@link #NEVER} when he has none. */
    private long turnUntil = NEVER;
    /** He is up again from the last throw at this tick; {@link #NEVER} when that no longer matters. */
    private long upAgainAt = NEVER;
    /** Whose next attack prolongs the hold; null when nobody's does. */
    private UUID mayProlong;
    /** Whose special may still end the series after its last hit; null when nobody's may. */
    private UUID mayEndIt;
    /** The hold that runs was given by a defence: a block, a parry, or the blow that answers one. */
    private boolean byDefence;
    /** Whose attack he is held for until it lands; null when no attack has made the hold longer. */
    private UUID heldFor;

    /** He was blocked, parried or hit by this player. Returns how many ticks he is held from now, 0 for not at all. */
    public int contact(long now, UUID player, int ticks, Limits limits) {
        if (ticks <= 0 || !mayBeHeld(now)) {
            return 0;
        }
        forgetTheThrowIfHeStood(now, limits);
        boolean hadHisTurn = this.turnUntil != NEVER;
        if (hadHisTurn || now >= freeSince() + limits.turn()) {
            // Free for as long as a whole turn: he had his chance.
            this.heldInARow = 0;
            this.turnUntil = NEVER;
        }
        int granted = hold(now, ticks, limits);
        this.mayProlong = granted > 0 ? player : null;
        this.mayEndIt = null;
        this.heldFor = null;
        this.byDefence = false;
        return granted;
    }

    /**
     * The same, but for his defence: this player has blocked or parried his blow, or has answered it with the Punish, the Zone or
     * the counter. Only the series goes on from here, see {@link #isByDefence}.
     */
    public int byDefence(long now, UUID player, int ticks, Limits limits) {
        int granted = contact(now, player, ticks, limits);
        this.byDefence = granted > 0;
        return granted;
    }

    /** Does the hold that runs come from a defence? Then no special and no hit out of a run or in the air may prolong it. */
    public boolean isByDefence() {
        return this.byDefence;
    }

    /**
     * A blow of this player landed, and the attack goes on: the next one may come in {@code ticks}. A contact, also
     * in the enemy's turn, which begins again after the last blow. Only the limit stands above it. Returns how many
     * ticks he is held from now, 0 for not at all.
     */
    public int goesOn(long now, UUID player, int ticks, Limits limits) {
        if (ticks > 0 && !mayBeHeld(now) && this.heldInARow < limits.inARow()) {
            this.turnUntil = NEVER;
        }
        return contact(now, player, ticks, limits);
    }

    /**
     * The first half of a blow of this player landed, and the second follows by itself in {@code ticks}: the touch of the
     * slide, then its kick. The two count as one blow, so neither the limit nor his turn comes between them; the turn waits.
     * Returns how many ticks he is held from now.
     */
    public int halfABlow(long now, UUID player, int ticks, Limits limits) {
        int granted = goesOn(now, player, ticks, limits);
        if (granted < ticks) {
            beginTurnAt(now, now + ticks, limits);
        }
        return Math.max(granted, ticks);
    }

    /**
     * This player begins an attack that lands in {@code ticks}. Returns how many ticks he is held from now,
     * or 0 when the hold stays as it is: long enough already, not this player's, or over.
     */
    public int prolong(long now, UUID player, int ticks, Limits limits) {
        if (!player.equals(this.mayProlong) || !isHeld(now) || !mayBeHeld(now)) {
            return 0;
        }
        this.mayProlong = null;
        int granted = now + ticks > this.heldUntil ? hold(now, ticks, limits) : 0;
        this.heldFor = granted > 0 ? player : this.heldFor;
        return granted;
    }

    /**
     * The same for a special. It also prolongs the stun of the last hit of a series, once. His turn is not taken
     * back, it only waits, so it comes right after the special also when that misses.
     */
    public int prolongBySpecial(long now, UUID player, int ticks, Limits limits) {
        if (!player.equals(this.mayEndIt) || !isHeld(now) || mayBeHeld(now)) {
            return prolong(now, player, ticks, limits);
        }
        this.mayEndIt = null;
        int granted = Math.min(ticks, limits.inARow() - (this.heldInARow - ticksLeft(now)));
        if (now + granted <= this.heldUntil) {
            return 0;
        }
        beginTurnAt(now, now + granted, limits);
        this.heldFor = player;
        return granted;
    }

    /** The last hit of this player's series landed: {@link #seriesOver}, but a special of his may still end it. */
    public void lastHit(long now, UUID player, int stunTicks, Limits limits) {
        seriesOver(now, stunTicks, limits);
        this.mayEndIt = player;
    }

    /** The last blow of a special landed and stunned him for this long. After that it is his turn. */
    public void seriesOver(long now, int stunTicks, Limits limits) {
        if (stunTicks <= 0 && !mayBeHeld(now)) {
            return; // It is his turn already, and that blow did not stun him: the turn does not begin anew.
        }
        beginTurnAt(now, Math.max(this.heldUntil, now + Math.max(0, stunTicks)), limits);
        this.mayEndIt = null;
    }

    /** What he was held for does not come any more: he is free in so many ticks, and then it is his turn. */
    public void letGo(long now, int ticks, Limits limits) {
        beginTurnAt(now, now + Math.min(ticks, ticksLeft(now)), limits);
        this.mayEndIt = null;
        this.heldFor = null;
    }

    /** Is he held only because an attack of this player is on its way? */
    public boolean isHeldForAnAttackOf(UUID player, long now) {
        return isHeld(now) && player.equals(this.heldFor);
    }

    /** Something else stunned him. That is no chance to act; and if it is his turn, the turn waits until he can move. */
    public void stunnedByOther(long now, int ticks, Limits limits) {
        forgetTheThrowIfHeStood(now, limits);
        this.stunnedUntil = Math.max(this.stunnedUntil, now + ticks);
        if (now < this.turnUntil) {
            beginTurnAt(now, Math.max(this.heldUntil, now + ticks), limits);
        }
    }

    /** He was thrown on his back and gets up in so many ticks. */
    public void thrown(long now, int lies) {
        this.upAgainAt = now + lies;
    }

    /** The throw that has just begun does not come: he keeps his feet, and nothing of it counts. */
    public void throwTakenBack(long now, Limits limits) {
        letGo(now, 0, limits);
        this.stunnedUntil = Math.min(this.stunnedUntil, now);
        this.upAgainAt = NEVER;
    }

    /** False while he lies, and until he has stood free for as long as a turn. */
    public boolean mayBeThrown(long now, Limits limits) {
        return this.upAgainAt == NEVER || now >= Math.max(this.upAgainAt, freeSince()) + limits.turn();
    }

    /** Asked before every new stun: once he has stood long enough, the throw before it no longer matters. */
    private void forgetTheThrowIfHeStood(long now, Limits limits) {
        if (mayBeThrown(now, limits)) {
            this.upAgainAt = NEVER;
        }
    }

    /** The tick at which the last hold and the last other stun are both over. */
    private long freeSince() {
        return Math.max(this.heldUntil, this.stunnedUntil);
    }

    /** His own blow has arrived, whether it was blocked, parried or got through. */
    public void acted(long now) {
        this.heldUntil = Math.min(this.heldUntil, now);
        this.turnUntil = NEVER;
        this.upAgainAt = NEVER;
        this.heldInARow = 0;
        this.mayProlong = null;
        this.mayEndIt = null;
    }

    public boolean isHeld(long now) {
        return now < this.heldUntil;
    }

    /** Ticks this hold still lasts, 0 when he is free. A shorter stun from something else must not cut it. */
    public int ticksLeft(long now) {
        return (int) Math.max(0L, this.heldUntil - now);
    }

    /**
     * How many ticks a stun from now may last at most, for every stun of the mod that is no hold. Before the limit in
     * a row: as many as it likes. Once the limit is used up: what is left of the last hold, and 0 in the turn after
     * it. Without this a second impact with every punch would push his turn away again and again.
     */
    public int mostTicks(long now, Limits limits) {
        return !mayBeHeld(now) && this.heldInARow >= limits.inARow() ? ticksLeft(now) : Integer.MAX_VALUE;
    }

    /** False from the moment his turn is certain, also while the last stun before it still runs. */
    public boolean mayBeHeld(long now) {
        return now >= this.turnUntil;
    }

    private int hold(long now, int ticks, Limits limits) {
        // What was promised beyond this moment is replaced, not added to: the longer one counts, never the sum.
        int before = this.heldInARow - ticksLeft(now);
        int granted = Math.min(ticks, limits.inARow() - before);
        if (granted <= 0) {
            beginTurnAt(now, now, limits);
            return 0;
        }
        holdUntil(now, now + granted);
        if (this.heldInARow >= limits.inARow()) {
            beginTurnAt(now, this.heldUntil, limits);
        }
        return granted;
    }

    private void holdUntil(long now, long tick) {
        this.heldInARow += (int) (tick - now) - ticksLeft(now);
        this.heldUntil = tick;
    }

    private void beginTurnAt(long now, long tick, Limits limits) {
        holdUntil(now, tick);
        this.turnUntil = tick + limits.turn();
        this.mayProlong = null;
    }
}
