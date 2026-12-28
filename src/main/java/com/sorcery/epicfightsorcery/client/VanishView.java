package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import com.sorcery.epicfightsorcery.combat.special.VanishRules;
import com.sorcery.epicfightsorcery.combat.special.Vanishing;
import com.sorcery.epicfightsorcery.combat.special.ZoneShadow;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.mixin.client.CameraInvoker;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * What is seen when the Brawler vanishes, out of a run or from a shot, and the Trickster with two daggers ({@link Vanishing}). Nobody draws him while he is gone,
 * and nobody draws whoever is in the middle of a quick dodge aside ({@link DefenseStep#isOutOfSight}). His own player's camera is not
 * cut to the other place: it glides after him in a quarter of a second, and with an enemy there it turns to that enemy meanwhile,
 * or the next punch would go away from him.
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class VanishView {

    /** More than this between two pictures while he vanishes is the jump to the other place, and no step of his. */
    private static final double A_JUMP = 1.0;
    private static final float TICKS_A_SECOND = 20.0F;

    /** Where his eyes were in the last picture. */
    @Nullable
    private static Vec3 eyes;
    /** From the new place back to where the camera was when he jumped, and when that was. */
    private static Vec3 behind = Vec3.ZERO;
    private static float jumpedAt;
    /** Degrees the view is to turn, how much of it is done, 0 to 1, and when it began. */
    private static float turn;
    private static float turned = 1.0F;
    private static float turnsSince;
    private static boolean wasBehind;

    public VanishView() {
        // Before Epic Fight, which draws him itself and does not ask Minecraft.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, VanishView::beforeDrawn);
    }

    private static void beforeDrawn(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(event.getEntity(), LivingEntityPatch.class);
        if (patch != null && isUnseen(patch)) {
            event.setCanceled(true);
        }
    }

    /** Is nobody to see this one right now? What burns on him is not drawn then either. */
    public static boolean isUnseen(LivingEntityPatch<?> patch) {
        return Vanishing.isGone(patch) || DefenseStep.isOutOfSight(patch) || !(patch.getOriginal() instanceof LocalPlayer) && Vanishing.isStillOnHisWay(patch);
    }

    /** Does the own player's camera still glide after him? What hangs on it moves with it, and that is no speed of a fist. */
    public static boolean isGliding() {
        return behind != Vec3.ZERO;
    }

    /** The camera has its place for this picture. Called by {@code GameRendererMixin}. */
    public static void afterCameraPlaced(Camera camera, float partialTick) {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch == null || camera.getEntity() != patch.getOriginal()) {
            eyes = null;
            behind = Vec3.ZERO;
            turned = 1.0F;
            return;
        }
        LocalPlayer player = patch.getOriginal();
        float now = player.tickCount + partialTick;
        Vec3 eyesNow = player.getEyePosition(partialTick);
        if (eyes != null && Vanishing.isGone(patch) && !ZoneShadow.isOnHisWay(patch) && eyesNow.distanceTo(eyes) > A_JUMP) {
            behind = eyes.subtract(eyesNow);
            jumpedAt = now;
        }
        eyes = eyesNow;
        turnToTheEnemy(patch, player, now);
        float left = 1.0F - VanishRules.viewDone((now - jumpedAt) / TICKS_A_SECOND);
        // A new world counts his ticks anew.
        if (left <= 0.0F || now < jumpedAt) {
            behind = Vec3.ZERO;
        }
        if (behind != Vec3.ZERO) {
            ((CameraInvoker) camera).sorcery$setPosition(camera.getPosition().add(behind.scale(left)));
        }
    }

    private static void turnToTheEnemy(LocalPlayerPatch patch, LocalPlayer player, float now) {
        boolean isBehind = Vanishing.isBehindTheEnemy(patch);
        if (isBehind && !wasBehind && (Vanishing.isBehindWithDaggers(patch) ? SorceryConfig.WEAPON.daggersTurnView : SorceryConfig.STRENGTHENED.vanishTurnsView).get()) {
            // The body looks at the enemy already.
            turn = Mth.wrapDegrees(patch.getYRot() - player.getYRot());
            turned = 0.0F;
            turnsSince = now;
        }
        wasBehind = isBehind;
        if (turned < 1.0F) {
            float done = now < turnsSince ? 1.0F : VanishRules.viewDone((now - turnsSince) / TICKS_A_SECOND);
            RoundCamera.turnTheView(patch, (done - turned) * turn);
            turned = done;
        }
    }
}
