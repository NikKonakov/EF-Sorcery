package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The window around the icon of a special move: lacquered wood held by red thread, the author's pick
 * of Dec 26. It has its own dark ground, so the sign is readable on grass, stone and lava. Whatever
 * shows a special in a window asks here.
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

    private static final ResourceLocation PICTURE = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID,
        "textures/gui/skills/weapon_innate/special_window.png");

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

    /** @param x the left edge of the icon, not of the window; y its upper edge */
    public static void draw(GuiGraphics graphics, State state, int x, int y) {
        graphics.blit(PICTURE, x - ICON, y - ICON, state.ordinal() * SIZE, 0.0F, SIZE, SIZE, State.values().length * SIZE, SIZE);
    }
}
