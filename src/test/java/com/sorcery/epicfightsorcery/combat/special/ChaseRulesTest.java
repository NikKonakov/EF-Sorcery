package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Limits;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Opening;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** The Trickster's chase: which leap comes, and how long it goes on. Plain Java, no Minecraft needed. */
class ChaseRulesTest {

    /** Three leaps when each is paid, one plain leap without, a third of the Focus each, two seconds. */
    private static final Limits LIMITS = new Limits(3, 1, 1.0F / 3.0F, 40, true);

    /** The energy key is on and the Focus holds a leap's share; and not. */
    private static final boolean PAID = true;
    private static final boolean PLAIN = false;

    /** The leap that landed left the enemy on his feet; or it threw him away. */
    private static final boolean STANDS = true;
    private static final boolean THROWN = false;

    /** A chase whose first combo hit has landed at tick 1000. */
    private static ChaseState hitAt1000(boolean canPay) {
        ChaseState chase = new ChaseState();
        chase.hitLanded(Opening.COMBO, canPay, 1000L, LIMITS);
        return chase;
    }

    @Test
    void theHitThatLandedDecidesTheLeap() {
        assertEquals(SpecialMove.CHASE_FORWARD, ChaseRules.pick(Opening.COMBO, null));
        assertEquals(SpecialMove.CHASE_HEADBUTT, ChaseRules.pick(Opening.LAST, null));
        assertEquals(SpecialMove.CHASE_STORM, ChaseRules.pick(Opening.SPRINT, null));
        assertEquals(SpecialMove.CHASE_STORM, ChaseRules.pick(Opening.AIR, null));
    }

    @Test
    void neverTheSameLeapTwiceInARow() {
        assertEquals(SpecialMove.CHASE_UP, ChaseRules.pick(Opening.COMBO, SpecialMove.CHASE_FORWARD));
        assertEquals(SpecialMove.CHASE_UP, ChaseRules.pick(Opening.COMBO, SpecialMove.CHASE_START));
        assertEquals(SpecialMove.CHASE_FORWARD, ChaseRules.pick(Opening.SPRINT, SpecialMove.CHASE_STORM));
        assertEquals(SpecialMove.CHASE_FORWARD, ChaseRules.pick(Opening.AIR, SpecialMove.CHASE_STORM));
        assertEquals(SpecialMove.CHASE_STORM, ChaseRules.pick(Opening.AIR, SpecialMove.CHASE_DOWN));
        for (SpecialMove leap : SpecialMove.values()) {
            if (leap.isLeap()) {
                assertTrue(ChaseRules.after(leap).isLeap() && ChaseRules.after(leap) != leap, leap.id());
            }
        }
    }

    @Test
    void theLongRushNeedsThePriceOfTwoLeapsAndRoomForOneMore() {
        assertTrue(ChaseRules.rushFollows(SpecialMove.CHASE_OFF, true, false, 1.0F, LIMITS));
        assertTrue(ChaseRules.rushFollows(SpecialMove.CHASE_OFF, true, false, 2.0F * LIMITS.focusShare(), LIMITS));
        assertFalse(ChaseRules.rushFollows(SpecialMove.CHASE_OFF, true, false, 1.9F * LIMITS.focusShare(), LIMITS));
        assertFalse(ChaseRules.rushFollows(SpecialMove.CHASE_OFF, false, false, 1.0F, LIMITS), "without the energy key");
        assertFalse(ChaseRules.rushFollows(SpecialMove.CHASE_OFF, true, true, 1.0F, LIMITS), "the last leap of a chase");
        assertFalse(ChaseRules.rushFollows(SpecialMove.CHASE_FORWARD, true, false, 1.0F, LIMITS));
    }

    @Test
    void aLeapHasOnePriceAndALateOneIsDearerButNeverMoreThanAFullFocus() {
        float share = LIMITS.focusShare();
        assertEquals(share, ChaseRules.price(false, 1.0F, LIMITS));
        assertEquals(2.0F * share, ChaseRules.price(false, 2.0F, LIMITS));
        assertEquals(2.0F * share, ChaseRules.price(true, 1.0F, LIMITS), "the push-off and its rush");
        Limits dear = new Limits(3, 1, 0.6F, 40, true);
        assertEquals(1.0F, ChaseRules.price(false, 2.0F, dear));
        assertFalse(ChaseRules.rushFollows(SpecialMove.CHASE_OFF, true, false, 1.0F, dear), "no Focus holds two such leaps");
    }

