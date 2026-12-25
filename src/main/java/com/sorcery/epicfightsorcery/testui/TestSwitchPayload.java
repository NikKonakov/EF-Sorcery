package com.sorcery.epicfightsorcery.testui;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: a button of "Test tools" on F7 was pressed. It is only a request: the server
 * asks whether this player may test ({@link TestUi#maySwitch}).
 */
public record TestSwitchPayload(TestSwitch pressed) implements CustomPacketPayload {

    public static final Type<TestSwitchPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "test_switch"));

    public static final StreamCodec<FriendlyByteBuf, TestSwitchPayload> STREAM_CODEC =
        CustomPacketPayload.codec(TestSwitchPayload::write, TestSwitchPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(pressed);
    }

    private static TestSwitchPayload read(FriendlyByteBuf buffer) {
        return new TestSwitchPayload(buffer.readEnum(TestSwitch.class));
    }

    @Override
    public Type<TestSwitchPayload> type() {
        return TYPE;
    }
}
