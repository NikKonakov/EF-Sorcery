package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.special.StrengthenedRules.Kind;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;

/**
 * What does a press give? The one answer to it: a special of this kind, with the energy key pressed then or not at all, so many ticks before its blow, with so
 * much Focus, a gauge that is full or not, in the Zone or not. The author's rules, and nothing of how a move looks or what it does.
 * <p>
 * Whoever asks brings the facts, also those that only the world knows (is somebody there, is there room). Every time is in ticks and counts from the moment of
 * the press: what is not over then counts, however long the Focus still needs. {@link PressFacts} brings them on the server. Plain Java without a Minecraft import, so {@code PressDecisionTest} walks
 * through every combination without the game.
 * <p>
 * Not in here: the very first Black Flash, which is thrown like dice; what was shot at a stance; and every blow that is no special.
 */
public final class PressDecision {
    private PressDecision() {}

    /** A time that never comes. */
    public static final int NEVER = Integer.MAX_VALUE;

    /** Which blow of a special can be a Black Flash. */
    public enum Flash {
        NONE,
        ITS_BLOW,
        /** Push Off itself is none: the long rush that follows it is. */
        WHAT_FOLLOWS,
        /** Liver Blow: the first hook, or the second one when the Focus was called only after the first. That one takes the Focus. */
        ITS_BLOW_OR_THE_SECOND
    }

    /**
     * What is true of a special wherever it is used.
     *
     * @param hasANewPart      with Focus it becomes something else ({@link Strengthened#changes}); every other one carries the energy in a late second impact
     * @param opensTheNextLeap Trickster: a press in it is also for the leap after it ({@link ChaseRules#goesOnByItself})
     */
    public record Move(Kind kind, boolean hasANewPart, Flash flash, boolean opensTheNextLeap) {
        /** This special in this style. */
        public static Move of(SpecialMove move, FightingStyle style, Kind kind, boolean hasANewPart) {
            Flash flash = !FlashMove.leadsToOne(move, style) ? Flash.NONE : !FlashMove.canDeliver(move, style) ? Flash.WHAT_FOLLOWS
                : move == SpecialMove.LIVER_BLOW ? Flash.ITS_BLOW_OR_THE_SECOND : Flash.ITS_BLOW;
            return new Move(kind, hasANewPart, flash, ChaseRules.goesOnByItself(move));
        }
    }

    /** When the energy key was pressed. */
    public enum When {
        NOT_AT_ALL,
        BEFORE_IT_BEGAN,
        WHILE_IT_RUNS
    }

    /**
     * @param sinceItBegan   ticks from the beginning of the special to the press; only for one while it runs
     * @param untilTheFocus  ticks that the Focus needs from the press on
     * @param hasItsEnergy   an earlier press has brought this special its energy already
     */
    public record Press(When when, int sinceItBegan, int untilTheFocus, boolean hasItsEnergy) {
        public static final Press NONE = new Press(When.NOT_AT_ALL, 0, 0, false);
    }

    /**
     * Where the special is at the press.
     *
     * @param startEnds         ticks from its beginning in which a slow one takes Focus ({@link StrengthenedRules#ticksOfTheStart})
     * @param untilItsBlow      ticks until its last blow, for one that opens a leap its first, in the time of its clip; 0 in the tick in which it lands, below that it has landed. A stance has
     *                          it before it as long as he waits: {@link #NEVER}
     * @param untilItIsSettled  ticks until it is settled that it stays an ordinary one: 0 or less where the two differ from their first picture on, and it runs
     * @param untilTheFollowUp  ticks until the blow of what would follow
     * @param lateTicks         ticks after its blow in which what follows can still be called; {@link #NEVER} for one with an end of its own, as the flip of the Push Off:
     *                          then followUpIsOpen says when that is over
     * @param newPartIsOfUse    the new part would do something to whoever is there; with a golem or no room it would not
     * @param followUpIsOpen    its blow has met somebody whom the follow-up reaches
     * @param isOneOfTheZone    without Focus it is the move of the Zone here ({@link ZoneForm}); one that runs: it is that one
     */
    public record Moment(int startEnds, int untilItsBlow, int untilItIsSettled, int untilTheFollowUp, int lateTicks, boolean newPartIsOfUse, boolean followUpIsOpen,
        boolean isOneOfTheZone) {}

