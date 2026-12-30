package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.rules.HeldStill;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.rules.Pushes;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.skills.ReboundRules.AtTheWall;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Rebound: an enemy whom a blow of the player has sent flying, and whom a wall stops, comes
 * back from the wall bent over, in front of his fists, and the series may go on. It needs the skill key, in the
 * blow that throws him or at the wall, and takes its price for each bounce; one throw gives one bounce. In the open, with too little energy, or when he only stumbles against the wall,
 * nothing happens and nothing is paid.
 * <p>
 * How it is noticed: a blow of the player, or a skill of his that throws, marks whom it hurt for a short while ({@link Thrown}).
 * An arrow, a trident and what only pricks, like thorns, mark nobody. In every tick of that
 * while the speed he goes into the tick with is remembered, and when the game then says that a wall has stopped him
 * ({@code horizontalCollision}) and that speed was a flight, he bounces. The Shoulder Shove, which stuns at a wall by itself
 * ({@code combat/special/AgainstTheWall}), asks {@link #bounces} first: with the price in the bar he comes back instead. The sweep
 * of an Outburst marks nobody.
 * <p>
 * The wall meets him like a blow (the author: a stop frame, then he flies off "at 90 degrees from the wall", and "no rebound out of a rebound"): his picture
 * stands for a moment and he hangs there, only he and not the player. Then he flies straight away from the wall, however he came ({@link ReboundRules}). Whoever
 * only grazes a wall slides on. After it no wall sends him back again until he has stood free of stuns for a while, whatever hits him meanwhile. A tester can have
 * the first form of it: back the way he came, at once, and again after the next blow.
 */
public final class Rebound {
    private Rebound() {}

    private static final TriedForm OFF_THE_WALL = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.reboundOffTheWall.get());

    /** A wall is one when it is so near on his way, in blocks: the Shoulder Shove asks for it a little before he touches it. */
    private static final double TOUCHES = 0.4;

    /**
     * Somebody a blow of a player has just hurt, for as long as a wall may send him back.
     *
     * @param by        the player; nobody ({@code NIL}) once a wall has sent him back for this blow
     * @param ticksLeft ticks in which a wall still counts
     * @param x         the speed he went into his last tick with, in blocks a tick
     * @param z         the same along the other axis
     * @param asked     was the skill key on in the blow? Then the wall asks for it no more
     */
    public record Thrown(UUID by, int ticksLeft, double x, double z, boolean asked) {
        /** Nobody threw him. */
        public static final Thrown NONE = new Thrown(Util.NIL_UUID, 0, 0.0, 0.0, false);
    }

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(Rebound::afterHeIsHurt);
        NeoForge.EVENT_BUS.addListener(Rebound::beforeHisTick);
        NeoForge.EVENT_BUS.addListener(Rebound::afterHisTick);
    }

    private static void afterHeIsHurt(LivingDamageEvent.Post event) {
        // The sweep of an Outburst marks nobody: it is the tool to get away, and a wall must not bring them back.
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player && !Outburst.isSweeping(player)
                && throwsHim(event.getSource(), player)) {
            marks(player, event.getEntity());
        }
    }

    /**
     * His fists, his weapon and his specials, the energy that comes after them, the cursed jump and the stone of the Rubble. The stone is
     * named here although it flies: it is his skill and no shot.
     */
    private static boolean throwsHim(DamageSource source, ServerPlayer player) {
        return MeleeHits.isBlowOf(source, player) || source.is(DivergentFist.DAMAGE_TYPE) || source.is(JumpAtEnemy.DAMAGE_TYPE) || source.is(Rubble.DAMAGE_TYPE);
    }

    /**
     * Server. A blow of this player has hurt him: from now on, for a moment, a wall sends him back. Other players are not
     * marked. Somebody who is marked already keeps the speed that is remembered of him.
     */
    public static void marks(ServerPlayer player, LivingEntity target) {
        int ticks = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.reboundWithinSeconds.get());
        if (ticks > 0 && target.isAlive() && !(target instanceof Player) && EnergySkill.REBOUND.has(player)) {
            Thrown before = target.hasData(SorceryAttachments.THROWN) ? target.getData(SorceryAttachments.THROWN) : Thrown.NONE;
            boolean asked = StartedSkills.pierces(player) || before.asked() && before.by().equals(player.getUUID());
            target.setData(SorceryAttachments.THROWN, new Thrown(player.getUUID(), ticks, before.x(), before.z(), asked));
        }
    }

    /** Server. Does he fly straight off the wall, after a stop frame? */
    public static boolean isOffTheWall(ServerPlayer player) {
        return OFF_THE_WALL.isOn(player);
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isTurnedForTest(ServerPlayer player) {
        return OFF_THE_WALL.isTurned(player);
    }

    public static void turnForTest(ServerPlayer player) {
        OFF_THE_WALL.turn(player);
    }

    /** Server: has a wall sent him back already for the blow that marked him? Until the mark is over nothing more happens to him at a wall. */
    public static boolean hasBounced(LivingEntity target) {
        return target.hasData(SorceryAttachments.THROWN) && target.getData(SorceryAttachments.THROWN).by().equals(Util.NIL_UUID)
            && target.getData(SorceryAttachments.THROWN).ticksLeft() > 0;
    }

    private static boolean isMarkedBy(ServerPlayer player, LivingEntity target) {
        return target.hasData(SorceryAttachments.THROWN) && target.getData(SorceryAttachments.THROWN).by().equals(player.getUUID());
    }

    private static void beforeHisTick(EntityTickEvent.Pre event) {
        // The event runs for every entity on both sides; nearly always it ends at this line.
        if (event.getEntity().hasData(SorceryAttachments.THROWN) && event.getEntity() instanceof LivingEntity target && !target.level().isClientSide()) {
            remembersSpeed(target);
        }
    }

    /**
     * Before he moves in this tick: the speed he goes into it with. A push given after the blow is in it already, so somebody
     * who stands at the wall when he is struck is seen flying too.
     */
    public static void remembersSpeed(LivingEntity target) {
        Thrown thrown = target.getData(SorceryAttachments.THROWN);
        Vec3 speed = target.getDeltaMovement();
        target.setData(SorceryAttachments.THROWN, new Thrown(thrown.by(), thrown.ticksLeft(), speed.x, speed.z, thrown.asked()));
    }

    private static void afterHisTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity target) || target.level().isClientSide()) {
            return;
        }
        if (target.hasData(SorceryAttachments.AT_THE_WALL)) {
            hangsOrRests(target);
        }
        if (!target.hasData(SorceryAttachments.THROWN)) {
            return;
        }
        UUID by = target.getData(SorceryAttachments.THROWN).by();
        wallStopped(target).ifPresent(goes -> {
            if (target.level().getPlayerByUUID(by) instanceof ServerPlayer player) {
                bounces(player, target, goes);
            }
        });
    }

    /**
     * After he has moved in this tick. Counts his time down and forgets him when it is up.
     *
     * @return the way he flew, when a wall has stopped him in this tick and he went into it fast enough ({@link #remembersSpeed})
     */
    public static Optional<Vec3> wallStopped(LivingEntity target) {
        Thrown thrown = target.getData(SorceryAttachments.THROWN);
        if (thrown.ticksLeft() <= 1 || !target.isAlive()) {
            target.removeData(SorceryAttachments.THROWN);
            return Optional.empty();
        }
        target.setData(SorceryAttachments.THROWN, new Thrown(thrown.by(), thrown.ticksLeft() - 1, thrown.x(), thrown.z(), thrown.asked()));
        boolean flew = EnergyRules.fliesFastEnough(Math.hypot(thrown.x(), thrown.z()), SorceryConfig.ENERGY_SKILLS.reboundSpeed.get());
        return target.horizontalCollision && flew && !thrown.by().equals(Util.NIL_UUID)
            ? Optional.of(new Vec3(thrown.x(), 0.0, thrown.z()).normalize()) : Optional.empty();
    }

    /**
     * Server. A wall has stopped somebody this player threw: does he come back? Takes the price if he does.
     *
     * @param goes the way he flew, flat and of length 1
     */
    public static boolean bounces(ServerPlayer player, LivingEntity target, Vec3 goes) {
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        float blocks = SorceryConfig.ENERGY_SKILLS.reboundBlocks.get().floatValue();
        // Whom a push does not move does not come back either, and costs nothing.
        // One throw, one bounce: only whom a blow of this player has marked, and who has not bounced for it yet.
        if (!EnergySkill.REBOUND.has(player) || !target.isAlive() || target instanceof Player || patch == null || !isMarkedBy(player, target)
                || !asksForIt(player, target) || !(Pushes.strength(patch, blocks) > 0.0F)) {
            return false;
        }
        boolean offTheWall = isOffTheWall(player);
        Optional<ReboundRules.Way> off = offTheWall ? wayOff(target, goes) : Optional.of(new ReboundRules.Way(-goes.x, -goes.z));
        if (off.isEmpty() || offTheWall && target.hasData(SorceryAttachments.AT_THE_WALL) || !EnergySkill.REBOUND.pay(player)) {
            return false;
        }
        // The rest of his time he is "bounced": no second bounce, and no stun of the Shoulder Shove at the wall he comes from.
        target.setData(SorceryAttachments.THROWN, new Thrown(Util.NIL_UUID, Math.max(2, target.getData(SorceryAttachments.THROWN).ticksLeft()), 0.0, 0.0, false));
        float hangs = offTheWall ? HitStop.meetsAWall(player, target, SorceryConfig.ENERGY_SKILLS.reboundHangSeconds.get().floatValue()) : 0.0F;
        float seconds = hangs + SorceryConfig.ENERGY_SKILLS.reboundStunSeconds.get().floatValue();
        // The stun is part of the attack: the series may go on. Before the stun itself, as HoldStun asks.
        HoldStun.goesOn(player, target, seconds);
        Stuns.bendOver(target, seconds);
        AtTheWall at = new AtTheWall(off.get(), EnergyRules.ticks(hangs), 0);
        if (offTheWall) {
            target.setData(SorceryAttachments.AT_THE_WALL, at);
        }
        if (at.hangsStill()) {
            target.setDeltaMovement(Vec3.ZERO);
        } else {
            fliesOff(target, at.way());
        }
        SpecialFx.cameBack(player, target, goes);
        FightLog.note(player, "Rebound: " + target.getName().getString() + " came back from the wall.");
        return true;
    }

    /** With the key on in the blow, or by the time he meets the wall: he flies there for less than a second, and nobody can press it in time for both. */
    private static boolean asksForIt(ServerPlayer player, LivingEntity target) {
        return !SorceryConfig.ENERGY_SKILLS.reboundNeedsKey.get() || SkillKey.isOn(player) || target.getData(SorceryAttachments.THROWN).asked();
    }

    /** Which walls stand across his way, and where they send him. */
    private static Optional<ReboundRules.Way> wayOff(LivingEntity target, Vec3 goes) {
        return ReboundRules.off(goes.x, goes.z, isStopped(target, new Vec3(Math.signum(goes.x), 0.0, 0.0)), isStopped(target, new Vec3(0.0, 0.0, Math.signum(goes.z))));
    }

    private static boolean isStopped(LivingEntity target, Vec3 axis) {
        // What he can step onto is no wall.
        AABB body = target.getBoundingBox();
        AABB aboveAStep = body.setMinY(Math.min(body.minY + target.maxUpStep() + 0.1, body.maxY - 0.1));
        return !target.level().noCollision(target, aboveAStep.move(axis.scale(TOUCHES)));
    }

    /** With nothing left of the way into the wall. */
    private static void fliesOff(LivingEntity target, ReboundRules.Way way) {
        target.setDeltaMovement(0.0, target.getDeltaMovement().y, 0.0);
        SpecialEffects.push(target, SorceryConfig.ENERGY_SKILLS.reboundBlocks.get().floatValue(), target.position().subtract(way.x(), 0.0, way.z()));
    }

    /** Server, once a tick for somebody a wall has met. Public for the GameTests. */
    public static void hangsOrRests(LivingEntity target) {
        AtTheWall at = target.getData(SorceryAttachments.AT_THE_WALL);
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        // Whoever flies or swims never stands on the ground, and a slime has no stun of Epic Fight.
        boolean standsAsHeCan = target.onGround() || target.isNoGravity() || target instanceof FlyingMob || target.isInWater();
        boolean isHeld = !standsAsHeCan || HeldStill.isHeld(target) || patch != null && (patch.getEntityState().hurt() || patch.getEntityState().knockDown());
        Optional<AtTheWall> next = target.isAlive() ? at.next(isHeld, EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.reboundAgainSeconds.get())) : Optional.empty();
        if (at.hangsStill() && target.isAlive()) {
            target.setDeltaMovement(Vec3.ZERO);
            if (next.filter(AtTheWall::hangsStill).isEmpty()) {
                fliesOff(target, at.way());
            }
        }
        next.ifPresentOrElse(left -> target.setData(SorceryAttachments.AT_THE_WALL, left), () -> target.removeData(SorceryAttachments.AT_THE_WALL));
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        return !EnergySkill.REBOUND.canPay(player) ? "too little energy"
            : SorceryConfig.ENERGY_SKILLS.reboundNeedsKey.get() && !SkillKey.isOn(player) ? "ready; needs the skill key" : "ready: a wall sends a thrown enemy back";
    }
}
