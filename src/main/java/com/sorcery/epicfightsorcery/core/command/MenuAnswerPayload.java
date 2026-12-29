package com.sorcery.epicfightsorcery.core.command;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: what became of the button of the test menu that was pressed last.
 *
 * @param problem why nothing happened, for the menu to show; empty when it worked
 */
public record MenuAnswerPayload(String problem) implements CustomPacketPayload {

    private static final int LONGEST = 200;

    public static final Type<MenuAnswerPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "menu_answer"));

    public static final StreamCodec<FriendlyByteBuf, MenuAnswerPayload> STREAM_CODEC =
        CustomPacketPayload.codec(MenuAnswerPayload::write, MenuAnswerPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeUtf(problem.length() <= LONGEST ? problem : problem.substring(0, LONGEST), LONGEST);
    }

    private static MenuAnswerPayload read(FriendlyByteBuf buffer) {
        return new MenuAnswerPayload(buffer.readUtf(LONGEST));
    }

    @Override
    public Type<MenuAnswerPayload> type() {
        return TYPE;
    }
}
