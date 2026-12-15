package com.example.efsorcery.vfx.client;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only setup. Call from your client-side @Mod class (dist = Dist.CLIENT). */
public final class SorceryClientSetup {
    private SorceryClientSetup() {}

    public static void init(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SorceryClientConfig.SPEC);
        // Adds a "Config" button for the mod in the Mods menu, built from the spec.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
