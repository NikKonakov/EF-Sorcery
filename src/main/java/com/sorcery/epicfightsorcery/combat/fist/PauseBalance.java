package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.function.BooleanSupplier;
import org.joml.Vector3f;

/**
 * How a fighter keeps his balance in the pause after a blow, on top of {@link PauseMotion}. The author: the
 * characters "look like plastic: they hardly try to keep their balance". {@link PauseMotion} takes him along the line between the stance
 * and the struck pose; this is what crosses that line. His weight goes a little past the foot he stands on, he
 * notices, and brings it back, while the arms go the other way. The feet stay where they are.
 * <ul>
 *   <li>Plain, after a kick, tips to the outside over the one foot he stands on and comes back. On two feet he only rocks a little.</li>
 *   <li>Step-in lets the weight run over the front foot once and springs back.</li>
 *   <li>Braced gives once, heavily, and stays down.</li>
 *   <li>Folding goes too far forward, comes back too far, and rows with the arm that did not strike. How far depends on how far he threw
 *       himself, "wild": after a kick all the way, after a punch half of it, or the fist he has just put out would fall down again. After a leap
 *       that has hit he does nothing of it: he has landed, and comes up ({@link PauseMotion#LANDS}).</li>
 * </ul>
 * Nothing at the first moment, so the blow runs into it without a jump, and nothing after {@link #OVER}, except in Braced, who
 * keeps it until he lets go. Plain Java, tested by {@code PauseBalanceTest}; {@link BodySettles} puts it on a body.
 *
 * @param weight  where the hips go, in blocks: x to his right, y up, z forward
 * @param hips    how they turn, in degrees: x forward, y to the left, z over to the right
 * @param chest   the same for the chest, and everything above it goes along
 * @param head    the same for the head, on top of where he looks
 * @param struck  where the fist that struck goes besides that, in blocks. After a kick both hands count as free
 * @param right   where a free right hand goes
 * @param left    where a free left hand goes
 */
public record PauseBalance(Vector3f weight, Vector3f hips, Vector3f chest, Vector3f head, Vector3f struck, Vector3f right, Vector3f left) {

    /** How wild a move of Folding was: he threw a leg, he struck with a fist or his head, he only knocked a blow aside. */
    static final float THREW_A_LEG = 1.0F;
    static final float STRUCK_WITH_A_FIST = 0.5F;
    static final float KNOCKED_ASIDE = 0.33F;
    /** The blow of a special is behind him, and he has landed: he stands. The author, of the backflip: "he sways again". */
    static final float HAS_LANDED = 0.0F;

    /** Seconds after which he has his balance back. Between {@link #CALMS} and here the last of it fades. */
    static final float OVER = 0.5F;
    private static final float CALMS = 0.38F;

    /** Seconds for once out and back past the middle. */
    private static final float PLAIN_SWING = 0.44F;
    private static final float FOLDING_SWING = 0.48F;
    private static final float ONE_ROW = 0.46F;

    /** Whether he works for his balance at all. The test menu asks to take it away, so that a tester sees the pause without it. */
    private static BooleanSupplier works = () -> true;

    /** Called once by the test UI of the client, in the development run. */
    public static void worksWhen(BooleanSupplier asked) {
        works = asked;
    }

    /** He stands as the blow left him. New ones each time: whoever asks moves these vectors. */
    private static PauseBalance none() {
        return new PauseBalance(new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f());
    }

    /**
     * @param stood   real seconds he has been standing in the pose
     * @param onOneLeg 1 = he stands on one leg behind a kick that is still out, 0 = both feet are down
     * @param outside  that leg: 1 = the right one, -1 = the left one
     * @param wild     how far he threw himself into it, up to {@link #THREW_A_LEG}. Only Folding asks
     */
    public static PauseBalance of(FightingStyle style, float stood, float onOneLeg, float outside, float wild) {
        return !works.getAsBoolean() ? none() : switch (style) {
            case DIVERGENT -> plain(stood, onOneLeg, outside);
            case STEP_IN -> stepIn(stood);
            case BRACED -> braced(stood);
            case FOLDING -> folding(stood, wild);
        };
    }

