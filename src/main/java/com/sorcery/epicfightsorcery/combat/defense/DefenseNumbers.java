package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules.Finisher;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;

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
 * @param dodgeRestSeconds       until a dodge that he has used up is back, from the end of the dodge on; 0 = at once
 * @param dashRestSeconds        the same for the dash, which has a stock of one of its own, and shares that of the dodges only in Folding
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
     * Seconds until a dash or a dodge is back, after the author had played with about one: "take 4 to 5 seconds as the base and go on from there".
     * The two who live from moving rest a little shorter, and the rock longest. The test menu on F7 stretches all of them at once.
     */
    private static final float REST = 4.5F;
    private static final float REST_OF_THE_QUICK = 4.0F;
    private static final float REST_OF_THE_ROCK = 5.0F;
    /**
     * Blocks of the hit out of a run in every style but Braced, whose ram goes 3.0 like his dash. The author, Dec 27: "there is a choice, either to attack or
     * just to make a small tactical manoeuvre and come closer. So they should have the same distance." {@code gametest/DefenseGameTests} holds the two together.
     */
    private static final float A_RUN_HIT = 4.05F;

    /**
     * First guesses for the playtest. The blocks are the author's:
     * about the same for everyone, and more for Folding, who also has a second dodge. They are what the clips are drawn with, all but the dash:
     * that one goes as far as the style's hit out of a run ({@link #drawnDashBlocks}).
     */
    public static DefenseNumbers defaultsOf(FightingStyle style) {
        return switch (style) {
            // Shield and answer: the cheapest block, the hardest answer.
            case DIVERGENT -> new DefenseNumbers(0.6F, 0.5F, 2.0F, 2.0F, 0.0F, 0.38F, REST, REST, A_RUN_HIT, 1.31F, 1.6F, 1.6F, 1.4F, 0.4F);
            // Always at the enemy: walks on behind the guard, and pays for it. One mighty dash, and then none for a while.
            case STEP_IN -> new DefenseNumbers(1.5F, 1.0F, 3.0F, 2.0F, 0.2F, 0.35F, REST_OF_THE_QUICK, REST_OF_THE_QUICK, A_RUN_HIT, 1.31F, 1.6F, 1.6F, 0.0F, 0.0F);
            // The rock: he stands, and makes room.
            case BRACED -> new DefenseNumbers(0.8F, 0.0F, 3.0F, 4.0F, 0.0F, 0.41F, REST_OF_THE_ROCK, REST_OF_THE_ROCK, 3.0F, 1.31F, 1.6F, 1.6F, 1.0F, 3.5F);
            // Out of reach: the worst block, the longest protection, and two moves before each rest.
            case FOLDING -> new DefenseNumbers(1.3F, 0.5F, 3.0F, 4.0F, 0.38F, 0.47F, REST_OF_THE_QUICK, REST_OF_THE_QUICK, A_RUN_HIT, 1.63F, 1.6F, 2.8F, 0.0F, 0.0F);
        };
    }

    /** How far the clip of the dash is drawn, which was how far it went until Dec 27. Until it is drawn anew the feet slide by the rest. */
    public static double drawnDashBlocks(FightingStyle style) {
        return switch (style) {
            case DIVERGENT, BRACED -> 3.0;
            case STEP_IN -> 4.0;
            case FOLDING -> 3.6;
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
