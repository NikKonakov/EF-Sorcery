package com.example.efsorcery.vfx.client;

import com.example.efsorcery.vfx.network.BlackFlashFxPayload;
import com.example.efsorcery.vfx.network.ZoneStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client handlers. Kept free of client types in their signatures, like Epic Fight's own handler class. */
public final class ClientPayloadHandler {
    private ClientPayloadHandler() {}

    public static void handleBlackFlash(BlackFlashFxPayload payload, IPayloadContext context) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        BlackFlashFx.play(level, payload.attackerId(), payload.targetId(),
                new Vec3(payload.x(), payload.y(), payload.z()), payload.seed());
    }

    public static void handleZoneState(ZoneStatePayload payload, IPayloadContext context) {
        ZoneAuraFx.setActive(payload.entityId(), payload.active());
    }
}
