package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiKeys;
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
 * screen's height asks for.
 * <p>
 * How large it is drawn. While the player has given it no size, it starts at about 70% of full
 * size ({@link TestPanelLayout#startScales}) and aims at a third of the screen's width at
 * most: when it would be wider than that, or higher than the screen, it is drawn smaller, as
 * far as the letters stay readable ({@link TestPanelLayout#pickScale}). On the arranging screen the player gives it a size from 30%
 * to 150% (the author's request of 2026-12-22); that size is kept with its place and is only
 * lowered when the panel would not fit on the screen. In a very small window even the smallest
 * size can be too large; then the panel starts at the screen's edge and its far end is cut off.
 * <p>
 * On the same screen the panel can be hidden, and set to a short view with only the rows that
 * matter in a fight ({@link TestPanel.Snapshot#shortView}).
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
    /**
     * Where the panel is when nobody moved it: in the top right corner, this far from the edges.
     * The left side has the combat label at the top and the bars at the bottom; the top right
     * has only the icons of potion effects.
     */
    private static final int DEFAULT_GAP = 4;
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

    /**
     * The panel ready to draw: the rows it shows (all of them, or the short view), its measures,
     * the size it is drawn at (1 = full size) and where it is on the screen.
     */
    private record Placed(TestPanel.Snapshot shown, Measured measured, float scale, HudBox box) {}

    /** Called by Minecraft every frame as one layer of the HUD. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        TestPanel.Snapshot snapshot = snapshot(minecraft);
        // hideGui is F1.
        // A panel the player hid on the arranging screen is not drawn; that screen shows where it is.
        if (snapshot == null || minecraft.options.hideGui || HudPositions.isHidden(HudSpots.PANEL)) {
            return;
        }
        // The F3 screen writes down both sides, also where the panel is until it is moved.
        // A panel the player put somewhere else stays, so both can be read together.
        if (minecraft.gui.getDebugOverlay().showDebugScreen() && !HudPositions.isMoved(HudSpots.PANEL)) {
            return;
        }
        Placed placed = place(minecraft.font, snapshot, graphics.guiWidth(), graphics.guiHeight());
        graphics.pose().pushPose();
        // Everything below is drawn from the panel's own top left corner, at the panel's scale.
        graphics.pose().translate((float) placed.box().x(), (float) placed.box().y(), 0.0F);
        graphics.pose().scale(placed.scale(), placed.scale(), 1.0F);
        draw(graphics, minecraft.font, placed.shown(), placed.measured());
        graphics.pose().popPose();
    }

    /**
     * Where the panel is and how large, for the arranging screen, or null when there is no panel to
     * draw: not in a world, or debug mode is off.
     */
    public static HudBox box(Minecraft minecraft, int guiWidth, int guiHeight) {
        TestPanel.Snapshot snapshot = snapshot(minecraft);
        if (snapshot == null) {
            return null;
        }
        return place(minecraft.font, snapshot, guiWidth, guiHeight).box();
    }

    /** The size the panel is drawn at right now, 1 = full size, for the arranging screen; 1 when there is no panel. */
    public static float size(Minecraft minecraft, int guiWidth, int guiHeight) {
        TestPanel.Snapshot snapshot = snapshot(minecraft);
        if (snapshot == null) {
            return 1.0F;
        }
        return place(minecraft.font, snapshot, guiWidth, guiHeight).scale();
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

    // The last panel measured, kept between frames. The rows change five times a second and the
    // screen almost never, so measuring every frame would be wasted work.
    private static TestPanel.Snapshot cachedSnapshot;
    private static int cachedWidth;
    private static int cachedHeight;
    private static int cachedGuiScale;
    private static String cachedKeyName;
    /** The size the player gave the panel when it was measured; NaN stands for "none". */
    private static float cachedWanted;
    private static boolean cachedShort;
    /** The rows the measured panel shows: the snapshot itself, or its short view. */
    private static TestPanel.Snapshot cachedShown;
    private static Measured cachedMeasured;
    private static float cachedScale;

    /**
     * Measures the panel for this screen and decides its size and place.
     * <p>
     * A panel the player gave no size starts small and keeps to a third of the screen's width. One
     * they gave a size has that size, lowered only as far as it takes to fit on the screen
     * ({@link TestPanelLayout#pickScale} for both). The place is asked for every frame, because
     * the player may be dragging the panel right now.
     */
    private static Placed place(Font font, TestPanel.Snapshot snapshot, int guiWidth, int guiHeight) {
        int guiScale = (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale());
        // The key's name as the Controls screen shows it, so the hint is right after a rebind.
        String keyName = UiKeys.ARRANGE.getTranslatedKeyMessage().getString();
        Float given = HudPositions.size(HudSpots.PANEL);
        float wanted = given == null ? Float.NaN : given;
        boolean shortNow = HudPositions.isShort(HudSpots.PANEL);
        // Float.compare treats NaN as equal to NaN, which "!=" does not.
        boolean sameSetup = guiWidth == cachedWidth && guiHeight == cachedHeight && guiScale == cachedGuiScale
            && keyName.equals(cachedKeyName) && Float.compare(wanted, cachedWanted) == 0 && shortNow == cachedShort
            && cachedSnapshot != null;
        // "!=" on purpose: a new packet makes a new object, and that is when the rows may have changed.
        if (snapshot != cachedSnapshot || !sameSetup) {
            TestPanel.Snapshot shown = shortNow ? snapshot.shortView() : snapshot;
            int chrome = 2 * PADDING + HEADER_HEIGHT;
            float scale = TestPanelLayout.pickScale(
                given == null ? TestPanelLayout.startScales(guiScale) : HudSpots.sizesDownFrom(given),
                columnRoom -> {
                    Measured measured = measure(font, shown, keyName, columnRoom);
                    return new int[] {measured.width(), measured.height()};
                },
                guiWidth, guiHeight, SCREEN_MARGIN, chrome,
                // A third of the screen for the starting size; the whole screen for a size the player chose.
                given == null ? TestPanelLayout.WIDTH_SHARE : 1.0F);
            if (sameSetup) {
                // Only the values changed. A value that gets longer may ask for a smaller size,
                // but a size once taken is kept: the letters must not grow and shrink while
                // the numbers run. The window, the view or the size the player chose start it anew.
                scale = Math.min(scale, cachedScale);
            }
            cachedMeasured = measure(font, shown, keyName, TestPanelLayout.columnRoom(guiHeight, scale, SCREEN_MARGIN, chrome));
            cachedShown = shown;
            cachedShort = shortNow;
            cachedScale = scale;
            cachedSnapshot = snapshot;
            cachedWidth = guiWidth;
            cachedHeight = guiHeight;
            cachedGuiScale = guiScale;
            cachedKeyName = keyName;
            cachedWanted = wanted;
        }
        int width = TestPanelLayout.scaled(cachedMeasured.width(), cachedScale);
        int height = TestPanelLayout.scaled(cachedMeasured.height(), cachedScale);
        // HudPositions never gives a place off the screen, moved or not.
        int x = HudPositions.x(HudSpots.PANEL, guiWidth - width - DEFAULT_GAP, guiWidth, width);
        int y = HudPositions.y(HudSpots.PANEL, DEFAULT_GAP, guiHeight, height);
        return new Placed(cachedShown, cachedMeasured, cachedScale, new HudBox(x, y, width, height));
    }

    /**
     * @param keyName    the name of the key that opens the arranging screen, for the hint in the header
     * @param columnRoom the height a column of groups may have, in the panel's own unscaled pixels
     */
    private static Measured measure(Font font, TestPanel.Snapshot snapshot, String keyName, int columnRoom) {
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
        Component hint = Component.translatable("hud.epicfight_sorcery.test_panel.hint", keyName);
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
