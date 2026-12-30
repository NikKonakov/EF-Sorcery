package com.sorcery.epicfightsorcery.combat.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove.Situation;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove.Type;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.progress.book.GuideMove;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Which blows can be a Black Flash. Each name is a sentence about the game. */
class FlashMoveTest {

    @Test
    void threeStylesHaveAMoveForEachSituation() {
        for (FightingStyle style : List.of(FightingStyle.STEP_IN, FightingStyle.BRACED, FightingStyle.FOLDING)) {
            List<FlashMove> moves = FlashMove.of(style);
            // The Brawler's stance has two answers, one to a blow and one to a shot, and each of the three has one of the Zone.
            assertEquals(List.of(Situation.SERIES, Situation.DEFENCE, Situation.SIGNATURE), moves.stream().map(FlashMove::situation).distinct().toList(), style.name());
            assertEquals(style == FightingStyle.STEP_IN ? 5 : 4, moves.size(), style.name());
        }
    }

    @Test
    void theEvenStyleHasTwoAndOneInTheZone() {
        assertEquals(List.of(FlashMove.RETURN_BLOW, FlashMove.FLYING_KICK, FlashMove.ZONE_BREACH), FlashMove.of(FightingStyle.DIVERGENT));
    }

    @Test
    void theBrawlerHasLiverBlowBothAnswersOfHisStanceFinalBlowAndTheGlide() {
        assertEquals(List.of(FlashMove.LIVER_BLOW, FlashMove.COUNTER_BARRAGE, FlashMove.COUNTER_SHOT, FlashMove.FINAL_BLOW, FlashMove.ZONE_GLIDE), FlashMove.of(FightingStyle.STEP_IN));
    }

    private static final Set<FlashMove> NOT_IN_THE_GUIDE = EnumSet.of(FlashMove.COUNTER_SHOT, FlashMove.ZONE_GLIDE, FlashMove.ZONE_SHADOW, FlashMove.ZONE_ROLLER, FlashMove.ZONE_BREACH);

    /** The guide in the book marks them: every one of the twelve has a line there. The answer stance strikes the blows of Return Blow, the answer to a shot shares the line of Counter Barrage, and those of the Zone are the specials out of a run everywhere else. */
    @Test
    void everyOneOfThemStandsMarkedInTheGuide() {
        for (FightingStyle style : FightingStyle.values()) {
            Set<SpecialMove> marked = GuideMove.of(style, StyleStep.BLACK_FLASH, SpecialHit::breaksBlockByDefault).stream().filter(GuideMove::flash).filter(move -> !move.isHit()).map(GuideMove::special).collect(Collectors.toSet());
            Set<SpecialMove> deliver = Arrays.stream(SpecialMove.values()).filter(move -> FlashMove.canDeliver(move.strikesAs(), style)).collect(Collectors.toSet());
            if (style == FlashMove.LONG_RUSH.style()) {
                deliver.add(SpecialMove.CHASE_OFF);
            }
            assertEquals(deliver, marked, style.id());
            assertEquals(FlashMove.of(style).stream().filter(move -> !NOT_IN_THE_GUIDE.contains(move)).count(), marked.stream().map(SpecialMove::strikesAs).distinct().count(), style.id());
        }
    }

    /** Of the ordinary hits only the last one of the series can be one, and the guide has one line for the series. */
    @Test
    void ofTheOrdinaryHitsOnlyTheSeriesIsMarked() {
        for (FightingStyle style : FightingStyle.values()) {
            assertEquals(List.of("combo"), GuideMove.of(style, StyleStep.BLACK_FLASH, SpecialHit::breaksBlockByDefault).stream().filter(GuideMove::isHit).filter(GuideMove::flash)
                .map(move -> move.line().id().replaceFirst(".*[._]", "")).toList(), style.id());
        }
    }

    @Test
    void ofAMoveWithSeveralBlowsOnlyTheLastOneDelivers() {
        assertTrue(FlashMove.of(SpecialHit.COUNTER_LAST).isPresent());
        assertFalse(FlashMove.of(SpecialHit.COUNTER_HOOK).isPresent());
        assertFalse(FlashMove.of(SpecialHit.COUNTER_PUNCH).isPresent());
        assertFalse(FlashMove.of(SpecialHit.RETURN_LEFT_JAB).isPresent());
    }

