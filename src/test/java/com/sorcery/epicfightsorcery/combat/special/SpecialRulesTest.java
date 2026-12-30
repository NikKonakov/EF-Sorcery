package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.book.StyleStrengths;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The rules of the special moves, one rule per test. Plain arithmetic, no Minecraft needed. */
class SpecialRulesTest {

    private static final float CLOSE = 0.0001F;

    /**
     * The author: "sneak" gives three styles their counter, from standing and while a series runs, and "back" never does. A side key gives every style
     * its move for the side while a series runs. From standing it has nothing of its own, because in a fight he walks to the side and back all the time.
     */
    @Test
    void sneakGivesTheStanceEverywhereAndASideKeyMeansSomethingOnlyInASeries() {
        for (FightingStyle style : FightingStyle.values()) {
            SpecialMove aside = switch (style) {
                case DIVERGENT -> SpecialMove.BACK_KICK;
                case STEP_IN -> SpecialMove.LIVER_BLOW;
                case BRACED -> SpecialMove.SIDE_SWEEP;
                case FOLDING -> SpecialMove.CHASE_ROUND;
            };
            Optional<SpecialMove> plain = SpecialRules.pick(style, Situation.STANDING);
            Optional<SpecialMove> stance = style == FightingStyle.STEP_IN ? Optional.of(SpecialMove.COUNTER_BARRAGE)
                : style == FightingStyle.BRACED ? Optional.of(SpecialMove.BRACE_ANSWER)
                : style == FightingStyle.DIVERGENT ? Optional.of(SpecialMove.ANSWER_STANCE) : plain;
            for (Situation situation : Situation.values()) {
                for (ChaseRules.Held held : ChaseRules.Held.values()) {
                    Optional<SpecialMove> expected = situation != Situation.STANDING ? SpecialRules.pick(style, situation) : switch (held) {
                        case LEFT, RIGHT -> Optional.of(aside);
                        case SNEAK -> stance;
                        case NONE, BACK -> plain;
                    };
                    assertEquals(expected, SpecialRules.pick(style, situation, held, true, move -> true), style + ", " + situation + ", " + held);
                    assertEquals(held == ChaseRules.Held.SNEAK && situation == Situation.STANDING ? stance : SpecialRules.pick(style, situation), SpecialRules.pick(style, situation, held), style + ", " + situation + ", " + held);
                    // While that move cannot begin, the key is no dead key.
                    assertEquals(SpecialRules.pick(style, situation), SpecialRules.pick(style, situation, held, true, move -> false), style + ", " + situation + ", " + held);
                }
            }
        }
    }

    @Test
    void whatTheKeyGivesDependsOnStyleAndSituation() {
        assertEquals(Optional.of(SpecialMove.TWO_HAND_PUSH), SpecialRules.pick(FightingStyle.DIVERGENT, Situation.STANDING));
        assertEquals(Optional.of(SpecialMove.FLYING_KICK), SpecialRules.pick(FightingStyle.DIVERGENT, Situation.RUNNING));
        assertEquals(Optional.of(SpecialMove.AXE_KICK), SpecialRules.pick(FightingStyle.DIVERGENT, Situation.AIR));
        assertEquals(Optional.of(SpecialMove.FINAL_BLOW), SpecialRules.pick(FightingStyle.STEP_IN, Situation.STANDING));
        assertEquals(Optional.of(SpecialMove.SLIDE), SpecialRules.pick(FightingStyle.STEP_IN, Situation.RUNNING));
        assertEquals(Optional.of(SpecialMove.AIR_KICK), SpecialRules.pick(FightingStyle.STEP_IN, Situation.AIR));
        assertEquals(Optional.of(SpecialMove.GROUND_BLOW), SpecialRules.pick(FightingStyle.BRACED, Situation.STANDING));
        assertEquals(Optional.of(SpecialMove.DROPKICK), SpecialRules.pick(FightingStyle.BRACED, Situation.RUNNING));
        assertEquals(Optional.of(SpecialMove.AIR_LARIAT), SpecialRules.pick(FightingStyle.BRACED, Situation.AIR));
        assertEquals(Optional.of(SpecialMove.ELBOW_DROP), SpecialRules.pick(FightingStyle.BRACED, Situation.LONG_FALL));
        // The Trickster's others follow a hit that landed (ChaseRulesTest).
        assertEquals(Optional.of(SpecialMove.CHASE_TOP), SpecialRules.pick(FightingStyle.FOLDING, Situation.STANDING));
        assertEquals(Optional.of(SpecialMove.CHASE_START), SpecialRules.pick(FightingStyle.FOLDING, Situation.RUNNING));
        assertEquals(Optional.of(SpecialMove.CHASE_STOMP), SpecialRules.pick(FightingStyle.FOLDING, Situation.AIR));
    }

    /** The push of the Base needs a bigger hit box. Whoever stood in his way at the press is met wherever the way has brought him. */
    @Test
    void thePushMeetsWhoeverIsInFrontAndBesideHim() {
        double zombie = 0.3;
        assertTrue(SpecialRules.isPushed(2.0, 0.0, zombie, 1.8));
        assertTrue(SpecialRules.isPushed(1.45, -1.45, zombie, 1.8));
        assertFalse(SpecialRules.isPushed(2.2, 0.0, zombie, 1.8));
        assertTrue(SpecialRules.isPushed(0.0, 1.5, zombie, 1.8), "right beside him");
        assertFalse(SpecialRules.isPushed(0.0, 1.9, zombie, 1.8));
        assertFalse(SpecialRules.isPushed(-0.4, 0.0, zombie, 1.8), "at his back");
        assertTrue(SpecialRules.isPushed(0.0, 0.0, zombie, 1.8), "on the very same spot");
        // Beside the line: one step when that is enough, and it brings him 0.6 nearer; else the bound of 2.76. Nobody stands in a gap between the two.
        for (double aside = 0.8; aside < 1.5; aside += 0.05) {
            for (double ahead = 0.8; ahead < 4.2; ahead += 0.05) {
                boolean oneStep = SpecialRules.isPushed(ahead - 0.6, aside, zombie, 1.8);
                assertTrue(oneStep || SpecialRules.isPushed(ahead - 2.76, aside, zombie, 1.8), "somebody " + ahead + " ahead and " + aside + " aside");
            }
        }
    }

