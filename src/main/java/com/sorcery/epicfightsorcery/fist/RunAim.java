package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import com.sorcery.epicfightsorcery.special.TurnRound;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The ordinary hit out of a run aims by itself (the author: he runs at an enemy, presses, the enemy steps a little aside, as skeletons
 * do, and the blow goes past him). At the press the server picks the enemy in front who is nearest to where the player looks, and up to a
 * moment before the blow the body turns to him; the way follows the body ({@link RunUp}). The player's own view is not turned. With nobody
 * there the hit is as it was: it goes where the player looks.
 * <p>
 * Only this hit. Whoever asks for energy strikes a harder blow and has to aim it himself, and so has a special.
 * <p>
 * The server tells whom ({@link SprintStartPayload}), and then every side turns the body by itself, from where the enemy is on
 * its own screen. The rules are in {@link RunAimRules}, the numbers in {@code style.sprint} of the config.
 */
public final class RunAim {
    private RunAim() {}

    /** In place of an entity's id: he aims at nobody. */
    public static final int NOBODY = -1;

    /** He runs on the floor: somebody this many blocks above or below him is out of his reach. */
    private static final double HIGHER_OR_LOWER = 1.5;
    /** Nearer than this there is no direction to him. */
    private static final double ON_THE_SPOT = 0.2;

    /** Both sides: where the enemy was at the press, as a yaw; no number while he aims at nobody. */
    private static final IndependentVariableKey<Float> FIRST = AnimationVariables.unsyncIndependent(animator -> Float.NaN, true);

    /** Testers who aim by themselves. By their ids, so that a death does not change it. */
    private static final Set<UUID> OFF_FOR_TEST = new HashSet<>();

    /** Server thread only, while {@link #goesAt} runs: whom the hit that begins now is meant for. */
    @Nullable
    private static LivingEntity given;

    /** For {@code testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.contains(player.getUUID());
    }

    public static void toggleForTest(ServerPlayer player) {
        if (!OFF_FOR_TEST.remove(player.getUUID())) {
            OFF_FOR_TEST.add(player.getUUID());
        }
    }

    /**
     * Server: lets a hit out of a run begin that something else has already chosen the enemy for, as the run after a Black Flash. It goes at this one and
     * at nobody nearer to the look.
     *
     * @param begin plays the clip
     */
    public static void goesAt(LivingEntity enemy, Runnable begin) {
        given = enemy;
        try {
            begin.run();
        } finally {
            given = null;
        }
    }

    /**
     * Server, at the press: whom the hit goes at. When he looks straight at somebody who is not to be aimed at, or stands too far away for it, the hit goes
     * there as before and at nobody beside him. Somebody at his shoulder is not looked at and changes nothing.
     *
     * @param reach blocks up to which the hit reaches somebody straight ahead
     */
    static Optional<LivingEntity> picks(ServerPlayer player, double reach) {
        Optional<LivingEntity> enemy = whomItGoesAt(player, reach);
        if (given == null) {
            enemy.ifPresent(other -> FightLog.note(player, "The hit out of a sprint goes at " + other.getName().getString() + "."));
        }
        return enemy;
    }

