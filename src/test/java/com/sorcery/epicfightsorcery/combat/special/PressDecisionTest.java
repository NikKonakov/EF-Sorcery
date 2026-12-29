package com.sorcery.epicfightsorcery.combat.special;

import static com.sorcery.epicfightsorcery.combat.special.PressDecision.NEVER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.PressDecision.Answer;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Comes;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Facts;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Flash;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Moment;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Move;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Press;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Stock;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Told;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.When;
import com.sorcery.epicfightsorcery.combat.special.StrengthenedRules.Kind;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** What a press gives: the author's rules one by one, and what must hold in every combination of the facts. */
class PressDecisionTest {
    private static final int START = 5;
    private static final int LATE = 10;
    private static final int FOCUS_NEEDS = 5;
    private static final int FULL = 160;
    private static final boolean[] BOTH = {false, true};

    // What the tests of one rule begin with: somebody is there, the Focus is full, the gauge is not.
    private static final Stock RICH = new Stock(true, 1.0F, 0.4F, 0.4F, 0.8F, 0);
    private static final Stock RICH_AND_READY = new Stock(true, 1.0F, 0.4F, 0.4F, 0.8F, FULL);
    private static final Stock POOR = new Stock(true, 0.2F, 0.4F, 0.4F, 0.8F, FULL);

    private static Press inIt(int sinceItBegan) {
        return new Press(When.WHILE_IT_RUNS, sinceItBegan, FOCUS_NEEDS, false);
    }

    private static final Press BEFORE = new Press(When.BEFORE_IT_BEGAN, 0, FOCUS_NEEDS, false);

    private static Moment untilTheBlow(int ticks) {
        return new Moment(START, ticks, ticks, ticks + 20, LATE, true, true, false);
    }

    private static Move plain(Kind kind) {
        return new Move(kind, true, Flash.NONE, false);
    }

    private static Comes comes(Move move, Press press, Moment moment, Stock stock) {
        return PressDecision.of(new Facts(move, press, moment, stock)).comes();
    }

    // The rules

    @Test
    void aSlowOneTakesFocusOnlyAtItsStart() {
        assertEquals(Comes.STRENGTHENED, comes(plain(Kind.SLOW), inIt(START), untilTheBlow(30), RICH));
        Answer late = PressDecision.of(new Facts(plain(Kind.SLOW), inIt(START + 1), untilTheBlow(29), RICH));
        assertEquals(new Answer(Comes.ORDINARY, Told.TOO_LATE, 0.0F, 0), late);
        assertEquals(Comes.IT_WAITS_FOR_THE_NEXT, comes(plain(Kind.SLOW), inIt(36), untilTheBlow(0), RICH), "its blow has landed");
    }

    @Test
    void aQuickOneTakesFocusUntilItsBlow() {
        for (int ticks = 1; ticks <= 12; ticks++) {
            Answer answer = PressDecision.of(new Facts(plain(Kind.FAST), inIt(12 - ticks), untilTheBlow(ticks), RICH));
            assertEquals(Comes.STRENGTHENED, answer.comes(), ticks + " ticks before its blow");
            assertEquals(ticks > FOCUS_NEEDS ? FOCUS_NEEDS : 0, answer.theFocusComes(), "at once where the blow would be sooner");
        }
        assertEquals(Comes.THE_FOLLOW_UP_ALONE, comes(plain(Kind.FAST), inIt(12), untilTheBlow(0), RICH), "in the tick of its blow, where the new part comes after that");
        assertEquals(Comes.IT_WAITS_FOR_THE_NEXT, comes(plain(Kind.FAST), inIt(12), new Moment(START, 0, 0, NEVER, 0, true, false, false), RICH), "and where it does not");
        assertEquals(Comes.IT_WAITS_FOR_THE_NEXT, comes(plain(Kind.FAST), inIt(13), untilTheBlow(-1), RICH), "a tick later");
    }