    @Test
    void noBlowForACrowdDelivers() {
        for (SpecialHit crowd : List.of(SpecialHit.TWO_HAND_PUSH, SpecialHit.GROUND_BLOW, SpecialHit.GROUND_SPLASH, SpecialHit.SIDE_SWEEP,
            SpecialHit.AIR_LARIAT, SpecialHit.CHASE_TOP, SpecialHit.CHASE_STOMP, SpecialHit.CHASE_STORM_HEEL)) {
            assertFalse(FlashMove.of(crowd).isPresent(), crowd.name());
        }
    }

    @Test
    void noBlowDeliversTwice() {
        Set<SpecialHit> blows = EnumSet.noneOf(SpecialHit.class);
        for (FlashMove move : FlashMove.values()) {
            assertTrue(blows.add(move.blow()), move.name());
        }
    }

    @Test
    void everyMoveHasTheTypeOfWhatItIsForInAFight() {
        assertEquals(Type.EXTENDER, FlashMove.RETURN_BLOW.type());
        assertEquals(Type.STARTER, FlashMove.FLYING_KICK.type());
        assertEquals(Type.EXTENDER, FlashMove.LIVER_BLOW.type());
        assertEquals(Type.STARTER, FlashMove.COUNTER_BARRAGE.type());
        assertEquals(Type.ENDER, FlashMove.COUNTER_SHOT.type());
        assertEquals(Type.ENDER, FlashMove.FINAL_BLOW.type());
        assertEquals(Type.EXTENDER, FlashMove.ZONE_GLIDE.type());
        assertEquals(Type.ENDER, FlashMove.HAMMER.type());
        assertEquals(Type.STARTER, FlashMove.BRACE_ANSWER.type());
        assertEquals(Type.STARTER, FlashMove.DROPKICK.type());
        assertEquals(Type.ENDER, FlashMove.HEADBUTT.type());
        assertEquals(Type.EXTENDER, FlashMove.KICK_FROM_BEHIND.type());
        assertEquals(Type.ENDER, FlashMove.LONG_RUSH.type());
        assertEquals(Type.ENDER, FlashMove.ZONE_SHADOW.type());
        assertEquals(Type.ENDER, FlashMove.ZONE_ROLLER.type());
        assertEquals(Type.ENDER, FlashMove.ZONE_BREACH.type());
    }

    @Test
    void anExtenderIsAMoveThatLeavesTheEnemyNearWithoutABlackFlashToo() {
        for (FlashMove move : FlashMove.values()) {
            if (move.type() == Type.EXTENDER) {
                assertTrue(move.blow().defaultPush() <= 2.0, move.name() + " throws " + move.blow().defaultPush());
            }
        }
    }

    /** So the author took it from the drawing. */
    @Test
    void onlyTheHookAtAShooterThrowsHimAndBreaksTheGround() {
        for (FlashMove move : FlashMove.values()) {
            assertEquals(move == FlashMove.COUNTER_SHOT, FlashStrike.breaksTheGround(move) && FlashStrike.throwsFar(move.type()), move.name());
            assertEquals(move == FlashMove.COUNTER_SHOT || move.type() == Type.STARTER, FlashStrike.breaksTheGround(move), move.name() + ": the ground");
        }
    }

    @Test
    void baseAndTheBrawlerHaveAllThreeTypes() {
        // Named so that a change shows: Base has its only ender in the Zone, the Powerhouse no extender, the Trickster no starter.
        assertEquals(EnumSet.allOf(Type.class), types(FightingStyle.DIVERGENT));
        assertEquals(EnumSet.allOf(Type.class), types(FightingStyle.STEP_IN));
        assertEquals(EnumSet.of(Type.STARTER, Type.ENDER), types(FightingStyle.BRACED));
        assertEquals(EnumSet.of(Type.EXTENDER, Type.ENDER), types(FightingStyle.FOLDING));
    }

    @Test
    void everyEnderThrowsFartherThanEveryStarterAndExtender() {
        // A starter does not throw at all, an extender two blocks.
        for (FlashMove ender : FlashMove.values()) {
            for (FlashMove near : FlashMove.values()) {
                if (ender.type() == Type.ENDER && near.type() != Type.ENDER) {
                    assertTrue(flight(ender) > flight(near), ender.name() + " " + flight(ender) + " against " + near.name() + " " + flight(near));
                }
            }
        }
    }

