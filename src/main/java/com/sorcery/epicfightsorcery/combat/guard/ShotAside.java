package com.sorcery.epicfightsorcery.combat.guard;

import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.skills.Ricochet;
import com.sorcery.epicfightsorcery.energy.skills.SentShot;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.HitByProjectileEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.entity.DodgeLocationIndicator;

/**
 * With bare hands a guard stops shots from far too, by a parry and by a plain block. What it looks like is in
 * {@link StyleDefense#stopsFromFar}: an arm waves the shot aside, or he gets out of its line and it flies on past him.
 * <p>
 * The stopping itself is that of every blow: the shot runs through Epic Fight's guard ({@link CeGuardSkill#guard}) as if it had hit. So a
 * parry is free and fills the Focus, a block costs stamina, and without stamina the guard breaks. From the side and from behind he is hit
 * as before. With a weapon in hand, and for the kinds of shot in {@link SorceryTags#NOT_WAVED_ASIDE}, all is as it was.
 * <p>
 * The window of a parry is shorter for a shot than for a blow, and it is counted until the shot is there, not until it is seen. With the
 * skill key on, a parried shot flies into the nearest enemy instead ({@link Ricochet}), and then the window is that of a blow.
 * <p>
 * It happens in two steps. A few ticks before the shot would hit it goes through the guard and his movement begins ({@link #lookOut}): the
 * clips need that time to get the arm up or him out of the line. When it is there it does not hit him ({@link #beforeItHits}), and if his arm
 * meets it, it goes off to the side. A guard raised at the last moment, or a shot from very near, does both at once. Before it hits, because
 * afterwards it is too late: an arrow has bounced back, a snowball has broken, a fireball bursts in his face.
 */
final class ShotAside {
    private ShotAside() {}

    /** Only the guard sees it, and the guard stops all of it. */
    private static final float ANY_DAMAGE = 1.0F;

    /** Ticks before the shot is there. The clips are drawn for three: one of blend and two to be ready. A dodge has further to go. */
    private static final int READY_IN = 3;
    private static final int DODGES_IN = 4;
    /** Blocks around him in which he looks for shots: an arrow from a fully drawn bow goes three in a tick. */
    private static final double SEES = 14.0;
    /** The game lets a shot hit whoever it passes this near, in blocks. */
    private static final double HITS_BESIDE = 0.3;

    /** Where his arm meets it: so far in front of him, beside his middle and so high. */
    private static final double MEETS_AHEAD = 0.75;
    private static final double MEETS_BESIDE = 0.25;
    private static final double MEETS_HIGH = 1.3;
    /** The way it goes off, in shares of what it has left of its speed: mostly aside, never back at the shooter. */
    private static final double ASIDE = 0.9;
    private static final double AHEAD = 0.3;
    private static final double UP = 0.25;
    private static final double BLOCKED_KEEPS = 0.25;
    private static final double PARRIED_KEEPS = 0.5;
    private static final double SLOWEST = 0.3;
    private static final double FASTEST = 1.2;

    /**
     * A shot that somebody has stopped. It does not hit him any more.
     *
     * @param passes he gets out of its way; otherwise his arm sends it off
     * @param broke  it has broken his guard, and that has a picture of its own
     */
    private record Stopped(UUID by, boolean parried, boolean passes, boolean broke) {}

    /**
     * A shot and the guard.
     *
     * @param ticksLeft  until it is there
     * @param windowTicks how long after the guard went up it is parried
     */
    private record Met(Projectile shot, int ticksLeft, int windowTicks) {
        private static Met of(ServerPlayer player, Projectile shot, double ticksLeft) {
            return new Met(shot, (int) Math.ceil(ticksLeft), Ricochet.comes(player, shot) ? CeGuardSkill.windowTicks(player) : CeGuardSkill.shotWindowTicks(player));
        }

        private boolean isParried(ServerPlayer player) {
            return player.getData(SorceryAttachments.PARRY_TIMER).look(player.level().getGameTime() + ticksLeft, windowTicks).parried();
        }
    }