    @Test
    void beforeTheBlowTheWholeMoveAfterItTheFollowUpForMore() {
        Move uppercut = plain(Kind.WITH_A_FOLLOW_UP);
        assertEquals(new Answer(Comes.STRENGTHENED, Told.NOTHING, 0.4F, 0), PressDecision.of(new Facts(uppercut, inIt(6), untilTheBlow(1), RICH)), "a tick before");
        assertEquals(new Answer(Comes.THE_FOLLOW_UP_ALONE, Told.NOTHING, 0.8F, FOCUS_NEEDS), PressDecision.of(new Facts(uppercut, inIt(7), untilTheBlow(0), RICH)));
        assertEquals(Comes.THE_FOLLOW_UP_ALONE, comes(uppercut, inIt(17), untilTheBlow(-LATE), RICH), "the last tick for it");
        assertEquals(Comes.IT_WAITS_FOR_THE_NEXT, comes(uppercut, inIt(18), untilTheBlow(-LATE - 1), RICH));
        assertEquals(Comes.IT_WAITS_FOR_THE_NEXT, comes(uppercut, inIt(7), new Moment(START, 0, 0, 20, LATE, true, false, false), RICH), "nobody to follow");
    }

    @Test
    void aStanceTakesFocusAsLongAsHeWaits() {
        Move stance = new Move(Kind.WAITS, true, Flash.ITS_BLOW, false);
        assertEquals(Comes.STRENGTHENED, comes(stance, inIt(200), untilTheBlow(NEVER), RICH));
        assertEquals(Comes.BLACK_FLASH, comes(stance, inIt(200), untilTheBlow(NEVER), RICH_AND_READY), "nobody knows when his blow comes, so the gauge has to be full now");
        assertEquals(Comes.BLACK_FLASH, comes(stance, Press.NONE, untilTheBlow(NEVER), POOR), "its answer needs no Focus for that");
    }

    @Test
    void aFullGaugeMakesItABlackFlashThatIsFree() {
        Move headbutt = new Move(Kind.FAST, true, Flash.ITS_BLOW, false);
        assertEquals(new Answer(Comes.BLACK_FLASH, Told.NOTHING, 0.0F, 0), PressDecision.of(new Facts(headbutt, inIt(9), untilTheBlow(1), RICH_AND_READY)));
        assertEquals(Comes.ORDINARY, comes(headbutt, Press.NONE, untilTheBlow(10), RICH_AND_READY), "without Focus it is none");
        assertEquals(Comes.ORDINARY, comes(headbutt, BEFORE, untilTheBlow(10), POOR), "and with too little neither");
    }

    @Test
    void theGaugeHasToStayFullUntilTheBlow() {
        Move finalBlow = new Move(Kind.SLOW, true, Flash.ITS_BLOW, false);
        assertEquals(Comes.BLACK_FLASH, comes(finalBlow, BEFORE, untilTheBlow(40), new Stock(true, 1.0F, 0.4F, 0.4F, 0.8F, 40)));
        assertEquals(Comes.STRENGTHENED, comes(finalBlow, BEFORE, untilTheBlow(40), new Stock(true, 1.0F, 0.4F, 0.4F, 0.8F, 39)));
    }

    @Test
    void onlyTheSecondHookOfTheLiverBlowTakesTheFocus() {
        Move liverBlow = new Move(Kind.WITH_A_FOLLOW_UP, true, Flash.ITS_BLOW_OR_THE_SECOND, false);
        assertEquals(new Answer(Comes.BLACK_FLASH, Told.NOTHING, 0.0F, 0), PressDecision.of(new Facts(liverBlow, inIt(5), untilTheBlow(4), RICH_AND_READY)));
        assertEquals(new Answer(Comes.BLACK_FLASH, Told.NOTHING, 0.8F, FOCUS_NEEDS), PressDecision.of(new Facts(liverBlow, inIt(10), untilTheBlow(-1), RICH_AND_READY)));
    }

