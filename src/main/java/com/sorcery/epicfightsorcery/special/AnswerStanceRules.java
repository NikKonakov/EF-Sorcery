package com.sorcery.epicfightsorcery.special;

/**
 * Base's answer stance as plain rules (the author took it: on Shift + special Base raises his forearms, and a blow he catches from the
 * front is answered by itself with the three blows of Return Blow).
 * <p>
 * <b>Only the rules are here. No key gives the stance yet:</b> the clip of the pose he holds while he waits is not in the mod ({@link #HELD_POSE_IS_THERE}),
 * and no other clip stands in for it. Whoever wires it reads the rule from here: how long he waits, what he catches, what follows, and
 * that it shares its rest with Return Blow. How long he waits and how long he stands open are settings, {@code notUsedYet.answerStance}
 * until somebody wires it. Plain Java, no Minecraft import: {@code AnswerStanceRulesTest} proves it.
 */
public final class AnswerStanceRules {
    private AnswerStanceRules() {}

    /** The clip of the held pose is not in the mod. Until it is, nothing in the game may start the stance. */
    public static final boolean HELD_POSE_IS_THERE = false;

    /** The stance is a second way into this special, so both ways rest together: whichever began, neither comes until the rest is over. */
    public static final SpecialMove RESTS_WITH = SpecialMove.RETURN_BLOW;

    /** What became of the stance. */
    public enum Outcome {
        /** He caught the blow: it costs him nothing, and the three blows of Return Blow follow by themselves. */
        ANSWERS,
        /** It hits him as if he stood there without a guard, and the stance is over. */
        HITS_HIM,
        /** The time is up and nobody struck: he lowers his arms and stands open for a moment. */
        NOBODY_STRUCK
    }

    /**
     * Something comes at him while he waits.
     *
     * @param what         a close blow, a shot or anything else
     * @param blocksAway   between the middles of the two; his answer gets no further than that of the other two stances
     * @param fromTheFront inside the arc his block covers
     * @param secondsIn    how long he has waited
     * @param waitSeconds  how long he waits at most
     */
    public static Outcome meets(CounterRules.Incoming what, double blocksAway, boolean fromTheFront, float secondsIn, float waitSeconds) {
        if (secondsIn > waitSeconds) {
            return Outcome.NOBODY_STRUCK;
        }
        // No guard of bare hands stops a shot, and he does not see what comes from behind.
        return CounterRules.slips(what, blocksAway, fromTheFront) ? Outcome.ANSWERS : Outcome.HITS_HIM;
    }

    /** May the stance begin? Not while Return Blow rests, and not before its pose is there. Whoever wires it asks {@code SpecialRules}, and this goes there. */
    public static boolean mayBegin(boolean returnBlowRests) {
        return HELD_POSE_IS_THERE && !returnBlowRests;
    }
}