    /** Two leaps are done and one more hit has landed: the flip alone would still fit, the rush after it would not, so both begin a new chase. */
    @Test
    void thePushOffWithItsRushIsNeverTheLastLeapAfterAHit() {
        assertEquals(2, ChaseRules.leapsIn(SpecialMove.CHASE_OFF, true, 1.0F, LIMITS));
        assertEquals(1, ChaseRules.leapsIn(SpecialMove.CHASE_OFF, true, 0.5F, LIMITS));
        assertEquals(1, ChaseRules.leapsIn(SpecialMove.CHASE_FORWARD, true, 1.0F, LIMITS));
        for (int together : new int[] {1, 2}) {
            ChaseState chase = hitAt1000(PAID);
            chase.leapBegins(SpecialMove.CHASE_FORWARD, PAID, 1005L, LIMITS);
            chase.leapLanded(STANDS, PAID, 1013L, LIMITS);
            chase.leapBegins(SpecialMove.CHASE_UP, PAID, 1018L, LIMITS);
            chase.leapLanded(STANDS, PAID, 1024L, LIMITS);
            chase.hitLanded(Opening.COMBO, PAID, 1040L, LIMITS);
            assertEquals(together == 2 ? 1 : 3, chase.leapBegins(SpecialMove.CHASE_OFF, together, PAID, 1045L, LIMITS));
        }
    }

    /** After the kick from behind and the headbutt he has a hit and a leap to choose from, so these wait for him. After the push-off comes the long rush. */
    @Test
    void onlyWhereTheKeyGivesOneThingTheNextLeapNeedsNoPress() {
        assertTrue(ChaseRules.goesOnByItself(SpecialMove.CHASE_FORWARD) && ChaseRules.goesOnByItself(SpecialMove.CHASE_STORM));
        for (SpecialMove move : new SpecialMove[] {SpecialMove.CHASE_ROUND, SpecialMove.CHASE_HEADBUTT, SpecialMove.CHASE_STOMP, SpecialMove.CHASE_OFF}) {
            assertFalse(ChaseRules.goesOnByItself(move), move.id());
        }
    }

    @Test
    void theFiveKeysTogetherMeanOneThing() {
        assertEquals(Held.NONE, Held.of(false, false, false, false, false));
        assertEquals(Held.RIGHT, Held.of(false, false, false, true, false));
        assertEquals(Held.LEFT, Held.of(false, false, true, false, false));
        assertEquals(Held.BACK, Held.of(false, true, false, false, false));
        // Whoever runs in and strafes wants the leap forward.
        assertEquals(Held.NONE, Held.of(true, false, false, true, false));
        assertEquals(Held.BACK, Held.of(false, true, true, false, false));
        // Two that cancel each other.
        assertEquals(Held.NONE, Held.of(false, false, true, true, false));
        assertEquals(Held.LEFT, Held.of(true, true, true, false, false));
        assertEquals(Held.SNEAK, Held.of(true, false, true, false, true));
        assertEquals(Held.NONE, Held.read(-1));
        assertEquals(Held.NONE, Held.read(99));
        assertEquals(Held.NONE, Held.read(Held.values().length), "the first number that stands for nothing");
        assertEquals(Held.SNEAK, Held.read(Held.SNEAK.ordinal()));
    }

