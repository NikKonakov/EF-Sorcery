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
 * The screen on which the movable parts of the HUD are arranged: the test panel, the fight log,
 * the block of the two bars, and the combat label (the author's requests of 2026-12-21 and 2026-12-22).
 * <p>
 * It opens and closes with the "Move the test UI" key. The game goes on behind it; the screen
 * only frees the mouse cursor. Each part has a frame and, next to it, a small row of controls:
 * <ul>
 * <li>its name and its size in percent; holding the left mouse button on the name, or on the
 *     part, and moving the mouse drags the part, and a part cannot leave the screen;</li>
 * <li>"-" and "+" make it smaller or larger in steps of 10%, from 30% to 150%; the mouse wheel
 *     over the part does the same;</li>
 * <li>"Hide" stops the game from drawing it. On this screen a hidden part keeps a faint frame
 *     and its row, where "Show" brings it back, so nothing can be lost;</li>
 * <li>the test panel also has "Short" and "Full": the short view shows only the rows that
 *     matter in a fight.</li>
 * </ul>
 * "Reset all" undoes all of it: every part is at its usual place and size again, shown, the
 * panel in its full view. Every change is written at once to a file on this
 * computer ({@link HudPositions}), so it is still there in the next world and after the game
 * was closed.
 * <p>
 * The rows are drawn by this screen itself and are not Minecraft buttons: a row follows its
 * part while the part is dragged, and {@link HudControlStrip} keeps it on the screen.
 */
public final class HudMoveScreen extends Screen {

    /** Tunes the frame of a part that can be dragged, and of the one under the mouse or being dragged. */
    private static final int FRAME_COLOR = 0xFFFFFFFF;
    private static final int ACTIVE_FRAME_COLOR = 0xFFE8C860;
    /** Tunes the frame of a hidden part: grey, so it reads as "not there in the game". */
    private static final int HIDDEN_FRAME_COLOR = 0xFF808080;
    /** Tunes the light wash over a part, so one that is not drawn right now can still be seen and grabbed. */
    private static final int WASH_COLOR = 0x40FFFFFF;
    /** Tunes the wash over a hidden part: faint and dark. */
    private static final int HIDDEN_WASH_COLOR = 0x30000000;
    /** Tunes the dark strip behind a part's row of controls and behind the screen's lines of text. */
    private static final int NAME_BACK_COLOR = 0xD0101018;
    /** Tunes a button of a row, and the one under the mouse. */
    private static final int BUTTON_COLOR = 0xFF3A3A4C;
    private static final int BUTTON_HOVER_COLOR = 0xFF6A5A20;
    /** Tunes the texts of this screen. */
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int HIDDEN_TEXT_COLOR = 0xFFB0B0B0;

    private static final int BUTTON_WIDTH = 100;
    private static final int BUTTON_HEIGHT = 20;
    /** The buttons' top edge: below the title (at 8) and the help line (at 20). */
    private static final int BUTTONS_Y = 32;

    // The buttons of a row, in the order they stand.
    private static final int SMALLER = 0;
    private static final int LARGER = 1;
    private static final int HIDE = 2;
    /** Only the test panel has this one. */
    private static final int VIEW = 3;

    /**
     * One part that can be arranged: its id in the places file, its name on this screen, where
     * it is, the size it is drawn at (1 = as designed), and whether the game draws it.
     */
    private record Part(String id, Component name, HudBox box, float size, boolean hidden) {}

    /** The row of controls of one part, placed for this frame: the texts and where they stand. The buttons come first. */
    private record Controls(Part part, Component name, List<Component> buttons, HudControlStrip.Strip strip) {}

    /** The id of the part being dragged, or null. */
    private String dragging;
    /** Where on the dragged part the mouse took hold, so the part does not jump under the cursor. */
    private double grabX;
    private double grabY;
    /** Wheel movement not yet turned into a step, and the part it belongs to. */
    private double wheelRest;
    private String wheelPart;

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
                CeHud.size(this.width, this.height, offhandSlotOnLeft), HudPositions.isHidden(HudSpots.BARS)));
        }
        parts.add(new Part(HudSpots.COMBAT, Component.translatable("screen.epicfight_sorcery.move_hud.combat"),
            CombatIndicator.box(this.font, this.width, this.height), CombatIndicator.size(this.font, this.width, this.height),
            HudPositions.isHidden(HudSpots.COMBAT)));
        HudBox panel = TestPanelHud.box(minecraft, this.width, this.height);
        if (panel != null) {
            parts.add(new Part(HudSpots.PANEL, Component.translatable("screen.epicfight_sorcery.move_hud.panel"), panel,
                TestPanelHud.size(minecraft, this.width, this.height), HudPositions.isHidden(HudSpots.PANEL)));
        }
        // The fight log has a fixed shape, so it has a frame here also while it has no lines.
        parts.add(new Part(HudSpots.LOG, Component.translatable("screen.epicfight_sorcery.move_hud.log"),
            FightLogHud.box(this.width, this.height), FightLogHud.size(this.width, this.height),
            HudPositions.isHidden(HudSpots.LOG)));
        return parts;
    }

    /** The rows of controls of all parts, in the order of {@link #parts}. */
    private List<Controls> controls() {
        List<Controls> all = new ArrayList<>();
        for (Part part : this.parts()) {
            Component name = Component.translatable(
                part.hidden() ? "screen.epicfight_sorcery.move_hud.part_hidden" : "screen.epicfight_sorcery.move_hud.part_size",
                part.name(), HudSpots.sizePercent(part.size()));
            List<Component> buttons = new ArrayList<>();
            buttons.add(Component.translatable("screen.epicfight_sorcery.move_hud.smaller"));
            buttons.add(Component.translatable("screen.epicfight_sorcery.move_hud.larger"));
            // A button says what pressing it does.
            buttons.add(Component.translatable(part.hidden() ? "screen.epicfight_sorcery.move_hud.show" : "screen.epicfight_sorcery.move_hud.hide"));
            if (part.id().equals(HudSpots.PANEL)) {
                buttons.add(Component.translatable(HudPositions.isShort(HudSpots.PANEL)
                    ? "screen.epicfight_sorcery.move_hud.full" : "screen.epicfight_sorcery.move_hud.short"));
            }
            // Room is kept for the widest text each button can show and for the longest form of
            // the name, so that no button moves when a press changes a text (HudControlStrip).
            int[] textWidths = new int[buttons.size()];
            textWidths[SMALLER] = this.font.width(buttons.get(SMALLER));
            textWidths[LARGER] = this.font.width(buttons.get(LARGER));
            textWidths[HIDE] = Math.max(this.font.width(Component.translatable("screen.epicfight_sorcery.move_hud.hide")),
                this.font.width(Component.translatable("screen.epicfight_sorcery.move_hud.show")));
            if (buttons.size() > VIEW) {
                textWidths[VIEW] = Math.max(this.font.width(Component.translatable("screen.epicfight_sorcery.move_hud.short")),
                    this.font.width(Component.translatable("screen.epicfight_sorcery.move_hud.full")));
            }
            int nameRoom = this.font.width(Component.translatable("screen.epicfight_sorcery.move_hud.part_hidden",
                part.name(), HudSpots.sizePercent(HudSpots.LARGEST_SIZE)));
            all.add(new Controls(part, name, buttons, HudControlStrip.place(part.box().x(), part.box().y(),
                this.width, this.height, nameRoom, textWidths)));
        }
        return all;
    }

    /**
     * The controls a click at this point goes to, or null. Rows come before parts: every row is
     * drawn over every part, so a part lying on another part's row must not take its clicks.
     * Among rows, and among parts, the one drawn last wins.
     */
    private Controls controlsAt(List<Controls> all, double mouseX, double mouseY) {
        for (int i = all.size() - 1; i >= 0; i--) {
            if (all.get(i).strip().contains(mouseX, mouseY)) {
                return all.get(i);
            }
        }
        for (int i = all.size() - 1; i >= 0; i--) {
            if (all.get(i).part().box().contains(mouseX, mouseY)) {
                return all.get(i);
            }
        }
        return null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Draws the two buttons. The HUD itself is drawn by the game behind this screen.
        super.render(graphics, mouseX, mouseY, partialTick);

        // The two lines stand on a dark strip, so they can be read over a part that lies under
        // them. They are drawn before the parts' rows, so a row is never covered by them.
        Component help = Component.translatable("screen.epicfight_sorcery.move_hud.help");
        int textWidth = Math.max(this.font.width(this.title), this.font.width(help));
        graphics.fill((this.width - textWidth) / 2 - 3, 5, (this.width + textWidth) / 2 + 3, 30, NAME_BACK_COLOR);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, TEXT_COLOR);
        graphics.drawCenteredString(this.font, help, this.width / 2, 20, TEXT_COLOR);

        List<Controls> all = this.controls();
        Controls hovered = this.dragging == null ? this.controlsAt(all, mouseX, mouseY) : null;
        // All frames first, then all rows: a row must never lie under another part's wash.
        for (Controls controls : all) {
            Part part = controls.part();
            HudBox box = part.box();
            boolean active = part.id().equals(this.dragging) || hovered == controls;
            // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
            graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), part.hidden() ? HIDDEN_WASH_COLOR : WASH_COLOR);
            graphics.renderOutline(box.x() - 1, box.y() - 1, box.width() + 2, box.height() + 2,
                active ? ACTIVE_FRAME_COLOR : part.hidden() ? HIDDEN_FRAME_COLOR : FRAME_COLOR);
        }
        for (Controls controls : all) {
            Part part = controls.part();
            boolean active = part.id().equals(this.dragging) || hovered == controls;
            // The row: a dark strip, the buttons, then the name.
            HudControlStrip.Strip strip = controls.strip();
            graphics.fill(strip.x(), strip.y(), strip.x() + strip.width(), strip.y() + HudControlStrip.HEIGHT, NAME_BACK_COLOR);
            graphics.drawString(this.font, controls.name(), strip.nameX(), strip.y() + 2,
                active ? ACTIVE_FRAME_COLOR : part.hidden() ? HIDDEN_TEXT_COLOR : TEXT_COLOR, true);
            // Only the row the click would go to lights a button up.
            int hoveredButton = hovered == controls ? strip.buttonAt(mouseX, mouseY) : -1;
            for (int i = 0; i < controls.buttons().size(); i++) {
                int left = strip.buttonX()[i];
                int right = left + strip.buttonWidth()[i];
                graphics.fill(left, strip.y() + 1, right, strip.y() + HudControlStrip.HEIGHT - 1,
                    i == hoveredButton ? BUTTON_HOVER_COLOR : BUTTON_COLOR);
                graphics.drawString(this.font, controls.buttons().get(i), left + HudControlStrip.PADDING, strip.y() + 2, TEXT_COLOR, false);
            }
        }
    }

    /**
     * Runs every game tick while the screen is open. The screen belongs to debug mode: when
     * debug mode goes off behind it, it closes, so no click is written to the file after that.
     */
    @Override
    public void tick() {
        super.tick();
        if (!TestPanelHud.isOn(Minecraft.getInstance())) {
            this.onClose();
        }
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
        // "Done" and "Reset all" come first; "true" means one of them took the click.
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        // Button 0 is the left mouse button.
        if (button != 0) {
            return false;
        }
        Controls controls = this.controlsAt(this.controls(), mouseX, mouseY);
        if (controls == null) {
            return false;
        }
        Part part = controls.part();
        int pressed = controls.strip().buttonAt(mouseX, mouseY);
        if (pressed == SMALLER || pressed == LARGER) {
            this.changeSize(part, pressed == LARGER);
        } else if (pressed == HIDE) {
            HudPositions.setHidden(part.id(), !part.hidden());
            HudPositions.save();
        } else if (pressed == VIEW) {
            HudPositions.setShort(part.id(), !HudPositions.isShort(part.id()));
            HudPositions.save();
        } else {
            // The name of the row, or the part itself: take hold of the part.
            this.dragging = part.id();
            this.grabX = mouseX - part.box().x();
            this.grabY = mouseY - part.box().y();
        }
        return true;
    }

    /**
     * One step smaller or larger, counted from the size the part is drawn at. Nothing is
     * written when the step changes nothing, at a limit: a part the player never sized must
     * not count as sized because they tried the limit.
     */
    private void changeSize(Part part, boolean larger) {
        float next = HudSpots.stepSize(part.size(), larger);
        if (HudSpots.sizePercent(next) == HudSpots.sizePercent(part.size())) {
            return;
        }
        HudPositions.setSize(part.id(), next);
        // Written at once, like a place: a game window closed with this screen open must not lose it.
        HudPositions.save();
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
     * The mouse wheel over a part, or over its row, changes its size like "-" and "+": away
     * from the player (a positive number) for larger, toward them for smaller. A moved part
     * keeps the corner nearest the screen's edge still, because its place is the gap to that
     * edge ({@link HudSpots}); a part at its usual place grows as that place says.
     * <p>
     * A wheel notch is 1. A touchpad or a free-spinning wheel sends many small numbers; they
     * are added up and each whole 1 is a step, so one swipe is not ten steps.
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
        Controls controls = this.controlsAt(this.controls(), mouseX, mouseY);
        if (controls == null) {
            return false;
        }
        String id = controls.part().id();
        if (!id.equals(this.wheelPart)) {
            this.wheelPart = id;
            this.wheelRest = 0.0;
        }
        this.wheelRest += scrollY;
        while (Math.abs(this.wheelRest) >= 1.0) {
            boolean larger = this.wheelRest > 0.0;
            this.wheelRest -= larger ? 1.0 : -1.0;
            // The part is asked for again: its size changed with the step before.
            for (Part part : this.parts()) {
                if (part.id().equals(id)) {
                    this.changeSize(part, larger);
                }
            }
        }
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
