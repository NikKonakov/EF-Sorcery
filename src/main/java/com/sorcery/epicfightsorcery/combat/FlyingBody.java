package com.sorcery.epicfightsorcery.combat;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.special.SpecialEffects;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Server. Whoever the Brawler kills with a closing blow knocks down the enemies his body flies into (the author, Dec 26): he fights one at a time, and this
 * is his way through a crowd. Each of them once, without damage, and none of them flies on into others.
 * <p>
 * Kept by {@link KillingBlow}, which throws the body and asks here once a tick.
 */
final class FlyingBody {
    /** A tick with less of a way than this, and he only slides out. */
    private static final double SLOW = 0.08;
    /** The flight begins with the body's own next tick, which may come after the player's. */
    private static final int BEGINS_WITHIN = 2;
    /** How far it takes along whoever it meets, in blocks. */
    private static final float NUDGE = 0.6F;

    private final LivingEntity body;
    private final Set<LivingEntity> met = new HashSet<>();
    private Vec3 last;
    private int ticks;

    private FlyingBody(LivingEntity body) {
        this.body = body;
        this.last = body.position();
    }

    /** Null for every style but the Brawler. */
    static FlyingBody of(ServerPlayer player, LivingEntity body) {
        return SorceryPlayers.get(player).getFightingStyle() == FightingStyle.STEP_IN ? new FlyingBody(body) : null;
    }

    /** False once he lies or is gone. */
    boolean goesOn(ServerPlayer player) {
        if (body.isRemoved() || body.level() != player.level()) {
            return false;
        }
        Vec3 step = body.position().subtract(last);
        last = body.position();
        if (step.horizontalDistance() < SLOW) {
            return ++ticks <= BEGINS_WITHIN;
        }
        ticks = BEGINS_WITHIN;
        AABB way = body.getBoundingBox().expandTowards(step.reverse());
        Vec3 ahead = step.multiply(1.0, 0.0, 1.0).normalize();
        for (LivingEntity other : player.level().getEntitiesOfClass(LivingEntity.class, way, other -> other != body && other.isAlive()
                && FloorWave.isEnemyOf(player, other) && !met.contains(other))) {
            // Whoever stood behind him when he took off is not in his way.
            if (other.position().subtract(body.position().subtract(step)).dot(ahead) > 0.0) {
                met.add(other);
                knocksOver(player, other, other.position().subtract(ahead));
            }
        }
        return true;
    }

    private void knocksOver(ServerPlayer player, LivingEntity other, Vec3 from) {
        if (!HoldStun.standsStillInPlaceOfAFall(other)) {
            if (Stuns.isKnockedDown(other)) {
                return;
            }
            if (!(HoldStun.mayBeThrown(other) ? Stuns.knockDown(other, SorcerySpecials.KNOCKED_OVER) : Stuns.stagger(other, SpecialHit.STAGGER_SECONDS))) {
                return; // Nothing of the mod throws a golem or a boss.
            }
            if (!(other instanceof Player)) {
                other.lookAt(EntityAnchorArgument.Anchor.FEET, from);
            }
        }
        SpecialEffects.push(other, NUDGE, from);
        FightLog.note(player, body.getName().getString() + " flew into " + other.getName().getString() + ".");
    }
}
