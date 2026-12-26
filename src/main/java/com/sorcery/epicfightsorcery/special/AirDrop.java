package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.BracedSpecials;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.registry.entries.EpicFightSynchedAnimationVariableKeys;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Powerhouse's special after a long fall. Every way ends in the same blow: he
 * hangs, raises the elbow and drops like a stone. Out of a jump he has the {@link Lariat}; with Focus and somebody close he has this one in its place
 * ({@link PowerhouseForms.FallsOnHisHead}): he lands on
 * his head first, sits there as low as he can, throws himself up again and turns over, and the enemy hangs there limp until the elbow comes down on
 * him. {@link AirDropRules} says which way and how fast.
 * <p>
 * The first half of this class runs on the server: it chooses at the press, and {@link SpecialMoves#tick} asks it what
 * follows the jump onto the enemy. The second half moves the player, on his own client, tick by tick
 * ({@link #jumpsOnHim}, {@link #drops}): his clips have no way of their own.
 */
public final class AirDrop {
    private AirDrop() {}

    /** Whom he can jump on: so near, and so far to the side of where he looks, in degrees. */
    private static final double REACH = 3.0;
    private static final float ASIDE = 60.0F;
    /** Their head is at most so many blocks above his feet, or below them. */
    private static final double HEAD_ABOVE = 1.5;
    private static final double HEAD_BELOW = 1.0;
    /** He sinks with the head under him, so it has to be a body like a player's. */
    private static final float SMALLEST = 1.4F;
    private static final float TALLEST = 2.4F;
    /** From his head he throws himself so many blocks up, less under a low ceiling. */
    private static final double RISES = 5.5;
    /** On his own screen he lands on him wherever he goes; with lag the server sees him this far away then. */
    private static final double STILL_UNDER_HIM = 3.2;
    private static final double STILL_AS_HIGH = 2.5;

    /**
     * Seconds the enemy is held under him: until the elbow lands, and a second more at the very most. When it lands on
     * nobody, or something stops the Powerhouse in the air, he has the enemy {@link #LETS_GO} seconds later.
     */
    public static final float HOLDS = 2.81F;
    private static final float LETS_GO = 0.3F;

    // =====================================================================
    // The server: which way, and what follows
    // =====================================================================

    /** At the press. Chooses the way and notes from where a fall counts. */
    static void begins(ServerPlayer player, SpecialCast cast) {
        cast.fallsFrom = player.getY() + player.fallDistance;
        LivingEntity close = whoIsClose(player, other -> true);
        LivingEntity fits = whoIsClose(player, other -> fits(player, other));
        cast.rise = fits == null ? 0.0 : riseFrom(player, onTheHeadOf(fits));
        cast.air = AirDropRules.way(player.fallDistance, cast.rise);
        // Whom he cannot jump on, a boss for example, he still turns to and strikes at once.
        cast.target = cast.air == AirDropRules.Way.STOMP ? fits : null;
        cast.turnsTo = cast.air == AirDropRules.Way.STOMP ? fits : cast.air == AirDropRules.Way.SHORT_FALL ? close : null;
    }

    /** Is somebody close whose head he can jump on, with so many free blocks above it? With less than {@link AirDropRules#LEAST_RISE} he never does. */
    static boolean canJumpOnSomebody(ServerPlayer player, double room) {
        LivingEntity fits = whoIsClose(player, other -> fits(player, other));
        return fits != null && AirDropRules.way(player.fallDistance, riseFrom(player, onTheHeadOf(fits))) == AirDropRules.Way.STOMP
            && riseFrom(player, onTheHeadOf(fits)) >= Math.min(room, RISES);
    }

    /** Before the first clip is sent: his own client has to know whom he jumps on. */
    static void tellsWhom(ServerPlayerPatch patch, SpecialCast cast) {
        if (cast.air == AirDropRules.Way.STOMP && cast.target != null) {
            patch.getAnimator().getVariables().put(EpicFightSynchedAnimationVariableKeys.TARGET_ENTITY.get(), SorcerySpecials.ELBOW_STOMP, cast.target.getId());
        }
    }

    static AnimationAccessor<SpecialAnimation> clipOf(SpecialCast cast) {
        return switch (cast.air) {
            case LONG_FALL -> SorcerySpecials.ELBOW_DROP;
            case SHORT_FALL -> SorcerySpecials.ELBOW_DROP_SHORT;
            case STOMP -> cast.part != SpecialCast.Part.DROP ? SorcerySpecials.ELBOW_STOMP
                : cast.turnedOver ? SorcerySpecials.ELBOW_DROP_TURNED : SorcerySpecials.ELBOW_DROP_SHORT;
        };
    }

    /** He is on his way onto the enemy, on his head or in the air above him: the clip that has no ending of its own. */
    static boolean isJumping(SpecialCast cast) {
        return cast.air == AirDropRules.Way.STOMP && cast.part == SpecialCast.Part.MOVE;
    }

    /** A tick of that clip: when he is up there, or when nobody is under him any more, the drop follows. */
    static void jumps(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        if (!cast.committed && time >= BracedSpecials.ELBOW_STOMP_COMES_DOWN - 0.001F) {
            cast.committed = true;
            if (!isUnderHim(player, cast.target)) {
                drops(patch, cast, false);
                FightLog.note(player, "Nobody is under him any more: he drops.");
                return;
            }
        }
        boolean turnsOver = AirDropRules.turnsOver(cast.rise);
        if (time >= (turnsOver ? BracedSpecials.ELBOW_STOMP_TURNED_OVER : BracedSpecials.ELBOW_STOMP_WITHOUT_A_TURN) - 0.001F) {
            drops(patch, cast, turnsOver);
        }
    }

    private static void drops(ServerPlayerPatch patch, SpecialCast cast, boolean turnedOver) {
        cast.next(SpecialCast.Part.DROP);
        cast.turnedOver = turnedOver;
        cast.target = null;
        AnimationAccessor<SpecialAnimation> clip = clipOf(cast);
        patch.playAnimationSynchronized(clip, -clip.get().leavesOut());
        // The list still holds whom the feet have met until the elbow's own strike begins.
        patch.removeHurtEntities();
    }

    /** The feet on the head of the one he jumped on. An {@link SpecialAnimation.Aim}. */
    public static void stomps(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = player.getData(SorceryAttachments.SPECIAL_CAST);
        LivingEntity target = cast.target;
        // From here on he falls anew.
        player.resetFallDistance();
        if (isUnderHim(player, target)) {
            SpecialBlows.during(patch, clip.hitOf(phase), () ->
                FloorWave.hit(patch, clip.getEpicFightDamageSource(patch, target, phase), target, clip.getHitSound(patch, phase)));
        }
    }

    private static boolean isUnderHim(ServerPlayer player, @Nullable LivingEntity target) {
        return target != null && target.isAlive() && target.level() == player.level()
            && target.position().subtract(player.position()).horizontalDistance() <= STILL_UNDER_HIM
            && Math.abs(target.getY() + target.getBbHeight() - player.getY()) <= STILL_AS_HIGH;
    }

    /** The feet have hurt him and he lives. A mob hangs there until the elbow comes; another player only staggers and can walk away. */
    static void pressesDown(SpecialCast cast, LivingEntity target) {
        if (target instanceof Player) {
            Stuns.stagger(target, SpecialHit.STAGGER_SECONDS);
        } else if (Stuns.pressDown(target, HOLDS)) {
            cast.pressed = target;
        }
    }

    /** The elbow has landed, on him or beside him, or the Powerhouse was stopped. */
    static void letsGo(SpecialCast cast) {
        LivingEntity target = cast.pressed;
        cast.pressed = null;
        if (target != null && target.isAlive() && !Stuns.isKnockedDown(target)) {
            HoldStun.letGo(target, LETS_GO);
        }
    }

    // =====================================================================
    // The server: whom, and how high
    // =====================================================================

    /** The one nearest to where he looks. */
    @Nullable
    private static LivingEntity whoIsClose(ServerPlayer player, Predicate<LivingEntity> counts) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH),
                other -> other != player && other.isAlive() && other.isPickable() && isWorthIt(player, other)
                    && other.position().subtract(player.position()).horizontalDistance() <= REACH && aside(player, other) <= ASIDE
                    && player.hasLineOfSight(other) && counts.test(other))
            .stream().min(Comparator.comparingDouble(other -> aside(player, other))).orElse(null);
    }

    private static boolean isWorthIt(ServerPlayer player, LivingEntity other) {
        return FloorWave.isEnemyOf(player, other) || other instanceof Player rival && player.canHarmPlayer(rival) && !rival.getAbilities().invulnerable;
    }

    /** Degrees between the way he looks and the way to somebody; nothing for somebody right under him. */
    private static float aside(ServerPlayer player, LivingEntity other) {
        return other.position().subtract(player.position()).horizontalDistance() < 0.3 ? 0.0F
            : Math.abs(Mth.wrapDegrees(SpecialPaths.yawTo(player, other) - player.getYRot()));
    }

    private static boolean fits(ServerPlayer player, LivingEntity other) {
        double head = other.getY() + other.getBbHeight() - player.getY();
        return other.getBbHeight() >= SMALLEST && other.getBbHeight() <= TALLEST && head <= HEAD_ABOVE && head >= -HEAD_BELOW
            && Stuns.hasAHumansBody(other) && Stuns.canBeStunned(other) && !Stuns.isKnockedDown(other);
    }

    private static Vec3 onTheHeadOf(LivingEntity enemy) {
        return enemy.position().add(0.0, enemy.getBbHeight(), 0.0);
    }

    private static double riseFrom(LivingEntity mover, Vec3 place) {
        return SpecialPaths.roomAbove(mover, place, RISES);
    }

    // =====================================================================
    // The server: his own fall
    // =====================================================================

    /** Blocks from the highest point before the press to the floor under him. */
    static float fallen(ServerPlayer player, SpecialCast cast) {
        double above = SpecialPaths.heightAboveFloor(player, SpecialAims.MOST_ABOVE_FLOOR);
        return (float) Math.max(0.0, cast.fallsFrom - player.getY() + (above < SpecialAims.MOST_ABOVE_FLOOR ? above : 0.0));
    }

    /**
     * The game wants to hurt him for the fall when his client says that he is down. Whether the elbow has met somebody is known
     * a moment later, so the fall waits: {@link #paysForTheFall}.
     *
     * @return false = this is no fall of ours any more
     */
    static boolean waitsWithTheFall(ServerPlayer player, SpecialCast cast) {
        if (cast.air == null || cast.part == SpecialCast.Part.OVER || cast.fallPaid) {
            return false;
        }
        cast.isDown = true;
        return true;
    }

    /**
     * Once, when the elbow has struck and it is known whom, or when something has stopped him after he was down. On somebody it
     * costs nothing up to {@code special.elbowSafeFall}; on nobody all of it, as ever, but only what he had fallen without
     * throwing himself up from the enemy.
     */
    static void paysForTheFall(ServerPlayer player, SpecialCast cast) {
        boolean isDown = cast.isDown || cast.struckFloor && SpecialPaths.heightAboveFloor(player, SpecialAims.MOST_ABOVE_FLOOR) < SpecialAims.MOST_ABOVE_FLOOR;
        if (cast.fallPaid || !isDown) {
            return;
        }
        cast.fallPaid = true;
        float blocks = AirDropRules.paysFor(cast.touched, fallen(player, cast), SorceryConfig.SPECIAL.elbowSafeFall.get().floatValue());
        if (blocks > 0.0F && !player.isInWater() && !player.onClimbable() && !player.hasEffect(MobEffects.SLOW_FALLING)) {
            player.causeFallDamage(blocks, 1.0F, player.damageSources().fall());
        }
        player.resetFallDistance();
    }

    // =====================================================================
    // His own client: the way
    // =====================================================================

    /**
     * Where he sat on the enemy.
     *
     * @param place where his feet were
     * @param enemy where the enemy stood then
     * @param rise  blocks he goes up from there
     */
    private record Seat(Vec3 place, Vec3 enemy, double rise) {}

    private static final IndependentVariableKey<Optional<Seat>> SEAT = AnimationVariables.unsyncIndependent(animator -> Optional.empty(), true);

    /**
     * In {@link SorcerySpecials#ELBOW_STOMP}: his feet are on the head; both go down under his weight, which the hit-stop shows;
     * he leaves it; and he is as high as he goes.
     */
    public static final float STANDS_ON_HIM = 0.360F;
    public static final float SINKS_WITH_HIM = 0.420F;
    private static final float LEAVES_HIM = 0.770F;
    private static final float IS_UP = 1.460F;
    /** His feet sink into the hair, and stand so far in front of the middle of the head. */
    private static final double SINKS_IN = 0.03;
    private static final double IN_FRONT = 0.06;
    /** On the way up he goes so far back: the elbow meets the floor in front of him, and it is to meet the enemy. */
    private static final double BACK = 0.72;
    /** An enemy who is moved away meanwhile takes him along so far. */
    private static final double FOLLOWS = 1.0;

    /** As the server has told him; null when he is gone. */
    @Nullable
    private static LivingEntity whomHeJumpsOn(LivingEntityPatch<?> patch, SpecialAnimation clip) {
        return patch.getAnimator().getVariables().get(EpicFightSynchedAnimationVariableKeys.TARGET_ENTITY.get(), clip.getAccessor())
            .map(id -> patch.getOriginal().level().getEntity(id)).filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).orElse(null);
    }

    /** One tick of the jump onto the enemy and up from him, in blocks of the world. For {@code COORD_GET}. */
    public static Vec3f jumpsOnHim(DynamicAnimation self, LivingEntityPatch<?> patch, float before, float now) {
        if (!(self.getRealAnimation().get() instanceof SpecialAnimation clip)) {
            return new Vec3f();
        }
        LivingEntity mover = patch.getOriginal();
        boolean blends = self.isLinkAnimation();
        if (blends || before < STANDS_ON_HIM) {
            LivingEntity enemy = whomHeJumpsOn(patch, clip);
            if (enemy == null || !enemy.isAlive()) {
                return new Vec3f();
            }
            // Real seconds, because he is on his way while the body still blends into the clip.
            double all = clip.clock(patch).secondsUntil(STANDS_ON_HIM);
            double from = blends ? before : clip.clock(patch).secondsUntil(before);
            double to = blends ? now : clip.clock(patch).secondsUntil(now);
            Vec3 there = onTheHeadOf(enemy).subtract(0.0, SINKS_IN, 0.0).subtract(SpecialPaths.ahead(patch.getYRot()).scale(IN_FRONT));
            double bow = AirDropRules.bow(from / all);
            Vec3 step = there.subtract(mover.position().subtract(0.0, bow, 0.0)).scale(AirDropRules.partOf(from, to, all))
                .add(0.0, AirDropRules.bow(to / all) - bow, 0.0);
            if (to >= all - 0.001) {
                Vec3 place = mover.position().add(step);
                patch.getAnimator().getVariables().put(SEAT, clip.getAccessor(), Optional.of(new Seat(place, enemy.position(), riseFrom(mover, place))));
            }
            return new Vec3f((float) step.x, (float) step.y, (float) step.z);
        }
        Seat seat = patch.getAnimator().getVariables().getOrDefault(SEAT, clip.getAccessor()).orElse(null);
        if (seat == null || now <= LEAVES_HIM || before >= IS_UP) {
            return new Vec3f();
        }
        double from = AirDropRules.risen((before - LEAVES_HIM) / (IS_UP - LEAVES_HIM));
        double to = AirDropRules.risen((now - LEAVES_HIM) / (IS_UP - LEAVES_HIM));
        LivingEntity enemy = whomHeJumpsOn(patch, clip);
        Vec3 moved = enemy == null ? Vec3.ZERO : enemy.position().subtract(seat.enemy()).multiply(1.0, 0.0, 1.0);
        moved = moved.length() > FOLLOWS ? moved.normalize().scale(FOLLOWS) : moved;
        Vec3 above = seat.place().add(moved).subtract(SpecialPaths.ahead(patch.getYRot()).scale(BACK));
        Vec3 aside = above.subtract(mover.position()).multiply(1.0, 0.0, 1.0).scale(AirDropRules.partOf(Math.max(before, LEAVES_HIM), now, IS_UP));
        return new Vec3f((float) aside.x, (float) (seat.rise() * (to - from)), (float) aside.z);
    }

    /** In the clips of the drop: he has raised the elbow and lets himself fall. */
    public static final float LETS_HIMSELF_FALL = 0.320F;
    private static final float TICK = 0.05F;

    /** One tick of the hang and the drop, in blocks of the world. For {@code COORD_GET}. */
    public static Vec3f drops(DynamicAnimation self, LivingEntityPatch<?> patch, float before, float now) {
        LivingEntity mover = patch.getOriginal();
        if (!(self.getRealAnimation().get() instanceof SpecialAnimation clip)) {
            return new Vec3f();
        }
        // He brakes while he blends into the clip and in its first tick. After the somersault he hangs already.
        boolean blends = self.isLinkAnimation();
        if ((blends || before <= clip.clock(patch).drawn().start().enters() + 0.001F) && clip != SorcerySpecials.ELBOW_DROP_TURNED.get()) {
            return new Vec3f(0.0F, (float) AirDropRules.brakes(blends, SpecialRules.fallSpeed(mover.fallDistance)), 0.0F);
        }
        if (blends || now <= LETS_HIMSELF_FALL + 0.001F || SpecialPaths.isCaught(mover)) {
            return new Vec3f();
        }
        return new Vec3f(0.0F, (float) -AirDropRules.drops((now - LETS_HIMSELF_FALL) / TICK), 0.0F);
    }
}