    /** The same as a question: nothing is written down. */
    static Optional<LivingEntity> whomItGoesAt(ServerPlayer player, double reach) {
        if (isOffForTest(player) || asksForEnergy(player)) {
            return Optional.empty();
        }
        if (given != null) {
            return Optional.of(given);
        }
        if (SpecialPaths.whoIsAhead(player, player.getYRot(), reach).filter(ahead -> isInFront(player, ahead.who()) && !mayBeAimedAt(player, ahead.who()))
                .isPresent()) {
            return Optional.empty();
        }
        double blocks = SorceryConfig.STYLE.sprintAimBlocks.get();
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(blocks),
            other -> mayBeAimedAt(player, other)).stream().min(Comparator.comparingDouble(other -> Math.abs(aside(player, other))));
    }

    private static boolean mayBeAimedAt(ServerPlayer player, LivingEntity other) {
        Vec3 away = other.position().subtract(player.position());
        return other.isAlive() && other.isPickable() && FloorWave.isEnemyOf(player, other) && !player.isAlliedTo(other)
            && away.horizontalDistance() <= SorceryConfig.STYLE.sprintAimBlocks.get() && Math.abs(away.y) <= HIGHER_OR_LOWER
            && isInFront(player, other) && player.hasLineOfSight(other);
    }

    private static boolean isInFront(Player player, LivingEntity other) {
        return RunAimRules.isInFront(aside(player, other), SorceryConfig.STYLE.sprintAimDegrees.get());
    }

    /** Degrees between the player's look and this one. */
    private static float aside(Player player, LivingEntity other) {
        return RunAimRules.between(player.getYRot(), TurnRound.yawTo(player.position(), other.position()));
    }

    /** Would the blow be a strengthened one, if it landed now? */
    private static boolean asksForEnergy(ServerPlayer player) {
        return FocusCharge.asksEnergy(player) && (FocusCharge.nextBlowTakes(player) || Zone.strengthenedIsFree(player));
    }

    /** Both sides, before the clip begins and after the server has told whom he goes at. */
    static void begins(LivingEntityPatch<?> patch, AnimationAccessor<? extends StaticAnimation> clip) {
        float first = target(patch).map(enemy -> TurnRound.yawTo(patch.getOriginal().position(), enemy.position())).orElse(Float.NaN);
        patch.getAnimator().getVariables().put(FIRST, clip, first);
    }

    /** Is the body held by this rule, and not by the player's look? */
    static boolean isAiming(LivingEntityPatch<?> patch, AnimationAccessor<? extends StaticAnimation> clip) {
        return !Float.isNaN(patch.getAnimator().getVariables().getOrDefault(FIRST, clip));
    }

    /**
     * Both sides, one tick of the wind-up: the body turns after him. Whoever is gone leaves him the direction he has. When the energy key goes down after the
     * press, the body turns back to the look, where a blow with energy goes.
     *
     * @param untilTheBlow seconds until the hit can land
     * @param windUp       seconds from the press until then
     */
    static void turns(LivingEntityPatch<?> patch, AnimationAccessor<? extends StaticAnimation> clip, float untilTheBlow, float windUp) {
        if (!(patch instanceof PlayerPatch<?> player) || !isAiming(patch, clip)
            || !RunAimRules.stillTurns(untilTheBlow, windUp, SorceryConfig.STYLE.sprintAimFixedSeconds.get())) {
            return;
        }
        if (aimsAt(player.getOriginal()) != NOBODY && player.getOriginal() instanceof ServerPlayer onTheServer && asksForEnergy(onTheServer)) {
            SprintStartPayload.tell(onTheServer, onTheServer.getData(SorceryAttachments.SPRINT_LEFT_OUT), NOBODY);
        }
        // Not sent: every side turns him by itself.
        if (aimsAt(player.getOriginal()) == NOBODY) {
            float look = player.getOriginal().getYRot();
            player.setModelYRot(RunAimRules.turned(player.getYRot(), look, look, 0.0), false);
            return;
        }
        float first = patch.getAnimator().getVariables().getOrDefault(FIRST, clip);
        target(patch).filter(enemy -> enemy.position().subtract(player.getOriginal().position()).horizontalDistance() > ON_THE_SPOT)
            .map(enemy -> TurnRound.yawTo(player.getOriginal().position(), enemy.position()))
            .ifPresent(to -> player.setModelYRot(RunAimRules.turned(player.getYRot(), first, to, SorceryConfig.STYLE.sprintAimFollowDegrees.get()), false));
    }

    private static int aimsAt(Player player) {
        return player.getData(SorceryAttachments.SPRINT_AIMS_AT);
    }

    private static Optional<LivingEntity> target(LivingEntityPatch<?> patch) {
        return patch.getOriginal() instanceof Player player && player.level().getEntity(aimsAt(player)) instanceof LivingEntity enemy
            && enemy.isAlive() ? Optional.of(enemy) : Optional.empty();
    }
}
