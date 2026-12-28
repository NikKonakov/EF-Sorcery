package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Powerhouse's special out of a run in the Zone (the author took it from the film, Dec 28): he stamps, goes down behind his shoulder and runs. Every enemy he
 * meets is pushed ahead of him, bent over the shoulder, and hurt by nothing yet. Then he plants his foot, and both fists throw the whole heap apart. The nearest one
 * gets the Black Flash. It is his move for a crowd.
 * <p>
 * Whoever cannot be stunned, a golem for example, and whoever holds his guard up is not taken along: there he stops and strikes at once, and a guard stops the fists.
 * A wall stops him too. With Focus the key gives the dropkick of everywhere. What it shares with the other moves of the Zone is in {@link ZoneForm}.
 * <p>
 * Server only, but for {@link #letsHimThrough}; the way is {@link SpecialPaths#runsInTheZone}, the times are in {@link ZoneRollerRules}.
 */
public final class ZoneRoller extends ZoneForm {

    /** Blocks to the middle of somebody he meets, and how far beside the line. */
    private static final double MEETS_FROM = 1.9;
    private static final double BESIDE = 0.95;
    /** Whoever has slipped so far aside does not belong to the heap any more. */
    private static final double LOST_BESIDE = 1.6;
    /** Nearer than this to his middle, and something behind that one keeps him from being pushed on. */
    private static final double PINNED = 0.6;
    /** Each one is held from the moment he is met until the fists have come. */
    private static final float HELD_AFTER_THE_RUN = 0.6F;
    /** Seconds out of any picture of the run into the first one of the blow. */
    private static final float STOPS_SHORT = 0.10F;
    private static final double FOOT_AHEAD = 0.35;
    private static final double STAMP_BREAKS = 1.2;
    private static final double PUSH_BREAKS = 1.0;
    private static final int STEP_CRACKS = 2;
    /** A body against the shoulder, and no blow yet. */
    private static final float MET_VOLUME = 0.6F;

    private boolean stamped;
    private int steps;
    private boolean strikes;
    @Nullable private LivingEntity stopsHim;

    ZoneRoller() {
        super(ZoneMove.ROLLER, SorcerySpecials.ZONE_ROLLER);
    }

    /** Both sides. Is he somebody the shoulder takes along, or passes, and no obstacle? The server alone knows whether he holds a guard of Epic Fight. */
    public static boolean letsHimThrough(LivingEntity other) {
        return (Stuns.canBeStunned(other) || Stuns.onlyStandsStill(other)) && !other.isBlocking();
    }

    @Override
    String words() {
        return "the shoulder first, and everybody he meets goes along, in place of the dropkick";
    }

    @Override
    void goesOn(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        if (strikes) {
            if (time < ZoneRollerRules.GATHERS) {
                Ramming.keepAhead(patch, cast, place -> ZoneRollerRules.runsOn(place, time));
            }
            return;
        }
        if (stands) {
            if (!stamped && time >= ZoneRollerRules.STAMPS - 0.001F) {
                stamped = true;
                FloorWave.crack(player, foot(patch), STAMP_BREAKS);
            }
            if (time < ZoneRollerRules.SETS_OUT - 0.001F) {
                return;
            }
            FloorWave.crack(player, player.position(), PUSH_BREAKS);
            hasStood(player);
        }
        if (ZoneRollerRules.stepsUntil(time) > steps) {
            steps = ZoneRollerRules.stepsUntil(time);
            FloorWave.crackUnderAFoot(player, foot(patch), STEP_CRACKS);
        }
        stopsHim = takesAlong(patch, cast, time);
        Ramming.keepAhead(patch, cast, ZoneRollerRules::keptAhead);
        boolean isHeldUp = isTheHeapAgainstAWall(patch, cast) || isHeldUp(player, cast);
        if (stopsHim != null || isHeldUp || time >= ZoneRollerRules.STRIKES_AT_LAST - 0.001F) {
            strikes = true;
            cast.tookOff = player.position();
            cast.target = null;
            plays(patch, cast, SorcerySpecials.ZONE_ROLLER_BLOW, stopsHim != null || isHeldUp ? STOPS_SHORT : null);
            FightLog.note(player, (stopsHim != null ? stopsHim.getName().getString() + " stops him" : isHeldUp ? "Something holds him up" : "He plants his foot")
                + ": both fists. Taken along: " + cast.carried.size() + ".");
        }
    }

    private static Vec3 foot(ServerPlayerPatch patch) {
        return patch.getOriginal().position().add(SpecialPaths.ahead(patch.getYRot()).scale(FOOT_AHEAD));
    }

    /** Everybody on the way whom he has not met yet. @return who does not let him through; null for nobody */
    @Nullable
    private static LivingEntity takesAlong(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        for (LivingEntity other : FloorWave.inFrontOf(player, player.position(), patch.getYRot(), MEETS_FROM, 0.0)) {
            if (cast.carried.contains(other) || !other.isPickable()
                    || SpecialPaths.isAhead(other, player.position(), patch.getYRot(), BESIDE).filter(there -> there.blocks() <= MEETS_FROM).isEmpty()) {
                continue;
            }
            if (!letsHimThrough(other) || SpecialBlows.isGuardingAgainst(other, player)) {
                return other;
            }
            if (isAnEnemy(player, other) && !Stuns.isKnockedDown(other)) {
                // Whoever has been held for so long that it is his turn is pushed all the same, on his feet.
                Stuns.bendOver(other, ZoneRollerRules.ENDS - time + HELD_AFTER_THE_RUN);
                cast.carried.add(other);
                player.level().playSound(null, other, SorcerySounds.HIT_MASSIVE_BODY.get(), SoundSource.PLAYERS, MET_VOLUME, 1.0F);
            }
        }
        return null;
    }

    /**
     * Those whom he can push no further. A corner that holds one of several only takes that one out of the heap; when nobody is left in front of him, it stands
     * against a wall, and there the fists have to come before he runs into it.
     */
    private static boolean isTheHeapAgainstAWall(ServerPlayerPatch patch, SpecialCast cast) {
        cast.carried.removeIf(other -> !other.isAlive());
        List<LivingEntity> pushed = cast.carried.stream().filter(other -> SpecialPaths.isAhead(other, patch.getOriginal().position(), patch.getYRot(), LOST_BESIDE)
            .filter(there -> there.blocks() >= PINNED).isPresent()).toList();
        if (pushed.isEmpty()) {
            return !cast.carried.isEmpty();
        }
        cast.carried.retainAll(pushed);
        return false;
    }

    /** For the two fists: everybody of the heap, every other enemy and whoever has stopped him. */
    static boolean isMeantFor(ServerPlayer player, SpecialCast cast, LivingEntity other) {
        return cast.carried.contains(other) || hasStopped(cast, other) || isAnEnemy(player, other);
    }

    /** Has he had to stop at this one? */
    static boolean hasStopped(SpecialCast cast, LivingEntity other) {
        return cast.form instanceof ZoneRoller roller && roller.stopsHim == other;
    }

    /** Villagers, pets and grazing animals he runs past. */
    private static boolean isAnEnemy(ServerPlayer player, LivingEntity other) {
        return FloorWave.isEnemyOf(player, other) || other instanceof Player && ShadowWay.mayBeHurt(player, other);
    }
}