    @Test
    void thePushOffNeedsTwoSharesForTheRush() {
        Move pushOff = new Move(Kind.WITH_A_FOLLOW_UP, true, Flash.WHAT_FOLLOWS, false);
        assertEquals(new Answer(Comes.BLACK_FLASH, Told.NOTHING, 0.33F, FOCUS_NEEDS),
            PressDecision.of(new Facts(pushOff, BEFORE, untilTheBlow(7), new Stock(true, 0.7F, 0.33F, 0.66F, 0.66F, FULL))), "the push costs its share, the rush none");
        assertEquals(new Answer(Comes.BLACK_FLASH, Told.NOTHING, 0.0F, FOCUS_NEEDS),
            PressDecision.of(new Facts(pushOff, inIt(8), untilTheBlow(0), new Stock(true, 0.7F, 0.33F, 0.66F, 0.66F, FULL))), "called after the push, the rush alone");
        assertEquals(Comes.STRENGTHENED, comes(pushOff, BEFORE, untilTheBlow(7), new Stock(true, 0.7F, 0.33F, 0.66F, 0.66F, 0)));
        for (Press press : List.of(BEFORE, inIt(2))) {
            assertEquals(new Answer(Comes.A_LATE_IMPACT, Told.TOO_LITTLE_FOCUS, 0.33F, FOCUS_NEEDS),
                PressDecision.of(new Facts(pushOff, press, untilTheBlow(7), new Stock(true, 0.5F, 0.33F, 0.66F, 0.66F, FULL))), "enough for the push alone: " + press.when());
        }
    }

    @Test
    void inTheZoneItIsTheMoveWithoutFocusThatIsAnother() {
        Moment inTheZone = new Moment(START, 20, 0, 40, LATE, true, true, true);
        Move slide = plain(Kind.SLOW);
        assertEquals(Comes.THE_MOVE_OF_THE_ZONE, comes(slide, Press.NONE, inTheZone, RICH));
        assertEquals(Comes.STRENGTHENED, comes(slide, BEFORE, inTheZone, RICH));
        assertEquals(new Answer(Comes.THE_MOVE_OF_THE_ZONE, Told.TOO_LITTLE_FOCUS, 0.0F, 0), PressDecision.of(new Facts(slide, BEFORE, inTheZone, POOR)));
        assertEquals(Comes.IT_WAITS_FOR_THE_NEXT, comes(slide, inIt(2), inTheZone, RICH), "a tap in it changes nothing");
    }

    @Test
    void whereNoNewPartCanComeTheBlowCarriesTheEnergy() {
        assertEquals(Comes.A_LATE_IMPACT, comes(new Move(Kind.FAST, false, Flash.NONE, false), BEFORE, untilTheBlow(10), RICH), "it has none");
        assertEquals(Comes.A_LATE_IMPACT, comes(plain(Kind.FAST), BEFORE, new Moment(START, 10, 10, 30, LATE, false, true, false), RICH), "a golem");
        Moment looksDifferentFromTheStart = new Moment(START, 10, 0, 30, LATE, true, true, false);
        assertEquals(Comes.STRENGTHENED, comes(plain(Kind.FAST), BEFORE, looksDifferentFromTheStart, RICH));
        assertEquals(Comes.A_LATE_IMPACT, comes(plain(Kind.FAST), inIt(1), looksDifferentFromTheStart, RICH));
        Moment partsSoon = new Moment(START, 10, 3, 30, LATE, true, true, false);
        assertEquals(new Answer(Comes.STRENGTHENED, Told.NOTHING, 0.4F, 0), PressDecision.of(new Facts(plain(Kind.FAST), inIt(1), partsSoon, RICH)),
            "the Focus is there before the two moves part");
    }

    @Test
    void inALeapAPressCloseToItsBlowIsForTheNext() {
        Move leap = new Move(Kind.WITH_A_FOLLOW_UP, true, Flash.NONE, true);
        assertEquals(Comes.STRENGTHENED, comes(leap, inIt(1), untilTheBlow(FOCUS_NEEDS + 1), RICH));
        assertEquals(Comes.IT_WAITS_FOR_THE_NEXT, comes(leap, inIt(2), untilTheBlow(FOCUS_NEEDS), RICH));
        assertEquals(Comes.IT_WAITS_FOR_THE_NEXT, comes(leap, inIt(8), untilTheBlow(0), RICH));
    }

