package com.sorcery.epicfightsorcery.registry;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.fml.loading.LoadingModList;

/**
 * For a unit test that names an entry of a registry, such as a sound: the registries of the game are only there once the game has begun,
 * and it does not begin without a list of mods. The mod's own entries have their names then; they are not registered.
 */
public final class GameRegistries {

    private GameRegistries() {
    }

    /** Safe to call in more than one test: the game begins once. */
    public static void begin() {
        if (LoadingModList.get() == null) {
            LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }
}
