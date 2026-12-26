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
 * @param dodgeRestSeconds       until a dodge that he has used up is back; 0 = as soon as he is free
 * @param dashRestSeconds        the same for the dash, which has a stock of one of its own, and shares that of the dodges only in Folding; 0 = it never waits
 * @param dashBlocks             how far the dash goes with nobody in the way
 * @param slantBlocks            how far the dodge on the slant goes forward, and as far to the side
 * @param asideBlocks            how far a dodge to the left or right goes
 * @param backBlocks             how far the dodge back goes
 * @param answerStunSeconds      how long the answer holds its target; 0 = like any punch
 * @param answerPushBlocks       how far it sends the target away
 */
public record DefenseNumbers(float blockCost, float guardWalk, float dashStamina, float dodgeStamina,
                             float dashProtectedSeconds, float dodgeProtectedSeconds,
                             float dodgeRestSeconds, float dashRestSeconds, float dashBlocks, float slantBlocks, float asideBlocks, float backBlocks,
                             float answerStunSeconds, float answerPushBlocks) {

    /**
     * Seconds until a dash is back. Folding rests half as long, after a single dash or dodge and after a pair: he turns about more than
     * anybody, at the same price, and so is soon out of breath (the author, Dec 26). Step-in rests longer after his mighty dash.
     */
    public static final float REST = 1.2F;
    public static final float FOLDING_RESTS = REST / 2.0F;
    /** A pair is longer than a single dash, and so is the rest after it. */
    public static final float FOLDING_RESTS_AFTER_A_PAIR = 1.8F / 2.0F;

    /**
     * First guesses for the playtest (the proposal of Dec 24, sets 1, 3, 5 and 7). The blocks are the author's of Dec 26:
     * about the same for everyone, more for Folding, who also has a second dodge, and the strongest single dash for Step-in. They are what the clips are drawn with.
     */
    public static DefenseNumbers defaultsOf(FightingStyle style) {
        return switch (style) {
            // Shield and answer: the cheapest block, the hardest answer.
            case DIVERGENT -> new DefenseNumbers(0.6F, 0.5F, 2.0F, 2.0F, 0.0F, 0.38F, 1.2F, REST, 3.0F, 1.31F, 1.6F, 1.6F, 1.4F, 0.4F);
            // Always at the enemy: walks on behind the guard, and pays for it. One mighty dash, and then none for a while.
            case STEP_IN -> new DefenseNumbers(1.5F, 1.0F, 3.0F, 2.0F, 0.2F, 0.35F, 2.5F, 2.0F, 4.0F, 1.31F, 1.6F, 1.6F, 0.0F, 0.0F);
            // The rock: he stands, and makes room.
            case BRACED -> new DefenseNumbers(0.8F, 0.0F, 3.0F, 4.0F, 0.0F, 0.41F, 1.5F, REST, 3.0F, 1.31F, 1.6F, 1.6F, 1.0F, 3.5F);
            // Out of reach: the worst block, the longest protection, the shortest rest.
            case FOLDING -> new DefenseNumbers(1.3F, 0.5F, 3.0F, 4.0F, 0.38F, 0.47F, FOLDING_RESTS, FOLDING_RESTS, 3.6F, 1.63F, 1.6F, 2.8F, 0.0F, 0.0F);
        };
    }

    public float stamina(DefenseMove move) {
        return move.isDodge() ? dodgeStamina : dashStamina;
    }

    public float protectedSeconds(DefenseMove move) {
        return move.isDodge() ? dodgeProtectedSeconds : dashProtectedSeconds;
    }

    public float blocks(DefenseMove move) {
        return switch (move) {
            case DASH -> dashBlocks;
            case SLANT_LEFT, SLANT_RIGHT -> slantBlocks;
            case LEFT, RIGHT -> asideBlocks;
            case BACK -> backBlocks;
        };
    }

    /** What the answer does to its target, in the words of the last hit of a series. */
    public Finisher answer() {
        return new Finisher(answerStunSeconds, answerPushBlocks);
    }
}
