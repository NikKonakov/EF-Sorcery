package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The bars of the window where a style is chosen say what the numbers of the code say, and not what a style should be. */
class StyleStrengthsTest {

    private static final List<ToDoubleFunction<StyleStrengths>> NUMBERS =
            List.of(StyleStrengths::damage, StyleStrengths::reach, StyleStrengths::enemies);

    /**
     * These are worth less than the punches of the same time, by this share: the somersault of the Trickster's Leap Down is slow, and the specials to the side go
     * far round, so their blows come late. All damage is balanced in one step of its own:
     * then these exceptions go.
     */
    private static final Map<SpecialMove, Double> LESS_UNTIL_THE_BALANCE = Map.of(SpecialMove.CHASE_DOWN, 0.78, SpecialMove.CHASE_ROUND, 0.87,
            SpecialMove.LIVER_BLOW, 0.90, SpecialMove.SIDE_SWEEP, 0.96, SpecialMove.FLYING_KICK, 0.93);

    /** The rule of {@code SpecialHit}: a special is worth the punches of the same time, at most a third more. Wrong seconds or hits break it. */
    @Test
    void everySpecialIsCountedWithItsOwnHitsAndSeconds() {
        for (FightingStyle style : FightingStyle.values()) {
            for (BookMove move : StyleStrengths.movesOf(style)) {
                if (move.group().special()) {
                    double share = StyleStrengths.punchesPerSecond(style, move) * StyleStrengths.secondsPerHit(style);
                    double least = LESS_UNTIL_THE_BALANCE.entrySet().stream().filter(entry -> entry.getKey().id().equals(move.id()))
                            .mapToDouble(Map.Entry::getValue).findFirst().orElse(1.0);
                    assertTrue(share >= least && share <= 4.0 / 3.0, move.id() + " " + move.when() + " is worth " + share + " of the punches");
                }
            }
        }
    }

    /** Whoever gives a move a second blow finds it here. Not counted are the splashes, the rush, which costs Focus, what follows a broken block, the new blows of a special with Focus, and the Powerhouse's jump onto an enemy before his elbow. */
    @Test
    void everyBlowBelongsToAMove() {
        Set<SpecialHit> left = EnumSet.of(SpecialHit.CHASE_RUSH, SpecialHit.DROPKICK_CHASE, SpecialHit.ELBOW_STOMP,
                SpecialHit.AIR_KICK_FISTS, SpecialHit.COUNTER_SHOT, SpecialHit.ZONE_GLIDE, SpecialHit.ZONE_SHADOW, SpecialHit.ZONE_ROLLER, SpecialHit.ZONE_BREACH,
                SpecialHit.KNEE_HOOK, SpecialHit.KNEE_FIST_DOWN, SpecialHit.KNEE_CHIN);
        List<SpecialHit> counted = Arrays.stream(SpecialMove.values()).flatMap(move -> move.hits().stream()).toList();
        for (SpecialHit hit : SpecialHit.values()) {
            assertEquals(!hit.isSplash() && !left.contains(hit), counted.contains(hit), hit.name());
        }
        for (FightingStyle style : FightingStyle.values()) {
            Stream<SpecialHit> hits = Arrays.stream(SpecialMove.values()).filter(move -> StyleStrengths.movesOf(style).stream()
                    .anyMatch(listed -> listed.id().equals(move.id()))).flatMap(move -> move.hits().stream());
            assertTrue(hits.allMatch(hit -> hit.style() == style), style.name());
        }
    }

    /** In a special of several blows the last one kills, and only that one. */
    @Test
    void onlyTheLastBlowOfASpecialKills() {
        for (SpecialMove move : SpecialMove.values()) {
            List<SpecialHit> hits = move.hits();
            for (int place = 0; place < hits.size(); place++) {
                assertEquals(place < hits.size() - 1, hits.get(place).leavesHimAlive(), move + ", blow " + (place + 1));
            }
        }
        assertTrue(SpecialHit.ELBOW_STOMP.leavesHimAlive());
    }

    @Test
    void theBlocksAreThoseOfTheConfig() {
        assertEquals(startValue("special.chase.catchUpBlocks"), StyleStrengths.CATCHES_UP);
        assertEquals(startValue("special.hammerCatchUpBlocks"), StyleStrengths.HAMMER_CATCHES_UP);
        assertEquals(startValue("special.followUpCatchUpBlocks"), StyleStrengths.FOLLOWS_UP);
        assertEquals(startValue("special.sweepReachBlocks"), StyleStrengths.SWEEP_REACH);
        assertEquals(startValue("special.topRadius"), StyleStrengths.TOP_RADIUS);
        assertEquals(startValue("special.closeReach"), StyleStrengths.CLOSE_REACH);
        assertEquals(startValue("special.twoHandPushReach"), StyleStrengths.PUSH_REACH);
        assertEquals(startValue("special.returnCatchUpBlocks"), StyleStrengths.RETURN_CATCHES_UP);
        assertEquals(startValue("special.crowdShare"), StyleStrengths.CROWD_SHARE);
    }

    private static double startValue(String path) {
        return SorceryConfig.all().stream().filter(value -> String.join(".", value.getPath()).equals(path))
                .mapToDouble(value -> ((Number) value.getDefault()).doubleValue()).findFirst().orElseThrow();
    }

    /** Powerhouse is the strongest of the four. Slow as he is, no other hits as hard. */
    @Test
    void thePowerhouseHitsHardest() {
        assertEquals(StyleStrengths.MOST, StyleStrengths.of(FightingStyle.BRACED).inParts().hit());
    }

    @Test
    void theWeakestHasTwoPartsAndTheStrongestFour() {
        List<StyleStrengths> bars = Arrays.stream(FightingStyle.values()).map(style -> StyleStrengths.of(style).inParts()).toList();
        for (ToDoubleFunction<StyleStrengths> number : NUMBERS) {
            assertEquals(2.0, bars.stream().mapToDouble(number).min().orElseThrow());
            assertEquals(4.0, bars.stream().mapToDouble(number).max().orElseThrow());
        }
    }

    /**
     * Every value of the Base is exactly in the middle of the other three. A tenth of a part cannot be seen. The single hit is
     * a little below the middle; the numbers of the damage come in a phase of their own.
     */
    @Test
    void theBaseIsInTheMiddle() {
        for (ToDoubleFunction<StyleStrengths> number : NUMBERS) {
            List<Double> others = Stream.of(FightingStyle.STEP_IN, FightingStyle.BRACED, FightingStyle.FOLDING)
                    .map(style -> number.applyAsDouble(StyleStrengths.of(style))).sorted().toList();
            double middle = (others.getFirst() + others.getLast()) / 2.0;
            double part = (others.getLast() - others.getFirst()) / (StyleStrengths.MOST - StyleStrengths.FEWEST);
            assertEquals(middle, number.applyAsDouble(StyleStrengths.of(FightingStyle.DIVERGENT)), 0.1 * part);
        }
    }

    /** The bar "hit" is the damage of one blow of the series: with the time between two blows it gives the damage per second of the series. */
    @Test
    void oneHitTimesTheHitsOfASecondIsTheDamageOfTheSeries() {
        for (FightingStyle style : FightingStyle.values()) {
            BookMove series = MovesPage.of(style).stream().filter(move -> move.when() == BookMove.When.IN_A_ROW).findFirst().orElseThrow();
            assertEquals(StyleStrengths.damagePerSecond(style, series) * StyleStrengths.secondsPerHit(style), StyleStrengths.of(style).hit(), 1.0E-9, style.name());
        }
    }
}
