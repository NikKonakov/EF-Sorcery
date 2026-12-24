package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import java.util.Optional;

/**
 * The rules of the special moves as plain arithmetic, like {@code fist/FightingStyleRules}: which
 * move comes, when it may start, how a fall adds to the elbow drop. No Minecraft import, so
 * {@code SpecialRulesTest} proves them without the game; {@link SpecialMoves} connects them to it.
 */
public final class SpecialRules {
    private SpecialRules() {}

    /** What the player is doing when the key is pressed. */
    public enum Situation {
        STANDING,
        /** Sprinting, long enough for the run to be more than a double tap. */
        RUNNING,
        AIR,
        /** Swimming, riding, gliding, flying: no special. */
        NONE
    }

    /**
     * Ticks of sprinting before the running special comes. Epic Fight asks for the same before a
     * sprint attack ({@code ComboAttacks}).
     */
    public static final int SPRINT_TICKS = 8;

    /** A floor this close under the feet still counts as standing: a step down is not a jump. */
    public static final float AIR_FROM_BLOCKS = 0.3F;

    /**
     * The move of a style in a situation, or empty when it has none. Folding has only one here, the
     * slow leap for a moment in which no hit has landed; its core is the leap out of a hit that did
     * ({@link ChaseRules}).
     */
    public static Optional<SpecialMove> pick(FightingStyle style, Situation situation) {
        SpecialMove move = switch (style) {
            case DIVERGENT -> switch (situation) {
                case STANDING -> SpecialMove.RETURN_BLOW;
                case RUNNING -> SpecialMove.GUARD_CRASH;
                default -> null;
            };
            case STEP_IN -> switch (situation) {
                case STANDING -> SpecialMove.FINAL_BLOW;
                case RUNNING -> SpecialMove.SLIDE;
                default -> null;
            };
            case BRACED -> switch (situation) {
                case STANDING -> SpecialMove.GROUND_BLOW;
                case RUNNING -> SpecialMove.DROPKICK;
                case AIR -> SpecialMove.ELBOW_DROP;
                default -> null;
            };
            case FOLDING -> switch (situation) {
                case STANDING, RUNNING -> SpecialMove.CHASE_START;
                default -> null;
            };
        };
        return Optional.ofNullable(move);
    }

    /**
     * The move whose icon the slot shows: the one the key gives now. While it gives none (in water,
     * in the air for most styles) it is the one from standing, which the slot then draws gray, so
     * that a player still sees whose style he has.
     *
     * @param now the move the key gives now, Mahito's leap after a hit included
     */
    public static Optional<SpecialMove> shown(FightingStyle style, Optional<SpecialMove> now) {
        return now.isPresent() ? now : pick(style, Situation.STANDING);
    }

    /** True for a style that has specials at all. */
    public static boolean hasSpecials(FightingStyle style) {
        return pick(style, Situation.STANDING).isPresent();
    }

    /**
     * Does a special of this style take the whole Focus from Rhythm on? A leap of the chase takes
     * its own part instead, at every step. The energy display asks.
     */
    public static boolean takesWholeFocus(FightingStyle style) {
        return hasSpecials(style) && !ChaseRules.chases(style);
    }

    /** How far a wave has come after so many of its ticks: it is at its edge in the last one. */
    public static double frontOfWave(double reach, int ticks, int lasts) {
        return reach * Math.min(1.0, (ticks + 1.0) / Math.max(1, lasts));
    }

    /**
     * The part of a wave's energy that one more enemy gets, besides the one who stood under the blow.
     *
     * @param others how many of them are in its reach as it leaves
     * @param each   the part one of them gets at most; all of them together never get more than one whole
     */
    public static float shareOfOthers(int others, float each) {
        return others <= 0 ? 0.0F : Math.min(each, 1.0F / others);
    }

    public static Situation situation(boolean canAct, boolean floorNear, int sprintTicks) {
        if (!canAct) {
            return Situation.NONE;
        }
        if (!floorNear) {
            return Situation.AIR;
        }
        return sprintTicks >= SPRINT_TICKS ? Situation.RUNNING : Situation.STANDING;
    }

    /**
     * May a special follow the clip the player is in? (Not asked for a leap of Mahito's chase: there
     * a hit that has landed is enough, at every step.) Out of the pause after an ordinary hit it follows
     * at every step (the author's rule of Dec 24): the caller does not count that as an action any more.
     * What is left for Rhythm: from there on a special also breaks into a dodge, into the recoil of a
     * block, and into the end of a hit before its pause, as soon as Epic Fight lets a skill in. Before
     * Rhythm those have to be played out.
     * <p>
     * A parry opens the way at every step, until its recoil is over (the author's pick of Dec 24):
     * the special takes the place of the rest of the recoil. An ordinary block opens nothing, so
     * before Rhythm its recoil has to be played out, although a punch can come sooner.
     *
     * @param inAction   the player's clip is a hit before its pause, a dodge, the recoil of a block or another action that still plays
     * @param afterParry that clip is the recoil of a parry
     */
    public static boolean mayFollow(StyleStep step, boolean inAction, boolean afterParry) {
        return !inAction || afterParry || step.isAtLeast(StyleStep.RHYTHM);
    }

