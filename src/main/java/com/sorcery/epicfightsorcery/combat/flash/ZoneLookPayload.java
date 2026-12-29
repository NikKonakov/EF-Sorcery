package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * From a client to the server: this is what the player wants his Zone to look like on his body. It is sent when he chooses, and again for a
 * new body, because the server keeps it only as long as that. The others are told with the Zone itself ({@link ZoneView#look}).
 *
 * @param look his choice
 */
public record ZoneLookPayload(ZoneLook look) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:zone_look}. */
    public static final Type<ZoneLookPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "zone_look"));

    public static final StreamCodec<FriendlyByteBuf, ZoneLookPayload> STREAM_CODEC = CustomPacketPayload.codec(ZoneLookPayload::write, ZoneLookPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(look);
    }

    private static ZoneLookPayload read(FriendlyByteBuf buffer) {
        return new ZoneLookPayload(buffer.readEnum(ZoneLook.class));
    }

    @Override
    public Type<ZoneLookPayload> type() {
        return TYPE;
    }
}
