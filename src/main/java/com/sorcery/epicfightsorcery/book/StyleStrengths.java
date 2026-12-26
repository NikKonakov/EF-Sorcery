package com.sorcery.epicfightsorcery.book;

import com.sorcery.epicfightsorcery.book.BookMove.Group;
import com.sorcery.epicfightsorcery.book.BookMove.When;
import com.sorcery.epicfightsorcery.config.DamageKey;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.special.CounterRules;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialPhases;
import com.sorcery.epicfightsorcery.special.SpecialRules;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

/**
 * What a fighting style is good at. Three of the numbers are the bars of the window where it is chosen: the hit, the reach and
 * the enemies. The damage per second has no bar; the styles are balanced by it. They are averages
 * over the moves of the guide ({@link MovesPage}), so a new move counts as soon as it is there.
 * <p>
 * The damage and the lengths of the specials are the start values of the code itself. Written by hand is only what the
 * code holds nowhere as a number, because it lies in the drawings: how long a hit of the series takes, how far a move
 * reaches, how many it meets. Whoever draws a move anew looks at {@link #reach} and {@link #enemies}; for a new special
 * the compiler asks. {@code StyleStrengthsTest} and {@code StyleHitGameTests} compare what can be compared.
 * <p>
 * Plain Java without a Minecraft import.
 *
 * @param hit     damage of one ordinary hit of the series, before armor: how hard the style strikes, however slowly
 * @param damage  per second to one enemy, before armor: the series and the specials. Not the hits out of a sprint and in the
 *                air, which are there to come close, and not the second impact, which hangs on the Focus
 * @param reach   blocks to the middle of the furthest enemy a move still meets, its own way included. Only moves in the middle of
 *                a fight: out of a sprint or a jump everybody comes from far, and that would hide the difference. The splash of
 *                a blow on the floor is no reach, it counts in the enemies
 * @param enemies how many of a crowd of {@link #CROWD} around him one move meets
 */
public record StyleStrengths(double hit, double damage, double reach, double enemies) {

    /** A blow that spreads meets this many. */
    static final int CROWD = 5;

    /** The parts of a bar, and how many of them the weakest and the strongest of the four styles have. */
    public static final int PARTS = 5;
    static final double FEWEST = 2.0;
    static final double MOST = 4.0;

    private static final StyleStrengths WEAKEST = ofAll(DoubleStream::min);
    private static final StyleStrengths STRONGEST = ofAll(DoubleStream::max);

    /** Blocks from the player to the middle of the furthest enemy whom his limb meets when it is out. */
    private static final double ARMS_LENGTH = 1.6;
    /** Blocks Mahito's leaps go further than drawn after an enemy: {@code special.chase.catchUpBlocks}. */
    static final double CATCHES_UP = 2.5;
    /** The same for Todo's hammer after his last hit: {@code special.hammerCatchUpBlocks}. */
    static final double HAMMER_CATCHES_UP = 2.5;
    /** The same for what follows another hit of his: {@code special.followUpCatchUpBlocks}. */
    static final double FOLLOWS_UP = 1.0;
    /** The same for Base's Return Blow: {@code special.returnCatchUpBlocks}. */
    static final double RETURN_CATCHES_UP = 2.0;
    /** What the roll of Base's back kick makes up for. */
    private static final double BACK_KICK_ROLLS_FURTHER = 1.1;
    /** Mahito's stomp and his spinning top go no further than this, and Itadori's uppercut not than that. */
    private static final double HEAVY_CATCHES_UP = 1.5;
    private static final double UPPERCUT_CATCHES_UP = 1.0;
    /** Blocks to the edge of a body, the reach of a move without a hit box: {@code special.sweepReachBlocks}, {@code topRadius}, {@code closeReach}, {@code twoHandPushReach}. */
    static final double SWEEP_REACH = 2.1;
    static final double TOP_RADIUS = 1.4;
    static final double CLOSE_REACH = 1.5;
    static final double PUSH_REACH = 1.8;
    /** What everybody but the first enemy gets of Mahito's moves for all around him, and of Itadori's counter: {@code special.crowdShare}. */
    static final double CROWD_SHARE = 0.4;
    /** A body is 0.6 blocks wide. */
    private static final double HALF_A_BODY = 0.3;
    /** Blocks from the middle of a blow on the floor to the middle of the furthest enemy who gets the full blow. */
    private static final double FLOOR_BLOW = SpecialRules.FULL_BLOW_BLOCKS + HALF_A_BODY;
    /** In the impact of a heavy blow the player waits, but for a tenth the clip plays on. */
    private static final double WAITS = 0.9;

