package com.sorcery.epicfightsorcery.hotbar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.hotbar.FistsInBattleRules.Step;
import org.junit.jupiter.api.Test;

/** Battle mode takes the empty slot and gives the item back, played through tick by tick as {@code client/FistsInBattle} does. */
class FistsInBattleRulesTest {

    /** A player with a tool in the hand, and what the client remembers of him. */
    private static final class Hand {
        private boolean inBattle;
        private boolean fists;
        private boolean forBattle;
        private boolean waiting;
        private boolean busy;
        private boolean weapon;
        private StyleStep step = StyleStep.LAG;

        private boolean isWanted() {
            return !fists && FistsInBattleRules.leavesTheItem(step, weapon);
        }

        void enter() {
            // The hand comes first, then the mode.
            act(FistsInBattleRules.onEnter(isWanted(), !busy));
            inBattle = true;
            tick();
        }

        void leave() {
            inBattle = false;
            tick();
        }

        void tick() {
            act(FistsInBattleRules.onTick(inBattle, fists && forBattle, waiting, waiting && isWanted(), !busy));
        }

        void selects(boolean emptySlot) {
            fists = emptySlot;
            forBattle = false;
            waiting = false;
            tick();
        }

        private void act(Step step) {
            waiting = step == Step.WAIT;
            if (step == Step.TAKE_FISTS) {
                fists = true;
                forBattle = true;
            } else if (step == Step.GIVE_BACK) {
                fists = false;
                forBattle = false;
            }
        }

        void assertFists(boolean expected, String when) {
            assertEquals(expected, fists, when);
        }
    }

    @Test
    void battleModeTakesTheFistsAndGivesTheItemBack() {
        Hand hand = new Hand();
        hand.enter();
        hand.assertFists(true, "in battle mode");
        hand.tick();
        hand.assertFists(true, "a tick later");
        hand.leave();
        hand.assertFists(false, "after battle mode");
        hand.tick();
        hand.assertFists(false, "a tick later");
    }

    @Test
    void aWeaponStaysFromRhythmOn() {
        for (StyleStep step : StyleStep.values()) {
            boolean stays = step == StyleStep.RHYTHM || step == StyleStep.MASTERY;
            Hand hand = new Hand();
            hand.weapon = true;
            hand.step = step;
            hand.enter();
            hand.assertFists(!stays, "with a weapon at " + step);
            hand.leave();
            hand.assertFists(false, "after battle mode at " + step);

            Hand tool = new Hand();
            tool.step = step;
            tool.enter();
            tool.assertFists(true, "with a tool at " + step);
        }
    }

    @Test
    void theWeaponHeTakesBackInTheFightStays() {
        Hand hand = new Hand();
        hand.weapon = true;
        hand.enter();
        hand.selects(false);
        hand.tick();
        hand.assertFists(false, "he took his weapon back at Lag");
    }

    @Test
    void whatHeSelectsHimselfStays() {
        Hand hand = new Hand();
        hand.enter();
        hand.selects(false);
        hand.assertFists(false, "he took an item in the fight");
        hand.selects(true);
        hand.leave();
        hand.assertFists(true, "he went back to the fists himself");

        Hand before = new Hand();
        before.selects(true);
        before.enter();
        before.leave();
        before.assertFists(true, "he had the fists before the fight");
    }

    @Test
    void whoeverEatsFinishesFirst() {
        Hand hand = new Hand();
        hand.busy = true;
        hand.enter();
        hand.tick();
        hand.assertFists(false, "while he eats");
        hand.busy = false;
        hand.tick();
        hand.assertFists(true, "when he is done");
        hand.leave();
        hand.assertFists(false, "after battle mode");
    }

    @Test
    void waitingEndsWithTheBattleModeOrWithAnotherSlot() {
        Hand hand = new Hand();
        hand.busy = true;
        hand.enter();
        hand.leave();
        hand.busy = false;
        hand.tick();
        hand.assertFists(false, "battle mode is over");

        Hand other = new Hand();
        other.busy = true;
        other.enter();
        other.selects(false);
        other.busy = false;
        other.tick();
        other.assertFists(false, "he selected another slot meanwhile");
    }

    @Test
    void theItemIsNotGivenBackInTheMiddleOfABlow() {
        Hand hand = new Hand();
        hand.enter();
        hand.busy = true;
        hand.leave();
        hand.assertFists(true, "the held item is locked");
        hand.busy = false;
        hand.tick();
        hand.assertFists(false, "the blow is over");
    }

    /** On and off again within one tick, and off and on again: no tick runs in between. */
    @Test
    void twoQuickPressesEndWhereTheModeEnds() {
        Hand hand = new Hand();
        hand.enter();
        hand.inBattle = false;
        hand.inBattle = true;
        hand.tick();
        hand.assertFists(true, "off and on");
        hand.leave();
        hand.assertFists(false, "and off");
    }
}
