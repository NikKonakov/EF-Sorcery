package com.sorcery.epicfightsorcery.combat.divergent;

import com.sorcery.epicfightsorcery.combat.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.core.data.StyleStep;

/**
 * The rules of the timed hit of the step Mastery (the author: "press the key at the right
 * moment of the attack"; taken by him that day). A tap of the energy key as the fist touches the enemy puts the
 * energy into him together with the fist: at once in place of a second later, stronger, and without the stun of
 * the second impact. So he chooses at every blow: hold the enemy, or hurt him more and let him strike back.
 * <p>
 * The window opens at the touch and not before it. The fastest fists land a tenth of a second after the click, so
 * a window before the touch would mean "press both keys together" for them and real timing only for the slow
 * ones. One tick before the touch still counts, for a hand that is a little early.
 * <p>
 * A tap outside the window is a press like any other ({@code energy/focus/EnergyKey}): nothing is lost but the bonus. A held
 * key never times anything, because the window asks for the moment the key goes down.
 * <p>
 * Plain Java with no Minecraft import and no state, like {@link DivergentFistRules}; {@code TimedHitRulesTest}
 * proves it. The game side is {@link TimedHit}.
 */
public final class TimedHitRules {
    private TimedHitRules() {}

    private static final int TICKS_PER_SECOND = 20;
    private static final int MILLISECONDS_PER_TICK = 50;

    /**
     * For so many ticks after the window a tap is still told to a tester as too late: half a second. Only the
     * fight log reads it.
     */
    public static final int TOLD_TICKS = 10;

    /**
     * For so many ticks before the window a tap is told as too early: a tenth of a second. Kept short on purpose.
     * A key that went down sooner than that was the ordinary way, "energy first, then the blow", and is no miss.
     */
    public static final int TOLD_EARLY_TICKS = 2;

    /**
     * The numbers of the timed hit, copied out of the config ({@code SorceryConfig.TIMED_HIT.tuning()}).
     *
     * @param enabled      {@code timedHit.enabled}
     * @param tapSeconds   {@code timedHit.tapSeconds}: how long after the touch a tap still counts, as he sees it
     * @param earlySeconds {@code timedHit.earlySeconds}: how long before the touch a tap counts already
     * @param lagSeconds   {@code timedHit.lagSeconds}: by how much at most the window grows for a slow connection
     * @param missSeconds  {@code timedHit.missSeconds}: for so long after a press that timed nothing no tap is a timed hit
     * @param damageTimes  {@code timedHit.damageTimes}: the energy of a timed hit is worth this many times its usual damage
     */
    public record Tuning(boolean enabled, float tapSeconds, float earlySeconds, float lagSeconds, float missSeconds,
                         float damageTimes) {
    }

    /** What a tap of the energy key is to the touch of a blow. */
    public enum Tap {
        /** Inside the window: the energy lands now. */
        TIMED,
        /** The key went down a moment too soon, in the last of the wind-up. The blow is an ordinary strengthened attack. */
        EARLY,
        /** The window had closed. The tap is a press for the next blow. */
        LATE,
        /** Too far from the touch to have been meant for it: a held key, the ordinary way "energy first, then the blow", or a press a while after the blow. */
        NOT_MEANT
    }

    /**
     * Can this blow be timed at all? Only an ordinary attack of the bare hands, at Mastery, that took health from a
     * mob which lives on. A special has its own meaning for the key ({@code combat/special/SpecialCharge}), and a punch that
     * kills by itself leaves nothing for the energy to do.
     *
     * @param fist    made with a fist and not with a weapon
     * @param special a blow of a special move, or an ordinary attack that is left out ({@link #canBeTimed(OrdinaryHit)})
     * @param mob     the target is no player: v0.1 is a fight against mobs
     * @param damage  what the punch took
     * @param alive   the target after the punch
     */
    public static boolean canBeTimed(Tuning tuning, StyleStep step, boolean fist, boolean special, boolean mob,
                                     float damage, boolean alive) {
        return tuning.enabled() && step.isAtLeast(StyleStep.MASTERY) && fist && !special && mob && damage > 0.0F && alive;
    }

    /**
     * Which of the ordinary attacks can be timed (the author: "all but the Zone"). The four hits of
     * the series, the hit out of a run, the hit in the air and the counter can. The Zone, the sweep out of the block,
     * cannot: it is a way out and no attack, and a move made for one purpose does not do a second job. The Punish
     * cannot either: it is too light to carry energy at all ({@code energy/focus/FocusCharge}).
     */
    public static boolean canBeTimed(OrdinaryHit blow) {
        return blow != OrdinaryHit.ZONE && blow != OrdinaryHit.PUNISH;
    }

