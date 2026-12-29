package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.energy.focus.FocusCue;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: what the special key may follow right now. "Your hit has landed, this is what
 * the key gives now", "you have just parried, so it is your counter", "your guard has stopped a blow, so it is your Zone", or none of them any more. Epic Fight asks the
 * skill on the player's own client before it sends a press, so the client has to know. Sent to that
 * player only, and only when the answer changes.
 * <p>
 * This is the one packet for that question. Something new that opens the way for a special gets a
 * value here and no packet of its own.
 *
 * @param next       what the key gives after the hit or the leap that has landed, or empty for nothing new
 * @param counterTicks for how many ticks from now on the key is the counter of the style, after a parry; 0 = it is not. The
 *                   client counts them itself
 * @param zoneTicks  the same for the Zone, after a block; 0 = it is not
 * @param zoneRestTicks for how many ticks from now on the Zone rests; 0 = it does not. Only for the sign on his screen
 * @param seriesClip the name of the special that has gone on with the running series, or empty for none; in this clip it is still running
 * @param energyCue  can the energy key open the next leap of the chase now, or strengthen the special he is in? Only for the ring at his crosshair ({@link FocusCue})
 */
public record ChasePayload(Optional<FollowUpChoice> next, int counterTicks, int zoneTicks, int zoneRestTicks, Optional<String> seriesClip,
        FocusCue energyCue) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:chase}. */
    public static final Type<ChasePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "chase"));

    public static final StreamCodec<FriendlyByteBuf, ChasePayload> STREAM_CODEC =
        CustomPacketPayload.codec(ChasePayload::write, ChasePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeOptional(next, (out, choice) -> {
            out.writeEnum(choice.style());
            out.writeOptional(choice.fits(), FriendlyByteBuf::writeEnum);
            out.writeOptional(choice.keys(), FriendlyByteBuf::writeEnum);
            out.writeOptional(choice.notThis(), FriendlyByteBuf::writeEnum);
        });
        buffer.writeVarInt(counterTicks);
        buffer.writeVarInt(zoneTicks);
        buffer.writeVarInt(zoneRestTicks);
        buffer.writeOptional(seriesClip, FriendlyByteBuf::writeUtf);
        buffer.writeEnum(energyCue);
    }

    private static ChasePayload read(FriendlyByteBuf buffer) {
        return new ChasePayload(buffer.readOptional(in -> new FollowUpChoice(in.readEnum(FightingStyle.class),
            in.readOptional(move -> move.readEnum(SpecialMove.class)), in.readOptional(hit -> hit.readEnum(ChaseRules.Opening.class)),
            in.readOptional(last -> last.readEnum(SpecialMove.class)))), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
            buffer.readOptional(FriendlyByteBuf::readUtf), buffer.readEnum(FocusCue.class));
    }

    @Override
    public Type<ChasePayload> type() {
        return TYPE;
    }
}
