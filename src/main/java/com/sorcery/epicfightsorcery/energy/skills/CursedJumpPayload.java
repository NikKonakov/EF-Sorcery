package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * From a client to the server: what the jump key does together with the skill key ({@link CursedJump}). The server counts how long he charges itself.
 *
 * @param x for a push off the air ({@link AirPushes}): where his movement keys point in the world, seen from his camera, at most one block long
 * @param z see {@code x}
 */
public record CursedJumpPayload(Keys keys, float x, float z) implements CustomPacketPayload {

    /** What has happened to the keys. The packet sends the place in this list. */
    public enum Keys {
        /** He holds both: he begins to charge. */
        HELD,
        /** He has let the jump key go. */
        LET_GO,
        /** He has pressed the jump key in the air. */
        IN_THE_AIR
    }

    /** The packet's name on the wire: {@code epicfight_sorcery:cursed_jump}. */
    public static final Type<CursedJumpPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "cursed_jump"));

    public static final StreamCodec<FriendlyByteBuf, CursedJumpPayload> STREAM_CODEC =
        CustomPacketPayload.codec(CursedJumpPayload::write, CursedJumpPayload::read);

    /** On the ground, where the movement keys do not matter. */
    public CursedJumpPayload(Keys keys) {
        this(keys, 0.0F, 0.0F);
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(this.keys);
        buffer.writeFloat(this.x);
        buffer.writeFloat(this.z);
    }

    private static CursedJumpPayload read(FriendlyByteBuf buffer) {
        return new CursedJumpPayload(buffer.readEnum(Keys.class), buffer.readFloat(), buffer.readFloat());
    }

    @Override
    public Type<CursedJumpPayload> type() {
        return TYPE;
    }
}
