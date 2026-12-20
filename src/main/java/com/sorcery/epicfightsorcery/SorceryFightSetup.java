package com.sorcery.epicfightsorcery;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.fx.SorceryFx;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Switches on roadmap milestone M2, "Fight rules and Cursed Energy". It is one call in the mod
 * constructor; each M2 step adds its line here, so the entry point does not change again.
 */
final class SorceryFightSetup {
    private SorceryFightSetup() {}

    static void init() {
        // Step 2.2: who is in a real fight, and combat time per technique stage.
        CombatTracker.register(NeoForge.EVENT_BUS);
        // Step 2.4: cursed energy from hits, and its slow regeneration out of combat.
        CursedEnergy.register(NeoForge.EVENT_BUS);
        // Step 2.6: charging the Focus, its leak, and the charged hit.
        FocusCharge.register(NeoForge.EVENT_BUS);
        // After the author's review of M2: what clients are told so that they can draw effects.
        SorceryFx.register(NeoForge.EVENT_BUS);
    }
}
