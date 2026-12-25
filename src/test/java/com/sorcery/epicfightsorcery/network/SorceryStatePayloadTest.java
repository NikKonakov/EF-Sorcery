package com.sorcery.epicfightsorcery.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * Writes the state packet into a buffer and reads it back, as the network does. The packet's
 * write and read must take the values in the same order; a swap of two neighbours of the same
 * type (the three yes/no flags at the end) would otherwise go unseen.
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
        data.setFocus(0.75F);
        data.setTechniqueStage(TechniqueStage.CONTROL);
        data.unlockCeStep(CeStep.CE_GUARD);
        data.grantFeat(ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", "ce_guard"));
        data.setRelicEaten(true);
        data.setPathChosen(false);
        return data;
    }

    @Test
    void theOwnPlayersStateArrivesUnchanged() {
        SorceryStatePayload sent = new SorceryStatePayload(7, mixedData().toView());

        SorceryStatePayload received = throughTheWire(sent);

        assertEquals(sent, received);
        SorceryView.Progress progress = received.view().progress().orElseThrow();
        assertTrue(progress.relicEaten());
        assertFalse(progress.pathChosen());
        assertTrue(progress.unseenProgress());
        assertTrue(progress.awakeningUnseen());
    }

    @Test
    void theStyleLaddersStepAndNumbersArriveInTheirOwnPlaces() {
        SorceryData data = mixedData();
        data.setStyleStep(StyleStep.RHYTHM);
        data.setStyleCount(4);
        data.setStyleCombatTicks(StyleStep.RHYTHM, 7 * SorceryData.TICKS_PER_MINUTE);

        // Four different numbers, so two of them swapped on the wire would show.
        SorceryView received = throughTheWire(new SorceryStatePayload(7, data.toView(6, 60, true))).view();

        assertEquals(StyleStep.RHYTHM, received.styleStep());
        assertEquals(new SorceryView.Style(4, 6, 7, 60, true, false), received.progress().orElseThrow().style());

        // Another player sees the step, and none of the numbers.
        SorceryView forOthers = throughTheWire(new SorceryStatePayload(7, data.toUpdate().forWatchers())).view();
        assertEquals(StyleStep.RHYTHM, forOthers.styleStep());
        assertTrue(forOthers.progress().isEmpty());
    }

    @Test
    void theOtherWayRoundForTheFlags() {
        SorceryData data = mixedData();
        data.setRelicEaten(false);
        data.setPathChosen(true);
        data.markBookSeen();

        SorceryView.Progress progress =
            throughTheWire(new SorceryStatePayload(7, data.toView())).view().progress().orElseThrow();

        assertFalse(progress.relicEaten());
        assertTrue(progress.pathChosen());
        assertFalse(progress.unseenProgress());
        assertFalse(progress.awakeningUnseen());
    }

    @Test
    void theStanceAndTheFightArriveInTheirOwnPlaces() {
        SorceryView view = mixedData().toUpdate();

        SorceryView inStance = throughTheWire(new SorceryStatePayload(7, view.withUnsaved(true, false))).view();
        assertTrue(inStance.inStance());
        assertFalse(inStance.inCombat());
        SorceryView inCombat = throughTheWire(new SorceryStatePayload(7, view.withUnsaved(false, true))).view();
        assertFalse(inCombat.inStance());
        assertTrue(inCombat.inCombat());
        assertEquals(42.0F, inCombat.cursedEnergy());
        assertEquals(0.75F, inCombat.focus());
    }

    @Test
    void anotherPlayersStateArrivesWithoutNumbersAndProgress() {
        SorceryStatePayload sent = new SorceryStatePayload(12, mixedData().toUpdate().forWatchers());

        SorceryStatePayload received = throughTheWire(sent);

        assertEquals(sent, received);
        assertTrue(received.view().own().isEmpty());
        assertTrue(received.view().progress().isEmpty());
    }
}