    /** Server thread only. A shot that is gone leaves it by itself. */
    private static final Map<Projectile, Stopped> STOPPED = new WeakHashMap<>();
    /** Those of them that his arm has sent off already. */
    private static final Map<Projectile, Boolean> SENT_OFF = new WeakHashMap<>();
    /** The one that runs through the guard at this moment. Server thread only, and only while {@link #meets} runs. */
    @Nullable
    private static Met met;
    /** His guard broke in that time. */
    private static boolean metBrokeIt;

    /** Called once from the mod constructor, through {@link SorcererSkills#init}. */
    static void init() {
        EpicFightEventHooks.Entity.HIT_BY_PROJECTILE.registerEvent(ShotAside::beforeItHits);
        NeoForge.EVENT_BUS.addListener(ShotAside::lookOut);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ShotAside::itHitsNothing);
    }

    /** Is this the shot that goes through his guard now? */
    static boolean isMet(@Nullable Entity shot) {
        return met != null && shot == met.shot();
    }

    /** Told by the guard while a shot goes through it. */
    static void guardBroke() {
        metBrokeIt = true;
    }

    /** The shot he meets now against the clock of his parry. */
    static ParryTimer.Result hitsTheGuard(ParryTimer timer, long now) {
        return timer.hit(now + met.ticksLeft(), met.windowTicks());
    }

    /** What the block of the shot he meets now looks like; empty when it is a blow. */
    static Optional<AnimationAccessor<? extends StaticAnimation>> blockedNow(PlayerPatch<?> patch) {
        return met != null && patch instanceof ServerPlayerPatch blocking ? StyleDefense.stopsFromFar(blocking, met.shot(), false) : Optional.empty();
    }

    // =====================================================================
    // It comes
    // =====================================================================

    private static void lookOut(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || !(patch.getHoldingSkill() instanceof CeGuardSkill)) {
            return;
        }
        for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(SEES))) {
            double ticksLeft = isThereIn(shot, player);
            if (ticksLeft <= DODGES_IN && !STOPPED.containsKey(shot) && isGuardedFrom(patch, shot)) {
                Met next = Met.of(player, shot, ticksLeft);
                if (ticksLeft <= readyIn(patch, next)) {
                    meets(patch, next);
                }
            }
        }
    }

    private static int readyIn(ServerPlayerPatch patch, Met next) {
        boolean dodges = StyleDodgeSkill.styleOf(patch).filter(StyleDefense::dodgesShots).isPresent();
        return dodges && next.isParried(patch.getOriginal()) && !Ricochet.comes(patch.getOriginal(), next.shot()) ? DODGES_IN : READY_IN;
    }

    /** Ticks until it hits him if both go on like this; infinite when it misses him or a block is in the way. */
    private static double isThereIn(Projectile shot, ServerPlayer player) {
        Vec3 speed = shot.getDeltaMovement();
        double blocks = speed.length();
        if (blocks < 1.0E-3) {
            return Double.POSITIVE_INFINITY;
        }
        AABB body = player.getBoundingBox().inflate(HITS_BESIDE);
        if (body.contains(shot.position())) {
            return 0.0;
        }
        Vec3 until = shot.position().add(speed.scale(DODGES_IN));
        Vec3 there = body.clip(shot.position(), until).orElse(null);
        // An arrow that sticks in a wall keeps some of its speed.
        if (there == null || player.level().clip(new ClipContext(shot.position(), there, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shot))
                .getType() != HitResult.Type.MISS) {
            return Double.POSITIVE_INFINITY;
        }
        return there.distanceTo(shot.position()) / blocks;
    }

    /** Is his guard up against this shot? The same questions as in Epic Fight's guard, before anything is set in motion. */
    private static boolean isGuardedFrom(ServerPlayerPatch patch, Projectile shot) {
        ServerPlayer player = patch.getOriginal();
        if (!SorceryConfig.GUARD.shotsWavedAside.get() || !(patch.getHoldingSkill() instanceof CeGuardSkill) || player.getAbilities().invulnerable
                || shot.getOwner() == player || Ricochet.isHeld(shot) || SentShot.isSpear(shot) || shot.getType().is(SorceryTags.NOT_WAVED_ASIDE) || StyleDodgeSkill.styleOf(patch).isEmpty()) {
            return false;
        }
        // "From the front" is measured by where he looks.
        Vec3 from = shot.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
        return from.dot(SpecialPaths.ahead(player.getYRot())) > 0.0;
    }

    /** It goes through the guard. */
    private static void meets(ServerPlayerPatch patch, Met next) {
        ServerPlayer player = patch.getOriginal();
        Projectile shot = next.shot();
        LivingEntity shooter = shot.getOwner() instanceof LivingEntity living ? living : null;
        boolean parried = next.isParried(player);
        met = next;
        metBrokeIt = false;
        try {
            if (patch.tryHurt(player.damageSources().mobProjectile(shot, shooter), ANY_DAMAGE).resultType.dealtDamage()) {
                return;
            }
        } finally {
            met = null;
        }
        boolean passes = !Ricochet.hasTaken(shot) && StyleDefense.letsTheShotPass(patch);
        STOPPED.put(shot, new Stopped(player.getUUID(), parried, passes, metBrokeIt));
        // Otherwise when it meets the arm.
        if (passes && parried) {
            ParrySign.ofAShotThatPasses(player, shot, StyleDefense.getsOutOfTheLine(patch));
        } else if (passes && !metBrokeIt) {
            SpecialFx.shotStopped(player, shot, false, player.position(), Vec3.ZERO);
        }
    }

    // =====================================================================
    // It is there
    // =====================================================================

    private static void beforeItHits(HitByProjectileEvent event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        Projectile shot = event.getProjectile();
        if (!STOPPED.containsKey(shot) && isGuardedFrom(patch, shot)) {
            meets(patch, Met.of(player, shot, 0.0));
        }
        Stopped stopped = STOPPED.get(shot);
        if (stopped == null || !stopped.by().equals(player.getUUID())) {
            return;
        }
        event.cancel();
        if (!stopped.passes() && SENT_OFF.put(shot, true) == null) {
            Optional<Vec3> arm = Ricochet.turnsRound(patch, shot);
            if (arm.isPresent()) {
                // From here on it is a shot of his own, which others may stop.
                STOPPED.remove(shot);
                SENT_OFF.remove(shot);
                ParrySign.rings(player);
            } else {
                goesOff(shot, patch, stopped);
            }
        }
    }

    /** A dodge leaves something behind by which Epic Fight sees that a blow would have met him. A shot he has parried flies on through it. And one that turns round at an arm hits nothing at all. */
    private static void itHitsNothing(ProjectileImpactEvent event) {
        if (Ricochet.isHeld(event.getProjectile()) || STOPPED.containsKey(event.getProjectile()) && event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof DodgeLocationIndicator) {
            event.setCanceled(true);
        }
    }

    private static void goesOff(Projectile shot, ServerPlayerPatch patch, Stopped stopped) {
        ServerPlayer player = patch.getOriginal();
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        Vec3 aside = StyleDefense.toTheRight(patch.getYRot()).scale(StyleDefense.isShotOnTheRight(player) ? 1.0 : -1.0);
        Vec3 arm = player.position().add(ahead.scale(MEETS_AHEAD)).add(aside.scale(MEETS_BESIDE)).add(0.0, MEETS_HIGH, 0.0);
        double speed = Math.clamp(shot.getDeltaMovement().length() * (stopped.parried() ? PARRIED_KEEPS : BLOCKED_KEEPS), SLOWEST, FASTEST);
        shot.setPos(arm.subtract(0.0, shot.getBbHeight() / 2.0, 0.0));
        shot.setDeltaMovement(aside.scale(ASIDE).add(ahead.scale(AHEAD)).add(0.0, UP, 0.0).scale(speed));
        // The clients have to hear of the new way at once.
        shot.hasImpulse = true;
        shot.hurtMarked = true;
        if (stopped.parried()) {
            ParrySign.ofAShot(player, shot, arm, shot.getDeltaMovement());
        } else if (!stopped.broke()) {
            SpecialFx.shotStopped(player, shot, false, arm, shot.getDeltaMovement());
        }
    }
}
