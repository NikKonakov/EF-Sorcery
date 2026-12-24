package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.fist.StruckPose;
import net.minecraft.client.player.Input;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * After a blow the player's legs wait for a moment although a movement key is held, so that the
 * {@link StruckPose struck pose} is seen (the author's rule of 2026-12-24).
 * <p>
 * Epic Fight has a lock for walking, but it locks jumping, crouching and eating too, and those have to end
 * the pose at once. So only the two numbers of the walk are set to zero here. The keys themselves stay as
 * they are: a dodge out of the pose reads its direction from them.
 * <p>
 * Client only: the keys exist only here. {@code dist = Dist.CLIENT} makes NeoForge load this class only on
 * a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class LegsInThePose {

    public LegsInThePose() {
        NeoForge.EVENT_BUS.addListener(LegsInThePose::onMovementInput);
    }

    /** Once a tick, after the game has read the keys and before it moves the player. */
    private static void onMovementInput(MovementInputUpdateEvent event) {
        Input input = event.getInput();
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        // A jump goes where the keys say, from its first moment.
        if (patch == null || patch.getOriginal() != event.getEntity() || input.jumping || input.shiftKeyDown
                || event.getEntity().isPassenger() || !StruckPose.holdsTheLegs(patch)) {
            return;
        }
        input.leftImpulse = 0.0F;
        input.forwardImpulse = 0.0F;
    }
}
