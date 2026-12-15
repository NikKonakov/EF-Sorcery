package com.example.efsorcery.vfx.client.fx;

import com.example.efsorcery.vfx.client.SorceryClientConfig;
import com.example.efsorcery.vfx.client.SorceryClientConfig.Backend;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

/**
 * Picks the effects adapter from the client config ("backend": AUTO, LODESTONE, OWN_CODE).
 * Lodestone is an optional dependency: with it installed AUTO uses it, without it we fall back to own code.
 * Changing the setting in game switches the adapter on the next effect, no restart needed.
 */
public final class Vfx {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static VfxBackend backend;
    private static Backend pickedFor;

    private Vfx() {}

    public static VfxBackend get() {
        Backend wanted = SorceryClientConfig.backend();
        if (backend == null || wanted != pickedFor) {
            pickedFor = wanted;
            backend = pick(wanted);
            LOGGER.info("EF Sorcery VFX backend: {}", backend.name());
        }
        return backend;
    }

    private static VfxBackend pick(Backend wanted) {
        boolean lodestone = ModList.get().isLoaded("lodestone");
        if (wanted == Backend.LODESTONE && !lodestone) {
            LOGGER.warn("Config asks for Lodestone, but it is not installed; using own VFX code");
        }
        if (wanted != Backend.OWN_CODE && lodestone) {
            try {
                // Goes through a separate class so Lodestone classes load only when Lodestone is present.
                return LodestoneCompat.create();
            } catch (Throwable t) {
                LOGGER.warn("Lodestone found but its adapter failed to start, using own VFX code", t);
            }
        }
        return new VanillaVfxBackend();
    }
}