    /**
     * What he has. Shares of the Focus, 0 to 1, without what this special has filled itself.
     *
     * @param hasTheStep        his style is far enough for specials with energy
     * @param price             of a special with energy
     * @param priceOfTheNewPart what the Focus has to hold for it; more than the price where two leaps come of one press
     * @param latePrice         of the follow-up alone
     * @param gaugeStaysFull    ticks for which the next Black Flash stays ready; 0 when it is not, or the Zone takes no more
     */
    public record Stock(boolean hasTheStep, float focus, float price, float priceOfTheNewPart, float latePrice, int gaugeStaysFull) {
        private boolean holds(float share) {
            return SpecialRules.holds(focus, share);
        }

        private boolean isFullFor(int ticks) {
            return gaugeStaysFull > 0 && gaugeStaysFull >= ticks;
        }
    }

    public record Facts(Move move, Press press, Moment moment, Stock stock) {}

    /** What comes of it. */
    public enum Comes {
        ORDINARY,
        /** The whole strengthened special. */
        STRENGTHENED,
        /** Energy without a new part: the late second impact. */
        A_LATE_IMPACT,
        /** The move stays as it was, and what follows it comes. */
        THE_FOLLOW_UP_ALONE,
        BLACK_FLASH,
        THE_MOVE_OF_THE_ZONE,
        /** Nothing in this special. The press is for what he does next. */
        IT_WAITS_FOR_THE_NEXT;

        /** Has the press done something in this special? */
        public boolean isEnergy() {
            return this == STRENGTHENED || this == A_LATE_IMPACT || this == THE_FOLLOW_UP_ALONE || this == BLACK_FLASH;
        }
    }

    /** What he is told, because the press has not brought what he wanted. */
    public enum Told {
        NOTHING,
        TOO_LATE,
        TOO_LITTLE_FOCUS
    }

    /**
     * @param told          that it was in vain, or not all of it came
     * @param takes         share of the Focus that goes, when it comes and meets somebody
     * @param theFocusComes ticks from the press on until the Focus is there: at once where the blow would be sooner
     */
    public record Answer(Comes comes, Told told, float takes, int theFocusComes) {
        private static Answer free(Comes comes, Told told) {
            return new Answer(comes, told, 0.0F, 0);
        }
    }

    public static Answer of(Facts facts) {
        return switch (facts.press.when) {
            case NOT_AT_ALL -> withoutFocus(facts, Told.NOTHING);
            case BEFORE_IT_BEGAN -> facts.stock.hasTheStep ? beforeItsBlow(facts) : withoutFocus(facts, Told.NOTHING);
            case WHILE_IT_RUNS -> whileItRuns(facts);
        };
    }

    private static Answer withoutFocus(Facts facts, Told told) {
        if (facts.moment.isOneOfTheZone) {
            return Answer.free(Comes.THE_MOVE_OF_THE_ZONE, told);
        }
        // Whoever waits for a blow has spent his strength already: his answer is one without Focus too.
        boolean isFree = facts.move.kind == Kind.WAITS && facts.move.flash != Flash.NONE && facts.stock.isFullFor(1);
        return Answer.free(isFree ? Comes.BLACK_FLASH : Comes.ORDINARY, told);
    }

    private static Answer whileItRuns(Facts facts) {
        Moment moment = facts.moment;
        Press press = facts.press;
        if (!facts.stock.hasTheStep || press.hasItsEnergy || moment.isOneOfTheZone) {
            return Answer.free(Comes.IT_WAITS_FOR_THE_NEXT, Told.NOTHING);
        }
        if (moment.untilItsBlow <= 0) {
            return afterItsBlow(facts);
        }
        if (facts.move.kind == Kind.SLOW && press.sinceItBegan > moment.startEnds) {
            return Answer.free(Comes.ORDINARY, Told.TOO_LATE);
        }
        // So close to the blow of a leap he has the next one in mind.
        return facts.move.opensTheNextLeap && press.untilTheFocus >= moment.untilItsBlow ? Answer.free(Comes.IT_WAITS_FOR_THE_NEXT, Told.NOTHING) : beforeItsBlow(facts);
    }