    @Test
    void everyMoveBelongsToOneStyle() {
        Set<SpecialMove> given = EnumSet.noneOf(SpecialMove.class);
        for (FightingStyle style : FightingStyle.values()) {
            // Sneaking he can get another move than with no key at all, and the Powerhouse another one after a long fall than out of a jump.
            Arrays.stream(Situation.values()).flatMap(situation -> Stream.of(ChaseRules.Held.NONE, ChaseRules.Held.SNEAK)
                .map(held -> SpecialRules.pick(style, situation, held))).flatMap(Optional::stream).distinct()
                .forEach(move -> assertTrue(given.add(move), move + " is given twice"));
            SpecialRules.toTheSide(style).ifPresent(move -> assertTrue(given.add(move), move + " is given twice"));
            assertEquals(Optional.empty(), SpecialRules.pick(style, Situation.NONE));
            assertTrue(SpecialRules.hasSpecials(style), style.id());
        }
        // What needs a hit first is not among them (FollowUps).
        assertEquals(EnumSet.complementOf(EnumSet.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP, SpecialMove.CHASE_DOWN,
            SpecialMove.CHASE_OFF, SpecialMove.CHASE_LOW, SpecialMove.CHASE_HEADBUTT, SpecialMove.CHASE_STORM,
            SpecialMove.HAMMER, SpecialMove.SHOULDER_SHOVE, SpecialMove.RISING_UPPERCUT, SpecialMove.RETURN_BLOW, SpecialMove.GUARD_CRASH,
            SpecialMove.CARTWHEEL_KICK, SpecialMove.KNEE_UP)), given);
        // Every other one has a row of its own, or it could never be begun. The second and third leap follow a leap.
        for (SpecialMove move : EnumSet.complementOf(EnumSet.copyOf(given))) {
            assertTrue(Arrays.stream(FightingStyle.values()).anyMatch(style -> FollowUps.gives(style, move))
                || move == SpecialMove.CHASE_UP || move == SpecialMove.CHASE_DOWN || PutAside.is(move), move + " can never be begun");
        }
    }

    /** The author's rule: every special with cursed energy belongs to the step Mastery. */
    @Test
    void aSpecialCarriesEnergyOnlyAtMasteryWithTheKeyAndEnoughFocus() {
        for (StyleStep step : StyleStep.values()) {
            boolean mastery = step.isAtLeast(StyleStep.MASTERY);
            assertEquals(mastery, SpecialRules.carriesEnergy(true, step, StyleStep.MASTERY, 1.0F, 0.25F), step.id());
            assertFalse(SpecialRules.carriesEnergy(false, step, StyleStep.MASTERY, 1.0F, 0.25F), step.id() + " without the key");
            assertFalse(SpecialRules.carriesEnergy(true, step, StyleStep.MASTERY, 0.2F, 0.25F), step.id() + " with too little Focus");
        }
        // The config can let it begin earlier.
        assertTrue(SpecialRules.carriesEnergy(true, StyleStep.RHYTHM, StyleStep.ECHO, 1.0F, 1.0F / 3.0F));
    }

    @Test
    void theLastThirdOfAFocusIsEnoughAndAnEmptyOneNever() {
        float third = 1.0F / 3.0F;
        assertTrue(SpecialRules.holds(third, third));
        assertTrue(SpecialRules.holds(1.0F - third - third, third), "as a float leaves it");
        assertFalse(SpecialRules.holds(0.3F, third));
        assertFalse(SpecialRules.holds(0.0F, 0.0F));
    }

    @Test
    void theSlotShowsWhatTheKeyGivesAndGrayTheMoveFromStanding() {
        for (FightingStyle style : FightingStyle.values()) {
            Optional<SpecialMove> standing = SpecialRules.pick(style, Situation.STANDING);
            for (Situation situation : Situation.values()) {
                Optional<SpecialMove> now = SpecialRules.pick(style, situation);
                assertEquals(now.isPresent() ? now : standing, SpecialRules.shown(style, StyleStep.ECHO, now), style + " " + situation);
            }
        }
        // The Trickster's leap after a hit goes before what he is doing, on the ground and in the air.
        for (ChaseRules.Opening landed : List.of(ChaseRules.Opening.COMBO, ChaseRules.Opening.LAST, ChaseRules.Opening.SPRINT, ChaseRules.Opening.AIR)) {
            SpecialMove leap = ChaseRules.pick(landed, null);
            assertEquals(Optional.of(leap), SpecialRules.shown(FightingStyle.FOLDING, StyleStep.ECHO, Optional.of(leap)));
        }
    }

    /** At Lag, Base has the kick out of a run, the one in the air and Return Blow; the slot shows the kick out of a run, gray, to whoever stands. */
    @Test
    void baseHasThreeSpecialsAtLagAndAllFromEcho() {
        FightingStyle base = FightingStyle.DIVERGENT;
        for (SpecialMove move : SpecialMove.values()) {
            boolean early = Set.of(SpecialMove.FLYING_KICK, SpecialMove.AXE_KICK, SpecialMove.RETURN_BLOW).contains(move);
            assertEquals(early, SpecialRules.isOpen(base, StyleStep.LAG, move), move.name());
            assertTrue(SpecialRules.isOpen(base, StyleStep.ECHO, move), move.name());
            for (FightingStyle style : FightingStyle.values()) {
                assertTrue(style == base || SpecialRules.isOpen(style, StyleStep.LAG, move), style + " keeps " + move);
            }
        }
        assertEquals(Optional.of(SpecialMove.FLYING_KICK), SpecialRules.shown(base, StyleStep.LAG, Optional.empty()));
        assertEquals(Optional.of(SpecialMove.AXE_KICK), SpecialRules.shown(base, StyleStep.LAG, Optional.of(SpecialMove.AXE_KICK)));
        assertEquals(SpecialRules.pick(base, Situation.STANDING), SpecialRules.shown(base, StyleStep.ECHO, Optional.empty()));
    }

    @Test
    void aShortDoubleTapIsNotARun() {
        assertEquals(Situation.STANDING, SpecialRules.situation(true, true, 0, 0.0F));
        assertEquals(Situation.STANDING, SpecialRules.situation(true, true, SpecialRules.SPRINT_TICKS - 1, 0.0F));
        assertEquals(Situation.RUNNING, SpecialRules.situation(true, true, SpecialRules.SPRINT_TICKS, 0.0F));
        // Out of a sprinting jump it is the move for the air.
        assertEquals(Situation.AIR, SpecialRules.situation(true, false, 40, 0.0F));
        // Half a second of falling, and it is the one for a long fall. On the floor the fall is over.
        assertEquals(Situation.AIR, SpecialRules.situation(true, false, 0, 3.9F));
        assertEquals(Situation.LONG_FALL, SpecialRules.situation(true, false, 0, 4.0F));
        assertEquals(Situation.STANDING, SpecialRules.situation(true, true, 0, 4.0F));
        assertEquals(Situation.NONE, SpecialRules.situation(false, true, 40, 0.0F));
    }

    @Test
    void onlyFromRhythmOnASpecialBreaksIntoAClipThatStillRuns() {
        assertFalse(SpecialRules.mayFollow(StyleStep.LAG, true));
        assertFalse(SpecialRules.mayFollow(StyleStep.ECHO, true));
        assertTrue(SpecialRules.mayFollow(StyleStep.RHYTHM, true));
        assertTrue(SpecialRules.mayFollow(StyleStep.MASTERY, true));
        // With nothing running, and in the pause after a hit, every step may.
        assertTrue(SpecialRules.mayFollow(StyleStep.LAG, false));
    }

    @Test
    void theForearmsAreUpOnlyInTheTwoMovesOfThePlainStyle() {
        assertFalse(SpecialMove.RETURN_BLOW.blocksAt(0.10F));
        assertTrue(SpecialMove.RETURN_BLOW.blocksAt(0.15F));
        assertTrue(SpecialMove.RETURN_BLOW.blocksAt(0.45F));
        assertFalse(SpecialMove.RETURN_BLOW.blocksAt(0.50F));
        assertTrue(SpecialMove.GUARD_CRASH.blocksAt(0.40F));
        assertFalse(SpecialMove.GUARD_CRASH.blocksAt(0.30F));
        // Until just before they open and throw.
        assertTrue(SpecialMove.GUARD_CRASH.blocksAt(1.80F));
        assertFalse(SpecialMove.GUARD_CRASH.blocksAt(1.887F));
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
    void theSpeedOfAFallFollowsFromItsHeight() {
        // Somebody who has fallen 1 block falls at 0.4 blocks per tick.
        assertEquals(0.4F, SpecialRules.fallSpeed(1.0F), CLOSE);
        assertEquals(0.0F, SpecialRules.fallSpeed(-1.0F), CLOSE);
        assertEquals(1.0, SpecialRules.stillRises(0.4), CLOSE);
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
     * What a special that lands is worth against one enemy: at least the ordinary hits of its style in the same time,
     * and no more than a third above them.
     * The seconds are what one ground hit of each style takes, on average ({@code docs/content/animations.md}, "Pace").
     */
    @Test
    void aSpecialThatLandsIsWorthThePunchesOfTheSameTime() {
        double plain = 1.0 / StyleStrengths.secondsPerHit(FightingStyle.DIVERGENT);
        assertWorth(plain, secondsOfAHit(SpecialPhases.TWO_HAND_PUSH), SpecialHit.TWO_HAND_PUSH);
        assertWorth(LATER_LANDS, plain, secondsOfAHit(SpecialPhases.FLYING_KICK) + impact(SpecialHit.FLYING_KICK), SpecialHit.FLYING_KICK);
        assertWorth(plain, secondsOfAHit(SpecialPhases.AXE_KICK), SpecialHit.AXE_KICK);
        assertWorth(plain, secondsOfAHit(SpecialPhases.BACK_KICK) + impact(SpecialHit.BACK_KICK), SpecialHit.BACK_KICK);
        assertWorth(plain, secondsOfAHit(SpecialPhases.RETURN_BLOW), SpecialHit.RETURN_RIGHT_JAB, SpecialHit.RETURN_LEFT_JAB, SpecialHit.RETURN_STRAIGHT);
        // Three quarters of a second of wind-up with an enemy within six blocks. Further away nobody could punch him either.
        SpecialPhases ram = SpecialPhases.GUARD_CRASH;
        assertWorth(plain, 0.75 + ram.defaults().attack() + ram.defaults().endlagHit(), SpecialHit.CRASH_RAM);
        double stepIn = 1.0 / StyleStrengths.secondsPerHit(FightingStyle.STEP_IN);
        assertWorth(stepIn, secondsOfAHit(SpecialPhases.FINAL_BLOW) + impact(SpecialHit.FINAL_BLOW), SpecialHit.FINAL_BLOW);
        // The slide touches as soon as its window opens. The kick needs 0.44 more, and its impact is shorter.
        assertWorth(stepIn, SpecialPhases.SLIDE.defaults().windUp() + 0.44 + SpecialPhases.SLIDE.goesOnSeconds() + impact(SpecialHit.SLIDE_KICK),
            SpecialHit.SLIDE_TOUCH, SpecialHit.SLIDE_KICK);
        // A quarter round the enemy, so the blow comes a seventh of a second later.
        assertWorth(LATER_BESIDE, stepIn, secondsOfAHit(SpecialPhases.LIVER_BLOW) + impact(SpecialHit.LIVER_BLOW), SpecialHit.LIVER_BLOW);
        assertWorth(stepIn, secondsOfAHit(SpecialPhases.KNEE_UP) + impact(SpecialHit.KNEE_UP), SpecialHit.KNEE_UP);
        // With Focus: 0.10 from the knee to where the three blows go on. The energy itself is not counted.
        assertWorth(stepIn, SpecialPhases.KNEE_UP.defaults().windUp() + impact(SpecialHit.KNEE_UP) + 0.10 + secondsOfAHit(SpecialPhases.KNEE_BLOWS),
            SpecialHit.KNEE_UP, SpecialHit.KNEE_HOOK, SpecialHit.KNEE_FIST_DOWN, SpecialHit.KNEE_CHIN);
        assertWorth(stepIn, secondsOfAHit(SpecialPhases.CARTWHEEL_KICK) + impact(SpecialHit.CARTWHEEL_KICK), SpecialHit.CARTWHEEL_KICK);
        // From the enemy's blow on. The wait before it is the risk of this one.
        SpecialHit[] answer = new SpecialHit[19];
        Arrays.fill(answer, SpecialHit.COUNTER_PUNCH);
        answer[0] = SpecialHit.COUNTER_HOOK;
        answer[18] = SpecialHit.COUNTER_LAST;
        assertWorth(stepIn, secondsOfAHit(SpecialPhases.COUNTER_ANSWER) + impact(SpecialHit.COUNTER_LAST), answer);
        // With Focus at whoever shot, from the shot on: the slip and the tenth of a second he is gone come before the lunge.
        assertWorth(stepIn, 0.15 + 0.10 + secondsOfAHit(SpecialPhases.COUNTER_LUNGE) + impact(SpecialHit.COUNTER_SHOT), SpecialHit.COUNTER_SHOT);
        assertWorth(stepIn, secondsOfAHit(SpecialPhases.RISING_UPPERCUT) + impact(SpecialHit.RISING_UPPERCUT), SpecialHit.RISING_UPPERCUT);
        assertWorth(stepIn, secondsOfAHit(SpecialPhases.AIR_KICK) + impact(SpecialHit.AIR_KICK), SpecialHit.AIR_KICK);
        // With Focus: 0.45 from the kick to the landing and 0.12 into the lunge come on top. The energy itself is not counted.
        assertWorth(stepIn, SpecialPhases.AIR_KICK.defaults().windUp() + impact(SpecialHit.AIR_KICK) + 0.45 + 0.12 + secondsOfAHit(SpecialPhases.AIR_KICK_LUNGE)
            + impact(SpecialHit.AIR_KICK_FISTS), SpecialHit.AIR_KICK, SpecialHit.AIR_KICK_FISTS);
        double braced = 1.0 / StyleStrengths.secondsPerHit(FightingStyle.BRACED);
        assertWorth(braced, secondsOfAHit(SpecialPhases.GROUND_BLOW), SpecialHit.GROUND_BLOW);
        assertWorth(braced, secondsOfAHit(SpecialPhases.DROPKICK), SpecialHit.DROPKICK);
        assertWorth(braced, secondsOfAHit(SpecialPhases.DROPKICK_CHASE), SpecialHit.DROPKICK_CHASE);
        assertWorth(braced, secondsOfAHit(SpecialPhases.HAMMER), SpecialHit.HAMMER);
        assertWorth(braced, secondsOfAHit(SpecialPhases.ELBOW_DROP), SpecialHit.ELBOW_DROP);
        assertWorth(braced, secondsOfAHit(SpecialPhases.AIR_LARIAT) + impact(SpecialHit.AIR_LARIAT), SpecialHit.AIR_LARIAT);
        assertWorth(braced, secondsOfAHit(SpecialPhases.SHOULDER_SHOVE), SpecialHit.SHOULDER_SHOVE);
        // Against one enemy. It is his move for a crowd: each of them gets as much.
        assertWorth(LATER, braced, secondsOfAHit(SpecialPhases.SIDE_SWEEP), SpecialHit.SIDE_SWEEP);
        // He sets himself in 0.26, and the blow comes in the middle of the wait of 0.94.
        assertWorth(braced, 0.26 + 0.47 + secondsOfAHit(SpecialPhases.BRACE_ANSWER), SpecialHit.BRACE_ANSWER);
        // With the jump onto the enemy first: about 2.41 seconds until the elbow is down, and that one is as hard as after four blocks.
        double seconds = 2.41 + SpecialPhases.ELBOW_DROP.defaults().attack() + SpecialPhases.ELBOW_DROP.defaults().endlagHit();
        double both = SpecialHit.ELBOW_STOMP.defaultDamage()
            + SpecialRules.elbowDamage((float) SpecialHit.ELBOW_DROP.defaultDamage(), AirDropRules.LONG_FALL, 0.25F, 4.0F);
        assertTrue(both >= braced * seconds && both <= braced * seconds * 4.0 / 3.0, "the jump and the elbow are worth " + both / (braced * seconds));
        double folding = 1.0 / StyleStrengths.secondsPerHit(FightingStyle.FOLDING);
        assertWorth(folding, secondsOfAHit(SpecialPhases.CHASE_START), SpecialHit.CHASE_START);
        assertWorth(folding, secondsOfAHit(SpecialPhases.CHASE_RUN), SpecialHit.CHASE_START);
        // Slow, for the somersault. Damage is balanced later, for all moves together.
        assertWorth(LATER, folding, 2 * secondsOfAHit(SpecialPhases.CHASE_LEAP) + secondsOfAHit(SpecialPhases.CHASE_DOWN),
            SpecialHit.CHASE_FORWARD, SpecialHit.CHASE_UP, SpecialHit.CHASE_DOWN);
        // Seven kicks and the heel are one special.
        SpecialHit[] storm = new SpecialHit[8];
        Arrays.fill(storm, SpecialHit.CHASE_STORM_KICK);
        storm[7] = SpecialHit.CHASE_STORM_HEEL;
        assertWorth(folding, secondsOfAHit(SpecialPhases.CHASE_STORM), storm);
        assertWorth(LATER, folding, secondsOfAHit(SpecialPhases.CHASE_STORM_HOP), storm);
        // All the way round, so the blow comes a fifth of a second later.
        assertWorth(LATER_ROUND, folding, secondsOfAHit(SpecialPhases.CHASE_ROUND), SpecialHit.CHASE_ROUND);
        assertWorth(folding, secondsOfAHit(SpecialPhases.CHASE_OFF), SpecialHit.CHASE_OFF);
        // The rush begins out of the flip, 0.93 seconds after the press.
        assertWorth(folding, 0.93 + secondsOfAHit(SpecialPhases.CHASE_RUSH), SpecialHit.CHASE_OFF, SpecialHit.CHASE_RUSH);
        assertWorth(folding, secondsOfAHit(SpecialPhases.CHASE_LOW), SpecialHit.CHASE_LOW);
        assertWorth(folding, secondsOfAHit(SpecialPhases.CHASE_HEADBUTT) + impact(SpecialHit.CHASE_HEADBUTT), SpecialHit.CHASE_HEADBUTT);
        assertWorth(folding, secondsOfAHit(SpecialPhases.CHASE_STOMP) + impact(SpecialHit.CHASE_STOMP), SpecialHit.CHASE_STOMP);
        // Five quick kicks and the last one are one special.
        SpecialHit[] top = new SpecialHit[6];
        Arrays.fill(top, SpecialHit.CHASE_TOP_KICK);
        top[5] = SpecialHit.CHASE_TOP;
        assertWorth(folding, secondsOfAHit(SpecialPhases.CHASE_TOP) + impact(SpecialHit.CHASE_TOP), top);
    }

    /** From the press to the moment he can go on with the fight after a hit, with the config's defaults. */
    private static double secondsOfAHit(SpecialPhases phases) {
        return phases.defaults().windUp() + phases.defaults().attack()
            + (phases.goesOnSeconds() > 0.0F ? phases.goesOnSeconds() : phases.defaults().endlagHit());
    }

    /**
     * Seconds he waits after such a hit: its impact without the tenth of it that the clip plays meanwhile. Of the shortest set, for
     * which the damage was worked out; it is balanced anew when the author has picked one (HitStopSet).
     */
    private static double impact(SpecialHit hit) {
        return 0.9 * HitStopSet.SHORT.seconds(hit.impact());
    }

    /** So little may a move be worth until damage has its own turn. */
    private static final double LATER = 0.94;
    private static final double LATER_LANDS = 0.93;
    private static final double LATER_ROUND = 0.87;
    private static final double LATER_BESIDE = 0.90;

    private static void assertWorth(double punchesPerSecond, double seconds, SpecialHit... hits) {
        assertWorth(1.0, punchesPerSecond, seconds, hits);
    }

    private static void assertWorth(double least, double punchesPerSecond, double seconds, SpecialHit... hits) {
        double damage = 0.0;
        for (SpecialHit hit : hits) {
            damage += hit.defaultDamage();
        }
double share = damage / (punchesPerSecond * seconds);
        assertTrue(share >= least && share <= 4.0 / 3.0, hits[0] + " is worth " + share + " of the punches in the same time");
    }

    @Test
    void everyBlowHasItsOwnPlaceInTheConfig() {
        Set<String> keys = new HashSet<>();
        for (SpecialHit hit : SpecialHit.values()) {
            assertTrue(keys.add(hit.key()), hit.key());
            assertTrue(hit.defaultDamage() > 0.0, hit.key());
            assertTrue(hit.stunSeconds() >= 0.0F, hit.key());
        }
        assertFalse(SpecialHit.GROUND_SPLASH.carriesFocus() || SpecialHit.HAMMER_SPLASH.carriesFocus() || SpecialHit.CHASE_STOMP_SPLASH.carriesFocus());
        assertTrue(SpecialHit.GROUND_BLOW.carriesFocus());
        assertTrue(SpecialHit.DROPKICK.knocksDown());
        assertTrue(SpecialHit.FINAL_BLOW.knocksDown() && SpecialHit.FINAL_BLOW.isHeavy());
        // Whether a leap of the chase lays somebody down depends on its number, not on the blow.
        assertTrue(SpecialHit.CHASE_FORWARD.staggers() && !SpecialHit.CHASE_FORWARD.knocksDown());
        assertTrue(SpecialHit.SLIDE_KICK.impact() == HitKind.HEAVY && SpecialHit.FINAL_BLOW.impact() == HitKind.HEAVIEST);
        assertFalse(SpecialHit.DROPKICK.isHeavy());
        assertTrue(SpecialHit.CHASE_UP.defaultLift() > SpecialHit.FINAL_BLOW.defaultLift() && SpecialHit.FINAL_BLOW.defaultLift() > 0.0);
        assertEquals(0.0, SpecialHit.CHASE_FORWARD.defaultLift(), 0.0);
        // Knocked down he would be out of reach of the next punch, and the energy goes with the blow that counts.
        assertTrue(SpecialHit.CHASE_STORM_HEEL.bounces() && !SpecialHit.CHASE_STORM_HEEL.knocksDown() && SpecialHit.CHASE_STORM_HEEL.carriesFocus());
        for (SpecialHit before : List.of(SpecialHit.COUNTER_HOOK, SpecialHit.COUNTER_PUNCH)) {
            assertTrue(before.leadsOn() && !before.carriesFocus() && !before.knocksDown(), before.key());
        }
        assertTrue(SpecialHit.COUNTER_LAST.carriesFocus() && SpecialHit.COUNTER_LAST.knocksDown() && SpecialHit.COUNTER_LAST.isHeavy());
        assertTrue(SpecialHit.CHASE_STORM_KICK.leadsOn() && !SpecialHit.CHASE_STORM_KICK.carriesFocus());
        assertTrue(SpecialHit.LIVER_BLOW.leavesHimStanding() && !SpecialHit.LIVER_BLOW.knocksDown() && SpecialHit.LIVER_BLOW.carriesFocus());
        assertTrue(SpecialHit.CARTWHEEL_KICK.throwsToHisSide() && SpecialHit.CARTWHEEL_KICK.knocksDown() && SpecialHit.CARTWHEEL_KICK.carriesFocus());
        // Pushed away by a quick kick nobody would be there for the last one.
        assertTrue(SpecialHit.CHASE_TOP_KICK.leadsOn() && !SpecialHit.CHASE_TOP_KICK.carriesFocus() && SpecialHit.CHASE_TOP_KICK.defaultPush() == 0.0);
        assertTrue(SpecialHit.CHASE_TOP.goesRound() && SpecialHit.CHASE_TOP.carriesFocus());
    }

    /** Drawn he goes 0.4 blocks to the first blow and 1.2 to the end; he strikes from 1.2 away and ends 0.95 in front of the enemy. */
    @Test
    void aSeriesReachesTheEnemyWithItsFirstBlow() {
        for (float distance = 1.7F; distance < 3.6F; distance += 0.1F) {
            float further = SpecialRules.extraWay(distance, 0.4F, 1.2F, 2.0F);
            assertEquals(1.2F, distance - SpecialRules.wayOfASeries(0.4F, 0.4F, 1.2F, further, 1.0F, distance, 0.95F), CLOSE, "the first blow at " + distance);
            assertEquals(0.95F, distance - SpecialRules.wayOfASeries(1.2F, 0.4F, 1.2F, further, 1.0F, distance, 0.95F), CLOSE, "the end at " + distance);
        }
        // Too far away for the first blow: he goes on as drawn, and the last one may still arrive.
        assertEquals(3.2F, SpecialRules.wayOfASeries(1.2F, 0.4F, 1.2F, 2.0F, 1.0F, 5.0F, 0.95F), CLOSE);
        // Before the step he stands.
        assertEquals(-0.1F, SpecialRules.wayOfASeries(-0.1F, 0.4F, 1.2F, 2.0F, 0.0F, 3.0F, 0.95F), CLOSE);
        assertEquals(1.0F, SpecialRules.wayOfASeries(0.5F, 0.4F, 0.4F, 0.5F, 1.0F, 3.0F, 0.95F), CLOSE, "a series whose clip goes no further after its first blow");
    }

    /** Only the last blow of a special kills. */
    @Test
    void theBlowsBeforeTheLastLeaveHalfAHeart() {
        assertEquals(3.0F, SpecialRules.leavingHimAlive(3.0F, 20.0F), CLOSE);
        assertEquals(1.5F, SpecialRules.leavingHimAlive(3.0F, 2.5F), CLOSE);
        // At half a heart the blow still takes something, or it would count as stopped, and never all of it.
        for (float left : new float[] {1.0F, 0.4F, 0.00001F}) {
            float taken = SpecialRules.leavingHimAlive(3.0F, left);
            assertTrue(taken > 0.0F && taken < left && taken < 0.001F, taken + " of " + left);
        }
    }

    /** A miss of the kick in the air hurts him a little, and its splash hurts less than the kick. */
    @Test
    void aMissedAxeKickCostsALittleAndNeverTheLastHalfHeart() {
        assertEquals(19.0F, SpecialRules.healthAfterAMiss(20.0F, 1.0F), CLOSE);
        assertEquals(1.0F, SpecialRules.healthAfterAMiss(1.5F, 1.0F), CLOSE);
        assertEquals(0.5F, SpecialRules.healthAfterAMiss(0.5F, 1.0F), CLOSE);
        assertEquals(20.0F, SpecialRules.healthAfterAMiss(20.0F, -3.0F), CLOSE);
        assertEquals(0.4, SpecialHit.AXE_SPLASH.defaultDamage() / SpecialHit.AXE_KICK.defaultDamage(), 0.02);
        assertTrue(SpecialHit.AXE_SPLASH.isSplash() && !SpecialHit.AXE_SPLASH.countsAsAHit() && SpecialHit.AXE_KICK.staggersWhoeverBlocks());
    }

    @Test
    void whoeverHasFallenFartherFallsFaster() {
        // Out of rest: the first tick of a fall is less than a tenth of a block.
        assertEquals(0.04F, SpecialRules.fallsIn(0.0F, 1.0F), CLOSE);
        // Four ticks after a fall of four blocks: a little over three.
        assertEquals(3.84F, SpecialRules.fallsIn(4.0F, 4.0F), 0.01F);
        assertTrue(SpecialRules.fallsIn(10.0F, 2.7F) > SpecialRules.fallsIn(1.0F, 2.7F));
    }

    /** From straight ahead round one side to a little behind him; the other side and his back are left out. */
    @Test
    void theSweepPassesEverybodyAtOneSide() {
        // Blocks ahead and to the side, and whether the arm passes there at all.
        assertTrue(SpecialRules.hasSweptOver(1.5, 0.0, 0.0), "straight ahead at once");
        assertTrue(SpecialRules.hasSweptOver(1.5, 1.5, 0.0));
        assertFalse(SpecialRules.hasSweptOver(0.0, 1.5, 0.0), "beside him it comes later");
        assertTrue(SpecialRules.hasSweptOver(0.0, 1.5, 0.5));
        assertFalse(SpecialRules.hasSweptOver(-0.9, 1.5, 0.5));
        assertTrue(SpecialRules.hasSweptOver(-0.9, 1.5, 1.0));
        assertFalse(SpecialRules.hasSweptOver(-1.5, 0.0, 1.0), "right behind him");
        assertFalse(SpecialRules.hasSweptOver(0.0, -1.5, 1.0), "at the other side");
        assertTrue(SpecialRules.hasSweptOver(1.0, -1.0, 0.0), "whom he has stepped past");
        assertFalse(SpecialRules.hasSweptOver(0.7, -1.0, 1.0));
        // Whoever it has passed stays passed.
        for (double angle = 0.0; angle < 180.0; angle += 5.0) {
            boolean before = false;
            for (double share = 0.0; share <= 1.0; share += 0.1) {
                boolean now = SpecialRules.hasSweptOver(Math.cos(Math.toRadians(angle)), Math.sin(Math.toRadians(angle)), share);
                assertTrue(now || !before, angle + " degrees");
                before = now;
            }
        }
    }

    @Test
    void theAnswerIsTwiceTheShoulder() {
        assertTrue(SpecialHit.BRACE_ANSWER.defaultDamage() >= 2.0 * SpecialHit.SHOULDER_SHOVE.defaultDamage());
    }

    @Test
    void onlyTheStillPartOfTheWaitIsStretched() {
        assertEquals(1.0F, SpecialRules.speedOfTheWait(0.20F, 0.26F, 1.20F, 1.88F), CLOSE);
        assertEquals(0.5F, SpecialRules.speedOfTheWait(0.26F, 0.26F, 1.20F, 1.88F), CLOSE);
        assertEquals(2.0F, SpecialRules.speedOfTheWait(1.19F, 0.26F, 1.20F, 0.47F), CLOSE);
        assertEquals(1.0F, SpecialRules.speedOfTheWait(1.20F, 0.26F, 1.20F, 1.88F), CLOSE);
        // A wait of nothing is no reason to divide by it.
        assertEquals(1.0F, SpecialRules.speedOfTheWait(0.50F, 0.26F, 1.20F, 0.0F), CLOSE);
    }

    /** The shoulder sends its target away on his feet, and exactly as far as the config says, or no wall would be in reach by plan. */
    @Test
    void theShoulderShovesAndDoesNotThrow() {
        SpecialHit shove = SpecialHit.SHOULDER_SHOVE;
        assertTrue(shove.staggers() && !shove.knocksDown() && shove.stopsWhereThePushEnds() && shove.stunsAtAWall());
        assertFalse(shove.breaksBlockByDefault());
        assertTrue(shove.defaultPush() >= 4.0 && shove.defaultPush() <= 5.0);
    }

    /** The author's rule: whoever fails stands open longer than whoever hits. */
    @Test
    void aMissAndABlockCostMoreTimeThanAHit() {
        Set<String> keys = new HashSet<>();
        for (SpecialPhases phases : SpecialPhases.values()) {
            assertTrue(keys.add(phases.key()), phases.key());
            Lengths lengths = phases.defaults();
            assertTrue(lengths.endlagHit() <= lengths.endlagBlock() && lengths.endlagBlock() <= lengths.endlagMiss()
                && (lengths.endlagHit() < lengths.endlagMiss() || !phases.canFail()), phases.key());
            // What goes on with the fight comes before everything else, or it is no moment of its own.
            assertTrue(phases.goesOnSeconds() < lengths.endlagHit(), phases.key());
            // At least about five blocks, and that is the lunge alone.
            assertTrue(!phases.isDash() || phases.defaultAttackBlocks() >= 5.0F, phases.key());
        }
        // Every move out of a run is a dash.
        for (FightingStyle style : FightingStyle.values()) {
            assertTrue(SpecialRules.pick(style, Situation.RUNNING).map(move -> move == SpecialMove.CHASE_START ? SpecialPhases.CHASE_RUN : move.phases())
                .filter(SpecialPhases::isDash).isPresent(), style.id());
        }
    }

    /** Whoever staggers over the floor slows down by a tenth in every tick: he goes about ten times his last step at most. */
    @Test
    void whoeverStaggersComesToAnEnd() {
        assertEquals(0.0, SpecialRules.staggersOn(0.5, 0), CLOSE);
        assertEquals(0.455, SpecialRules.staggersOn(0.5, 1), CLOSE);
        assertEquals(10.11 * 0.5, SpecialRules.staggersOn(0.5, 200), 0.01);
        assertTrue(SpecialRules.staggersOn(0.5, 19) < SpecialRules.staggersOn(0.5, 30));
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
        assertEquals(EnumSet.of(SpecialHit.FINAL_BLOW, SpecialHit.GROUND_BLOW, SpecialHit.DROPKICK, SpecialHit.DROPKICK_CHASE, SpecialHit.HAMMER,
                SpecialHit.BRACE_ANSWER, SpecialHit.CHASE_ROUND, SpecialHit.CHASE_HEADBUTT, SpecialHit.CHASE_STOMP, SpecialHit.CHASE_TOP,
                SpecialHit.COUNTER_HOOK, SpecialHit.COUNTER_LAST, SpecialHit.COUNTER_SHOT, SpecialHit.RISING_UPPERCUT, SpecialHit.AXE_KICK,
                SpecialHit.KNEE_UP),
            Arrays.stream(SpecialHit.values()).filter(SpecialHit::breaksBlockByDefault).collect(Collectors.toCollection(() -> EnumSet.noneOf(SpecialHit.class))));
        for (SpecialHit hit : SpecialHit.values()) {
            assertTrue(hit.defaultBlockDamage() >= 1.0, hit.key());
        }
        // Whoever stays on the spot behind his broken block would be thrown or pushed away without it.
        for (SpecialHit hit : SpecialHit.values()) {
            assertTrue(!(hit.staggersWhoeverBlocks() || hit.fellsWhoeverBlocks()) || hit.breaksBlockByDefault() && (hit.knocksDown() || hit.defaultPush() > 0.0), hit.key());
            assertFalse(hit.staggersWhoeverBlocks() && hit.fellsWhoeverBlocks(), hit.key());
            assertTrue(!hit.drivesBackWhoeverBlocks() || hit.staggersWhoeverBlocks(), hit.key());
        }
        assertEquals(1.5, SpecialHit.CRASH_RAM.defaultBlockDamage());
        assertEquals(2.0, SpecialHit.ELBOW_DROP.defaultBlockDamage());
        assertEquals(2.0, SpecialHit.AIR_KICK.defaultBlockDamage());
    }

    /** What Epic Fight's client does with a key that is refused: it tries again in so many of the next ticks. */
    private static final int KEPT_TICKS = 8;

    /**
     * The special key, pressed in one tick of an ordinary hit of a style whose key gives nothing in a series but what a landed hit opens. From tick 0 on
     * the clip lets a special in; the hit has landed before that on the server, and the client hears of it in tick {@code told}. True when the
     * press goes to the server.
     */
    private static boolean isAsked(int pressed, int told) {
        for (int tick = pressed; tick <= pressed + KEPT_TICKS; tick++) {
            boolean lets = tick >= 0;
            boolean knows = tick >= told;
            boolean gone = SpecialRules.isGone(true, false, lets && !knows);
            if (lets && SpecialRules.isWorthAsking(knows, true)) {
                return !gone;
            }
            if (gone) {
                return false;
            }
        }
        return false;
    }

    /** The author: "Brawler has no special in the middle of the combo." His client dropped the press when it had not heard of the hit yet. */
    @Test
    void aPressInTheSeriesIsAskedHoweverLateTheClientHearsOfTheHit() {
        for (int told = -1; told <= 5; told++) {
            for (int pressed = -KEPT_TICKS; pressed <= 9; pressed++) {
                assertTrue(isAsked(pressed, told), "pressed in tick " + pressed + ", told in tick " + told);
            }
        }
    }

    @Test
    void whatAPressComesTo() {
        assertFalse(SpecialRules.isWorthAsking(false, false), "nothing in the water");
        assertTrue(SpecialRules.isGone(true, true, false), "a cooldown, the client knows it");
        assertTrue(SpecialRules.isGone(false, true, false));
        assertTrue(SpecialRules.isGone(false, false, true), "the server knows that the hit has met nobody");
        assertFalse(SpecialRules.isGone(false, false, false));
    }

    /**
     * The author: a sound when he tries to use a special that is on cooldown. It means that and nothing else, so it stays away where
     * something else keeps the special from beginning, and a key that is hammered does not rattle.
     */
    @Test
    void aSpecialThatWaitsIsHeardOnlyWhereTheCooldownIsInTheWay() {
        long pause = 10;
        assertTrue(SpecialRules.tellsItIsNotReady(true, false, true, -1, pause), "the first press for a special that waits");
        assertFalse(SpecialRules.tellsItIsNotReady(false, false, true, -1, pause), "a special that is ready, or a key that asks for none");
        assertFalse(SpecialRules.tellsItIsNotReady(true, true, true, -1, pause), "a press while a special of his own still runs");
        assertFalse(SpecialRules.tellsItIsNotReady(true, false, false, -1, pause), "a press while a stun, a dodge or the picture of a Black Flash holds him");
        assertFalse(SpecialRules.tellsItIsNotReady(true, false, true, 9, pause), "a second press within the pause");
        assertFalse(SpecialRules.tellsItIsNotReady(true, false, true, 0, pause), "a second press in the same tick");
        assertTrue(SpecialRules.tellsItIsNotReady(true, false, true, 10, pause), "a press when the pause is over");
        assertTrue(SpecialRules.tellsItIsNotReady(true, false, true, 3, 0), "no pause at all");
        assertTrue(SpecialRules.tellsItIsNotReady(true, false, true, -500, pause), "a new player object counts its ticks from the start again");
    }

    /** An enemy who died of a blow before the last would be gone before it: so all of them spare him, and the last one does not. */
    @Test
    void ofASpecialWithMoreBlowsOnlyTheLastKills() {
        int withMore = 0;
        for (SpecialMove move : SpecialMove.values()) {
            int last = move.hits().size() - 1;
            for (int blow = 0; blow <= last; blow++) {
                assertEquals(blow < last, move.hits().get(blow).leavesHimAlive(), move.id() + ", blow " + (blow + 1));
            }
            withMore += last > 0 ? 1 : 0;
        }
        assertEquals(6, withMore, "Return Blow and its stance, the counter, the slide, the storm, the top");
    }

    /** His chest goes back, swings in further than it was, and is as drawn again after a third of a second. */
    @Test
    void whoeverHasHyperArmorGivesWithHisShoulders() {
        assertEquals(0.0F, SpecialRules.shouldersGive(0.0F));
        assertEquals(0.0F, SpecialRules.shouldersGive(-1.0F), "not struck yet");
        assertTrue(SpecialRules.shouldersGive(0.05F) < -7.0F, "back at once");
        assertTrue(SpecialRules.shouldersGive(0.17F) > 1.0F, "then forward");
        assertEquals(0.0F, SpecialRules.shouldersGive(0.35F));
        assertEquals(0.0F, SpecialRules.shouldersGive(0.40F), "it does not swing on");
    }
}
