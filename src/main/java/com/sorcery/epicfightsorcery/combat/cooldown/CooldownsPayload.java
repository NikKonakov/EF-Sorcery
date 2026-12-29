package com.sorcery.epicfightsorcery.combat.cooldown;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: which skills of this player rest now, and from when until when, and which of them a tester has the other way round from the server's
 * settings ({@link Cooldowns}). Sent to that player only, and only when something has changed; the client counts by itself, by the same clock of the level.
 *
 * @param rests         all that rest, also those that were known already; what is not in it is ready
 * @param turned        the skills he has switched for himself in the test menu; empty for everybody else. Ask {@link EnergySkill#has}
 * @param isRunTurned   the same for the cursed sprint, which is only a part of a skill. Ask {@code CursedRun#isOn}
 */
public record CooldownsPayload(Map<Cooldown, Rest> rests, Set<EnergySkill> turned, boolean isRunTurned) implements CustomPacketPayload {

    /** What a client knows that was told nothing: all is ready, and all is as the settings say. */
    public static final CooldownsPayload NOTHING = new CooldownsPayload(Map.of(), Set.of(), false);

    /** The packet's name on the wire: {@code epicfight_sorcery:cooldowns}. */
    public static final Type<CooldownsPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "cooldowns"));

    public static final StreamCodec<FriendlyByteBuf, CooldownsPayload> STREAM_CODEC =
        CustomPacketPayload.codec(CooldownsPayload::write, CooldownsPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeMap(this.rests, FriendlyByteBuf::writeEnum, (out, rest) -> {
            out.writeLong(rest.from());
            out.writeLong(rest.until());
        });
        buffer.writeCollection(this.turned, FriendlyByteBuf::writeEnum);
        buffer.writeBoolean(this.isRunTurned);
    }

    private static CooldownsPayload read(FriendlyByteBuf buffer) {
        return new CooldownsPayload(Map.copyOf(buffer.readMap(in -> in.readEnum(Cooldown.class), in -> new Rest(in.readLong(), in.readLong()))),
            Set.copyOf(buffer.readList(in -> in.readEnum(EnergySkill.class))), buffer.readBoolean());
    }

    @Override
    public Type<CooldownsPayload> type() {
        return TYPE;
    }
}
