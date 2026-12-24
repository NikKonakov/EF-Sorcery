package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import javax.annotation.Nullable;

/**
 * The rules of Mahito's special, the chase (the author's pick of Dec 23): a hit has landed, the key
 * is pressed, and he leaps after the enemy. When the leap lands he may leap again. Which leap comes
 * is decided here, how long a chase lasts in {@link ChaseState}.
 * <p>
 * Plain Java without a Minecraft import, so {@code ChaseRulesTest} proves them without the game.
 */
public final class ChaseRules {
    private ChaseRules() {}

    /** The one style that leaps after an enemy it has hit. */
    public static boolean chases(FightingStyle style) {
        return style == FightingStyle.FOLDING;
    }

    /** Which ordinary hit has landed. It decides the first leap. */
    public enum Opening {
        /** Any hit of the ground combo. */
        COMBO,
        /** The knee out of a sprint. */
        SPRINT,
        /** The kick in the air. */
        AIR
    }

    /**
     * The movement key held together with the special. Only the player's own client knows it, so the
     * client sends it with the press ({@link StyleSpecialSkill}).
     */
    public enum Held {
        /** None, or "forward", also together with a side: whoever runs in and strafes wants the leap forward. */
        NONE,
        LEFT,
        RIGHT,
        BACK,
        SNEAK;

        /** What the five keys together mean. Two that cancel each other count as none. */
        public static Held of(boolean ahead, boolean back, boolean left, boolean right, boolean sneak) {
            if (sneak) {
                return SNEAK;
            }
            if (ahead != back) {
                return ahead ? NONE : BACK;
            }
            return left == right ? NONE : left ? LEFT : RIGHT;
        }

        /** The value the client sent as a number; anything unknown is {@link #NONE}. */
        static Held read(int sent) {
            return sent >= 0 && sent < values().length ? values()[sent] : NONE;
        }
    }

    /**
     * The numbers of a chase, from the config section {@code special.chase}.
     *
     * @param leaps          leaps in one chase when the Focus was charged; the last of them lays the enemy down
     * @param leapsUncharged the same with too little in the Focus
     * @param focusShare     the part of a full Focus each leap that lands takes, 0 to 1
     * @param pauseTicks     without a landed hit for this long a chase is over; and from the start
     *                       of its last leap it takes this long until a new one can begin
     */
    public record Limits(int leaps, int leapsUncharged, float focusShare, int pauseTicks) {}

    /** The leap that fits the hit that landed: after the enemy, under his chin, down on him. */
    public static SpecialMove after(Opening landed) {
        return switch (landed) {
            case COMBO -> SpecialMove.CHASE_FORWARD;
            case SPRINT -> SpecialMove.CHASE_UP;
            case AIR -> SpecialMove.CHASE_DOWN;
        };
    }

    /**
     * The leap a held movement key asks for after a combo hit (the author's pick of Dec 23): round
     * the enemy, off him, or low round himself. Null when no key says anything.
     */
    @Nullable
    public static SpecialMove towards(Held held) {
        return switch (held) {
            case NONE -> null;
            case LEFT, RIGHT -> SpecialMove.CHASE_ROUND;
            case BACK -> SpecialMove.CHASE_OFF;
            case SNEAK -> SpecialMove.CHASE_LOW;
        };
    }

    /** The leap that follows a leap: forward, up, down, forward. After the three with a movement key: forward. */
    public static SpecialMove after(SpecialMove leap) {
        return switch (leap) {
            case CHASE_START, CHASE_FORWARD -> SpecialMove.CHASE_UP;
            case CHASE_UP -> SpecialMove.CHASE_DOWN;
            default -> SpecialMove.CHASE_FORWARD;
        };
    }

    /**
     * The leap the key gives after an ordinary hit when no movement key is held: the one that fits
     * it, but never the same one twice in a row. {@link #steered} asks for the movement key.
     *
     * @param last the leap before, or null when this chase has none yet
     */
    public static SpecialMove pick(Opening landed, @Nullable SpecialMove last) {
        SpecialMove fits = after(landed);
        // The slow leap from standing is the same kick as the one forward.
        boolean again = fits == last || fits == SpecialMove.CHASE_FORWARD && last == SpecialMove.CHASE_START;
        return again ? after(fits) : fits;
    }

    /**
     * The leap the key gives after a combo hit with a movement key held: the one the key asks for,
     * unless it was the last one too.
     *
     * @param fits what {@link #pick} gave
     */
    public static SpecialMove steered(SpecialMove fits, Held held, @Nullable SpecialMove last) {
        SpecialMove wanted = towards(held);
        return wanted == null || wanted == last ? fits : wanted;
    }

    /** May one more leap follow after {@code done} of them? */
    public static boolean goesOn(int done, boolean charged, Limits limits) {
        return done < (charged ? limits.leaps() : Math.min(limits.leapsUncharged(), limits.leaps()));
    }

    /**
     * Does leap number {@code number} lay the enemy down? Only the last one of a full chase: Epic
     * Fight counts every ordinary hit on somebody who lies on the floor as blocked, so an enemy who
     * fell earlier would end the chase.
     */
    public static boolean laysDown(int number, Limits limits) {
        return number >= limits.leaps();
    }

    /**
     * Does this hit show a charged Focus? Either it sent energy itself, which may have emptied the
     * Focus (at the step Lag one punch takes all of it), or enough for a leap is left.
     */
    public static boolean isCharged(boolean sentEnergy, float focusLeft, Limits limits) {
        // The small part is rounding: two thirds of a Focus minus one third.
        return sentEnergy || focusLeft > 0.0F && focusLeft + 0.0005F >= limits.focusShare();
    }
}
