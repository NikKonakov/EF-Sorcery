package com.sorcery.epicfightsorcery.core.command;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: a button of the test menu on F7 was pressed. It is only a request, see {@link MenuCommands}.
 *
 * @param words what the button stands for, as it would be typed after {@code /sorcery}, at most {@link #LONGEST} letters
 */
public record MenuCommandPayload(String words) implements CustomPacketPayload {

    private static final int LONGEST = 100;

    public static final Type<MenuCommandPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "menu_command"));

    public static final StreamCodec<FriendlyByteBuf, MenuCommandPayload> STREAM_CODEC =
        CustomPacketPayload.codec(MenuCommandPayload::write, MenuCommandPayload::read);

    private void write(FriendlyByteBuf buffer) {
        // The second number is the most letters the other side accepts; a longer text is an error.
        buffer.writeUtf(words, LONGEST);
    }

    private static MenuCommandPayload read(FriendlyByteBuf buffer) {
        return new MenuCommandPayload(buffer.readUtf(LONGEST));
    }

    @Override
    public Type<MenuCommandPayload> type() {
        return TYPE;
    }
}
