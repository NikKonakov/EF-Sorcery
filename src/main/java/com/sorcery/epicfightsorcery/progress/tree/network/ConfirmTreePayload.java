package com.sorcery.epicfightsorcery.progress.tree.network;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import com.sorcery.epicfightsorcery.progress.vow.Vows;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "this is the skill tree I want". It carries only what a player can choose, the nodes and the variations, by their ids.
 * It is a request: the server works out the price itself and may refuse.
 */
public record ConfirmTreePayload(SkillTree draft) implements CustomPacketPayload {

    public static final Type<ConfirmTreePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "confirm_tree"));

    public static final StreamCodec<FriendlyByteBuf, ConfirmTreePayload> STREAM_CODEC = CustomPacketPayload.codec(ConfirmTreePayload::write, ConfirmTreePayload::read);

    /** More than the tree has, and little enough that a broken client cannot fill the server's memory. */
    private static final int MOST_IDS = 64;
    private static final int LONGEST_ID = 64;

    private void write(FriendlyByteBuf buf) {
        buf.writeCollection(this.draft.nodeIds(), (out, id) -> out.writeUtf(id, LONGEST_ID));
        buf.writeCollection(this.draft.variationIds(), (out, id) -> out.writeUtf(id, LONGEST_ID));
    }

    private static ConfirmTreePayload read(FriendlyByteBuf buf) {
        List<String> nodes = readIds(buf);
        return new ConfirmTreePayload(SkillTree.ofIds(nodes, readIds(buf), Vows.NONE, false));
    }

    private static List<String> readIds(FriendlyByteBuf buf) {
        return buf.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, MOST_IDS), in -> in.readUtf(LONGEST_ID));
    }

    @Override
    public Type<ConfirmTreePayload> type() {
        return TYPE;
    }
}