    public static StyleStrengths of(FightingStyle style) {
        return new StyleStrengths(
                punch(style) * averageOfTheSeries(style),
                average(style, move -> move.group().special() || move.when() == When.IN_A_ROW, move -> damagePerSecond(style, move)),
                average(style, move -> move.when() != When.RUNNING && move.when() != When.IN_THE_AIR && move.when() != When.AFTER_A_FALL, move -> reach(style, move)),
                average(style, move -> true, move -> enemies(style, move)));
    }

    /**
     * The same in parts of a bar: {@link #FEWEST} for the weakest of the four, {@link #MOST} for the strongest, the others
     * between them in proportion. So whoever is in the middle has three. The ends stay free, because the styles are not far apart:
     * a bar with one part would call a style weak that is only a little behind.
     */
    public StyleStrengths inParts() {
        return new StyleStrengths(part(this.hit, WEAKEST.hit, STRONGEST.hit), part(this.damage, WEAKEST.damage, STRONGEST.damage), part(this.reach, WEAKEST.reach, STRONGEST.reach),
                part(this.enemies, WEAKEST.enemies, STRONGEST.enemies));
    }

    private static double part(double value, double weakest, double strongest) {
        return FEWEST + (MOST - FEWEST) * (value - weakest) / (strongest - weakest);
    }

    private static StyleStrengths ofAll(Function<DoubleStream, OptionalDouble> pick) {
        List<StyleStrengths> all = Arrays.stream(FightingStyle.values()).map(StyleStrengths::of).toList();
        return new StyleStrengths(pick.apply(all.stream().mapToDouble(StyleStrengths::hit)).orElseThrow(),
                pick.apply(all.stream().mapToDouble(StyleStrengths::damage)).orElseThrow(),
                pick.apply(all.stream().mapToDouble(StyleStrengths::reach)).orElseThrow(),
                pick.apply(all.stream().mapToDouble(StyleStrengths::enemies)).orElseThrow());
    }

    private static double average(FightingStyle style, Predicate<BookMove> counts, ToDoubleFunction<BookMove> number) {
        return movesOf(style).stream().filter(counts).mapToDouble(number).average().orElseThrow();
    }

    /** The hits and the specials of the guide, each once, and the leaps it only names. */
    static List<BookMove> movesOf(FightingStyle style) {
        Set<String> seen = new HashSet<>();
        return Stream.concat(MovesPage.of(style).stream().filter(move -> move.group() != Group.ENERGY), MovesPage.leapsWithoutALine(style))
                .filter(move -> seen.add(move.id())).toList();
    }

    // ------------------------------------------------------------------ Damage

    static double damagePerSecond(FightingStyle style, BookMove move) {
        return punch(style) * punchesPerSecond(style, move);
    }

    /** The damage of one plain punch of the style. */
    private static double punch(FightingStyle style) {
        return (1.0 + DamageKey.FIST_BONUS.usual()) * DamageKey.FIST_MULTIPLIER.usual() * DamageKey.everyBlow(style).usual();
    }

    /** Counted in plain punches. */
    private static double averageOfTheSeries(FightingStyle style) {
        return Arrays.stream(OrdinaryHit.values()).limit(FightingStyleRules.GROUND_COMBO_HITS)
                .mapToDouble(hit -> DamageKey.of(style, hit).usual()).average().orElseThrow();
    }

    /** Counted in plain punches of the style. */
    static double punchesPerSecond(FightingStyle style, BookMove move) {
        if (move.group() == Group.HITS) {
            return averageOfTheSeries(style) / secondsPerHit(style);
        }
        SpecialMove special = specialOf(move);
        List<SpecialHit> hits = hitsOf(special);
        double seconds = secondsOf(special, move.when() == When.RUNNING);
        for (SpecialHit hit : hits) {
            // The lengths the damage is worked out for, until the author has picked a set: then the damage is balanced anew.
            seconds += hit.isHeavy() ? WAITS * HitStopSet.SHORT.seconds(hit.impact()) : 0.0;
        }
        return hits.stream().mapToDouble(hit -> DamageKey.of(hit).usual()).sum() / seconds;
    }

