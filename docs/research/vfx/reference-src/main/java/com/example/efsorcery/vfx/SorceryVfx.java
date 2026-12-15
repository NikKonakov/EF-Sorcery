package com.example.efsorcery.vfx;

import com.example.efsorcery.vfx.network.SorceryNetwork;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Entry point for the VFX module. Rename the package and MODID to match your mod.
 * Call {@link #init(IEventBus)} from your @Mod constructor.
 */
public final class SorceryVfx {
    public static final String MODID = "efsorcery"; // TODO: your real mod id

    private SorceryVfx() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public static void init(IEventBus modBus) {
        SorceryParticles.PARTICLE_TYPES.register(modBus);
        SorcerySounds.SOUND_EVENTS.register(modBus);
        modBus.addListener(SorceryNetwork::register);
        NeoForge.EVENT_BUS.addListener(HitStop::onServerTick);
    }
}
