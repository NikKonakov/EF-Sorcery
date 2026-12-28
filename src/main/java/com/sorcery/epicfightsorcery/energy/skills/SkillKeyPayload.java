package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * From a client to the server: the skill key went down or came up. The client sends only these two moments; which move
 * becomes a skill, and whether the bar holds its price, is decided by the server ({@link SkillKey}).
 *
 * @param held true when the key is now held down
 */
public record SkillKeyPayload(boolean held) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:skill_key}. */
    public static final Type<SkillKeyPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "skill_key"));

    public static final StreamCodec<FriendlyByteBuf, SkillKeyPayload> STREAM_CODEC =
        CustomPacketPayload.codec(SkillKeyPayload::write, SkillKeyPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(held);
    }

    private static SkillKeyPayload read(FriendlyByteBuf buffer) {
        return new SkillKeyPayload(buffer.readBoolean());
    }

    @Override
    public Type<SkillKeyPayload> type() {
        return TYPE;
    }
}
