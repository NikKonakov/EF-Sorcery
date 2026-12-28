package com.sorcery.epicfightsorcery.combat;

import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.sound.LaterSound;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.api.utils.LevelUtil;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPCreateTerrainFracture;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.level.block.FractureBlockState;

/**
 * A blow that spreads over the floor: whom it reaches, the cracks one sees, and one hit without a limb.
 * The one place for it; its users say how big it is and what it does: the Powerhouse's blow on the ground and his
 * elbow drop ({@code special/SpecialAims}), the wave he tears out of the ground ({@code special/GroundWave}),
 * the last hit of his ground combo and his attack in the air ({@code fist/HitSplash}).
 * And the crack under a foot that pushes off ({@link #crackUnderAFoot}), which touches nobody.
 * <p>
 * Server only, except {@link #nearestBlocks}.
 */
public final class FloorWave {
    private FloorWave() {}

    /** It runs along the floor: nobody this much higher or lower feels it. */
    private static final double HEIGHT = 1.5;
    /** Blocks from which on stones fly out of the cracks, and they sound big. */
    private static final double BIG = 1.5;
    /** How loud the stone is under a foot; 1 = as under a blow. */
    private static final float UNDER_A_FOOT = 0.7F;
    /** Blocks above its middle from which a wave "sees" whom it can reach, so that a low step does not stop it. */
    private static final double LOOKS_FROM = 1.0;

    /**
     * Everybody the wave touches whom he may hurt at all ({@link BlowTargets#mayHurt}), the nearest first: at most {@code radius} blocks from the
     * middle to the edge of the body, near the floor, and in the player's sight, so not behind a wall.
     */
    public static List<LivingEntity> touched(ServerPlayer player, Vec3 middle, double radius) {
        return touched(player, middle, radius, other -> BlowTargets.mayHurt(player, other) && player.hasLineOfSight(other));
    }

