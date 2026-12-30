package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.FormFight.TICKS;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.FlashTuning;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;

/**
 * What the Powerhouse's specials become with Focus at Mastery: the new part comes, the Focus goes into it, and where it cannot come nothing is taken. His
 * jump onto a head is in {@link AirDropGameTests}, the wave alone in {@link SpecialMoveGameTests}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PowerhouseFormGameTests {
    private PowerhouseFormGameTests() {}

    private static final float CLOSE = 0.002F;
    /** So far ahead the dropkick meets a husk: no clip moves the stand-in, so his soles come no further than his legs are long. */
    private static final double KICKED = 1.0;

    private static FormFight fight(GameTestHelper helper) {
        return new FormFight(helper, "sorcery_test_powerhouse_form", FightingStyle.BRACED);
    }

    // =====================================================================
    // Dropkick
    // =====================================================================

    /** The one he kicks off flies into the one behind him: there the energy goes off, and both lie. Whoever stands beside that way feels nothing. */
    @GameTest(template = "empty")
    public static void whomHeKicksOffKnocksOverTheOneBehindHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, KICKED, 0.0);
        fight.with(EntityType.HUSK, 4.0, 0.2);
        fight.with(EntityType.HUSK, 3.0, 3.5);
        fight.starts(SpecialMove.DROPKICK).goesOn(TICKS, tick -> { });
        fight.isOver("one behind him", fight.losses.get(0).size() == 2 && fight.fell.get(0) && fight.losses.get(1).size() == 1 && fight.fell.get(1)
            && fight.losses.get(2).isEmpty() && !fight.fell.get(2) && TestPlayers.paid(fight.focus(), 2) && fight.impacts() == 0, wrong);

        // He stands a little aside, so he flies off slantwise and past the one straight ahead: the energy goes off where he stops.
        FormFight slant = fight(helper);
        slant.with(EntityType.HUSK, KICKED, 0.4);
        slant.with(EntityType.HUSK, 5.5, -0.6);
        slant.starts(SpecialMove.DROPKICK).goesOn(TICKS, tick -> { });
        slant.isOver("one straight ahead, and he flies off slantwise", slant.losses.get(0).size() == 2 && slant.losses.get(1).isEmpty() && TestPlayers.paid(slant.focus(), 2)
            && slant.impacts() == 0, wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Ground Blow
    // =====================================================================

    /** Nobody is near enough for the fists, and the wave gets to him all the same: no ending of a miss. */
    @GameTest(template = "empty")
    public static void theWaveReachesWhomTheBlowCannot(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, 6.9, 0.0);
        boolean[] seen = {false, false};
        fight.starts(SpecialMove.GROUND_BLOW).goesOn(TICKS, tick -> {
            seen[0] |= plays(fight.patch, SorcerySpecials.GROUND_WAVE);
            seen[1] |= plays(fight.patch, SorcerySpecials.GROUND_BLOW_MISS);
        });
        fight.isOver("tears out a wave " + seen[0] + ", misses " + seen[1], seen[0] && !seen[1] && fight.losses.getFirst().size() == 1 && TestPlayers.paid(fight.focus(), 3)
            && fight.impacts() == 0, wrong);
        FormFight.done(helper, wrong);
    }

    /** One enemy, and nobody whom he could fly into: the energy goes off in him where he stops. A golem does not fly, and gets the late impact. */
    @GameTest(template = "empty")
    public static void aloneTheEnergyGoesOffWhereHeStops(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.DROPKICK, SpecialMove.SHOULDER_SHOVE)) {
            FormFight fight = fight(helper);
            Mob alone = fight.with(EntityType.HUSK, KICKED, 0.0);
            double[] at = {0.0};
            fight.starts(move).goesOn(TICKS, tick -> {
                if (fight.losses.getFirst().size() < 2) {
                    at[0] = alone.getZ() - RUNWAY.z;
                }
            });
            fight.isOver(move.id() + " alone, the energy goes off at " + at[0], fight.losses.getFirst().size() == 2 && at[0] > 3.0 && TestPlayers.paid(fight.focus(), 2)
                && fight.fell.getFirst() == (move == SpecialMove.DROPKICK) && fight.impacts() == 0, wrong);

            FormFight golem = fight(helper);
            golem.with(EntityType.IRON_GOLEM, 1.3, 0.0);
            golem.with(EntityType.HUSK, 4.0, 0.0);
            golem.starts(move).goesOn(TICKS, tick -> { });
            golem.isOver(move.id() + " at a golem", golem.losses.get(0).size() == 1 && golem.losses.get(1).isEmpty() && TestPlayers.paid(golem.focus(), 1)
                && golem.impacts() == 1, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The shoulder leaves him on his feet, and he is the ram: whoever he is driven into falls over, and both feel the energy. */
    @GameTest(template = "empty")
    public static void whomHeShovesIsTheRam(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, KICKED, 0.0);
        fight.with(EntityType.HUSK, 3.2, 0.2);
        fight.starts(SpecialMove.SHOULDER_SHOVE).goesOn(TICKS, tick -> { });
        fight.isOver("one behind him", fight.losses.get(0).size() == 2 && !fight.fell.get(0) && fight.losses.get(1).size() == 1 && fight.fell.get(1)
            && TestPlayers.paid(fight.focus(), 2) && fight.impacts() == 0, wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Elbow Drop
    // =====================================================================

    /** Out of eight blocks. The stand-in is put down when he has waited in the air. */
    private static void drops(FormFight fight) {
        fight.player.setOnGround(false);
        fight.player.setPos(RUNWAY.add(0.0, 8.0, 0.0));
        fight.patch.preTick();
        fight.starts(SpecialMove.ELBOW_DROP).goesOn(30, tick -> { });
        fight.player.setPos(RUNWAY);
        fight.player.setOnGround(true);
        fight.goesOn(60, tick -> { });
    }

    /** Whoever lies under the elbow stays down, whoever stands round him flies up about two blocks and falls on his back. */
    @GameTest(template = "empty")
    public static void theFloorThrowsThoseRoundHimUp(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, 0.7, 0.0);
        fight.with(EntityType.HUSK, 1.6, 1.8);
        fight.with(EntityType.HUSK, 1.6, -1.8);
        fight.with(EntityType.HUSK, 8.0, 0.0);
        drops(fight);
        double up = SorceryConfig.STRENGTHENED.throwUpBlocks.get();
        boolean flew = true;
        for (int one = 1; one <= 2; one++) {
            flew &= fight.fell.get(one) && Math.abs(fight.rose.get(one) - up) < 0.5 && !fight.losses.get(one).isEmpty();
        }
        fight.isOver("two round him", flew && fight.fell.get(0) && fight.rose.get(0) < 0.6 && fight.losses.get(3).isEmpty() && fight.rose.get(3) < 0.1
            && TestPlayers.paid(fight.focus(), 3) && fight.impacts() == 0, wrong);

        // The splash kills the only one who could fly: the one under the elbow gets what it was for, as late as always.
        // The floor did break, so the price stays that of the form.
        FormFight weak = fight(helper);
        weak.with(EntityType.HUSK, 0.7, 0.0);
        weak.with(EntityType.HUSK, 1.6, 1.8).setHealth(0.1F);
        drops(weak);
        weak.isOver("a weak one beside him", weak.losses.get(0).size() == 1 && TestPlayers.paid(weak.focus(), 3) && weak.impacts() == 1, wrong);

        FormFight alone = fight(helper);
        alone.with(EntityType.HUSK, 0.7, 0.0);
        drops(alone);
        alone.isOver("nobody round him", alone.losses.getFirst().size() == 1 && TestPlayers.paid(alone.focus(), 1) && alone.impacts() == 1, wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Side Sweep
    // =====================================================================

    /** Nobody flies off: all three end in a heap in front of him, on their feet, the energy goes off there, and the next hit of the series finds the first one, with a cell of its own. */
    @GameTest(template = "empty")
    public static void heRakesThemIntoAHeapAndTheSeriesGoesOn(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean left : new boolean[] {false, true}) {
            FormFight fight = fight(helper);
            SorceryPlayers.get(fight.player).setStyleStep(StyleStep.RHYTHM);
            SorceryPlayers.get(fight.player).setFocus(0.0F);
            SpecialMoveGameTests.beginsHisSeries(fight.patch, left);
            double side = left ? 1.0 : -1.0;
            Vec3 way = SpecialPaths.ahead(fight.player.getYRot());
            Mob near = fight.with(EntityType.HUSK, way.z * 1.2, way.x * 1.2);
            List<AnimationAccessor<? extends AttackAnimation>> hits = List.copyOf(SorceryStyleHits.of(FightingStyle.BRACED).combo());
            String first = SpecialMoveGameTests.missOfTheNextHit(fight.patch, hits.get(0), near, fight::ticks);
            fight.with(EntityType.HUSK, 0.6, 1.9 * side);
            fight.with(EntityType.HUSK, 1.7, 1.2 * side);
            SorceryPlayers.get(fight.player).setStyleStep(StyleStep.MASTERY);
            SorceryPlayers.get(fight.player).setFocus(1.0F);
            SpecialMoves.start(fight.patch, SpecialMove.SIDE_SWEEP, left);
            // The stand-in is moved by no clip: he goes the big step of the drawing here. After it he looks along +z.
            fight.player.setPos(RUNWAY.add(1.2 * side, 0.0, -0.25));
            boolean[] raked = {false};
            float[] focus = {1.0F};
            Vec3[] ends = {null, null, null};
            String second = SpecialMoveGameTests.missOfTheNextHit(fight.patch, hits.get(SeriesSpecialGameTests.HALF_A_SERIES), near, () -> {
                fight.ticks();
                if (plays(fight.patch, SpecialClips.rakeAfterTheSweep(left))) {
                    raked[0] = true;
                    focus[0] = fight.focus();
                    for (int one = 0; one < 3; one++) {
                        ends[one] = fight.mobs.get(one).position().subtract(fight.player.position());
                    }
                }
            });
            boolean together = raked[0];
            for (int one = 0; one < 3 && raked[0]; one++) {
                together &= !fight.fell.get(one) && ends[one].horizontalDistance() < 2.4 && ends[one].z > 0.8 && Math.abs(ends[one].x) < 1.0;
            }
            fight.isOver((left ? "left" : "right") + ": first [" + first + "], raked " + raked[0] + ", they stood at " + List.of(String.valueOf(ends[0]),
                String.valueOf(ends[1]), String.valueOf(ends[2])) + ", Focus then " + focus[0] + ", next hit [" + second + "]", first.isEmpty() && together
                && second.isEmpty() && TestPlayers.paid(focus[0], 2) && TestPlayers.paid(fight.focus(), 3) && fight.impacts() == 1, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** Out of a dodge there is no series: the heap staggers, and nothing more. With nobody there nothing is taken, and nothing holds a golem. */
    @GameTest(template = "empty")
    public static void theRakeWithoutASeriesAndWithNobody(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight two = fight(helper);
        two.with(EntityType.HUSK, 0.3, -1.5);
        two.with(EntityType.HUSK, 1.4, -0.6);
        SpecialMoveGameTests.facesForTheSweep(two.patch, false);
        two.starts(SpecialMove.SIDE_SWEEP).goesOn(TICKS, tick -> { });
        boolean together = !two.fell.get(0) && !two.fell.get(1);
        for (Mob mob : two.mobs) {
            // He looks along +z by then, and the heap lies there.
            Vec3 stands = mob.position().subtract(two.player.position());
            together &= stands.z > 0.8 && stands.horizontalDistance() < 2.2 && Math.abs(stands.x) < 1.2;
        }
        two.isOver("two of them", together && two.losses.get(0).size() == 2 && two.losses.get(1).size() == 2 && TestPlayers.paid(two.focus(), 2) && two.impacts() == 0, wrong);

        FormFight nobody = fight(helper);
        nobody.starts(SpecialMove.SIDE_SWEEP).goesOn(TICKS, tick -> { });
        nobody.isOver("nobody", nobody.focus() > 1.0F - CLOSE && nobody.impacts() == 0, wrong);

        FormFight golem = fight(helper);
        golem.with(EntityType.IRON_GOLEM, 1.2, -0.8);
        SpecialMoveGameTests.facesForTheSweep(golem.patch, false);
        golem.starts(SpecialMove.SIDE_SWEEP).goesOn(TICKS, tick -> { });
        golem.isOver("a golem", golem.losses.getFirst().size() == 1 && TestPlayers.paid(golem.focus(), 1) && golem.impacts() == 1, wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Brace and Answer
    // =====================================================================

    /**
     * Braced, and a shot from somebody this far ahead.
     *
     * @param comesAt    the tick in which it comes
     * @param thenLeaves is whoever shot gone in the tick after it?
     * @return the tick in which he was free again
     */
    private static int isShotAt(FormFight fight, @Nullable Mob shooter, int comesAt, boolean thenLeaves, boolean[] answered) {
        fight.player.getAbilities().invulnerable = false;
        int[] free = {0};
        fight.starts(SpecialMove.BRACE_ANSWER).goesOn(TICKS, tick -> {
            if (shooter != null && tick == comesAt) {
                Arrow arrow = EntityType.ARROW.create(fight.helper.getLevel());
                fight.helper.assertTrue(arrow != null, "no arrow could be made");
                arrow.setOwner(shooter);
                arrow.setPos(RUNWAY.add(0.0, 1.2, 0.5));
                fight.patch.tryHurt(fight.player.damageSources().arrow(arrow, shooter), 3.0F);
            } else if (shooter != null && thenLeaves && tick == comesAt + 1) {
                shooter.discard();
            }
            answered[0] |= plays(fight.patch, SorcerySpecials.BRACE_ANSWER_STRIKE);
            // Not in the first moments, before the clip has blended in.
            free[0] = free[0] == 0 && tick > 10 && fight.patch.getEntityState().canUseSkill() ? tick : free[0];
        });
        return free[0];
    }

    /** The crack gets to him, and he falls. Too far away or gone, and nothing is taken. */
    @GameTest(template = "empty")
    public static void bracedHeAnswersAShot(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double away : new double[] {5.0, 11.0, SorceryConfig.STRENGTHENED.shotCrackBlocks.get() + 1.5}) {
            boolean reaches = away <= SorceryConfig.STRENGTHENED.shotCrackBlocks.get();
            FormFight fight = fight(helper);
            Mob shooter = fight.with(EntityType.HUSK, away, 0.3);
            Mob beside = fight.with(EntityType.HUSK, 3.0, 2.0);
            boolean[] answered = {false};
            isShotAt(fight, shooter, 12, false, answered);
            fight.isOver("from " + away + ", answered " + answered[0], answered[0] == reaches && fight.losses.getFirst().size() == (reaches ? 1 : 0)
                && fight.fell.getFirst() == reaches && beside.getHealth() == FormFight.HEALTH && TestPlayers.paid(fight.focus(), reaches ? 2 : 0) && fight.impacts() == 0, wrong);
        }
        FormFight gone = fight(helper);
        boolean[] answered = {false};
        isShotAt(gone, gone.with(EntityType.HUSK, 6.0, 0.0), 12, true, answered);
        gone.isOver("whoever shot is gone, answered " + answered[0], answered[0] && gone.focus() > 1.0F - CLOSE, wrong);
        FormFight.done(helper, wrong);
    }

    /** Whoever has an answer for an archer fills the gauge of Black Flash with it as with nothing else. A crack that finds nobody gives nothing. */
    @GameTest(template = "empty")
    public static void theAnswerToAShotFillsTheGauge(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        for (boolean leaves : new boolean[] {false, true}) {
            FormFight fight = fight(helper).withAnEmptyGauge();
            isShotAt(fight, fight.with(EntityType.HUSK, 6.0, 0.0), 12, leaves, new boolean[1]);
            float expected = leaves ? 0.0F : tuning.pieceShotAnswer() / tuning.piecesToFull();
            fight.isOver("whoever shot is gone " + leaves + ", the gauge " + fight.gauge(), Math.abs(fight.gauge() - expected) < CLOSE, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** When the energy key goes down for the stance: long before it, with it, while he waits, when he has caught the blow already. */
    private enum Pressed { BEFORE, WITH_IT, WAITING, AFTER_THE_CATCH }

    /** Tick of the blow or the shot: he has set himself, and the Focus of a press in the stance has had its quarter of a second. */
    private static final int STRUCK = 14;

    /**
     * With his own keys, with the time the Focus needs, and with a blow that Epic Fight works out. A blow from close by is answered by the blow he always
     * has, and its energy follows as the second impact; a shot is answered by the crack. So it is whenever he has pressed, only a shot leaves no time
     * after it. Without the key both are ordinary, and the Focus stays.
     */
    @GameTest(template = "empty")
    public static void hisOwnKeysStrengthenTheAnswerOutOfTheStance(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean shot : new boolean[] {false, true}) {
            for (Pressed when : Pressed.values()) {
                if (!shot || when != Pressed.AFTER_THE_CATCH) {
                    answersOutOfTheStance(helper, shot, when, wrong);
                }
            }
            answersOutOfTheStance(helper, shot, null, wrong);
        }
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        FormFight.done(helper, wrong);
    }

    /** @param when null: the energy key stays up */
    private static void answersOutOfTheStance(GameTestHelper helper, boolean shot, @Nullable Pressed when, List<String> wrong) {
        FormFight fight = fight(helper);
        TestPlayers.asShipped(fight.player);
        fight.player.getAbilities().invulnerable = false;
        fight.player.setData(SorceryAttachments.CHASE, new ChaseState());
        TestPlayers.weighsLikeAPlayer(fight.player);
        SpecialCooldowns.clear(fight.player);
        fight.patch.setStamina(fight.patch.getMaxStamina());
        TestPlayers.letTheEnergyKeyGo(fight.player);
        Mob enemy = fight.with(EntityType.HUSK, shot ? 6.0 : 1.2, 0.0);
        if (when == Pressed.BEFORE) {
            FocusCharge.setKeyHeld(fight.player, true);
            FocusCharge.theFocusHasCome(fight.player);
        } else if (when == Pressed.WITH_IT) {
            FocusCharge.setKeyHeld(fight.player, true);
        }
        boolean began = ChaseGameTests.press(fight.patch, ChaseRules.Held.SNEAK);
        boolean[] answered = {false};
        fight.goesOn(TICKS, tick -> {
            if (when == Pressed.WAITING && tick == 6 || when == Pressed.AFTER_THE_CATCH && tick == STRUCK + 3) {
                FocusCharge.setKeyHeld(fight.player, true);
            }
            if (tick == STRUCK && shot) {
                Arrow arrow = EntityType.ARROW.create(helper.getLevel());
                arrow.setOwner(enemy);
                arrow.setPos(RUNWAY.add(0.0, 1.2, 0.5));
                CounterGameTests.hits(fight.patch, fight.player.damageSources().arrow(arrow, enemy));
            } else if (tick == STRUCK) {
                CounterGameTests.hits(fight.patch, enemy);
            }
            answered[0] |= plays(fight.patch, SorcerySpecials.BRACE_ANSWER_STRIKE);
        });
        boolean withFocus = when != null;
        // The crack hurts once and is the energy itself; the fist hurts once, and its energy is still on its way.
        boolean right = began && answered[0] == (withFocus || !shot) && fight.losses.getFirst().size() == (answered[0] ? 1 : 0)
            && fight.impacts() == (withFocus && !shot ? 1 : 0) && (withFocus ? TestPlayers.paid(fight.focus(), shot ? 2 : 1) : fight.focus() > 1.0F - CLOSE);
        fight.isOver((shot ? "a shot" : "a blow") + ", the key " + (withFocus ? when : "up") + ", began " + began + ", answered " + answered[0], right, wrong);
        TestPlayers.letTheEnergyKeyGo(fight.player);
    }

    /** With Focus he waits longer, and at the end of that time he still answers; without a shot he keeps all of it. */
    @GameTest(template = "empty")
    public static void withFocusHeStaysBracedLonger(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        boolean[] answered = {false};
        FormFight plain = fight(helper);
        SorceryPlayers.get(plain.player).setStyleStep(StyleStep.RHYTHM);
        int usually = isShotAt(plain, null, 0, false, answered);
        plain.isOver("without Focus", true, wrong);
        FormFight waits = fight(helper);
        int longer = isShotAt(waits, null, 0, false, answered);
        double more = SorceryConfig.STRENGTHENED.stanceWaitsSeconds.get() * 20.0;
        waits.isOver("free after " + longer + " ticks, usually after " + usually, Math.abs(longer - usually - more) <= 4.0 && !answered[0] && waits.focus() > 1.0F - CLOSE, wrong);
        // Focus pressed only when he is getting up again: it is too late, and he does not go back into the stand.
        FormFight tooLate = fight(helper);
        TestPlayers.letTheEnergyKeyGo(tooLate.player);
        int[] free = {0};
        tooLate.starts(SpecialMove.BRACE_ANSWER).goesOn(TICKS, tick -> {
            if (tick == usually - 5) {
                FocusCharge.setKeyHeld(tooLate.player, true);
            }
            free[0] = free[0] == 0 && tick > 10 && tooLate.patch.getEntityState().canUseSkill() ? tick : free[0];
        });
        tooLate.isOver("a late press, free after " + free[0] + " ticks, usually after " + usually, Math.abs(free[0] - usually) <= 1 && tooLate.focus() > 1.0F - CLOSE, wrong);
        FormFight late = fight(helper);
        isShotAt(late, late.with(EntityType.HUSK, 6.0, 0.0), usually + 5, false, answered);
        late.isOver("a shot at tick " + (usually + 5) + ", answered " + answered[0], answered[0] && late.losses.getFirst().size() == 1 && TestPlayers.paid(late.focus(), 2), wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // Hammer
    // =====================================================================

    @Nullable
    /**
     * The stone takes the one under the fists along, who lies there, and whoever has walked into the crater since. It comes a moment after the blow and
     * once. Whoever stands outside feels nothing, and with everybody gone the Focus comes back.
     */
    @GameTest(template = "empty")
    public static void theStoneShootsUpOutOfTheCrater(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean walksAway : new boolean[] {false, true}) {
            FormFight fight = fight(helper);
            Mob under = fight.with(EntityType.HUSK, 1.2, 0.0);
            Mob walksIn = fight.with(EntityType.HUSK, 8.0, 0.0);
            fight.with(EntityType.HUSK, 8.0, 3.0);
            int[] at = {0, 0};
            fight.starts(SpecialMove.HAMMER).goesOn(TICKS + 40, tick -> {
                if (at[0] == 0 && TestPlayers.paid(fight.focus(), 2)) {
                    at[0] = tick;
                    if (walksAway) {
                        under.setPos(RUNWAY.add(0.0, 0.0, 12.0));
                    } else {
                        walksIn.setPos(RUNWAY.add(0.4, 0.0, 1.8));
                    }
                }
                at[1] = at[1] == 0 && fight.losses.getFirst().size() == 2 ? tick : at[1];
            });
            double lasts = SorceryConfig.STRENGTHENED.geyserSeconds.get() * 20.0;
            float up = SorceryConfig.STRENGTHENED.throwUpBlocks.get().floatValue();
            boolean right = walksAway ? fight.losses.get(0).size() == 1 && fight.losses.get(1).isEmpty() && fight.focus() > 1.0F - CLOSE
                : Math.abs(at[1] - at[0] - lasts) <= 2.0 && fight.losses.get(0).size() == 2 && fight.losses.get(1).size() == 1
                    && fight.rose.get(0) > up / 2.0 && fight.rose.get(1) > up / 2.0;
            fight.isOver("walks away " + walksAway + ", called in tick " + at[0] + ", up in tick " + at[1], at[0] > 0 && right && fight.losses.get(2).isEmpty()
                && fight.impacts() == 0, wrong);
        }

        FormFight nobody = fight(helper);
        nobody.starts(SpecialMove.HAMMER).goesOn(TICKS, tick -> { });
        nobody.isOver("nobody there", nobody.focus() > 1.0F - CLOSE && nobody.impacts() == 0, wrong);
        FormFight.done(helper, wrong);
    }

    // =====================================================================
    // For all of them
    // =====================================================================

    /** With a full gauge the blow itself is the Black Flash: the one he strikes gets it, nobody behind or round him feels anything new, and the Focus stays. */
    @GameTest(template = "empty")
    public static void withAFullGaugeTheBlackFlashComesAndTheFocusStays(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.DROPKICK, SpecialMove.HAMMER)) {
            FormFight fight = fight(helper).withAFullGauge();
            Mob met = fight.with(EntityType.HUSK, move == SpecialMove.HAMMER ? 1.2 : KICKED, 0.0);
            Mob behind = fight.with(EntityType.HUSK, 4.5, 0.0);
            boolean[] marked = {false, false};
            // After a Black Flash he runs after him by himself and strikes again: that is another blow.
            fight.starts(move).goesOn(TICKS, tick -> {
                marked[0] |= met.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
                marked[1] |= behind.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
            }, () -> plays(fight.patch, SorcerySpecials.DROPKICK_CHASE));
            fight.isOver(move.id() + ", a Black Flash " + marked[0] + ", for the one behind " + marked[1], marked[0] && !marked[1]
                && fight.losses.get(0).size() == 1 && fight.losses.get(1).isEmpty() && fight.focus() > 1.0F - CLOSE && fight.impacts() == 0, wrong);
        }
        // The blow that answers one from close by is the Black Flash, after which the series begins by itself, and the answer to a shot comes with its crack all the same.
        for (boolean shot : new boolean[] {false, true}) {
            FormFight fight = fight(helper).withAFullGauge();
            Mob enemy = fight.with(EntityType.HUSK, shot ? 6.0 : 1.4, 0.0);
            boolean[] marked = {false};
            boolean[] answered = {false};
            if (shot) {
                isShotAt(fight, enemy, 12, false, answered);
            } else {
                fight.starts(SpecialMove.BRACE_ANSWER).goesOn(TICKS, tick -> {
                    if (tick == 12) {
                        SpecialMoveGameTests.isStopped(fight.patch, enemy);
                    }
                    marked[0] |= enemy.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
                }, () -> plays(fight.patch, SorceryStyleHits.of(FightingStyle.BRACED).combo().getFirst()));
            }
            fight.isOver("brace_answer, a shot " + shot + ", a Black Flash " + marked[0], marked[0] != shot && fight.losses.getFirst().size() == 1
                && TestPlayers.paid(fight.focus(), shot ? 2 : 0) && fight.impacts() == 0, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** What several of them get besides the one it is meant for is one setting for all of his forms. */
    @GameTest(template = "empty")
    public static void theOthersGetTheirShareOfTheEnergy(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float share = (float) SorceryConfig.BALANCE.damage(DamageKey.WAVE_OTHERS_SHARE);
        FormFight fight = fight(helper);
        fight.with(EntityType.HUSK, KICKED, 0.0);
        fight.with(EntityType.HUSK, 4.0, 0.0);
        fight.starts(SpecialMove.DROPKICK).goesOn(TICKS, tick -> { });
        float whole = fight.losses.get(0).isEmpty() ? 0.0F : fight.losses.get(0).getLast();
        float part = fight.losses.get(1).isEmpty() ? 0.0F : fight.losses.get(1).getFirst();
        fight.isOver("the cannonball " + whole + ", whom he meets " + part, fight.losses.get(0).size() == 2 && Math.abs(part - share * whole) < 0.05F, wrong);
        FormFight.done(helper, wrong);
    }
}