    private static PauseBalance plain(float t, float onOneLeg, float outside) {
        float tips = swing(t, PLAIN_SWING) * (1.0F - 0.9F * Math.min(1.0F, t)) * hump(t, 0.0F, 0.10F, CALMS, OVER);
        float gives = hump(t, 0.0F, 0.13F, 0.26F, 0.45F);
        float side = tips * onOneLeg * outside;
        float rocks = tips * (1.0F - onOneLeg);
        float knee = gives * onOneLeg;
        return new PauseBalance(
            new Vector3f(0.085F * side, -0.026F * knee - 0.016F * side * side - 0.010F * rocks * rocks, -0.030F * knee + 0.035F * rocks),
            new Vector3f(-3.0F * knee + 2.0F * rocks, 0.0F, 6.0F * side),
            new Vector3f(-3.0F * knee + 5.0F * rocks, 5.0F * side, -11.0F * side),
            new Vector3f(2.0F * knee + 2.0F * rocks, 0.0F, -5.0F * side),
            new Vector3f(),
            new Vector3f(0.03F * side, -0.16F * side + 0.05F * knee + 0.03F * rocks, -0.05F * knee - 0.05F * rocks),
            new Vector3f(0.02F * side, 0.17F * side + 0.03F * knee + 0.03F * rocks, 0.04F * knee - 0.05F * rocks));
    }

    private static PauseBalance stepIn(float t) {
        float over = hump(t, 0.0F, 0.12F, 0.17F, 0.34F);
        float knees = hump(t, 0.0F, 0.09F, 0.13F, 0.26F);
        return new PauseBalance(
            new Vector3f(0.0F, -0.03F * knees, 0.07F * over),
            new Vector3f(4.0F * over, 5.0F * over, 0.0F),
            new Vector3f(8.0F * over, 12.0F * over, 0.0F),
            new Vector3f(3.0F * over, 0.0F, 0.0F),
            new Vector3f(0.0F, 0.03F * over, 0.0F),
            new Vector3f(0.02F * over, 0.05F * over, -0.08F * over),
            new Vector3f(-0.02F * over, 0.05F * over, -0.08F * over));
    }

    private static PauseBalance braced(float t) {
        float gives = ease(t, 0.0F, 0.17F);
        return new PauseBalance(
            new Vector3f(0.0F, -0.04F * gives, -0.05F * gives),
            new Vector3f(5.0F * gives, 0.0F, 0.0F),
            new Vector3f(9.0F * gives, 0.0F, 0.0F),
            new Vector3f(8.0F * gives, 0.0F, 0.0F),
            new Vector3f(0.0F, 0.02F * gives, 0.03F * gives),
            new Vector3f(0.05F * gives, -0.05F * gives, 0.03F * gives),
            new Vector3f(-0.05F * gives, -0.05F * gives, 0.03F * gives));
    }

    private static PauseBalance folding(float t, float wild) {
        float along = wild * swing(t, FOLDING_SWING) * hump(t, 0.0F, 0.09F, CALMS, OVER);
        float gives = wild * hump(t, 0.0F, 0.12F, 0.34F, 0.48F);
        float aside = wild * square(Math.sin(Math.PI * Math.min(1.0F, t / 0.36F)));
        float rows = wild * hump(t, 0.0F, 0.13F, 0.36F, 0.47F);
        double round = 2.0 * Math.PI * Math.min(1.0F, t / ONE_ROW);
        Vector3f row = new Vector3f(0.0F, 0.10F * (float) (1.0 - Math.cos(round)) * rows, -0.18F * (float) Math.sin(round) * rows);
        return new PauseBalance(
            new Vector3f(0.04F * aside, -0.02F * gives - 0.025F * along * along, 0.085F * along),
            new Vector3f(6.0F * along, 0.0F, 3.0F * aside),
            new Vector3f(14.0F * along, 5.0F * aside, 6.0F * aside),
            new Vector3f(5.0F * along, 0.0F, -3.0F * aside),
            new Vector3f(0.0F, 0.0F, -0.05F * along),
            new Vector3f(0.02F * rows, 0.0F, 0.0F).add(row),
            new Vector3f(-0.02F * rows, 0.0F, 0.0F).add(row));
    }

    /** From 0 to 1, without a jerk at either end. */
    private static float ease(float seconds, float from, float until) {
        float u = Math.min(1.0F, Math.max(0.0F, (seconds - from) / (until - from)));
        return u * u * (3.0F - 2.0F * u);
    }

    /** Up from 0 to 1, stays, and down to 0 again. */
    private static float hump(float seconds, float from, float up, float downFrom, float down) {
        return ease(seconds, from, up) * (1.0F - ease(seconds, downFrom, down));
    }

    private static float swing(float seconds, float once) {
        return (float) Math.sin(2.0 * Math.PI * Math.max(0.0F, seconds) / once);
    }

    private static float square(double value) {
        return (float) (value * value);
    }
}
