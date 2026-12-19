package com.sorcery.epicfightsorcery.world;

import com.sorcery.epicfightsorcery.command.AwakeningCommand;
import com.sorcery.epicfightsorcery.registry.SorceryItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Wires up milestone M5, "World and awakening": the Cursed Relic, the Cursed
 * mobs and the awakening.
 * <p>
 * The mod constructor calls {@link #init} once. Keeping this wiring in one
 * place means the mod's main class changes by a single line.
 */
public final class SorceryWorld {

    private SorceryWorld() {
    }

    public static void init(IEventBus modEventBus) {
        // The mod event bus carries start-up events such as registration.
        SorceryItems.REGISTRY.register(modEventBus);
        modEventBus.addListener(SorceryItems::addToCreativeTabs);

        // NeoForge.EVENT_BUS carries events of the running game.
        NeoForge.EVENT_BUS.addListener(AwakeningCommand::register);
    }
}
