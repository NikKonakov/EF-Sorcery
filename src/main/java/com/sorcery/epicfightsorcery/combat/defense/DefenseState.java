package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.energy.skills.OutburstForm;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;
import javax.annotation.Nullable;

/**
 * What the defence of one player remembers, on the server: until when a key is an answer and to what, whom a parry punishes by itself
 * and what he has pressed until then, when the Zone may come again, when he dodged last and whether a second dodge may follow, and whom
 * he has just shoved. His own client keeps one too, for the dodges, whose rest and price the stamina bar shows, and for how long the
 * special key is a counter or the Zone ({@link #hears}). Plain Java; time is the level's game time in ticks. Kept in {@code SorceryAttachments.DEFENSE_STATE},
 * unsaved and gone after a death.
 */
public final class DefenseState {
    /** How a blow was stopped. It decides which key answers it, and with what. */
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

    /** A key he pressed while the Punish of a parry was still on its way. It counts once that has landed. */
    public enum Kept { NOTHING, ATTACK, SPECIAL }

    private static final int MOST_PING_TICKS = 4;
    private static final double CLEARLY_ON_ONE_SIDE = 0.5;
    /** More ticks than anybody asks about after something is over. */
    private static final int LONG_OVER = 1000;

    /**
     * The time in which a stopped blow can be answered.
     *
     * @param from  the tick of the blow
     * @param until the first tick in which it is too late
     */
    private record Answerable(long from, long until, Opening by) {
        static final Answerable NOTHING = new Answerable(Long.MIN_VALUE, Long.MIN_VALUE, Opening.BLOCK);

        boolean holds(long time) {
            return time >= this.from && time < this.until;
        }
    }

    private Answerable last = Answerable.NOTHING;
    /** The one before it, for a press the server hears of only after the next blow. */
    private Answerable before = Answerable.NOTHING;
    private long pressedAt = Long.MIN_VALUE;
    private Kept kept = Kept.NOTHING;
    private Rest zoneRest = Rest.OVER;
    /** What the cursed energy in the Zone that began last makes of it; empty for a plain one. */
    private Optional<OutburstForm> outburst = Optional.empty();
    /** An Outburst has begun and has not landed. */
    private boolean outburstToLand;
    /** Until when his screen may say that the special key is the Zone. */
    private long zoneShownUntil = Long.MIN_VALUE;
    /** The entity id of whoever was parried, for the Punish that follows by itself. */
    private OptionalInt parried = OptionalInt.empty();
    private boolean byItself;
    private boolean shotOnTheRight;
    private int side;
    private long sideUntil = Long.MIN_VALUE;
    /** The dodges that were used up, in the order in which they come back. Those that are back stay in it until the next one begins. */
    private List<Rest> dodgeRests = List.of();
    private long secondUntil = Long.MIN_VALUE;
    private boolean inSecond;
    /** That of the dash, for a style whose dash has one of its own. */
    private Rest dashRest = Rest.OVER;
    @Nullable
    private Asked asked;
    /** Entity id to the time from which it may be shoved again. */
    private final Map<Integer, Long> shoved = new HashMap<>();

    /**
     * How long a blocked blow can be answered on the server's clock, so that it is {@code seconds} for him, from when he hears it. The way
     * there and back comes on top, but no more than a fifth of a second, and one tick, because a key counts in the tick after it was sent.
     */
    public static int ticksToAnswerABlock(float seconds, int pingMillis) {
        return seconds <= 0.0F ? 0 : Math.round(seconds * 20.0F) + 1 + Math.clamp(Math.round(pingMillis / 50.0F), 0, MOST_PING_TICKS);
    }

    /**
     * For how long his screen may say so, counted from when his client hears of the blow: the {@code seconds} alone. Less where the way there and
     * back is longer than {@link #ticksToAnswerABlock} allows for, so that no sign ever stands there while the key does nothing.
     */
    public static int ticksToShowIt(float seconds, int pingMillis) {
        return Math.max(0, Math.round(seconds * 20.0F) - Math.max(0, Math.round(pingMillis / 50.0F) - MOST_PING_TICKS));
    }

    /** A blow was blocked: for so long he can answer it, with one of two keys. */
    public void openAfterABlock(long now, float seconds, int pingMillis) {
        this.open(now, ticksToAnswerABlock(seconds, pingMillis), Opening.BLOCK);
        this.zoneShownUntil = now + ticksToShowIt(seconds, pingMillis);
    }

    /** A blow was blocked, parried or dodged: for so long it can be answered. The next blow of the same kind prolongs the time. */
    public void open(long now, int ticks, Opening by) {
        if (ticks <= 0) {
            return;
        }
        if (this.isOpen(now) && this.last.by() == by) {
            this.last = new Answerable(this.last.from(), now + ticks, by);
        } else {
            this.before = this.last;
            this.last = new Answerable(now, now + ticks, by);
        }
    }

    public boolean isOpen(long now) {
        return now < this.last.until();
    }

