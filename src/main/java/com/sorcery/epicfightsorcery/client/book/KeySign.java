package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.platform.InputConstants;
import com.sorcery.epicfightsorcery.book.BookMove;
import com.sorcery.epicfightsorcery.client.charge.ChargeKey;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.settings.KeyModifier;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;

/**
 * The picture of a key in the guide to the moves: a small mouse with the button lit for the left
 * and the right mouse button, a key cap with the key's name for everything else.
 * <p>
 * Which key it is comes from the player's own settings, because every one of them can be changed
 * under Options > Controls.
 *
 * @param name  the key's name in the player's language
 * @param mouse 0 = left mouse button, 1 = right, -1 = drawn as a key cap
 */
record KeySign(Component name, int mouse) {

    /** L and R are the two buttons, # the outline. */
    private static final String[] MOUSE = {
            " ####### ",
            "#LLL#RRR#",
            "#LLL#RRR#",
            "#LLL#RRR#",
            "#LLL#RRR#",
            "#########",
            "#       #",
            "#       #",
            "#       #",
            " #     # ",
            "  #####  "};
    private static final int MOUSE_WIDTH = 9;
    /** The cap's edge and the space beside the name, both sides together. */
    private static final int CAP_SPACE = 7;
    private static final String CUT = "...";

    static KeySign of(BookMove.Key key) {
        KeyMapping mapping = mappingOf(key);
        InputConstants.Key bound = mapping.getKey();
        boolean mouse = bound.getType() == InputConstants.Type.MOUSE && bound.getValue() <= InputConstants.MOUSE_BUTTON_RIGHT
                && mapping.getKeyModifier() == KeyModifier.NONE;
        return new KeySign(mapping.getTranslatedKeyMessage(), mouse ? bound.getValue() : -1);
    }

    private static KeyMapping mappingOf(BookMove.Key key) {
        return switch (key) {
            case ATTACK -> EpicFightInputAction.ATTACK.keyMapping();
            case SPECIAL -> EpicFightInputAction.WEAPON_INNATE_SKILL.keyMapping();
            case GUARD -> EpicFightInputAction.GUARD.keyMapping();
            case DODGE -> EpicFightInputAction.DODGE.keyMapping();
            case CHARGE -> ChargeKey.CHARGE;
            case JUMP -> Minecraft.getInstance().options.keyJump;
        };
    }

    /** The names of the keys that choose a leap, in the order {@link BookMove.When#sentenceKey} asks for: left, right, back, sneak. */
    static Object[] movementNames() {
        Options options = Minecraft.getInstance().options;
        return Stream.of(options.keyLeft, options.keyRight, options.keyDown, options.keyShift)
                .map(KeyMapping::getTranslatedKeyMessage).toArray();
    }

    /**
     * How a move is pressed with today's keys. Epic Fight wants the key of a special held down only
     * while it is also the key of an ordinary hit; on a key of its own a press is enough
     * ({@code ControlEngine}).
     */
    static BookMove.Press pressOf(BookMove move) {
        boolean ownKey = move.key() == BookMove.Key.SPECIAL
                && !InputManager.isBoundToSamePhysicalInput(EpicFightInputAction.ATTACK, EpicFightInputAction.WEAPON_INNATE_SKILL);
        return ownKey ? BookMove.Press.TAP : move.press();
    }

    /** @param most the widest it may be; a longer name is cut */
    int width(Font font, int most) {
        return this.mouse >= 0 ? MOUSE_WIDTH : font.width(this.text(font, most)) + CAP_SPACE;
    }

    private String text(Font font, int most) {
        String text = this.name.getString();
        int room = most - CAP_SPACE;
        return font.width(text) <= room ? text : font.plainSubstrByWidth(text, room - font.width(CUT)) + CUT;
    }

    /** @param y the top of the text line it stands in */
    void draw(GuiGraphics graphics, Font font, int x, int y, int most) {
        if (this.mouse >= 0) {
            // Some sixty small rectangles, collected first and sent to the graphics card in one go.
            graphics.drawManaged(() -> this.drawMouse(graphics, x, y - 2));
            return;
        }
        String text = this.text(font, most);
        int right = x + font.width(text) + CAP_SPACE;
        // A cap with its corners cut and a shadow at its foot.
        graphics.fill(x + 1, y - 3, right - 1, y + 9, UiTheme.TEXT_DIM);
        graphics.fill(x, y - 2, right, y + 8, UiTheme.TEXT_DIM);
        graphics.fill(x + 1, y - 2, right - 1, y + 7, UiTheme.ROW);
        graphics.fill(x + 1, y + 7, right - 1, y + 8, UiTheme.TEXT_OFF);
        graphics.drawString(font, text, x + 4, y - 1, UiTheme.TEXT, false);
    }

    private void drawMouse(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 1, y + 1, x + MOUSE_WIDTH - 1, y + MOUSE.length - 1, UiTheme.ROW);
        for (int row = 0; row < MOUSE.length; row++) {
            for (int column = 0; column < MOUSE_WIDTH; column++) {
                char sign = MOUSE[row].charAt(column);
                boolean lit = sign == (this.mouse == 0 ? 'L' : 'R');
                if (lit || sign == '#') {
                    graphics.fill(x + column, y + row, x + column + 1, y + row + 1, lit ? UiTheme.GOLD : UiTheme.TEXT_DIM);
                }
            }
        }
    }
}
