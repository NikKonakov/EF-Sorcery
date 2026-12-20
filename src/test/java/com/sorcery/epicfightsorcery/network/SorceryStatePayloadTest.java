package com.sorcery.epicfightsorcery.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * Writes the state packet into a buffer and reads it back, as the network does. The packet's
 * write and read must take the values in the same order; a swap of two neighbours of the same
 * type (the two pose flags, the three yes/no flags at the end) would otherwise go unseen.
 */
class SorceryStatePayloadTest {

    private static SorceryStatePayload throughTheWire(SorceryStatePayload sent) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        SorceryStatePayload.STREAM_CODEC.encode(buffer, sent);
        SorceryStatePayload received = SorceryStatePayload.STREAM_CODEC.decode(buffer);
        assertEquals(0, buffer.readableBytes(), "the reader must use up everything the writer wrote");
        return received;
    }

    /** Data in which every flag differs from its neighbour: relic yes, path choice no, unseen yes. */
    private static SorceryData mixedData() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setCursedEnergy(42.0F);
        data.setBuffer(0.75F);
        data.setTechniqueStage(TechniqueStage.CONTROL);
        data.unlockCeStep(CeStep.CE_GUARD);
        data.grantFeat(ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", "ce_guard"));
        data.setRelicEaten(true);
        data.setPathChosen(false);
        return data;
    }

    @Test
    void theOwnPlayersStateArrivesUnchanged() {
        SorceryStatePayload sent = new SorceryStatePayload(7, mixedData().toView(true));

        SorceryStatePayload received = throughTheWire(sent);

        assertEquals(sent, received);
        SorceryView.Progress progress = received.view().progress().orElseThrow();
        assertTrue(progress.relicEaten());
        assertFalse(progress.pathChosen());
        assertTrue(progress.unseenProgress());
    }

    @Test
    void theOtherWayRoundForTheFlags() {
        SorceryData data = mixedData();
        data.setRelicEaten(false);
        data.setPathChosen(true);
        data.markBookSeen();

        SorceryView.Progress progress =
            throughTheWire(new SorceryStatePayload(7, data.toView(true))).view().progress().orElseThrow();

        assertFalse(progress.relicEaten());
        assertTrue(progress.pathChosen());
        assertFalse(progress.unseenProgress());
    }

    @Test
    void anotherPlayersStateArrivesWithOnlyTheShownPart() {
        SorceryStatePayload sent = new SorceryStatePayload(12, mixedData().toView(false));

        SorceryStatePayload received = throughTheWire(sent);

        assertEquals(sent, received);
        assertTrue(received.view().own().isEmpty(), "another player's numbers must not be in the packet");
        assertTrue(received.view().progress().isEmpty());
    }

    @Test
    void theStanceAndTheFightArriveInTheirOwnPlaces() {
        SorceryData data = mixedData();
        // The stance and the fight are not saved, so the caller says them (see SorceryData.toShown).
        SorceryView view = new SorceryView(data.toShown(true), Optional.of(data.toOwn(true)), Optional.of(data.toProgress()));

        SorceryStatePayload received = throughTheWire(new SorceryStatePayload(7, view));

        assertEquals(view, received.view());
        assertTrue(received.view().inStance());
        assertTrue(received.view().inCombat());
        assertEquals(42.0F, received.view().cursedEnergy());
        assertEquals(0.75F, received.view().buffer());
    }

    @Test
    void theTwoPoseFlagsAreNotSwapped() {
        // A Human in the stance: "Divergent Fist hands" is no and "in the stance" is yes. The
        // two flags are neighbours in the packet, so each must differ from the other here.
        SorceryView.Shown humanInStance = new SorceryData().toShown(true);

        SorceryView received = throughTheWire(new SorceryStatePayload(3, SorceryView.forWatchers(humanInStance))).view();

        assertFalse(received.divergentFist());
        assertTrue(received.inStance());

        // And the other way round: a Sorcerer who is not in the stance.
        SorceryView.Shown sorcererAtRest = mixedData().toShown(false);
        received = throughTheWire(new SorceryStatePayload(3, SorceryView.forWatchers(sorcererAtRest))).view();

        assertTrue(received.divergentFist());
        assertFalse(received.inStance());
    }
}