    /** The answer has begun, or a special move has taken its place: one answer for one stopped blow. */
    public void close() {
        this.last = Answerable.NOTHING;
        this.before = Answerable.NOTHING;
    }

    /** What opened the answer, while it is open. */
    public Optional<Opening> opening(long now) {
        return this.isOpen(now) ? Optional.of(this.last.by()) : Optional.empty();
    }

    /** How much longer the special key is the counter of the style: after a parry and nothing else. 0 = it is not. */
    public int counterTicksLeft(long now) {
        return this.last.by() == Opening.PARRY && this.isOpen(now) ? (int) (this.last.until() - now) : 0;
    }

    /** For how many more ticks his screen may say that the special key is the Zone: after a block, while it does not rest. 0 = it is not. */
    public int zoneTicksLeft(long now) {
        return this.last.by() == Opening.BLOCK && this.isOpen(now) && this.mayZone(now) ? (int) Math.max(0L, this.zoneShownUntil - now) : 0;
    }

    /** Ticks until the Zone has rested; below 0 it has been ready for so long. */
    public int zoneRestLeft(long now) {
        return (int) (Math.max(this.zoneRest.until(), now - LONG_OVER) - now);
    }

    /**
     * On the player's own client: what the server says of the two answers that the special key can be. It counts from now.
     *
     * @param counterTicks for how long it is the counter; 0 = it is not
     * @param zoneTicks    the same for the Zone
     * @param restTicks    for how long the Zone rests; 0 = it does not
     */
    public void hears(long now, int counterTicks, int zoneTicks, int restTicks) {
        this.close();
        this.open(now, counterTicks, Opening.PARRY);
        if (zoneTicks > 0) {
            this.open(now, zoneTicks, Opening.BLOCK);
            this.zoneShownUntil = now + zoneTicks;
        }
        if (restTicks > 0 || !this.mayZone(now)) {
            this.zoneRest = new Rest(now, now + restTicks);
        }
    }

    /** On the player's own client: he has clicked in the block, so the Punish is his answer, and nothing on his screen speaks of the Zone any more. */
    public void clicksInTheBlock() {
        if (this.last.by() == Opening.BLOCK) {
            this.close();
        }
    }

    /** The attack key or the special key went down at this time. It is not always now: Epic Fight tells a click from a held key only later. */
    public void pressed(long at) {
        this.pressedAt = at;
    }

    /**
     * What that press answers. A press from before the blow answers nothing, or whoever hammers the key would never have to look. One that fell
     * into the time of the blow before that answers it, though another has come since: in a crowd the next one is there before the server hears of the press.
     */
    public Optional<Opening> answeredByThePress() {
        return Stream.of(this.last, this.before).filter(blow -> blow.holds(this.pressedAt)).map(Answerable::by).findFirst();
    }

    /** The answer was a Punish out of the raised guard. One for one blow. */
    public void punished() {
        this.byItself = false;
        this.close();
    }

    /** A Zone begins, and the next one has to wait for so long. The Punish never waits. */
    public void zoneBegins(long now, int restTicks) {
        this.zoneBegins(now, restTicks, Optional.empty());
    }

    /** @param form what the energy in it makes of it, empty for a plain Zone; asked until the next one begins */
    public void zoneBegins(long now, int restTicks, Optional<OutburstForm> form) {
        this.zoneRest = new Rest(now, now + restTicks);
        this.outburst = form;
        this.outburstToLand = form.isPresent();
        this.close();
    }

    /** True once for each Outburst, when it is asked first after it began. */
    public boolean outburstLands() {
        boolean lands = this.outburstToLand;
        this.outburstToLand = false;
        return lands;
    }

    /** The energy in the Zone that began last. Empty: that one was plain. */
    public Optional<OutburstForm> outburst() {
        return this.outburst;
    }

    public boolean mayZone(long now) {
        return this.zoneRest.isOver(now);
    }

    /** The rest of the Zone, which is that of the Outburst too. */
    public Rest zoneRest() {
        return this.zoneRest;
    }

    /** The next Zone need not wait. */
    public void zoneHasRested() {
        this.zoneRest = Rest.OVER;
    }

    /** A blow was parried. @param attacker the entity id of whom the Punish will meet by itself; empty = none follows */
    public void parried(OptionalInt attacker) {
        this.parried = attacker;
        this.byItself = false;
        this.kept = Kept.NOTHING;
    }

    /** That Punish has landed, or comes no more. @return what he pressed until then */
    public Kept noPunishIsComing() {
        Kept wanted = this.kept;
        this.parried(OptionalInt.empty());
        return wanted;
    }

