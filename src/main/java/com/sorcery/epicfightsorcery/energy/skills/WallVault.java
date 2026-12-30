package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Wall Vault: in the air beside a wall the jump key with the skill key is a kick off it. It carries him up and away, over an enemy who stands there and
 * down behind his back, and the first blow of that flight throws an enemy to the ground.
 * <p>
 * It comes before a push off the air ({@link AirPushes}), has its picture, and is carried by the same clip.
 */
public final class WallVault {
    private WallVault() {}

    /** A wall is beside him when he would touch it so many blocks further. */
    private static final double BESIDE = 0.6;
    /** The part of his body the wall has to be next to: a step or a fence is none. */
    private static final double FROM = 0.5;
    private static final double TO = 1.4;
    /** An enemy counts as standing in his way within so much of a full turn to either side: the cosine of 50 degrees. */
    private static final double IN_HIS_WAY = 0.64;
    /** He comes down so far behind an enemy, in blocks. */
    private static final double BEHIND = 1.4;
    /** Nobody flies faster than this ahead, in blocks a tick, however near the wall is to the end of its reach. */
    private static final double FASTEST = 0.9;
    private static final double STEERS = 0.12;
    private static final float QUIET = 0.35F;
    private static final float HIGH = 1.2F;
    private static final float DOWN_AND_AWAY = 1.5F;

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                look(player);
            }
        });
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(WallVault::afterHitDealt);
    }

    /** Server, once a tick: on the ground, in water or on a ladder the flight is over. Public for the GameTests. */
    public static void look(ServerPlayer player) {
        if (player.hasData(SorceryAttachments.WALL_VAULT) && (player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger())) {
            player.removeData(SorceryAttachments.WALL_VAULT);
        }
    }

    /** Both sides: could the jump key be a kick off a wall now, as far as this side knows it? The skill key is asked by whoever calls. */
    static boolean couldKick(Player player) {
        return !player.onGround() && EnergySkill.WALL_VAULT.has(player) && EnergySkill.WALL_VAULT.seemsPayable(player) && wallBeside(player, null).isPresent();
    }

    /** The wall next to his body, the one at his back or side first: he kicks off it to where he looks. @param vault knows the wall he may not take; null = any */
    private static Optional<Direction> wallBeside(Player player, @Nullable WallVaultState vault) {
        AABB body = player.getBoundingBox();
        AABB middle = new AABB(body.minX, body.minY + FROM, body.minZ, body.maxX, body.minY + TO, body.maxZ);
        Vec3 looks = Vec3.directionFromRotation(0.0F, player.getYRot());
        return Direction.Plane.HORIZONTAL.stream()
            .filter(side -> vault == null || vault.mayKick(side))
            .filter(side -> !player.level().noBlockCollision(player, middle.move(side.getStepX() * BESIDE, 0.0, side.getStepZ() * BESIDE)))
            .min(Comparator.comparingDouble(side -> looks.dot(Vec3.atLowerCornerOf(side.getNormal()))));
    }

    /**
     * Server. He has pressed the jump key in the air. Public for the GameTests.
     *
     * @return whether his leg goes out to a wall
     */
    public static boolean push(ServerPlayer player, Vec3 steersTo) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || player.onGround() || !CursedJump.isFree(patch)
                || !EnergyRules.comes(EnergySkill.WALL_VAULT.has(player), SkillKey.isOn(player), EnergySkill.WALL_VAULT.canPay(player))) {
            return false;
        }
        WallVaultState vault = player.getData(SorceryAttachments.WALL_VAULT);
        Optional<Direction> wall = wallBeside(player, vault);
        if (wall.isEmpty()) {
            return false;
        }
        vault.asks(wall.get());
        CursedJump.state(player).pushesTowards(steersTo.x, steersTo.z);
        patch.playAnimationSynchronized(isAtHisRight(player, wall.get()) ? SorceryBodyClips.AIR_PUSH_RIGHT : SorceryBodyClips.AIR_PUSH_LEFT, 0.0F);
        return true;
    }

    private static boolean isAtHisRight(Player player, Direction wall) {
        return Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F).dot(Vec3.atLowerCornerOf(wall.getNormal())) >= 0.0;
    }

    /** Server, called by the clip before a push off the air. @return true when the leg went out to a wall and not to the air */
    static boolean meets(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        Optional<Direction> asked = player.getExistingData(SorceryAttachments.WALL_VAULT).flatMap(WallVaultState::kicks);
        if (asked.isEmpty()) {
            return false;
        }
        CursedJumpState state = CursedJump.state(player);
        if (!state.takesThePush() || player.onGround() || !EnergySkill.WALL_VAULT.pay(player)) {
            return true;
        }
        Direction wall = asked.get();
        Vec3 away = Vec3.atLowerCornerOf(wall.getOpposite().getNormal());
        double blocks = SorceryConfig.ENERGY_SKILLS.wallVaultBlocks.get();
        Optional<LivingEntity> foe = inHisWay(player, away);
        Vec3 ahead = foe.map(enemy -> over(player, enemy, blocks))
            .orElseGet(() -> away.scale(SorceryConfig.ENERGY_SKILLS.wallVaultAhead.get()).add(new Vec3(state.steersX(), 0.0, state.steersZ()).scale(STEERS)));
        AirPushes.lifts(player, state, new Vec3(ahead.x, CursedJumpRules.speedFor(blocks), ahead.z), blocks);
        player.getData(SorceryAttachments.WALL_VAULT).flies(wall);
        SpecialFx.pushesOffTheAir(player, isAtHisRight(player, wall));
        EnergyVoice.pushesOff(player, QUIET, HIGH);
        FightLog.note(player, "Wall vault: off the wall to the " + wall.getName() + foe.map(enemy -> ", behind " + enemy.getName().getString()).orElse("") + ".");
        return true;
    }

    /** The nearest enemy where the wall throws him. */
    private static Optional<LivingEntity> inHisWay(ServerPlayer player, Vec3 away) {
        double reach = SorceryConfig.ENERGY_SKILLS.wallVaultReach.get();
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach, reach / 2.0, reach),
                other -> other.isAlive() && BlowTargets.isEnemy(player, other) && level(other, player).length() <= reach
                    && level(other, player).normalize().dot(away) >= IN_HIS_WAY)
            .stream().min(Comparator.comparingDouble(player::distanceToSqr));
    }

    private static Vec3 level(LivingEntity to, Player from) {
        return new Vec3(to.getX() - from.getX(), 0.0, to.getZ() - from.getZ());
    }

    /** The speed ahead that brings him down behind this enemy. */
    private static Vec3 over(ServerPlayer player, LivingEntity enemy, double blocks) {
        Vec3 way = level(enemy, player);
        double speed = JumpAtEnemyRules.aheadFor(way.length() + BEHIND, enemy.getY() - player.getY(), blocks);
        return way.normalize().scale(Math.min(FASTEST, speed));
    }

    /** Server. The first blow of the flight throws whom it meets to the ground, away from him. */
    private static void afterHitDealt(DealDamageEvent.Post event) {
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player && event.getModifiedDamage() > 0.0F && player.hasData(SorceryAttachments.WALL_VAULT)
                && player.getData(SorceryAttachments.WALL_VAULT).isFlying() && OrdinaryBlow.isIt(event.getEntityPatch(), event.getDamageSource())) {
            strikes(player, event.getTarget());
        }
    }

    /** Public for the GameTests. */
    public static void strikes(ServerPlayer player, LivingEntity target) {
        if (!player.getExistingData(SorceryAttachments.WALL_VAULT).map(WallVaultState::takesTheStrike).orElse(false)) {
            return;
        }
        boolean falls = Stuns.knockDown(target);
        SpecialEffects.push(target, DOWN_AND_AWAY, player.position());
        FightLog.add(player, "Wall vault: the blow out of it" + (falls ? " throws them down" : " meets"), "Target " + target.getName().getString() + ", knocked down: " + falls + ".");
    }

    /** For the test panel ({@link EnergyPanel}). */
    static String panelWords(ServerPlayer player) {
        return player.getExistingData(SorceryAttachments.WALL_VAULT).filter(WallVaultState::isFlying).isPresent() ? "off a wall" : "jump beside a wall";
    }
}
