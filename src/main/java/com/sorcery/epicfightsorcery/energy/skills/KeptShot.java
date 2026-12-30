package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Arrow Catch, a variation of the {@link Ricochet}: a parried shot does not fly back at once. It waits in an orb of cursed energy at his
 * shoulder, and his next blow with the bare hand sends it off as a spear that no guard stops. After a few seconds it falls apart.
 * <p>
 * It is caught with nobody in front of him too, which the plain Ricochet cannot do. While one waits, the next parried shot flies back as without the
 * variation, and so does a shot that cannot be kept ({@link SentShot#isSimple}).
 */
public final class KeptShot {
    private KeptShot() {}

    /** How high above his feet it starts: at his chest, in the middle of his body, so that it also meets an enemy who stands close to him. */
    private static final double STARTS_AT = 1.3;
    /** How exactly he has to look at a body to aim at it, in blocks beside it. */
    private static final float LOOKS_BESIDE = 0.3F;
    /** Whom his fist points at when he looks at nobody: up to 25 degrees to the side, as cosine. */
    private static final double BEFORE_HIS_FIST = 0.906;

    /**
     * A shot in the orb. It is out of the world meanwhile.
     *
     * @param written all that it is ({@link SentShot#written})
     * @param speed   how fast it came, in blocks a tick
     * @param until   the game time at which it falls apart
     */
    public record InOrb(EntityType<?> type, CompoundTag written, double speed, long until) {}

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                look(player);
            }
        });
    }

    private static Optional<InOrb> of(ServerPlayer player) {
        return player.getExistingData(SorceryAttachments.SHOT_IN_ORB).flatMap(orb -> orb);
    }

    /** Server. Does one wait at his shoulder? */
    public static boolean waits(ServerPlayer player) {
        return of(player).isPresent();
    }

    /** Server. Would this player keep this shot? The energy is asked by the Ricochet. */
    static boolean canKeep(ServerPlayer player, Projectile shot) {
        return EnergySkill.ARROW_CATCH.has(player) && SentShot.isSimple(shot) && !waits(player);
    }

    /** Ticks from the catch until it falls apart. */
    static int ticks() {
        return EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.arrowCatchSeconds.get().floatValue());
    }

    /** Server. It has turned at his arm and goes into the orb. */
    static void keeps(ServerPlayer player, Projectile shot, double speed) {
        player.setData(SorceryAttachments.SHOT_IN_ORB, Optional.of(new InOrb(shot.getType(), SentShot.written(shot), speed, player.level().getGameTime() + ticks())));
        shot.discard();
        FightLog.note(player, "Arrow catch holds " + shot.getName().getString() + ".");
    }

    /** Server, once a tick: is its time over? Public for the GameTests. */
    public static void look(ServerPlayer player) {
        if (of(player).filter(orb -> player.level().getGameTime() >= orb.until() || !player.isAlive()).isPresent()) {
            player.removeData(SorceryAttachments.SHOT_IN_ORB);
            FightLog.note(player, "Arrow catch: the shot falls apart.");
        }
    }

    /** Server, each tick a blow can meet somebody: the first one of an ordinary blow with the bare hand sends it off. */
    public static void goesWithTheBlow(LivingEntityPatch<?> anybody, AttackAnimation attack) {
        if (anybody instanceof ServerPlayerPatch patch && waits(patch.getOriginal()) && FightingStyleEffects.ordinaryHitOf(patch, attack.getAccessor()).isPresent()) {
            goes(patch, of(patch.getOriginal()).orElseThrow());
        }
    }

    private static void goes(ServerPlayerPatch patch, InOrb orb) {
        ServerPlayer player = patch.getOriginal();
        player.removeData(SorceryAttachments.SHOT_IN_ORB);
        Projectile shot = SentShot.madeFrom(orb.type(), orb.written(), player);
        if (shot == null) {
            return;
        }
        Optional<LivingEntity> enemy = aimedAt(player, patch.getYRot());
        Vec3 from = player.position().add(0.0, STARTS_AT, 0.0);
        Vec3 motion = enemy.map(target -> Ricochet.wayTo(from, target, orb.speed(), shot.getGravity())).orElseGet(() -> player.getLookAngle().scale(orb.speed()));
        Ricochet.moves(shot, from, motion);
        SentShot.sendsOff(shot, new SentShot.Strength(SorceryConfig.ENERGY_SKILLS.arrowCatchDamage.get().floatValue(), true,
            SorceryConfig.ENERGY_SKILLS.arrowCatchStunSeconds.get().floatValue()));
        player.level().addFreshEntity(shot);
        SpecialFx.keptShotGoes(player, shot, from, motion.normalize());
        EnergyVoice.burstsOut(player);
        FightLog.note(player, "Arrow catch: " + shot.getName().getString() + " goes " + enemy.map(target -> "into " + target.getName().getString()).orElse("straight ahead") + ".");
    }

    /** The enemy he looks at, as far away as an archer may be, and otherwise the nearest one before his fist. */
    private static Optional<LivingEntity> aimedAt(ServerPlayer player, float yaw) {
        Vec3 eyes = player.getEyePosition();
        Vec3 end = eyes.add(player.getLookAngle().scale(SorceryConfig.ENERGY_SKILLS.ricochetShooterReach.get()));
        EntityHitResult seen = ProjectileUtil.getEntityHitResult(player.level(), player, eyes, end, new AABB(eyes, end).inflate(1.0),
            other -> other instanceof LivingEntity living && isTarget(player, living), LOOKS_BESIDE);
        if (seen != null) {
            return Optional.of((LivingEntity) seen.getEntity());
        }
        Vec3 ahead = SpecialPaths.ahead(yaw);
        double reach = SorceryConfig.ENERGY_SKILLS.ricochetReach.get();
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach), other -> isTarget(player, other)
                && other.distanceTo(player) <= reach && other.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize().dot(ahead) >= BEFORE_HIS_FIST)
            .stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(player)));
    }

    private static boolean isTarget(ServerPlayer player, LivingEntity other) {
        return other.isAlive() && BlowTargets.isMeant(player, other) && player.hasLineOfSight(other);
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this variation. */
    static String panelWords(ServerPlayer player) {
        return of(player).map(orb -> "a shot waits " + NumberText.oneDecimal((orb.until() - player.level().getGameTime()) / 20.0F) + " s for a blow")
            .orElse("keeps the next shot he parries with the key");
    }
}
