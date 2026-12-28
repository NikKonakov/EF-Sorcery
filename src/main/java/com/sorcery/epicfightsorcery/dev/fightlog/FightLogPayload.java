package com.sorcery.epicfightsorcery.dev.fightlog;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: one new line of the fight log, for the player it is about and nobody else.
 * It is only ever sent to a player with debug mode on ({@link FightLog}).
 *
 * @param line the line as the screen shows it, at most {@link FightLogLines#LONGEST} letters
 */
public record FightLogPayload(String line) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:fight_log}. */
    public static final Type<FightLogPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "fight_log"));

    public static final StreamCodec<FriendlyByteBuf, FightLogPayload> STREAM_CODEC =
        CustomPacketPayload.codec(FightLogPayload::write, FightLogPayload::read);

    private void write(FriendlyByteBuf buffer) {
        // The second number is the most letters the other side accepts; a longer text is an error.
        buffer.writeUtf(FightLogLines.fit(line), FightLogLines.LONGEST);
    }

    private static FightLogPayload read(FriendlyByteBuf buffer) {
        return new FightLogPayload(buffer.readUtf(FightLogLines.LONGEST));
    }

    @Override
    public Type<FightLogPayload> type() {
        return TYPE;
    }
}
