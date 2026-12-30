package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: the rows of the test panel and the enemy of the window "Enemy", or "debug mode is off, draw no panel".
 * <p>
 * It is sent only to the player it is about, and only while that player has debug mode on and
 * may use the debug commands ({@link TestUi}). It carries values the normal packets leave out on
 * purpose, such as the hidden meters, which is why nobody else gets it.
 *
 * @param snapshot what to draw
 */
public record TestPanelPayload(TestPanel.Snapshot snapshot) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:test_panel}. */
    public static final Type<TestPanelPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "test_panel"));

    public static final StreamCodec<FriendlyByteBuf, TestPanelPayload> STREAM_CODEC =
        CustomPacketPayload.codec(TestPanelPayload::write, TestPanelPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(snapshot.on());
        writeSwitches(buffer, snapshot.switches());
        writeSwitches(buffer, snapshot.changed());
        buffer.writeVarInt(snapshot.formsOff().size());
        snapshot.formsOff().forEach(word -> buffer.writeUtf(word, TestPanel.MAX_TEXT));
        buffer.writeVarInt(snapshot.sections().size());
        for (TestPanel.Section section : snapshot.sections()) {
            buffer.writeUtf(section.title(), TestPanel.MAX_TEXT);
            buffer.writeVarInt(section.rows().size());
            for (TestPanel.Row row : section.rows()) {
                buffer.writeUtf(row.label(), TestPanel.MAX_TEXT);
                buffer.writeUtf(row.value(), TestPanel.MAX_TEXT);
                buffer.writeBoolean(row.fight());
            }
        }
        EnemyState enemy = snapshot.enemy();
        buffer.writeBoolean(enemy != null);
        if (enemy != null) {
            buffer.writeUtf(enemy.name(), TestPanel.MAX_TEXT);
            buffer.writeEnum(enemy.kind());
            buffer.writeVarInt(enemy.ticksLeft());
            buffer.writeEnum(enemy.lastKind());
            buffer.writeVarInt(enemy.lastTicks());
            buffer.writeFloat(enemy.health());
            buffer.writeFloat(enemy.maxHealth());
            buffer.writeBoolean(enemy.stunProof());
        }
    }

    private static TestPanelPayload read(FriendlyByteBuf buffer) {
        boolean on = buffer.readBoolean();
        Set<TestSwitch> switches = buffer.readEnumSet(TestSwitch.class);
        Set<TestSwitch> changed = buffer.readEnumSet(TestSwitch.class);
        int formCount = count(buffer.readVarInt(), SpecialForms.all().size(), "forms");
        List<String> formsOff = new ArrayList<>(formCount);
        for (int f = 0; f < formCount; f++) {
            formsOff.add(buffer.readUtf(TestPanel.MAX_TEXT));
        }
        int sectionCount = count(buffer.readVarInt(), TestPanel.MAX_SECTIONS_IN_PACKET, "groups");
        List<TestPanel.Section> sections = new ArrayList<>(sectionCount);
        for (int s = 0; s < sectionCount; s++) {
            String title = buffer.readUtf(TestPanel.MAX_TEXT);
            int rowCount = count(buffer.readVarInt(), TestPanel.MAX_ROWS, "rows");
            List<TestPanel.Row> rows = new ArrayList<>(rowCount);
            for (int r = 0; r < rowCount; r++) {
                String label = buffer.readUtf(TestPanel.MAX_TEXT);
                String value = buffer.readUtf(TestPanel.MAX_TEXT);
                rows.add(new TestPanel.Row(label, value, buffer.readBoolean()));
            }
            sections.add(new TestPanel.Section(title, rows));
        }
        // The constructor's arguments are read from left to right, in the order they were written.
        EnemyState enemy = !buffer.readBoolean() ? null : new EnemyState(buffer.readUtf(TestPanel.MAX_TEXT),
            buffer.readEnum(EnemyState.Kind.class), buffer.readVarInt(), buffer.readEnum(EnemyState.Kind.class), buffer.readVarInt(),
            buffer.readFloat(), buffer.readFloat(), buffer.readBoolean());
        return new TestPanelPayload(new TestPanel.Snapshot(on, sections, switches, changed, formsOff, enemy));
    }

    /** A count from the wire that is outside what the writer can send means a broken packet. */
    private static int count(int value, int max, String what) {
        if (value < 0 || value > max) {
            throw new DecoderException("The test panel packet names " + value + " " + what + ", at most " + max + " are possible");
        }
        return value;
    }

    @Override
    public Type<TestPanelPayload> type() {
        return TYPE;
    }

    private static void writeSwitches(FriendlyByteBuf buffer, Set<TestSwitch> switches) {
        EnumSet<TestSwitch> those = EnumSet.noneOf(TestSwitch.class);
        those.addAll(switches);
        buffer.writeEnumSet(those, TestSwitch.class);
    }
}
