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
            .section("Buffer").row("Buffer", "85%").row("Charge key", "held")
            .section("Empty")
            .section("Cursed energy").row("CE", "57.0 / 100")
            .build();
        assertTrue(snapshot.on());
        assertEquals(2, snapshot.sections().size());
        assertEquals("Buffer", snapshot.sections().get(0).title());
        assertEquals(new TestPanel.Row("Charge key", "held"), snapshot.sections().get(0).rows().get(1));
        assertEquals("Cursed energy", snapshot.sections().get(1).title());
        assertEquals(3, snapshot.rowCount());
    }

    @Test
    void nothingIsCutInSilence() {
        TestPanel.Builder builder = new TestPanel.Builder().row("lost", "no group was started");
        builder.section("Full");
        for (int i = 0; i < TestPanel.MAX_ROWS + 3; i++) {
            builder.row("row " + i, "v");
        }
        for (int i = 0; i < TestPanel.MAX_SECTIONS + 1; i++) {
            builder.section("group " + i).row("r", "v");
        }
        TestPanel.Snapshot snapshot = builder.build();
        // The groups the panel holds, and its own group of notes on top.
        assertEquals(TestPanel.MAX_SECTIONS + 1, snapshot.sections().size());
        assertEquals(TestPanel.MAX_ROWS, snapshot.sections().get(0).rows().size());
        TestPanel.Section notes = snapshot.sections().get(snapshot.sections().size() - 1);
        assertEquals(TestPanel.NOTES_TITLE, notes.title());
        // "Full" and MAX_SECTIONS - 1 more fit; two groups did not.
        assertEquals("Groups cut off", notes.rows().get(0).label());
        assertTrue(notes.rows().get(0).value().startsWith("2 "), notes.rows().get(0).value());
        // One row before any group, three past the end of "Full".
        assertEquals("Rows cut off", notes.rows().get(1).label());
        assertTrue(notes.rows().get(1).value().startsWith("4 "), notes.rows().get(1).value());
    }

    @Test
    void aSourcesRowCannotJoinTheGroupOfTheSourceBeforeIt() {
        TestPanel.Builder builder = new TestPanel.Builder();
        builder.section("First").row("mine", "1");
        builder.endGroup();
        // The next source forgets to start a group.
        builder.row("stray", "2");
        builder.endGroup();
        builder.note("Sources that failed", "1");
        TestPanel.Snapshot snapshot = builder.build();
        assertEquals(1, snapshot.sections().get(0).rows().size());
        TestPanel.Section notes = snapshot.sections().get(1);
        assertEquals(TestPanel.NOTES_TITLE, notes.title());
        assertEquals("Sources that failed", notes.rows().get(0).label());
        assertEquals("Rows cut off", notes.rows().get(1).label());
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
        assertEquals(TestPanel.MAX_SECTIONS_IN_PACKET, snapshot.sections().size());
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

    @Test
    void aPanelTooLargeForTheScreenIsDrawnSmallerUntilItFits() {
        // The sizes are tried largest first and end at half size.
        assertEquals(1.0F, TestPanelLayout.SCALES[0]);
        for (int i = 1; i < TestPanelLayout.SCALES.length; i++) {
            assertTrue(TestPanelLayout.SCALES[i] < TestPanelLayout.SCALES[i - 1]);
        }
        // The development run's default window is 427 x 240 GUI pixels. A panel 542 wide does
        // not fit at full size and does at three quarters.
        assertFalse(TestPanelLayout.fits(542, 217, 1.0F, 427, 240, 4));
        assertFalse(TestPanelLayout.fits(542, 217, 0.85F, 427, 240, 4));
        assertTrue(TestPanelLayout.fits(542, 217, 0.75F, 427, 240, 4));
        // Height counts too, and the margin is kept on both sides.
        assertFalse(TestPanelLayout.fits(100, 233, 1.0F, 427, 240, 4));
        assertTrue(TestPanelLayout.fits(100, 232, 1.0F, 427, 240, 4));
        assertEquals(407, TestPanelLayout.scaled(542, 0.75F));
        assertEquals(100, TestPanelLayout.scaled(100, 1.0F));
    }

    @Test
    void aSmallerPanelMayHaveHigherColumns() {
        // 240 high, 4 free at top and bottom, 28 for padding and header.
        assertEquals(204, TestPanelLayout.columnRoom(240, 1.0F, 4, 28));
        assertEquals(436, TestPanelLayout.columnRoom(240, 0.5F, 4, 28));
        assertTrue(TestPanelLayout.columnRoom(240, 0.75F, 4, 28) > TestPanelLayout.columnRoom(240, 1.0F, 4, 28));
    }
}