    @Test
    void theLongRushThrowsFartherThanEveryOtherBlackFlash() {
        for (FlashMove move : FlashMove.values()) {
            if (!move.isLongRush()) {
                assertTrue(flight(move) < flight(FlashMove.LONG_RUSH), move.name() + " throws " + flight(move));
            }
        }
    }

    @Test
    void aBlackFlashIsOnlyHisOwnStylesMoveWithALockedGaugeAndRoomInTheZone() {
        assertTrue(FlashStrike.delivers(true, true, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, true));
        assertFalse(FlashStrike.delivers(false, true, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, true), "the gauge is not locked");
        assertFalse(FlashStrike.delivers(true, false, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, true), "the step is not open");
        assertFalse(FlashStrike.delivers(true, true, FightingStyle.BRACED, SpecialHit.FINAL_BLOW, true), "another style's move");
        assertFalse(FlashStrike.delivers(true, true, FightingStyle.STEP_IN, SpecialHit.KNEE_UP, true), "not a delivering move");
        assertFalse(FlashStrike.delivers(true, true, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, false), "the Zone has had its four");
    }

    @Test
    void theBlowThatWouldFillTheGaugeIsNotABlackFlashItself() {
        // The order for one blow: first the question, then the feeding. With the gauge a piece short the special only fills it.
        float gauge = 11.0F / 12.0F;
        assertFalse(FlashStrike.delivers(false, true, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, true));
        float after = FlashModel.afterGain(gauge, FlashModel.gain(FlashModel.Feed.SPECIAL, false, false, false, FlashTuning.START));
        assertTrue(FlashModel.fills(gauge, after));
    }

    @Test
    void theDeliveringMovesThatRestLongerThanTheLockAreReadyWhenTheGaugeLocks() {
        // A rest of 12 s against a lock of 8 s: the reason for the rule.
        assertTrue(SpecialCooldown.DEFAULT_SECONDS > FlashTuning.START.lockSeconds());
        assertEquals(List.of(SpecialMove.RETURN_BLOW), FlashMove.readyAtLock(FightingStyle.DIVERGENT, true));
        assertEquals(List.of(SpecialMove.LIVER_BLOW, SpecialMove.COUNTER_BARRAGE), FlashMove.readyAtLock(FightingStyle.STEP_IN, true));
        assertEquals(List.of(SpecialMove.BRACE_ANSWER), FlashMove.readyAtLock(FightingStyle.BRACED, true));
        assertEquals(List.of(SpecialMove.CHASE_ROUND), FlashMove.readyAtLock(FightingStyle.FOLDING, true));
    }

    @Test
    void everyDeliveringMoveThatRestsIsAmongTheOnesMadeReady() {
        for (FlashMove move : FlashMove.values()) {
            boolean rests = SpecialCooldown.MOVES.stream().anyMatch(waits -> waits.hits().contains(move.blow()));
            boolean freed = FlashMove.readyAtLock(move.style(), true).stream().anyMatch(ready -> ready.hits().contains(move.blow()));
            assertEquals(rests, freed, move.name());
        }
    }

    @Test
    void noOtherSpecialIsMadeReady() {
        // Rising Knee and Side Sweep rest too, and deliver nothing: their rest stays.
        for (FightingStyle style : FightingStyle.values()) {
            assertFalse(FlashMove.readyAtLock(style, true).contains(SpecialMove.KNEE_UP), style.name());
            assertFalse(FlashMove.readyAtLock(style, true).contains(SpecialMove.SIDE_SWEEP), style.name());
        }
    }

    @Test
    void withTheSettingOffNoRestEnds() {
        assertEquals(List.of(), FlashMove.readyAtLock(FightingStyle.STEP_IN, false));
    }

    private static double flight(FlashMove move) {
        return FlashStrike.flightBlocks(move, false, true, StrikeTuning.START);
    }

    private static Set<Type> types(FightingStyle style) {
        Set<Type> types = EnumSet.noneOf(Type.class);
        FlashMove.of(style).forEach(move -> types.add(move.type()));
        return types;
    }
}
