package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.MoveOrder;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * The funnel at the corner of the Moves page and the small window it opens: the orders of the moves, with a tick at the one the page has
 * now (the author, Dec 26). A click on one picks it and closes the window, and so does a click beside it.
 */
final class MoveOrderMenu {

    /** The funnel with its frame. */
    static final int SIZE = 16;
    private static final int ROW = 14;
    private static final int EDGE = 3;
    private static final int TICK_WIDTH = 17;
    /** Over the page and under its hints. */
    private static final float DEPTH = 300.0F;
    private static final int SOLID = 0xFF000000;

    /** The order the page had last. Kept like the book's tab. */
    private static MoveOrder order = MoveOrder.WHEN;

    private final UiAccent accent;
    private final Runnable changed;
    private final int right;
    private final int top;
    private final int width;
    private boolean open;

    /**
     * @param right   where the funnel ends, on the screen
     * @param changed the page has to be made anew
     */
    MoveOrderMenu(Font font, UiAccent accent, int right, int top, boolean open, Runnable changed) {
        this.accent = accent;
        this.changed = changed;
        this.right = right;
        this.top = top;
        this.open = open;
        int widest = 0;
        for (MoveOrder one : MoveOrder.values()) {
            widest = Math.max(widest, font.width(Component.translatable(one.nameKey())));
        }
        this.width = TICK_WIDTH + widest + 2 * EDGE;
    }

    static MoveOrder order() {
        return order;
    }

    boolean isOpen() {
        return this.open;
    }

    void close() {
        this.set(false);
    }

    private void set(boolean open) {
        this.open = open;
        this.changed.run();
    }

    /** Is this place the funnel's or the open window's? */
    boolean holds(double x, double y) {
        boolean onTheFunnel = x >= this.right - SIZE && x < this.right && y >= this.top && y < this.top + SIZE;
        return onTheFunnel || this.open && x >= this.right - this.width && x < this.right && y >= this.windowTop() && y < this.windowTop() + this.windowHeight();
    }

    private int windowTop() {
        return this.top + SIZE + 1;
    }

    private int windowHeight() {
        return MoveOrder.values().length * ROW + 2 * EDGE;
    }

    /** The funnel, and while the window is open a button for each order. */
    List<AbstractButton> buttons() {
        List<AbstractButton> buttons = new ArrayList<>();
        buttons.add(new Funnel());
        if (this.open) {
            for (MoveOrder one : MoveOrder.values()) {
                buttons.add(new Choice(one));
            }
        }
        return buttons;
    }

    /** The ground of the open window, under its buttons. */
    void drawWindow(GuiGraphics graphics) {
        if (this.open) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, DEPTH);
            UiTheme.hint(graphics, this.right - this.width, this.windowTop(), this.width, this.windowHeight(), this.accent);
            graphics.pose().popPose();
        }
    }

    private final class Funnel extends AbstractButton {
        Funnel() {
            super(MoveOrderMenu.this.right - SIZE, MoveOrderMenu.this.top, SIZE, SIZE, Component.translatable("book.epicfight_sorcery.moves.sort"));
        }

        @Override
        public void onPress() {
            MoveOrderMenu.this.set(!MoveOrderMenu.this.open);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            UiAccent accent = MoveOrderMenu.this.accent;
            boolean open = MoveOrderMenu.this.open;
            boolean lit = this.isHoveredOrFocused();
            int x = this.getX();
            int y = this.getY();
            graphics.fill(x, y, x + SIZE, y + SIZE, SOLID | (open || lit ? accent.base() : accent.dark()));
            graphics.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, open ? SOLID | accent.deep() : UiTheme.HINT);
            PixelIcon.FUNNEL.draw(graphics, x + (SIZE - PixelIcon.FUNNEL.width() + 1) / 2, y + 3, open || lit ? BookColors.GOLD : BookColors.TEXT);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private final class Choice extends AbstractButton {
        private final MoveOrder one;

        Choice(MoveOrder one) {
            super(MoveOrderMenu.this.right - MoveOrderMenu.this.width + 1, MoveOrderMenu.this.windowTop() + EDGE + one.ordinal() * ROW,
                    MoveOrderMenu.this.width - 2, ROW, Component.translatable(one.nameKey()));
            this.one = one;
        }

        @Override
        public void onPress() {
            order = this.one;
            MoveOrderMenu.this.close();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean now = this.one == order;
            boolean lit = this.isHoveredOrFocused();
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, DEPTH);
            if (now || lit) {
                graphics.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + ROW,
                        SOLID | (lit ? MoveOrderMenu.this.accent.dark() : MoveOrderMenu.this.accent.deep()));
            }
            if (now) {
                PixelIcon.CHECK.draw(graphics, this.getX() + 4, this.getY() + 3, BookColors.GOLD);
            }
            graphics.drawString(Minecraft.getInstance().font, this.getMessage(), this.getX() + TICK_WIDTH, this.getY() + 3,
                    now ? BookColors.GOLD : BookColors.TEXT, false);
            graphics.pose().popPose();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
