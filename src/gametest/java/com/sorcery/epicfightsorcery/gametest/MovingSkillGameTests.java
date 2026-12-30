package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.HeavyGround;
import com.sorcery.epicfightsorcery.energy.skills.LivingBomb;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.energy.skills.SkyHang;
import com.sorcery.epicfightsorcery.energy.skills.SurfaceStride;
import com.sorcery.epicfightsorcery.energy.skills.WallVault;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The skills of cursed energy for the ground, the walls and the air: Surface stride, Wall vault, Sky hang, Heavy ground and Living bomb. Every test is over
 * within its tick and takes its blocks away again, so none stands in the way of another.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MovingSkillGameTests {

    private static final double NEAR = 0.001;
    /** Without news to the blocks beside it: a source of water would begin to flow. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** From the press until the sole meets the wall. */
    private static final int A_KICK = 6;

    private MovingSkillGameTests() {
    }

    /** A Sorcerer with a full bar and no Focus who has the skill and holds the skill key. */
    private static ServerPlayerPatch tries(GameTestHelper helper, EnergySkill skill) {
        ServerPlayerPatch patch = CursedJumpGameTests.jumper(helper, FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        forgets(player);
        player.setPos(SpecialMoveGameTests.FIELD);
        player.fallDistance = 0.0F;
        SorceryPlayers.get(player).setFocus(0.0F);
        EnergySkillGameTests.tries(player, skill);
        return patch;
    }

    private static void forgets(ServerPlayer player) {
        player.removeData(SorceryAttachments.STRIDES);
        player.removeData(SorceryAttachments.WALL_VAULT);
        player.removeData(SorceryAttachments.HEAVY_GROUND);
        player.removeData(SorceryAttachments.SKY_HANGS);
        player.removeAllEffects();
        player.setSprinting(false);
        OncePerSwing.swingOver(player);
    }

    private static void leave(ServerPlayerPatch patch, EnergySkill skill) {
        ServerPlayer player = patch.getOriginal();
        forgets(player);
        player.setPos(SpecialMoveGameTests.FIELD);
        SorceryPlayers.get(player).setFocus(0.0F);
        if (skill.isOnFor(player)) {
            skill.turn(player);
        }
        CursedJumpGameTests.leave(patch);
    }

    private static float energy(ServerPlayerPatch patch) {
        return CursedJumpGameTests.energy(patch.getOriginal());
    }

    private static void put(GameTestHelper helper, BlockPos pos, Block block) {
        helper.getLevel().setBlock(pos, block.defaultBlockState(), QUIETLY);
    }

    /** How far over the bottom of the block under him he comes to stand. 0 = he went through it. */
    private static double standsAt(Entity body, BlockPos under) {
        body.setPos(SpecialMoveGameTests.FIELD.x, under.getY() + 1.2, SpecialMoveGameTests.FIELD.z);
        body.setDeltaMovement(Vec3.ZERO);
        body.move(MoverType.SELF, new Vec3(0.0, -1.2, 0.0));
        return body.getY() - under.getY();
    }

    /** Sprinting with the skill key, water is a floor for him and for nobody else, and it costs a little each tick. */
    @GameTest(template = "empty")
    public static void waterCarriesWhoeverSprintsOverIt(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.SURFACE_STRIDE);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 0.0);
        BlockPos under = BlockPos.containing(SpecialMoveGameTests.FIELD).below(2);
        put(helper, under, Blocks.WATER);
        SurfaceStride.tick(player);
        double walks = standsAt(player, under);
        player.setSprinting(true);
        SurfaceStride.tick(player);
        double runs = standsAt(player, under);
        boolean carried = SurfaceStride.isCarried(player);
        double sinks = standsAt(zombie, under);
        float before = energy(patch);
        player.setSprinting(false);
        for (int tick = 0; tick < 20; tick++) {
            SurfaceStride.tick(player);
        }
        float paid = before - energy(patch);
        double stands = standsAt(player, under);
        SkillKey.setHeld(player, false);
        SurfaceStride.tick(player);
        double withoutTheKey = standsAt(player, under);
        put(helper, under, Blocks.AIR);
        zombie.discard();
        leave(patch, EnergySkill.SURFACE_STRIDE);
        helper.assertTrue(walks < NEAR && withoutTheKey < NEAR && sinks < NEAR,
            "water carries whoever walks (" + walks + "), whoever has let the key go (" + withoutTheKey + ") or a zombie (" + sinks + ")");
        helper.assertTrue(runs > 0.88 && carried && Math.abs(stands - runs) < NEAR, "he stands at " + runs + " running, " + carried + ", and at " + stands + " standing");
        helper.assertTrue(Math.abs(paid - EnergySkill.SURFACE_STRIDE.price()) < 0.01, "a second of it took " + paid);
        helper.succeed();
    }

    /** Lava carries him for one hop and lets him in then. */
    @GameTest(template = "empty")
    public static void lavaCarriesHimForAMoment(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.SURFACE_STRIDE);
        ServerPlayer player = patch.getOriginal();
        BlockPos under = BlockPos.containing(SpecialMoveGameTests.FIELD).below(2);
        put(helper, under, Blocks.LAVA);
        player.setSprinting(true);
        SurfaceStride.tick(player);
        double first = standsAt(player, under);
        long lasts = Math.round(20.0 * SorceryConfig.ENERGY_SKILLS.surfaceStrideLavaSeconds.get());
        for (int tick = 0; tick < lasts; tick++) {
            SurfaceStride.tick(player);
        }
        double then = standsAt(player, under);
        put(helper, under, Blocks.AIR);
        player.clearFire();
        leave(patch, EnergySkill.SURFACE_STRIDE);
        helper.assertTrue(first > 0.88 && then < NEAR, "at first he stands at " + first + ", after its time at " + then);
        helper.succeed();
    }

    private static void wall(GameTestHelper helper, BlockPos feet, Block block) {
        put(helper, feet.east(), block);
        put(helper, feet.east().above(), block);
    }

    /** He is in the air beside a wall. */
    private static boolean kicks(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        player.setDeltaMovement(Vec3.ZERO);
        boolean comes = WallVault.push(player, Vec3.ZERO);
        CursedJumpGameTests.ticks(patch, A_KICK);
        return comes;
    }

    private static void inTheAir(ServerPlayerPatch patch) {
        patch.getOriginal().jumpFromGround();
        patch.getOriginal().setOnGround(false);
        CursedJumpGameTests.ticks(patch, 3);
    }

    /** The kick goes up and away from the wall and is paid once. The same wall is none for the next one, until he has stood on the ground. */
    @GameTest(template = "empty")
    public static void aWallThrowsHimUpAndAway(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.WALL_VAULT);
        ServerPlayer player = patch.getOriginal();
        inTheAir(patch);
        boolean withoutAWall = kicks(patch);
        BlockPos feet = player.blockPosition();
        wall(helper, feet, Blocks.STONE);
        float before = energy(patch);
        boolean comes = kicks(patch);
        Vec3 goes = player.getDeltaMovement();
        float paid = before - energy(patch);
        boolean again = kicks(patch);
        player.setOnGround(true);
        WallVault.look(player);
        CursedJumpGameTests.ticks(patch, 1);
        inTheAir(patch);
        boolean afterTheGround = kicks(patch);
        wall(helper, feet, Blocks.AIR);
        leave(patch, EnergySkill.WALL_VAULT);
        helper.assertTrue(!withoutAWall && comes && !again && afterTheGround,
            "without a wall " + withoutAWall + ", beside it " + comes + ", the same once more " + again + ", after the ground " + afterTheGround);
        helper.assertTrue(goes.y > 0.3 && goes.x < -0.1 && Math.abs(goes.z) < 0.05, "off a wall in the east he goes " + goes);
        helper.assertTrue(Math.abs(paid - EnergySkill.WALL_VAULT.price()) < NEAR, "it took " + paid);
        helper.succeed();
    }

    /** With an enemy in his way he goes faster, to come down behind him, and his first blow throws one to the ground. */
    @GameTest(template = "empty")
    public static void overAnEnemyAndTheFirstBlowThrowsHimDown(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.WALL_VAULT);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, -2.5, 0.0);
        Mob second = DefenseGameTests.toughZombie(helper, 2.0);
        inTheAir(patch);
        BlockPos feet = player.blockPosition();
        wall(helper, feet, Blocks.STONE);
        WallVault.strikes(player, zombie);
        boolean tooEarly = Stuns.isKnockedDown(zombie);
        kicks(patch);
        double away = -player.getDeltaMovement().x;
        WallVault.strikes(player, zombie);
        WallVault.strikes(player, second);
        boolean falls = Stuns.isKnockedDown(zombie);
        boolean both = Stuns.isKnockedDown(second);
        wall(helper, feet, Blocks.AIR);
        zombie.discard();
        second.discard();
        leave(patch, EnergySkill.WALL_VAULT);
        helper.assertTrue(away > SorceryConfig.ENERGY_SKILLS.wallVaultAhead.get() + 0.01, "over an enemy he goes " + away + ", no faster than without one");
        helper.assertTrue(!tooEarly && falls && !both, "thrown down before the kick " + tooEarly + ", by the first blow " + falls + ", by the second " + both);
        helper.succeed();
    }

    private static double weight(LivingEntity body) {
        return body.getAttributeValue(Attributes.GRAVITY);
    }

    /** A blow in the air holds both up and is paid once however many it meets; whoever stands is not lifted, and the ground ends it. */
    @GameTest(template = "empty")
    public static void aBlowInTheAirTakesTheirWeight(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.SKY_HANG);
        ServerPlayer player = patch.getOriginal();
        Mob thrownUp = DefenseGameTests.toughZombie(helper, 1.0);
        Mob stands = DefenseGameTests.toughZombie(helper, 1.5);
        thrownUp.setOnGround(false);
        stands.setOnGround(true);
        SkyHang.strikes(player, thrownUp);
        boolean onTheGround = player.hasEffect(SorceryEffects.SKY_HANG);
        player.setOnGround(false);
        player.setDeltaMovement(0.0, -0.4, 0.0);
        float before = energy(patch);
        SkyHang.strikes(player, thrownUp);
        SkyHang.strikes(player, stands);
        float paid = before - energy(patch);
        double his = weight(player);
        double theirs = weight(thrownUp);
        boolean lifted = stands.hasEffect(SorceryEffects.SKY_HANG);
        double falls = player.getDeltaMovement().y;
        int most = (int) Math.round(SorceryConfig.ENERGY_SKILLS.skyHangMost.get());
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        for (int blow = 1; blow <= most; blow++) {
            OncePerSwing.swingOver(player);
            OncePerSwing.aTickPasses(player);
            SkyHang.strikes(player, thrownUp);
        }
        int came = player.getData(SorceryAttachments.SKY_HANGS);
        player.setOnGround(true);
        SkyHang.look(player);
        double onHisFeet = weight(player);
        boolean counted = player.hasData(SorceryAttachments.SKY_HANGS);
        thrownUp.discard();
        stands.discard();
        leave(patch, EnergySkill.SKY_HANG);
        helper.assertTrue(!onTheGround && !lifted, "it came from the ground " + onTheGround + ", or lifted one who stands " + lifted);
        helper.assertTrue(his == 0.0 && theirs == 0.0 && falls == 0.0, "his weight is " + his + ", the enemy's " + theirs + ", he falls by " + falls);
        helper.assertTrue(Math.abs(paid - EnergySkill.SKY_HANG.price()) < NEAR, "one blow on two took " + paid);
        helper.assertTrue(came == most && onHisFeet > 0.0 && !counted, came + " came before he landed, then he weighs " + onHisFeet + " and it is counted on: " + counted);
        helper.succeed();
    }

    private static void fallsFrom(ServerPlayer player, double height) {
        player.setPos(SpecialMoveGameTests.FIELD.add(0.0, height, 0.0));
        player.setOnGround(false);
        HeavyGround.tick(player);
        player.setPos(SpecialMoveGameTests.FIELD);
        player.setOnGround(true);
        HeavyGround.tick(player);
    }

    /** He lands from high enough: whoever stands near walks slower and does not leap. A plain hop does nothing. */
    @GameTest(template = "empty")
    public static void theGroundHeLandsOnHoldsThem(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.HEAVY_GROUND);
        ServerPlayer player = patch.getOriginal();
        double least = SorceryConfig.ENERGY_SKILLS.heavyGroundFall.get();
        Mob spider = DefenseGameTests.toughMob(helper, EntityType.SPIDER, 0.0, 1.5);
        Mob far = DefenseGameTests.toughZombie(helper, SorceryConfig.ENERGY_SKILLS.heavyGroundReach.get() + 1.0);
        double speed = spider.getAttributeValue(Attributes.MOVEMENT_SPEED);
        fallsFrom(player, least - 0.2);
        boolean aHop = spider.hasEffect(SorceryEffects.HEAVY_GROUND);
        float before = energy(patch);
        fallsFrom(player, least + 0.2);
        float paid = before - energy(patch);
        double slower = spider.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed;
        double jumps = spider.getAttributeValue(Attributes.JUMP_STRENGTH);
        spider.setOnGround(false);
        spider.setDeltaMovement(0.0, 0.4, 0.4);
        HeavyGround.tick(player);
        Vec3 leaps = spider.getDeltaMovement();
        boolean reachesFar = far.hasEffect(SorceryEffects.HEAVY_GROUND);
        spider.discard();
        far.discard();
        leave(patch, EnergySkill.HEAVY_GROUND);
        helper.assertTrue(!aHop && !reachesFar, "it came after a hop " + aHop + ", or reaches too far " + reachesFar);
        helper.assertTrue(Math.abs(slower - 1.0 + SorceryConfig.ENERGY_SKILLS.heavyGroundSlower.get()) < NEAR && jumps == 0.0 && leaps.equals(Vec3.ZERO),
            "the spider keeps " + slower + " of its speed, jumps with " + jumps + " and leaps " + leaps);
        helper.assertTrue(Math.abs(paid - EnergySkill.HEAVY_GROUND.price()) < NEAR, "it took " + paid);
        helper.succeed();
    }

    /** The second impact in one who flies makes those round him stagger, unhurt. In one who stands, or with nobody near, it is the plain one and costs nothing. */
    @GameTest(template = "empty")
    public static void theSecondImpactBurstsOutOfWhoeverFlies(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.LIVING_BOMB);
        ServerPlayer player = patch.getOriginal();
        Mob target = DefenseGameTests.toughZombie(helper, 1.5);
        target.setOnGround(true);
        boolean standing = LivingBomb.isThrown(target);
        target.setDeltaMovement(0.0, 0.0, SorceryConfig.ENERGY_SKILLS.livingBombSpeed.get() / 20.0 + 0.01);
        boolean pushed = LivingBomb.isThrown(target);
        float before = energy(patch);
        int alone = LivingBomb.bursts(player, target);
        float paidAlone = before - energy(patch);

        Mob near = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 1.0, 2.0);
        near.setOnGround(true);
        SorceryPlayers.get(player).setFocus(1.0F);
        FocusCharge.spendOnHit(player, target, ItemStack.EMPTY);
        DivergentFist.landed(player, target, 1.0F);
        target.setDeltaMovement(0.0, 0.0, 0.5);
        before = energy(patch);
        int came = DivergentFist.runDue(player, player.level().getGameTime() + 20);
        float paid = before - energy(patch);
        boolean unhurt = near.getHealth() == near.getMaxHealth();
        boolean hurtsTheTarget = target.getHealth() < target.getMaxHealth();
        target.discard();
        near.discard();
        leave(patch, EnergySkill.LIVING_BOMB);
        helper.assertTrue(!standing && pushed, "one who stands is thrown: " + standing + ", one who slides: " + pushed);
        helper.assertTrue(alone == 0 && paidAlone == 0.0F, "with nobody near " + alone + " stagger for " + paidAlone);
        helper.assertTrue(came == 1 && hurtsTheTarget && unhurt && Math.abs(paid - EnergySkill.LIVING_BOMB.price()) < NEAR,
            came + " second impacts came, its target is hurt " + hurtsTheTarget + ", the other unhurt " + unhurt + ", and it took " + paid);
        helper.succeed();
    }
}
