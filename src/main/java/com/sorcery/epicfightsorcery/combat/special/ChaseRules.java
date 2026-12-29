package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import javax.annotation.Nullable;

/**
 * The rules of the Trickster's special, the chase: a hit has landed, the key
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

    /** Which ordinary hit has landed. It decides the first leap, and in every style what may follow ({@link FollowUps}). */
    public enum Opening {
        /** A hit of the ground combo before its last one. */
        COMBO,
        /** The last hit of the ground combo. */
        LAST,
        /** The knee out of a sprint. */
        SPRINT,
        /** The kick in the air. */
        AIR,
        /** A hit of the ground combo that a guard or a shield has stopped. Only the kick from behind follows it. */
        BLOCKED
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
     * @param leaps          leaps in one chase when each of them is paid, which needs the step {@code special.energyFrom}; the last of them lays the enemy down
     * @param leapsUncharged how many of them are plain: they need neither the energy key nor the Focus
     * @param focusShare     the part of a full Focus each leap that lands takes, 0 to 1
     * @param pauseTicks     without a landed hit for this long a chase is over; and from the start
     *                       of its last leap it takes this long until a new one can begin
     * @param movementKeys   may a held movement key choose the leap after a combo hit?
     */
    public record Limits(int leaps, int leapsUncharged, float focusShare, int pauseTicks, boolean movementKeys) {}

    /**
     * The leap that fits the hit that landed: after the enemy, or the blow that ends the series. The rows are in {@link FollowUps}.
     */
    public static SpecialMove after(Opening landed) {
        return FollowUps.of(FightingStyle.FOLDING, landed, Held.NONE).orElseThrow();
    }

    /**
     * The leap a held movement key asks for after a combo hit: round
     * the enemy, off him, or low round himself. Null when no key says anything.
     */
    @Nullable
    public static SpecialMove towards(Held held) {
        return held == Held.NONE ? null : FollowUps.of(FightingStyle.FOLDING, Opening.COMBO, held).orElse(null);
    }

    /**
     * Does this leap leave the enemy on his feet, so that the next one can follow? The heavy ones throw him away, and
     * Epic Fight counts every hit on somebody who lies on the floor as blocked. Only somebody who blocked the stomp or the top
     * keeps his feet ({@link SpecialHit#staggersWhoeverBlocks}), and there the chase goes on.
     */
    public static boolean leavesHimStanding(SpecialMove leap) {
        return leap != SpecialMove.CHASE_HEADBUTT && leap != SpecialMove.CHASE_STOMP && leap != SpecialMove.CHASE_TOP;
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
     * it, but never the same one twice in a row. {@link FollowUpChoice} asks for the movement key.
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
     * @param paid the next leap can be paid: it would carry energy ({@link SpecialRules#carriesEnergy}). The plain leaps follow without it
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

    /** Of these leaps the special key can only give the next one, so with the energy key on that one needs no second press ({@link LeapsGoOn}). After the push-off it is the long rush. */
    public static boolean goesOnByItself(SpecialMove leap) {
        return leap == SpecialMove.CHASE_START || leap == SpecialMove.CHASE_FORWARD || leap == SpecialMove.CHASE_UP || leap == SpecialMove.CHASE_DOWN
            || leap == SpecialMove.CHASE_STORM;
    }

    /**
     * What a leap takes from the Focus, 0 to 1. The one place for it: the server, the ring at the crosshair and the book's signs ask here
     * ({@code SpecialCharge.priceOfALeap}).
     *
     * @param withTheRush the push off the enemy and the long rush out of it, which are two leaps: more than a full Focus, where one alone takes more than half
     * @param times       how much dearer it is: 1, or more when he has called for it only after the blow before it had met somebody
     */
    public static float price(boolean withTheRush, float times, Limits limits) {
        return withTheRush ? 2.0F * limits.focusShare() : Math.min(1.0F, limits.focusShare() * times);
    }

    /** The leaps that this one is, with what follows it by itself: with Focus for both, the push off the enemy and the long rush are two. */
    public static int leapsIn(SpecialMove leap, boolean paid, float focus, Limits limits) {
        return rushFollows(leap, paid, false, focus, limits) ? 2 : 1;
    }

    /**
     * Does the long rush follow this push off the enemy? It costs a share of the Focus like every leap and counts as one, so
     * the push-off has to be paid, the Focus has to hold both shares, and the chase one more leap.
     *
     * @param paid   the push-off carries energy
     * @param isLast it is the last leap of its chase
     */
    public static boolean rushFollows(SpecialMove leap, boolean paid, boolean isLast, float focus, Limits limits) {
        return leap == SpecialMove.CHASE_OFF && paid && !isLast && SpecialRules.holds(focus, price(true, 1.0F, limits));
    }
}
