package com.sorcery.epicfightsorcery.defense;

import java.util.HashMap;
import java.util.Map;

/**
 * What the defence of one player remembers, on the server: until when his next punch is the answer, when he dodged
 * last, and whom he has just shoved. His own client keeps one too, for the last dodge alone: the stamina bar shows
 * his rest. Plain Java; time is the level's game time in ticks. Kept in {@code SorceryAttachments.DEFENSE_STATE},
 * unsaved and gone after a death.
 */
public final class DefenseState {
    private long answerUntil = Long.MIN_VALUE;
    private String why = "";
    private long dodgedAt = Long.MIN_VALUE / 2;
    private boolean asked;
    /** Entity id to the time from which it may be shoved again. */
    private final Map<Integer, Long> shoved = new HashMap<>();

    /** A blow was blocked, parried or dodged: the next punch is the answer for so long. */
    public void open(long now, int ticks, String reason) {
        if (ticks > 0) {
            this.answerUntil = now + ticks;
            this.why = reason;
        }
    }

    public boolean isOpen(long now) {
        return now < this.answerUntil;
    }

    /** The answer has begun, or a special move has taken its place: one answer for one stopped blow. */
    public void close() {
        this.answerUntil = Long.MIN_VALUE;
    }

    /** What opened the answer, for the test panel and the fight log. */
    public String why() {
        return this.why;
    }

    /** A dodge begins. */
    public void dodged(long now) {
        this.dodgedAt = now;
    }

    /** On the player's own client: he asks the server for a dodge, or for a move that needs no rest. */
    public void asks(boolean dodge) {
        this.asked = dodge;
    }

    /** On the player's own client: the server has let him do what he asked for last. */
    public void granted(long now) {
        if (this.asked) {
            this.asked = false;
            this.dodged(now);
        }
    }

    /** @param restSeconds from the beginning of one dodge to the next */
    public boolean mayDodge(long now, float restSeconds) {
        return now - this.dodgedAt >= Math.round(restSeconds * 20.0F);
    }

    /** May this one be shoved now? If so he is noted, and not shoved again before {@code restTicks} have passed. */
    public boolean mayShove(int entityId, long now, int restTicks) {
        this.shoved.values().removeIf(until -> until <= now);
        return this.shoved.putIfAbsent(entityId, now + restTicks) == null;
    }
}
