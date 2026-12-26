package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiFit;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.fightlog.FightLogLines;
import com.sorcery.epicfightsorcery.testui.TestPanelLayout;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The content of the fight log: the last few lines about hits, impacts, stuns and blocks, the
 * newest at the bottom (the author's request of 2026-12-22). It takes the place of the damage
 * lines the mod used to write into the chat. The window around it, its place and its buttons
 * come from {@code client/ui/UiBuilder}; {@link TestUiClient} declares it.
 * <p>
 * The client only draws. The lines come from the server one at a time
 * ({@code fightlog/FightLog}), and only while the player has debug mode on.
 * <p>
 * The window is as high as the lines there are, up to {@link FightLogLines#KEPT}, or up to
 * {@link FightLogLines#KEPT_SHORT} in the short view, so it covers no more of the fight than it
 * has to say. Before the first line it says that there is none yet.
 */
final class FightLogHud {
    private FightLogHud() {}

    /** Tunes the free space between the part's edge and its text. */
    private static final int PADDING = 3;
    /** Tunes how wide a line may be, in the font's own pixels; about 60 letters. A longer line ends in "...". */
    private static final int TEXT_WIDTH = 320;

    /**
     * The size the log is drawn at: the size the player gave it, or its starting size
     * ({@link FightLogLines#startSize}), lowered only when it would not fit on the screen. A full
     * log is what has to fit, so the letters do not change size while the lines come in.
     *
     * @param room   the screen without the window's title bar
     * @param chosen the size the player gave the log, or null
     */
    static UiFit fit(UiSize room, Float chosen) {
        int guiScale = (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale());
        float wanted = chosen != null ? chosen : FightLogLines.startSize(TestPanelLayout.scalesFor(guiScale));
        int width = TEXT_WIDTH + 2 * PADDING;
        return new UiFit(new UiSize(width, height(lines().size())),
            HudSpots.fitSize(wanted, width, height(FightLogLines.KEPT), room.width(), room.height()));
    }

    /** At least one line: an empty log says so. */
    private static int height(int lines) {
        return Math.max(1, lines) * TestPanelLayout.LINE_HEIGHT + 2 * PADDING;
    }

    private static List<FightLogLines.Line> lines() {
        return FightLogLines.ON_THIS_CLIENT.lines(HudPositions.isShort(HudSpots.LOG) ? FightLogLines.KEPT_SHORT : FightLogLines.KEPT);
    }

    static void draw(GuiGraphics graphics, UiSize size) {
        Font font = Minecraft.getInstance().font;
        List<FightLogLines.Line> lines = lines();
        if (lines.isEmpty()) {
            graphics.drawString(font, Component.translatable("ui.epicfight_sorcery.log.empty"), PADDING, PADDING, UiTheme.TEXT_DIM, false);
        }
        long now = System.currentTimeMillis();
        for (int i = 0; i < lines.size(); i++) {
            FightLogLines.Line line = lines.get(i);
            // An old line is drawn in grey, a new one in white.
            int level = Math.round(255.0F * FightLogLines.brightness(now - line.addedAt()));
            int color = 0xFF000000 | level << 16 | level << 8 | level;
            graphics.drawString(font, fitted(font, line.text()), PADDING, PADDING + i * TestPanelLayout.LINE_HEIGHT, color, false);
        }
    }

    /** The line, or its start with "..." when it is wider than the part. */
    private static String fitted(Font font, String text) {
        if (font.width(text) <= TEXT_WIDTH) {
            return text;
        }
        return font.plainSubstrByWidth(text, TEXT_WIDTH - font.width("...")) + "...";
    }
}
