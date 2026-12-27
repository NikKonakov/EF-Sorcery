package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The window around the icon of a special move: lacquered wood held by thread, the author's pick.
 * It has its own dark ground, so the sign is readable on grass, stone and lava. Whatever
 * shows a special in a window asks here.
 * <p>
 * Thread and wood have the color of the fighting style, a muted
 * shade of the style's {@link com.sorcery.epicfightsorcery.client.ui.UiAccent}, in which its page
 * of the book is. The pictures are painted in it, one for each style: a new color needs new pictures.
 * The Brawler's is painted red and drawn in his own colour ({@link BrawlerColour}).
 */
public final class SpecialWindow {
    private SpecialWindow() {}

    /** What the window says about the move in it. Their order is the order in the picture. */
    public enum State {
        /** A press works. */
        READY,
        /** No move is possible now: darker. */
        OFF,
        /** The move has just begun: the frame lights up. */
        USED
    }

    /** One window. The thread at its corners reaches two pixels over the frame of 40. */
    static final int SIZE = 44;

    /** From the window's corner to the corner of the icon, which is 34 x 34. */
    static final int ICON = 5;

    /** For how many ticks the window stays lit after a move has begun. */
    static final int LIT = 8;

    /**
     * @param since ticks since a move last began; below 0 after a death, when the player's age starts anew
     * @param works whether a press gives a move now
     */
    static State stateOf(int since, boolean works) {
        if (since >= 0 && since < LIT) {
            return State.USED;
        }
        return works ? State.READY : State.OFF;
    }

    /** The large window of a style, its three states side by side. */
    static ResourceLocation picture(FightingStyle style) {
        return file("textures/gui/skills/weapon_innate/special_window_", style);
    }

    /** The small window of a move that waits. */
    static ResourceLocation smallPicture(FightingStyle style) {
        return file("textures/gui/skills/weapon_innate/special_window_small_", style);
    }

    private static ResourceLocation file(String start, FightingStyle style) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, start + style.commandWord() + ".png");
    }

    /** @param x the left edge of the icon, not of the window; y its upper edge */
    public static void draw(GuiGraphics graphics, FightingStyle style, State state, int x, int y) {
        graphics.blit(BrawlerColour.of(picture(style), style), x - ICON, y - ICON, state.ordinal() * SIZE, 0.0F, SIZE, SIZE, State.values().length * SIZE, SIZE);
    }
}
