package com.sorcery.epicfightsorcery.combat.defense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.defense.PerfectDodgeRules.Back;
import com.sorcery.epicfightsorcery.combat.defense.PerfectDodgeRules.Blow;
import com.sorcery.epicfightsorcery.combat.defense.PerfectDodgeRules.Tuning;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import org.junit.jupiter.api.Test;

/** The plain rules of the perfect dodge: {@link PerfectDodgeRules}, {@link PerfectDodgeLimit} and what {@link DefenseState} gives back. */
class PerfectDodgeRulesTest {

    private static final Tuning START = Tuning.START;

    @Test
    void onlyABlowSomebodyStruckCounts() {
        assertTrue(PerfectDodgeRules.counts(Blow.HAND));
        assertFalse(PerfectDodgeRules.counts(Blow.SHOT), "an arrow that flies past is no feat of timing");
        assertFalse(PerfectDodgeRules.counts(Blow.TOUCH), "a slime touches all the time");
    }

    /** The author's pick: at the last moment for three styles. */
    @Test
    void threeStylesHaveToDodgeAtTheLastMoment() {
        for (FightingStyle style : new FightingStyle[] {FightingStyle.DIVERGENT, FightingStyle.STEP_IN, FightingStyle.BRACED}) {
            assertTrue(PerfectDodgeRules.isInTime(style, 0.0F, START), style.id() + ", still blending into the move");
            assertTrue(PerfectDodgeRules.isInTime(style, 0.2F, START), style.id());
            assertFalse(PerfectDodgeRules.isInTime(style, 0.25F, START), style.id() + " dodged too early: the blow goes past, and nothing comes back");
            assertTrue(START.lastMomentSeconds() < DefenseNumbers.defaultsOf(style).dodgeProtectedSeconds(),
                style.id() + ": the window is shorter than the protection, or every dodged blow would count");
        }
    }

    /** The same pick: he lives by his dodges, so every blow he dodges counts. */
    @Test
    void forTheTricksterEveryBlowHeDodgesIsAPerfectOne() {
        DefenseNumbers folding = DefenseNumbers.defaultsOf(FightingStyle.FOLDING);
        assertTrue(START.tricksterSeconds() >= folding.dodgeProtectedSeconds());
        assertTrue(START.tricksterSeconds() >= folding.dashProtectedSeconds());
        assertTrue(PerfectDodgeRules.isInTime(FightingStyle.FOLDING, folding.dodgeProtectedSeconds(), START));
        assertTrue(PerfectDodgeRules.windowSeconds(FightingStyle.FOLDING, START) > PerfectDodgeRules.windowSeconds(FightingStyle.STEP_IN, START));
    }

    @Test
    void whoeverHasMoreTimeHasItInEveryStyle() {
        Tuning longer = START.longer(1.5F);
        assertEquals(new Tuning(true, START.lastMomentSeconds() * 1.5F, START.tricksterSeconds() * 1.5F, START.oneForOne()), longer);
        assertEquals(START, START.longer(1.0F));
    }

    @Test
    void switchedOffNothingIsAPerfectDodge() {
        Tuning off = new Tuning(false, START.lastMomentSeconds(), START.tricksterSeconds(), START.oneForOne());
        for (FightingStyle style : FightingStyle.values()) {
            assertFalse(PerfectDodgeRules.isInTime(style, 0.0F, off), style.id());
        }
    }

    /** "The dodges come back, and the stamina you spent": what the move used, and no more. */
    @Test
    void onlyWhatTheMoveUsedComesBack() {
        Back afterADodge = PerfectDodgeRules.comesBack(DefenseMove.LEFT, true, 2.0F);
        assertEquals(new Back(2.0F, true, false), afterADodge, "a dodge gives the dodges back and leaves the dash alone");
        Back afterADash = PerfectDodgeRules.comesBack(DefenseMove.DASH, true, 3.0F);
        assertEquals(new Back(3.0F, false, true), afterADash, "a dash with a rest of its own gives the dash back");
        Back tricksters = PerfectDodgeRules.comesBack(DefenseMove.DASH, false, 3.0F);
        assertEquals(new Back(3.0F, true, false), tricksters, "the Trickster's dash uses up a dodge, so the dodges come back");
        assertEquals(6.0F, PerfectDodgeRules.comesBack(DefenseMove.BACK, false, 6.0F).stamina(), "the second of a pair gives back its own, dearer price");
        assertEquals(0.0F, PerfectDodgeRules.comesBack(DefenseMove.BACK, true, -1.0F).stamina(), "never less than nothing");
    }

