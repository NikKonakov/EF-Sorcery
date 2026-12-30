package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.CLOSE;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.PUSH;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.energy;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.fullCharge;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.jumper;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.leave;
import static com.sorcery.epicfightsorcery.gametest.CursedJumpGameTests.ticks;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.EnergySkillsConfig;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.JumpShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpRules;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.JumpAtEnemy;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the cursed jump at an enemy who stands higher ({@code energy/skills/JumpAtEnemy}): whom he means, the way he is sent, and the one blow at its end. Nobody
 * moves a stand-in player, so for the blow he is put to where the way ends. The way itself is measured in {@code JumpAtEnemyRulesTest}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "jumpatenemygametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class JumpAtEnemyGameTests {
    private JumpAtEnemyGameTests() {}

    private static final double AWAY = 4.0;
    private static final double HIGHER = 3.0;
    /** Longer than any flight. */
    private static final int A_FLIGHT = 40;
    /** In front of him, where the fist reaches. */
    private static final double IN_FRONT = 1.1;

    private static EnergySkillsConfig config() {
        return SorceryConfig.ENERGY_SKILLS;
    }

    private static Mob above(GameTestHelper helper, ServerPlayer player, double away, double higher) {
        Mob zombie = DefenseGameTests.toughZombie(helper, away);
        zombie.setNoGravity(true);
        zombie.setPos(zombie.position().add(0.0, higher, 0.0));
        looksAt(player, zombie, 0.0F);
        return zombie;
    }

    private static void looksAt(ServerPlayer player, LivingEntity other, float beside) {
        Vec3 to = other.getBoundingBox().getCenter().subtract(player.getEyePosition());
        player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
        player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)) + beside);
        player.setYHeadRot(player.getYRot());
    }

    private static int aimsAt(ServerPlayer player) {
        return CursedJump.shown(player).aimsAt();
    }

    private static void done(ServerPlayerPatch patch, Mob enemy) {
        enemy.discard();
        patch.getOriginal().setXRot(0.0F);
        patch.getOriginal().setYRot(0.0F);
        patch.getOriginal().setYHeadRot(0.0F);
        leave(patch);
    }

    /** Every style: he means the enemy above him, flies at him for the price of that jump, has no pushes on the way, and hits him once for one plain punch without touching the Focus. */
    @GameTest(template = "empty")
    public static void heFliesAtTheEnemyAboveAndStrikesOnce(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = jumper(helper, style);
            ServerPlayer player = patch.getOriginal();
            Mob enemy = above(helper, player, AWAY, HIGHER);
            Vec3 from = player.position();
            SorceryPlayers.get(player).setFocus(0.5F);
            CursedJump.charge(player);
            ticks(patch, fullCharge() + 1);
            boolean means = aimsAt(player) == enemy.getId() && SpecialMoveGameTests.plays(patch, SorceryBodyClips.JUMP_CHARGE_AIMED) && CursedJump.isCharging(patch);
            CursedJump.letGo(player);
            float paid = SorceryConfig.ceTuning().capacity() - energy(player);
            ticks(patch, PUSH);
            Vec3 goes = player.getDeltaMovement();
            boolean flies = SpecialMoveGameTests.plays(patch, SorceryBodyClips.JUMP_AT_ENEMY) && goes.z > 0.1 && Math.abs(goes.x) < CLOSE
                && goes.y >= CursedJumpRules.speedFor(HIGHER) && goes.y <= CursedJumpRules.speedFor(config().cursedJumpHighestBlocks.get()) + CLOSE;
            player.setOnGround(false);
            ticks(patch, 2);
            int pushes = CursedJump.shown(player).pushesLeft();
            player.setPos(enemy.position().subtract(0.0, 0.0, IN_FRONT));
            float health = enemy.getHealth();
            boolean strikes = false;
            for (int tick = 0; tick < A_FLIGHT && enemy.getHealth() == health; tick++) {
                ticks(patch, 1);
                strikes |= SpecialMoveGameTests.plays(patch, SorceryBodyClips.JUMP_AT_ENEMY_BLOW);
            }
            float hurt = health - enemy.getHealth();
            ticks(patch, A_FLIGHT);
            float again = health - hurt - enemy.getHealth();
            float punch = SorceryConfig.BALANCE.plainPunch(style, SorceryPlayers.get(player).getStyleStep());
            if (!means || Math.abs(paid - EnergySkill.CURSED_JUMP.price()) > CLOSE || !flies || pushes != 0 || !strikes || !(hurt > 0.5F * punch)
                    || hurt > punch + CLOSE || again != 0.0F || SorceryPlayers.get(player).getFocus() != 0.5F || aimsAt(player) != JumpShown.NOBODY) {
                wrong.add(style.id() + ": means him " + means + ", paid " + paid + ", flies " + flies + " with " + goes + ", pushes " + pushes + ", strikes " + strikes + ", hurt " + hurt + " of " + punch
                    + ", again " + again + ", Focus " + SorceryPlayers.get(player).getFocus() + ", still aims at " + aimsAt(player));
            }
            player.setPos(from);
            done(patch, enemy);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The flight of an earlier jump must not make the blow come while he still stands on the ground. */
    @GameTest(template = "empty")
    public static void anEarlierJumpDoesNotBringTheBlowForward(GameTestHelper helper) {
        ServerPlayerPatch patch = jumper(helper, FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        CursedJump.charge(player);
        ticks(patch, fullCharge() + 1);
        CursedJump.letGo(player);
        ticks(patch, PUSH);
        player.setOnGround(false);
        ticks(patch, A_FLIGHT);
        player.setOnGround(true);
        ticks(patch, A_FLIGHT);
        player.setDeltaMovement(Vec3.ZERO);
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        Mob enemy = above(helper, player, AWAY, HIGHER);
        CursedJump.charge(player);
        ticks(patch, fullCharge() + 1);
        boolean means = aimsAt(player) == enemy.getId();
        CursedJump.letGo(player);
        ticks(patch, PUSH);
        boolean flies = SpecialMoveGameTests.plays(patch, SorceryBodyClips.JUMP_AT_ENEMY) && player.getDeltaMovement().y >= CursedJumpRules.speedFor(HIGHER);
        Vec3 goes = player.getDeltaMovement();
        done(patch, enemy);
        helper.assertTrue(means && flies, "means him " + means + ", flies at him " + flies + " with " + goes);
        helper.succeed();
    }

    private static void expect(List<String> wrong, String what, ServerPlayer player, double highest, Mob enemy, boolean meant) {
        if (JumpAtEnemy.whom(player, highest, JumpShown.NOBODY).filter(other -> other == enemy).isPresent() != meant) {
            wrong.add(what + (meant ? ": he is not meant" : ": he is meant"));
        }
    }

    /** Only an enemy above, near, in sight, at the crosshair, not higher than this charge goes, and with a free way to him. */
    @GameTest(template = "empty")
    public static void nobodyElseIsMeant(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double highest = config().cursedJumpHighestBlocks.get();
        ServerPlayerPatch patch = jumper(helper, FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        Mob enemy = above(helper, player, AWAY, HIGHER);
        expect(wrong, "three blocks up", player, highest, enemy, true);
        expect(wrong, "with a charge that goes less high", player, HIGHER - 0.5, enemy, false);
        looksAt(player, enemy, (float) (config().jumpAtEnemyDegrees.get() + 6.0));
        expect(wrong, "beside the crosshair", player, highest, enemy, false);
        looksAt(player, enemy, 0.0F);
        TestSwitch.JUMP_AT_ENEMY.flip(player);
        expect(wrong, "switched off", player, highest, enemy, false);
        TestSwitch.JUMP_AT_ENEMY.flip(player);
        BlockPos overHisHead = BlockPos.containing(player.position()).above(3);
        helper.getLevel().setBlockAndUpdate(overHisHead, Blocks.GLASS.defaultBlockState());
        expect(wrong, "with glass over his own head", player, highest, enemy, false);
        helper.getLevel().setBlockAndUpdate(overHisHead, Blocks.AIR.defaultBlockState());
        BlockPos between = BlockPos.containing(player.getEyePosition().lerp(enemy.getEyePosition(), 0.5));
        helper.getLevel().setBlockAndUpdate(between, Blocks.STONE.defaultBlockState());
        expect(wrong, "behind a block", player, highest, enemy, false);
        helper.getLevel().setBlockAndUpdate(between, Blocks.AIR.defaultBlockState());
        enemy.discard();
        enemy = above(helper, player, AWAY, 0.5);
        expect(wrong, "half a block up", player, highest, enemy, false);
        enemy.discard();
        enemy = above(helper, player, config().jumpAtEnemyBlocks.get() + 1.0, HIGHER);
        expect(wrong, "too far away", player, highest, enemy, false);
        enemy.discard();
        enemy = above(helper, player, AWAY, HIGHER);
        expect(wrong, "at the end, as in the beginning", player, highest, enemy, true);
        done(patch, enemy);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** He looks away while he charges: his hand comes down, the charge goes on, and the jump only takes him up. */
    @GameTest(template = "empty")
    public static void whoeverLooksAwayOnlyJumps(GameTestHelper helper) {
        ServerPlayerPatch patch = jumper(helper, FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        Mob enemy = above(helper, player, AWAY, HIGHER);
        CursedJump.charge(player);
        ticks(patch, fullCharge() - 2);
        boolean meant = aimsAt(player) == enemy.getId();
        looksAt(player, enemy, 60.0F);
        ticks(patch, 4);
        boolean goesOn = CursedJump.isCharging(patch) && SpecialMoveGameTests.plays(patch, SorceryBodyClips.JUMP_CHARGE_ON) && aimsAt(player) == JumpShown.NOBODY
            && CursedJump.shown(player).chargedBefore() > 0.0F;
        CursedJump.letGo(player);
        ticks(patch, PUSH);
        double up = player.getDeltaMovement().y;
        boolean jumps = SpecialMoveGameTests.plays(patch, SorceryBodyClips.JUMP) && Math.abs(up - CursedJumpRules.speedFor(config().cursedJumpHighestBlocks.get())) < CLOSE;
        done(patch, enemy);
        helper.assertTrue(meant && goesOn && jumps, "meant " + meant + ", goes on with the charge " + goesOn + ", jumps up " + jumps + " with " + up);
        helper.succeed();
    }

    /** A shield stops the blow. */
    @GameTest(template = "empty")
    public static void aGuardStopsTheBlow(GameTestHelper helper) {
        ServerPlayerPatch patch = jumper(helper, FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        Mob enemy = above(helper, player, IN_FRONT, 0.0);
        boolean open = enemy.hurt(JumpAtEnemy.source(player), 1.0F);
        enemy.invulnerableTime = 0;
        enemy.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        enemy.startUsingItem(InteractionHand.OFF_HAND);
        Vec3 place = enemy.position();
        // A shield protects from the sixth tick on.
        for (int tick = 0; tick < 6; tick++) {
            enemy.tick();
        }
        enemy.setPos(place);
        enemy.setYRot(180.0F);
        enemy.setYHeadRot(180.0F);
        boolean blocks = enemy.isBlocking();
        float health = enemy.getHealth();
        enemy.hurt(JumpAtEnemy.source(player), 1.0F);
        float hurt = health - enemy.getHealth();
        done(patch, enemy);
        helper.assertTrue(open && blocks && hurt == 0.0F, "without a shield it hurts " + open + ", he blocks " + blocks + ", through the shield " + hurt);
        helper.succeed();
    }
}
