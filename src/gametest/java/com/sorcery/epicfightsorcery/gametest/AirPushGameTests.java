package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.CLOSE;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.counts;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.energy;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.highUp;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.jumper;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.leave;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.ticks;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.EnergySkillsConfig;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.skills.AirPushes;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpRules;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the pushes off the air ({@code energy/skills/AirPushes}): when they come, what they cost, what takes them and what they do to a fall. Nobody moves a stand-in
 * player, so the speed the server gives him is what is measured. The key is on the client ({@code CursedJumpRulesTest}).
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "airpushgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class AirPushGameTests {
    private AirPushGameTests() {}

    /** From the press until the sole has met the air, with the ticks in which the body goes over into the clip; the next push may come then too. */
    private static final int A_PUSH = 6;
    private static final double A_PLAIN_JUMP = 1.25;

    private static EnergySkillsConfig config() {
        return SorceryConfig.ENERGY_SKILLS;
    }

    /** In the air after a plain jump of his own. */
    private static ServerPlayerPatch jumped(GameTestHelper helper) {
        ServerPlayerPatch patch = jumper(helper, FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        player.jumpFromGround();
        player.setOnGround(false);
        ticks(patch, 3);
        player.setDeltaMovement(Vec3.ZERO);
        return patch;
    }

    private static int shown(ServerPlayer player) {
        return CursedJump.shown(player).pushesLeft();
    }

    /** Two pushes, the first with the right leg and the next with the left; each lifts him by its height and takes its price. The third press gives nothing, and the ground gives both back. */
    @GameTest(template = "empty")
    public static void twoPushesLiftHimAndTheGroundGivesThemBack(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = jumped(helper);
        ServerPlayer player = patch.getOriginal();
        float price = config().airPushPrice.get().floatValue() * SorceryConfig.ceTuning().capacity();
        double up = CursedJumpRules.speedFor(config().airPushBlocks.get());
        if (shown(player) != 2) {
            wrong.add("after a jump " + shown(player) + " pushes are left");
        }
        for (int push = 1; push <= 2; push++) {
            float before = energy(player);
            player.setDeltaMovement(Vec3.ZERO);
            boolean comes = AirPushes.push(player, new Vec3(0.0, 0.0, 1.0));
            ticks(patch, A_PUSH);
            boolean leg = SpecialMoveGameTests.plays(patch, push == 1 ? SorceryBodyClips.AIR_PUSH_RIGHT : SorceryBodyClips.AIR_PUSH_LEFT);
            Vec3 goes = player.getDeltaMovement();
            if (!comes || !leg || !CursedJump.isInTheAir(patch) || patch.getEntityState().inaction() || Math.abs(goes.y - up) > CLOSE || Math.abs(goes.z - config().airPushAhead.get()) > CLOSE
                    || Math.abs(before - energy(player) - price) > CLOSE || shown(player) != 2 - push) {
                wrong.add("push " + push + ": comes " + comes + ", with its leg " + leg + ", he goes " + goes + ", paid " + (before - energy(player)) + " of " + price + ", left " + shown(player));
            }
        }
        if (AirPushes.push(player, Vec3.ZERO)) {
            wrong.add("there is a third one");
        }
        player.setOnGround(true);
        ticks(patch, 1);
        boolean lands = SpecialMoveGameTests.plays(patch, SorceryBodyClips.JUMP_LAND);
        if (shown(player) != 0 || !lands) {
            wrong.add("on the ground " + shown(player) + " are left, and he lands " + lands);
        }
        player.jumpFromGround();
        player.setOnGround(false);
        ticks(patch, 1);
        if (shown(player) != 2) {
            wrong.add("after the next jump " + shown(player) + " are left");
        }
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** They come after a cursed jump too, and not after a fall off an edge, without the skill key, without the energy, on the ground, or switched off. */
    @GameTest(template = "empty")
    public static void onlyAJumpOfHisOwnWithKeyAndEnergyGivesThem(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = highUp(helper);
        ServerPlayer player = patch.getOriginal();
        if (shown(player) != 2 || !AirPushes.push(player, Vec3.ZERO)) {
            wrong.add("none after a cursed jump");
        }
        leave(patch);

        patch = jumper(helper, FightingStyle.DIVERGENT);
        player.setOnGround(false);
        ticks(patch, 3);
        if (shown(player) != 0 || AirPushes.push(player, Vec3.ZERO)) {
            wrong.add("one after a fall off an edge");
        }
        leave(patch);

        patch = jumped(helper);
        SkillKey.setHeld(player, false);
        if (shown(player) != 0 || AirPushes.push(player, Vec3.ZERO)) {
            wrong.add("one without the skill key");
        }
        SkillKey.setHeld(player, true);
        SorceryPlayers.get(player).setCursedEnergy(config().airPushPrice.get().floatValue() * SorceryConfig.ceTuning().capacity() * 0.9F);
        if (shown(player) != 0 || AirPushes.push(player, Vec3.ZERO)) {
            wrong.add("one without the energy");
        }
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        player.setOnGround(true);
        if (shown(player) != 0 || AirPushes.push(player, Vec3.ZERO)) {
            wrong.add("one on the ground");
        }
        player.setOnGround(false);
        TestSwitch.AIR_PUSHES.flip(player);
        if (shown(player) != 0 || AirPushes.push(player, Vec3.ZERO)) {
            wrong.add("one although switched off");
        }
        TestSwitch.AIR_PUSHES.flip(player);
        if (!AirPushes.push(player, Vec3.ZERO)) {
            wrong.add("none although all is as it should be");
        }
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** After a cursed jump the jump key alone pushes, but not just before he lands. After a plain one the first push asks for the skill key, and the next does not. With the rule off each asks. */
    @GameTest(template = "empty")
    public static void inTheBodyOfACursedJumpTheJumpKeyAlonePushes(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean goesOn : new boolean[] {true, false}) {
            String rule = goesOn ? "" : "switched off: ";
            ServerPlayerPatch patch = highUp(helper);
            ServerPlayer player = patch.getOriginal();
            if (!goesOn) {
                TestSwitch.STARTED_GO_ON.flip(player);
            }
            Vec3 floor = player.position();
            SkillKey.setHeld(player, false);
            player.setKnownMovement(new Vec3(0.0, -0.4, 0.0));
            // The stand-ins stand in the open air.
            int nearTheFloor = overStone(player, 0);
            // He crosses the gap: the block he comes down on is not under him yet.
            player.setKnownMovement(new Vec3(0.3, -0.4, 0.0));
            int nearTheOtherSide = overStone(player, 1);
            player.setPos(floor.add(0.0, 6.0, 0.0));
            int highUp = shown(player);
            boolean comes = AirPushes.push(player, Vec3.ZERO);
            player.setKnownMovement(Vec3.ZERO);
            player.setPos(floor);
            leave(patch);

            // A stand-in that is asked for anew has every switch as usual again.
            patch = jumped(helper);
            player = patch.getOriginal();
            if (!goesOn) {
                TestSwitch.STARTED_GO_ON.flip(player);
            }
            floor = player.position();
            player.setPos(floor.add(0.0, 6.0, 0.0));
            SkillKey.setHeld(player, false);
            int afterAPlainJump = shown(player);
            SkillKey.setHeld(player, true);
            boolean first = AirPushes.push(player, Vec3.ZERO);
            ticks(patch, A_PUSH);
            SkillKey.setHeld(player, false);
            boolean second = AirPushes.push(player, Vec3.ZERO);
            player.setPos(floor);
            if (!goesOn) {
                TestSwitch.STARTED_GO_ON.flip(player);
            }
            leave(patch);
            if (nearTheFloor != 0 || nearTheOtherSide != 0 || highUp != (goesOn ? 2 : 0) || comes != goesOn || afterAPlainJump != 0 || !first || second != goesOn) {
                wrong.add(rule + "near the floor " + nearTheFloor + " are left, just before the other side of a gap " + nearTheOtherSide + ", high up " + highUp + ", one comes " + comes + "; after a plain jump " + afterAPlainJump
                    + ", with the key one comes " + first + ", and then without it " + second);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** How many he could make a little above one block of stone. @param ahead blocks from the one under his feet */
    private static int overStone(ServerPlayer player, int ahead) {
        BlockPos block = player.blockPosition().below().east(ahead);
        BlockState before = player.serverLevel().getBlockState(block);
        player.serverLevel().setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
        int left = shown(player);
        player.serverLevel().setBlockAndUpdate(block, before);
        return left;
    }

    /** A blow that hurts takes those he has left until he stands again; one that does nothing leaves them. */
    @GameTest(template = "empty")
    public static void aBlowThatHurtsTakesThem(GameTestHelper helper) {
        ServerPlayerPatch patch = jumped(helper);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = DefenseGameTests.toughZombie(helper, 1.5);
        meets(player, zombie, 0.0F);
        int afterNothing = shown(player);
        meets(player, zombie, 3.0F);
        int afterTheBlow = shown(player);
        ticks(patch, 20);
        int later = shown(player);
        player.setOnGround(true);
        ticks(patch, 1);
        player.jumpFromGround();
        player.setOnGround(false);
        ticks(patch, 1);
        int afterTheNextJump = shown(player);
        zombie.discard();
        leave(patch);
        helper.assertTrue(afterNothing == 2 && afterTheBlow == 0 && later == 0 && afterTheNextJump == 2,
            "left after a blow without harm " + afterNothing + ", after one that hurts " + afterTheBlow + ", a second later " + later + ", after the next jump " + afterTheNextJump);
        helper.succeed();
    }

    /** A stand-in cannot be hurt, so he is told what the game tells after a blow. */
    private static void meets(ServerPlayer player, Mob zombie, float damage) {
        CommonHooks.onLivingDamagePost(player, new DamageContainer(player.damageSources().mobAttack(zombie), damage));
    }

    /** What the pushes lift him does not hurt, what he lands below his place does. Switched the other way only the fall since the last push counts. */
    @GameTest(template = "empty")
    public static void aPushDoesNotSaveFromAFall(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double push = config().airPushBlocks.get();
        for (boolean saves : new boolean[] {false, true}) {
            ServerPlayerPatch patch = jumped(helper);
            ServerPlayer player = patch.getOriginal();
            if (saves) {
                TestSwitch.PUSH_STOPS_FALL.flip(player);
            }
            AirPushes.push(player, Vec3.ZERO);
            ticks(patch, A_PUSH);
            double[][] falls = saves ? new double[][] {{push, 0.0, 0.0}, {push + 5.0, 5.0, 5.0}}
                : new double[][] {{A_PLAIN_JUMP + push, 0.0, 0.0}, {A_PLAIN_JUMP + push + 5.0, 5.0, 5.0}, {A_PLAIN_JUMP + push - 1.0, -1.0, 0.0}};
            for (double[] fall : falls) {
                double left = counts(player, fall[0], fall[1]);
                if (Math.abs(left - fall[2]) > CLOSE) {
                    wrong.add((saves ? "a push stops the fall: " : "") + "a fall of " + fall[0] + " blocks to " + fall[1] + " below counts as " + left + " in place of " + fall[2]);
                }
            }
            if (saves) {
                TestSwitch.PUSH_STOPS_FALL.flip(player);
            }
            leave(patch);
        }
        // The game forgets a fall as soon as he rises again, and tells after the landing only what he fell since then.
        ServerPlayerPatch patch = jumped(helper);
        ServerPlayer faller = patch.getOriginal();
        faller.fallDistance = 20.0F;
        AirPushes.push(faller, Vec3.ZERO);
        ticks(patch, A_PUSH);
        faller.fallDistance = 0.0F;
        ticks(patch, 1);
        double afterALongFall = counts(faller, 3.0, 20.0);
        if (Math.abs(afterALongFall - 23.0 + A_PLAIN_JUMP + push) > CLOSE) {
            wrong.add("twenty blocks before a push and three after it count as " + afterALongFall);
        }
        faller.fallDistance = 0.0F;
        leave(patch);
        patch = jumped(helper);
        if (Math.abs(counts(patch.getOriginal(), A_PLAIN_JUMP, 0.0) - A_PLAIN_JUMP) > CLOSE) {
            wrong.add("the fall of a plain jump is no longer the game's own");
        }
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
