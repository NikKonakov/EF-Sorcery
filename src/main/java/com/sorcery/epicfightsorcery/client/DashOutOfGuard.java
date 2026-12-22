package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.DashRules;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.dodge.DodgeSkill;

/**
 * Gives a Sorcerer's dash its direction when it is pressed out of a block.
 * <p>
 * Epic Fight works out where a dodge goes from the movement keys. But while the recoil of a
 * blocked hit locks walking, Epic Fight has already blanked those keys for that tick
 * ({@code ControlEngine}, "canPlayerMove"), so the dodge reads "no key" and goes straight ahead:
 * into the mob that was just blocked. Read in Epic Fight 21.17.3, {@code DodgeSkill.gatherArguments}.
 * <p>
 * This class listens to "a skill is about to be cast" on the client. For a dodge of a Sorcerer
 * during such a recoil it writes the direction again, from the keys as they are really held
 * ({@link DashRules#outOfGuard}); with no key held the dash goes backward, away from the mob.
 * The two values it writes, "direction" and "yRot", are the ones Epic Fight sends to the server
 * with the dodge. Nothing else about the dodge is changed, and outside a guard recoil the
 * listener does nothing.
 * <p>
 * Client only: the keys and the camera exist only here. {@code dist = Dist.CLIENT} makes
 * NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class DashOutOfGuard {

    public DashOutOfGuard() {
        // The same event also fires on the server when the request arrives; onCastSkill ignores that one.
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(DashOutOfGuard::onCastSkill);
    }

    private static void onCastSkill(SkillCastEvent event) {
        // Only the local player's own request, and only a dodge skill (Step or Roll).
        if (!(event.getPlayerPatch() instanceof LocalPlayerPatch patch)
                || !(event.getSkillContainer().getSkill() instanceof DodgeSkill)) {
            return;
        }
        // "Real animation": while Epic Fight blends into a clip, this is the clip it blends into.
        boolean inGuardRecoil =
            patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof GuardAnimation;
        if (!DashRules.needsOwnDirection(
                SorceryPlayers.isSorcerer(patch.getOriginal()), inGuardRecoil, patch.getEntityState().movementLocked())) {
            return;
        }
        // The key objects keep the real state of the keys; Epic Fight only blanked the movement values made from them.
        Options keys = Minecraft.getInstance().options;
        DashRules.Direction direction = DashRules.outOfGuard(
            keys.keyUp.isDown(), keys.keyDown.isDown(), keys.keyLeft.isDown(), keys.keyRight.isDown(),
            EpicFightCameraAPI.getInstance().getForwardYRot());
        // The names and meanings Epic Fight's dodge uses: 0 = forward clip, 1 = backward clip; yRot = where the body turns.
        event.getArguments().putInt("direction", direction.backward() ? 1 : 0);
        event.getArguments().putFloat("yRot", direction.yaw());
    }
}
