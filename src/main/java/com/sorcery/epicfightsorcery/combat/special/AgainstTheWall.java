package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.skills.Rebound;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Somebody whom a blow has just sent away, for as long as a wall may stop him ({@link SpecialHit#stunsAtAWall}). When one
 * does, he is stunned there, once, and the floor cracks at his feet. The stun counts as part of the attack, so the
 * player may go on with his series; the limit of {@link HoldStun} still ends it. Server only, kept in {@link SpecialCast}.
 */
final class AgainstTheWall {

    /** Blocks between his body and a wall that count as "against it": he is asked once a tick, and flies about so far in one. */
    private static final double TOUCHES = 0.35;
    /** A wall has to stand across his way: along one he only grazes it. 1 = straight into it. */
    private static final double ACROSS = 0.5;
    /** Blocks round his feet in which the floor cracks. */
    private static final double CRACK = 1.0;

    private final LivingEntity target;
    private final Vec3 goes;
    private int ticksLeft;

    /** @param from where the push came from */
    AgainstTheWall(LivingEntity target, Vec3 from, int ticks) {
        this.target = target;
        this.goes = target.position().subtract(from).multiply(1.0, 0.0, 1.0).normalize();
        this.ticksLeft = ticks;
    }

    /** Once a tick. False when nothing more can happen to him: a wall has stopped him, he is dead, or he has flown on too long. */
    boolean mayStillHit(ServerPlayer player) {
        if (ticksLeft-- <= 0 || !target.isAlive() || target.level() != player.level()) {
            return false;
        }
        if (Rebound.hasBounced(target)) {
            // A wall has sent him back for this blow already: nothing more happens to him at it.
            return false;
        }
        BlockHitResult wall = wallBehindHim();
        if (wall == null) {
            return true;
        }
        // With the Rebound and its price in the bar he comes back from the wall instead of standing stunned at it.
        if (Rebound.bounces(player, target, goes)) {
            return false;
        }
        float seconds = SorceryConfig.SPECIAL.shoveWallSeconds.get().floatValue();
        HoldStun.goesOn(player, target, seconds);
        // Whoever cannot be stunned, or has to get his turn, only stands at the wall.
        if (Stuns.stagger(target, seconds)) {
            FloorWave.crack(player, target.position(), CRACK);
            SpecialFx.hitsWall(player, target, wall.getLocation(), Vec3.atLowerCornerOf(wall.getDirection().getNormal()));
            FightLog.note(player, target.getName().getString() + " hit a wall and is stunned.");
        }
        return false;
    }

    /** The block right behind him, on the way he goes, or null. Half his height up, so that a slab or a stair is no wall. */
    @Nullable
    private BlockHitResult wallBehindHim() {
        Vec3 middle = target.position().add(0.0, Math.max(target.getBbHeight() / 2.0, target.maxUpStep() + 0.1), 0.0);
        BlockHitResult wall = target.level().clip(new ClipContext(middle, middle.add(goes.scale(target.getBbWidth() / 2.0 + TOUCHES)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
        return wall.getType() != HitResult.Type.MISS && -Vec3.atLowerCornerOf(wall.getDirection().getNormal()).dot(goes) > ACROSS ? wall : null;
    }
}
