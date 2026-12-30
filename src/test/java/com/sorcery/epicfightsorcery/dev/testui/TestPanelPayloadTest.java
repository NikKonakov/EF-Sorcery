package com.sorcery.epicfightsorcery.dev.testui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

/** The test panel's packet: what the server writes is what the client reads. Needs Minecraft's buffer class, so it runs in the build check. */
class TestPanelPayloadTest {

    private static TestPanelPayload throughTheWire(TestPanelPayload sent) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        TestPanelPayload.STREAM_CODEC.encode(buffer, sent);
        TestPanelPayload received = TestPanelPayload.STREAM_CODEC.decode(buffer);
        assertEquals(0, buffer.readableBytes(), "the reader must use up everything the writer wrote");
        return received;
    }

    @Test
    void thePanelsRowsArriveUnchanged() {
        TestPanel.Snapshot snapshot = new TestPanel.Builder()
            .section("Cursed energy").fightRow("CE", "57.0 / 100.0").row("Reserve", "30.0")
            .section("Focus").row("Focus", "85%")
            .switches(Set.of(TestSwitch.WHOLE_TREE, TestSwitch.VOICES))
            .changed(Set.of(TestSwitch.PUSH_STOPS_FALL))
            .build();
        TestPanel.Snapshot received = throughTheWire(new TestPanelPayload(snapshot)).snapshot();
        assertEquals(snapshot, received);
        // Which rows belong to the short view arrives too, so the client can build that view.
        assertEquals(snapshot.shortView(), received.shortView());
        assertEquals(1, received.shortView().rowCount());
    }

    @Test
    void theEnemyOfTheWindowArrivesUnchanged() {
        EnemyState enemy = new EnemyState("Husk", EnemyState.Kind.KNOCKED_DOWN, 17, EnemyState.Kind.STUNNED, 8, 12.5F, 20.0F, true);
        TestPanel.Snapshot received = throughTheWire(
            new TestPanelPayload(new TestPanel.Builder().section("Focus").row("Focus", "85%").enemy(enemy).build())).snapshot();
        assertEquals(enemy, received.enemy());
        // The panel's short view leaves out rows, not the other window.
        assertEquals(enemy, received.shortView().enemy());
        assertNull(throughTheWire(new TestPanelPayload(new TestPanel.Builder().build())).snapshot().enemy());
    }

    @Test
    void offArrivesAsOff() {
        TestPanel.Snapshot received = throughTheWire(new TestPanelPayload(TestPanel.Snapshot.OFF)).snapshot();
        assertFalse(received.on());
        assertEquals(0, received.sections().size());
    }

    @Test
    void theLongestPossiblePanelFitsThePacket() {
        TestPanel.Builder builder = new TestPanel.Builder();
        for (int s = 0; s < TestPanel.MAX_SECTIONS; s++) {
            builder.section("x".repeat(TestPanel.MAX_TEXT));
            for (int r = 0; r < TestPanel.MAX_ROWS; r++) {
                builder.row("l".repeat(TestPanel.MAX_TEXT), "v".repeat(TestPanel.MAX_TEXT));
            }
        }
        // One row too many, so the panel's own group of notes is there as well: the largest packet there is.
        builder.row("one", "too many");
        TestPanel.Snapshot snapshot = builder.build();
        assertEquals(TestPanel.MAX_SECTIONS_IN_PACKET, snapshot.sections().size());
        assertEquals(snapshot, throughTheWire(new TestPanelPayload(snapshot)).snapshot());
    }

    @Test
    void aPacketThatNamesMoreGroupsThanPossibleIsRefused() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        buffer.writeBoolean(true);
        buffer.writeEnumSet(EnumSet.noneOf(TestSwitch.class), TestSwitch.class); // no switch is on
        buffer.writeEnumSet(EnumSet.noneOf(TestSwitch.class), TestSwitch.class); // and none is changed
        buffer.writeVarInt(0); // and no form of a special is taken away
        buffer.writeVarInt(TestPanel.MAX_SECTIONS_IN_PACKET + 1);
        assertThrows(DecoderException.class, () -> TestPanelPayload.STREAM_CODEC.decode(buffer));
    }
}
