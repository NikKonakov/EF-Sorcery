package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.EnergySkillsConfig;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.CursedJump;
import com.sorcery.epicfightsorcery.energy.CursedJumpRules;
import com.sorcery.epicfightsorcery.energy.EnergySkill;
import com.sorcery.epicfightsorcery.energy.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the cursed jump ({@code energy/CursedJump}): what a charge costs and how fast it sends him up, and what ends it. A stand-in player does not tick, so each
 * tick is done by hand, and nobody moves him: the speed the server gives him is what is measured. The jump key itself is on the client ({@code CursedJumpRulesTest}).
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "cursedjumpgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class CursedJumpGameTests {
    private CursedJumpGameTests() {}

    private static final double CLOSE = 0.01;
    /** The push of the legs, with the ticks in which the body goes from one clip into the other. */
    private static final int PUSH = 8;

    private static EnergySkillsConfig config() {
        return SorceryConfig.ENERGY_SKILLS;
    }

    /** Somebody who stands with a full bar and the skill key down. */
    private static ServerPlayerPatch jumper(GameTestHelper helper, FightingStyle style) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_cursed_jump", style);
        ServerPlayer player = patch.getOriginal();
        player.removeData(SorceryAttachments.CURSED_JUMP);
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = false;
        player.setOnGround(true);
        SkillKey.setHeld(player, true);
        return patch;
    }

    private static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        SkillKey.setHeld(player, false);
        player.removeData(SorceryAttachments.CURSED_JUMP);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = false;
        DefenseGameTests.leave(patch);
    }

    private static void ticks(ServerPlayerPatch patch, int count) {
        for (int tick = 0; tick < count; tick++) {
            patch.preTick();
            CursedJump.tick(patch.getOriginal());
        }
    }

    private static int fullCharge() {
        return (int) Math.round(config().cursedJumpFullSeconds.get() * 20.0);
    }

    private static float energy(ServerPlayer player) {
        return SorceryPlayers.get(player).getCursedEnergy();
    }

    /** Every style: he stands while he charges, a full charge takes the whole price and the full height, a short one less of both, and on the ground again he lands. */
    @GameTest(template = "empty")
    public static void theLongerHeChargesTheHigherAndTheDearerTheJump(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.CURSED_JUMP.price() * full;
        double least = config().cursedJumpLeastPrice.get();
        for (FightingStyle style : FightingStyle.values()) {
            for (int charge : new int[] {1, fullCharge() + 10}) {
                ServerPlayerPatch patch = jumper(helper, style);
                ServerPlayer player = patch.getOriginal();
                CursedJump.charge(player);
                ticks(patch, charge);
                boolean stands = CursedJump.isCharging(patch) && patch.getEntityState().inaction() && patch.getEntityState().movementLocked();
                float paidBefore = full - energy(player);
                CursedJump.letGo(player);
                double share = Math.min(1.0, (double) charge / fullCharge());
                float paid = full - energy(player);
                ticks(patch, PUSH);
                double up = player.getDeltaMovement().y;
                double ahead = player.getDeltaMovement().horizontalDistance();
                boolean told = player.hurtMarked;
                boolean free = CursedJump.isInTheAir(patch) && !patch.getEntityState().inaction() && !patch.getEntityState().movementLocked();
                double due = CursedJumpRules.speedFor(CursedJumpRules.height(share, config().cursedJumpShortHeight.get(), config().cursedJumpHeight.get()));
                player.setOnGround(false);
                ticks(patch, 3);
                boolean flies = CursedJump.isInTheAir(patch);
                player.setOnGround(true);
                ticks(patch, 1);
                boolean lands = SpecialMoveGameTests.plays(patch, SorceryBodyClips.JUMP_LAND);
                if (!stands || paidBefore != 0.0F || Math.abs(paid - price * CursedJumpRules.priceTimes(share, least)) > CLOSE || Math.abs(up - due) > CLOSE
                        || Math.abs(ahead - config().cursedJumpAhead.get()) > CLOSE || !told || !free || !flies || !lands) {
                    wrong.add(style.id() + ", " + charge + " ticks: stands " + stands + ", paid before the jump " + paidBefore + ", paid " + paid + " of " + price + ", up " + up + " in place of " + due
                        + ", ahead " + ahead + ", his client is told " + told + ", free in the air " + free + ", still flies " + flies + ", lands " + lands);
                }
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A stun ends the charge for nothing, and the key that comes up later makes no jump. The skill key that comes up is a jump too. */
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

        patch = jumper(helper, FightingStyle.STEP_IN);
        CursedJump.charge(player);
        ticks(patch, 10);
        SkillKey.setHeld(player, false);
        ticks(patch, PUSH + 1);
        boolean jumps = player.getDeltaMovement().y > 0.5;
        leave(patch);
        helper.assertTrue(none, "a stun in the charge: he jumped or paid");
        helper.assertTrue(jumps, "the skill key came up in the charge, and he did not jump");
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
        double due = CursedJumpRules.speedFor(CursedJumpRules.height(share, config().cursedJumpShortHeight.get(), config().cursedJumpHeight.get()));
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
}
