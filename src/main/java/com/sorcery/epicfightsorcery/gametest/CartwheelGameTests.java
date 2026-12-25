package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.fist.BlowPause;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.special.ChaseState;
import com.sorcery.epicfightsorcery.special.SpecialCast;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialRules;
import com.sorcery.epicfightsorcery.special.SpecialSlot;
import com.sorcery.epicfightsorcery.special.StyleSpecialSkill;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of Itadori's special to the side (the author, Dec 25): he slips aside, wheels over one hand and kicks the enemy over
 * the way he went. The player's way and the ticks of the enemy are played
 * here one after the other, as in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CartwheelGameTests {

    private CartwheelGameTests() {
    }

    private static final int NEVER = -1;
    /** Six blocks of floor to every side of it lie in the chunks round the one that is kept loaded. */
    private static final Vec3 PLACE = SpecialMoveGameTests.RUNWAY.add(4.0, 0.0, 5.0);
    private static final int WIDE = 6;
    private static final int LONG = 8;

    /** Stone under him, up to this many blocks to his right and left; air takes it away again. */
    private static void floor(GameTestHelper helper, Block block, int toTheSide) {
        BlockPos middle = BlockPos.containing(PLACE).below();
        for (int side = -toTheSide; side <= toTheSide; side++) {
            for (int ahead = -3; ahead <= LONG; ahead++) {
                helper.getLevel().setBlockAndUpdate(middle.offset(side, 0, ahead), block.defaultBlockState());
            }
        }
    }

    /** A wall three blocks high along the way he looks, this many blocks beside him in the direction of the x-axis. */
    private static void wall(GameTestHelper helper, Block block, int side) {
        BlockPos middle = BlockPos.containing(PLACE);
        for (int ahead = -3; ahead <= LONG; ahead++) {
            for (int up = 0; up < 3; up++) {
                helper.getLevel().setBlockAndUpdate(middle.offset(side, up, ahead), block.defaultBlockState());
            }
        }
    }

    /** One cartwheel, tick by tick. */
    private static final class Wheel {
        private final ServerPlayer player;
        private final ServerPlayerPatch patch;
        private final boolean toTheLeft;
        private final SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        /** Nobody when it meets the air. */
        private final Mob enemy;
        private final LivingEntityPatch<?> hurt;
        private final Vec3 stood;
        private int blows;
        private int kicked = NEVER;
        private boolean missed;
        private boolean tippedOver;
        private boolean knockedDown;
        private double lowest = PLACE.y;

        /** @param away blocks in front of him; nobody when it is null */
        private Wheel(GameTestHelper helper, boolean toTheLeft, Double away) {
            this.toTheLeft = toTheLeft;
            this.player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_cartwheel", FightingStyle.STEP_IN);
            this.patch = SpecialMoveGameTests.patchOf(helper, player);
            DivergentFist.forgetAfterDeath(player);
            player.setPos(PLACE);
            patch.setModelYRot(0.0F, false);
            patch.preTick();
            this.enemy = away == null ? null : SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
            if (enemy != null) {
                enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
                enemy.setHealth(400.0F);
                enemy.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
                enemy.setPos(PLACE.add(0.0, 0.0, away));
                enemy.setYRot(180.0F);
                enemy.setYBodyRot(180.0F);
                enemy.setYHeadRot(180.0F);
                enemy.setOnGround(true);
            }
            this.hurt = enemy == null ? null : EpicFightCapabilities.getEntityPatch(enemy, LivingEntityPatch.class);
            this.stood = enemy == null ? PLACE : enemy.position();
        }

        /** Everything a special with energy needs. The stand-in holds the energy key already. */
        private Wheel withEnergy(StyleStep step) {
            SorceryData data = SorceryPlayers.get(player);
            data.setStyleStep(step);
            data.setFocus(1.0F);
            return this;
        }

        private Wheel play() {
            return play(tick -> { });
        }

        /** @param eachTick hears the number of the tick after the player's part of it */
        private Wheel play(Consumer<Integer> eachTick) {
            // The way of the kick is in a track that a dedicated server does not load.
            return SpecialMoveGameTests.withItsWay(SorcerySpecials.cartwheel(toTheLeft).kick(), () -> goThrough(eachTick));
        }

        private Wheel goThrough(Consumer<Integer> eachTick) {
            SorcerySpecials.Cartwheel clips = SorcerySpecials.cartwheel(toTheLeft);
            List<AnimationAccessor<? extends ActionAnimation>> his = List.of(clips.kick(), clips.miss().clip());
            SpecialMoves.start(patch, SpecialMove.CARTWHEEL_KICK, toTheLeft);
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
                float health = enemy == null ? 0.0F : enemy.getHealth();
                patch.preTick();
                for (AnimationAccessor<? extends ActionAnimation> clip : his) {
                    if (SpecialMoveGameTests.plays(patch, clip)) {
                        traveller.go(patch, clip.get());
                        break;
                    }
                }
                SpecialMoves.tick(patch);
                missed |= SpecialMoveGameTests.plays(patch, clips.miss().clip());
                lowest = Math.min(lowest, player.getY());
                eachTick.accept(tick);
                if (enemy != null && !enemy.isRemoved()) {
                    look(tick, health);
                }
            }
            return this;
        }

        private void look(int tick, float health) {
            if (enemy.getHealth() < health) {
                blows++;
                kicked = kicked == NEVER ? tick : kicked;
            }
            // To the player's left it is his own right, because he looks at the player.
            tippedOver |= SpecialMoveGameTests.plays(hurt, toTheLeft ? SorcerySpecials.KICKED_OVER_RIGHT : SorcerySpecials.KICKED_OVER_LEFT);
            knockedDown |= Stuns.isKnockedDown(enemy);
            EventHooks.fireEntityTickPre(enemy);
            enemy.tick();
            EventHooks.fireEntityTickPost(enemy);
        }

        /** Blocks to the side he wheels to. He looks along +z, so his left is +x. */
        private double toHisSide(Vec3 way) {
            return toTheLeft ? way.x : -way.x;
        }

        private double went() {
            return toHisSide(player.position().subtract(PLACE));
        }

        private Vec3 flew() {
            return enemy.position().subtract(stood);
        }

        private BlowOutcome outcome() {
            return player.getData(SorceryAttachments.SPECIAL_OUTCOME);
        }

        private float focus() {
            return SorceryPlayers.get(player).getFocus();
        }

        private void leave() {
            if (enemy != null) {
                enemy.discard();
            }
            CartwheelGameTests.leave(player);
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%s: went %.2f to the side and %.2f ahead, %d blows, kicked in tick %d, came to %s, miss clip %s, "
                    + "enemy went %.2f to that side and %.2f ahead, tipped over %s, down %s, Focus %.2f",
                toTheLeft ? "left" : "right", went(), player.getZ() - PLACE.z, blows, kicked, outcome(), missed,
                enemy == null ? 0.0 : toHisSide(flew()), enemy == null ? 0.0 : flew().z, tippedOver, knockedDown, focus());
        }
    }

    private static void leave(ServerPlayer player) {
        DivergentFist.forgetAfterDeath(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
    }

    private static void check(boolean right, Wheel wheel, List<String> wrong) {
        if (!right) {
            wrong.add(wheel.toString());
        }
        wheel.leave();
    }

    private static void succeed(GameTestHelper helper, List<String> wrong) {
        floor(helper, Blocks.AIR, WIDE);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Which key gives it
    // =====================================================================

    /** Standing with "left" or "right" held; without one it is Final Blow, out of a run the slide, and in the air the air kick. */
    @GameTest(template = "empty")
    public static void aSideKeyGivesTheCartwheelButNeverOutOfARun(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_cartwheel_key", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        for (Held held : Held.values()) {
            boolean side = held == Held.LEFT || held == Held.RIGHT;
            Optional<SpecialMove> standing = SpecialMoves.moveNow(patch, held);
            player.setOnGround(false);
            Optional<SpecialMove> inTheAir = SpecialMoves.moveNow(patch, held);
            player.setOnGround(true);
            if (!standing.equals(Optional.of(side ? SpecialMove.CARTWHEEL_KICK : SpecialMove.FINAL_BLOW)) || !inTheAir.equals(Optional.of(SpecialMove.AIR_KICK))) {
                wrong.add(held + " held: standing " + standing + ", in the air " + inTheAir);
            }
        }
        player.setSprinting(true);
        for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
            patch.preTick();
            patch.preTickServer();
        }
        for (Held held : Held.values()) {
            Optional<SpecialMove> running = SpecialMoves.moveNow(patch, held);
            if (!running.equals(Optional.of(SpecialMove.SLIDE))) {
                wrong.add(held + " held: running " + running);
            }
        }
        player.setSprinting(false);
        leave(player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** After a hit of the ground combo, from the pause on, the press goes the way of a real one, and he wheels to the side of the key. */
    @GameTest(template = "empty")
    public static void itFollowsAHitThatLandedToTheSideOfTheKey(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Held held : List.of(Held.LEFT, Held.RIGHT)) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_cartwheel_follows", FightingStyle.STEP_IN);
            ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
            SpecialSlot.settle(player);
            Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 1.2);
            float before = husk.getHealth();
            AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.STEP_IN).combo().get(0);
            patch.preTick();
            patch.playAnimationInstantly(hit);
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && !BlowPause.hasBegun(patch); tick++) {
                patch.preTick();
                SpecialMoves.tick(patch);
            }
            boolean landed = husk.getHealth() < before;
            CompoundTag arguments = new CompoundTag();
            arguments.putInt(StyleSpecialSkill.HELD, held.ordinal());
            boolean begins = patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(patch, arguments);
            boolean thatSide = SpecialMoveGameTests.plays(patch, SorcerySpecials.cartwheel(held == Held.LEFT).kick());
            husk.discard();
            leave(player);
            if (!landed || !begins || !thatSide) {
                wrong.add(held + " held: the hit landed " + landed + ", the press was taken " + begins + ", wheels to that side " + thatSide);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Without energy
    // =====================================================================

    /** Both sides: he ends beside the place where he stood, and the enemy tips over and flies about three blocks, to that side and ahead. */
    @GameTest(template = "empty")
    public static void theCartwheelThrowsHimTheWayItGoes(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (double away : new double[] {0.9, 1.6}) {
                Wheel wheel = new Wheel(helper, toTheLeft, away).play();
                Vec3 flew = wheel.flew();
                check(wheel.blows == 1 && wheel.outcome() == BlowOutcome.HIT && wheel.tippedOver && wheel.knockedDown && !wheel.missed
                    && wheel.went() > 1.3 && wheel.went() < 2.2 && wheel.toHisSide(flew) > flew.z && flew.z > 0.8
                    && Math.abs(flew.horizontalDistance() - 3.0) < 0.6, wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** Whoever blocks stays on his feet, shoved a little aside with his guard up. With energy too, and the Focus stays. */
    @GameTest(template = "empty")
    public static void aBlockStopsTheCartwheel(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (StyleStep step : List.of(StyleStep.LAG, StyleStep.MASTERY)) {
                Wheel wheel = new Wheel(helper, toTheLeft, 1.2).withEnergy(step);
                SpecialMoveGameTests.blocksEverything(wheel.enemy);
                wheel.play();
                Vec3 flew = wheel.flew();
                check(wheel.blows == 0 && wheel.outcome() == BlowOutcome.BLOCKED && !wheel.tippedOver && !wheel.knockedDown
                    && !wheel.missed && wheel.focus() > 0.999F && wheel.toHisSide(flew) > 0.1 && flew.horizontalDistance() < 2.5, wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** Nobody there, somebody out of reach, and somebody behind him: the ending of a miss, and the Focus stays. */
    @GameTest(template = "empty")
    public static void aCartwheelThatMeetsNobodyEndsInTheMiss(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (Double away : new Double[] {null, 3.5, -1.2}) {
                Wheel wheel = new Wheel(helper, toTheLeft, away).withEnergy(StyleStep.MASTERY).play();
                check(wheel.blows == 0 && wheel.outcome() == BlowOutcome.MISSED && wheel.missed && wheel.focus() > 0.999F
                    && wheel.went() > 1.3, wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** A wall beside him holds him up, an edge too, and he kicks all the same. */
    @GameTest(template = "empty")
    public static void theCartwheelStopsAtWallsAndEdges(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            int side = toTheLeft ? 1 : -1;
            floor(helper, Blocks.STONE, WIDE);
            wall(helper, Blocks.STONE, side);
            Wheel atTheWall = new Wheel(helper, toTheLeft, 1.2).play();
            // Half a block to the wall, and half of that is his own body.
            check(atTheWall.blows == 1 && atTheWall.went() < 0.3, atTheWall, wrong);
            wall(helper, Blocks.AIR, side);

            floor(helper, Blocks.AIR, WIDE);
            floor(helper, Blocks.STONE, 1);
            Wheel atTheEdge = new Wheel(helper, toTheLeft, 1.2).play();
            check(atTheEdge.blows == 1 && atTheEdge.went() < 1.9 && atTheEdge.lowest > PLACE.y - 0.2, atTheEdge, wrong);
        }
        succeed(helper, wrong);
    }

    /** While he slips, no blow finds him: the first fifth of a second. Before the leg arrives he can be hit again. */
    @GameTest(template = "empty")
    public static void theBeginningSlipsABlow(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<Integer> safe = new ArrayList<>();
        Wheel wheel = new Wheel(helper, false, 1.2);
        wheel.play(tick -> {
            if (wheel.patch.getEntityState().attackResult(wheel.player.damageSources().mobAttack(wheel.enemy)) != AttackResult.ResultType.SUCCESS) {
                safe.add(tick);
            }
        });
        boolean right = safe.size() >= 3 && safe.size() <= 6 && safe.getLast() < wheel.kicked;
        List<String> wrong = new ArrayList<>();
        check(right, wheel, wrong);
        if (!right) {
            wrong.add("safe in the ticks " + safe);
        }
        succeed(helper, wrong);
    }

    // =====================================================================
    // With energy
    // =====================================================================

    /** The same kick at every step. From Mastery on, with the key held, it carries the Focus, and one impact follows. */
    @GameTest(template = "empty")
    public static void fromMasteryOnTheKickCarriesTheFocus(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (StyleStep step : StyleStep.values()) {
            Wheel wheel = new Wheel(helper, false, 1.2).withEnergy(step).play();
            int impacts = DivergentFist.waiting(wheel.player);
            boolean spent = step == StyleStep.MASTERY;
            boolean right = wheel.blows == 1 && wheel.tippedOver && (spent ? wheel.focus() < 0.002F : wheel.focus() > 0.999F) && impacts == (spent ? 1 : 0);
            check(right, wheel, wrong);
            if (!right) {
                wrong.add("at " + step + ", impacts on their way: " + impacts);
            }
        }
        succeed(helper, wrong);
    }
}