    /** The same for a wave that runs on without the player: a wall stops it, but it does not matter where he is by now. */
    public static List<LivingEntity> touchedFromTheMiddle(ServerPlayer player, Vec3 middle, double radius) {
        Vec3 from = middle.add(0.0, LOOKS_FROM, 0.0);
        return touched(player, middle, radius, other -> BlowTargets.mayHurt(player, other) && player.level().clip(new ClipContext(from, other.getEyePosition(),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS);
    }

    private static List<LivingEntity> touched(ServerPlayer player, Vec3 middle, double radius, Predicate<LivingEntity> reaches) {
        // Two blocks more on each side: the box is asked for the edge of a wide body, the rule for its middle.
        double box = (radius + 2.0) * 2.0;
        List<LivingEntity> near = player.level().getEntitiesOfClass(LivingEntity.class,
            AABB.ofSize(middle, box, HEIGHT * 2.0 + 2.0, box), other -> other != player && other.isAlive()
                && isWithin(middle, other, radius) && reaches.test(other));
        near.sort(Comparator.comparingDouble(other -> other.distanceToSqr(middle)));
        return near;
    }

    /** Does the edge of this body stand within so many blocks of a place, about as high as that? */
    public static boolean isWithin(Vec3 middle, LivingEntity other, double radius) {
        return distance(middle, other) <= radius && Math.abs(other.getY() - middle.y) <= HEIGHT;
    }

    /**
     * Everybody in front of this place, enemies before everybody else and the nearest first.
     *
     * @param reach  blocks to the edge of a body
     * @param cosine how far to the side still counts as in front: the cosine of that angle
     */
    public static List<LivingEntity> inFrontOf(ServerPlayer player, Vec3 place, float yaw, double reach, double cosine) {
        return ahead(player, place, yaw, cosine, touched(player, place, reach));
    }

    /** The same with his own animals and friends, for a run that stops at whoever is too big to be pushed along. Not for a blow. */
    public static List<LivingEntity> inHisWay(ServerPlayer player, float yaw, double reach, double cosine) {
        return ahead(player, player.position(), yaw, cosine, touched(player, player.position(), reach, player::hasLineOfSight));
    }

    private static List<LivingEntity> ahead(ServerPlayer player, Vec3 place, float yaw, double cosine, List<LivingEntity> near) {
        Vec3 ahead = SpecialPaths.ahead(yaw);
        List<LivingEntity> there = new ArrayList<>(near);
        there.removeIf(other -> other.position().subtract(place).multiply(1.0, 0.0, 1.0).normalize().dot(ahead) < cosine);
        there.sort(Comparator.comparing(other -> !BlowTargets.isEnemy(player, other)));
        return there;
    }

    /** Blocks over the floor from the middle of the wave to the edge of this body; below 0 inside it. */
    public static double distance(Vec3 middle, LivingEntity other) {
        return other.position().subtract(middle).horizontalDistance() - other.getBbWidth() / 2.0;
    }

    /**
     * The floor under a place. On the server a falling player is still on his way when his own screen shows him down,
     * up to more than a block, so his height is not where the floor is.
     *
     * @param depth how far down it is looked for
     */
    public static Optional<Vec3> floorUnder(ServerPlayer player, Vec3 place, double depth) {
        BlockHitResult floor = player.level().clip(new ClipContext(place.add(0.0, 0.1, 0.0), place.subtract(0.0, depth, 0.0),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return floor.getType() == HitResult.Type.MISS ? Optional.empty() : Optional.of(floor.getLocation());
    }

    /** The block that is really there. While a floor is cracked a client has Epic Fight's stand-in in its place, which has no colour and is no whole block. */
    public static BlockState blockAt(Level level, BlockPos place) {
        BlockState state = level.getBlockState(place);
        BlockState real = state instanceof FractureBlockState broken ? broken.getOriginalBlockState(place) : state;
        return real == null ? state : real;
    }

    /**
     * Shows Epic Fight's cracks in the floor, with the mod's own sound of stone instead of its slam. Below a radius of
     * {@link #BIG} no stones fly. Epic Fight's own cloud over a big one is left out: its smoke covers the fight for a second
     * ({@code client/fx/FlyingStones}). The cracks are only drawn on the clients, no block changes: Epic Fight's own
     * server method would also break every torch, flower and crop within the radius, so only its message
     * to the clients is used here.
     *
     * @param middle a place on the floor
     * @param radius a small one is drawn as 1 block: Epic Fight's client fails below that
     * @return false, and nothing is shown, when there is no solid block under the middle
     */
    public static boolean crack(ServerPlayer player, Vec3 middle, double radius) {
        return crack(player, middle, radius, 0);
    }

    /** The same under a blow that would cover the stone. @param soundLater ticks after which the stone is heard */
    public static boolean crack(ServerPlayer player, Vec3 middle, double radius, int soundLater) {
        ServerLevel level = player.serverLevel();
        // The point has to lie inside the block that cracks, so a little below the floor.
        Vec3 inTheFloor = middle.subtract(0.0, 0.5, 0.0);
        BlockPos block = BlockPos.containing(inTheFloor);
        if (!isSolid(level, block)) {
            return false;
        }
        if (radius >= BIG) {
            SpecialFx.floorBursts(player, inTheFloor, radius);
        }
        EpicFightNetworkManager.sendToAllPlayerTrackingThisChunkWithSelf(
            new SPCreateTerrainFracture(inTheFloor, Math.max(1.0, radius), true, true), level, new ChunkPos(block));
        stoneIsHeard(level, middle, radius, soundLater);
        return true;
    }

    /** The sound of stone alone, for a floor that the mod draws itself. @return false, and nothing is heard, without a solid block */
    public static boolean breaksUnseen(ServerPlayer player, Vec3 middle, double radius) {
        boolean solid = isSolid(player.serverLevel(), BlockPos.containing(middle.subtract(0.0, 0.5, 0.0)));
        if (solid) {
            stoneIsHeard(player.serverLevel(), middle, radius, 0);
        }
        return solid;
    }

    private static boolean isSolid(Level level, BlockPos block) {
        return LevelUtil.canTransferShockWave(level, block, level.getBlockState(block));
    }

    private static void stoneIsHeard(ServerLevel level, Vec3 middle, double radius, int soundLater) {
        SoundEvent stone = (radius < BIG ? SorcerySounds.FLOOR_CRACK_SMALL : SorcerySounds.FLOOR_CRACK_BIG).get();
        LaterSound.play(level, middle, stone, SoundSource.BLOCKS, soundLater);
    }

    /**
     * The floor breaks under one foot, with the small sound of stone, not so loud: it belongs to a step and not to a blow.
     * Drawn block by block by {@code client/fx/SpecialFxClient}, because {@link #crack} never opens fewer than four or five
     * and draws them round, as after a blow.
     *
     * @param foot   where the foot stands, about as high as the player
     * @param blocks how many blocks crack
     * @return false, and nothing is shown, in the air, in water and where there is no solid block
     */
    public static boolean crackUnderAFoot(ServerPlayer player, Vec3 foot, int blocks) {
        if (blocks <= 0 || !player.onGround() || player.isInWater()) {
            return false;
        }
        Vec3 inTheFloor = floorUnder(player, foot, 0.6).map(floor -> floor.subtract(0.0, 0.5, 0.0)).orElse(null);
        if (inTheFloor == null) {
            return false;
        }
        BlockPos block = BlockPos.containing(inTheFloor);
        if (!isSolid(player.level(), block)) {
            return false;
        }
        SpecialFx.floorCracked(player, inTheFloor, blocks);
        player.level().playSound(null, inTheFloor.x, inTheFloor.y + 0.5, inTheFloor.z, SorcerySounds.FLOOR_CRACK_SMALL.get(),
            SoundSource.BLOCKS, UNDER_A_FOOT, 1.0F);
        return true;
    }

    /** The block this place is in and the eight around it, the nearest first. Both sides. */
    public static List<BlockPos> nearestBlocks(Vec3 place) {
        BlockPos middle = BlockPos.containing(place);
        return BlockPos.betweenClosedStream(middle.offset(-1, 0, -1), middle.offset(1, 0, 1)).map(BlockPos::immutable)
            .sorted(Comparator.comparingDouble(block -> block.getCenter().subtract(place).horizontalDistanceSqr())).toList();
    }

    /** One hit on one target: the inner part of Epic Fight's {@code AttackAnimation.hurtCollidingEntities}. Nobody is hit twice by one swing. Its picture comes with the hit-stop. */
    public static void hit(ServerPlayerPatch patch, EpicFightDamageSource source, LivingEntity target, SoundEvent sound) {
        hit(patch, source, target, sound, 1.0F, 1.0F);
    }

    /** The same, heard with this volume and pitch. */
    public static void hit(ServerPlayerPatch patch, EpicFightDamageSource source, LivingEntity target, SoundEvent sound, float volume, float pitch) {
        if (!target.isAlive() || patch.getCurrentlyAttackTriedEntities().contains(target) || patch.isTargetInvulnerable(target)) {
            return;
        }
        // After any hit a mob ignores weaker damage for half a second; Epic Fight clears that for its own hits too.
        int invulnerableBefore = target.invulnerableTime;
        target.invulnerableTime = 0;
        AttackResult result = patch.attack(source, target, InteractionHand.MAIN_HAND);
        target.invulnerableTime = invulnerableBefore;
        if (result.resultType.dealtDamage()) {
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(), sound, target.getSoundSource(), volume, pitch);
        }
        patch.getCurrentlyAttackTriedEntities().add(target);
        if (result.resultType.shouldCount()) {
            patch.getCurrentlyActuallyHitEntities().add(target);
        }
    }
}
