package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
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

    /**
     * The window with the bites of {@link SpecialFrame} out of it, for the special of the Zone: worked out of the style's own
     * picture as it is loaded, so that a new color or a resource pack's window is bitten too.
     *
     * @param ringed with the rings round a special that would be a Black Flash; the bites go through them
     * @param x      the left edge of the icon, not of the window; y its upper edge
     */
    static void drawBitten(GuiGraphics graphics, FightingStyle style, State state, boolean ringed, int x, int y) {
        boolean raspberry = BrawlerColour.turns(style);
        String name = (raspberry ? "raspberry_" : "") + (ringed ? "bitten_ringed" : "bitten");
        ResourceLocation bitten = DerivedTexture.of(picture(style), name, picture -> bitten(picture, raspberry, ringed));
        graphics.blit(bitten, x - ICON, y - ICON, state.ordinal() * SIZE, 0.0F, SIZE, SIZE, State.values().length * SIZE, SIZE);
    }

    private static NativeImage bitten(NativeImage picture, boolean raspberry, boolean ringed) {
        if (raspberry) {
            picture.applyToAllPixels(IconLook::raspberry);
        }
        for (int state = 0; state < State.values().length; state++) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int ring = ringed ? SpecialFrame.ringAt(x, y) : 0;
                    if (ring != 0) {
                        picture.setPixelRGBA(state * SIZE + x, y, IconLook.asThePictureKeepsIt(ring));
                    }
                    SpecialFrame.Bite bite = SpecialFrame.biteAt(x, y);
                    boolean isDrawn = (picture.getPixelRGBA(state * SIZE + x, y) >>> 24) != 0;
                    if (bite == SpecialFrame.Bite.GONE) {
                        picture.setPixelRGBA(state * SIZE + x, y, 0);
                    } else if (bite != SpecialFrame.Bite.WHOLE && isDrawn) {
                        picture.setPixelRGBA(state * SIZE + x, y, IconLook.asThePictureKeepsIt(bite == SpecialFrame.Bite.RIM_RED ? SpecialFrame.FLASH_RED : SpecialFrame.FLASH_BLACK));
                    }
                }
            }
        }
        return picture;
    }

    /** @param x the left edge of the icon, not of the window; y its upper edge */
    public static void draw(GuiGraphics graphics, FightingStyle style, State state, int x, int y) {
        graphics.blit(BrawlerColour.of(picture(style), style), x - ICON, y - ICON, state.ordinal() * SIZE, 0.0F, SIZE, SIZE, State.values().length * SIZE, SIZE);
    }
}
