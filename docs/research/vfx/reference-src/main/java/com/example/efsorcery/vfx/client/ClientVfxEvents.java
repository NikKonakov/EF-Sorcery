package com.example.efsorcery.vfx.client;

import com.example.efsorcery.vfx.SorceryParticles;
import com.example.efsorcery.vfx.SorceryVfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** All client event wiring for the VFX module. */
public final class ClientVfxEvents {
    private ClientVfxEvents() {}

    /** 1.0 on "All", 0.5 on "Decreased", 0.2 on "Minimal", times the mod's own "particles" setting. */
    public static float particleDensity() {
        ParticleStatus status = Minecraft.getInstance().options.particles().get();
        float vanilla = switch (status) {
            case ALL -> 1.0F;
            case DECREASED -> 0.5F;
            case MINIMAL -> 0.2F;
        };
        return vanilla * SorceryClientConfig.particles();
    }

    @EventBusSubscriber(modid = SorceryVfx.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void registerParticles(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(SorceryParticles.CE_EMBER.get(), EmberParticle.Provider::new);
        }

        @SubscribeEvent
        public static void registerGuiLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(SorceryVfx.id("screen_flash"), ScreenFlash::render);
        }
    }

    @EventBusSubscriber(modid = SorceryVfx.MODID, value = Dist.CLIENT)
    public static final class GameBus {
        @SubscribeEvent
        public static void clientTick(ClientTickEvent.Post event) {
            CameraShake.tick();
            ScreenFlash.tick();
            ZoneAuraFx.tick();
            CombatMusic.tick();
        }

        @SubscribeEvent
        public static void selectMusic(SelectMusicEvent event) {
            CombatMusic.onSelectMusic(event);
        }

        @SubscribeEvent
        public static void cameraAngles(ViewportEvent.ComputeCameraAngles event) {
            CameraShake.apply(event);
        }

        @SubscribeEvent
        public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            CameraShake.clear();
            ScreenFlash.clear();
            ZoneAuraFx.clear();
            CombatMusic.clear();
        }
    }
}