    @Test
    void aHeldKeyChoosesTheLeapAfterAComboHitOnly() {
        ChaseState chase = hitAt1000(PAID);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(Held.NONE));
        assertEquals(SpecialMove.CHASE_ROUND, chase.choice().with(Held.LEFT));
        assertEquals(SpecialMove.CHASE_ROUND, chase.choice().with(Held.RIGHT));
        assertEquals(SpecialMove.CHASE_OFF, chase.choice().with(Held.BACK));
        // His sweep is put aside: the key says nothing.
        assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(Held.SNEAK));
        chase.leapBegins(SpecialMove.CHASE_OFF, PAID, 1005L, LIMITS);
        assertNull(chase.choice());
        chase.leapLanded(STANDS, PAID, 1010L, LIMITS);
        // After a leap the keys say nothing: from the low landing he goes straight back at the enemy.
        for (Held held : Held.values()) {
            assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(held), held.name());
        }
        chase.hitLanded(Opening.SPRINT, PAID, 1020L, LIMITS);
        assertEquals(SpecialMove.CHASE_STORM, chase.choice().with(Held.BACK));
    }

    /** After the plain leap nothing follows without the energy key and the next leap with it: only then a leap waits for the key alone. */
    @Test
    void aLeapWaitsForTheEnergyKeyOnlyAfterAPlainLeapThatLeftHimStanding() {
        ChaseState chase = hitAt1000(PLAIN);
        assertFalse(chase.waitsForEnergy(), "after an ordinary hit a plain leap is open anyway");
        chase.leapBegins(SpecialMove.CHASE_FORWARD, PLAIN, 1005L, LIMITS);
        assertFalse(chase.waitsForEnergy(), "the leap is in the air: nothing is open yet");
        chase.leapLanded(STANDS, PLAIN, 1010L, LIMITS);
        assertTrue(chase.waitsForEnergy());
        assertEquals(Optional.of(SpecialMove.CHASE_UP), chase.leapWaitingForEnergy(), "the ring at the crosshair is about this leap");
        assertNull(chase.choice(), "without the key the special key gives nothing");
        chase.energy(PAID, LIMITS);
        assertTrue(chase.waitsForEnergy() && chase.canPayNext());
        assertEquals(SpecialMove.CHASE_UP, chase.next(), "with the key it gives the next leap");
        chase.tooLate();
        assertFalse(chase.waitsForEnergy(), "the clip of the leap is over");
        assertEquals(Optional.empty(), chase.leapWaitingForEnergy());

        ChaseState thrown = hitAt1000(PLAIN);
        thrown.leapBegins(SpecialMove.CHASE_FORWARD, PLAIN, 1005L, LIMITS);
        thrown.leapLanded(THROWN, PLAIN, 1010L, LIMITS);
        assertFalse(thrown.waitsForEnergy(), "he was thrown out of reach");

        ChaseState last = hitAt1000(PAID);
        last.leapBegins(SpecialMove.CHASE_FORWARD, PAID, 1005L, LIMITS);
        last.leapLanded(STANDS, PAID, 1010L, LIMITS);
        last.leapBegins(SpecialMove.CHASE_UP, PAID, 1015L, LIMITS);
        last.leapLanded(STANDS, PAID, 1020L, LIMITS);
        last.leapBegins(SpecialMove.CHASE_DOWN, PAID, 1025L, LIMITS);
        last.leapLanded(STANDS, PAID, 1030L, LIMITS);
        assertFalse(last.waitsForEnergy(), "the chase has had all its leaps");

        ChaseState twoPlain = new ChaseState();
        Limits generous = new Limits(3, 2, 1.0F / 3.0F, 40, true);
        twoPlain.hitLanded(Opening.COMBO, PLAIN, 1000L, generous);
        twoPlain.leapBegins(SpecialMove.CHASE_FORWARD, PLAIN, 1005L, generous);
        twoPlain.leapLanded(STANDS, PLAIN, 1010L, generous);
        assertFalse(twoPlain.waitsForEnergy(), "the second leap is plain too: it needs no key");

        ChaseState nonePlain = new ChaseState();
        Limits strict = new Limits(3, 0, 1.0F / 3.0F, 40, true);
        nonePlain.hitLanded(Opening.COMBO, PLAIN, 1000L, strict);
        assertNull(nonePlain.choice(), "with no plain leaps in the config the first leap needs the key too");
        assertTrue(nonePlain.waitsForEnergy(), "so it waits for the key alone already after an ordinary hit");
    }

    /** Behind his shield the enemy is kicked in the back; without a side key nothing follows, and what a hit that landed has opened stays. */
    @Test
    void aBlockedHitOpensTheKickFromBehindForASideKey() {
        ChaseState chase = new ChaseState();
        chase.hitBlocked(PLAIN, 1000L, LIMITS);
        for (Held held : Held.values()) {
            boolean side = held == Held.LEFT || held == Held.RIGHT;
            assertEquals(side ? SpecialMove.CHASE_ROUND : null, chase.choice().with(held), held.name());
        }
        assertNull(chase.next());
        assertEquals(1, chase.leapBegins(SpecialMove.CHASE_ROUND, PLAIN, 1005L, LIMITS));
        ChaseState both = hitAt1000(PAID);
        both.hitBlocked(PAID, 1000L, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, both.choice().with(Held.NONE));
        // Not twice in a row, and not with the keys switched off.
        chase.leapLanded(STANDS, PAID, 1015L, LIMITS);
        chase.tooLate();
        chase.hitBlocked(PAID, 1025L, LIMITS);
        assertNull(chase.choice().with(Held.LEFT));
        ChaseState noKeys = new ChaseState();
        noKeys.hitBlocked(PAID, 1000L, new Limits(3, 1, 0.3F, 40, false));
        assertNull(noKeys.choice());
    }

    /** The special after the last hit is the headbutt. The movement keys give theirs as after every hit. */
    @Test
    void theLastHitOpensTheHeadbuttAndTheKeysKeepTheirLeaps() {
        ChaseState chase = new ChaseState();
        chase.hitLanded(Opening.LAST, PLAIN, 1000L, LIMITS);
        assertEquals(SpecialMove.CHASE_HEADBUTT, chase.choice().with(Held.NONE));
        assertEquals(SpecialMove.CHASE_ROUND, chase.choice().with(Held.LEFT));
        assertEquals(SpecialMove.CHASE_OFF, chase.choice().with(Held.BACK));
        assertEquals(SpecialMove.CHASE_HEADBUTT, chase.choice().with(Held.SNEAK));
    }

    /** Whoever the headbutt throws is out of reach; whoever blocked it staggers on the spot, and the leap forward follows. */
    @Test
    void afterTheHeadbuttTheChaseGoesOnOnlyFromABrokenBlock() {
        for (boolean stands : new boolean[] {STANDS, THROWN}) {
            ChaseState chase = new ChaseState();
            chase.hitLanded(Opening.LAST, PAID, 1000L, LIMITS);
            assertEquals(1, chase.leapBegins(SpecialMove.CHASE_HEADBUTT, PAID, 1005L, LIMITS));
            chase.leapLanded(stands, PAID, 1017L, LIMITS);
            assertEquals(stands ? SpecialMove.CHASE_FORWARD : null, chase.next());
            assertFalse(chase.isOver());
        }
        // As the last leap of a chase it ends it, whatever became of him.
        ChaseState last = hitAt1000(PAID);
        last.leapBegins(SpecialMove.CHASE_FORWARD, PAID, 1005L, LIMITS);
        last.leapBegins(SpecialMove.CHASE_UP, PAID, 1015L, LIMITS);
        last.leapBegins(SpecialMove.CHASE_HEADBUTT, PAID, 1025L, LIMITS);
        last.leapLanded(THROWN, PAID, 1037L, LIMITS);
        assertTrue(last.isOver());
    }

    @Test
    void theSwitchInTheConfigTakesTheKeysAway() {
        ChaseState chase = new ChaseState();
        chase.hitLanded(Opening.COMBO, PAID, 1000L, new Limits(3, 1, 0.3F, 40, false));
        assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(Held.BACK));
    }

    @Test
    void aHeldKeyDoesNotGiveTheSameLeapTwiceInARow() {
        ChaseState chase = hitAt1000(PAID);
        chase.leapBegins(SpecialMove.CHASE_ROUND, PAID, 1005L, LIMITS);
        chase.leapLanded(STANDS, PAID, 1015L, LIMITS);
        chase.hitLanded(Opening.COMBO, PAID, 1030L, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(Held.LEFT));
        assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(Held.RIGHT));
        assertEquals(SpecialMove.CHASE_OFF, chase.choice().with(Held.BACK));
    }

    @Test
    void aChaseWhoseLeapsArePaidHasThreeForwardUpAndDown() {
        ChaseState chase = hitAt1000(PAID);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next());
        assertEquals(1, chase.leapBegins(chase.next(), PAID, 1005L, LIMITS));
        assertNull(chase.next(), "nothing follows before the leap has landed");
        chase.leapLanded(STANDS, PAID, 1013L, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.next());
        assertEquals(2, chase.leapBegins(chase.next(), PAID, 1018L, LIMITS));
        chase.leapLanded(STANDS, PAID, 1024L, LIMITS);
        assertEquals(SpecialMove.CHASE_DOWN, chase.next());
        assertEquals(3, chase.leapBegins(chase.next(), PAID, 1030L, LIMITS));
        chase.leapLanded(STANDS, PAID, 1036L, LIMITS);
        assertNull(chase.next());
        assertTrue(chase.isOver());
        // A second enemy touched by the same kick changes nothing.
        chase.leapLanded(STANDS, PAID, 1036L, LIMITS);
        assertNull(chase.next());
    }

    @Test
    void onlyTheLastLeapOfAFullChaseLaysTheEnemyDown() {
        assertFalse(ChaseRules.laysDown(1, LIMITS));
        assertFalse(ChaseRules.laysDown(2, LIMITS));
        assertTrue(ChaseRules.laysDown(3, LIMITS));
        // The slow leap that belongs to no chase has the number 0.
        assertFalse(ChaseRules.laysDown(0, LIMITS));
    }

    @Test
    void withoutPaymentOnePlainLeapFollowsAndTheChaseIsOver() {
        ChaseState chase = hitAt1000(PLAIN);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next(), "the plain leap needs neither the key nor the Focus");
        assertEquals(1, chase.leapBegins(chase.next(), PLAIN, 1005L, LIMITS));
        chase.leapLanded(STANDS, PLAIN, 1013L, LIMITS);
        assertNull(chase.next(), "the second leap has to be paid");
        assertTrue(chase.isWayOpen(), "the way stays open while its clip plays: the key may still come");
        assertFalse(chase.isOver());
        // The clip is over and nothing paid: the chase is over. The next hit begins a new one.
        chase.tooLate();
        assertTrue(chase.isOver());
        chase.hitLanded(Opening.COMBO, PLAIN, 1030L, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next());
        assertEquals(1, chase.leapBegins(chase.next(), PLAIN, 1035L, LIMITS));
    }

    @Test
    void everyLeapIsPaidForItself() {
        // The author's rule. There was a fault: one short press opened all three leaps and paid for one.
        ChaseState chase = hitAt1000(PAID);
        chase.leapBegins(chase.next(), PAID, 1005L, LIMITS);
        // The press went into the first leap: when it lands the key is off.
        chase.leapLanded(STANDS, PLAIN, 1013L, LIMITS);
        assertNull(chase.next(), "the first leap was paid, the second is not: it does not open");
        // He presses again while the clip still plays.
        chase.energy(PAID, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.next());
        // And lets go, or the Focus no longer holds a share.
        chase.energy(PLAIN, LIMITS);
        assertNull(chase.next());
        chase.energy(PAID, LIMITS);
        assertEquals(2, chase.leapBegins(chase.next(), PAID, 1018L, LIMITS));
        chase.leapLanded(STANDS, PLAIN, 1024L, LIMITS);
        assertNull(chase.next(), "the third asks again");
        chase.tooLate();
        assertTrue(chase.isOver());
    }

    @Test
    void theSlowLeapIsNoWayRoundThePrice() {
        ChaseState chase = hitAt1000(PLAIN);
        chase.leapBegins(chase.next(), PLAIN, 1005L, LIMITS);
        chase.leapLanded(STANDS, PLAIN, 1013L, LIMITS);
        // No leap is given, so the key gives the special for no hit, the leap out of a run here. It belongs to no chase, and ends this one.
        assertEquals(0, chase.leapBegins(SpecialMove.CHASE_START, PLAIN, 1015L, LIMITS));
        assertTrue(chase.isOver());
        chase.leapLanded(STANDS, PAID, 1030L, LIMITS);
        assertNull(chase.next());
    }

    @Test
    void theOpeningPunchPaysForNoLeap() {
        // At the step Lag the punch with energy empties the Focus. That must not leave the chase "charged".
        ChaseState chase = hitAt1000(PLAIN);
        chase.leapBegins(chase.next(), PLAIN, 1005L, LIMITS);
        chase.leapLanded(STANDS, PLAIN, 1013L, LIMITS);
        assertNull(chase.next());
    }

    @Test
    void ordinaryHitsInBetweenDoNotCount() {
        ChaseState chase = hitAt1000(PAID);
        chase.leapBegins(chase.next(), PAID, 1005L, LIMITS);
        chase.leapLanded(STANDS, PAID, 1013L, LIMITS);
        chase.tooLate();
        assertNull(chase.next());
        chase.hitLanded(Opening.COMBO, PAID, 1040L, LIMITS);
        // Not forward again.
        assertEquals(SpecialMove.CHASE_UP, chase.next());
        assertEquals(2, chase.leapBegins(chase.next(), PAID, 1045L, LIMITS));
    }

    /** How soon the same leap may come again is the business of its cooldown, so a hit never has to wait for a new chase. */
    @Test
    void afterTheEndAHitBeginsANewChaseAndASlowLeapHasToWait() {
        ChaseState chase = hitAt1000(PAID);
        chase.leapBegins(chase.next(), PAID, 1005L, LIMITS);
        chase.end();
        assertEquals(0, chase.leapBegins(SpecialMove.CHASE_START, PAID, 1044L, LIMITS), "39 ticks after the last leap: it belongs to no chase");
        chase.leapLanded(STANDS, PAID, 1046L, LIMITS);
        assertNull(chase.next());
        chase.hitLanded(Opening.COMBO, PAID, 1050L, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next());
        assertEquals(0, chase.leaps());
        chase.end();
        chase.enemyMissed(PLAIN, 1052L, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next(), "a blow he has dodged");
        chase.end();
        chase.hitBlocked(PLAIN, 1054L, LIMITS);
        assertEquals(SpecialMove.CHASE_ROUND, chase.choice().with(Held.LEFT), "a shield");
    }

    /** Every hit of a series opens a plain leap, also after one that has landed. While the next one can be paid the chase goes on instead. */
    @Test
    void everyHitOpensAPlainLeapAnew() {
        ChaseState chase = hitAt1000(PLAIN);
        chase.leapBegins(SpecialMove.CHASE_ROUND, PLAIN, 1005L, LIMITS);
        chase.leapLanded(STANDS, PLAIN, 1013L, LIMITS);
        assertNull(chase.next());
        chase.hitLanded(Opening.COMBO, PLAIN, 1020L, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next());
        assertEquals(SpecialMove.CHASE_ROUND, chase.choice().with(Held.LEFT), "the cooldown says when, not the chase");
        chase.leapBegins(SpecialMove.CHASE_FORWARD, PLAIN, 1025L, LIMITS);
        assertEquals(1, chase.leaps());
        chase.hitLanded(Opening.COMBO, PLAIN, 1040L, LIMITS);
        chase.energy(PAID, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.next(), "paid: the second leap of the same chase");
        chase.energy(PLAIN, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next());
        chase.energy(PAID, LIMITS);
        assertEquals(2, chase.leapBegins(chase.next(), PAID, 1045L, LIMITS));
        assertNull(chase.choice());
    }

    @Test
    void aBlowBeforeTheFirstLeapCostsNothingButTheMoment() {
        ChaseState chase = hitAt1000(PAID);
        chase.end();
        assertNull(chase.next());
        chase.hitLanded(Opening.SPRINT, PAID, 1010L, LIMITS);
        assertEquals(SpecialMove.CHASE_STORM, chase.next());
    }

    @Test
    void anOldChaseIsForgotten() {
        ChaseState chase = hitAt1000(PAID);
        chase.leapBegins(chase.next(), PAID, 1005L, LIMITS);
        chase.leapLanded(STANDS, PAID, 1013L, LIMITS);
        chase.settle(1053L, LIMITS);
        assertEquals(1, chase.leaps());
        chase.settle(1054L, LIMITS);
        assertEquals(0, chase.leaps());
        assertFalse(chase.isOver());
    }

    @Test
    void theSlowLeapBeginsAChaseWhenItLands() {
        ChaseState chase = new ChaseState();
        assertEquals(1, chase.leapBegins(SpecialMove.CHASE_START, PAID, 1000L, LIMITS));
        chase.leapLanded(STANDS, PAID, 1016L, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.next());
        // Paid when it began, but when it lands the Focus holds less than a share: the next one does not open.
        ChaseState half = new ChaseState();
        half.leapBegins(SpecialMove.CHASE_START, PAID, 1000L, LIMITS);
        half.leapLanded(STANDS, PLAIN, 1016L, LIMITS);
        assertNull(half.next());
    }

    @Test
    void thePlainLeapsFollowWithoutPaymentAndTheOthersOnlyWithIt() {
        assertTrue(ChaseRules.goesOn(0, PLAIN, LIMITS));
        assertFalse(ChaseRules.goesOn(1, PLAIN, LIMITS));
        assertTrue(ChaseRules.goesOn(1, PAID, LIMITS));
        assertTrue(ChaseRules.goesOn(2, PAID, LIMITS));
        assertFalse(ChaseRules.goesOn(3, PAID, LIMITS));
    }

    @Test
    void whomHeStruckLastIsTheOneAllTheTime() {
        ChaseState series = new ChaseState();
        strikes(series, "first", 7);
        assertEquals(OptionalInt.of(7), series.struckLast());
        // The next hit meets a nearer one too, and before him.
        strikes(series, "second", 3, 7, 5);
        assertEquals(OptionalInt.of(7), series.struckLast());
        // This one goes past him: the first it meets.
        strikes(series, "third", 5, 3);
        assertEquals(OptionalInt.of(5), series.struckLast());
        // The same hit again, after the clip of the one before is over.
        series.tooLate();
        strikes(series, "third", 3);
        assertEquals(OptionalInt.of(3), series.struckLast());
    }

    private static void strikes(ChaseState series, String clip, int... whom) {
        for (int id : whom) {
            series.struck(id, clip);
            series.hitOpens(FightingStyle.BRACED, Opening.COMBO);
            series.openInClip = clip;
        }
    }

    /** All leaps of one chase together, whoever they are for. */
    private static final int MOST = 5;
    private static final int NEXT = 7;

    /** The last hit of the series has killed, and somebody else is near until tick 1012. */
    private static ChaseState killedAt1000(boolean canPay) {
        ChaseState chase = new ChaseState();
        chase.hitLanded(Opening.LAST, canPay, 1000L, LIMITS);
        chase.goesOnTo(NEXT, 1012L, MOST);
        return chase;
    }

    @Test
    void afterAKillAPaidLeapGoesOnToTheNextEnemy() {
        ChaseState chase = killedAt1000(PAID);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next(), "and not the headbutt, which has nobody left");
        assertEquals(OptionalInt.of(NEXT), chase.nextEnemy());
        assertEquals(1, chase.leapBegins(chase.next(), PAID, 1005L, LIMITS));
        assertEquals(OptionalInt.empty(), chase.nextEnemy(), "one leap for one kill");
        chase.leapLanded(STANDS, PAID, 1013L, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.next(), "with him the chase goes on as with the first");
    }

    @Test
    void withoutPaymentAKillOpensWhatEveryHitOpens() {
        ChaseState chase = killedAt1000(PLAIN);
        assertEquals(SpecialMove.CHASE_HEADBUTT, chase.next());
        assertTrue(chase.waitsForEnergy());
        assertEquals(Optional.of(SpecialMove.CHASE_FORWARD), chase.leapWaitingForEnergy());
        // The key goes down in time, and up again.
        chase.energy(PAID, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next());
        chase.energy(PLAIN, LIMITS);
        assertEquals(SpecialMove.CHASE_HEADBUTT, chase.next());
    }

    @Test
    void theNextEnemyMayBeSomebodyElseByThen() {
        ChaseState chase = killedAt1000(PAID);
        assertFalse(chase.isTooLateForTheNext(1012L));
        assertTrue(chase.isTooLateForTheNext(1013L));
        chase.nextEnemyIs(OptionalInt.of(8));
        assertEquals(OptionalInt.of(8), chase.nextEnemy());
        assertTrue(chase.isTooLateForTheNext(1013L), "nobody waits longer for him");
        // Nobody is left: the hit itself still counts.
        chase.nextEnemyIs(OptionalInt.empty());
        assertEquals(SpecialMove.CHASE_HEADBUTT, chase.next());
        // Another hit has landed by then: it decides.
        chase.goesOnTo(NEXT, 1012L, MOST);
        chase.hitLanded(Opening.COMBO, PAID, 1008L, LIMITS);
        assertEquals(OptionalInt.empty(), chase.nextEnemy());
    }

    @Test
    void theCountBeginsAnewWithEachOneButNotForEver() {
        ChaseState chase = new ChaseState();
        chase.hitLanded(Opening.COMBO, PAID, 1000L, LIMITS);
        long now = 1000L;
        for (int leap = 1; leap <= MOST; leap++) {
            chase.goesOnTo(NEXT + leap, now + 12L, MOST);
            assertEquals(OptionalInt.of(NEXT + leap), chase.nextEnemy(), "leap " + leap);
            assertEquals(1, chase.leapBegins(chase.next(), PAID, now + 2L, LIMITS));
            now += 10L;
            chase.leapLanded(STANDS, PAID, now, LIMITS);
        }
        chase.goesOnTo(NEXT, now + 12L, MOST);
        assertEquals(OptionalInt.empty(), chase.nextEnemy(), "he has had " + MOST);
        // When the chase is over another one has its own.
        chase.end();
        chase.goesOnTo(NEXT, now + 200L, MOST);
        chase.hitLanded(Opening.COMBO, PAID, now + 100L, LIMITS);
        chase.goesOnTo(NEXT, now + 200L, MOST);
        assertEquals(OptionalInt.of(NEXT), chase.nextEnemy());
    }

    @Test
    void onlyAHitInTheMiddleOfTheSeriesLetsItGoOn() {
        assertTrue(hitAt1000(PAID).isInTheSeries());
        ChaseState last = new ChaseState();
        last.hitLanded(Opening.LAST, PAID, 1000L, LIMITS);
        assertFalse(last.isInTheSeries());
        assertFalse(new ChaseState().isInTheSeries());
        ChaseState blocked = new ChaseState();
        blocked.hitBlocked(PAID, 1000L, LIMITS);
        assertTrue(blocked.isInTheSeries());
    }

    @Test
    void theNumbersCanBeChanged() {
        Limits none = new Limits(1, 0, 0.5F, 40, true);
        assertTrue(ChaseRules.goesOn(0, true, none));
        assertFalse(ChaseRules.goesOn(1, true, none));
        assertFalse(ChaseRules.goesOn(0, false, none));
        assertTrue(ChaseRules.laysDown(1, none));
        // Never more leaps without Focus than with it.
        assertFalse(ChaseRules.goesOn(2, false, new Limits(2, 5, 0.5F, 40, true)));
    }

    /** Three leaps are in the air or missed, none has ended the chase yet. The next blow finds no room in it, so it opens the first leap of a new one. */
    @Test
    void afterAsManyLeapsAsAChaseHasTheNextBlowOpensTheFirstOneAnew() {
        assertEquals(SpecialMove.CHASE_FORWARD, threeLeaps(SpecialMove.CHASE_FORWARD, chase -> chase.hitLanded(Opening.COMBO, PAID, 1030L, LIMITS)).next());
        assertEquals(SpecialMove.CHASE_FORWARD, threeLeaps(SpecialMove.CHASE_FORWARD, chase -> chase.enemyMissed(PAID, 1030L, LIMITS)).next());
        assertEquals(SpecialMove.CHASE_ROUND,
            threeLeaps(SpecialMove.CHASE_ROUND, chase -> chase.hitBlocked(PAID, 1030L, LIMITS)).choice().with(Held.LEFT));
    }

    private static ChaseState threeLeaps(SpecialMove third, Consumer<ChaseState> then) {
        ChaseState chase = hitAt1000(PAID);
        chase.leapBegins(SpecialMove.CHASE_STORM, PAID, 1005L, LIMITS);
        chase.leapBegins(SpecialMove.CHASE_UP, PAID, 1015L, LIMITS);
        assertEquals(3, chase.leapBegins(third, PAID, 1025L, LIMITS));
        then.accept(chase);
        assertTrue(chase.isWayOpen());
        return chase;
    }

    /** Two seconds after its last leap a chase is forgotten, however he goes on: with a blow, with one that is blocked or missed, or with a leap. */
    @Test
    void whateverComesAfterThePauseBelongsToANewChase() {
        for (Consumer<ChaseState> blow : List.<Consumer<ChaseState>>of(
            chase -> chase.hitLanded(Opening.COMBO, PAID, 1046L, LIMITS),
            chase -> chase.hitBlocked(PAID, 1046L, LIMITS),
            chase -> chase.enemyMissed(PAID, 1046L, LIMITS))) {
            ChaseState chase = hitAt1000(PLAIN);
            chase.leapBegins(SpecialMove.CHASE_FORWARD, PLAIN, 1005L, LIMITS);
            blow.accept(chase);
            assertEquals(0, chase.leaps());
            assertTrue(chase.canPayNext(), "what he can pay is asked with every blow");
        }
        // A leap that landed and ended its chase: the pause counts from its beginning.
        for (int since : new int[] {40, 41}) {
            ChaseState chase = hitAt1000(PAID);
            chase.leapBegins(SpecialMove.CHASE_FORWARD, PAID, 1005L, LIMITS);
            chase.leapLanded(STANDS, PAID, 1013L, LIMITS);
            chase.end();
            assertEquals(since == 40 ? 0 : 1, chase.leapBegins(SpecialMove.CHASE_START, PAID, 1005L + since, LIMITS), since + " ticks later");
        }
    }

    @Test
    void whetherTheNextLeapCanBePaidIsAskedAgainEachTime() {
        ChaseState chase = hitAt1000(PLAIN);
        assertFalse(chase.canPayNext());
        chase.hitBlocked(PAID, 1000L, LIMITS);
        assertTrue(chase.canPayNext(), "the same blow, blocked by somebody else");
        chase.leapBegins(SpecialMove.CHASE_FORWARD, PLAIN, 1005L, LIMITS);
        assertFalse(chase.canPayNext());
    }

    /** A kick that belongs to no chase lands: there is no leap after which another could follow. */
    @Test
    void aLandingWithoutALeapOpensNothing() {
        ChaseState chase = new ChaseState();
        chase.leapLanded(STANDS, PAID, 1000L, LIMITS);
        assertFalse(chase.isWayOpen());
    }

    @Test
    void theHeavyLeapsThrowHimAndTheOthersLeaveHimStanding() {
        for (SpecialMove leap : new SpecialMove[] {SpecialMove.CHASE_HEADBUTT, SpecialMove.CHASE_STOMP, SpecialMove.CHASE_TOP}) {
            assertFalse(ChaseRules.leavesHimStanding(leap), leap.id());
        }
        for (SpecialMove leap : new SpecialMove[] {SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP, SpecialMove.CHASE_STORM, SpecialMove.CHASE_ROUND}) {
            assertTrue(ChaseRules.leavesHimStanding(leap), leap.id());
        }
    }

    /** The client asks this for the sign of a leap that needs the key. */
    @Test
    void afterThePlainLeapHeIsPastThePlainOnesUntilTheChaseIsForgotten() {
        ChaseState chase = hitAt1000(PLAIN);
        assertFalse(chase.isPastThePlainOnes(1000L, LIMITS));
        chase.leapBegins(SpecialMove.CHASE_FORWARD, PLAIN, 1005L, LIMITS);
        assertTrue(chase.isPastThePlainOnes(1045L, LIMITS));
        assertFalse(chase.isPastThePlainOnes(1046L, LIMITS), "forgotten");
        chase.leapBegins(SpecialMove.CHASE_FORWARD, PLAIN, 1050L, LIMITS);
        chase.end();
        assertFalse(chase.isPastThePlainOnes(1051L, LIMITS), "over");
    }
}