    /**
     * The last tick at which a tap still counts for a blow that touched at {@code touchedAt}: the window itself,
     * and the lag of this player on top ({@link #lagTicks}).
     */
    public static long closesAt(long touchedAt, int pingMillis, Tuning tuning) {
        return touchedAt + Math.max(0, Math.round(tuning.tapSeconds() * TICKS_PER_SECOND)) + lagTicks(pingMillis, tuning);
    }

    /**
     * By how many ticks the window is longer for this player. He sees his own blow later than the server and his tap
     * needs the way back, so the server waits for the way there and back of his connection, and never longer than
     * {@code timedHit.lagSeconds}: a connection worse than that loses the bonus, not the Focus.
     *
     * @param pingMillis the way there and back as the server measures it, in milliseconds
     */
    public static int lagTicks(int pingMillis, Tuning tuning) {
        int most = Math.max(0, Math.round(tuning.lagSeconds() * TICKS_PER_SECOND));
        // Rounded up: half a tick of lag still moves the tap into the next tick.
        int lag = (Math.max(0, pingMillis) + MILLISECONDS_PER_TICK - 1) / MILLISECONDS_PER_TICK;
        return Math.min(lag, most);
    }

    /** For so many ticks after a press of the key that timed nothing no tap is a timed hit. 0 switches the pause off. */
    public static int missTicks(Tuning tuning) {
        return Math.max(0, Math.round(tuning.missSeconds() * TICKS_PER_SECOND));
    }

    /**
     * The pause after a miss (the author: "definitely yes"): is a tap held off because the key went down
     * a moment ago and timed nothing? Without it, mashing the key four times a second would time every blow, since a
     * miss costs nothing else. Every press that times nothing starts the pause again, so whoever keeps mashing never
     * gets a timed hit; a press that was a timed hit starts none, so blow after blow can be timed.
     *
     * @param sinceAPressThatTimedNothing ticks from the last press that timed no blow to this tap; negative for none
     */
    public static boolean isHeldOff(long sinceAPressThatTimedNothing, Tuning tuning) {
        return sinceAPressThatTimedNothing >= 0L && sinceAPressThatTimedNothing < missTicks(tuning);
    }

    /**
     * Does a tap inside the window go to the blow that touched? Not once a special move has begun: from then on
     * the key is the special's ({@code combat/special/SpecialCharge}), also in the moments in which the window of the punch
     * before it is still open.
     *
     * @param specialUnderWay a special move of the player has begun since the touch
     */
    public static boolean goesToTheBlow(Tap tap, boolean specialUnderWay) {
        return tap == Tap.TIMED && !specialUnderWay;
    }

    /** Ticks before the touch at which a tap counts already. */
    public static int earlyTicks(Tuning tuning) {
        return Math.max(0, Math.round(tuning.earlySeconds() * TICKS_PER_SECOND));
    }

    /**
     * Judges one tap against one touch.
     *
     * @param tappedAt  the tick the key went down
     * @param touchedAt the tick the fist took health
     * @param closesAt  {@link #closesAt} of that touch
     */
    public static Tap judge(long tappedAt, long touchedAt, long closesAt, Tuning tuning) {
        if (tappedAt <= touchedAt) {
            long before = touchedAt - tappedAt;
            if (before <= earlyTicks(tuning)) {
                return Tap.TIMED;
            }
            return before <= earlyTicks(tuning) + TOLD_EARLY_TICKS ? Tap.EARLY : Tap.NOT_MEANT;
        }
        if (tappedAt <= closesAt) {
            return Tap.TIMED;
        }
        return tappedAt - closesAt <= TOLD_TICKS ? Tap.LATE : Tap.NOT_MEANT;
    }

    /**
     * By how many ticks a tap missed the window: how much sooner than the first tick that counts, or how much
     * later than the last one. 0 for a tap inside it.
     */
    public static long ticksOff(long tappedAt, long touchedAt, long closesAt, Tuning tuning) {
        long opensAt = touchedAt - earlyTicks(tuning);
        if (tappedAt < opensAt) {
            return opensAt - tappedAt;
        }
        return Math.max(0L, tappedAt - closesAt);
    }

    /** The damage of the energy when it lands with the fist. Never less than the second impact's own. */
    public static float damage(float impactDamage, Tuning tuning) {
        return impactDamage * Math.max(1.0F, tuning.damageTimes());
    }
}
