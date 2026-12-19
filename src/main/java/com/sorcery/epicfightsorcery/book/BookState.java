package com.sorcery.epicfightsorcery.book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Everything the book shows for one player, as one read-only snapshot.
 * <p>
 * The server builds it from the player's data and sends it to that player;
 * the client only draws it. It is not the saved data: saving is the job of
 * step 1.2 (player data).
 *
 * @param path       the player's path; Human until they choose or awaken
 * @param pathChosen true once the one-time choice on the Path tab was used
 * @param ceSteps    the CE track steps that are open
 * @param stage      the Divergent Fist ladder stage
 * @param feats      every feat the book lists, done or not, in display order
 * @param hasNew     true while there is progress the player has not looked at;
 *                   it shows the "!" icon
 */
public record BookState(
        SorceryPath path,
        boolean pathChosen,
        Set<CeStep> ceSteps,
        TechniqueStage stage,
        List<BookFeat> feats,
        boolean hasNew
) {

    /** What a client shows before the server has sent anything. */
    public static final BookState EMPTY =
            new BookState(SorceryPath.HUMAN, false, Set.of(), TechniqueStage.NONE, List.of(), false);

    /** A sane upper limit when reading the feat list from the network. */
    private static final int MAX_FEATS = 512;

    public BookState {
        // Defensive copies, so a snapshot can never change after it was made.
        ceSteps = ceSteps.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(ceSteps));
        feats = List.copyOf(feats);
    }

    public boolean isSorcerer() {
        return this.path == SorceryPath.SORCERER;
    }

    public int doneFeatCount() {
        int count = 0;
        for (BookFeat feat : this.feats) {
            if (feat.done()) {
                count++;
            }
        }
        return count;
    }

    public BookState withHasNew(boolean newValue) {
        return new BookState(this.path, this.pathChosen, this.ceSteps, this.stage, this.feats, newValue);
    }

    /** Writes the snapshot to a packet. {@link #read} must read in the same order. */
    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(this.path);
        buf.writeBoolean(this.pathChosen);

        // The open CE steps as one byte: bit 0 = Reinforcement, bit 1 = CE Guard, ...
        int stepBits = 0;
        for (CeStep step : this.ceSteps) {
            stepBits |= 1 << step.ordinal();
        }
        buf.writeByte(stepBits);

        buf.writeEnum(this.stage);

        buf.writeVarInt(this.feats.size());
        for (BookFeat feat : this.feats) {
            buf.writeResourceLocation(feat.id());
            buf.writeBoolean(feat.done());
        }

        buf.writeBoolean(this.hasNew);
    }

    public static BookState read(FriendlyByteBuf buf) {
        SorceryPath path = buf.readEnum(SorceryPath.class);
        boolean pathChosen = buf.readBoolean();

        int stepBits = buf.readByte();
        Set<CeStep> steps = EnumSet.noneOf(CeStep.class);
        for (CeStep step : CeStep.values()) {
            if ((stepBits & (1 << step.ordinal())) != 0) {
                steps.add(step);
            }
        }

        TechniqueStage stage = buf.readEnum(TechniqueStage.class);

        int featCount = Math.min(buf.readVarInt(), MAX_FEATS);
        List<BookFeat> feats = new ArrayList<>(featCount);
        for (int i = 0; i < featCount; i++) {
            feats.add(new BookFeat(buf.readResourceLocation(), buf.readBoolean()));
        }

        boolean hasNew = buf.readBoolean();
        return new BookState(path, pathChosen, steps, stage, feats, hasNew);
    }
}