    // =====================================================================
    // Is there enough in the Focus for a charged special?
    // =====================================================================

    /**
     * Does the Focus hold enough for the charged form of a special? At least {@code chargedFrom}, and
     * never less than a punch needs at the same step: at Lag that is an almost full Focus. The game
     * asks through {@link SpecialMoves#enough}.
     *
     * @param focus       0 to 1
     * @param chargedFrom {@code special.chargedFrom} of the config, 0 to 1
     */
    static boolean enough(StyleStep step, float focus, float chargedFrom, DivergentFistRules.Tuning tuning) {
        return focus + DivergentFistRules.ROUNDING >= Math.max(chargedFrom, DivergentFistRules.focusNeeded(step, tuning));
    }

    /**
     * How far something that charges the Focus for a special fills it: the whole price of the step,
     * so full at Lag, and at least {@code chargedFrom}. At Lag it is more than {@link #enough} asks
     * for, because a Focus that has leaked a little still fires there and then gives a smaller blow.
     */
    static float chargedLevel(StyleStep step, float chargedFrom, DivergentFistRules.Tuning tuning) {
        return Math.max(chargedFrom, StyleLadderRules.share(step, tuning.ladder()));
    }

    /**
     * The damage of the elbow drop, as a multiplier of a punch.
     *
     * @param base     the damage of a drop from a plain jump
     * @param fallen   blocks between the highest point and the floor
     * @param perBlock what each block adds
     * @param most     the damage never gets above this
     */
    public static float elbowDamage(float base, float fallen, float perBlock, float most) {
        float grown = base + Math.max(0.0F, fallen) * Math.max(0.0F, perBlock);
        return Math.max(base, Math.min(grown, most));
    }

    /**
     * Ticks until a falling player reaches the floor.
     *
     * @param height    blocks between the feet and the floor
     * @param fallSpeed blocks per tick downward now; 0 or less while he still rises
     */
    public static float ticksToFloor(float height, float fallSpeed) {
        if (!(height > 0.0F)) {
            return 0.0F;
        }
        // height = speed * t + gravity / 2 * t * t, with vanilla's 0.08 blocks per tick and tick.
        float gravity = 0.08F;
        return (float) ((-fallSpeed + Math.sqrt((double) fallSpeed * fallSpeed + 2.0 * gravity * height)) / gravity);
    }

    /**
     * How fast someone falls who has fallen this far, in blocks per tick. Without the air's drag,
     * which only matters on a long fall.
     */
    public static float fallSpeed(float fallenBlocks) {
        return (float) Math.sqrt(2.0 * 0.08 * Math.max(0.0F, fallenBlocks));
    }

    /**
     * How much of the way to the hit is really walked, 0 to 1, so that a move made for a far enemy
     * stops in front of a near one.
     *
     * @param distance blocks from where the move began to the enemy, straight ahead
     * @param way      blocks the clip travels up to its hit
     * @param standOff blocks between the player and the enemy's middle when the limb reaches him
     */
    public static float shareOfTheWay(float distance, float way, float standOff) {
        if (!(way > 0.0F)) {
            return 1.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, (distance - standOff) / way));
    }

    /**
     * Where he is in a shortened way: the lunge gets shorter first, and the steps before it only when that is not
     * enough. A move without steps gets shorter evenly.
     *
     * @param drawn  blocks he has gone by now in the way as drawn
     * @param steps  blocks of the steps before the lunge, as drawn; 0 = none
     * @param way    blocks up to the hit, as drawn
     * @param wanted blocks he shall really go up to the hit, not more than {@code way}
     */
    public static float shortened(float drawn, float steps, float way, float wanted) {
        if (!(way > 0.0F) || wanted >= way) {
            return drawn;
        }
        if (!(steps > 0.0F) || steps >= way) {
            return drawn * wanted / way;
        }
        float walked = Math.min(steps, wanted);
        return drawn <= steps ? drawn * walked / steps : walked + (drawn - steps) * (wanted - walked) / (way - steps);
    }

    /**
     * Blocks he has to travel further than the clip does, so that the limb reaches an enemy who has
     * been pushed away: 0 for a near one and when nobody is there ({@code distance} infinite), never
     * more than {@code most}.
     */
    public static float extraWay(float distance, float way, float standOff, float most) {
        float missing = distance - standOff - way;
        return missing > 0.0F && !Float.isInfinite(missing) ? Math.min(missing, Math.max(0.0F, most)) : 0.0F;
    }
}
