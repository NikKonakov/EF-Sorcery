package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.testui.EnemyState.Kind;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * Server. Watches the enemy a player fights for the window "Enemy" ({@link TestSwitch#ENEMY_STATUS}) and counts
 * his stuns. It looks in every tick, though the client hears of it only a few times a second: a stun may be shorter than
 * the time between two packets. One object per player, and it only reads.
 */
public final class EnemyWatch {

    /** Tunes how far away an enemy may be, in blocks. */
    private static final double RANGE = 16.0;
    /** Tunes how exactly the player has to look at him: his box is this much larger on every side, in blocks. */
    private static final double AIM_HELP = 0.3;
    /** Tunes how long the window still says how long the last stun was: two seconds. */
    private static final int REMEMBERED_TICKS = 40;

    @Nullable
    private LivingEntity enemy;
    /** The stun that runs now: what it is and for how many ticks it has been seen. */
    private Kind runs = Kind.FREE;
    private int ran;
    /** The one before, and for how many ticks it is still told. */
    private Kind last = Kind.FREE;
    private int lastTicks;
    private int stillTold;

    /** Called in every tick of a player whose debug mode is on. Does nothing while the window is switched off. */
    public static void tick(ServerPlayer player) {
        if (TestSwitch.ENEMY_STATUS.isOn(player)) {
            player.getData(SorceryAttachments.ENEMY_WATCH).look(player);
        }
    }

    /** What the client is sent, or null while the window is switched off. */
    @Nullable
    static EnemyState seenBy(ServerPlayer player) {
        return TestSwitch.ENEMY_STATUS.isOn(player) ? player.getData(SorceryAttachments.ENEMY_WATCH).state() : null;
    }

    private void look(ServerPlayer player) {
        LivingEntity now = choose(player);
        if (now != this.enemy) {
            this.enemy = now;
            this.runs = Kind.FREE;
            this.ran = 0;
            this.lastTicks = 0;
        }
        if (this.stillTold > 0 && --this.stillTold == 0) {
            this.lastTicks = 0;
        }
        Kind kind = now == null ? Kind.FREE : kindOf(now);
        if (kind.helpless()) {
            // The flinch that begins a fall belongs to it, and so does the moment in which he gets up.
            this.runs = this.runs.helpless() && kind == Kind.STUNNED ? this.runs : kind;
            this.ran++;
        } else if (this.ran > 0) {
            this.last = this.runs;
            this.lastTicks = this.ran;
            this.stillTold = REMEMBERED_TICKS;
            this.runs = Kind.FREE;
            this.ran = 0;
        }
    }

    private EnemyState state() {
        LivingEntity who = this.enemy;
        if (who == null) {
            return EnemyState.NOBODY;
        }
        Kind kind = kindOf(who);
        return new EnemyState(who.getName().getString(), kind, kind.helpless() ? HoldStun.stunLeft(who) : 0,
            this.lastTicks > 0 ? this.last : Kind.FREE, this.lastTicks, who.getHealth(), who.getMaxHealth(),
            !Stuns.canBeStunned(who) || HoldStun.mustGetHisTurn(who));
    }

    // =====================================================================
    // What he does
    // =====================================================================

    /** What this one does or suffers right now. Public for the GameTests. */
    public static Kind kindOf(LivingEntity who) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(who, LivingEntityPatch.class);
        // Null for a creature Epic Fight does not animate: it knows neither stuns nor attacks with a clip.
        if (patch != null && patch.getEntityState() != null) {
            if (Stuns.isKnockedDown(who)) {
                return Kind.KNOCKED_DOWN;
            }
            if (plays(patch, patch.getHitAnimation(StunType.NEUTRALIZE))) {
                return Kind.GUARD_BROKEN;
            }
            if (patch.isStunned()) {
                return Kind.STUNNED;
            }
            if (patch.getEntityState().attacking()) {
                return Kind.ATTACKING;
            }
        }
        boolean guards = patch instanceof ServerPlayerPatch player && player.getHoldingSkill() instanceof GuardSkill;
        return guards || who.isBlocking() ? Kind.BLOCKING : Kind.FREE;
    }

    /** @param clip null for a creature that has none of this kind */
    private static boolean plays(LivingEntityPatch<?> patch, @Nullable AssetAccessor<? extends StaticAnimation> clip) {
        return clip != null
            && clip.registryName().equals(patch.getServerAnimator().animationPlayer.getRealAnimation().registryName());
    }

    // =====================================================================
    // Whom the player means
    // =====================================================================

    /** The one he looks at; else the one he hit last, as long as that one remembers it (five seconds); else the nearest one he can see. */
    @Nullable
    private static LivingEntity choose(ServerPlayer player) {
        List<LivingEntity> around = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
            other -> other != player && other.isAlive() && !other.isSpectator() && other.distanceTo(player) <= RANGE && counts(player, other));
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
        LivingEntity lookedAt = null;
        LivingEntity hit = null;
        LivingEntity nearest = null;
        double lookedAtFrom = Double.MAX_VALUE;
        for (LivingEntity other : around) {
            boolean seen = player.hasLineOfSight(other);
            Optional<Vec3> aim = other.getBoundingBox().inflate(AIM_HELP).clip(eye, end);
            // Whoever stands so close that the eye is inside his box gives no point, and is the nearest one anyway.
            if (seen && aim.isPresent() && aim.get().distanceToSqr(eye) < lookedAtFrom) {
                lookedAt = other;
                lookedAtFrom = aim.get().distanceToSqr(eye);
            }
            if (other.getLastHurtByMob() == player
                    && (hit == null || other.getLastHurtByMobTimestamp() > hit.getLastHurtByMobTimestamp())) {
                hit = other;
            }
            // Another player may be a friend: he counts only when he is looked at or was hit.
            if (seen && !(other instanceof Player) && (nearest == null || other.distanceToSqr(player) < nearest.distanceToSqr(player))) {
                nearest = other;
            }
        }
        return lookedAt != null ? lookedAt : hit != null ? hit : nearest;
    }

    private static boolean counts(ServerPlayer player, LivingEntity other) {
        return other instanceof Player || BlowTargets.isEnemy(player, other) || TrainingDummy.isDummy(other)
            || other.getLastHurtByMob() == player;
    }
}
