package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.hud.CeHud;
import com.sorcery.epicfightsorcery.client.hud.CombatIndicator;
import com.sorcery.epicfightsorcery.client.hud.HudBox;
import com.sorcery.epicfightsorcery.client.hud.HudPositions;
import com.sorcery.epicfightsorcery.client.hud.HudSpots;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The screen on which the movable parts of the HUD are dragged to a new place: the test panel,
 * the block of the two bars, and the combat label (the author's request of 2026-12-21).
 * <p>
 * It opens and closes with the "Move the test UI" key. The game goes on behind it; the screen only frees
 * the mouse cursor. Each part has a frame, its name and its size in percent. Holding the left
 * mouse button on a part and moving the mouse drags it; a part cannot leave the screen. Turning
 * the mouse wheel over a part makes it larger or smaller, in steps of 10% from 50% to 150% (the
 * author's request of 2026-12-22). "Reset all" puts every part back where it is, and at the
 * size it has, when nobody changed them. Letting go of a part, turning the wheel, and closing the
 * screen write the places and sizes to a file on this computer ({@link HudPositions}), so they
 * are still there in the next world and after the game was closed.
 */
public final class HudMoveScreen extends Screen {

    /** Tunes the frame of a part that can be dragged, and of the one under the mouse or being dragged. */
    private static final int FRAME_COLOR = 0xFFFFFFFF;
    private static final int ACTIVE_FRAME_COLOR = 0xFFE8C860;
    /** Tunes the light wash over a part, so one that is not drawn right now can still be seen and grabbed. */
    private static final int WASH_COLOR = 0x40FFFFFF;
    /** Tunes the dark strip behind a part's name and behind the screen's two lines of text. */
    private static final int NAME_BACK_COLOR = 0xD0101018;
    /** Tunes the texts of this screen. */
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    private static final int BUTTON_WIDTH = 100;
    private static final int BUTTON_HEIGHT = 20;
    /** The buttons' top edge: below the title (at 8) and the two help lines (at 20 and 30). */
    private static final int BUTTONS_Y = 43;

    /**
     * One part that can be dragged: its id in the places file, its name on this screen, where
     * it is, and the size it is drawn at (1 = as designed).
     */
    private record Part(String id, Component name, HudBox box, float size) {}

    /** The id of the part being dragged, or null. */
    private String dragging;
    /** Where on the dragged part the mouse took hold, so the part does not jump under the cursor. */
    private double grabX;
    private double grabY;

    public HudMoveScreen() {
        super(Component.translatable("screen.epicfight_sorcery.move_hud.title"));
    }

    @Override
    protected void init() {
        // One narrow column in the top middle, under the two lines of text. Side by side the
        // buttons were 204 wide and reached onto the panel in its usual top right corner; at
        // the bottom they would lie on the bars. A part dragged under them is grabbed beside them.
        int x = (this.width - BUTTON_WIDTH) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
            .bounds(x, BUTTONS_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.epicfight_sorcery.move_hud.reset"),
                button -> {
                    HudPositions.reset();
                    HudPositions.save();
                })
            .bounds(x, BUTTONS_Y + BUTTON_HEIGHT + 2, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    /** The parts as they are placed right now. Later ones are drawn on top and are grabbed first. */
    private List<Part> parts() {
        Minecraft minecraft = Minecraft.getInstance();
        List<Part> parts = new ArrayList<>();
        LocalPlayer player = minecraft.player;
        boolean offhandSlotOnLeft = player != null && player.getMainArm() == HumanoidArm.RIGHT && !player.getOffhandItem().isEmpty();
        HudBox bars = CeHud.box(this.width, this.height, offhandSlotOnLeft);
        if (bars.width() > 0) {
            parts.add(new Part(HudSpots.BARS, Component.translatable("screen.epicfight_sorcery.move_hud.bars"), bars,
                CeHud.size(this.width, this.height, offhandSlotOnLeft)));
        }
        parts.add(new Part(HudSpots.COMBAT, Component.translatable("screen.epicfight_sorcery.move_hud.combat"),
            CombatIndicator.box(this.font, this.width, this.height), CombatIndicator.size(this.font, this.width, this.height)));
        HudBox panel = TestPanelHud.box(minecraft, this.width, this.height);
        if (panel != null) {
            parts.add(new Part(HudSpots.PANEL, Component.translatable("screen.epicfight_sorcery.move_hud.panel"), panel,
                TestPanelHud.size(minecraft, this.width, this.height)));
        }
        return parts;
    }

    /** The part under this point that is drawn last, or null. */
    private Part partAt(double mouseX, double mouseY) {
        List<Part> parts = this.parts();
        for (int i = parts.size() - 1; i >= 0; i--) {
            if (parts.get(i).box().contains(mouseX, mouseY)) {
                return parts.get(i);
            }
        }
        return null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Draws the two buttons. The HUD itself is drawn by the game behind this screen.
        super.render(graphics, mouseX, mouseY, partialTick);

        Part hovered = this.dragging == null ? this.partAt(mouseX, mouseY) : null;
        for (Part part : this.parts()) {
            HudBox box = part.box();
            boolean active = part.id().equals(this.dragging) || (hovered != null && hovered.id().equals(part.id()));
            // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
            graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), WASH_COLOR);
            graphics.renderOutline(box.x() - 1, box.y() - 1, box.width() + 2, box.height() + 2, active ? ACTIVE_FRAME_COLOR : FRAME_COLOR);
            // The name and the size stand on the part's top left corner, on a dark strip so they
            // can be read over whatever the part shows. On the part, not beside it: two parts
            // next to each other would write their names over one another.
            Component name = Component.translatable("screen.epicfight_sorcery.move_hud.part_size",
                part.name(), HudSpots.sizePercent(part.size()));
            int nameWidth = this.font.width(name);
            graphics.fill(box.x(), box.y(), box.x() + nameWidth + 4, box.y() + 11, NAME_BACK_COLOR);
            graphics.drawString(this.font, name, box.x() + 2, box.y() + 2, active ? ACTIVE_FRAME_COLOR : TEXT_COLOR, true);
        }

        // The three lines stand on a dark strip, so they can be read over a part that lies under them.
        Component help = Component.translatable("screen.epicfight_sorcery.move_hud.help");
        Component helpSize = Component.translatable("screen.epicfight_sorcery.move_hud.help_size");
        int textWidth = Math.max(this.font.width(this.title), Math.max(this.font.width(help), this.font.width(helpSize)));
        graphics.fill((this.width - textWidth) / 2 - 3, 5, (this.width + textWidth) / 2 + 3, 41, NAME_BACK_COLOR);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, TEXT_COLOR);
        graphics.drawCenteredString(this.font, help, this.width / 2, 20, TEXT_COLOR);
        graphics.drawCenteredString(this.font, helpSize, this.width / 2, 30, TEXT_COLOR);
    }

    /** No blur and no darkening: the point of this screen is to see the HUD while moving it. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // The key that opens this screen also closes it. Escape is handled by Screen itself.
        if (TestUiKeys.MOVE_HUD.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // The buttons come first; "true" means one of them took the click.
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        // Button 0 is the left mouse button.
        if (button == 0) {
            Part part = this.partAt(mouseX, mouseY);
            if (part != null) {
                this.dragging = part.id();
                this.grabX = mouseX - part.box().x();
                this.grabY = mouseY - part.box().y();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.dragging != null) {
            for (Part part : this.parts()) {
                if (part.id().equals(this.dragging)) {
                    HudPositions.moveTo(part.id(), (int) Math.round(mouseX - this.grabX), (int) Math.round(mouseY - this.grabY),
                        this.width, this.height, part.box().width(), part.box().height());
                }
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    /**
     * The mouse wheel over a part changes its size by one step: away from the player (a
     * positive number) for larger, toward them for smaller. The step starts from the size the
     * part is drawn at, so every turn inside the limits shows. A moved part keeps the corner
     * nearest the screen's edge still, because its place is the gap to that edge
     * ({@link HudSpots}); a part at its usual place grows as that place says.
     */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        // While a part is being dragged its size stays: the hold on it was taken at that size.
        if (scrollY == 0.0 || this.dragging != null) {
            return false;
        }
        Part part = this.partAt(mouseX, mouseY);
        if (part == null) {
            return false;
        }
        HudPositions.setSize(part.id(), HudSpots.stepSize(part.size(), scrollY > 0.0));
        // Written at once, like a place: a game window closed with this screen open must not lose it.
        HudPositions.save();
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.dragging != null) {
            this.dragging = null;
            // Written at once, not only when the screen closes: a game window closed with this
            // screen open must not lose the place.
            HudPositions.save();
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** Runs when the screen closes, by "Done", by Escape, or because another screen replaced it. */
    @Override
    public void removed() {
        this.dragging = null;
        HudPositions.save();
        super.removed();
    }

    /** The game goes on behind this screen, so values on the panel keep changing while it is moved. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
