package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.FeetOnTheFloor;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * He is heard as he comes down after a leap of a special, on his feet or on his back ({@link ComesDown} finds the tick). Without it whoever
 * jumped into nothing came back to the floor in silence, as if he weighed nothing.
 * <p>
 * Server only, for everybody who is near.
 */
final class ComesDownSound {
    private ComesDownSound() {}

    private static final String[] TRUNK = {"Torso", "Chest", "Head"};

    /**
     * Once a tick, after the clip has moved on.
     *
     * @param time seconds in the clip
     */
    static void tick(ServerPlayerPatch patch, SpecialCast cast, StaticAnimation playing, float time) {
        if (strikesTheFloor(cast.move)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        // The pose a client draws: what lifts the player himself is taken out of it, and is in his own height instead.
        Pose pose = playing.getPoseByTime(patch, time, 1.0F);
        Armature body = Armatures.BIPED.get();
        double up = SpecialPaths.heightAboveFloor(player, SpecialAims.MOST_ABOVE_FLOOR);
        double foot = Math.min(FeetOnTheFloor.height(pose, body, "Leg_R"), FeetOnTheFloor.height(pose, body, "Leg_L"));
        double trunk = Double.MAX_VALUE;
        for (String joint : TRUNK) {
            trunk = Math.min(trunk, FeetOnTheFloor.middleOf(pose, body, joint));
        }
        ComesDown.With with = cast.comesDown.tick(up + foot, up + trunk);
        if (with != ComesDown.With.NOTHING) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                BlowSounds.comesDown(SorceryPlayers.get(player).getFightingStyle(), with == ComesDown.With.BODY), player.getSoundSource(), 1.0F, 1.0F);
        }
    }

    /** He comes down with the blow itself, and the floor breaks under it: that is his landing. */
    private static boolean strikesTheFloor(SpecialMove move) {
        return move == SpecialMove.GROUND_BLOW || move == SpecialMove.ELBOW_DROP || move == SpecialMove.CHASE_STOMP;
    }
}
