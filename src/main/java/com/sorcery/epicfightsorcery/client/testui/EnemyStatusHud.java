package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.testui.EnemyState;
import com.sorcery.epicfightsorcery.testui.TestPanelLayout;
import com.sorcery.epicfightsorcery.text.NumberText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The content of the window "Enemy status": what the enemy the player fights does right now, in large letters, how long
 * his stun still lasts, how long the last one was, and his health (the author's request of 2026-12-25). While he can do
 * nothing the whole headline is gold, so that it is seen without looking at it.
 * <p>
 * The client only draws. The server chooses the enemy and counts ({@code testui/EnemyWatch}).
 */
final class EnemyStatusHud {
    private EnemyStatusHud() {}

    private static final int PADDING = 4;
    /** Tunes how much larger than the other letters those of the state are. */
    private static final float LARGE = 1.5F;
    private static final int HEADLINE = 20;
    /** Tunes the width: "Knocked down" with its seconds fits in large letters. */
    static final int WIDTH = 164;
    static final int HEIGHT = HEADLINE + 3 * TestPanelLayout.LINE_HEIGHT + 2 * PADDING;

    /** While the switch on F7 is on. */
    static boolean isOn() {
        return TestPanelHud.received().enemy() != null;
    }

    static void draw(GuiGraphics graphics, UiSize size) {
        EnemyState enemy = TestPanelHud.received().enemy();
        if (enemy == null) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        if (!enemy.isSomebody()) {
            headline(graphics, font, Component.translatable("ui.epicfight_sorcery.enemy.nobody"), "", UiTheme.TEXT_OFF);
            return;
        }
        boolean helpless = enemy.kind().helpless();
        if (helpless) {
            graphics.fill(0, 0, size.width(), HEADLINE, UiTheme.GOLD);
        }
        String left = helpless && enemy.ticksLeft() > 0 ? seconds(enemy.ticksLeft()) + " s" : "";
        headline(graphics, font, Component.translatable(enemy.kind().langKey()), left, colorOf(enemy.kind()));

        // A stun shorter than a glance is still told for two seconds, in the color it had.
        if (enemy.lastTicks() > 0) {
            line(graphics, font, 0, Component.translatable(enemy.lastKind().overLangKey(), seconds(enemy.lastTicks())), UiTheme.GOLD);
        } else if (enemy.stunProof() && !helpless) {
            line(graphics, font, 0, Component.translatable("ui.epicfight_sorcery.enemy.stun_proof"), UiTheme.TEXT_DIM);
        }
        line(graphics, font, 1, Component.literal(font.plainSubstrByWidth(enemy.name(), WIDTH - 2 * PADDING)), UiTheme.TEXT);
        line(graphics, font, 2, Component.translatable("ui.epicfight_sorcery.enemy.health",
            NumberText.oneDecimal(enemy.health()), NumberText.oneDecimal(enemy.maxHealth())), UiTheme.TEXT_DIM);
    }

    private static int colorOf(EnemyState.Kind kind) {
        if (kind.helpless()) {
            // Dark letters on the gold ground.
            return UiTheme.BUTTON_OFF;
        }
        return kind == EnemyState.Kind.ATTACKING ? UiTheme.RED : UiTheme.TEXT;
    }

    private static String seconds(int ticks) {
        return NumberText.oneDecimal(NumberText.inSeconds(ticks));
    }

    /** The state on the left and the seconds at the right edge. */
    private static void headline(GuiGraphics graphics, Font font, Component state, String right, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(PADDING, PADDING, 0.0F);
        graphics.pose().scale(LARGE, LARGE, 1.0F);
        graphics.drawString(font, state, 0, 0, color, false);
        graphics.drawString(font, right, (int) ((WIDTH - 2 * PADDING) / LARGE) - font.width(right), 0, color, false);
        graphics.pose().popPose();
    }

    private static void line(GuiGraphics graphics, Font font, int index, Component text, int color) {
        graphics.drawString(font, text, PADDING, HEADLINE + PADDING + index * TestPanelLayout.LINE_HEIGHT, color, false);
    }
}
