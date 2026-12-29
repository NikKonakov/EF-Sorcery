package com.sorcery.epicfightsorcery.combat.special;

/**
 * Base's answer stance as plain rules (the author took it: on Shift + special Base raises his forearms, and a blow he catches from the
 * front is answered by itself with the three blows of Return Blow). How long he waits and how long he stands open are the phases of
 * {@link SpecialPhases#ANSWER_STANCE}; {@link AnswerStance} connects all of it to the game. Plain Java, no Minecraft import:
 * {@code AnswerStanceRulesTest} proves it.
 */
public final class AnswerStanceRules {
    private AnswerStanceRules() {}

    /**
     * Something is about to hit him. Does he catch it? Then it costs him nothing, and the three blows of Return Blow follow by themselves. Everything else
     * hits him as if he stood there without a guard, also another blow while he gives under the one he has caught.
     *
     * @param waits      his forearms are up and he has caught nothing yet; not on the way into the stance, and not when he lowers his arms again
     * @param blockable  somebody strikes it from the half in front of him, and a guard of bare hands could stop it: no shot, no fire, nothing from behind
     * @param blocksAway between the middles of the two; his answer gets no further than that of the other two stances
     */
    public static boolean catches(boolean waits, boolean blockable, double blocksAway) {
        return waits && blockable && blocksAway <= CounterRules.REACH;
    }
}
