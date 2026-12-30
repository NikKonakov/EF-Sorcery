package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.Chasing;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignals;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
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
import yesman.epicfight.gameasset.Animations;

/**
 * GameTests of the moment between the press of the energy key and the Focus being there for a special ({@code strengthened.focusWindUpSeconds}). The other
 * tests do without it ({@link TestPlayers#ordinaryPlay}).
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FocusComesGameTests {
    private FocusComesGameTests() {}

    private static final double SECONDS = 0.25;
    private static final int TICKS = 5;
    private static final int NEVER = -1;

    /** Ready to pay, with the key up, and the wind-up as in ordinary play. */
    private static FormFight fight(GameTestHelper helper, FightingStyle style) {
        FormFight fight = new FormFight(helper, "sorcery_test_focus_comes", style);
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(SECONDS);
        TestPlayers.letTheEnergyKeyGo(fight.player);
        // The stand-in is the same in every round, and the end of the one before has left him in its clip and out of battle mode: there nothing waits.
        fight.patch.toEpicFightMode(false);
        fight.patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        fight.patch.preTick();
        return fight;
    }

    private static void done(GameTestHelper helper, List<String> wrong) {
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        FormFight.done(helper, wrong);
    }

    private static boolean isAbout(int tick, int meant) {
        return Math.abs(tick - meant) <= 1;
    }

    /** Pressed with the special it has energy a moment later, also one without a new part; pressed long before, from the start. Until then the blue of the Focus is seen. */
    @GameTest(template = "empty")
    public static void theFocusIsThereAMomentAfterThePress(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : new SpecialMove[] {SpecialMove.TWO_HAND_PUSH, SpecialMove.FLYING_KICK}) {
            for (boolean longBefore : new boolean[] {false, true}) {
                FormFight fight = fight(helper, FightingStyle.DIVERGENT);
                fight.with(EntityType.HUSK, 1.2, 0.0);
                FocusCharge.setKeyHeld(fight.player, true);
                if (longBefore) {
                    // The clock goes back after each part of a fight, so the key says it itself.
                    fight.goesOn(TICKS, tick -> { });
                    FocusCharge.theFocusHasCome(fight.player);
                }
                int[] since = {NEVER};
                boolean[] blue = {true};
                fight.starts(move);
                boolean atOnce = SpecialBlows.beganWithEnergy(fight.player);
                fight.goesOn(FormFight.TICKS, tick -> {
                    if (since[0] == NEVER && SpecialBlows.beganWithEnergy(fight.player)) {
                        since[0] = tick;
                    } else if (since[0] == NEVER) {
                        blue[0] &= FocusSignals.shown(fight.player) == EnergyShown.NEXT_BLOW;
                    }
                });
                fight.isOver(move + ", pressed long before " + longBefore + ": energy at once " + atOnce + ", else at tick " + since[0] + ", blue until then " + blue[0],
                    atOnce == longBefore && (longBefore || isAbout(since[0], TICKS)) && blue[0] && fight.focus() < 1.0F, wrong);
            }
        }
        done(helper, wrong);
    }

    /** In the stance of Counter Barrage a press is no answer in the same moment any more. */
    @GameTest(template = "empty")
    public static void aPressInTheStanceTakesItsMoment(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper, FightingStyle.STEP_IN);
        int pressedAt = 6;
        int[] since = {NEVER};
        fight.starts(SpecialMove.COUNTER_BARRAGE).goesOn(pressedAt + 2 * TICKS, tick -> {
            if (since[0] == NEVER && SpecialBlows.beganWithEnergy(fight.player)) {
                since[0] = tick;
            }
            if (tick == pressedAt) {
                FocusCharge.setKeyHeld(fight.player, true);
            }
        });
        fight.isOver("pressed at tick " + pressedAt + ", the Focus came at " + since[0], since[0] != NEVER && isAbout(since[0], pressedAt + TICKS + 1), wrong);
        done(helper, wrong);
    }

    private static void runs(FormFight fight) {
        fight.player.setSprinting(true);
        for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
            fight.patch.preTick();
            fight.patch.preTickServer();
        }
    }

    /** The slide is another move from its first picture on: with somebody to vanish to it waits for the Focus, with nobody there it begins at once and the energy joins it. A blow of his own ends the wait. */
    @GameTest(template = "empty")
    public static void theVanishingSprintWaitsForTheFocus(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : new String[] {"somebody", "nobody", "he strikes", "a torch in his hand"}) {
            FormFight fight = fight(helper, FightingStyle.STEP_IN);
            if (!what.equals("nobody")) {
                fight.with(EntityType.HUSK, 7.0, 0.0);
            }
            fight.player.setItemInHand(InteractionHand.MAIN_HAND, what.equals("a torch in his hand") ? new ItemStack(Items.TORCH) : ItemStack.EMPTY);
            SpecialSlot.settle(fight.player);
            runs(fight);
            FocusCharge.setKeyHeld(fight.player, true);
            boolean taken = ChaseGameTests.press(fight.patch);
            int[] vanishes = {NEVER};
            int[] slides = {NEVER};
            boolean[] energy = {false};
            fight.goesOn(3 * TICKS, tick -> {
                if (tick == 2 && what.equals("he strikes")) {
                    fight.patch.playAnimationInstantly(Animations.FIST_AUTO1);
                }
                vanishes[0] = vanishes[0] == NEVER && plays(fight.patch, SorcerySpecials.SPRINT_START) ? tick : vanishes[0];
                energy[0] |= SpecialBlows.beganWithEnergy(fight.player);
                slides[0] = slides[0] == NEVER && plays(fight.patch, SorcerySpecials.SLIDE) ? tick : slides[0];
            });
            boolean right = switch (what) {
                case "nobody" -> vanishes[0] == NEVER && slides[0] == 1 && energy[0];
                case "he strikes" -> vanishes[0] == NEVER && slides[0] == NEVER;
                default -> isAbout(vanishes[0], TICKS) && slides[0] == NEVER;
            };
            fight.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            fight.isOver(what + ": the press was taken " + taken + ", he vanishes at tick " + vanishes[0] + ", slides at " + slides[0] + ", with energy " + energy[0], taken && right, wrong);
        }
        done(helper, wrong);
    }

    /** Push Off with the Focus of one leap, pressed before it or in it: the late impact goes with the kick, no rush follows, and he is told why. */
    @GameTest(template = "empty")
    public static void aPushOffWithTooLittleForTheRushKeepsItsImpact(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int pressedAt : new int[] {NEVER, 1}) {
            FormFight fight = fight(helper, FightingStyle.FOLDING);
            fight.player.setData(SorceryAttachments.CHASE, new ChaseState());
            SpecialCooldowns.clear(fight.player);
            fight.with(EntityType.HUSK, 0.8, 0.0);
            SorceryPlayers.get(fight.player).setFocus(TestPlayers.cells(fight.player, 1.5F));
            FocusSignals.forget(fight.player);
            FocusCharge.setKeyHeld(fight.player, pressedAt == NEVER);
            boolean[] rushes = {false};
            fight.starts(SpecialMove.CHASE_OFF).goesOn(FormFight.TICKS, tick -> {
                if (tick == pressedAt) {
                    FocusCharge.setKeyHeld(fight.player, true);
                }
                rushes[0] |= plays(fight.patch, SorcerySpecials.CHASE_RUSH);
            });
            float told = FocusSignals.lastTooLittle(fight.player);
            fight.isOver((pressedAt == NEVER ? "pressed before it" : "pressed in it") + ", rushes " + rushes[0] + ", told of " + told, !rushes[0] && fight.impacts() == 1 && Math.abs(told - TestPlayers.cells(fight.player, 2.0F)) < 0.01F, wrong);
        }
        done(helper, wrong);
    }

    /** Too little for the rush, and enough for the kick alone: a press brings that its late impact, so the ring has to be open. */
    @GameTest(template = "empty")
    public static void theRingIsOpenForThePushOffThatGetsItsImpactAlone(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (float cells : new float[] {0.8F, 1.5F, 6.0F}) {
            FormFight fight = fight(helper, FightingStyle.FOLDING);
            fight.player.setData(SorceryAttachments.CHASE, new ChaseState());
            SpecialCooldowns.clear(fight.player);
            fight.with(EntityType.HUSK, 0.8, 0.0);
            SorceryPlayers.get(fight.player).setFocus(TestPlayers.cells(fight.player, cells));
            FocusCharge.setKeyHeld(fight.player, false);
            boolean[] open = {false};
            fight.starts(SpecialMove.CHASE_OFF).goesOn(FormFight.TICKS, tick -> open[0] |= tick == 1 && Chasing.isTheRingOpen(fight.player));
            fight.isOver(cells + " cells, the ring is open: " + open[0], open[0] == cells > 1.0F, wrong);
        }
        done(helper, wrong);
    }

    /** After the plain leap the next one is there only with Focus. Taken back while it waits it does not come at all, and is no leap for nothing. */
    @GameTest(template = "empty")
    public static void aPaidLeapWaitsAndIsNeverFree(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean takenBack : new boolean[] {false, true}) {
            FormFight fight = fight(helper, FightingStyle.FOLDING);
            fight.player.setData(SorceryAttachments.CHASE, new ChaseState());
            SpecialCooldowns.clear(fight.player);
            Mob husk = fight.with(EntityType.HUSK, 0.8, 0.0);
            int[] pressedAt = {NEVER};
            int[] leaps = {NEVER};
            int[] toldToWait = {NEVER};
            int[] number = {NEVER};
            fight.starts(SpecialMove.CHASE_FORWARD).goesOn(FormFight.TICKS, tick -> {
                husk.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, 0.8));
                husk.setDeltaMovement(Vec3.ZERO);
                leaps[0] = leaps[0] == NEVER && plays(fight.patch, SorcerySpecials.CHASE_UP) ? tick : leaps[0];
                if (fight.losses.getFirst().isEmpty() || leaps[0] != NEVER) {
                    return;
                }
                if (pressedAt[0] == NEVER) {
                    FocusCharge.setKeyHeld(fight.player, true);
                    toldToWait[0] = FocusCharge.ticksUntilTheFocusComes(fight.player);
                    pressedAt[0] = ChaseGameTests.press(fight.patch) ? tick : NEVER;
                    number[0] = fight.player.getData(SorceryAttachments.CHASE).leaps();
                    if (pressedAt[0] == NEVER) {
                        // The special key came too early in the leap. A Focus called now would be there long before the press that is taken.
                        TestPlayers.letTheEnergyKeyGo(fight.player);
                    }
                } else if (takenBack && tick == pressedAt[0] + 2) {
                    TestPlayers.letTheEnergyKeyGo(fight.player);
                }
            }, () -> leaps[0] != NEVER);
            fight.isOver("taken back " + takenBack + ": pressed at tick " + pressedAt[0] + " after " + number[0] + " leaps, told to wait " + toldToWait[0] + " ticks, leaps at " + leaps[0],
                pressedAt[0] != NEVER && toldToWait[0] == TICKS && (takenBack ? leaps[0] == NEVER : leaps[0] > pressedAt[0] && leaps[0] <= pressedAt[0] + TICKS + 1), wrong);
        }
        done(helper, wrong);
    }
}
