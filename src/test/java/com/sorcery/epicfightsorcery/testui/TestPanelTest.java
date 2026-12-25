package com.sorcery.epicfightsorcery.testui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
    void aShareIsShownAsThePercentageTheBarShows() {
        assertEquals("0%", TestPanel.percent(0.0F));
        assertEquals("0%", TestPanel.percent(-1.0F));
        // Any amount shows at least 1, and only a full one shows 100.
        assertEquals("1%", TestPanel.percent(0.001F));
        assertEquals("85%", TestPanel.percent(0.857F));
        assertEquals("99%", TestPanel.percent(0.999F));
        assertEquals("100%", TestPanel.percent(1.0F));
        assertEquals("100%", TestPanel.percent(3.0F));
        assertEquals("0%", TestPanel.percent(Float.NaN));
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
        TestPanel.Snapshot snapshot = new TestPanel.Snapshot(true, manySections, 0);
        assertEquals(TestPanel.MAX_SECTIONS_IN_PACKET, snapshot.sections().size());
        assertEquals(TestPanel.MAX_ROWS, snapshot.sections().get(0).rows().size());
        assertEquals(0, new TestPanel.Snapshot(true, null, 0).sections().size());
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
    void thePanelIsOnlyDrawnAtSizesThatKeepItsLettersEven() {
        // GUI scale 4: one GUI pixel is 4 screen pixels, so 4/4, 3/4 and 2/4 are whole screen pixels.
        assertArrayEquals(new float[] {1.0F, 0.75F, 0.5F}, TestPanelLayout.scalesFor(4));
        assertArrayEquals(new float[] {1.0F, 0.5F}, TestPanelLayout.scalesFor(2));
        assertArrayEquals(new float[] {1.0F, 2 / 3.0F}, TestPanelLayout.scalesFor(3));
        // GUI scale 1 has nothing smaller that can be read; a broken value still gives one size.
        assertArrayEquals(new float[] {1.0F}, TestPanelLayout.scalesFor(1));
        assertArrayEquals(new float[] {1.0F}, TestPanelLayout.scalesFor(0));
        // GUI scale 6 is what the game picks on a 2560x1440 screen: down to 2 of 6 screen pixels.
        assertArrayEquals(new float[] {1.0F, 5 / 6.0F, 4 / 6.0F, 3 / 6.0F, 2 / 6.0F}, TestPanelLayout.scalesFor(6));
        for (int guiScale = 1; guiScale <= 8; guiScale++) {
            float[] scales = TestPanelLayout.scalesFor(guiScale);
            assertEquals(1.0F, scales[0]);
            float smallest = scales[scales.length - 1];
            // Never below half size, except where half size is still more than two screen pixels per GUI pixel.
            assertTrue(smallest >= TestPanelLayout.SMALLEST_SCALE - 0.0001F || smallest * guiScale >= 2.0F - 0.0001F,
                "GUI scale " + guiScale + " goes down to " + smallest);
        }
    }

    /**
     * A panel of one group that is 260 wide: as high as its lines when the column has room, two columns otherwise.
     * 28 more for its padding and title bar, about what they take on these screens.
     */
    private static int[] panelOf(int linesHigh, int columnRoom) {
        int height = linesHigh * TestPanelLayout.LINE_HEIGHT;
        return height <= columnRoom ? new int[] {260, height + 28} : new int[] {530, height / 2 + 28};
    }

    @Test
    void thePanelTakesAtMostAThirdOfTheScreensWidth() {
        float[] scales = TestPanelLayout.scalesFor(2);
        // A large screen: full size, 260 of 960 wide.
        assertEquals(1.0F, TestPanelLayout.pickScale(scales, room -> panelOf(40, room), 960, 540, 4, 28));
        // The development run's default window, 427 x 240: at full size the panel needs two
        // columns and 530 pixels; at half size one column fits and takes 130 of 427, under a third.
        assertEquals(0.5F, TestPanelLayout.pickScale(scales, room -> panelOf(40, room), 427, 240, 4, 28));
        // 1920x1080 at GUI scale 4 is 480 x 270: three quarters is not enough, half is.
        assertEquals(0.5F, TestPanelLayout.pickScale(TestPanelLayout.scalesFor(4), room -> panelOf(40, room), 480, 270, 4, 28));
        // A short panel on the same screen: 260 wide, and a third of 480 is 160, so only half size (130) does.
        assertEquals(0.5F, TestPanelLayout.pickScale(TestPanelLayout.scalesFor(4), room -> panelOf(10, room), 480, 270, 4, 28));
    }

    /**
     * The author's remark of 2026-12-22: the panel covered "a bit less than half of the screen".
     * That is what the first rule gave on a 2560x1440 screen, where the game has 427x240 GUI
     * pixels at GUI scale 6: half the width was allowed and half size was the smallest, so a
     * panel as long as the real one stood in two columns, 265 of 427 wide. Now a third of the
     * width is the limit and the sizes go down to a third, where one column is enough.
     */
    @Test
    void onALargeScreenThePanelIsSmallerThanTheFirstRuleMadeIt() {
        int lines = 64;
        // The first rule: sizes 1, 5/6, 4/6 and 1/2, at most half the width. None kept to it, so the smallest, 1/2.
        float[] firstRuleSizes = {1.0F, 5 / 6.0F, 4 / 6.0F, 0.5F};
        float before = TestPanelLayout.pickScale(firstRuleSizes, room -> panelOf(lines, room), 427, 240, 4, 28, 0.5F);
        assertEquals(0.5F, before);
        assertEquals(265, TestPanelLayout.scaled(panelOf(lines, TestPanelLayout.columnRoom(240, before, 4, 28))[0], before));

        float now = TestPanelLayout.pickScale(TestPanelLayout.startScales(6), room -> panelOf(lines, room), 427, 240, 4, 28);
        assertEquals(1 / 3.0F, now, 0.0001F);
        int[] size = panelOf(lines, TestPanelLayout.columnRoom(240, now, 4, 28));
        // One column: 87 of 427 pixels wide, a fifth of the screen, and still inside its height.
        assertEquals(87, TestPanelLayout.scaled(size[0], now));
        assertTrue(TestPanelLayout.scaled(size[1], now) <= 240 - 8);
    }

    /**
     * 1920x1080 is 480x270 at GUI scale 4. The even-lettered sizes end at a half there, and at
     * a half a panel as long as the real one still stands in two columns, 265 of 480 wide. The
     * next step, 40%, has room for one column.
     */
    @Test
    void onA1080pScreenThePanelGoesBelowTheEvenLetteredSizes() {
        int lines = 57;
        float before = TestPanelLayout.pickScale(new float[] {1.0F, 0.75F, 0.5F}, room -> panelOf(lines, room), 480, 270, 4, 28, 0.5F);
        assertEquals(0.5F, before);
        assertEquals(265, TestPanelLayout.scaled(panelOf(lines, TestPanelLayout.columnRoom(270, before, 4, 28))[0], before));

        float now = TestPanelLayout.pickScale(TestPanelLayout.startScales(4), room -> panelOf(lines, room), 480, 270, 4, 28);
        assertEquals(0.4F, now);
        int[] size = panelOf(lines, TestPanelLayout.columnRoom(270, now, 4, 28));
        assertEquals(104, TestPanelLayout.scaled(size[0], now));
        assertTrue(TestPanelLayout.scaled(size[1], now) <= 270 - 8);
    }

    /**
     * The one place where nothing gets smaller: the 854x480 window of the development run,
     * 427x240 at GUI scale 2. Half size is one screen pixel per GUI pixel there; anything
     * below cannot be read. The short view and the "-" button are what help on that screen.
     */
    @Test
    void inTheSmallDevelopmentWindowTheFullPanelStaysAtHalfSize() {
        assertEquals(0.5F, TestPanelLayout.pickScale(TestPanelLayout.startScales(2), room -> panelOf(57, room), 427, 240, 4, 28));
    }

    @Test
    void thePanelStartsAtAboutSeventyPercentWithEvenLetters() {
        // The author, 2026-12-22: at full size the panel was too large. It starts at the
        // even-lettered size nearest to 70%, and may go down from there on a small screen.
        // After the even-lettered sizes come tenths, while a GUI pixel is still 1.5 screen pixels:
        // at GUI scale 4 that is 40% (1.6 pixels), and 30% (1.2) is left out.
        assertArrayEquals(new float[] {0.75F, 0.5F, 0.4F}, TestPanelLayout.startScales(4));
        assertArrayEquals(new float[] {2 / 3.0F, 0.6F, 0.5F}, TestPanelLayout.startScales(3));
        // At GUI scale 2 half size is one screen pixel already: nothing readable below it.
        assertArrayEquals(new float[] {0.5F}, TestPanelLayout.startScales(2));
        // Equally far from 80% and 60%: the smaller one.
        assertArrayEquals(new float[] {0.6F, 0.4F, 0.3F}, TestPanelLayout.startScales(5));
        assertArrayEquals(new float[] {4 / 6.0F, 3 / 6.0F, 2 / 6.0F, 0.3F}, TestPanelLayout.startScales(6));
        // At GUI scale 1 there is only full size.
        assertArrayEquals(new float[] {1.0F}, TestPanelLayout.startScales(1));
        for (int guiScale = 1; guiScale <= 8; guiScale++) {
            float[] scales = TestPanelLayout.startScales(guiScale);
            assertTrue(scales.length >= 1);
            if (guiScale >= 2) {
                assertTrue(scales[0] < 1.0F, "the panel starts below full size at GUI scale " + guiScale);
            }
            assertTrue(scales[0] >= TestPanelLayout.SMALLEST_SCALE);
        }
        // Where the starting size keeps to a third of the width it is used as it is: 260 x 0.75 = 195 of 960.
        assertEquals(0.75F, TestPanelLayout.pickScale(TestPanelLayout.startScales(4), room -> panelOf(10, room), 960, 540, 4, 28));
        // On a narrower screen the next smaller size is taken.
        assertEquals(0.5F, TestPanelLayout.pickScale(TestPanelLayout.startScales(4), room -> panelOf(10, room), 480, 270, 4, 28));
        assertEquals(0.5F, TestPanelLayout.pickScale(TestPanelLayout.startScales(4), room -> panelOf(40, room), 480, 270, 4, 28));
    }

    @Test
    void aSizeThePlayerChoseMayTakeTheWholeWidthButNotMore() {
        float[] wanted = {1.5F, 1.4F, 1.3F, 1.2F, 1.1F, 1.0F, 0.9F, 0.8F, 0.7F, 0.6F, 0.5F};
        // A panel 200 x 100 on a screen 480 x 270: 150% is 300 x 150 and fits, though it is more than a third of the width.
        assertEquals(1.5F, TestPanelLayout.pickScale(wanted, room -> new int[] {200, 100}, 480, 270, 4, 28, 1.0F));
        // With the third-of-the-width rule of the starting size the same panel would be held at 80%.
        assertEquals(0.8F, TestPanelLayout.pickScale(wanted, room -> new int[] {200, 100}, 480, 270, 4, 28));
        // 400 wide: 150% would be 600, wider than the screen. 120% is 480 and just fits.
        assertEquals(1.2F, TestPanelLayout.pickScale(wanted, room -> new int[] {400, 100}, 480, 270, 4, 28, 1.0F));
        // Too high for the screen at every size above 100%.
        assertEquals(1.0F, TestPanelLayout.pickScale(wanted, room -> new int[] {100, 262}, 480, 270, 4, 28, 1.0F));
    }

    @Test
    void whenNoSizeKeepsToItsShareOfTheScreenTheSmallestIsTaken() {
        // A panel that is always 2000 wide never fits; the smallest size covers the least.
        assertEquals(0.5F, TestPanelLayout.pickScale(TestPanelLayout.scalesFor(4), room -> new int[] {2000, 100}, 480, 270, 4, 28));
        assertEquals(1.0F, TestPanelLayout.pickScale(TestPanelLayout.scalesFor(1), room -> new int[] {2000, 100}, 480, 270, 4, 28));
        // Too high counts like too wide.
        assertEquals(0.5F, TestPanelLayout.pickScale(TestPanelLayout.scalesFor(2), room -> new int[] {100, 300}, 427, 240, 4, 28));
    }

    @Test
    void aSmallerPanelMayHaveHigherColumns() {
        // 240 high, 4 free at top and bottom, 28 for padding and title bar.
        assertEquals(204, TestPanelLayout.columnRoom(240, 1.0F, 4, 28));
        assertEquals(436, TestPanelLayout.columnRoom(240, 0.5F, 4, 28));
        assertTrue(TestPanelLayout.columnRoom(240, 0.75F, 4, 28) > TestPanelLayout.columnRoom(240, 1.0F, 4, 28));
        assertEquals(407, TestPanelLayout.scaled(542, 0.75F));
        assertEquals(100, TestPanelLayout.scaled(100, 1.0F));
    }

    // =====================================================================
    // The short view (the author's request of 2026-12-22)
    // =====================================================================

    @Test
    void theShortViewIsOneGroupOfTheRowsThatMatterInAFight() {
        TestPanel.Snapshot full = new TestPanel.Builder()
            .section("Cursed energy").fightRow("CE", "57.0 / 100.0").row("Reserve", "30.0")
            .section("Focus").fightRow("Focus", "85%").row("Charge key", "up")
            .section("Epic Fight").row("Health", "20.0 / 20.0")
            .build();
        assertEquals(3, full.sections().size());
        assertEquals(5, full.rowCount());

        TestPanel.Snapshot shortView = full.shortView();
        assertTrue(shortView.on());
        assertEquals(1, shortView.sections().size());
        assertEquals(TestPanel.SHORT_TITLE, shortView.sections().get(0).title());
        // The marked rows, in the order of the full panel, and no others.
        assertEquals(List.of(new TestPanel.Row("CE", "57.0 / 100.0", true), new TestPanel.Row("Focus", "85%", true)),
            shortView.sections().get(0).rows());
    }

    @Test
    void aShortViewWithNothingToShowSaysSoAndAPanelThatIsOffStaysOff() {
        TestPanel.Snapshot noFightRows = new TestPanel.Builder().section("Epic Fight").row("Health", "20.0 / 20.0").build();
        TestPanel.Snapshot shortView = noFightRows.shortView();
        assertEquals(1, shortView.rowCount());
        assertEquals("Short view", shortView.sections().get(0).rows().get(0).label());
        // Debug mode off: there is nothing to draw in either view.
        assertFalse(TestPanel.Snapshot.OFF.shortView().on());
    }

    @Test
    void aPlainRowIsNotPartOfTheShortView() {
        assertFalse(new TestPanel.Row("Reserve", "30.0").fight());
        assertTrue(new TestPanel.Row("CE", "57.0", true).fight());
    }
}
