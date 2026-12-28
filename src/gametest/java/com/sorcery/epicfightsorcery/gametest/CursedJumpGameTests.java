package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.EnergySkillsConfig;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpAnimation;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpRules;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.energy.skills.StartedSkills;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the cursed jump ({@code energy/skills/CursedJump}): what a charge costs and how fast it sends him up, and what ends it. A stand-in player does not tick, so each
 * tick is done by hand, and nobody moves him: the speed the server gives him is what is measured. The jump key itself is on the client ({@code CursedJumpRulesTest}).
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "cursedjumpgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class CursedJumpGameTests {
    private CursedJumpGameTests() {}

    static final double CLOSE = 0.01;
    /** The push of the legs, with the ticks in which the body goes from one clip into the other. */
    static final int PUSH = 8;
    /** Ticks until he is down in the crouch, and a charge that is neither. */
    private static final int IN_THE_CROUCH = 6;
    private static final int HALF_WAY = 14;
    private static final double ABOVE_THE_OTHERS = 60.0;

    private static EnergySkillsConfig config() {
        return SorceryConfig.ENERGY_SKILLS;
    }

    /** Somebody who stands with a full bar and the skill key down. */
    static ServerPlayerPatch jumper(GameTestHelper helper, FightingStyle style) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_cursed_jump", style);
        ServerPlayer player = patch.getOriginal();
        player.removeData(SorceryAttachments.CURSED_JUMP);
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        SkillKey.setHeld(player, true);
        return patch;
    }

    static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        SkillKey.setHeld(player, false);
        player.removeData(SorceryAttachments.CURSED_JUMP);
        player.setDeltaMovement(Vec3.ZERO);
        DefenseGameTests.leave(patch);
    }

    static void ticks(ServerPlayerPatch patch, int count) {
        for (int tick = 0; tick < count; tick++) {
            patch.preTick();
            CursedJump.tick(patch.getOriginal());
        }
    }

    static int fullCharge() {
        return (int) Math.ceil((CursedJumpAnimation.SINKS + config().cursedJumpFullSeconds.get()) * 20.0);
    }

    static float energy(ServerPlayer player) {
        return SorceryPlayers.get(player).getCursedEnergy();
    }

    /** Every style: he stands while he charges, a full charge takes the whole price and the full height, one let go before he is down in the crouch the least of both, and on the ground again he lands. */
    @GameTest(template = "empty")
    public static void theLongerHeChargesTheHigherAndTheDearerTheJump(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.CURSED_JUMP.price() * full;
        double least = config().cursedJumpLeastPrice.get();
        for (FightingStyle style : FightingStyle.values()) {
            for (int charge : new int[] {1, IN_THE_CROUCH, HALF_WAY, fullCharge() + 10}) {
                ServerPlayerPatch patch = jumper(helper, style);
                ServerPlayer player = patch.getOriginal();
                CursedJump.charge(player);
                ticks(patch, charge);
                boolean stands = CursedJump.isCharging(patch) && patch.getEntityState().inaction() && patch.getEntityState().movementLocked();
                float paidBefore = full - energy(player);
                CursedJump.letGo(player);
                double share = charge <= IN_THE_CROUCH ? 0.0 : charge >= fullCharge() ? 1.0 : CursedJumpRules.charge(charge / 20.0, CursedJumpAnimation.SINKS, config().cursedJumpFullSeconds.get());
                float paid = full - energy(player);
                ticks(patch, PUSH);
                double up = player.getDeltaMovement().y;
                double ahead = player.getDeltaMovement().horizontalDistance();
                boolean free = CursedJump.isInTheAir(patch) && !patch.getEntityState().inaction() && !patch.getEntityState().movementLocked();
                double due = CursedJumpRules.speedFor(CursedJumpRules.height(share, config().cursedJumpLowestBlocks.get(), config().cursedJumpHighestBlocks.get()));
                player.setOnGround(false);
                ticks(patch, 3);
                boolean flies = CursedJump.isInTheAir(patch);
                player.setOnGround(true);
                ticks(patch, 1);
                boolean lands = SpecialMoveGameTests.plays(patch, SorceryBodyClips.JUMP_LAND);
                if (!stands || paidBefore != 0.0F || Math.abs(paid - price * CursedJumpRules.priceTimes(share, least)) > CLOSE || Math.abs(up - due) > CLOSE
                        || Math.abs(ahead - config().cursedJumpAhead.get()) > CLOSE || !free || !flies || !lands) {
                    wrong.add(style.id() + ", " + charge + " ticks: stands " + stands + ", paid before the jump " + paidBefore + ", paid " + paid + " of " + price + ", up " + up + " in place of " + due
                        + ", ahead " + ahead + ", free in the air " + free + ", still flies " + flies + ", lands " + lands);
                }
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * A stun ends the charge for nothing, and the key that comes up later makes no jump. The skill key may come up, and he charges on until the jump key does; with
     * "Started skills go on" off he jumps with the skill key.
     */
    @GameTest(template = "empty")
    public static void aBlowEndsTheChargeForNothing(GameTestHelper helper) {
        ServerPlayerPatch patch = jumper(helper, FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        CursedJump.charge(player);
        ticks(patch, 10);
        patch.playAnimationInstantly(Animations.BIPED_HIT_LONG);
        ticks(patch, 1);
        CursedJump.letGo(player);
        ticks(patch, PUSH);
        boolean none = player.getDeltaMovement().y == 0.0 && energy(player) == SorceryConfig.ceTuning().capacity();
        leave(patch);

        List<String> wrong = new ArrayList<>();
        for (boolean goesOn : new boolean[] {true, false}) {
            patch = jumper(helper, FightingStyle.STEP_IN);
            if (!goesOn) {
                TestSwitch.STARTED_GO_ON.flip(player);
            }
            CursedJump.charge(player);
            ticks(patch, 10);
            SkillKey.setHeld(player, false);
            ticks(patch, PUSH + 1);
            boolean charges = CursedJump.isCharging(patch);
            boolean jumped = player.getDeltaMovement().y > 0.5;
            CursedJump.letGo(player);
            ticks(patch, PUSH + 1);
            boolean jumps = player.getDeltaMovement().y > 0.5;
            if (!goesOn) {
                TestSwitch.STARTED_GO_ON.flip(player);
            }
            leave(patch);
            if (charges != goesOn || jumped == goesOn || !jumps) {
                wrong.add((goesOn ? "" : "switched off: ") + "the skill key came up: he charges on " + charges + ", has jumped " + jumped + ", jumps with the jump key " + jumps);
            }
        }
        helper.assertTrue(none, "a stun in the charge: he jumped or paid");
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** No charge without the skill key, in the air, with too little energy for the shortest one; with little energy only as much as it pays. Switched off for a tester he jumps as ever. */
    @GameTest(template = "empty")
    public static void whoCannotPayOrDoesNotStandChargesNothing(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float price = EnergySkill.CURSED_JUMP.price() * SorceryConfig.ceTuning().capacity();
        ServerPlayerPatch patch = jumper(helper, FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        SkillKey.setHeld(player, false);
        CursedJump.charge(player);
        if (!CursedJump.isCharging(patch)) {
            wrong.add("the word of the charge came just after the skill key was up, and he does not charge");
        }
        leave(patch);

        patch = jumper(helper, FightingStyle.STEP_IN);
        SkillKey.setHeld(player, false);
        StartedSkills.forget(player);
        CursedJump.charge(player);
        if (CursedJump.isCharging(patch)) {
            wrong.add("he charges without the skill key");
        }
        leave(patch);

        patch = jumper(helper, FightingStyle.STEP_IN);
        player.setOnGround(false);
        CursedJump.charge(player);
        if (CursedJump.isCharging(patch)) {
            wrong.add("he charges in the air");
        }
        leave(patch);

        patch = jumper(helper, FightingStyle.STEP_IN);
        SorceryPlayers.get(player).setCursedEnergy(price * config().cursedJumpLeastPrice.get().floatValue() * 0.9F);
        CursedJump.charge(player);
        if (CursedJump.isCharging(patch)) {
            wrong.add("he charges with too little energy");
        }
        leave(patch);

        patch = jumper(helper, FightingStyle.STEP_IN);
        SorceryPlayers.get(player).setCursedEnergy(price * 0.7F);
        CursedJump.charge(player);
        ticks(patch, fullCharge() + 5);
        CursedJump.letGo(player);
        ticks(patch, PUSH);
        double share = CursedJumpRules.payable(0.7, config().cursedJumpLeastPrice.get());
        double due = CursedJumpRules.speedFor(CursedJumpRules.height(share, config().cursedJumpLowestBlocks.get(), config().cursedJumpHighestBlocks.get()));
        if (Math.abs(player.getDeltaMovement().y - due) > CLOSE || energy(player) > CLOSE) {
            wrong.add("with 0.7 of the price he goes up with " + player.getDeltaMovement().y + " in place of " + due + ", and " + energy(player) + " is left");
        }
        leave(patch);

        patch = jumper(helper, FightingStyle.STEP_IN);
        TestSwitch.CURSED_JUMP.flip(player);
        CursedJump.charge(player);
        if (CursedJump.isCharging(patch) || !(player.getDeltaMovement().y > 0.3) || player.getDeltaMovement().y > 0.5) {
            wrong.add("switched off he charges, or has no plain jump: " + player.getDeltaMovement().y);
        }
        TestSwitch.CURSED_JUMP.flip(player);
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whoever runs off an edge jumps there at once: held back, the jump would come in the air and be none. On the floor and where he only stands the key waits as ever. */
    @GameTest(template = "empty")
    public static void atAnEdgeTheKeyDoesNotWait(GameTestHelper helper) {
        ServerPlayerPatch patch = jumper(helper, FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        // High above the place of the others: some of them keep a whole floor there for many ticks.
        player.setPos(SpecialMoveGameTests.FIELD.add(0.0, ABOVE_THE_OTHERS, 0.0));
        BlockPos floor = player.blockPosition().below();
        BlockState before = helper.getLevel().getBlockState(floor);
        helper.getLevel().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        boolean stands = CursedJump.isAtAnEdge(player);
        player.setDeltaMovement(0.1, 0.0, 0.0);
        boolean onTheFloor = CursedJump.isAtAnEdge(player);
        player.setDeltaMovement(0.5, 0.0, 0.0);
        boolean offIt = CursedJump.isAtAnEdge(player);
        helper.getLevel().setBlockAndUpdate(floor, before);
        leave(patch);
        helper.assertTrue(!stands && !onTheFloor && offIt, "at an edge: as he stands " + stands + ", with a step that stays on the block " + onTheFloor + ", with one that leaves it " + offIt);
        helper.succeed();
    }

    /** He has left the ground with a full charge. */
    static ServerPlayerPatch highUp(GameTestHelper helper) {
        ServerPlayerPatch patch = jumper(helper, FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        CursedJump.charge(player);
        ticks(patch, fullCharge() + 1);
        CursedJump.letGo(player);
        ticks(patch, PUSH);
        player.setOnGround(false);
        ticks(patch, 2);
        return patch;
    }

    /** What is left of a fall. @param below blocks he lands below the place he jumped from */
    static double counts(ServerPlayer player, double fallen, double below) {
        double stood = player.getY();
        player.setPos(player.getX(), stood - below, player.getZ());
        double left = NeoForge.EVENT_BUS.post(new LivingFallEvent(player, (float) fallen, 1.0F)).getDistance();
        player.setPos(player.getX(), stood, player.getZ());
        return left;
    }

    /** The height of his own jump does not hurt, also when he strikes in the air. What he falls below his place counts, and what something else has thrown him up. */
    @GameTest(template = "empty")
    public static void onlyTheFallBelowHisPlaceHurts(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double up = config().cursedJumpHighestBlocks.get();
        ServerPlayerPatch patch = highUp(helper);
        ServerPlayer player = patch.getOriginal();
        double[][] falls = {{up, 0.0, 0.0}, {up - 2.0, -2.0, 0.0}, {up + 5.0, 5.0, 5.0}, {up + 3.0, 0.0, 3.0}, {up - 1.0, 1.0, 1.0}};
        for (double[] fall : falls) {
            double left = counts(player, fall[0], fall[1]);
            if (Math.abs(left - fall[2]) > CLOSE) {
                wrong.add("a fall of " + fall[0] + " blocks to " + fall[1] + " below his place counts as " + left + " in place of " + fall[2]);
            }
        }
        patch.playAnimationInstantly(Animations.FIST_AIR_SLASH);
        ticks(patch, 3);
        if (CursedJump.isInTheAir(patch) || counts(player, up, 0.0) > CLOSE) {
            wrong.add("he strikes in the air, and the height of his jump hurts");
        }
        TestSwitch.SOFT_LANDING.flip(player);
        if (Math.abs(counts(player, up, 0.0) - up) > CLOSE) {
            wrong.add("switched off, and the height of his jump does not hurt");
        }
        TestSwitch.SOFT_LANDING.flip(player);
        player.setOnGround(true);
        ticks(patch, 40);
        if (Math.abs(counts(player, up, 0.0) - up) > CLOSE) {
            wrong.add("he has stood for two seconds, and a new fall does not hurt");
        }
        leave(patch);
        if (Math.abs(counts(player, up, 0.0) - up) > CLOSE) {
            wrong.add("without a cursed jump a fall does not hurt");
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
