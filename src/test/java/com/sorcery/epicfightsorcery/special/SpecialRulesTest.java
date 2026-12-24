package com.sorcery.epicfightsorcery.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.config.BalanceProfile;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The rules of the special moves, one rule per test. Plain arithmetic, no Minecraft needed. */
class SpecialRulesTest {

    private static final float CLOSE = 0.0001F;

    @Test
    void whatTheKeyGivesDependsOnStyleAndSituation() {
        assertEquals(Optional.of(SpecialMove.RETURN_BLOW), SpecialRules.pick(FightingStyle.DIVERGENT, Situation.STANDING));
        assertEquals(Optional.of(SpecialMove.GUARD_CRASH), SpecialRules.pick(FightingStyle.DIVERGENT, Situation.RUNNING));
        assertEquals(Optional.empty(), SpecialRules.pick(FightingStyle.DIVERGENT, Situation.AIR));
        assertEquals(Optional.of(SpecialMove.FINAL_BLOW), SpecialRules.pick(FightingStyle.STEP_IN, Situation.STANDING));
        assertEquals(Optional.of(SpecialMove.SLIDE), SpecialRules.pick(FightingStyle.STEP_IN, Situation.RUNNING));
        assertEquals(Optional.empty(), SpecialRules.pick(FightingStyle.STEP_IN, Situation.AIR));
        assertEquals(Optional.of(SpecialMove.GROUND_BLOW), SpecialRules.pick(FightingStyle.BRACED, Situation.STANDING));
        assertEquals(Optional.of(SpecialMove.DROPKICK), SpecialRules.pick(FightingStyle.BRACED, Situation.RUNNING));
        assertEquals(Optional.of(SpecialMove.ELBOW_DROP), SpecialRules.pick(FightingStyle.BRACED, Situation.AIR));
        // Mahito's slow leap, standing or running; his others follow a hit that landed (ChaseRulesTest).
        assertEquals(Optional.of(SpecialMove.CHASE_START), SpecialRules.pick(FightingStyle.FOLDING, Situation.STANDING));
        assertEquals(Optional.of(SpecialMove.CHASE_START), SpecialRules.pick(FightingStyle.FOLDING, Situation.RUNNING));
        assertEquals(Optional.empty(), SpecialRules.pick(FightingStyle.FOLDING, Situation.AIR));
    }

