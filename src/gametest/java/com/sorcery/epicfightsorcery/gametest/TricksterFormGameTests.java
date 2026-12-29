package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.FormFight.TICKS;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.TimedHit;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.Chasing;
import com.sorcery.epicfightsorcery.combat.special.LeapsGoOn;
import com.sorcery.epicfightsorcery.combat.special.SpecialCharge;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.combat.special.StompPath;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignals;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * What the Trickster's specials become with Focus at Mastery. Each costs a leap's share, and where the new part has nothing to do the ordinary one comes
 * with its late second impact.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TricksterFormGameTests {
    private TricksterFormGameTests() {}

    private static final float CLOSE = 0.002F;
    /** What a blow that is not the last one leaves him. */
    private static final float HALF_A_HEART = 1.0F;
    /** So near every kick and the forehead meet somebody, though no clip moves the stand-in. */
    private static final double NEAR = 0.8;

    private static FormFight fight(GameTestHelper helper) {
        FormFight fight = new FormFight(helper, "sorcery_test_trickster_form", FightingStyle.FOLDING);
        fight.player.setData(SorceryAttachments.CHASE, new ChaseState());
        SpecialCooldowns.clear(fight.player);
        SpecialSlot.settle(fight.player);
        fight.patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        fight.patch.preTick();
        return fight;
    }

    /** One leap's share is gone, and so many impacts are still on their way: none when the energy is in the new part. */
    private static boolean paysForOneLeap(FormFight fight, int impacts) {
        return Math.abs(fight.focus() - (1.0F - SorceryConfig.SPECIAL.chaseLimits().focusShare())) < CLOSE && fight.impacts() == impacts;
    }

    private static boolean shows(Mob mob, AnimationAccessor<? extends StaticAnimation> clip) {
        return plays(EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class), clip);
    }

    private static double ahead(FormFight fight) {
        return fight.player.getZ() - RUNWAY.z;
    }

    // =====================================================================
    // Spinning Top
    // =====================================================================

    /** From the first turn on he goes through all of them: each is met on the way and gives way, nobody is thrown before the last kick, and he ends beyond the first. */
    @GameTest(template = "empty")
    public static void theTopTravelsThroughTheCrowd(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        for (double[] place : new double[][] {{1.2, 0.0}, {2.4, 0.4}, {3.6, -0.4}}) {
            fight.with(EntityType.HUSK, place[0], place[1]);
        }
        fight.goesAlong(SorcerySpecials.CHASE_TOP_TRAVELS, () -> fight.starts(SpecialMove.CHASE_TOP), tick -> { });
        fight.isOver("he comes " + ahead(fight) + " blocks far", ahead(fight) > 2.5 && fight.losses.stream().noneMatch(List::isEmpty) && !fight.fell.get(0)
            && paysForOneLeap(fight, 0), wrong);
        FormFight.done(helper, wrong);
    }

    /** What the last kick of the top comes to. */
    private enum LastKick { LANDS, MEETS_NOBODY, MEETS_A_GUARD, DOES_NOT_COME }

    /**
     * The author: "If I hit an enemy who would die now, he is marked, and the final blow finishes him, wherever he is by then", and: "they always die". The
     * first turn on the way leaves him half a heart, and he is ten blocks aside when the last kick comes. Only when he is broken off before it he lives.
     */
    @GameTest(template = "empty")
    public static void theLastKickOfTheTopTakesWhomItHasMarkedFromAnywhere(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (LastKick kick : LastKick.values()) {
            FormFight fight = fight(helper);
            Mob marked = fight.with(EntityType.HUSK, 1.2, 0.0);
            Mob other = fight.with(EntityType.HUSK, 2.4, 0.4);
            boolean[] isAway = {false};
            fight.goesAlong(SorcerySpecials.CHASE_TOP_TRAVELS, () -> fight.starts(SpecialMove.CHASE_TOP), tick -> {
                if (tick == 1) {
                    marked.setHealth(HALF_A_HEART + 0.01F);
                } else if (!isAway[0] && marked.getHealth() <= HALF_A_HEART && marked.isAlive()) {
                    isAway[0] = true;
                    marked.setNoGravity(true);
                    marked.setPos(RUNWAY.add(10.0, 0.0, 0.0));
                    marked.setDeltaMovement(Vec3.ZERO);
                    other.setNoGravity(true);
                    if (kick == LastKick.MEETS_A_GUARD) {
                        other.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
                        other.startUsingItem(InteractionHand.OFF_HAND);
                    } else if (kick == LastKick.DOES_NOT_COME) {
                        fight.patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
                    }
                }
                if (isAway[0]) {
                    other.setPos(kick == LastKick.MEETS_NOBODY ? RUNWAY.add(-10.0, 0.0, 0.0) : fight.player.position().add(0.0, 0.0, 0.9));
                    other.setDeltaMovement(Vec3.ZERO);
                }
            });
            fight.isOver("the last kick " + kick + ", he was spared " + isAway[0] + ", dead " + marked.isDeadOrDying(),
                isAway[0] && marked.isDeadOrDying() == (kick != LastKick.DOES_NOT_COME) && other.isAlive(), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** With nobody in front he has nowhere to go: the top stays where it is and sends its late impact. With somebody who is gone when he comes it ends as a miss. */
    @GameTest(template = "empty")
    public static void theTopTravelsOnlyToSomebody(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight behind = fight(helper);
        behind.with(EntityType.HUSK, -1.0, 0.0);
        boolean[] seen = {false, false, false};
        behind.starts(SpecialMove.CHASE_TOP).goesOn(TICKS, tick -> seen[0] |= plays(behind.patch, SorcerySpecials.CHASE_TOP_TRAVELS));
        behind.isOver("one behind him, travels " + seen[0], !seen[0] && !behind.losses.getFirst().isEmpty() && paysForOneLeap(behind, 1), wrong);

        FormFight gone = fight(helper);
        gone.with(EntityType.HUSK, 5.0, 0.0);
        gone.starts(SpecialMove.CHASE_TOP).goesOn(TICKS, tick -> {
            seen[1] |= plays(gone.patch, SorcerySpecials.CHASE_TOP_TRAVELS);
            seen[2] |= plays(gone.patch, SorcerySpecials.CHASE_TOP_MISS);
        });
        gone.isOver("nobody met, travels " + seen[1] + ", misses " + seen[2], seen[1] && seen[2] && gone.losses.getFirst().isEmpty() && paysForOneLeap(gone, 0), wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // The leap out of a run
    // =====================================================================

    private static void leapsOutOfARun(FormFight fight) {
        fight.player.setSprinting(true);
        for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
            fight.patch.preTick();
            fight.patch.preTickServer();
        }
        fight.starts(SpecialMove.CHASE_START);
    }

    /** Over the head of the one in front onto the one behind him, and nobody is met in between. With one alone it is the ordinary leap. */
    @GameTest(template = "empty")
    public static void theLongLeapGoesOverWhoeverStandsInFront(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, 4.0, 0.0);
        fight.with(EntityType.HUSK, 7.0, 0.0);
        boolean[] seen = {false, false};
        double[] highest = {0.0};
        fight.goesAlong(SorcerySpecials.CHASE_RUN_OVER, () -> leapsOutOfARun(fight), tick -> {
            seen[0] |= plays(fight.patch, SorcerySpecials.CHASE_RUN_OVER);
            highest[0] = Math.max(highest[0], fight.player.getY() - RUNWAY.y);
        });
        fight.player.setSprinting(false);
        fight.isOver("over them " + seen[0] + ", " + highest[0] + " high, he comes " + ahead(fight) + " blocks far", seen[0] && highest[0] > 1.9 && ahead(fight) > 5.0
            && fight.losses.get(0).isEmpty() && fight.losses.get(1).size() == 1 && paysForOneLeap(fight, 0), wrong);

        FormFight alone = fight(helper);
        alone.with(EntityType.HUSK, 4.0, 0.0);
        leapsOutOfARun(alone);
        seen[1] = plays(alone.patch, SorcerySpecials.CHASE_RUN_OVER);
        boolean ordinary = SpecialMoves.moveRunning(alone.player).equals(Optional.of(SpecialMove.CHASE_START));
        alone.player.setSprinting(false);
        alone.isOver("one alone, over him " + seen[1] + ", the ordinary leap " + ordinary, !seen[1] && ordinary, wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Ground Stomp
    // =====================================================================

    private static void looksOutOfAJump(FormFight fight, float down) {
        fight.player.setPos(RUNWAY.add(0.0, 1.2, 0.0));
        fight.player.setOnGround(false);
        fight.player.setXRot(down);
        fight.patch.preTick();
        fight.starts(SpecialMove.CHASE_STOMP);
        StompPath.beginsFar(fight.patch, SorcerySpecials.CHASE_STOMP_FAR);
    }

    /** Out of a jump he comes down in front of the one he looks at, over the head of the one before him. Looking at his own feet he does what he always does. */
    @GameTest(template = "empty")
    public static void theStompComesDownWhereHeLooks(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, 1.6, 0.0);
        fight.with(EntityType.HUSK, 5.2, 0.0);
        boolean[] seen = {false, false};
        fight.goesAlong(SorcerySpecials.CHASE_STOMP_FAR, () -> looksOutOfAJump(fight, 10.0F), tick -> seen[0] |= plays(fight.patch, SorcerySpecials.CHASE_STOMP_FAR));
        fight.isOver("where he looks " + seen[0] + ", he comes " + ahead(fight) + " blocks far", seen[0] && Math.abs(ahead(fight) - 3.96) < 0.4
            && fight.player.getY() - RUNWAY.y < 0.1 && fight.losses.get(1).size() == 1 && paysForOneLeap(fight, 0), wrong);

        FormFight near = fight(helper);
        near.with(EntityType.HUSK, 1.6, 0.0);
        looksOutOfAJump(near, 60.0F);
        seen[1] = plays(near.patch, SorcerySpecials.CHASE_STOMP_FAR);
        boolean ordinary = plays(near.patch, SorcerySpecials.CHASE_STOMP);
        near.player.setPos(RUNWAY);
        near.player.setOnGround(true);
        near.isOver("at his feet, far " + seen[1] + ", the ordinary stomp " + ordinary, !seen[1] && ordinary, wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Leap Forward, after a kill
    // =====================================================================

    /** The last hit of the series kills the first of them. It opens the headbutt, and with energy the leap to the next one instead. */
    private static AnimationAccessor<? extends AttackAnimation> killsTheFirst(FormFight fight) {
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().getLast();
        fight.mobs.getFirst().setHealth(0.5F);
        // Plain, so that the whole Focus is there for the leap.
        TestPlayers.letTheEnergyKeyGo(fight.player);
        ChaseGameTests.hitLands(fight.patch, hit, fight.mobs.getFirst());
        fight.patch.preTick();
        SpecialMoves.tick(fight.patch);
        TimedHit.letTheWindowPass(fight.player);
        FocusCharge.setKeyHeld(fight.player, true);
        return hit;
    }

    /** The leap goes to the next enemy, a little to the side, though the leap forward rests at the moment, and carries its late impact there. */
    @GameTest(template = "empty")
    public static void afterAKillTheLeapGoesOnToTheNextEnemy(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, NEAR, 0.0);
        fight.with(EntityType.HUSK, 3.2, 1.4);
        SpecialCooldowns.begins(fight.player, SpecialMove.CHASE_FORWARD);
        AnimationAccessor<? extends AttackAnimation> hit = killsTheFirst(fight);
        boolean dead = fight.mobs.getFirst().isDeadOrDying();
        boolean[] seen = {false, false};
        fight.goesAlong(SorcerySpecials.CHASE_NEXT, () -> seen[0] = ChaseGameTests.pressUntilItLeaps(fight.patch, hit),
            tick -> seen[1] |= plays(fight.patch, SorcerySpecials.CHASE_NEXT));
        fight.isOver("the first dead " + dead + ", leaps " + seen[0] + ", at the next " + seen[1], dead && seen[0] && seen[1] && fight.losses.get(1).size() == 1
            && paysForOneLeap(fight, 1), wrong);
        FormFight.done(helper, wrong);
    }

    /** Whoever does not leap keeps nothing of it: the cooldown is where it was. With nobody near the kill opens what the hit opens. */
    @GameTest(template = "empty")
    public static void theWayToTheNextEnemyClosesInTime(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, NEAR, 0.0);
        fight.with(EntityType.HUSK, 3.2, 1.4);
        SpecialCooldowns.begins(fight.player, SpecialMove.CHASE_FORWARD);
        killsTheFirst(fight);
        SpecialMove[] opened = {null, null};
        boolean[] ready = {false};
        fight.goesOn(TICKS, tick -> {
            if (tick == 1) {
                opened[0] = fight.player.getData(SorceryAttachments.CHASE).next();
                ready[0] = SpecialCooldowns.isReady(fight.player, SpecialMove.CHASE_FORWARD);
            }
        });
        boolean restsAgain = !SpecialCooldowns.isReady(fight.player, SpecialMove.CHASE_FORWARD);
        fight.isOver("opens " + opened[0] + ", ready " + ready[0] + ", rests again " + restsAgain, opened[0] == SpecialMove.CHASE_FORWARD && ready[0] && restsAgain
            && !Chasing.isOpen(fight.player) && fight.focus() > 1.0F - CLOSE, wrong);

        FormFight alone = fight(helper);
        alone.with(EntityType.HUSK, NEAR, 0.0);
        killsTheFirst(alone);
        alone.goesOn(1, tick -> opened[1] = alone.player.getData(SorceryAttachments.CHASE).next());
        alone.isOver("nobody else near, opens " + opened[1], opened[1] == SpecialMove.CHASE_HEADBUTT, wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Push Off
    // =====================================================================

    /** The leap before has pushed him, and a stand-in does not go after him. */
    private static void staysNear(FormFight fight) {
        fight.mobs.getFirst().setPos(RUNWAY.add(0.0, 0.0, NEAR));
        fight.mobs.getFirst().setDeltaMovement(Vec3.ZERO);
    }

    /** What became of one push off: did the farther flip and the rush play, and what was he told of the Focus. */
    private record PushedOff(boolean far, boolean rushed, float tooLittle) {
        private static PushedOff of(FormFight fight, IntConsumer eachTick) {
            boolean[] seen = {false, false};
            FocusSignals.forget(fight.player);
            fight.with(EntityType.HUSK, NEAR, 0.0);
            fight.starts(SpecialMove.CHASE_OFF).goesOn(TICKS, tick -> {
                seen[0] |= plays(fight.patch, SorcerySpecials.CHASE_OFF_FAR);
                seen[1] |= plays(fight.patch, SorcerySpecials.CHASE_RUSH);
                eachTick.accept(tick);
            });
            return new PushedOff(seen[0], seen[1], FocusSignals.lastTooLittle(fight.player));
        }
    }

    /** After two leaps and one more hit there was room for the flip alone, and nothing followed, however full the Focus was. That hit begins a new chase. */
    @GameTest(template = "empty")
    public static void thePushOffAfterTwoLeapsHasItsRushToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        Mob first = fight.with(EntityType.HUSK, NEAR, 0.0);
        for (SpecialMove leap : List.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP)) {
            fight.losses.getFirst().clear();
            staysNear(fight);
            fight.starts(leap).goesOn(TICKS, tick -> staysNear(fight), () -> !fight.losses.getFirst().isEmpty());
        }
        SorceryPlayers.get(fight.player).setFocus(1.0F);
        boolean hit = ChaseGameTests.hitLands(fight.patch, SorceryStyleHits.of(FightingStyle.FOLDING).combo().getFirst(), first);
        TimedHit.letTheWindowPass(fight.player);
        first.setPos(RUNWAY.add(0.0, 0.0, -4.0));
        SorceryPlayers.get(fight.player).setFocus(1.0F);
        int leaps = fight.player.getData(SorceryAttachments.CHASE).leaps();
        PushedOff seen = PushedOff.of(fight, tick -> { });
        fight.isOver("after " + leaps + " leaps, the hit landed " + hit + ", " + seen, leaps == 2 && hit && seen.far() && seen.rushed() && seen.tooLittle() == 0.0F, wrong);
        FormFight.done(helper, wrong);
    }

    /** Focus pressed as he jumps at him brings the farther flip. Pressed after the kick the flip stays as it is, and the rush comes out of it for the same price. */
    @GameTest(template = "empty")
    public static void focusCountsInTheWholeFlip(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int pressedAt : new int[] {3, 7, 10, 14}) {
            FormFight fight = fight(helper);
            TestPlayers.letTheEnergyKeyGo(fight.player);
            PushedOff seen = PushedOff.of(fight, tick -> {
                if (tick == pressedAt) {
                    FocusCharge.setKeyHeld(fight.player, true);
                }
                // A stand-in stays where he is, so the one he kicks has to stay too, or the rush would not reach him.
                staysNear(fight);
            });
            float left = 1.0F - SpecialCharge.priceOfALeap(true, false);
            fight.isOver("pressed in tick " + pressedAt + " " + seen, seen.far() == (pressedAt == 3) && seen.rushed() && fight.losses.getFirst().size() == 2
                && Math.abs(fight.focus() - left) < CLOSE, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** With the Focus of one leap he flips and nothing follows, and he is told how much it would have taken. Without the key there is nothing to tell. */
    @GameTest(template = "empty")
    public static void whoeverHasTooLittleFocusForTheRushIsTold(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean key : new boolean[] {true, false}) {
            FormFight fight = fight(helper);
            SorceryPlayers.get(fight.player).setFocus(0.4F);
            if (!key) {
                TestPlayers.letTheEnergyKeyGo(fight.player);
            }
            PushedOff seen = PushedOff.of(fight, tick -> { });
            fight.isOver("with the key " + key + " " + seen, !seen.far() && !seen.rushed()
                && Math.abs(seen.tooLittle() - (key ? SpecialCharge.priceOfALeap(true, false) : 0.0F)) < CLOSE, wrong);
        }
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // The leaps go on
    // =====================================================================

    /** What the energy key does while the first leap runs, and whether the rule is on. */
    private enum KeyInTheLeap { HELD, LET_GO, HELD_BUT_THE_RULE_IS_OFF, HELD_WITH_FOCUS_FOR_ONE }

    /** The key is on, and the leap up follows the leap forward without a press. Let go it holds that back, and so does the switch; with too little Focus he is told. */
    @GameTest(template = "empty")
    public static void withTheKeyOnTheNextLeapComesByItself(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (KeyInTheLeap key : KeyInTheLeap.values()) {
            FormFight fight = fight(helper);
            fight.with(EntityType.HUSK, NEAR, 0.0);
            FocusSignals.forget(fight.player);
            LeapsGoOn.switchForTest(fight.player, key != KeyInTheLeap.HELD_BUT_THE_RULE_IS_OFF);
            if (key == KeyInTheLeap.HELD_WITH_FOCUS_FOR_ONE) {
                SorceryPlayers.get(fight.player).setFocus(0.4F);
            }
            boolean[] goesOn = {false};
            fight.starts(SpecialMove.CHASE_FORWARD).goesOn(TICKS, tick -> {
                if (key == KeyInTheLeap.LET_GO && !fight.losses.getFirst().isEmpty()) {
                    TestPlayers.letTheEnergyKeyGo(fight.player);
                }
                staysNear(fight);
                goesOn[0] |= plays(fight.patch, SorcerySpecials.CHASE_UP);
            }, () -> goesOn[0]);
            LeapsGoOn.switchForTest(fight.player, false);
            boolean told = FocusSignals.lastTooLittle(fight.player) > 0.0F;
            fight.isOver(key + ", goes on " + goesOn[0] + ", told of too little " + told, !fight.losses.getFirst().isEmpty() && goesOn[0] == (key == KeyInTheLeap.HELD)
                && told == (key == KeyInTheLeap.HELD_WITH_FOCUS_FOR_ONE), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** How he plays: the energy key, and nothing else, in the middle of the flip. */
    private enum InTheFlip { HOLDS, TAPS, TAPS_WITH_THE_WIND_UP, TAPS_AND_THE_FOCUS_IS_ENDLESS, TAPS_AT_A_FULL_GAUGE, HAS_THE_FOCUS_OF_ONE_LEAP, HAS_KILLED_HIM, PRESSES_NOTHING }

    /**
     * The author: "I press only the key of the Focus, in the middle of the flip backwards. The follow-up should come, and it does not." The leap forward came
     * in its place, by itself. It is the long rush in every case, the ring takes the press at once, and no other leap ever follows. With nobody left to rush at, the ring stays closed.
     */
    @GameTest(template = "empty")
    public static void focusPressedInTheFlipBringsTheLongRush(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (InTheFlip he : InTheFlip.values()) {
            FormFight fight = fight(helper);
            if (he == InTheFlip.TAPS_AT_A_FULL_GAUGE) {
                fight.withAFullGauge();
            }
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(he == InTheFlip.TAPS_WITH_THE_WIND_UP ? 0.25 : 0.0);
            TestPlayers.letTheEnergyKeyGo(fight.player);
            LeapsGoOn.switchForTest(fight.player, true);
            boolean presses = he != InTheFlip.PRESSES_NOTHING;
            boolean rushes = presses && he != InTheFlip.HAS_THE_FOCUS_OF_ONE_LEAP && he != InTheFlip.HAS_KILLED_HIM;
            int[] pressedAt = {0};
            boolean[] seen = {false, false, false};
            PushedOff flip = PushedOff.of(fight, tick -> {
                staysNear(fight);
                if (he == InTheFlip.HAS_KILLED_HIM && tick == 1) {
                    fight.mobs.getFirst().setHealth(0.5F);
                }
                seen[2] |= plays(fight.patch, SorcerySpecials.CHASE_FORWARD) || plays(fight.patch, SorcerySpecials.CHASE_UP);
                if (pressedAt[0] > 0 && plays(fight.patch, SorcerySpecials.CHASE_OFF)) {
                    seen[0] |= Chasing.keyCountsInTheSpecial(fight.player);
                    // Blue while the Focus is on its way, violet from then on.
                    seen[1] |= FocusSignals.shown(fight.player) != EnergyShown.NONE;
                }
                if (he == InTheFlip.TAPS_AND_THE_FOCUS_IS_ENDLESS) {
                    SorceryPlayers.get(fight.player).setFocus(1.0F);
                } else if (he == InTheFlip.HAS_THE_FOCUS_OF_ONE_LEAP && !seen[2]) {
                    SorceryPlayers.get(fight.player).setFocus(0.4F);
                }
                // After the kick, as he turns over.
                if (presses && pressedAt[0] == 0 && !fight.losses.getFirst().isEmpty() && tick >= 9) {
                    pressedAt[0] = tick;
                    FocusCharge.setKeyHeld(fight.player, true);
                } else if (pressedAt[0] > 0 && tick == pressedAt[0] + 2 && he != InTheFlip.HOLDS) {
                    FocusCharge.setKeyHeld(fight.player, false);
                }
            });
            LeapsGoOn.switchForTest(fight.player, false);
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
            fight.isOver(he + " in tick " + pressedAt[0] + ": " + flip + ", the ring takes it " + seen[0] + ", seen on him " + seen[1] + ", another leap " + seen[2],
                !flip.far() && flip.rushed() == rushes && !seen[2] && seen[0] == rushes && seen[1] == rushes && fight.losses.getFirst().size() >= 2 == rushes
                    && flip.tooLittle() > 0.0F == (he == InTheFlip.HAS_THE_FOCUS_OF_ONE_LEAP), wrong);
        }
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Kick from Behind
    // =====================================================================

    /** From behind he does not send him away: he stays near where he stood, held, with his back to the Trickster. A golem is not held, so he gets the late impact. */
    @GameTest(template = "empty")
    public static void theKickFromBehindLeavesHimWithHisBackTurned(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (EntityType<? extends Mob> type : List.of(EntityType.HUSK, EntityType.IRON_GOLEM)) {
            FormFight fight = fight(helper);
            Mob enemy = fight.with(type, -SpecialPaths.BEHIND_THE_ENEMY, 0.0);
            Vec3 stood = enemy.position();
            int[] ticks = {0, 0};
            fight.starts(SpecialMove.CHASE_ROUND).goesOn(TICKS, tick -> {
                if (!fight.losses.getFirst().isEmpty() && HoldStun.stunLeft(enemy) > 0 && SpecialMove.CHASE_ROUND == running(fight)) {
                    ticks[0]++;
                    Vec3 away = enemy.position().subtract(fight.player.position()).multiply(1.0, 0.0, 1.0).normalize();
                    ticks[1] += enemy.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().dot(away) > 0.9 ? 1 : 0;
                }
            });
            double went = enemy.position().subtract(stood).horizontalDistance();
            boolean held = type == EntityType.HUSK;
            // In the tick of the kick itself Epic Fight has turned him round.
            boolean turned = ticks[0] >= 5 && ticks[1] >= ticks[0] - 1;
            fight.isOver("held for " + ticks[0] + " ticks, his back turned in " + ticks[1] + ", went " + went, fight.losses.getFirst().size() == 1
                && (!held || turned && went < 0.6) && paysForOneLeap(fight, held ? 0 : 1), wrong);
        }
        FormFight.done(helper, wrong);
    }

    private static SpecialMove running(FormFight fight) {
        return SpecialMoves.moveRunning(fight.player).orElse(null);
    }

    /** Out of the middle of a series he goes on behind his back, and the series begins again with its first hit; with the switch off with the one that is next. */
    @GameTest(template = "empty")
    public static void behindHisBackTheSeriesGoesOn(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean anew : new boolean[] {true, false}) {
            behindHisBack(helper, anew, wrong);
        }
        FormFight.done(helper, wrong);
    }

    private static void behindHisBack(GameTestHelper helper, boolean anew, List<String> wrong) {
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().getFirst();
        FormFight fight = fight(helper);
        if (!anew) {
            TestSwitch.SERIES_ANEW.flip(fight.player);
        }
        Mob enemy = fight.with(EntityType.HUSK, NEAR, 0.0);
        TestPlayers.letTheEnergyKeyGo(fight.player);
        SkillContainer punches = fight.patch.getSkill(SkillSlots.COMBO_ATTACKS);
        if (punches.getSkill() == null) {
            punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
        }
        boolean landed = ChaseGameTests.hitLands(fight.patch, hit, enemy);
        punches.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, 1);
        TimedHit.letTheWindowPass(fight.player);
        FocusCharge.setKeyHeld(fight.player, true);
        boolean leaps = false;
        for (int tick = 0; tick < TICKS && !leaps && plays(fight.patch, hit); tick++) {
            leaps = ChaseGameTests.press(fight.patch, ChaseRules.Held.RIGHT);
            fight.ticks();
        }
        fight.losses.getFirst().clear();
        // There his way round would have left that one.
        enemy.setPos(RUNWAY.add(0.0, 0.0, -SpecialPaths.BEHIND_THE_ENEMY));
        boolean[] goesOn = {false};
        fight.goesOn(TICKS, tick -> goesOn[0] |= !fight.losses.getFirst().isEmpty() && Chasing.isInASpecialOfTheSeries(fight.patch));
        int next = punches.getDataManager().getDataValue(EpicFightSkillDataKeys.COMBO_COUNTER);
        fight.isOver("the hit landed " + landed + ", leaps " + leaps + ", the series goes on " + goesOn[0] + " with hit " + next, landed && leaps && goesOn[0] && next == (anew ? 0 : 1)
            && paysForOneLeap(fight, 0), wrong);
        if (!anew) {
            TestSwitch.SERIES_ANEW.flip(fight.player);
        }
    }

    // =====================================================================
    // Headbutt
    // =====================================================================

    /** He goes down with him: no flight, his back hits the floor where the energy hurts him once more, and a leap may follow. A golem gets the late impact. */
    @GameTest(template = "empty")
    public static void theHeadbuttDrivesHimIntoTheFloorAlive(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (EntityType<? extends Mob> type : List.of(EntityType.HUSK, EntityType.IRON_GOLEM)) {
            FormFight fight = fight(helper);
            boolean goesDown = type == EntityType.HUSK;
            Mob enemy = fight.with(type, goesDown ? NEAR : 1.3, 0.0);
            Vec3 stood = enemy.position();
            boolean[] seen = {false, false, false};
            double[] went = {0.0};
            fight.starts(SpecialMove.CHASE_HEADBUTT).goesOn(TICKS, tick -> {
                seen[0] |= plays(fight.patch, SorcerySpecials.CHASE_HEADBUTT_KILL);
                seen[1] |= shows(enemy, SorcerySpecials.DRIVEN_DOWN_ALIVE);
                seen[2] |= fight.player.getData(SorceryAttachments.CHASE).next() != null;
                went[0] = Math.max(went[0], enemy.position().subtract(stood).horizontalDistance());
            });
            boolean right = goesDown ? seen[0] && seen[1] && seen[2] && went[0] < 1.0 && fight.losses.getFirst().size() == 2 : !seen[0] && !seen[1] && fight.losses.getFirst().size() == 1;
            fight.isOver("goes down with him " + seen[0] + ", he is driven down " + seen[1] + ", a leap may follow " + seen[2] + ", he went " + went[0],
                right && paysForOneLeap(fight, goesDown ? 0 : 1), wrong);
        }
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Kick Storm
    // =====================================================================

    /** Every kick and the heel reach those beside him, for their share, and the energy goes off in all of them. Whoever stands behind the Trickster feels nothing. */
    @GameTest(template = "empty")
    public static void theStormMeetsEverybodyInFront(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, NEAR, 0.0);
        fight.with(EntityType.HUSK, 1.0, 0.8);
        fight.with(EntityType.HUSK, 1.0, -0.8);
        fight.with(EntityType.HUSK, -1.2, 0.0);
        boolean[] falls = {false, false, false};
        fight.starts(SpecialMove.CHASE_STORM).goesOn(TICKS, tick -> {
            for (int one = 0; one < falls.length; one++) {
                falls[one] |= shows(fight.mobs.get(one), SorcerySpecials.BOUNCED);
            }
        });
        float share = (float) SorceryConfig.BALANCE.damage(DamageKey.STORM_OTHERS_SHARE);
        // Seven kicks, and the heel with the energy in the same tick.
        boolean all = Stream.of(0, 1, 2).allMatch(one -> fight.losses.get(one).size() == 8 && falls[one]);
        boolean part = all && Stream.of(1, 2).allMatch(one -> Math.abs(fight.losses.get(one).getFirst() - share * fight.losses.get(0).getFirst()) < 0.05F
            && Math.abs(fight.losses.get(one).getLast() - share * fight.losses.get(0).getLast()) < 0.1F);
        fight.isOver("they fall " + List.of(falls[0], falls[1], falls[2]) + ", their share " + part, part && fight.losses.get(3).isEmpty() && paysForOneLeap(fight, 0), wrong);

        FormFight alone = fight(helper);
        alone.with(EntityType.HUSK, NEAR, 0.0);
        alone.starts(SpecialMove.CHASE_STORM).goesOn(TICKS, tick -> { });
        alone.isOver("one alone", alone.losses.getFirst().size() == 8 && paysForOneLeap(alone, 1), wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // For all of them
    // =====================================================================

    /** With a full gauge the headbutt and the kick from behind are the Black Flash: once, on the blow itself, with no new part, and the Focus stays. */
    @GameTest(template = "empty")
    public static void withAFullGaugeTheBlackFlashComesAndTheFocusStays(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.CHASE_HEADBUTT, SpecialMove.CHASE_ROUND)) {
            FormFight fight = fight(helper).withAFullGauge();
            Mob enemy = fight.with(EntityType.HUSK, move == SpecialMove.CHASE_ROUND ? -SpecialPaths.BEHIND_THE_ENEMY : NEAR, 0.0);
            boolean[] seen = {false, false};
            // After a Black Flash the series may begin by itself: that is another blow.
            fight.starts(move).goesOn(TICKS, tick -> {
                seen[0] |= enemy.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
                seen[1] |= plays(fight.patch, SorcerySpecials.CHASE_HEADBUTT_KILL) || shows(enemy, SorcerySpecials.DRIVEN_DOWN_ALIVE);
            }, () -> plays(fight.patch, SorceryStyleHits.of(FightingStyle.FOLDING).combo().getFirst()));
            fight.isOver(move.id() + ", a Black Flash " + seen[0] + ", a new part " + seen[1], seen[0] && !seen[1] && fight.losses.getFirst().size() == 1
                && fight.focus() > 1.0F - CLOSE && fight.impacts() == 0, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** With nobody there nothing is taken. */
    @GameTest(template = "empty")
    public static void withNobodyThereNothingIsTaken(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.CHASE_TOP, SpecialMove.CHASE_START, SpecialMove.CHASE_ROUND, SpecialMove.CHASE_HEADBUTT, SpecialMove.CHASE_STORM)) {
            FormFight fight = fight(helper);
            fight.starts(move).goesOn(TICKS, tick -> { });
            fight.isOver(move.id(), fight.focus() > 1.0F - CLOSE && fight.impacts() == 0, wrong);
        }
        FormFight.done(helper, wrong);
    }
}
