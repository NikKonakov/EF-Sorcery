package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiFit;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.core.command.MenuCommandPayload;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelLayout;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The content of the test panel: the mod's values for the local player, in groups.
 * The window around it, its place and its buttons come from
 * {@code client/ui/UiBuilder}, as for every element; {@link TestUiClient} declares it.
 * <p>
 * The client only draws. The rows come from the server, which sends them only while the player
 * has debug mode on ({@code dev/testui/TestUi}); with debug mode off there is nothing to draw.
 * <p>
 * The groups stand in as many columns as the screen's height asks for. The short view has only
 * the rows that matter in a fight ({@link TestPanel.Snapshot#shortView}).
 * <p>
 * How large it is drawn. While the player has given it no size, it starts at about 70% of full
 * size ({@link TestPanelLayout#startScales}) and aims at a third of the screen's width at
 * most: when it would be wider than that, or higher than the screen, it is drawn smaller, as
 * far as the letters stay readable ({@link TestPanelLayout#pickScale}). The player gives it a
 * size from 30% to 150%; that size is kept with its place
 * and is only lowered when the panel would not fit on the screen. In a very small window even the
 * smallest size can be too large; then the panel starts at the screen's edge and its far end is
 * cut off.
 */
public final class TestPanelHud {
    private TestPanelHud() {}

    /** Tunes the free space between the panel's edge and its text. */
    private static final int PADDING = 4;
    /** Tunes the free space between two columns of groups. */
    private static final int COLUMN_GAP = 10;
    /** Tunes the free space between a row's name and its value. */
    private static final int LABEL_GAP = 6;
    /** The panel keeps this far from the screen's edges when it works out how large it may be. */
    private static final int SCREEN_MARGIN = 4;

    /** The panel measured for one screen size: which column each group is in and how wide everything is. */
    private record Measured(List<Integer> columns, int[] columnWidths, int[] labelWidths, int width, int height) {}

    /** True while the server sends this client the panel, which means debug mode is on for the local player. */
    public static boolean isOn() {
        return snapshot() != null;
    }

    /** Tunes how long after asking for test mode it is not asked for again, in milliseconds: longer than the server's answer takes. */
    private static final long ASKED_MILLIS = 1000L;
    /** Tunes for how many of the player's first ticks in a world or after a respawn it is not asked for: the server's word that it is on may still be on its way. */
    private static final int ARRIVING_TICKS = 10;
    private static long askedAt = -ASKED_MILLIS;

    /**
     * Asks the server for test mode unless it is on: a switch of the client that works only with it starts it. The server's
     * {@code /sorcery test} switches it the other way each time, so two quick presses must not send it twice, and a press
     * before the server's word has arrived must not switch off what is on.
     */
    public static void askFor() {
        LocalPlayer player = Minecraft.getInstance().player;
        long now = Util.getMillis();
        if (isOn() || player == null || player.tickCount < ARRIVING_TICKS || now - askedAt < ASKED_MILLIS) {
            return;
        }
        askedAt = now;
        PacketDistributor.sendToServer(new MenuCommandPayload("test"));
    }

    private static TestPanel.Snapshot snapshot() {
        TestPanel.Snapshot snapshot = received();
        return snapshot.on() ? snapshot : null;
    }

    /** What the server sent last; {@link TestPanel.Snapshot#OFF} while there is nothing. */
    static TestPanel.Snapshot received() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? TestPanel.Snapshot.OFF : player.getData(SorceryAttachments.CLIENT_TEST_PANEL);
    }

    // The last panel measured, kept between frames. The rows change five times a second and the
    // screen almost never, so measuring every frame would be wasted work.
    private static TestPanel.Snapshot cachedSnapshot;
    private static UiSize cachedRoom;
    private static int cachedGuiScale;
    /** The size the player gave the panel when it was measured, or null for none. */
    private static Float cachedChosen;
    private static boolean cachedShort;
    /** The rows the measured panel shows: the snapshot itself, or its short view. */
    private static TestPanel.Snapshot cachedShown;
    private static Measured cachedMeasured;
    private static float cachedScale;

    /**
     * Measures the panel and decides how large it is drawn.
     * <p>
     * A panel the player gave no size starts small and keeps to a third of the screen's width. One
     * they gave a size has that size, lowered only as far as it takes to fit on the screen
     * ({@link TestPanelLayout#pickScale} for both).
     *
     * @param room   the screen without the window's title bar
     * @param chosen the size the player gave the panel, or null
     * @return null while there is no panel to draw: not in a world, or debug mode is off
     */
    static UiFit fit(UiSize room, Float chosen) {
        TestPanel.Snapshot snapshot = snapshot();
        if (snapshot == null) {
            return null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        int guiScale = (int) Math.round(minecraft.getWindow().getGuiScale());
        boolean shortNow = HudPositions.isShort(HudSpots.PANEL);
        boolean sameSetup = room.equals(cachedRoom) && guiScale == cachedGuiScale
            && Objects.equals(chosen, cachedChosen) && shortNow == cachedShort;
        // "!=" on purpose: a new packet makes a new object, and that is when the rows may have changed.
        if (snapshot != cachedSnapshot || !sameSetup) {
            TestPanel.Snapshot shown = shortNow ? snapshot.shortView() : snapshot;
            int chrome = 2 * PADDING;
            float scale = TestPanelLayout.pickScale(
                chosen == null ? TestPanelLayout.startScales(guiScale) : HudSpots.sizesDownFrom(chosen),
                columnRoom -> {
                    Measured measured = measure(font, shown, columnRoom);
                    return new int[] {measured.width(), measured.height()};
                },
                room.width(), room.height(), SCREEN_MARGIN, chrome,
                // A third of the screen for the starting size; the whole screen for a size the player chose.
                chosen == null ? TestPanelLayout.WIDTH_SHARE : 1.0F);
            if (sameSetup) {
                // Only the values changed. A value that gets longer may ask for a smaller size,
                // but a size once taken is kept: the letters must not grow and shrink while
                // the numbers run. The window, the view or the size the player chose start it anew.
                scale = Math.min(scale, cachedScale);
            }
            cachedMeasured = measure(font, shown, TestPanelLayout.columnRoom(room.height(), scale, SCREEN_MARGIN, chrome));
            cachedShown = shown;
            cachedShort = shortNow;
            cachedScale = scale;
            cachedSnapshot = snapshot;
            cachedRoom = room;
            cachedGuiScale = guiScale;
            cachedChosen = chosen;
        }
        return new UiFit(new UiSize(cachedMeasured.width(), cachedMeasured.height()), cachedScale);
    }

    /** @param columnRoom the height a column of groups may have, in the panel's own unscaled pixels */
    private static Measured measure(Font font, TestPanel.Snapshot snapshot, int columnRoom) {
        List<TestPanel.Section> sections = snapshot.sections();
        List<Integer> heights = new ArrayList<>();
        for (TestPanel.Section section : sections) {
            heights.add(TestPanelLayout.sectionHeight(section.rows().size()));
        }
        // Never less than a few lines, however small the screen.
        List<Integer> columns = TestPanelLayout.columns(heights, Math.max(4 * TestPanelLayout.LINE_HEIGHT, columnRoom));
        int columnCount = columns.isEmpty() ? 1 : columns.get(columns.size() - 1) + 1;

        int[] labelWidths = new int[columnCount];
        int[] valueWidths = new int[columnCount];
        int[] titleWidths = new int[columnCount];
        for (int i = 0; i < sections.size(); i++) {
            int column = columns.get(i);
            titleWidths[column] = Math.max(titleWidths[column], font.width(sections.get(i).title()));
            for (TestPanel.Row row : sections.get(i).rows()) {
                labelWidths[column] = Math.max(labelWidths[column], font.width(row.label()));
                valueWidths[column] = Math.max(valueWidths[column], font.width(row.value()));
            }
        }
        int[] columnWidths = new int[columnCount];
        int contentWidth = COLUMN_GAP * (columnCount - 1);
        for (int column = 0; column < columnCount; column++) {
            columnWidths[column] = Math.max(titleWidths[column], labelWidths[column] + LABEL_GAP + valueWidths[column]);
            contentWidth += columnWidths[column];
        }
        return new Measured(columns, columnWidths, labelWidths,
            contentWidth + 2 * PADDING, TestPanelLayout.height(heights, columns) + 2 * PADDING);
    }

    /** Draws the rows as {@link #fit} measured them last; {@code client/ui/UiElement} asks it right before. */
    static void draw(GuiGraphics graphics, UiSize size) {
        if (cachedMeasured == null) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        int column = -1;
        int columnLeft = PADDING;
        int y = PADDING;
        List<TestPanel.Section> sections = cachedShown.sections();
        for (int i = 0; i < sections.size(); i++) {
            if (cachedMeasured.columns().get(i) != column) {
                // A new column starts at the top, right of the one before it.
                if (column >= 0) {
                    columnLeft += cachedMeasured.columnWidths()[column] + COLUMN_GAP;
                }
                column = cachedMeasured.columns().get(i);
                y = PADDING;
            } else {
                y += TestPanelLayout.SECTION_GAP;
            }
            TestPanel.Section section = sections.get(i);
            graphics.drawString(font, section.title(), columnLeft, y, UiTheme.GOLD, true);
            y += TestPanelLayout.LINE_HEIGHT;
            int valueLeft = columnLeft + cachedMeasured.labelWidths()[column] + LABEL_GAP;
            for (TestPanel.Row row : section.rows()) {
                graphics.drawString(font, row.label(), columnLeft, y, UiTheme.TEXT_DIM, true);
                graphics.drawString(font, row.value(), valueLeft, y, UiTheme.TEXT, true);
                y += TestPanelLayout.LINE_HEIGHT;
            }
        }
    }
}