    @Test
    void theTableOfTheMovesIsTheOneOfTheBlackFlash() {
        assertEquals(Flash.ITS_BLOW_OR_THE_SECOND, Move.of(SpecialMove.LIVER_BLOW, FightingStyle.STEP_IN, Kind.WITH_A_FOLLOW_UP, true).flash());
        assertEquals(Flash.WHAT_FOLLOWS, Move.of(SpecialMove.CHASE_OFF, FightingStyle.FOLDING, Kind.WITH_A_FOLLOW_UP, true).flash());
        assertEquals(Flash.ITS_BLOW, Move.of(SpecialMove.HAMMER, FightingStyle.BRACED, Kind.FAST, true).flash());
        assertEquals(Flash.NONE, Move.of(SpecialMove.SIDE_SWEEP, FightingStyle.BRACED, Kind.FAST, true).flash());
        assertTrue(Move.of(SpecialMove.CHASE_UP, FightingStyle.FOLDING, Kind.WITH_A_FOLLOW_UP, true).opensTheNextLeap());
    }

    // Every combination

    /** Every kind of move, every press, every place in the move and everything he can have: the times just before, at and after each border. */
    private static int inEveryCombination(Consumer<Facts> holds) {
        List<Press> presses = new ArrayList<>(List.of(Press.NONE));
        for (int focusNeeds : new int[] {0, FOCUS_NEEDS}) {
            presses.add(new Press(When.BEFORE_IT_BEGAN, 0, focusNeeds, false));
            for (int since : new int[] {0, START, START + 1, 40}) {
                for (boolean hasItsEnergy : BOTH) {
                    presses.add(new Press(When.WHILE_IT_RUNS, since, focusNeeds, hasItsEnergy));
                }
            }
        }
        List<Moment> moments = new ArrayList<>();
        for (int blow : new int[] {NEVER, 40, FOCUS_NEEDS + 1, FOCUS_NEEDS, 1, 0, -LATE, -LATE - 1}) {
            for (int settled : new int[] {0, 3, NEVER}) {
                for (int bits = 0; bits < 8; bits++) {
                    moments.add(new Moment(START, blow, settled, blow == NEVER ? NEVER : blow + 20, LATE, (bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0));
                }
            }
        }
        List<Stock> stocks = new ArrayList<>();
        for (boolean hasTheStep : BOTH) {
            for (float focus : new float[] {0.0F, 0.32F, 0.33F, 0.65F, 0.66F, 1.0F}) {
                for (float newPart : new float[] {0.33F, 0.66F}) {
                    for (int full : new int[] {0, 1, 30, FULL}) {
                        stocks.add(new Stock(hasTheStep, focus, 0.33F, newPart, 0.66F, full));
                    }
                }
            }
        }
        int howMany = 0;
        for (Kind kind : Kind.values()) {
            for (Flash flash : Flash.values()) {
                for (boolean hasANewPart : BOTH) {
                    for (boolean opensTheNextLeap : BOTH) {
                        Move move = new Move(kind, hasANewPart, flash, opensTheNextLeap);
                        for (Press press : presses) {
                            for (Moment moment : moments) {
                                for (Stock stock : stocks) {
                                    holds.accept(new Facts(move, press, moment, stock));
                                    howMany++;
                                }
                            }
                        }
                    }
                }
            }
        }
        return howMany;
    }

    private static void isTrue(boolean condition, String what, Facts facts, Answer answer) {
        // The words are put together only for one that fails: there are millions.
        if (!condition) {
            throw new AssertionError(what + ": " + facts + " -> " + answer);
        }
    }

    @Test
    void whatHoldsInEveryCombination() {
        int howMany = inEveryCombination(facts -> {
            Answer answer = PressDecision.of(facts);
            Comes comes = answer.comes();
            Press press = facts.press();
            Moment moment = facts.moment();
            Stock stock = facts.stock();
            boolean isPressed = press.when() != When.NOT_AT_ALL;
            boolean isRunning = press.when() == When.WHILE_IT_RUNS;
            boolean beforeItsBlow = !isRunning || moment.untilItsBlow() > 0;

            isTrue(answer.takes() <= stock.focus() && answer.takes() >= 0.0F, "takes no more than there is", facts, answer);
            isTrue(answer.takes() == 0.0F || comes.isEnergy(), "takes nothing where nothing comes", facts, answer);
            isTrue(isPressed || answer.takes() == 0.0F && answer.told() == Told.NOTHING, "without a press nothing is taken or said", facts, answer);
            isTrue(stock.hasTheStep() || answer.takes() == 0.0F && answer.told() == Told.NOTHING, "before the step the key is not for specials", facts, answer);
            isTrue(comes != Comes.BLACK_FLASH || stock.gaugeStaysFull() > 0, "no Black Flash without a full gauge", facts, answer);
            isTrue(comes != Comes.BLACK_FLASH || facts.move().flash() != Flash.NONE, "nor by a move that has none", facts, answer);
            isTrue(comes != Comes.IT_WAITS_FOR_THE_NEXT || isRunning, "a press before the special is for it", facts, answer);
            isTrue(answer.told() != Told.TOO_LATE || isRunning && facts.move().kind() == Kind.SLOW && press.sinceItBegan() > START, "only a slow one says too late", facts, answer);
            isTrue(answer.told() != Told.TOO_LITTLE_FOCUS || stock.focus() < 0.66F, "too little only when it is", facts, answer);
            isTrue(comes != Comes.THE_FOLLOW_UP_ALONE || !beforeItsBlow && (facts.move().kind() == Kind.WITH_A_FOLLOW_UP || facts.move().kind() == Kind.FAST && moment.untilItsBlow() == 0), "the follow-up alone only after the blow", facts, answer);
            isTrue(comes != Comes.THE_MOVE_OF_THE_ZONE || moment.isOneOfTheZone() && !isRunning, "the Zone special only there", facts, answer);
            isTrue(!comes.isEnergy() || !beforeItsBlow || answer.theFocusComes() == 0 || answer.theFocusComes() < moment.untilItsBlow(), "the Focus is there before the blow", facts, answer);
        });
        assertEquals(22_413_312, howMany);
    }

    /** The author: "the results are strange, it is not very stable". */
    @Test
    void aPressInTimeIsNeverForNothing() {
        inEveryCombination(facts -> {
            Press press = facts.press();
            Moment moment = facts.moment();
            boolean isOver = press.when() == When.WHILE_IT_RUNS
                && (moment.untilItsBlow() <= 0 || press.hasItsEnergy() || moment.isOneOfTheZone() || facts.move().kind() == Kind.SLOW && press.sinceItBegan() > START
                    || facts.move().opensTheNextLeap() && press.untilTheFocus() >= moment.untilItsBlow());
            if (press.when() == When.NOT_AT_ALL || isOver || !facts.stock().hasTheStep()) {
                return;
            }
            Answer answer = PressDecision.of(facts);
            isTrue(answer.comes().isEnergy() || answer.told() == Told.TOO_LITTLE_FOCUS, "it comes, or he is told why not", facts, answer);
            isTrue(facts.stock().focus() < 0.33F || answer.comes().isEnergy(), "with enough Focus it comes", facts, answer);
        });
    }

    /** Without this the tests of every combination would look at nothing. */
    @Test
    void theEnergyIsInTheFourThatChangeTheSpecial() {
        assertEquals(EnumSet.of(Comes.STRENGTHENED, Comes.A_LATE_IMPACT, Comes.THE_FOLLOW_UP_ALONE, Comes.BLACK_FLASH),
            Arrays.stream(Comes.values()).filter(Comes::isEnergy).collect(Collectors.toCollection(() -> EnumSet.noneOf(Comes.class))));
    }
}
