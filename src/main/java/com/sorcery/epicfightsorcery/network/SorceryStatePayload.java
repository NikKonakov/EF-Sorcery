package com.sorcery.epicfightsorcery.network;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The one packet that carries Sorcery state from the server to clients (roadmap step 1.3). What
 * it carries depends on who it goes to: every client that sees the player gets the shown part,
 * and the player's own client also gets the other two (see {@link SorceryView}).
 * <p>
 * A payload is a record plus a {@link StreamCodec}, which says how to write the record into the
 * network buffer and read it back. Reading must take the values in exactly the order they were
 * written; that is why {@link #write} and {@link #read} sit next to each other.
 *
 * @param entityId which player the state belongs to (the network id of the player entity)
 * @param view     the state itself
 */
public record SorceryStatePayload(int entityId, SorceryView view) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:state}. */
    public static final CustomPacketPayload.Type<SorceryStatePayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "state"));

    public static final StreamCodec<FriendlyByteBuf, SorceryStatePayload> STREAM_CODEC =
        StreamCodec.ofMember(SorceryStatePayload::write, SorceryStatePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        // The shown part: always there.
        SorceryView.Shown shown = view.shown();
        buffer.writeEnum(shown.path());
        buffer.writeEnum(shown.techniqueStage());
        buffer.writeBoolean(shown.divergentFist());
        buffer.writeBoolean(shown.inStance());
        // The two parts for the player's own client are optional: one boolean each says whether it follows.
        buffer.writeBoolean(view.own().isPresent());
        if (view.own().isPresent()) {
            SorceryView.Own own = view.own().get();
            buffer.writeFloat(own.cursedEnergy());
            buffer.writeFloat(own.buffer());
            buffer.writeBoolean(own.inCombat());
        }
        buffer.writeBoolean(view.progress().isPresent());
        if (view.progress().isPresent()) {
            SorceryView.Progress progress = view.progress().get();
            buffer.writeCollection(progress.ceSteps(), FriendlyByteBuf::writeEnum);
            buffer.writeCollection(progress.feats(), FriendlyByteBuf::writeResourceLocation);
            buffer.writeBoolean(progress.relicEaten());
            buffer.writeBoolean(progress.pathChosen());
            buffer.writeBoolean(progress.unseenProgress());
        }
    }

    private static SorceryStatePayload read(FriendlyByteBuf buffer) {
        int entityId = buffer.readVarInt();
        SorceryPath path = buffer.readEnum(SorceryPath.class);
        TechniqueStage stage = buffer.readEnum(TechniqueStage.class);
        boolean divergentFist = buffer.readBoolean();
        boolean inStance = buffer.readBoolean();
        SorceryView.Shown shown = new SorceryView.Shown(path, stage, divergentFist, inStance);
        Optional<SorceryView.Own> own = Optional.empty();
        if (buffer.readBoolean()) {
            float cursedEnergy = buffer.readFloat();
            float bufferCharge = buffer.readFloat();
            boolean inCombat = buffer.readBoolean();
            own = Optional.of(new SorceryView.Own(cursedEnergy, bufferCharge, inCombat));
        }
        Optional<SorceryView.Progress> progress = Optional.empty();
        if (buffer.readBoolean()) {
            List<CeStep> stepList = buffer.readList(buf -> buf.readEnum(CeStep.class));
            List<ResourceLocation> featList = buffer.readList(FriendlyByteBuf::readResourceLocation);
            boolean relicEaten = buffer.readBoolean();
            boolean pathChosen = buffer.readBoolean();
            boolean unseenProgress = buffer.readBoolean();
            EnumSet<CeStep> steps = EnumSet.noneOf(CeStep.class);
            steps.addAll(stepList);
            progress = Optional.of(new SorceryView.Progress(steps, new LinkedHashSet<>(featList), relicEaten, pathChosen, unseenProgress));
        }
        return new SorceryStatePayload(entityId, new SorceryView(shown, own, progress));
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