    /** He pressed this key before that Punish has landed. The last one counts. */
    public void keep(Kept key) {
        this.kept = key;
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
     * Both sides: a dash or a dodge begins. After one to the side a special may follow it ({@code combat/special/SideAfterDodge}).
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
     * A shot is waved aside, or he gets out of its way: on the side it comes from, and when it comes straight at him on one side and the
     * other in turn.
     *
     * @param onHisRight how clearly the shot is on his right: 1 = quite, 0 = straight at him, -1 = quite on his left
     */
    public void meetsAShot(double onHisRight) {
        this.shotOnTheRight = Math.abs(onHisRight) > CLEARLY_ON_ONE_SIDE ? onHisRight > 0.0 : !this.shotOnTheRight;
    }

    /** On which side was the last shot? */
    public boolean isShotOnTheRight() {
        return this.shotOnTheRight;
    }

    /**
     * A rest between two moves.
     *
     * @param from  the tick in which it begins: the move is over, or the dodge used up before this one is back
     * @param until the tick in which it is over
     */
    public record Rest(long from, long until) {
        /** Nothing rests. */
        public static final Rest OVER = new Rest(Long.MIN_VALUE / 2, Long.MIN_VALUE / 2);

        public boolean isOver(long now) {
            return now >= this.until;
        }

        /** 0 as long as he is still moving, 1 = it is over. {@code partialTick} is what has passed of the tick that runs. */
        public float done(long now, float partialTick) {
            return this.isOver(now) ? 1.0F : Math.clamp((now - this.from + partialTick) / (this.until - this.from), 0.0F, 1.0F);
        }

        /** Seconds until it is over, what is left of the move too. */
        public float secondsLeft(long now, float partialTick) {
            return Math.max(0.0F, (this.until - now - partialTick) / 20.0F);
        }
    }

    /**
     * A dash or dodge begins that is not the second of a pair.
     *
     * @param secondUntil the last tick in which a second one may follow it; anything before {@code now} = none may
     */
    public void begins(long now, long secondUntil) {
        this.dodgeRests = this.dodgeRests.stream().filter(rest -> !rest.isOver(now)).toList();
        this.inSecond = false;
        this.secondUntil = secondUntil;
    }

    /**
     * The move that begins uses a dodge up. Beside {@link #begins} or {@link #secondBegins}.
     *
     * @param overAt      the tick in which the move is over
     * @param restSeconds how long the dodge needs from then on, after those that are missing already
     */
    public void usesDodgeUp(long overAt, float restSeconds) {
        if (ticks(restSeconds) > 0) {
            long from = this.dodgeRests.isEmpty() ? overAt : Math.max(overAt, this.dodgeRests.getLast().until());
            this.dodgeRests = Stream.concat(this.dodgeRests.stream(), Stream.of(new Rest(from, from + ticks(restSeconds)))).toList();
        }
    }

    /** The same for the dash that has a rest of its own. */
    public void usesDashUp(long overAt, float restSeconds) {
        this.dashRest = ticks(restSeconds) > 0 ? new Rest(overAt, overAt + ticks(restSeconds)) : Rest.OVER;
    }

    /** Both sides. Every dash and dodge is back at once, those of a pair too: his blow was worth it ({@code combat/special/BlackFlash}). */
    public void restsAreOver() {
        this.dodgeRests = List.of();
        this.dashRest = Rest.OVER;
    }

    /** The rest of the dash. */
    public Rest dashRest() {
        return this.dashRest;
    }

    public boolean mayDash(long now) {
        return this.dashRest.isOver(now);
    }

    /** The second of a pair begins: no third one follows. What the first one has used up comes back with this one. */
    public void secondBegins() {
        this.dodgeRests = List.of();
        this.inSecond = true;
        this.secondUntil = Long.MIN_VALUE;
    }

    /**
     * Both sides: a perfect dodge gives back what the move used ({@code PerfectDodges}). The rest is over at once, and the next dash or
     * dodge is a first move again, not the second of a pair.
     *
     * @param dodges the dodges are back
     * @param dash   the dash that has a rest of its own is back
     */
    public void comesBack(boolean dodges, boolean dash) {
        if (dodges) {
            this.dodgeRests = List.of();
            this.secondUntil = Long.MIN_VALUE;
            if (this.asked != null) {
                // His own client: he has pressed again already, and the server lets it through as a first one.
                this.asked = new Asked(this.asked.move(), false);
            }
        }
        if (dash) {
            this.dashRest = Rest.OVER;
        }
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

    /** How many dodges are used up. They come back one after the other. */
    public int missing(long now) {
        return (int) this.dodgeRests.stream().filter(rest -> !rest.isOver(now)).count();
    }

    /** The rest of the dodge that comes back next; one that is over when none is missing. */
    public Rest nextDodge(long now) {
        return this.dodgeRests.stream().filter(rest -> !rest.isOver(now)).findFirst().orElse(Rest.OVER);
    }

    private static int ticks(float seconds) {
        return Math.round(seconds * 20.0F);
    }

    /** May this one be shoved now? If so he is noted, and not shoved again before {@code restTicks} have passed. */
    public boolean mayShove(int entityId, long now, int restTicks) {
        this.shoved.values().removeIf(until -> until <= now);
        return this.shoved.putIfAbsent(entityId, now + restTicks) == null;
    }
}
