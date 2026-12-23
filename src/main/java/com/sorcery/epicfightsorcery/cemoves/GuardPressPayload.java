package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server, just before Epic Fight's own request to raise the guard: was the button
 * pressed for this block, or has it only stayed down since the last one?
 * <p>
 * It is sent with every request, also to say no. While a request is on its way the client asks
 * again every tick, so a "yes" can arrive after the block it was meant for has begun; the "no"
 * of the next request takes that leftover back.
 * <p>
 * The server decides everything else. A modified client that always says yes gets what a player
 * gets who lets go of the button and presses it again.
 *
 * @param newPress true when the button was let go since the last block
 */
public record GuardPressPayload(boolean newPress) implements CustomPacketPayload {

    /** Both sides must use the same version, or the connection is refused. */
    static final String PROTOCOL_VERSION = "1";

    /** The packet's name on the wire: {@code epicfight_sorcery:guard_press}. */
    public static final Type<GuardPressPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "guard_press"));

    public static final StreamCodec<FriendlyByteBuf, GuardPressPayload> STREAM_CODEC =
        CustomPacketPayload.codec(GuardPressPayload::write, GuardPressPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(newPress);
    }

    private static GuardPressPayload read(FriendlyByteBuf buffer) {
        return new GuardPressPayload(buffer.readBoolean());
    }

    @Override
    public Type<GuardPressPayload> type() {
        return TYPE;
    }
}
