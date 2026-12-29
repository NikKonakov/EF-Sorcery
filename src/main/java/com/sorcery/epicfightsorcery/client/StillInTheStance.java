package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.combat.special.StandsStill;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * In a stance that waits for a blow ({@link StandsStill}) the own player stands on the spot, and his field of view stays as it was. Epic Fight takes his
 * keys away, but what was left of the run carried him on for about a third of a block, and as the run ended the picture went in.
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class StillInTheStance {

    public static final ClientSwitch SWITCH = ClientSwitch.of("stancestill", "Still in stances",
        "In the stances of the Brawler, the Powerhouse and the plain style you stand on the spot and the picture does not go in. Off, the rest of a run carries you on");

    /** What the running and all else made of the field of view in the last tick before the stance. */
    private static float before = 1.0F;

    public StillInTheStance() {
        NeoForge.EVENT_BUS.addListener(StillInTheStance::onMovementInput);
        // After everybody else, or another mod's change would come through.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, StillInTheStance::onFieldOfView);
    }

    /** Once a tick, before the game moves the player. */
    private static void onMovementInput(MovementInputUpdateEvent event) {
        if (stands(event.getEntity())) {
            event.getEntity().setDeltaMovement(StandsStill.withoutTheRun(event.getEntity().getDeltaMovement()));
        }
    }

    /** Once a tick too. The plain game glides to this number, so the end of the stance is no jump. */
    private static void onFieldOfView(ComputeFovModifierEvent event) {
        if (stands(event.getPlayer())) {
            event.setNewFovModifier(before);
        } else {
            before = event.getNewFovModifier();
        }
    }

    private static boolean stands(Player player) {
        LocalPlayerPatch patch = SWITCH.isOn() ? EpicFightCapabilities.getCachedLocalPlayerPatch() : null;
        return patch != null && patch.getOriginal() == player && StandsStill.holds(patch);
    }
}
