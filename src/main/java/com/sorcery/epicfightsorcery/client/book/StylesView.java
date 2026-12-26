package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The page that tells the four styles apart (the author's request of Dec 26): the {@link StyleTriangle} of the window where
 * a style is chosen, and beside it a plate about one of them. A Sorcerer can read it from the first day. Nothing is chosen
 * here: that is {@link StyleChoiceScreen}, behind a button under the plate.
 */
final class StylesView {

    /** The plate, where the choice window has its panel. */
    static final int PLATE_X = 195;
    static final int PLATE_Y = 25;
    /** What stands under it: the button to the choice, or when there will be one. */
    static final int UNDER_PLATE_Y = PLATE_Y + StylePanel.READ_HEIGHT + 5;

    private final Font font;
    private final int left;
    private final int top;
    private final List<StyleMedalButton> medals = new ArrayList<>();
    /** The style the plate tells about while the mouse is on none. */
    private FightingStyle reads;

    /**
     * @param own    the style the player has
     * @param chosen false while the player has it only because everybody begins with it: then no medal has the gold ring
     * @param left   the page's corner on the screen
     */
    StylesView(Font font, FightingStyle own, boolean chosen, int left, int top) {
        this.font = font;
        this.left = left;
        this.top = top;
        this.reads = own;
        for (FightingStyle style : FightingStyle.values()) {
            this.medals.add(new StyleMedalButton(left, top, style, chosen && style == own, () -> this.reads = style));
        }
    }

    /** The screen adds them as its widgets, and {@link #drawOver} after them. */
    List<StyleMedalButton> medals() {
        return this.medals;
    }

    private FightingStyle looksAt() {
        return StyleMedalButton.pointedAt(this.medals).orElse(this.reads);
    }

    /** What lies under the medals. */
    void draw(GuiGraphics graphics) {
        FightingStyle now = this.looksAt();
        this.atPage(graphics, () -> StyleTriangle.draw(graphics, style -> style == now));
    }

    void drawOver(GuiGraphics graphics) {
        FightingStyle now = this.looksAt();
        this.atPage(graphics, () -> StyleTriangle.drawNames(graphics, this.font, style -> style == now));
        StylePanel.drawToRead(graphics, this.font, now, this.left + PLATE_X, this.top + PLATE_Y);
    }

    private void atPage(GuiGraphics graphics, Runnable draw) {
        graphics.pose().pushPose();
        graphics.pose().translate(this.left, this.top, 0.0F);
        draw.run();
        graphics.pose().popPose();
    }
}
