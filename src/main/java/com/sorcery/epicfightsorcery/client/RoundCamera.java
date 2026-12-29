package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.EyesOnHim;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * A special to the side goes round an enemy, and the player's view goes with him: it follows the enemy from the first step to the end, wherever
 * that one goes meanwhile, and the mouse only adds to it ({@link EyesOnHim}). It stops where he is, or was when he disappeared: so it
 * turns as far as the move goes round him, half a circle or less. In the Trickster's kick it stays a little to the side until the
 * foot has landed, or his own back would hide it ({@link TurnRound.Turn#aside}); in the first person there is no back. Without an
 * enemy the view turns as far as the drawing does ({@link TurnRound.Turn}).
 * <p>
 * With Epic Fight's lock-on the camera follows the enemy by itself, but the player under it does not turn while an attack plays
 * ({@code EpicFightCameraAPI.postClientTick} asks for TURNING_LOCKED). So only the player is turned here.
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class RoundCamera {

    /** Seconds in which a view that stays to the side comes round behind him, and by so many it is there before the turn of the view is over. */
    private static final float COMES_BEHIND = 0.13F;
    private static final float IS_THERE = 0.05F;

    /** How much of the turn is done in the clip that plays now, 0 to 1, and how much of it lay before the clip began. For the turn as drawn. */
    private static float done;
    private static float leftOut;
    private static boolean turns;
    /** For the eyes on the enemy; null while he goes round nobody. */
    @Nullable
    private static EyesOnHim eyes;
    private static float seenAt;

    public RoundCamera() {
        NeoForge.EVENT_BUS.addListener(RoundCamera::beforeFrame);
    }

    /** In every picture and not in every tick, as the mouse does it: the player's view is not smoothed between ticks. */
    private static void beforeFrame(RenderFrameEvent.Pre event) {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        AnimationPlayer playing = patch == null ? null : patch.getAnimator().getPlayerFor(null);
        // Null while Epic Fight still blends into the clip.
        TurnRound.Turn turn = playing != null && playing.getAnimation().get() instanceof StaticAnimation clip ? TurnRound.of(clip).orElse(null) : null;
        if (turn == null) {
            // From the kick into the ending of a miss there is a blend, and how far the view has come is remembered over it.
            if (playing == null || !playing.getAnimation().get().isLinkAnimation()) {
                turns = false;
                eyes = null;
            }
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float seconds = Mth.lerp(partialTick, playing.getPrevElapsedTime(), playing.getElapsedTime());
        Vec3 enemy = TurnRound.whereHeIs(patch.getOriginal(), partialTick).orElse(null);
        if (enemy == null) {
            eyes = null;
            turnsAsDrawn(patch, turn, seconds);
        } else {
            follows(patch, turn, enemy, seconds, partialTick);
        }
    }

    private static void turnsAsDrawn(LocalPlayerPatch patch, TurnRound.Turn turn, float seconds) {
        float now = turn.viewTurned(seconds);
        if (!turns) {
            // Out of a dodge the clip begins in the middle of the turn: what is left of the time does all of it.
            turns = true;
            leftOut = now;
            done = now;
        }
        if (now > done) {
            float step = (now - done) / (1.0F - leftOut) * turn.degrees();
            done = now;
            turnTheView(patch, step);
        }
    }

    private static void follows(LocalPlayerPatch patch, TurnRound.Turn turn, Vec3 enemy, float seconds, float partialTick) {
        float untilEnd = turn.viewUntil() - seconds;
        if (untilEnd <= 0.0F) {
            return; // He is nearly free, and the view is the player's own again.
        }
        if (eyes == null) {
            eyes = new EyesOnHim(turn.degrees(), turn.quickest());
            seenAt = seconds;
        }
        float passed = Mth.clamp(seconds - seenAt, 0.0F, 0.1F);
        seenAt = seconds;
        LocalPlayer player = patch.getOriginal();
        float bearing = TurnRound.yawTo(player.getPosition(partialTick), enemy);
        boolean fromHisEyes = Minecraft.getInstance().options.getCameraType().isFirstPerson();
        // As far as he has gone round already, so that the view does not turn the wrong way at the first step.
        float gone = Math.abs(Mth.wrapDegrees(bearing - patch.getYRot()));
        float aside = fromHisEyes || EpicFightCameraAPI.getInstance().isLockingOnTarget() ? 0.0F
            : Math.min(turn.aside(), gone) * Mth.clamp((untilEnd - IS_THERE) / COMES_BEHIND, 0.0F, 1.0F);
        turnTheView(patch, eyes.follow(viewOf(patch), bearing - Math.signum(turn.degrees()) * aside, passed, untilEnd));
    }

    private static boolean hasItsOwnCamera() {
        EpicFightCameraAPI camera = EpicFightCameraAPI.getInstance();
        return camera.isTPSMode() && !camera.isLockingOnTarget();
    }

    private static float viewOf(LocalPlayerPatch patch) {
        return hasItsOwnCamera() ? EpicFightCameraAPI.getInstance().getCameraYRot() : patch.getOriginal().getYRot();
    }

    /** Turns what the player sees by so many degrees, as the mouse does. */
    static void turnTheView(LocalPlayerPatch patch, float step) {
        LocalPlayer player = patch.getOriginal();
        player.setYRot(player.getYRot() + step);
        player.yRotO += step;
        if (hasItsOwnCamera()) {
            EpicFightCameraAPI camera = EpicFightCameraAPI.getInstance();
            camera.setCameraYRot(camera.getCameraYRot() + step);
        }
    }
}
