package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;

/**
 * What gets at him while he attacks: the one rule for every attack of every style (the author: "an attack can be broken
 * off in its wind-up, that is before it goes through; the defence against it is a block, a parry or a dodge"). For a special:
 * <ol>
 *   <li>The wind-up is open: a blow hurts him, stuns him and pushes him, and the move is over.</li>
 *   <li>Once the blow has begun it comes: from the push-off until it has landed or gone past, a blow at him costs its damage and nothing
 *       else. No stun and no push, so a slime's touch does not take him off his line either.</li>
 *   <li>A special that has hit plays to its end: nobody breaks him off until he is free again, and damage still counts. While the picture
 *       of a blow with weight stands ({@link SpecialHit#isHeavy}), nothing hurts him at all.</li>
 *   <li>A miss gives nothing: when the blow has gone past, he is open until the ending is over.</li>
 * </ol>
 * An ordinary hit has the second line alone ({@link #ofAnOrdinaryHit}): its blow is under way for about a tenth of a second, and after
 * the contact it can be broken off as before.
 * <p>
 * Two things come on top and are named by the clip itself in {@code registry/SorcerySpecials}: the second part of a special in which
 * nothing gets at him ({@link Untouchable}), and Final Blow, which nothing breaks off from the press on
 * ({@link SpecialAnimation#withHyperArmor}; only his own block key ends its wind-up).
 * <p>
 * {@link SpecialProtection#cannotBeBrokenOff} and {@link SpecialProtection#isUntouchable} ask here. Plain Java with no Minecraft import, so
 * {@code ProtectionTest} proves the rule.
 */
public enum Protection {
    /** Open: hurt, stunned and pushed like anybody. */
    NONE,
    /** A blow at him costs its damage and nothing else. */
    CANNOT_BE_BROKEN_OFF,
    /** No damage, no stun and no push. A fall and the void still count. */
    UNTOUCHABLE;

    /**
     * The moments of a clip the rule asks for, in seconds on the clip's own timeline.
     *
     * @param strikes  the attack begins: he pushes off
     * @param lastBlow the window of its last blow closes
     * @param goesOn   the picture moves again after a hit with weight; equal to {@code lastBlow} for every other blow
     * @param heavy    its last blow has weight
     * @param fromThePress nothing breaks it off from its first picture on
     */
    public record Clip(float strikes, float lastBlow, float goesOn, boolean heavy, boolean fromThePress) {}

    /**
     * @param time         seconds in the clip; negative = another one plays
     * @param outcome      what the part that is playing has come to so far
     * @param lastBlowDone the clip's last blow has landed
     * @param free         the attack is over and he can do something again: block, dodge, strike
     * @param secondPart   the clip's own second part holds now ({@link Untouchable#holdsAt})
     */
    public static Protection at(float time, Clip clip, BlowOutcome outcome, boolean lastBlowDone, boolean free, boolean secondPart) {
        if (time < 0.0F) {
            return NONE;
        }
        if (secondPart) {
            return UNTOUCHABLE;
        }
        if (outcome == BlowOutcome.HIT) {
            if (clip.heavy() && lastBlowDone && time < clip.goesOn()) {
                return UNTOUCHABLE;
            }
            return free ? NONE : CANNOT_BE_BROKEN_OFF;
        }
        // Nothing has landed yet. When the last window has closed, it has gone past, or a guard has stopped it.
        float from = clip.fromThePress() ? 0.0F : clip.strikes();
        return time >= from && time < clip.lastBlow() ? CANNOT_BE_BROKEN_OFF : NONE;
    }

    /**
     * An ordinary hit of a series, out of a sprint or in the air, and a counter: while the blow itself is under way.
     *
     * @param time   seconds in the clip
     * @param opens  the hit window of the blow opens
     * @param closes and closes
     */
    public static Protection ofAnOrdinaryHit(float time, float opens, float closes) {
        return time >= opens && time < closes ? CANNOT_BE_BROKEN_OFF : NONE;
    }
}
