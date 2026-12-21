package com.sorcery.epicfightsorcery.testui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The data of the test panel and how its groups are laid out, without a running game. */
class TestPanelTest {

    @Test
    void theBuilderKeepsGroupsAndRowsInOrderAndDropsEmptyGroups() {
        TestPanel.Snapshot snapshot = new TestPanel.Builder()
            .row("lost", "no group was started")
            .section("Focus").row("Focus", "85%").row("Charge key", "held")
            .section("Empty")
            .section("Cursed energy").row("CE", "57.0 / 100")
            .build();
        assertTrue(snapshot.on());
        assertEquals(2, snapshot.sections().size());
        assertEquals("Focus", snapshot.sections().get(0).title());
        assertEquals(new TestPanel.Row("Charge key", "held"), snapshot.sections().get(0).rows().get(1));
        assertEquals("Cursed energy", snapshot.sections().get(1).title());
        assertEquals(3, snapshot.rowCount());
    }

    @Test
    void offMeansNothingToDraw() {
        assertFalse(TestPanel.Snapshot.OFF.on());
        assertEquals(0, TestPanel.Snapshot.OFF.rowCount());
    }

    @Test
    void textIsMadeSafeForOneLineAndForThePacket() {
        TestPanel.Row row = new TestPanel.Row(null, "two\nlines");
        assertEquals("", row.label());
        assertEquals("two lines", row.value());
        String cut = new TestPanel.Row("x".repeat(500), "v").label();
        assertEquals(TestPanel.MAX_TEXT, cut.length());
        assertTrue(cut.endsWith("..."));
    }

    @Test
    void aSnapshotNeverCarriesMoreThanThePacketAllows() {
        List<TestPanel.Row> manyRows = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            manyRows.add(new TestPanel.Row("row " + i, "v"));
        }
        List<TestPanel.Section> manySections = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            manySections.add(new TestPanel.Section("group " + i, manyRows));
        }
        TestPanel.Snapshot snapshot = new TestPanel.Snapshot(true, manySections);
        assertEquals(TestPanel.MAX_SECTIONS, snapshot.sections().size());
        assertEquals(TestPanel.MAX_ROWS, snapshot.sections().get(0).rows().size());
        assertEquals(0, new TestPanel.Snapshot(true, null).sections().size());
        assertEquals(0, new TestPanel.Section("t", null).rows().size());
    }

    @Test
    void groupsFillAColumnAndThenStartTheNext() {
        // Heights 30, 30, 30 with a gap of 3 between groups; a column may be 70 high.
        List<Integer> heights = List.of(30, 30, 30);
        assertEquals(List.of(0, 0, 1), TestPanelLayout.columns(heights, 70));
        assertEquals(63, TestPanelLayout.height(heights, List.of(0, 0, 1)));
        // Plenty of room: one column.
        assertEquals(List.of(0, 0, 0), TestPanelLayout.columns(heights, 500));
        assertEquals(96, TestPanelLayout.height(heights, List.of(0, 0, 0)));
        // No room at all: every group still gets a column, none is dropped or split.
        assertEquals(List.of(0, 1, 2), TestPanelLayout.columns(heights, 10));
        assertEquals(List.of(), TestPanelLayout.columns(List.of(), 100));
        assertEquals(0, TestPanelLayout.height(List.of(), List.of()));
    }

    @Test
    void aGroupIsItsTitleAndItsRows() {
        assertEquals(TestPanelLayout.LINE_HEIGHT, TestPanelLayout.sectionHeight(0));
        assertEquals(4 * TestPanelLayout.LINE_HEIGHT, TestPanelLayout.sectionHeight(3));
    }
}
