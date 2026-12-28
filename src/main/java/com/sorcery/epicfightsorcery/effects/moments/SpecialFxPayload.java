package com.sorcery.epicfightsorcery.effects.moments;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: one moment of a move with cursed energy, so that every client near can draw it.
 * It decides nothing: a client that ignored it would play the same game without the picture.
 * <p>
 * One packet for all fighting styles, so an effect can be drawn or changed later without touching
 * the move. It carries the values the rule has used; the picture never works out a radius or a
 * direction again. Values that a moment does not need are empty or 0. {@link SpecialFx} sends it.
 * <p>
 * The filled Focus needs only few of the values. The others are here from the start because the
 * charged specials that come next are drawn through this packet too.
 *
 * @param moment        what happened
 * @param shape         how the energy spreads
 * @param playerId      the network id of the player whose move it is
 * @param actionId      the registry name of the clip that plays, or empty when there is none
 * @param blow          which blow of the move, from 1; 0 when it is none
 * @param targets       network ids: the struck enemy first, then the others; at most {@link #MOST_TARGETS}
 * @param x             where it happens, in world coordinates
 * @param y             see {@code x}
 * @param z             see {@code x}
 * @param dirX          the direction of the move, as a vector of length 1; all 0 when it has none
 * @param dirY          see {@code dirX}
 * @param dirZ          see {@code dirX}
 * @param reach         how far it goes, in blocks: a radius, a length or a distance
 * @param startWidth    blocks across at the start, for a line
 * @param endWidth      blocks across at the end, for a line
 * @param strength      the energy in it, 0 to 1
 * @param durationTicks how long the moment lasts; 0 when it is over at once
 * @param tick          the server's game time of the moment
 * @param seed          a random number made once on the server, so that all clients draw the same
 */
public record SpecialFxPayload(FxMoment moment, FxShape shape, int playerId, Optional<ResourceLocation> actionId, int blow,
                               List<Integer> targets, double x, double y, double z, float dirX, float dirY, float dirZ,
                               float reach, float startWidth, float endWidth, float strength, int durationTicks,
                               long tick, int seed) implements CustomPacketPayload {

    /** More targets than this are not drawn one by one; the rest of the list is left out. */
    public static final int MOST_TARGETS = 16;

    /** The packet's name on the wire: {@code epicfight_sorcery:special_fx}. */
    public static final Type<SpecialFxPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "special_fx"));

    public static final StreamCodec<FriendlyByteBuf, SpecialFxPayload> STREAM_CODEC =
        CustomPacketPayload.codec(SpecialFxPayload::write, SpecialFxPayload::read);

    public SpecialFxPayload {
        targets = List.copyOf(targets.subList(0, Math.min(targets.size(), MOST_TARGETS)));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(moment);
        buffer.writeEnum(shape);
        buffer.writeVarInt(playerId);
        buffer.writeOptional(actionId, FriendlyByteBuf::writeResourceLocation);
        buffer.writeVarInt(blow);
        buffer.writeCollection(targets, FriendlyByteBuf::writeVarInt);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeFloat(dirX);
        buffer.writeFloat(dirY);
        buffer.writeFloat(dirZ);
        buffer.writeFloat(reach);
        buffer.writeFloat(startWidth);
        buffer.writeFloat(endWidth);
        buffer.writeFloat(strength);
        buffer.writeVarInt(durationTicks);
        buffer.writeLong(tick);
        buffer.writeInt(seed);
    }

    private static SpecialFxPayload read(FriendlyByteBuf buffer) {
        return new SpecialFxPayload(
            buffer.readEnum(FxMoment.class),
            buffer.readEnum(FxShape.class),
            buffer.readVarInt(),
            buffer.readOptional(FriendlyByteBuf::readResourceLocation),
            buffer.readVarInt(),
            buffer.readList(FriendlyByteBuf::readVarInt),
            buffer.readDouble(),
            buffer.readDouble(),
            buffer.readDouble(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readVarInt(),
            buffer.readLong(),
            buffer.readInt());
    }

    @Override
    public Type<SpecialFxPayload> type() {
        return TYPE;
    }
}
