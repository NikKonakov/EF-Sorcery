package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.combat.Pushes;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialEffects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;

/**
 * Rebound: an enemy whom a blow of the player has sent flying, and whom a wall stops, comes
 * back from the wall bent over, in front of his fists, and the series may go on. It works by itself and takes its price for
 * each bounce; one throw gives one bounce. In the open, with too little energy, or when he only stumbles against the wall,
 * nothing happens and nothing is paid.
 * <p>
 * How it is noticed: a blow of the player marks whom it hurt for a short while ({@link Thrown}). In every tick of that
 * while the speed he goes into the tick with is remembered, and when the game then says that a wall has stopped him
 * ({@code horizontalCollision}) and that speed was a flight, he bounces. The Shoulder Shove, which stuns at a wall by itself
 * ({@code special/AgainstTheWall}), asks {@link #bounces} first: with the price in the bar he comes back instead. The sweep
 * of an Outburst marks nobody.
 */
public final class Rebound {
    private Rebound() {}

    /**
     * Somebody a blow of a player has just hurt, for as long as a wall may send him back.
     *
     * @param by        the player; nobody ({@code NIL}) once a wall has sent him back for this blow
     * @param ticksLeft ticks in which a wall still counts
     * @param x         the speed he went into his last tick with, in blocks a tick
     * @param z         the same along the other axis
     */
    public record Thrown(UUID by, int ticksLeft, double x, double z) {
        /** Nobody threw him. */
        public static final Thrown NONE = new Thrown(Util.NIL_UUID, 0, 0.0, 0.0);
    }

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(Rebound::afterHeIsHurt);
        NeoForge.EVENT_BUS.addListener(Rebound::beforeHisTick);
        NeoForge.EVENT_BUS.addListener(Rebound::afterHisTick);
    }

    private static void afterHeIsHurt(LivingDamageEvent.Post event) {
        // The sweep of an Outburst marks nobody: it is the tool to get away, and a wall must not bring them back.
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player && !Outburst.isSweeping(player)) {
            marks(player, event.getEntity());
        }
    }

    /**
     * Server. A blow of this player has hurt him: from now on, for a moment, a wall sends him back. Other players are not
     * marked. Somebody who is marked already keeps the speed that is remembered of him.
     */
    public static void marks(ServerPlayer player, LivingEntity target) {
        int ticks = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.reboundWithinSeconds.get());
        if (ticks > 0 && target.isAlive() && !(target instanceof Player) && EnergySkill.REBOUND.has(player)) {
            Thrown before = target.hasData(SorceryAttachments.THROWN) ? target.getData(SorceryAttachments.THROWN) : Thrown.NONE;
            target.setData(SorceryAttachments.THROWN, new Thrown(player.getUUID(), ticks, before.x(), before.z()));
        }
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
        target.setData(SorceryAttachments.THROWN, new Thrown(thrown.by(), thrown.ticksLeft(), speed.x, speed.z));
    }

    private static void afterHisTick(EntityTickEvent.Post event) {
        if (!event.getEntity().hasData(SorceryAttachments.THROWN) || !(event.getEntity() instanceof LivingEntity target) || target.level().isClientSide()) {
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
        target.setData(SorceryAttachments.THROWN, new Thrown(thrown.by(), thrown.ticksLeft() - 1, thrown.x(), thrown.z()));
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
                || !(Pushes.strength(patch, blocks) > 0.0F) || !EnergySkill.REBOUND.pay(player)) {
            return false;
        }
        // The rest of his time he is "bounced": no second bounce, and no stun of the Shoulder Shove at the wall he comes from.
        target.setData(SorceryAttachments.THROWN, new Thrown(Util.NIL_UUID, Math.max(2, target.getData(SorceryAttachments.THROWN).ticksLeft()), 0.0, 0.0));
        float seconds = SorceryConfig.ENERGY_SKILLS.reboundStunSeconds.get().floatValue();
        // The stun is part of the attack: the series may go on. Before the stun itself, as HoldStun asks.
        HoldStun.goesOn(player, target, seconds);
        Stuns.bendOver(target, seconds);
        // Straight back from the wall, with nothing left of the way into it.
        target.setDeltaMovement(0.0, target.getDeltaMovement().y, 0.0);
        SpecialEffects.push(target, blocks, target.position().add(goes));
        SpecialFx.cameBack(player, target, goes);
        FightLog.note(player, "Rebound: " + target.getName().getString() + " came back from the wall.");
        return true;
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        return EnergySkill.REBOUND.canPay(player) ? "ready: a wall sends a thrown enemy back" : "too little energy";
    }
}
