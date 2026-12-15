package com.example.efsorcery.vfx.network;

import com.example.efsorcery.vfx.HitStop;
import com.example.efsorcery.vfx.client.ClientPayloadHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Payload registration plus the two server-side calls the rest of the mod uses. */
public final class SorceryNetwork {
    private SorceryNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        // Same pattern as Epic Fight's EpicFightNetworkManager: handlers run on the main client thread.
        registrar.playToClient(BlackFlashFxPayload.TYPE, BlackFlashFxPayload.STREAM_CODEC, ClientPayloadHandler::handleBlackFlash);
        registrar.playToClient(ZoneStatePayload.TYPE, ZoneStatePayload.STREAM_CODEC, ClientPayloadHandler::handleZoneState);
    }

    /**
     * Server side. Call this once your Black Flash timing check passes,
     * e.g. from an Epic Fight DELIVER_DAMAGE_POST listener. Also starts the hit-stop.
     */
    public static void sendBlackFlash(LivingEntity attacker, LivingEntity target) {
        // Impact point: on the target's body, slightly toward the attacker.
        Vec3 center = target.position().add(0, target.getBbHeight() * 0.6, 0);
        Vec3 toAttacker = attacker.getEyePosition().subtract(center).normalize();
        Vec3 hit = center.add(toAttacker.scale(target.getBbWidth() * 0.5));
        long seed = attacker.getRandom().nextLong();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(attacker,
                new BlackFlashFxPayload(attacker.getId(), target.getId(), hit.x, hit.y, hit.z, seed));
        HitStop.start(attacker, target, HitStop.BLACK_FLASH_TICKS);
    }

    /** Server side. Call when Zone starts or ends. Also call from PlayerEvent.StartTracking for late joiners. */
    public static void sendZoneState(Entity entity, boolean active) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new ZoneStatePayload(entity.getId(), active));
    }
}
