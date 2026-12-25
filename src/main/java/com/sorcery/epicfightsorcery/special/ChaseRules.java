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
        /** A hit of the ground combo before its last one. */
        COMBO,
        /** The last hit of the ground combo. */
        LAST,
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
     * @param leaps          leaps in one chase when each of them is paid; the last of them lays the enemy down
     * @param leapsUncharged how many of them are plain: they need neither the energy key nor the Focus
     * @param focusShare     the part of a full Focus each leap that lands takes, 0 to 1
     * @param pauseTicks     without a landed hit for this long a chase is over; and from the start
     *                       of its last leap it takes this long until a new one can begin
     * @param movementKeys   may a held movement key choose the leap after a combo hit?
     */
    public record Limits(int leaps, int leapsUncharged, float focusShare, int pauseTicks, boolean movementKeys) {}

    /**
     * The leap that fits the hit that landed: after the enemy, the blow that ends the series, under his chin, and out of the
     * air the storm of kicks.
     */
    public static SpecialMove after(Opening landed) {
        return switch (landed) {
            case COMBO -> SpecialMove.CHASE_FORWARD;
            case LAST -> SpecialMove.CHASE_HEADBUTT;
            case SPRINT -> SpecialMove.CHASE_UP;
            case AIR -> SpecialMove.CHASE_STORM;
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

    /**
     * Does this leap leave the enemy on his feet, so that the next one can follow? The heavy ones throw him away, and
     * Epic Fight counts every hit on somebody who lies on the floor as blocked. Only into a raised guard they do not:
     * that breaks, he staggers where he stands ({@link SpecialHit#staggersWhoeverBlocks}), and the chase goes on.
     */
    public static boolean leavesHimStanding(SpecialMove leap) {
        return leap != SpecialMove.CHASE_HEADBUTT && leap != SpecialMove.CHASE_STOMP;
    }

    /** The leap that follows a leap: forward, up, down, forward. After the others: forward. */
    public static SpecialMove after(SpecialMove leap) {
        return switch (leap) {
            case CHASE_START, CHASE_FORWARD -> SpecialMove.CHASE_UP;
            case CHASE_UP -> SpecialMove.CHASE_DOWN;
            default -> SpecialMove.CHASE_FORWARD;
        };
    }

    /**
     * The leap the key gives after an ordinary hit when no movement key is held: the one that fits
     * it, but never the same one twice in a row. {@link LeapChoice} asks for the movement key.
     *
     * @param last the leap before, or null when this chase has none yet
     */
    public static SpecialMove pick(Opening landed, @Nullable SpecialMove last) {
        SpecialMove fits = after(landed);
        // The first leap out of a run is the same kick as the one forward.
        boolean again = fits == last || fits == SpecialMove.CHASE_FORWARD && last == SpecialMove.CHASE_START;
        return again ? after(fits) : fits;
    }

    /**
     * May one more leap follow after {@code done} of them?
     *
     * @param paid the next leap can be paid: {@link #canPay}. The plain leaps follow without it
     */
    public static boolean goesOn(int done, boolean paid, Limits limits) {
        return done < (paid ? limits.leaps() : Math.min(limits.leapsUncharged(), limits.leaps()));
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
     * Can a leap be paid? Only with the energy key on, and only while the Focus holds the share of one leap.
     * Every leap asks for itself (the new rules of the Focus): a punch that sent energy, or a Focus that was
     * full a moment ago, pays for nothing.
     */
    public static boolean canPay(boolean keyOn, float focus, Limits limits) {
        // The small part is rounding: two thirds of a Focus minus one third.
        return keyOn && focus > 0.0F && focus + 0.0005F >= limits.focusShare();
    }

    /**
     * Does the long rush follow this push off the enemy? It costs a share of the Focus like every leap and counts as one, so
     * the push-off has to be paid, the Focus has to hold both shares, and the chase one more leap.
     *
     * @param paid   the push-off carries energy
     * @param isLast it is the last leap of its chase
     */
    public static boolean rushFollows(SpecialMove leap, boolean paid, boolean isLast, float focus, Limits limits) {
        return leap == SpecialMove.CHASE_OFF && paid && !isLast && canPay(true, focus - limits.focusShare(), limits);
    }
}
