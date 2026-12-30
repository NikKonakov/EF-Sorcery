package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Ricochet: a parry of a shot with the skill key on sends it back to whoever shot it. When he cannot be seen, or is behind the player or too far
 * away, it goes into the nearest enemy in front. Without the key, with too little energy or with nobody there, the shot goes aside as after every
 * parry and nothing is paid.
 * <p>
 * It takes the way of every parried shot ({@code combat/guard/ShotAside}). A few ticks before the shot is there the guard decides ({@link #takes}) and his
 * arm goes up. At the arm the shot turns round for a moment ({@link #turnsRound}), and then his palm drives it off. It flies as fast as it came and
 * is his from then on, so it hurts as much as it would have hurt him. The parry fills the Focus like every other.
 * <p>
 * Arrows, tridents, what is thrown like a snowball, the fireballs of a blaze and a ghast and the spit of a llama come back. Whatever else has a flight
 * of its own goes aside. A blaze and a ghast do not burn, but their own fireball hurts them when it comes back ({@link #burnsHimAfterAll}).
 * <p>
 * Two of its variations do something else with the shot once it is at his arm: with the Arrow Catch it waits at his shoulder for his next blow
 * ({@link KeptShot}), with Scatter it leaves as three needles ({@link #splits}). The third, Redirect, is for blows ({@link Redirect}).
 */
public final class Ricochet {
    private Ricochet() {}

    /** Ticks it turns round at his arm. The clips are drawn for that: the shot is there at 0.10 seconds and leaves at 0.20. */
    static final int TURNS_FOR = 2;
    /** Where his arm meets it, as drawn: so far in front of him, beside his middle and so high. */
    private static final double MEETS_AHEAD = 0.8;
    private static final double MEETS_BESIDE = 0.2;
    private static final double MEETS_HIGH = 1.15;
    /** Blocks a tick while it turns: only so that it points somewhere, because the game turns an arrow the way it flies. */
    private static final double HARDLY_MOVES = 0.02;
    /** On its way round it points up and away from him, this much more than to either end. */
    private static final double OVER_THE_TOP = 0.8;
    /** Which part of a body it aims at, as a share of the height. */
    private static final double AT_THE_CHEST = 0.55;
    private static final double MOST_IN_A_TICK = 1.0;
    /** The game lets a shot hit whoever it passes this near, in blocks, but nobody it is that near to when it starts. */
    private static final double HITS_BESIDE = 0.3;
    /** An enemy further round than 45 degrees, as cosine, may have the player's own body between his arm and himself. */
    private static final double PAST_HIS_BODY = 0.7;
    /** A trident that hit something hardly moves any more, in blocks a tick. */
    private static final double HAS_HIT = 0.2;

    /** A shot the guard has taken for this skill and that is not at his arm yet. */
    private record Taken(@Nullable LivingEntity target, boolean rightArm) {}

    /** A shot at his arm. Without a target it goes nowhere from there: it is kept ({@link KeptShot}). */
    private static final class Held {
        private final Projectile shot;
        private final ServerPlayer player;
        @Nullable private final LivingEntity target;
        private final Vec3 arm;
        /** The way it came and how fast, in blocks a tick. */
        private final Vec3 came;
        private final double speed;
        private int ticks;

        private Held(Projectile shot, ServerPlayer player, @Nullable LivingEntity target, Vec3 arm) {
            this.shot = shot;
            this.player = player;
            this.target = target;
            this.arm = arm;
            this.came = shot.getDeltaMovement().normalize();
            this.speed = shot.getDeltaMovement().length();
        }
    }

    /** Somebody else's trident on its way: it is given back when it has hit, or Loyalty would bring it to the wrong one. */
    private record Lent(ThrownTrident trident, Entity thrower) {}

    /** All of them on the server thread only. What is gone leaves the first by itself, the lists at the next tick. */
    private static final Map<Projectile, Taken> TAKEN = new WeakHashMap<>();
    /** Fireballs that fly back. A weak set, so one that is gone leaves it by itself. */
    private static final Set<Fireball> SENT_BACK = Collections.newSetFromMap(new WeakHashMap<>());
    private static final List<Held> HELD = new ArrayList<>();
    private static final List<Lent> LENT = new ArrayList<>();

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener(Ricochet::burnsHimAfterAll);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            HELD.clear();
            LENT.clear();
        });
    }

    // =====================================================================
    // The guard decides
    // =====================================================================

    /** Server. Would a parry of this shot send it back now? Asks only. */
    public static boolean comes(ServerPlayer player, Projectile shot) {
        return EnergyRules.comes(EnergySkill.RICOCHET.has(player), SkillKey.isOn(player), EnergySkill.RICOCHET.canPay(player))
            && (canCatch(player, shot) || canComeBack(shot) && whoGetsIt(player, shot).isPresent());
    }

    /** With the Arrow Catch, when his shoulder is free and no other shot is on its way to it from his arm. */
    private static boolean canCatch(ServerPlayer player, Projectile shot) {
        return KeptShot.canKeep(player, shot) && HELD.stream().noneMatch(held -> held.player == player && held.target == null);
    }

    private static boolean canComeBack(Projectile shot) {
        return shot instanceof AbstractArrow || shot instanceof ThrowableProjectile || shot instanceof Fireball || shot instanceof LlamaSpit;
    }

    /**
     * Server. This shot is parried now: does it go back? He pays when it is at his arm ({@link #turnsRound}), because a shot may still
     * miss him.
     *
     * @return the clip of his arm, or empty: then it is stopped as every shot
     */
    public static Optional<AnimationAccessor<GuardAnimation>> takes(ServerPlayerPatch patch, Projectile shot) {
        ServerPlayer player = patch.getOriginal();
        if (!comes(player, shot)) {
            return Optional.empty();
        }
        LivingEntity target = canCatch(player, shot) ? null : whoGetsIt(player, shot).orElseThrow();
        double degrees = target == null ? 0.0 : Mth.wrapDegrees(SpecialPaths.yawTo(player, target) - patch.getYRot());
        boolean aside = RicochetRules.isToTheSide(degrees);
        boolean onTheRight = StyleDefense.isMetOnTheRight(patch, shot);
        boolean rightArm = aside ? degrees > 0.0 : onTheRight;
        TAKEN.put(shot, new Taken(target, rightArm));
        return StyleDodgeSkill.styleOf(patch).map(style -> SorceryDefense.sendsBack(style, rightArm, aside));
    }

    /** Whoever shot it, a player too, and otherwise the nearest enemy: both only in front of him and where he sees them. */
    private static Optional<LivingEntity> whoGetsIt(ServerPlayer player, Projectile shot) {
        if (shot.getOwner() instanceof LivingEntity shooter && BlowTargets.mayHurt(player, shooter)
                && isInFront(player, shooter, SorceryConfig.ENERGY_SKILLS.ricochetShooterReach.get())) {
            return Optional.of(shooter);
        }
        double reach = SorceryConfig.ENERGY_SKILLS.ricochetReach.get();
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach),
                other -> BlowTargets.isEnemy(player, other) && isInFront(player, other, reach))
            .stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(player)));
    }

    private static boolean isInFront(ServerPlayer player, LivingEntity other, double reach) {
        return other.isAlive() && other.distanceTo(player) <= reach
            && other.position().subtract(player.position()).dot(SpecialPaths.ahead(player.getYRot())) > 0.0 && player.hasLineOfSight(other);
    }

    /** Server. Is this shot on its way to his arm, to be sent back there? */
    public static boolean hasTaken(Projectile shot) {
        return TAKEN.containsKey(shot);
    }

    // =====================================================================
    // At his arm
    // =====================================================================

    /** Server. Is it at somebody's arm at this moment? Then it hits nobody and nothing. */
    public static boolean isHeld(Projectile shot) {
        return HELD.stream().anyMatch(held -> held.shot == shot);
    }

    /**
     * Server. The shot is there. If the guard has taken it, he pays, it stops at his arm and is his from now on.
     *
     * @return where his arm meets it, or empty: then it goes aside
     */
    public static Optional<Vec3> turnsRound(ServerPlayerPatch patch, Projectile shot) {
        Taken taken = TAKEN.remove(shot);
        ServerPlayer player = patch.getOriginal();
        // Two shots at once were both taken to be kept, and only one has room.
        boolean isKept = taken != null && taken.target() == null && canCatch(player, shot);
        LivingEntity target = taken == null || isKept ? null : Optional.ofNullable(taken.target()).or(() -> whoGetsIt(player, shot)).orElse(null);
        if (!isKept && target == null || !EnergySkill.RICOCHET.pay(player)) {
            return Optional.empty();
        }
        Vec3 arm = player.position().add(SpecialPaths.ahead(patch.getYRot()).scale(MEETS_AHEAD))
            .add(StyleDefense.toTheRight(patch.getYRot()).scale(taken.rightArm() ? MEETS_BESIDE : -MEETS_BESIDE)).add(0.0, MEETS_HIGH, 0.0);
        Held held = new Held(shot, player, target, arm);
        becomesHis(shot, player);
        HELD.add(held);
        if (target == null) {
            SpecialFx.shotKept(player, shot, arm, TURNS_FOR + KeptShot.ticks());
        } else {
            SpecialFx.shotTurnsRound(player, shot, target, arm, middleOf(target).subtract(arm).normalize(), held.speed);
        }
        EnergyVoice.takesHold(player);
        turns(held);
        return Optional.of(arm);
    }

    private static void becomesHis(Projectile shot, ServerPlayer player) {
        Entity before = shot.getOwner();
        belongsTo(shot, player);
        if (shot instanceof Fireball fireball) {
            SENT_BACK.add(fireball);
        }
        if (shot instanceof ThrownTrident trident && before != null) {
            LENT.add(new Lent(trident, before));
        }
    }

    /** The game lets a player pick up every arrow of his own. A skeleton's arrow stays one that nobody can. */
    static void belongsTo(Projectile shot, ServerPlayer player) {
        AbstractArrow.Pickup pickup = shot instanceof AbstractArrow arrow ? arrow.pickup : null;
        shot.setOwner(player);
        if (shot instanceof AbstractArrow arrow) {
            arrow.pickup = pickup;
        }
    }

    /**
     * Fire does nothing to a blaze, and its fireball is fire. The one that comes back is the player's energy as well, so it hurts him like
     * anybody. Whoever is protected from everything stays protected.
     */
    private static void burnsHimAfterAll(EntityInvulnerabilityCheckEvent event) {
        if (event.isInvulnerable() && event.getSource().getDirectEntity() instanceof Fireball fireball && SENT_BACK.contains(fireball)
                && event.getEntity().fireImmune() && !event.getEntity().isInvulnerable() && !event.getEntity().isRemoved()) {
            event.setInvulnerable(false);
        }
    }

    /** Server. The end of a tick, that of the touch too. Public for the GameTests, which play many ticks in one. */
    public static void tick() {
        // Before the shots leave: in the tick in which one leaves it has not moved yet, and would look like one that stands in a wall.
        LENT.removeIf(lent -> lent.trident().isRemoved() || !isHeld(lent.trident()) && givesBack(lent));
        for (Held held : List.copyOf(HELD)) {
            held.ticks++;
            if (held.shot.isRemoved()) {
                HELD.remove(held);
            } else if (held.ticks >= TURNS_FOR) {
                HELD.remove(held);
                if (held.target == null) {
                    KeptShot.keeps(held.player, held.shot, held.speed);
                } else {
                    leaves(held, held.target);
                }
            } else {
                turns(held);
            }
        }
    }

    private static boolean givesBack(Lent lent) {
        ThrownTrident trident = lent.trident();
        // In a wall it keeps some of its speed and stands still.
        boolean stands = trident.getX() == trident.xo && trident.getY() == trident.yo && trident.getZ() == trident.zo;
        if (!stands && trident.getDeltaMovement().length() > HAS_HIT) {
            return false;
        }
        AbstractArrow.Pickup pickup = trident.pickup;
        trident.setOwner(lent.thrower());
        trident.pickup = pickup;
        return true;
    }

    /** One tick at his arm: from the way it came over the top to the way it goes. */
    private static void turns(Held held) {
        double share = (held.ticks + 1.0) / (TURNS_FOR + 1.0);
        Vec3 goes = held.target == null ? SpecialPaths.ahead(held.player.getYRot()) : middleOf(held.target).subtract(held.arm).normalize();
        Vec3 points = held.came.scale(1.0 - share).add(goes.scale(share)).add(0.0, OVER_THE_TOP * Math.sin(share * Math.PI), 0.0);
        moves(held.shot, held.arm, points.normalize().scale(HARDLY_MOVES));
    }

    /** His palm drives it off. It is aimed at where the enemy will be when it is there. */
    private static void leaves(Held held, LivingEntity meant) {
        LivingEntity target = meant.isAlive() ? meant : whoGetsIt(held.player, held.shot).orElse(meant);
        Vec3 from = startsAt(held, target);
        Vec3 motion = wayTo(from, target, held.speed, held.shot.getGravity());
        moves(held.shot, from, motion);
        FightLog.note(held.player, "Ricochet: " + held.shot.getName().getString() + " goes into " + target.getName().getString() + ".");
        if (EnergySkill.SCATTER.has(held.player) && SentShot.isSimple(held.shot)) {
            splits(held, from, motion);
        }
    }

    /**
     * Scatter, a variation: the shot leaves as three needles side by side, the middle one on the way it would have gone alone. Each does a part of
     * its damage. The two others are nobody's arrows and cannot be picked up.
     */
    private static void splits(Held held, Vec3 from, Vec3 motion) {
        SentShot.Strength strength = new SentShot.Strength(SorceryConfig.ENERGY_SKILLS.scatterDamage.get().floatValue(), false, 0.0F);
        SentShot.sendsOff(held.shot, strength);
        CompoundTag written = SentShot.written(held.shot);
        float turn = (float) Math.toRadians(SorceryConfig.ENERGY_SKILLS.scatterDegrees.get());
        List<Projectile> needles = new ArrayList<>();
        for (float side : new float[] {-turn, turn}) {
            Projectile needle = SentShot.madeFrom(held.shot.getType(), written, held.player);
            if (needle != null) {
                if (needle instanceof AbstractArrow arrow) {
                    arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                }
                moves(needle, from, motion.yRot(side));
                SentShot.sendsOff(needle, strength);
                held.player.level().addFreshEntity(needle);
                needles.add(needle);
            }
        }
        if (!needles.isEmpty()) {
            SpecialFx.shotScatters(held.player, needles, from);
        }
    }

    /** Which way and how fast a shot has to start here to meet him: at where he will be when it is there. */
    static Vec3 wayTo(Vec3 from, LivingEntity target, double speed, double gravity) {
        Vec3 to = middleOf(target).subtract(from);
        double ticks = RicochetRules.to(to.horizontalDistance(), to.y, speed, gravity).ticks();
        // Of a player the server knows only what his client says.
        Vec3 step = (target instanceof Player ? target.getKnownMovement() : target.position().subtract(target.xo, target.yo, target.zo)).multiply(1.0, 0.0, 1.0);
        // Farther in one tick is no walk.
        Vec3 there = step.length() > MOST_IN_A_TICK ? to : to.add(step.scale(ticks));
        RicochetRules.Start start = RicochetRules.to(there.horizontalDistance(), there.y, speed, gravity);
        return there.multiply(1.0, 0.0, 1.0).normalize().scale(start.over()).add(0.0, start.up(), 0.0);
    }

    /**
     * Mostly his arm. When the enemy is so near that the shot would start inside him and hit nothing, or so far to the side that it would cross the
     * player's own body, it starts in the middle of the player: nothing hits the body it starts in.
     */
    private static Vec3 startsAt(Held held, LivingEntity target) {
        Vec3 middle = new Vec3(held.player.getX(), held.arm.y, held.player.getZ());
        Vec3 way = target.position().subtract(held.player.position()).multiply(1.0, 0.0, 1.0).normalize();
        boolean pastHisBody = way.dot(SpecialPaths.ahead(held.player.getYRot())) < PAST_HIS_BODY;
        return pastHisBody || target.getBoundingBox().inflate(HITS_BESIDE).contains(held.arm) ? middle : held.arm;
    }

    private static Vec3 middleOf(LivingEntity target) {
        return target.position().add(0.0, target.getBbHeight() * AT_THE_CHEST, 0.0);
    }

    /** Puts it at this place with this way ahead of it, turned that way at once: by itself an arrow takes ten ticks to turn round. */
    static void moves(Projectile shot, Vec3 place, Vec3 motion) {
        shot.setPos(place.subtract(0.0, shot.getBbHeight() / 2.0, 0.0));
        shot.setDeltaMovement(motion);
        shot.setYRot((float) Math.toDegrees(Mth.atan2(motion.x, motion.z)));
        shot.setXRot((float) Math.toDegrees(Mth.atan2(motion.y, motion.horizontalDistance())));
        shot.yRotO = shot.getYRot();
        shot.xRotO = shot.getXRot();
        // The clients have to hear of it at once.
        shot.hasImpulse = true;
        shot.hurtMarked = true;
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        return !EnergySkill.RICOCHET.canPay(player) ? "too little energy: a parried shot goes aside"
            : SkillKey.isOn(player) ? "the next parried shot flies back to the shooter" : "ready; needs the skill key";
    }
}
