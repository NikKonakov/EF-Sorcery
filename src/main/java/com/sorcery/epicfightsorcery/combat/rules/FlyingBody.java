package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Server. Somebody a blow has thrown, and whom he flies into. Whoever the Brawler kills with a closing blow knocks down the enemies his body meets: he
 * fights one at a time, and this is his way through a crowd ({@link KillingBlow} throws the body and asks here once a tick). The Powerhouse's dropkick
 * with Focus does the same with the living ({@code combat/special/PowerhouseForms}). Each of them is met once, and none of them flies on into others.
 */
public final class FlyingBody {
    /** A tick with less of a way than this, and he only slides out. */
    private static final double SLOW = 0.08;
    /** The flight begins with the body's own next tick, which may come after the player's. */
    private static final int BEGINS_WITHIN = 2;
    /** How far it takes along whoever it meets, in blocks. */
    private static final float NUDGE = 0.6F;

    private final LivingEntity body;
    private final Set<LivingEntity> met = new HashSet<>();
    private Vec3 last;
    /** The way he went in the last tick, one block long. */
    private Vec3 ahead = Vec3.ZERO;
    private int ticks;
    private boolean isOver;

    /** @param from where he was before the first tick of his flight */
    public FlyingBody(LivingEntity body, Vec3 from) {
        this.body = body;
        this.last = from;
    }

    /** Null for every style but the Brawler. */
    static FlyingBody of(ServerPlayer player, LivingEntity body) {
        return SorceryPlayers.get(player).getFightingStyle() == FightingStyle.STEP_IN ? new FlyingBody(body, body.position()) : null;
    }

    /** One tick in which he knocks over all he meets, at no cost and without damage. False once he lies or is gone. */
    boolean goesOn(ServerPlayer player) {
        flies(player).forEach(other -> knocksOver(player, other));
        return !isOver;
    }

    /** He lies or is gone. */
    public boolean isOver() {
        return isOver;
    }

    /** One tick. @return whom he has flown into in it, for the first time */
    public List<LivingEntity> flies(ServerPlayer player) {
        if (body.isRemoved() || body.level() != player.level()) {
            isOver = true;
            return List.of();
        }
        Vec3 step = body.position().subtract(last);
        last = body.position();
        if (step.horizontalDistance() < SLOW) {
            isOver = ++ticks > BEGINS_WITHIN;
            return List.of();
        }
        ticks = BEGINS_WITHIN;
        AABB way = body.getBoundingBox().expandTowards(step.reverse());
        ahead = step.multiply(1.0, 0.0, 1.0).normalize();
        // Whoever stood behind him when he took off is not in his way.
        List<LivingEntity> now = player.level().getEntitiesOfClass(LivingEntity.class, way, other -> other != body && other.isAlive()
            && BlowTargets.isEnemy(player, other) && !met.contains(other)
            && other.position().subtract(body.position().subtract(step)).dot(ahead) > 0.0);
        met.addAll(now);
        return now;
    }

    /** Somebody he has just flown into. */
    public void knocksOver(ServerPlayer player, LivingEntity other) {
        Vec3 from = other.position().subtract(ahead);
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
