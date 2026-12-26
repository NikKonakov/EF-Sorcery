package com.sorcery.epicfightsorcery.defense;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import javax.annotation.Nullable;

/**
 * What the defence of one player remembers, on the server: until when his next punch is an answer and to what, whom a
 * parry punishes by itself, when he dodged last and whether a second dodge may follow, and whom he has just shoved. His own
 * client keeps one too, for the dodges alone: the stamina bar shows his rest and the price. Plain Java; time is the level's
 * game time in ticks. Kept in {@code SorceryAttachments.DEFENSE_STATE},
 * unsaved and gone after a death.
 */
public final class DefenseState {
    /** How a blow was stopped. It decides which answer the next punch is. */
    public enum Opening {
        BLOCK("a block"),
        /** By the arms of the plain style in its dash; no key was held for it. */
        DASH_BLOCK("a blow blocked in the dash"),
        PARRY("a parry"),
        DODGE("a dodge");

        private final String words;

        Opening(String words) {
            this.words = words;
        }

        /** For the test panel and the fight log. */
        public String words() {
            return words;
        }
    }

    private long answerUntil = Long.MIN_VALUE;
    private Opening opening = Opening.BLOCK;
    private long punishedUntil = Long.MIN_VALUE;
    /** The entity id of whoever was parried, for the Punish that follows by itself. */
    private OptionalInt parried = OptionalInt.empty();
    private boolean byItself;
    private long dodgedAt = Long.MIN_VALUE / 2;
    private int side;
    private long sideUntil = Long.MIN_VALUE;
    private long pairedAt = Long.MIN_VALUE / 2;
    private long secondUntil = Long.MIN_VALUE;
    private boolean inSecond;
    @Nullable
    private Asked asked;
    /** Entity id to the time from which it may be shoved again. */
    private final Map<Integer, Long> shoved = new HashMap<>();

    /** A blow was blocked, parried or dodged: the next punch is the answer for so long. */
    public void open(long now, int ticks, Opening by) {
        if (ticks > 0) {
            this.answerUntil = now + ticks;
            this.opening = by;
        }
    }

    public boolean isOpen(long now) {
        return now < this.answerUntil;
    }

    /** The answer has begun, or a special move has taken its place: one answer for one stopped blow. */
    public void close() {
        this.answerUntil = Long.MIN_VALUE;
    }

    /** What opened the answer, while it is open. */
    public Optional<Opening> opening(long now) {
        return this.isOpen(now) ? Optional.of(this.opening) : Optional.empty();
    }

    /** The answer was a Punish out of the raised guard. One for one blow: until its time would have been over, a click more does nothing. */
    public void punished() {
        this.punishedUntil = this.answerUntil;
        this.byItself = false;
        this.close();
    }

    /** Is a click out of the raised guard one too many after a Punish? Without this whoever clicks fast would punch himself out of his guard. */
    public boolean hasJustPunished(long now) {
        return now < this.punishedUntil;
    }

    /** A blow was parried. @param attacker the entity id of whom the Punish will meet by itself; empty = none follows */
    public void parried(OptionalInt attacker) {
        this.parried = attacker;
    }

    /** Whom the Punish after the last parry is for; empty when none follows it. */
    public OptionalInt parried() {
        return this.parried;
    }

    /** The Punish of a parry begins, without a click of his. */
    public void punishesByItself() {
        this.byItself = true;
    }

    /** Did the last Punish begin without a click? Such a one is only for whom he has parried. */
    public boolean isPunishingByItself() {
        return this.byItself;
    }

    /**
     * Both sides: a dash or a dodge begins. After one to the side a special may follow it ({@code special/SideAfterDodge}).
     *
     * @param side  -1 to the left, 1 to the right, 0 = no other way counts
     * @param ticks until the end of that moment
     */
    public void stepBegins(long now, int side, int ticks) {
        this.side = side;
        this.sideUntil = now + ticks;
    }

    /** -1 or 1 as long as that moment lasts. */
    public int sideJustDodgedTo(long now) {
        return now < this.sideUntil ? this.side : 0;
    }

    /**
     * A dash or dodge begins that is not the second of a pair.
     *
     * @param secondUntil the last tick in which a second one may follow it; anything before {@code now} = none may
     */
    public void begins(DefenseMove move, long now, long secondUntil) {
        if (move.isDodge()) {
            this.dodgedAt = now;
        }
        this.inSecond = false;
        this.secondUntil = secondUntil;
    }

    /** The second of a pair begins: no third one follows, and the longer rest counts from now. */
    public void secondBegins(long now) {
        this.dodgedAt = now;
        this.pairedAt = now;
        this.inSecond = true;
        this.secondUntil = Long.MIN_VALUE;
    }

    /** May the next dash or dodge be the second of a pair? */
    public boolean maySecond(long now) {
        return now <= this.secondUntil;
    }

    /** Was the last dash or dodge the second of a pair? */
    public boolean inSecond() {
        return this.inSecond;
    }

    /** What the player's own client has asked the server for. */
    public record Asked(DefenseMove move, boolean second) {}

    /** On the player's own client. Null = a move that is none of the style's. */
    public void asks(@Nullable Asked move) {
        this.asked = move;
    }

    /** On the player's own client, when the server has let him: what he asked for last. One answer for one press. */
    public Optional<Asked> granted() {
        Optional<Asked> granted = Optional.ofNullable(this.asked);
        this.asked = null;
        return granted;
    }

    /** @param restSeconds from the beginning of one dodge to the next */
    public boolean mayDodge(long now, float restSeconds) {
        return now - this.dodgedAt >= Math.round(restSeconds * 20.0F);
    }

    /** @param restSeconds from the beginning of the second of a pair until he may dash or dodge again */
    public boolean hasRestedFromAPair(long now, float restSeconds) {
        return now - this.pairedAt >= Math.round(restSeconds * 20.0F);
    }

    /** May this one be shoved now? If so he is noted, and not shoved again before {@code restTicks} have passed. */
    public boolean mayShove(int entityId, long now, int restTicks) {
        this.shoved.values().removeIf(until -> until <= now);
        return this.shoved.putIfAbsent(entityId, now + restTicks) == null;
    }
}
