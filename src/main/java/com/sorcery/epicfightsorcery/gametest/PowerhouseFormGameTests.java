package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.StrengthenedGameTests.leave;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.DamageKey;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.flash.FlashGauge;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What the Powerhouse's specials become with Focus at Mastery: the new part comes, the Focus goes into it, and where it cannot come nothing is taken. His
 * jump onto a head is in {@link AirDropGameTests}, the wave alone in {@link SpecialMoveGameTests}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PowerhouseFormGameTests {
    private PowerhouseFormGameTests() {}

    private static final float HEALTH = 400.0F;
    private static final float CLOSE = 0.002F;
    private static final int LONG = 22;
    /** So far ahead the dropkick meets a husk: no clip moves the stand-in, so his soles come no further than his legs are long. */
    private static final double KICKED = 1.0;
    private static final int TICKS = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;

    /** A Powerhouse on a floor of his own, and those round him: all of them move, and the clock goes on. */
    private static final class Fight {
        private final GameTestHelper helper;
        private final ServerPlayer player;
        private final ServerPlayerPatch patch;
        private final List<Mob> mobs = new ArrayList<>();
        private final List<List<Float>> losses = new ArrayList<>();
        private final List<Boolean> fell = new ArrayList<>();
        private final List<Double> rose = new ArrayList<>();

        private Fight(GameTestHelper helper) {
            this.helper = helper;
            floor(helper, Blocks.STONE);
            this.player = StrengthenedGameTests.ready(helper, "sorcery_test_powerhouse_form", FightingStyle.BRACED);
            this.patch = patchOf(helper, player);
            player.setPos(RUNWAY);
            patch.preTick();
        }

        private static void floor(GameTestHelper helper, Block block) {
            BlockPos under = BlockPos.containing(RUNWAY).below();
            for (BlockPos place : BlockPos.betweenClosed(under.offset(-5, 0, -5), under.offset(5, 0, LONG))) {
                helper.getLevel().setBlockAndUpdate(place, block.defaultBlockState());
            }
        }

        /** Somebody who survives everything and goes nowhere by himself, so many blocks ahead and to the player's left. */
        private Mob with(EntityType<? extends Mob> type, double ahead, double aside) {
            Mob mob = SpecialMoveGameTests.put(helper, type, 0.0);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
            mob.setHealth(HEALTH);
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
            mob.goalSelector.removeAllGoals(goal -> true);
            mob.targetSelector.removeAllGoals(goal -> true);
            mob.setPos(RUNWAY.add(aside, 0.0, ahead));
            mob.setOldPosAndRot();
            mob.setOnGround(true);
            mobs.add(mob);
            losses.add(new ArrayList<>());
            fell.add(false);
            rose.add(0.0);
            return mob;
        }

        private Fight starts(SpecialMove move) {
            SpecialMoves.start(patch, move);
            return this;
        }

        private Fight goesOn(int ticks, IntConsumer eachTick) {
            return goesOn(ticks, eachTick, () -> false);
        }

        /** @param over then it stops */
        private Fight goesOn(int ticks, IntConsumer eachTick, BooleanSupplier over) {
            // Within one test the clock of the world stands still, and stuns and falls count by it.
            ServerLevelData clock = (ServerLevelData) helper.getLevel().getLevelData();
            long now = clock.getGameTime();
            try {
                for (int tick = 1; tick <= ticks && !over.getAsBoolean(); tick++) {
                    clock.setGameTime(clock.getGameTime() + 1L);
                    ticks();
                    eachTick.accept(tick);
                }
            } finally {
                clock.setGameTime(now);
            }
            return this;
        }

        private void ticks() {
            List<Float> before = mobs.stream().map(Mob::getHealth).toList();
            patch.preTick();
            SpecialMoveGameTests.looksWhereHeTurns(patch);
            SpecialMoves.tick(patch);
            for (int one = 0; one < mobs.size(); one++) {
                Mob mob = mobs.get(one);
                if (mob.getHealth() < before.get(one)) {
                    losses.get(one).add(before.get(one) - mob.getHealth());
                }
                fell.set(one, fell.get(one) || Stuns.isKnockedDown(mob));
                if (!mob.isRemoved()) {
                    DropkickChaseGameTests.tick(mob);
                }
                rose.set(one, Math.max(rose.get(one), mob.getY() - RUNWAY.y));
            }
        }

        private float focus() {
            return SorceryPlayers.get(player).getFocus();
        }

        private int impacts() {
            return DivergentFist.waiting(player);
        }

        /** So a Black Flash is ready. */
        private Fight withAFullGauge() {
            SorceryPlayers.get(player).setStyleStep(StyleStep.BLACK_FLASH);
            patch.toEpicFightMode(false);
            FlashGauge.forget(player);
            SorceryPlayers.get(player).setFlow(1.0F);
            FlashGauge.tick(player);
            FlashGauge.tick(player);
            return this;
        }

        @Override
        public String toString() {
            StringBuilder all = new StringBuilder(String.format(Locale.ROOT, "Focus %.3f, late impacts %d", focus(), impacts()));
            for (int one = 0; one < mobs.size(); one++) {
                all.append(String.format(Locale.ROOT, "; %s lost %s, fell %s, rose %.2f, stands at %s", mobs.get(one).getType().toShortString(), losses.get(one),
                    fell.get(one), rose.get(one), mobs.get(one).position().subtract(RUNWAY)));
            }
            return all.toString();
        }

        private void isOver(String what, boolean right, List<String> wrong) {
            if (!right) {
                wrong.add(what + ": " + this);
            }
            patch.toVanillaMode(false);
            FlashGauge.forget(player);
            leave(player, mobs.toArray(new Mob[0]));
        }
    }

    private static void done(GameTestHelper helper, List<String> wrong) {
        Fight.floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Dropkick
    // =====================================================================

    /** The one he kicks off flies into the one behind him: there the energy goes off, and both lie. Whoever stands beside that way feels nothing. */
    @GameTest(template = "empty")
    public static void whomHeKicksOffKnocksOverTheOneBehindHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Fight fight = new Fight(helper);
        fight.with(EntityType.HUSK, KICKED, 0.0);
        fight.with(EntityType.HUSK, 4.0, 0.2);
        fight.with(EntityType.HUSK, 3.0, 3.5);
        fight.starts(SpecialMove.DROPKICK).goesOn(TICKS, tick -> { });
        fight.isOver("one behind him", fight.losses.get(0).size() == 2 && fight.fell.get(0) && fight.losses.get(1).size() == 1 && fight.fell.get(1)
            && fight.losses.get(2).isEmpty() && !fight.fell.get(2) && fight.focus() < CLOSE && fight.impacts() == 0, wrong);

        // He stands a little aside, so he flies off slantwise and past the one straight ahead: the kick is as before.
        Fight slant = new Fight(helper);
        slant.with(EntityType.HUSK, KICKED, 0.4);
        slant.with(EntityType.HUSK, 5.5, -0.6);
        slant.starts(SpecialMove.DROPKICK).goesOn(TICKS, tick -> { });
        slant.isOver("one straight ahead, and he flies off slantwise", slant.losses.get(0).size() == 1 && slant.losses.get(1).isEmpty() && slant.focus() < CLOSE
            && slant.impacts() == 1, wrong);
        done(helper, wrong);
    }

    // =====================================================================
    // Ground Blow
    // =====================================================================

    /** Nobody is near enough for the fists, and the wave gets to him all the same: no ending of a miss. */
    @GameTest(template = "empty")
    public static void theWaveReachesWhomTheBlowCannot(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Fight fight = new Fight(helper);
        fight.with(EntityType.HUSK, 6.9, 0.0);
        boolean[] seen = {false, false};
        fight.starts(SpecialMove.GROUND_BLOW).goesOn(TICKS, tick -> {
            seen[0] |= plays(fight.patch, SorcerySpecials.GROUND_WAVE);
            seen[1] |= plays(fight.patch, SorcerySpecials.GROUND_BLOW_MISS);
        });
        fight.isOver("tears out a wave " + seen[0] + ", misses " + seen[1], seen[0] && !seen[1] && fight.losses.getFirst().size() == 1 && fight.focus() < CLOSE
            && fight.impacts() == 0, wrong);
        done(helper, wrong);
    }

    /** With nobody behind him, and against a golem that does not fly, the kick sends its late impact. */
    @GameTest(template = "empty")
    public static void withoutACannonballTheKickIsAsBefore(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (EntityType<? extends Mob> type : List.of(EntityType.HUSK, EntityType.IRON_GOLEM)) {
            Fight fight = new Fight(helper);
            fight.with(type, type == EntityType.IRON_GOLEM ? 1.5 : KICKED, 0.0);
            if (type == EntityType.IRON_GOLEM) {
                fight.with(EntityType.HUSK, 4.0, 0.0);
            }
            fight.starts(SpecialMove.DROPKICK).goesOn(TICKS, tick -> { });
            fight.isOver(type.toShortString(), fight.losses.getFirst().size() == 1 && fight.focus() < CLOSE && fight.impacts() == 1, wrong);
        }
        done(helper, wrong);
    }

    // =====================================================================
    // Elbow Drop
    // =====================================================================

    /** Out of eight blocks. The stand-in is put down when he has waited in the air. */
    private static void drops(Fight fight) {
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
        Fight fight = new Fight(helper);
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
            && fight.focus() < CLOSE && fight.impacts() == 0, wrong);

        // The splash kills the only one who could fly: the one under the elbow gets what it was for, as late as always.
        Fight weak = new Fight(helper);
        weak.with(EntityType.HUSK, 0.7, 0.0);
        weak.with(EntityType.HUSK, 1.6, 1.8).setHealth(0.1F);
        drops(weak);
        weak.isOver("a weak one beside him", weak.losses.get(0).size() == 1 && weak.focus() < CLOSE && weak.impacts() == 1, wrong);

        Fight alone = new Fight(helper);
        alone.with(EntityType.HUSK, 0.7, 0.0);
        drops(alone);
        alone.isOver("nobody round him", alone.losses.getFirst().size() == 1 && alone.focus() < CLOSE && alone.impacts() == 1, wrong);
        done(helper, wrong);
    }

    // =====================================================================
    // Side Sweep
    // =====================================================================

    /** Nobody flies off: all three end in a heap in front of him, on their feet, the energy goes off there, and the next hit of the series finds the first one. */
    @GameTest(template = "empty")
    public static void heRakesThemIntoAHeapAndTheSeriesGoesOn(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean left : new boolean[] {false, true}) {
            Fight fight = new Fight(helper);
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
            String second = SpecialMoveGameTests.missOfTheNextHit(fight.patch, hits.get(1), near, () -> {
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
                && second.isEmpty() && focus[0] < CLOSE && fight.impacts() == 0, wrong);
        }
        done(helper, wrong);
    }

    /** Out of a dodge there is no series: the heap staggers, and nothing more. With nobody there nothing is taken, and nothing holds a golem. */
    @GameTest(template = "empty")
    public static void theRakeWithoutASeriesAndWithNobody(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Fight two = new Fight(helper);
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
        two.isOver("two of them", together && two.losses.get(0).size() == 2 && two.losses.get(1).size() == 2 && two.focus() < CLOSE && two.impacts() == 0, wrong);

        Fight nobody = new Fight(helper);
        nobody.starts(SpecialMove.SIDE_SWEEP).goesOn(TICKS, tick -> { });
        nobody.isOver("nobody", nobody.focus() > 1.0F - CLOSE && nobody.impacts() == 0, wrong);

        Fight golem = new Fight(helper);
        golem.with(EntityType.IRON_GOLEM, 1.2, -0.8);
        SpecialMoveGameTests.facesForTheSweep(golem.patch, false);
        golem.starts(SpecialMove.SIDE_SWEEP).goesOn(TICKS, tick -> { });
        golem.isOver("a golem", golem.losses.getFirst().size() == 1 && golem.focus() < CLOSE && golem.impacts() == 1, wrong);
        done(helper, wrong);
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
    private static int isShotAt(Fight fight, @Nullable Mob shooter, int comesAt, boolean thenLeaves, boolean[] answered) {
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
            Fight fight = new Fight(helper);
            Mob shooter = fight.with(EntityType.HUSK, away, 0.3);
            Mob beside = fight.with(EntityType.HUSK, 3.0, 2.0);
            boolean[] answered = {false};
            isShotAt(fight, shooter, 12, false, answered);
            fight.isOver("from " + away + ", answered " + answered[0], answered[0] == reaches && fight.losses.getFirst().size() == (reaches ? 1 : 0)
                && fight.fell.getFirst() == reaches && beside.getHealth() == HEALTH && Math.abs(fight.focus() - (reaches ? 0.0F : 1.0F)) < CLOSE && fight.impacts() == 0, wrong);
        }
        Fight gone = new Fight(helper);
        boolean[] answered = {false};
        isShotAt(gone, gone.with(EntityType.HUSK, 6.0, 0.0), 12, true, answered);
        gone.isOver("whoever shot is gone, answered " + answered[0], answered[0] && gone.focus() > 1.0F - CLOSE, wrong);
        done(helper, wrong);
    }

    /** With Focus he waits longer, and at the end of that time he still answers; without a shot he keeps all of it. */
    @GameTest(template = "empty")
    public static void withFocusHeStaysBracedLonger(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        boolean[] answered = {false};
        Fight plain = new Fight(helper);
        SorceryPlayers.get(plain.player).setStyleStep(StyleStep.RHYTHM);
        int usually = isShotAt(plain, null, 0, false, answered);
        plain.isOver("without Focus", true, wrong);
        Fight waits = new Fight(helper);
        int longer = isShotAt(waits, null, 0, false, answered);
        double more = SorceryConfig.STRENGTHENED.stanceWaitsSeconds.get() * 20.0;
        waits.isOver("free after " + longer + " ticks, usually after " + usually, Math.abs(longer - usually - more) <= 4.0 && !answered[0] && waits.focus() > 1.0F - CLOSE, wrong);
        // Focus pressed only when he is getting up again: it is too late, and he does not go back into the stand.
        Fight tooLate = new Fight(helper);
        TestPlayers.letTheEnergyKeyGo(tooLate.player);
        int[] free = {0};
        tooLate.starts(SpecialMove.BRACE_ANSWER).goesOn(TICKS, tick -> {
            if (tick == usually - 5) {
                FocusCharge.setKeyHeld(tooLate.player, true);
            }
            free[0] = free[0] == 0 && tick > 10 && tooLate.patch.getEntityState().canUseSkill() ? tick : free[0];
        });
        tooLate.isOver("a late press, free after " + free[0] + " ticks, usually after " + usually, Math.abs(free[0] - usually) <= 1 && tooLate.focus() > 1.0F - CLOSE, wrong);
        Fight late = new Fight(helper);
        isShotAt(late, late.with(EntityType.HUSK, 6.0, 0.0), usually + 5, false, answered);
        late.isOver("a shot at tick " + (usually + 5) + ", answered " + answered[0], answered[0] && late.losses.getFirst().size() == 1 && late.focus() < CLOSE, wrong);
        done(helper, wrong);
    }

    // =====================================================================
    // Hammer
    // =====================================================================

    @Nullable
    private static MobEffectInstance slowness(Mob mob) {
        return mob.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    /** Whoever is in the crater is slow until it is gone, and it hurts nobody. */
    @GameTest(template = "empty")
    public static void theCraterMakesThemSlow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Fight fight = new Fight(helper);
        fight.with(EntityType.HUSK, 1.2, 0.0);
        Mob walks = fight.with(EntityType.HUSK, 8.0, 0.0);
        int[] slow = {0, 0, 0};
        fight.starts(SpecialMove.HAMMER).goesOn(TICKS + 120, tick -> {
            if (slow[2] == 0 && fight.focus() < CLOSE) {
                slow[2] = tick;
                walks.setPos(RUNWAY.add(0.4, 0.0, 1.4));
            }
            MobEffectInstance effect = slowness(walks);
            slow[0] += effect != null ? 1 : 0;
            slow[1] = effect != null ? effect.getAmplifier() + 1 : slow[1];
        });
        double lasts = SorceryConfig.STRENGTHENED.craterSeconds.get() * 20.0;
        fight.isOver("slow for " + slow[0] + " ticks, level " + slow[1] + ", from tick " + slow[2] + " on", slow[2] > 0 && Math.abs(slow[0] - lasts) <= 16.0
            && slow[1] == SorceryConfig.STRENGTHENED.craterSlowness.get() && fight.losses.get(0).size() == 1 && fight.losses.get(1).isEmpty() && fight.impacts() == 0, wrong);

        Fight nobody = new Fight(helper);
        nobody.starts(SpecialMove.HAMMER).goesOn(TICKS, tick -> { });
        nobody.isOver("nobody there", nobody.focus() > 1.0F - CLOSE && nobody.impacts() == 0, wrong);
        done(helper, wrong);
    }

    // =====================================================================
    // For all of them
    // =====================================================================

    /** With a full gauge the blow itself is the Black Flash: the one he strikes gets it, nobody behind or round him feels anything new, and the Focus stays. */
    @GameTest(template = "empty")
    public static void withAFullGaugeTheBlackFlashComesAndTheFocusStays(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.DROPKICK, SpecialMove.HAMMER)) {
            Fight fight = new Fight(helper).withAFullGauge();
            Mob met = fight.with(EntityType.HUSK, move == SpecialMove.HAMMER ? 1.2 : KICKED, 0.0);
            Mob behind = fight.with(EntityType.HUSK, 4.5, 0.0);
            boolean[] marked = {false, false, false};
            // After a Black Flash he runs after him by himself and strikes again: that is another blow.
            fight.starts(move).goesOn(TICKS, tick -> {
                marked[0] |= met.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
                marked[1] |= behind.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
                marked[2] |= slowness(met) != null || slowness(behind) != null;
            }, () -> plays(fight.patch, SorcerySpecials.DROPKICK_CHASE));
            fight.isOver(move.id() + ", a Black Flash " + marked[0] + ", for the one behind " + marked[1] + ", a crater " + marked[2], marked[0] && !marked[1] && !marked[2]
                && fight.losses.get(0).size() == 1 && fight.losses.get(1).isEmpty() && fight.focus() > 1.0F - CLOSE && fight.impacts() == 0, wrong);
        }
        // The blow that answers one from close by is the Black Flash, after which the series begins by itself, and the answer to a shot comes with its crack all the same.
        for (boolean shot : new boolean[] {false, true}) {
            Fight fight = new Fight(helper).withAFullGauge();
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
                && Math.abs(fight.focus() - (shot ? 0.0F : 1.0F)) < CLOSE && fight.impacts() == 0, wrong);
        }
        done(helper, wrong);
    }

    /** What several of them get besides the one it is meant for is one setting for all of his forms. */
    @GameTest(template = "empty")
    public static void theOthersGetTheirShareOfTheEnergy(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float share = (float) SorceryConfig.BALANCE.damage(DamageKey.WAVE_OTHERS_SHARE);
        Fight fight = new Fight(helper);
        fight.with(EntityType.HUSK, KICKED, 0.0);
        fight.with(EntityType.HUSK, 4.0, 0.0);
        fight.starts(SpecialMove.DROPKICK).goesOn(TICKS, tick -> { });
        float whole = fight.losses.get(0).isEmpty() ? 0.0F : fight.losses.get(0).getLast();
        float part = fight.losses.get(1).isEmpty() ? 0.0F : fight.losses.get(1).getFirst();
        fight.isOver("the cannonball " + whole + ", whom he meets " + part, fight.losses.get(0).size() == 2 && Math.abs(part - share * whole) < 0.05F, wrong);
        done(helper, wrong);
    }
}
