package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules.Finisher;

/**
 * The numbers in which the block, the dash, the dodge and the answer of one fighting style differ from those of
 * another. One row per style, all of them config values (section {@code style.<name>.defense}); what a style does
 * besides is one line each in {@link StyleDefense}. Plain Java.
 *
 * @param blockCost              multiplier on the stamina a blocked blow costs
 * @param guardWalk              how fast he walks behind his guard, as a share of his walk. Epic Fight's own is 0.5
 * @param dashStamina            what the dash costs
 * @param dodgeStamina           what a dodge costs
 * @param dashProtectedSeconds   how long no blow can hurt him from the start of the dash on
 * @param dodgeProtectedSeconds  the same for the dodges
 * @param answerStunSeconds      how long the answer holds its target; 0 = like any punch
 * @param answerPushBlocks       how far it sends the target away
 */
public record DefenseNumbers(float blockCost, float guardWalk, float dashStamina, float dodgeStamina,
                             float dashProtectedSeconds, float dodgeProtectedSeconds,
                             float answerStunSeconds, float answerPushBlocks) {

    /** What Epic Fight's guard leaves of a walk. */
    public static final float EPIC_FIGHTS_GUARD_WALK = 0.5F;

    /** First guesses for the playtest (the proposal of Dec 24, sets 1, 3, 5 and 7). */
    public static DefenseNumbers defaultsOf(FightingStyle style) {
        return switch (style) {
            // Shield and answer: the cheapest block, the hardest answer.
            case DIVERGENT -> new DefenseNumbers(0.6F, 0.5F, 2.0F, 2.0F, 0.0F, 0.36F, 1.4F, 0.4F);
            // Never a step back: walks on behind the guard, and pays for it.
            case STEP_IN -> new DefenseNumbers(1.5F, 1.0F, 3.0F, 2.0F, 0.15F, 0.30F, 0.0F, 0.0F);
            // The rock: he stands, and makes room.
            case BRACED -> new DefenseNumbers(0.8F, 0.0F, 3.0F, 4.0F, 0.0F, 0.35F, 1.0F, 3.5F);
            // Out of reach: the worst block, the longest protection.
            case FOLDING -> new DefenseNumbers(1.3F, 0.5F, 3.0F, 4.0F, 0.35F, 0.55F, 0.0F, 0.0F);
        };
    }

    public float stamina(DefenseMove move) {
        return move.isDodge() ? dodgeStamina : dashStamina;
    }

    public float protectedSeconds(DefenseMove move) {
        return move.isDodge() ? dodgeProtectedSeconds : dashProtectedSeconds;
    }

    /** What the answer does to its target, in the words of the last hit of a series. */
    public Finisher answer() {
        return new Finisher(answerStunSeconds, answerPushBlocks);
    }

    /** What the movement keys, which Epic Fight's guard has cut in half, are multiplied with to walk this fast. */
    public float walkCorrection() {
        return guardWalk / EPIC_FIGHTS_GUARD_WALK;
    }
}