    @Test
    void everyMoveBelongsToOneStyle() {
        Set<SpecialMove> given = EnumSet.noneOf(SpecialMove.class);
        for (FightingStyle style : FightingStyle.values()) {
            for (Situation situation : Situation.values()) {
                SpecialRules.pick(style, situation)
                    .ifPresent(move -> assertTrue(given.add(move) || move == SpecialMove.CHASE_START, move + " is given twice"));
            }
            assertEquals(Optional.empty(), SpecialRules.pick(style, Situation.NONE));
            assertTrue(SpecialRules.hasSpecials(style), style.id());
        }
        // The leaps that need a hit first are not among them.
        assertEquals(EnumSet.complementOf(EnumSet.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP, SpecialMove.CHASE_DOWN,
            SpecialMove.CHASE_ROUND, SpecialMove.CHASE_OFF, SpecialMove.CHASE_LOW)), given);
        assertTrue(SpecialRules.takesWholeFocus(FightingStyle.BRACED));
        assertFalse(SpecialRules.takesWholeFocus(FightingStyle.FOLDING));
    }

    @Test
    void theSlotShowsWhatTheKeyGivesAndGrayTheMoveFromStanding() {
        for (FightingStyle style : FightingStyle.values()) {
            Optional<SpecialMove> standing = SpecialRules.pick(style, Situation.STANDING);
            for (Situation situation : Situation.values()) {
                Optional<SpecialMove> now = SpecialRules.pick(style, situation);
                assertEquals(now.isPresent() ? now : standing, SpecialRules.shown(style, now), style + " " + situation);
            }
        }
        // Mahito's leap after a hit goes before what he is doing, on the ground and in the air.
        for (ChaseRules.Opening landed : ChaseRules.Opening.values()) {
            SpecialMove leap = ChaseRules.pick(landed, null);
            assertEquals(Optional.of(leap), SpecialRules.shown(FightingStyle.FOLDING, Optional.of(leap)));
        }
    }

    @Test
    void aShortDoubleTapIsNotARun() {
        assertEquals(Situation.STANDING, SpecialRules.situation(true, true, 0));
        assertEquals(Situation.STANDING, SpecialRules.situation(true, true, SpecialRules.SPRINT_TICKS - 1));
        assertEquals(Situation.RUNNING, SpecialRules.situation(true, true, SpecialRules.SPRINT_TICKS));
        // Out of a sprinting jump it is the move for the air.
        assertEquals(Situation.AIR, SpecialRules.situation(true, false, 40));
        assertEquals(Situation.NONE, SpecialRules.situation(false, true, 40));
    }

    @Test
    void onlyFromRhythmOnASpecialBreaksIntoAClipThatStillRuns() {
        assertFalse(SpecialRules.mayFollow(StyleStep.LAG, true, false));
        assertFalse(SpecialRules.mayFollow(StyleStep.ECHO, true, false));
        assertTrue(SpecialRules.mayFollow(StyleStep.RHYTHM, true, false));
        assertTrue(SpecialRules.mayFollow(StyleStep.MASTERY, true, false));
        // With nothing running, and in the pause after a hit, every step may.
        assertTrue(SpecialRules.mayFollow(StyleStep.LAG, false, false));
    }

    @Test
    void outOfAParryASpecialFlowsAtEveryStep() {
        for (StyleStep step : StyleStep.values()) {
            assertTrue(SpecialRules.mayFollow(step, true, true), step.id());
        }
    }

    /** The steps of the config's defaults: one, two, three and four impacts in a full Focus, Lag from 90%. */
    private static final DivergentFistRules.Tuning TUNING = new DivergentFistRules.Tuning(
        BalanceProfile.BALANCED.defaults(), 1.0F, 0.8F, new StyleLadderRules.Tuning(1, 2, 3, 4, 0.9F, 5, 6, 3.0F, 1, 60));

    /** {@code special.chargedFrom} of the config's defaults. */
    private static final float HALF = 0.5F;

    @Test
    void aChargedSpecialNeedsAnAlmostFullFocusAtLagAndHalfOfItLater() {
        assertFalse(SpecialRules.enough(StyleStep.LAG, 0.89F, HALF, TUNING));
        assertTrue(SpecialRules.enough(StyleStep.LAG, 0.9F, HALF, TUNING));
        for (StyleStep step : List.of(StyleStep.ECHO, StyleStep.RHYTHM, StyleStep.MASTERY)) {
            assertFalse(SpecialRules.enough(step, 0.49F, HALF, TUNING), step.id());
            assertTrue(SpecialRules.enough(step, 0.5F, HALF, TUNING), step.id());
        }
        assertFalse(SpecialRules.enough(StyleStep.MASTERY, Float.NaN, HALF, TUNING));
    }

    /** Whatever fills the Focus for a special fills it far enough, and no further than the step asks for. */
    @Test
    void theLevelToFillToIsAlwaysEnough() {
        assertEquals(1.0F, SpecialRules.chargedLevel(StyleStep.LAG, HALF, TUNING));
        for (StyleStep step : List.of(StyleStep.ECHO, StyleStep.RHYTHM, StyleStep.MASTERY)) {
            assertEquals(0.5F, SpecialRules.chargedLevel(step, HALF, TUNING), step.id());
        }
        for (StyleStep step : StyleStep.values()) {
            assertTrue(SpecialRules.enough(step, SpecialRules.chargedLevel(step, HALF, TUNING), HALF, TUNING), step.id());
        }
    }

    @Test
    void theForearmsAreUpOnlyInTheTwoMovesOfThePlainStyle() {
        assertFalse(SpecialMove.RETURN_BLOW.blocksAt(0.10F));
        assertTrue(SpecialMove.RETURN_BLOW.blocksAt(0.15F));
        assertTrue(SpecialMove.RETURN_BLOW.blocksAt(0.45F));
        assertFalse(SpecialMove.RETURN_BLOW.blocksAt(0.50F));
        assertTrue(SpecialMove.GUARD_CRASH.blocksAt(0.40F));
        assertFalse(SpecialMove.GUARD_CRASH.blocksAt(0.30F));
        for (SpecialMove move : SpecialMove.values()) {
            // -1 is the answer for "another clip plays".
            assertFalse(move.blocksAt(-1.0F), move.id());
            if (move != SpecialMove.RETURN_BLOW && move != SpecialMove.GUARD_CRASH) {
                for (float time = 0.0F; time < 2.0F; time += 0.05F) {
                    assertFalse(move.blocksAt(time), move.id());
                }
            }
        }
    }

    @Test
    void theElbowHitsHarderTheFurtherHeFellUpToALimit() {
        assertEquals(2.0F, SpecialRules.elbowDamage(2.0F, 0.0F, 0.25F, 4.0F), CLOSE);
        assertEquals(2.5F, SpecialRules.elbowDamage(2.0F, 2.0F, 0.25F, 4.0F), CLOSE);
        assertEquals(4.0F, SpecialRules.elbowDamage(2.0F, 50.0F, 0.25F, 4.0F), CLOSE);
        // A limit set below the start does not make it weaker than a plain drop.
        assertEquals(2.0F, SpecialRules.elbowDamage(2.0F, 5.0F, 0.25F, 1.0F), CLOSE);
    }

    @Test
    void theTimeToTheFloorIsThatOfAFall() {
        assertEquals(0.0F, SpecialRules.ticksToFloor(0.0F, 0.5F), CLOSE);
        // From rest, 1 block at 0.08 blocks per tick and tick: 5 ticks.
        assertEquals(5.0F, SpecialRules.ticksToFloor(1.0F, 0.0F), CLOSE);
        // The faster he falls already, the sooner.
        assertTrue(SpecialRules.ticksToFloor(3.0F, 1.0F) < SpecialRules.ticksToFloor(3.0F, 0.2F));
        // Somebody who has fallen 1 block falls at 0.4 blocks per tick.
        assertEquals(0.4F, SpecialRules.fallSpeed(1.0F), CLOSE);
        assertEquals(0.0F, SpecialRules.fallSpeed(-1.0F), CLOSE);
    }

    @Test
    void aMoveStopsInFrontOfANearEnemy() {
        // The clip travels 2.4 blocks and the soles reach 1 block further.
        assertEquals(1.0F, SpecialRules.shareOfTheWay(3.4F, 2.4F, 1.0F), CLOSE);
        assertEquals(1.0F, SpecialRules.shareOfTheWay(Float.POSITIVE_INFINITY, 2.4F, 1.0F), CLOSE);
        assertEquals(0.5F, SpecialRules.shareOfTheWay(2.2F, 2.4F, 1.0F), CLOSE);
        assertEquals(0.0F, SpecialRules.shareOfTheWay(0.5F, 2.4F, 1.0F), CLOSE);
        assertEquals(1.0F, SpecialRules.shareOfTheWay(0.5F, 0.0F, 1.0F), CLOSE);
    }

    /** 2 blocks of steps, then a lunge of 2.5. */
    @Test
    void aNearEnemyShortensTheLungeBeforeTheSteps() {
        assertEquals(2.0F, SpecialRules.shortened(2.0F, 2.0F, 4.5F, 3.0F), CLOSE);
        assertEquals(2.5F, SpecialRules.shortened(3.25F, 2.0F, 4.5F, 3.0F), CLOSE);
        assertEquals(3.0F, SpecialRules.shortened(4.5F, 2.0F, 4.5F, 3.0F), CLOSE);
        // So near that the lunge alone does not give enough: he stands where the steps end, and they are shorter.
        assertEquals(0.5F, SpecialRules.shortened(1.0F, 2.0F, 4.5F, 1.0F), CLOSE);
        assertEquals(1.0F, SpecialRules.shortened(4.5F, 2.0F, 4.5F, 1.0F), CLOSE);
        // Nobody near, and a move without steps.
        assertEquals(1.3F, SpecialRules.shortened(1.3F, 2.0F, 4.5F, 4.5F), CLOSE);
        assertEquals(1.0F, SpecialRules.shortened(2.0F, 0.0F, 4.0F, 2.0F), CLOSE);
    }

    /** Round the enemy he goes 2.13 blocks and ends 1.01 behind him: a "stand-off" on the other side. */
    @Test
    void theWayRoundAnEnemyEndsBehindHimHoweverNearHeStands() {
        assertEquals(2.13F, 2.13F * SpecialRules.shareOfTheWay(1.12F, 2.13F, -1.01F), CLOSE);
        assertEquals(0.8F + 1.01F, 2.13F * SpecialRules.shareOfTheWay(0.8F, 2.13F, -1.01F), CLOSE);
        assertEquals(1.6F + 1.01F, 2.13F + SpecialRules.extraWay(1.6F, 2.13F, -1.01F, 2.5F), CLOSE);
    }

    @Test
    void aLeapGoesAfterAnEnemyWhoWasPushedAway() {
        // The clip travels 0.1 blocks, the foot reaches 0.8 further.
        assertEquals(1.1F, SpecialRules.extraWay(2.0F, 0.1F, 0.8F, 2.5F), CLOSE);
        assertEquals(0.0F, SpecialRules.extraWay(0.7F, 0.1F, 0.8F, 2.5F), CLOSE);
        assertEquals(2.5F, SpecialRules.extraWay(3.6F, 0.1F, 0.8F, 2.5F), CLOSE);
        // Nobody there: he leaps as drawn.
        assertEquals(0.0F, SpecialRules.extraWay(Float.POSITIVE_INFINITY, 0.1F, 0.8F, 2.5F), CLOSE);
        assertEquals(0.0F, SpecialRules.extraWay(2.0F, 0.1F, 0.8F, 0.0F), CLOSE);
    }

    /**
     * Damage per second against one enemy, from the key press to the next punch, compared with the
     * ground combo of the same style: four hits in the time their "next" moments add up to
     * ({@code registry/SorceryStyleHits}) at the style's attack speed.
     */
    @Test
    void aSpecialIsNotAWayToDealMuchMoreDamageThanPunching() {
        double plain = 4.0 / (0.260 + 0.255 + 0.240 + 0.383);
        assertAtMost(plain, secondsOfAHit(SpecialPhases.RETURN_BLOW), SpecialHit.RETURN_RIGHT_JAB, SpecialHit.RETURN_LEFT_JAB, SpecialHit.RETURN_HOOK);
        assertAtMost(plain, secondsOfAHit(SpecialPhases.GUARD_CRASH), SpecialHit.CRASH_RAM);
        double stepIn = 4.0 / (0.230 + 0.203 + 0.223 + 0.350) * 1.15;
        assertAtMost(stepIn, secondsOfAHit(SpecialPhases.FINAL_BLOW), SpecialHit.FINAL_BLOW);
        // The slide touches as soon as its window opens; the kick needs 0.49 seconds.
        SpecialPhases slide = SpecialPhases.SLIDE;
        assertAtMost(stepIn, slide.defaults().windUp() + 0.49 + slide.defaults().endlagHit(), SpecialHit.SLIDE_TOUCH, SpecialHit.SLIDE_KICK);
        // Todo punches slowly, and his specials take the longest: up to 1.6 times his punching.
        double braced = 4.0 / (0.440 + 0.357 + 0.400 + 0.750) * 0.85 * 1.6;
        assertAtMost(braced, secondsOfAHit(SpecialPhases.GROUND_BLOW), SpecialHit.GROUND_BLOW);
        assertAtMost(braced, secondsOfAHit(SpecialPhases.DROPKICK), SpecialHit.DROPKICK);
        assertAtMost(braced, secondsOfAHit(SpecialPhases.ELBOW_DROP), SpecialHit.ELBOW_DROP);
        // Mahito: from the press out of a combo hit to the moment the next leap may follow, all three.
        double folding = 4.0 / (0.250 + 0.367 + 0.260 + 0.583);
        assertAtMost(folding, 3 * secondsOfAHit(SpecialPhases.CHASE_LEAP), SpecialHit.CHASE_FORWARD, SpecialHit.CHASE_UP, SpecialHit.CHASE_DOWN);
        assertAtMost(folding, secondsOfAHit(SpecialPhases.CHASE_ROUND), SpecialHit.CHASE_ROUND);
        assertAtMost(folding, secondsOfAHit(SpecialPhases.CHASE_OFF), SpecialHit.CHASE_OFF);
        assertAtMost(folding, secondsOfAHit(SpecialPhases.CHASE_LOW), SpecialHit.CHASE_LOW);
    }

    /** From the press to the moment he is free after a hit, with the config's defaults. */
    private static double secondsOfAHit(SpecialPhases phases) {
        return phases.defaults().windUp() + phases.defaults().attack() + phases.defaults().endlagHit();
    }

    private static void assertAtMost(double punchesPerSecond, double seconds, SpecialHit... hits) {
        double damage = 0.0;
        for (SpecialHit hit : hits) {
            damage += hit.defaultDamage();
        }
        assertTrue(damage / seconds <= punchesPerSecond, hits[0] + ": " + damage / seconds + " against " + punchesPerSecond);
    }

    @Test
    void everyBlowHasItsOwnPlaceInTheConfig() {
        Set<String> keys = new HashSet<>();
        for (SpecialHit hit : SpecialHit.values()) {
            assertTrue(keys.add(hit.key()), hit.key());
            assertTrue(hit.defaultDamage() > 0.0, hit.key());
            assertTrue(hit.stunSeconds() >= 0.0F, hit.key());
        }
        assertFalse(SpecialHit.GROUND_SPLASH.carriesFocus());
        assertTrue(SpecialHit.GROUND_BLOW.carriesFocus());
        assertTrue(SpecialHit.DROPKICK.knocksDown());
        assertFalse(SpecialHit.FINAL_BLOW.knocksDown());
        // Whether a leap of the chase lays somebody down depends on its number, not on the blow.
        assertTrue(SpecialHit.CHASE_FORWARD.staggers() && !SpecialHit.CHASE_FORWARD.knocksDown());
        assertFalse(SpecialHit.FINAL_BLOW.staggers());
        assertTrue(SpecialHit.CHASE_UP.lift() > 0.0F);
        assertEquals(0.0F, SpecialHit.CHASE_FORWARD.lift(), CLOSE);
    }

    /** The author's rule of Dec 24: whoever fails stands open longer than whoever hits. */
    @Test
    void aMissAndABlockCostMoreTimeThanAHit() {
        Set<String> keys = new HashSet<>();
        for (SpecialPhases phases : SpecialPhases.values()) {
            assertTrue(keys.add(phases.key()), phases.key());
            Lengths lengths = phases.defaults();
            assertTrue(lengths.endlagHit() <= lengths.endlagBlock() && lengths.endlagBlock() <= lengths.endlagMiss()
                && (lengths.endlagHit() < lengths.endlagMiss() || !phases.canFail()), phases.key());
            // A special dash goes one and a half times to twice as far as an ordinary one.
            assertTrue(!phases.isDash() || phases.defaultDashTimes() >= 1.5F && phases.defaultDashTimes() <= 2.0F, phases.key());
        }
        // Every move out of a run is a dash.
        for (FightingStyle style : FightingStyle.values()) {
            assertTrue(SpecialRules.pick(style, Situation.RUNNING).map(SpecialPhases::of).filter(SpecialPhases::isDash).isPresent(), style.id());
        }
    }

    @Test
    void aWaveReachesItsEdgeInItsLastTick() {
        assertEquals(0.875, SpecialRules.frontOfWave(7.0, 0, 8), CLOSE);
        assertEquals(7.0, SpecialRules.frontOfWave(7.0, 7, 8), CLOSE);
        assertEquals(7.0, SpecialRules.frontOfWave(7.0, 0, 0), CLOSE);
    }

    @Test
    void aCrowdSharesTheEnergyOfAWave() {
        assertEquals(0.5F, SpecialRules.shareOfOthers(1, 0.5F), CLOSE);
        assertEquals(0.5F, SpecialRules.shareOfOthers(2, 0.5F), CLOSE);
        assertEquals(0.25F, SpecialRules.shareOfOthers(4, 0.5F), CLOSE);
        assertEquals(0.0F, SpecialRules.shareOfOthers(0, 0.5F), CLOSE);
    }

    @Test
    void onlyTheHeaviestBlowsGoThroughABlock() {
        assertEquals(EnumSet.of(SpecialHit.FINAL_BLOW, SpecialHit.GROUND_BLOW, SpecialHit.DROPKICK),
            Arrays.stream(SpecialHit.values()).filter(SpecialHit::breaksBlockByDefault).collect(Collectors.toCollection(() -> EnumSet.noneOf(SpecialHit.class))));
        for (SpecialHit hit : SpecialHit.values()) {
            assertTrue(hit.defaultBlockDamage() >= 1.0, hit.key());
        }
        assertEquals(1.5, SpecialHit.CRASH_RAM.defaultBlockDamage());
        assertEquals(2.0, SpecialHit.ELBOW_DROP.defaultBlockDamage());
    }
}
