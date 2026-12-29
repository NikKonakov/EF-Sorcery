package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.combat.special.StanceEntry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/**
 * The switch between the drawn way into the stances of the Powerhouse and of the plain style and the short one from before ({@link StanceEntry}).
 * It changes what this client sees, of every player.
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class StanceEntries {

    public static final ClientSwitch SWITCH = ClientSwitch.of("stanceentry", "Stance entries",
        "The Powerhouse stamps himself into his stance and Base steps back into it. Off, both are in it at once, as before. A blow is caught from the same moment");

    public StanceEntries() {
        StanceEntry.isDrawnWhile(SWITCH::isOn);
    }
}