    private static Answer beforeItsBlow(Facts facts) {
        Move move = facts.move;
        Moment moment = facts.moment;
        Stock stock = facts.stock;
        if (!stock.holds(stock.price)) {
            return withoutFocus(facts, Told.TOO_LITTLE_FOCUS);
        }
        boolean mayTurn = move.hasANewPart && moment.newPartIsOfUse && (facts.press.when == When.BEFORE_IT_BEGAN || moment.untilItIsSettled > 0);
        boolean isPaid = stock.holds(stock.priceOfTheNewPart);
        boolean isAFlash = switch (move.flash) {
            case NONE -> false;
            case ITS_BLOW, ITS_BLOW_OR_THE_SECOND -> stock.isFullFor(moment.untilItsBlow == NEVER ? 1 : moment.untilItsBlow);
            case WHAT_FOLLOWS -> mayTurn && isPaid && stock.isFullFor(moment.untilTheFollowUp);
        };
        if (isAFlash) {
            // The push-off before a long rush costs its own share; the rush costs none then.
            return new Answer(Comes.BLACK_FLASH, Told.NOTHING, move.flash == Flash.WHAT_FOLLOWS ? stock.price : 0.0F, inTimeFor(facts, moment.untilItsBlow));
        }
        if (mayTurn && isPaid) {
            int parts = facts.press.when == When.BEFORE_IT_BEGAN ? moment.untilItsBlow : Math.min(moment.untilItsBlow, moment.untilItIsSettled);
            return new Answer(Comes.STRENGTHENED, Told.NOTHING, stock.priceOfTheNewPart, inTimeFor(facts, parts));
        }
        return new Answer(Comes.A_LATE_IMPACT, mayTurn ? Told.TOO_LITTLE_FOCUS : Told.NOTHING, stock.price, inTimeFor(facts, moment.untilItsBlow));
    }

    /** The press was in time, so it is not lost because the Focus needs a moment. */
    private static int inTimeFor(Facts facts, int ticks) {
        return facts.press.untilTheFocus < ticks ? facts.press.untilTheFocus : 0;
    }

    private static Answer afterItsBlow(Facts facts) {
        Move move = facts.move;
        Moment moment = facts.moment;
        Stock stock = facts.stock;
        // A quick one takes a press until its blow lands, and that tick is one of them where its new part comes after the blow (Return Blow, Hammer).
        boolean isOver = move.kind == Kind.WITH_A_FOLLOW_UP ? -moment.untilItsBlow > moment.lateTicks : move.kind != Kind.FAST || moment.untilItsBlow < 0;
        if (isOver || !move.hasANewPart || move.opensTheNextLeap || !moment.followUpIsOpen) {
            return Answer.free(Comes.IT_WAITS_FOR_THE_NEXT, Told.NOTHING);
        }
        if (!stock.holds(stock.latePrice)) {
            return Answer.free(Comes.ORDINARY, Told.TOO_LITTLE_FOCUS);
        }
        int comesIn = inTimeFor(facts, moment.untilTheFollowUp);
        boolean isFull = stock.isFullFor(moment.untilTheFollowUp);
        if (isFull && move.flash == Flash.WHAT_FOLLOWS) {
            return new Answer(Comes.BLACK_FLASH, Told.NOTHING, 0.0F, comesIn);
        }
        // He has seen the first hook land by then, so this Black Flash is not free.
        return new Answer(isFull && move.flash == Flash.ITS_BLOW_OR_THE_SECOND ? Comes.BLACK_FLASH : Comes.THE_FOLLOW_UP_ALONE, Told.NOTHING, stock.latePrice, comesIn);
    }
}