    /** What one hit of the series takes on average at the style's own attack speed ({@code docs/animations.md}, "Pace"). */
    public static double secondsPerHit(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> 0.42;
            case STEP_IN -> 0.31;
            case BRACED -> 0.74;
            case FOLDING -> 0.46;
        };
    }

    /** From the press to the moment he can go on with the fight after a hit, without the impact. */
    private static double secondsOf(SpecialMove move, boolean running) {
        Lengths lengths = phasesOf(move, running).defaults();
        double windUp = lengths.windUp();
        double attack = lengths.attack();
        double early = phasesOf(move, running).goesOnSeconds();
        double after = early > 0.0 ? early : lengths.endlagHit();
        if (move == SpecialMove.SLIDE) {
            // The sole touches as soon as its window opens. The kick needs 0.44 seconds more.
            attack = 0.44;
        } else if (move == SpecialMove.BRACE_ANSWER) {
            // He sets himself in 0.26, and the enemy's blow comes in the middle of the wait of 0.94.
            windUp += 0.26 + 0.47;
        }
        return windUp + attack + after;
    }

    private static SpecialPhases phasesOf(SpecialMove move, boolean running) {
        // The wait for the enemy's blow is the risk of the counter: it counts from that blow on.
        return move == SpecialMove.CHASE_START && running ? SpecialPhases.CHASE_RUN
                : move == SpecialMove.COUNTER_BARRAGE ? SpecialPhases.COUNTER_ANSWER : SpecialPhases.of(move);
    }

    /** What one enemy gets who takes the whole move. */
    static List<SpecialHit> hitsOf(SpecialMove move) {
        return switch (move) {
            case TWO_HAND_PUSH -> List.of(SpecialHit.TWO_HAND_PUSH);
            case FLYING_KICK -> List.of(SpecialHit.FLYING_KICK);
            case AXE_KICK -> List.of(SpecialHit.AXE_KICK);
            case RETURN_BLOW -> List.of(SpecialHit.RETURN_RIGHT_JAB, SpecialHit.RETURN_LEFT_JAB, SpecialHit.RETURN_STRAIGHT);
            case BACK_KICK -> List.of(SpecialHit.BACK_KICK);
            case GUARD_CRASH -> List.of(SpecialHit.CRASH_RAM);
            case FINAL_BLOW -> List.of(SpecialHit.FINAL_BLOW);
            case SLIDE -> List.of(SpecialHit.SLIDE_TOUCH, SpecialHit.SLIDE_KICK);
            case LIVER_BLOW -> List.of(SpecialHit.LIVER_BLOW);
            case KNEE_UP -> List.of(SpecialHit.KNEE_UP);
            case CARTWHEEL_KICK -> List.of(SpecialHit.CARTWHEEL_KICK);
            case COUNTER_BARRAGE -> quickOnesAndALast(List.of(SpecialHit.COUNTER_HOOK), 17, SpecialHit.COUNTER_PUNCH, SpecialHit.COUNTER_LAST);
            case RISING_UPPERCUT -> List.of(SpecialHit.RISING_UPPERCUT);
            case AIR_KICK -> List.of(SpecialHit.AIR_KICK);
            case SHOULDER_SHOVE -> List.of(SpecialHit.SHOULDER_SHOVE);
            case SIDE_SWEEP -> List.of(SpecialHit.SIDE_SWEEP);
            case BRACE_ANSWER -> List.of(SpecialHit.BRACE_ANSWER);
            case GROUND_BLOW -> List.of(SpecialHit.GROUND_BLOW);
            case DROPKICK -> List.of(SpecialHit.DROPKICK);
            case AIR_LARIAT -> List.of(SpecialHit.AIR_LARIAT);
            case ELBOW_DROP -> List.of(SpecialHit.ELBOW_DROP);
            case HAMMER -> List.of(SpecialHit.HAMMER);
            case CHASE_START -> List.of(SpecialHit.CHASE_START);
            case CHASE_FORWARD -> List.of(SpecialHit.CHASE_FORWARD);
            case CHASE_UP -> List.of(SpecialHit.CHASE_UP);
            case CHASE_DOWN -> List.of(SpecialHit.CHASE_DOWN);
            case CHASE_ROUND -> List.of(SpecialHit.CHASE_ROUND);
            case CHASE_OFF -> List.of(SpecialHit.CHASE_OFF);
            case CHASE_LOW -> List.of(SpecialHit.CHASE_LOW);
            case CHASE_HEADBUTT -> List.of(SpecialHit.CHASE_HEADBUTT);
            case CHASE_STOMP -> List.of(SpecialHit.CHASE_STOMP);
            case CHASE_STORM -> quickOnesAndALast(List.of(), 7, SpecialHit.CHASE_STORM_KICK, SpecialHit.CHASE_STORM_HEEL);
            case CHASE_TOP -> quickOnesAndALast(List.of(), 5, SpecialHit.CHASE_TOP_KICK, SpecialHit.CHASE_TOP);
        };
    }

    private static List<SpecialHit> quickOnesAndALast(List<SpecialHit> before, int howMany, SpecialHit quick, SpecialHit last) {
        return Stream.of(before, Collections.nCopies(howMany, quick), List.of(last)).flatMap(List::stream).toList();
    }

    // ------------------------------------------------------------------ Reach and crowds

    /**
     * Blocks. The series as in the table of {@code docs/animations.md}, on average; the specials from the way in the clip up to
     * the blow, and for a leap after a hit what it goes further to catch up.
     */
    private static double reach(FightingStyle style, BookMove move) {
        if (move.group() == Group.HITS) {
            return switch (style) {
                case DIVERGENT -> 2.2;
                case STEP_IN -> 2.0;
                case BRACED -> 2.5;
                case FOLDING -> 2.4;
            };
        }
        return switch (specialOf(move)) {
            // Three steps.
            case TWO_HAND_PUSH -> 2.86 + PUSH_REACH + HALF_A_BODY;
            case RETURN_BLOW -> 2.2 + RETURN_CATCHES_UP;
            // The roll, and the leg behind him.
            case BACK_KICK -> 0.46 + BACK_KICK_ROLLS_FURTHER + 0.76;
            case FINAL_BLOW -> 1.6 + ARMS_LENGTH;
            case LIVER_BLOW, KNEE_UP, CARTWHEEL_KICK -> CLOSE_REACH + HALF_A_BODY;
            case COUNTER_BARRAGE -> CounterRules.REACH;
            case RISING_UPPERCUT -> 0.41 + UPPERCUT_CATCHES_UP + 0.78;
            case SHOULDER_SHOVE -> 1.02 + FOLLOWS_UP + 0.95;
            case SIDE_SWEEP -> SWEEP_REACH + HALF_A_BODY;
            // Half a block back, then a step in.
            case BRACE_ANSWER -> 0.66 + FOLLOWS_UP + 1.10;
            case GROUND_BLOW -> 1.35 + FLOOR_BLOW;
            // One long step, and the fists come down 0.85 blocks in front of him.
            case HAMMER -> 0.97 + 0.85 + HAMMER_CATCHES_UP + FLOOR_BLOW;
            case CHASE_START -> 2.5 + ARMS_LENGTH;
            case CHASE_FORWARD -> 1.9 + ARMS_LENGTH + CATCHES_UP;
            case CHASE_HEADBUTT -> 1.6 + ARMS_LENGTH + CATCHES_UP;
            case CHASE_STORM -> 0.5 + ARMS_LENGTH + CATCHES_UP;
            // Drawn for somebody who stands right there.
            case CHASE_UP, CHASE_DOWN, CHASE_ROUND, CHASE_OFF -> ARMS_LENGTH + CATCHES_UP;
            case CHASE_LOW -> 1.5;
            case CHASE_STOMP -> 1.4 + HEAVY_CATCHES_UP + FLOOR_BLOW;
            case CHASE_TOP -> 0.62 + HEAVY_CATCHES_UP + TOP_RADIUS + HALF_A_BODY;
            // Out of a sprint and out of a jump: not counted.
            case FLYING_KICK, AXE_KICK, GUARD_CRASH, SLIDE, AIR_KICK, DROPKICK, AIR_LARIAT, ELBOW_DROP -> throw new IllegalArgumentException(move.id());
        };
    }

    static double enemies(FightingStyle style, BookMove move) {
        if (move.group() == Group.HITS) {
            return switch (move.when()) {
                case IN_A_ROW -> enemiesOfTheSeries(style).stream().mapToInt(met -> met).average().orElseThrow();
                case RUNNING -> 1.0;
                default -> style == FightingStyle.BRACED ? 2.0 : 1.0;
            };
        }
        return switch (specialOf(move)) {
            case AXE_KICK, GROUND_BLOW, HAMMER, ELBOW_DROP, SIDE_SWEEP, CHASE_LOW -> CROWD;
            // The others get a share only (SpecialHit.weakensInACrowd).
            case CHASE_STOMP, CHASE_TOP -> 1.0 + (CROWD - 1) * CROWD_SHARE;
            // Everybody but the one behind him, and here too the others get a share.
            case COUNTER_BARRAGE -> 1.0 + (CROWD - 2) * CROWD_SHARE;
            case TWO_HAND_PUSH -> CROWD - 1;
            // Shoulder to shoulder in front of him.
            case GUARD_CRASH, AIR_LARIAT -> 3.0;
            case FLYING_KICK, RETURN_BLOW, BACK_KICK, FINAL_BLOW, SLIDE, LIVER_BLOW, KNEE_UP, CARTWHEEL_KICK, RISING_UPPERCUT, AIR_KICK, DROPKICK, SHOULDER_SHOVE,
                 BRACE_ANSWER, CHASE_START, CHASE_FORWARD, CHASE_UP, CHASE_STORM, CHASE_DOWN, CHASE_ROUND, CHASE_OFF, CHASE_HEADBUTT -> 1.0;
        };
    }

    /** How many each of the four hits of the series meets at most. */
    public static List<Integer> enemiesOfTheSeries(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> List.of(1, 1, 3, 1);
            case STEP_IN, FOLDING -> List.of(1, 1, 1, 1);
            // The last one splashes a little.
            case BRACED -> List.of(2, 2, 2, 3);
        };
    }

    static SpecialMove specialOf(BookMove move) {
        return Arrays.stream(SpecialMove.values()).filter(special -> special.id().equals(move.id())).findFirst().orElseThrow();
    }
}