    @Test
    void oneDodgeGivesBackOnceHoweverManyBlowsGoPast() {
        PerfectDodgeLimit limit = new PerfectDodgeLimit();
        limit.moveBegins();
        assertTrue(limit.isFree(100));
        limit.gaveBack(100, 80, false);
        assertFalse(limit.isFree(101), "the second blow past the same dodge");
        assertTrue(limit.gaveBackInThisMove());
        limit.moveBegins();
        assertTrue(limit.isFree(110), "without the limit the next dodge is free at once");
        assertFalse(limit.gaveBackInThisMove());
    }

    /** One for one: whoever only runs gets one dodge back. */
    @Test
    void theNextOneNeedsABlowOfHisOwnOrTheRest() {
        PerfectDodgeLimit limit = new PerfectDodgeLimit();
        limit.moveBegins();
        limit.gaveBack(100, 80, true);
        limit.moveBegins();
        assertFalse(limit.isFree(120), "a second dodge in time with no blow in between");
        assertEquals(60, limit.ticksUntilFree(120));
        assertTrue(limit.isFree(180), "after the rest of the style it is free by itself");
        assertEquals(0, limit.ticksUntilFree(180));
    }

    @Test
    void aBlowOfHisOwnFreesTheNextOne() {
        PerfectDodgeLimit limit = new PerfectDodgeLimit();
        limit.moveBegins();
        limit.gaveBack(100, 80, true);
        limit.blowLanded();
        limit.moveBegins();
        assertTrue(limit.isFree(105), "dodge, blow, dodge: every dodge comes back");
        assertEquals(0, limit.ticksUntilFree(105));
    }

    /** The dodge out of a parried shot begins by itself, and breaking free is paid with cursed energy: neither can give stamina away. */
    @Test
    void aMoveGivesBackOnlyWhatHisOwnKeyPaid() {
        PerfectDodgeLimit limit = new PerfectDodgeLimit();
        limit.moveBegins();
        assertFalse(limit.isHisOwn(), "the server began it");
        limit.pays(2.0F);
        limit.isPressed(false);
        assertTrue(limit.isHisOwn());
        assertEquals(2.0F, limit.paid());
        limit.moveBegins();
        assertFalse(limit.isHisOwn(), "the price of the last move says nothing about this one");
        assertEquals(0.0F, limit.paid());
        limit.isPressed(false);
        assertTrue(limit.isHisOwn());
        assertEquals(0.0F, limit.paid(), "nothing was taken, as in creative mode");
        limit.pays(2.0F);
        limit.moveBegins();
        limit.isPressed(true);
        assertTrue(limit.isHisOwn(), "he broke free: his own key");
        assertEquals(0.0F, limit.paid(), "and cursed energy paid");
    }

    @Test
    void noTesterStartsWithoutIt() {
        PerfectDodgeLimit limit = new PerfectDodgeLimit();
        assertFalse(limit.isOffForTest());
        limit.setOffForTest(true);
        assertTrue(limit.isOffForTest());
    }

    @Test
    void theRestOfADodgeIsOverAtOnce() {
        DefenseState state = new DefenseState();
        state.begins(100, Long.MIN_VALUE);
        state.usesDodgeUp(110, 4.0F);
        assertEquals(1, state.missing(120));
        state.comesBack(true, false);
        assertEquals(0, state.missing(120), "the dodge is there again");
    }

    @Test
    void theDashWithItsOwnRestComesBackAlone() {
        DefenseState state = new DefenseState();
        state.begins(100, Long.MIN_VALUE);
        state.usesDashUp(110, 4.5F);
        state.usesDodgeUp(110, 4.5F);
        assertFalse(state.mayDash(120));
        state.comesBack(false, true);
        assertTrue(state.mayDash(120), "the dash is back");
        assertEquals(1, state.missing(120), "the dodge he used before it still rests");
    }

    /** His client had taken the press for the second of a pair before it heard that the first one was perfect. */
    @Test
    void aPressOnItsWayBecomesAFirstMove() {
        DefenseState state = new DefenseState();
        state.asks(new DefenseState.Asked(DefenseMove.LEFT, true));
        state.comesBack(true, false);
        assertEquals(new DefenseState.Asked(DefenseMove.LEFT, false), state.granted().orElseThrow());
    }

    /** After a perfect first move the Trickster's next press is a first move again, at the plain price and fully protected. */
    @Test
    void afterAPerfectDodgeTheNextMoveIsNoSecondOfAPair() {
        DefenseState state = new DefenseState();
        state.begins(100, 130);
        state.usesDodgeUp(110, 4.0F);
        assertTrue(state.maySecond(120));
        state.comesBack(true, false);
        assertFalse(state.maySecond(120));
        assertEquals(0, state.missing(120));
    }
}
