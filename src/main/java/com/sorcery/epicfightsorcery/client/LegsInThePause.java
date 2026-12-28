package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.special.FlashCheck;
import net.minecraft.client.player.Input;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * In {@link BlowPause the pause} after a blow the player's legs wait although a movement key is held, so that
 * the struck pose is seen. So they do for a moment after a dodge of the plain
 * style, in which he gathers himself ({@link StyleDefense#holdsTheLegs}).
 * <p>
 * Epic Fight has a lock for walking, but it locks jumping, crouching and eating too, and those have to end
 * the pause at once. So only the two numbers of the walk are set to zero here. The keys themselves stay as
 * they are: a dodge out of the pause reads its direction from them.
 * <p>
 * While his blow stands in the picture of a Black Flash ({@link FlashHold#standsInABlow}) he does not move at all, and in the air he
 * does not sink: a body that slides away in a pose that does not change would look like a fault.
 * <p>
 * With a late tap he can be in his next blow already, or in none ({@link FlashHold#isHeld}). Then that one goes on, and he stands all the same
 * until the picture is over. After a special the clip itself keeps him ({@code combat/special/SpecialAnimation}).
 * <p>
 * While somebody in the Zone is about to land a Black Flash on him ({@link FlashCheck}) he neither walks nor jumps either, and he can still
 * dodge, block and strike.
 * <p>
 * Client only: the keys exist only here. {@code dist = Dist.CLIENT} makes NeoForge load this class only on
 * a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class LegsInThePause {

    public LegsInThePause() {
        NeoForge.EVENT_BUS.addListener(LegsInThePause::onMovementInput);
    }

    /** Once a tick, after the game has read the keys and before it moves the player. */
    private static void onMovementInput(MovementInputUpdateEvent event) {
        Input input = event.getInput();
        if (FlashHold.standsInABlow(event.getEntity())) {
            input.leftImpulse = 0.0F;
            input.forwardImpulse = 0.0F;
            input.jumping = false;
            input.shiftKeyDown = false;
            // On the ground the pull down stays, or the game would take him for somebody in the air.
            event.getEntity().setDeltaMovement(event.getEntity().onGround() ? new Vec3(0.0, event.getEntity().getDeltaMovement().y, 0.0) : Vec3.ZERO);
            return;
        }
        if (FlashHold.isHeld(event.getEntity())) {
            input.leftImpulse = 0.0F;
            input.forwardImpulse = 0.0F;
            input.jumping = false;
            input.shiftKeyDown = false;
            return;
        }
        if (FlashCheck.holdsHisFeet(event.getEntity())) {
            input.leftImpulse = 0.0F;
            input.forwardImpulse = 0.0F;
            input.jumping = false;
            return;
        }
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        // A jump goes where the keys say, from its first moment.
        if (patch == null || patch.getOriginal() != event.getEntity() || input.jumping || input.shiftKeyDown
                || event.getEntity().isPassenger() || !BlowPause.holdsTheLegs(patch) && !StyleDefense.holdsTheLegs(patch)) {
            return;
        }
        input.leftImpulse = 0.0F;
        input.forwardImpulse = 0.0F;
    }
}
