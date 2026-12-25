package com.sorcery.epicfightsorcery.world;

import com.sorcery.epicfightsorcery.awakening.Awakening;
import com.sorcery.epicfightsorcery.awakening.Reinforcement;
import com.sorcery.epicfightsorcery.hint.LastWords;
import com.sorcery.epicfightsorcery.registry.SorceryCreativeTabs;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import com.sorcery.epicfightsorcery.registry.SorceryItems;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.event.EpicFightEventHooks;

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
        SorceryCreativeTabs.REGISTRY.register(modEventBus);
        SorceryEntities.REGISTRY.register(modEventBus);
        modEventBus.addListener(SorceryEntities::createAttributes);
        modEventBus.addListener(SorceryEntities::registerArmatures);

        // Epic Fight's own event system. It asks for entity patches during
        // common setup, so the listeners have to be added this early.
        EpicFightEventHooks.Registry.ENTITY_PATCH.registerEvent(SorceryEntities::registerEntityPatches);
        EpicFightEventHooks.Entity.MODIFY_ATTACK_DAMAGE.registerEvent(Reinforcement::onModifyAttackDamage);

        // NeoForge.EVENT_BUS carries events of the running game.
        // LOWEST = after every other mod's listeners. A spawn that another mod vetoes, or a
        // death that another mod cancels (a revive), has then already been settled.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, CursedSpawns::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Awakening::onLivingDeath);
        // A hint at the future: now and then a dying Cursed mob says a line.
        LastWords.register(NeoForge.EVENT_BUS);
    }
}
