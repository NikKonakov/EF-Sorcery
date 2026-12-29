package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Follows the one clip of a special for which an effect was sent. An effect of the wind-up or of the blow has to end when the move is
 * broken off, and only the clip on the body tells the client that.
 */
final class MoveClip {

    /** The clip and the packet are sent in one tick, but a client may start the clip a little later. */
    private static final float MAY_COME_LATE = 0.25F;

    private final Player player;
    private final LivingEntityPatch<?> patch;
    private final ResourceLocation id;
    private boolean began;

    private MoveClip(Player player, LivingEntityPatch<?> patch, ResourceLocation id) {
        this.player = player;
        this.patch = patch;
        this.id = id;
    }

    /** Empty when this client does not see the player. */
    static Optional<MoveClip> of(@Nullable Entity player, Optional<ResourceLocation> clip) {
        LivingEntityPatch<?> patch = player == null ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        return patch != null && player instanceof Player somebody ? clip.map(id -> new MoveClip(somebody, patch, id)) : Optional.empty();
    }

    Player player() {
        return player;
    }

    /** The clip, when he plays it in this picture. */
    Optional<AttackAnimation> playing() {
        boolean plays = DrawnEffects.isThere(player) && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof AttackAnimation attack && id.equals(attack.getRegistryName());
        began |= plays;
        return plays ? Optional.of((AttackAnimation) patch.getAnimator().getPlayerFor(null).getRealAnimation().get()) : Optional.empty();
    }

    /** He has gone on to something else, or the move was broken off. Ask {@link #playing} first. */
    boolean isOver(float sinceTheEffect) {
        return !DrawnEffects.isThere(player) || (began ? playing().isEmpty() : sinceTheEffect > MAY_COME_LATE);
    }

    /** How far the clip is, in its own seconds; 0 while he still blends into it. */
    float seconds() {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
    }

    /** What strikes at this moment of the clip. */
    static Set<Limb> strikesWith(AttackAnimation clip, float seconds) {
        return LimbPlace.thatStrike(clip.getPhaseByTime(seconds).colliders).stream().map(Limb::of).collect(Collectors.toCollection(() -> EnumSet.noneOf(Limb.class)));
    }

    Pose pose(float partialTick) {
        return patch.getAnimator().getPose(partialTick);
    }

    /** The pose the clip has at another moment of its own. */
    Pose poseAt(AttackAnimation clip, float seconds) {
        return clip.getPoseByTime(patch, seconds, 1.0F);
    }

    Vec3 place(Limb limb, Pose pose, double share, float partialTick) {
        return limb.at(patch, pose, share, partialTick);
    }

    /** The lowest place of a limb, at his body also in first person. */
    Vec3 footOf(Limb limb, float partialTick) {
        return LimbPlace.end(patch, pose(partialTick), limb.lower(), partialTick);
    }

    /** The fire of the Focus is on his limbs: that is the picture of this blow, and torn air would be a second one. */
    boolean burns() {
        return SorceryPlayers.view(player).energy() != EnergyShown.NONE;
    }

    /** He is out of sight, the camera still glides after him, or the picture belongs to a Black Flash. */
    boolean isHidden(float partialTick) {
        return VanishView.isUnseen(patch) || LimbPlace.isHisOwnView(player) && VanishView.isGliding() || BlackFlashView.isHeldBy(player, partialTick)
            || BlackFlashView.hidesEnergy(player, partialTick);
    }
}
