package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.fightlog.FightLogLines;
import com.sorcery.epicfightsorcery.testui.TestPanelLayout;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Draws the fight log: the last few lines about hits, impacts, stuns and blocks, the newest at
 * the bottom, on a dark see-through background (the author's request of 2026-12-22). It takes
 * the place of the damage lines the mod used to write into the chat.
 * <p>
 * The client only draws. The lines come from the server one at a time
 * ({@code fightlog/FightLog}), and only while the player has debug mode on. This layer draws
 * only while the test panel is on, which is the same rule seen from the client.
 * <p>
 * The part has a fixed shape, room for {@link FightLogLines#KEPT} lines, so that it can be
 * placed, sized and hidden on the arranging screen like the panel, also while it is empty. Only the
 * lines that exist get a background, from the bottom up: an empty log shows nothing at all.
 * <p>
 * Its usual place is the left edge under the combat label. The chat is lower on the same side,
 * the test panel is on the right.
 */
public final class FightLogHud {
    private FightLogHud() {}

    /** Tunes the free space between the part's edge and its text. */
    private static final int PADDING = 3;
    /** Tunes how wide a line may be, in the font's own pixels; about 60 letters. A longer line ends in "...". */
    private static final int TEXT_WIDTH = 320;
    /** The part's width and height at full size. */
    private static final int DESIGNED_WIDTH = TEXT_WIDTH + 2 * PADDING;
    private static final int DESIGNED_HEIGHT = FightLogLines.KEPT * TestPanelLayout.LINE_HEIGHT + 2 * PADDING;
    /** Where the part is when nobody moved it: at the left edge, under the combat label. */
    private static final int DEFAULT_X = 4;
    private static final int DEFAULT_Y = 40;

    // Colors are written as 0xAARRGGBB: opacity, red, green, blue. FF is fully opaque.

    /** Tunes the background: nearly black, see-through enough to watch the fight behind it. */
    private static final int BACKGROUND_COLOR = 0x90101018;

    /** Called by Minecraft every frame as one layer of the HUD. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        // hideGui is F1. A log the player hid on the arranging screen is not drawn; that screen shows where it is.
        if (!TestPanelHud.isOn(minecraft) || minecraft.options.hideGui || HudPositions.isHidden(HudSpots.LOG)) {
            return;
        }
        // The F3 screen writes down the left side, where the log is until it is moved.
        if (minecraft.gui.getDebugOverlay().showDebugScreen() && !HudPositions.isMoved(HudSpots.LOG)) {
            return;
        }
        List<FightLogLines.Line> lines = FightLogLines.ON_THIS_CLIENT.lines();
        if (lines.isEmpty()) {
            return;
        }
        Font font = minecraft.font;
        HudBox box = box(graphics.guiWidth(), graphics.guiHeight());
        float size = size(graphics.guiWidth(), graphics.guiHeight());
        graphics.pose().pushPose();
        // Everything below is drawn from the part's own top left corner, at the part's size.
        graphics.pose().translate((float) box.x(), (float) box.y(), 0.0F);
        graphics.pose().scale(size, size, 1.0F);
        // The lines stand on the part's bottom edge: the newest is always at the same place.
        int top = DESIGNED_HEIGHT - PADDING - lines.size() * TestPanelLayout.LINE_HEIGHT;
        graphics.fill(0, top - PADDING, DESIGNED_WIDTH, DESIGNED_HEIGHT, BACKGROUND_COLOR);
        long now = System.currentTimeMillis();
        for (int i = 0; i < lines.size(); i++) {
            FightLogLines.Line line = lines.get(i);
            // An old line is drawn in grey, a new one in white.
            int level = Math.round(255.0F * FightLogLines.brightness(now - line.addedAt()));
            int color = 0xFF000000 | level << 16 | level << 8 | level;
            graphics.drawString(font, fitted(font, line.text()), PADDING, top + i * TestPanelLayout.LINE_HEIGHT, color, false);
        }
        graphics.pose().popPose();
    }

    /** The line, or its start with "..." when it is wider than the part. */
    private static String fitted(Font font, String text) {
        if (font.width(text) <= TEXT_WIDTH) {
            return text;
        }
        return font.plainSubstrByWidth(text, TEXT_WIDTH - font.width("...")) + "...";
    }

    /**
     * Where the log is and how large, in GUI pixels, whether or not it has lines right now. A
     * place the player chose on the arranging screen wins over the usual one ({@link HudPositions}).
     */
    public static HudBox box(int guiWidth, int guiHeight) {
        float size = size(guiWidth, guiHeight);
        int width = HudSpots.scaled(DESIGNED_WIDTH, size);
        int height = HudSpots.scaled(DESIGNED_HEIGHT, size);
        return new HudBox(HudPositions.x(HudSpots.LOG, DEFAULT_X, guiWidth, width),
            HudPositions.y(HudSpots.LOG, DEFAULT_Y, guiHeight, height), width, height);
    }

    /**
     * The size the log is drawn at, 1 = full size: the size the player gave it on the move
     * screen, or its starting size ({@link FightLogLines#startSize}), lowered only when the
     * part would not fit on the screen.
     */
    public static float size(int guiWidth, int guiHeight) {
        int guiScale = (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale());
        float start = FightLogLines.startSize(TestPanelLayout.scalesFor(guiScale));
        return HudSpots.fitSize(HudPositions.sizeOr(HudSpots.LOG, start), DESIGNED_WIDTH, DESIGNED_HEIGHT, guiWidth, guiHeight);
    }
}
