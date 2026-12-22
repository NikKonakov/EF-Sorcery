package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.hud.HudBox;
import com.sorcery.epicfightsorcery.client.hud.HudPositions;
import com.sorcery.epicfightsorcery.client.hud.HudSpots;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelLayout;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * Draws the test panel: the mod's values for the local player, in groups, on a dark see-through
 * background (the author's request of 2026-12-21).
 * <p>
 * The client only draws. The rows come from the server, which sends them only while the player
 * has debug mode on ({@code testui/TestUi}); with debug mode off there is nothing to draw and
 * this layer returns at once.
 * <p>
 * The look is plain on purpose: this is a tool for testing, not the game's interface. Plain
 * rectangles and the game's own font, no texture. The groups stand in as many columns as the
 * screen's height asks for, and a panel that is still too large for the screen is drawn smaller
 * until all of it is on the screen ({@link TestPanelLayout}), so no value is ever out of sight.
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
    /** Where the panel is when nobody moved it: on the left, below the combat label. */
    private static final int DEFAULT_X = 4;
    private static final int DEFAULT_Y = 44;
    /** The header is two lines: the panel's name, and which key moves it. */
    private static final int HEADER_HEIGHT = 2 * TestPanelLayout.LINE_HEIGHT + 2;

    // Colors are written as 0xAARRGGBB: opacity, red, green, blue. FF is fully opaque.

    /** Tunes the background: nearly black, see-through enough to watch the fight behind it. */
    private static final int BACKGROUND_COLOR = 0xB0101018;
    /** Tunes the one-pixel frame. */
    private static final int FRAME_COLOR = 0xFF5A5A70;
    /** Tunes the panel's name and the titles of the groups. */
    private static final int TITLE_COLOR = 0xFFE8C860;
    /** Tunes the names of the rows and the hint. */
    private static final int LABEL_COLOR = 0xFFB4B4C4;
    /** Tunes the values. */
    private static final int VALUE_COLOR = 0xFFFFFFFF;

    /** The panel measured for one screen size: which column each group is in and how wide everything is. */
    private record Measured(List<Integer> columns, int[] columnWidths, int[] labelWidths, int width, int height,
                            Component title, Component hint) {}

    /** The panel ready to draw: its measures, the size it is drawn at (1 = full size) and where it is on the screen. */
    private record Placed(Measured measured, float scale, HudBox box) {}

    /** Called by Minecraft every frame as one layer of the HUD. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        TestPanel.Snapshot snapshot = snapshot(minecraft);
        // hideGui is F1.
        if (snapshot == null || minecraft.options.hideGui) {
            return;
        }
        // The F3 screen writes over the whole left side, where the panel is until it is moved.
        // A panel the player put somewhere else stays, so both can be read together.
        if (minecraft.gui.getDebugOverlay().showDebugScreen() && !HudPositions.isMoved(HudSpots.PANEL)) {
            return;
        }
        Placed placed = place(minecraft.font, snapshot, graphics.guiWidth(), graphics.guiHeight());
        graphics.pose().pushPose();
        // Everything below is drawn from the panel's own top left corner, at the panel's scale.
        graphics.pose().translate((float) placed.box().x(), (float) placed.box().y(), 0.0F);
        graphics.pose().scale(placed.scale(), placed.scale(), 1.0F);
        draw(graphics, minecraft.font, snapshot, placed.measured());
        graphics.pose().popPose();
    }

    /**
     * Where the panel is and how large, for the move screen, or null when there is no panel to
     * draw: not in a world, or debug mode is off.
     */
    public static HudBox box(Minecraft minecraft, int guiWidth, int guiHeight) {
        TestPanel.Snapshot snapshot = snapshot(minecraft);
        if (snapshot == null) {
            return null;
        }
        return place(minecraft.font, snapshot, guiWidth, guiHeight).box();
    }

    /** True while the server sends this client the panel, which means debug mode is on for the local player. */
    public static boolean isOn(Minecraft minecraft) {
        return snapshot(minecraft) != null;
    }

    private static TestPanel.Snapshot snapshot(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return null;
        }
        TestPanel.Snapshot snapshot = player.getData(SorceryAttachments.CLIENT_TEST_PANEL);
        return snapshot.on() ? snapshot : null;
    }

    /**
     * Measures the panel for this screen and decides its size and place.
     * <p>
     * The sizes of {@link TestPanelLayout#SCALES} are tried from full size down, and the first
     * at which the whole panel is on the screen is taken. A smaller panel may have higher
     * columns, so it is measured again for every size. If even the smallest does not fit, the
     * smallest is used and the panel starts at the screen's edge.
     */
    private static Placed place(Font font, TestPanel.Snapshot snapshot, int guiWidth, int guiHeight) {
        Measured measured = null;
        float scale = 1.0F;
        for (float candidate : TestPanelLayout.SCALES) {
            scale = candidate;
            measured = measure(font, snapshot,
                TestPanelLayout.columnRoom(guiHeight, candidate, SCREEN_MARGIN, 2 * PADDING + HEADER_HEIGHT));
            if (TestPanelLayout.fits(measured.width(), measured.height(), candidate, guiWidth, guiHeight, SCREEN_MARGIN)) {
                break;
            }
        }
        int width = TestPanelLayout.scaled(measured.width(), scale);
        int height = TestPanelLayout.scaled(measured.height(), scale);
        // HudPositions never gives a place off the screen, moved or not.
        int x = HudPositions.x(HudSpots.PANEL, DEFAULT_X, guiWidth, width);
        int y = HudPositions.y(HudSpots.PANEL, DEFAULT_Y, guiHeight, height);
        return new Placed(measured, scale, new HudBox(x, y, width, height));
    }

    /**
     * @param columnRoom the height a column of groups may have, in the panel's own unscaled pixels
     */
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

        // Translatable, so a language file can rename them. The texts are in lang/en_us.json.
        Component title = Component.translatable("hud.epicfight_sorcery.test_panel.title");
        // getTranslatedKeyMessage is the key's name as the Controls screen shows it, so the hint is right after a rebind.
        Component hint = Component.translatable("hud.epicfight_sorcery.test_panel.hint", TestUiKeys.MOVE_HUD.getTranslatedKeyMessage());
        contentWidth = Math.max(contentWidth, Math.max(font.width(title), font.width(hint)));

        int width = contentWidth + 2 * PADDING;
        int height = 2 * PADDING + HEADER_HEIGHT + TestPanelLayout.height(heights, columns);
        return new Measured(columns, columnWidths, labelWidths, width, height, title, hint);
    }

    /** Draws the panel with its top left corner at 0, 0; {@link #render} has moved and scaled the drawing. */
    private static void draw(GuiGraphics graphics, Font font, TestPanel.Snapshot snapshot, Measured measured) {
        // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
        graphics.fill(0, 0, measured.width(), measured.height(), BACKGROUND_COLOR);
        graphics.renderOutline(0, 0, measured.width(), measured.height(), FRAME_COLOR);

        int left = PADDING;
        int top = PADDING;
        graphics.drawString(font, measured.title(), left, top, TITLE_COLOR, true);
        graphics.drawString(font, measured.hint(), left, top + TestPanelLayout.LINE_HEIGHT, LABEL_COLOR, true);

        int contentTop = top + HEADER_HEIGHT;
        int column = -1;
        int columnLeft = left;
        int y = contentTop;
        List<TestPanel.Section> sections = snapshot.sections();
        for (int i = 0; i < sections.size(); i++) {
            if (measured.columns().get(i) != column) {
                // A new column starts at the top, right of the one before it.
                if (column >= 0) {
                    columnLeft += measured.columnWidths()[column] + COLUMN_GAP;
                }
                column = measured.columns().get(i);
                y = contentTop;
            } else {
                y += TestPanelLayout.SECTION_GAP;
            }
            TestPanel.Section section = sections.get(i);
            graphics.drawString(font, section.title(), columnLeft, y, TITLE_COLOR, true);
            y += TestPanelLayout.LINE_HEIGHT;
            int valueLeft = columnLeft + measured.labelWidths()[column] + LABEL_GAP;
            for (TestPanel.Row row : section.rows()) {
                graphics.drawString(font, row.label(), columnLeft, y, LABEL_COLOR, true);
                graphics.drawString(font, row.value(), valueLeft, y, VALUE_COLOR, true);
                y += TestPanelLayout.LINE_HEIGHT;
            }
        }
    }
}
