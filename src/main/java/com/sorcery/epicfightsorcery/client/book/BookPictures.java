package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.book.StepNode;
import com.sorcery.epicfightsorcery.client.book.window.FrameShape;
import com.sorcery.epicfightsorcery.client.book.window.WindowArea;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The frames inside the book: the tabs, the cards of the paths and the panes of the steps. They are
 * cut from sheets in {@code textures/gui/book/}, one picture beside the other.
 * <p>
 * The pictures are a few pixels larger than the button or the tile they belong to, because roofs,
 * points and shadows stand over the edge. What a click hits is still the button.
 * <p>
 * Every pixel on the sheets is solid or empty, only the glow is half see-through: the frames are
 * drawn without blending, so a soft shadow painted into them would come out solid.
 */
final class BookPictures {

    /** How a tab's frame looks. The order is the one on the sheet. */
    enum Tab { CLOSED, HOVERED, OPEN }

    /** How a path's card looks. The order is the one on the sheet. */
    enum Card { OPEN, HOVERED, PICKED, PICKED_HOVERED, CHOSEN, CLOSED }

    private static final ResourceLocation TABS = picture("textures/gui/book/tabs.png");
    private static final int TAB_WIDTH = 36;
    private static final int TAB_HEIGHT = 34;
    /** Where the button's corner lies in a tab's picture: the roof stands above it. */
    private static final int TAB_X = 4;
    private static final int TAB_Y = 10;

    private static final ResourceLocation CARDS = picture("textures/gui/book/path_cards.png");
    private static final int CARD_WIDTH = 97;
    private static final int CARD_HEIGHT = 122;
    private static final int CARD_EDGE = 4;

    /** The narrow cards of the fighting styles: open, hovered, selected, selected and hovered; a row for each style. */
    private static final ResourceLocation STYLE_CARDS = picture("textures/gui/book/style_cards.png");
    private static final int STYLE_CARD_WIDTH = StyleCardButton.WIDTH + 2 * CARD_EDGE;
    private static final int STYLE_CARD_HEIGHT = StyleCardButton.HEIGHT + 2 * CARD_EDGE;
    private static final int STYLE_CARD_LOOKS = 4;

    private static final ResourceLocation NODES = picture("textures/gui/book/nodes.png");
    private static final int NODES_WIDTH = 128;
    private static final int NODES_HEIGHT = 58;
    private static final int PANE = 29;
    private static final int GLOW = 41;
    /** The small panes lie under the glow, the hovered one to the right. */
    private static final int SMALL_PANE = 17;

    static ResourceLocation picture(String file) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, file);
    }

    /**
     * @param x    the button's corner
     * @param open the open tab: all frames are in its page's colour, so there is a row for each on the sheet
     */
    static void tab(GuiGraphics graphics, int x, int y, BookTab open, Tab look) {
        graphics.blit(TABS, x - TAB_X, y - TAB_Y, look.ordinal() * (float) TAB_WIDTH, open.ordinal() * (float) TAB_HEIGHT,
                TAB_WIDTH, TAB_HEIGHT, Tab.values().length * TAB_WIDTH, BookTab.values().length * TAB_HEIGHT);
    }

    /** Adds the closed tabs to the frame's shape, where they stand on the window. */
    static void addTabs(FrameShape shape) {
        BookWindow.forEachPixel(TABS, TAB_WIDTH, TAB_HEIGHT, (x, y) -> {
            for (BookTab tab : BookTab.values()) {
                shape.add(WindowArea.PAGE_X + BookTabButton.leftOf(tab) - TAB_X + x, WindowArea.PAGE_Y + BookTabButton.TOP - TAB_Y + y);
            }
        });
    }

    static void card(GuiGraphics graphics, int x, int y, SorceryPath path, Card look) {
        graphics.blit(CARDS, x - CARD_EDGE, y - CARD_EDGE, look.ordinal() * (float) CARD_WIDTH, path.ordinal() * (float) CARD_HEIGHT,
                CARD_WIDTH, CARD_HEIGHT, Card.values().length * CARD_WIDTH, SorceryPath.values().length * CARD_HEIGHT);
    }

    static void styleCard(GuiGraphics graphics, int x, int y, FightingStyle style, boolean selected, boolean hovered) {
        int look = (selected ? 2 : 0) + (hovered ? 1 : 0);
        graphics.blit(STYLE_CARDS, x - CARD_EDGE, y - CARD_EDGE, look * (float) STYLE_CARD_WIDTH, style.ordinal() * (float) STYLE_CARD_HEIGHT,
                STYLE_CARD_WIDTH, STYLE_CARD_HEIGHT, STYLE_CARD_LOOKS * STYLE_CARD_WIDTH, FightingStyle.values().length * STYLE_CARD_HEIGHT);
    }

    /** @param x the middle of the pane */
    static void pane(GuiGraphics graphics, int x, int y, StepNode.State state, boolean hovered) {
        int column = switch (state) {
            case EARNED -> 0;
            case NEXT -> 1;
            case LOCKED -> 2;
        };
        graphics.blit(NODES, x - PANE / 2, y - PANE / 2, column * (float) PANE, hovered ? PANE : 0.0F, PANE, PANE,
                NODES_WIDTH, NODES_HEIGHT);
    }

    /** The small pane of a goal nobody can work on yet. {@code x} and {@code y} are its middle. */
    static void smallPane(GuiGraphics graphics, int x, int y, boolean hovered, float strength) {
        // Drawn at once and not collected, like the glow, so the blend mode set here is the one it uses.
        RenderSystem.enableBlend();
        graphics.setColor(1.0F, 1.0F, 1.0F, strength);
        graphics.blit(NODES, x - SMALL_PANE / 2, y - SMALL_PANE / 2, 3.0F * PANE + (hovered ? SMALL_PANE : 0), GLOW,
                SMALL_PANE, SMALL_PANE, NODES_WIDTH, NODES_HEIGHT);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /** The golden light behind the step the player is working on. */
    static void paneGlow(GuiGraphics graphics, int x, int y, float strength) {
        // The picture is drawn at once and not collected, so the blend mode set here is the one it uses.
        RenderSystem.enableBlend();
        graphics.setColor(1.0F, 1.0F, 1.0F, strength);
        graphics.blit(NODES, x - GLOW / 2, y - GLOW / 2, 3.0F * PANE, 0.0F, GLOW, GLOW, NODES_WIDTH, NODES_HEIGHT);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private BookPictures() {
    }
}
