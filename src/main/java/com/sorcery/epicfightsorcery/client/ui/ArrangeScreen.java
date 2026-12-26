package com.sorcery.epicfightsorcery.client.ui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.joml.Vector2i;
import org.joml.Vector2ic;

/**
 * What F7 opens: the interface as it is in the game, with a free mouse to change it, for example
 * when another mod draws at the same place. In play the mouse turns the camera, so
 * {@link UiKeys#ARRANGE} opens this screen to free it, and closes it again; the game goes on
 * behind it.
 * <p>
 * The screen has nothing of its own: no list, no bar, no title (the author's request of
 * 2026-12-26; until then a list named every part and repeated its buttons). Everything a player
 * can do to a part is on the part itself, as {@link PartButton}s, and is gone when the screen
 * closes:
 * <ul>
 * <li>A window has them on its title bar. A click brings it to the front ({@link WindowStack}), and
 *     it can hold buttons of its own ({@link ButtonGrid}).</li>
 * <li>Every other part has a frame, and while the mouse is on it a strip beside it
 *     ({@link PartStrip}). One strip at a time, so no button ever lies on another one.</li>
 * </ul>
 * Hold the mouse on a part and drag it; the mouse wheel over it changes its size. A part that is
 * not shown in the game right now is drawn as a sample, and a hidden one as a dim ghost with the
 * eye that brings it back. Every change is written at once to a file on this computer
 * ({@link HudPositions}).
 */
public final class ArrangeScreen extends Screen {

    /**
     * Tunes how long a part takes no second click after it was hidden or shown, in game ticks: 10
     * is half a second. A double-click must not bring back what it has just hidden.
     */
    private static final int CALM_TICKS = 10;

    /** Tunes how far under the mouse the hint of a button in a window stands: more than the button is high. And its distance from the edge of the screen. */
    private static final int HINT_AWAY = 20;
    private static final int HINT_EDGE = 4;

    /** A button of a title bar that was pressed, and the place it had then. */
    private record Press(UiElement part, PartButton button, HudBox place) {
    }

    /** Every part that is on the screen now, also one the game does not show. */
    private List<UiElement> parts = List.of();
    /** The part that has its strip: the one the mouse is on, and until the mouse was on any the first one, to show that there are strips. */
    private UiElement active;
    private boolean pointedAtAny;
    /**
     * The strip of the active part, while the mouse has not left it since a press. A look or a
     * size moves the part's corner, and the strip with it; it waits with following, or the second
     * press of a player who clicks through all looks would miss.
     */
    private PartStrip heldStrip;
    /**
     * The last press on a title bar, while the mouse has not left the place of that button. A window
     * at the left edge grows to the right, and its buttons with it: another click at this place means
     * the same button, not "close", which came there.
     */
    private Press lastPress;
    /** The part that takes no clicks for a moment, and how many ticks are left. */
    private UiElement calmPart;
    private int calmTicksLeft;

    /** What the mouse holds. Without a grip it holds nothing. */
    private MouseGrip grip;
    private UiElement held;
    /** The number whose bar the mouse holds, in the window {@link #held}, or null. */
    private UiDial heldDial;
    private final WindowStack windows = new WindowStack();
    /** What the wheel is turned over is an element's id. */
    private final WheelSteps wheel = new WheelSteps();
    private final HeldKey heldKey = new HeldKey();

    public ArrangeScreen() {
        super(Component.translatable("key.epicfight_sorcery.move_hud"));
    }

    @Override
    protected void init() {
        // The window may have another size now.
        this.heldStrip = null;
        this.lastPress = null;
        this.update(UiElements.listed());
    }

    private void update(List<UiElement> listed) {
        this.parts = listed.stream().filter(UiElement::hasPlace).toList();
        this.windows.update(this.parts);
        if (this.lastPress != null && !this.parts.contains(this.lastPress.part())) {
            this.lastPress = null;
        }
        if (!this.pointedAtAny) {
            this.active = this.parts.stream().filter(part -> !part.isWindow()).findFirst().orElse(null);
        } else if (!this.parts.contains(this.active)) {
            this.active = null;
            this.heldStrip = null;
        }
    }

    private UiSize screen() {
        return new UiSize(this.width, this.height);
    }

    private boolean isMoving() {
        return this.grip != null && this.grip.isDragging();
    }

    // =====================================================================
    // What the mouse is on
    // =====================================================================

    /** The strip the player sees, or null: none for a window, and none while something is dragged. */
    private PartStrip strip() {
        if (this.active == null || this.isMoving()) {
            return null;
        }
        return this.heldStrip != null ? this.heldStrip : this.active.strip(this.screen());
    }

    /** Finds out which part the mouse is on. On its way over a strip the part keeps it. */
    private void point(double mouseX, double mouseY) {
        if (this.heldStrip != null && !this.heldStrip.box().contains(mouseX, mouseY)) {
            this.heldStrip = null;
        }
        if (this.lastPress != null && !this.lastPress.place().contains(mouseX, mouseY)) {
            this.lastPress = null;
        }
        if (this.lastPress != null) {
            // Also when the window became so small that the mouse is beside it.
            this.active = this.lastPress.part();
            return;
        }
        PartStrip strip = this.strip();
        if (strip != null && strip.keeps(this.active.box(this.screen()), mouseX, mouseY)) {
            this.pointedAtAny = true;
            return;
        }
        UiElement now = this.partAt(mouseX, mouseY);
        if (now != null) {
            this.pointedAtAny = true;
        }
        if (this.pointedAtAny) {
            this.active = now;
        }
    }

    /**
     * The part a press at this point takes hold of, or null. A title bar comes first, because it is
     * the handle of its window. Otherwise it is what is shown before what is hidden, and the
     * smallest, so a small part that lies on a large one can always be reached; also a hidden one,
     * when it lies wholly on a part that is no window. Of two windows only the one on top counts.
     */
    private UiElement partAt(double mouseX, double mouseY) {
        UiElement window = this.windows.at(mouseX, mouseY, this.screen());
        if (window != null && window.window(this.screen()).bar().contains(mouseX, mouseY)) {
            return window;
        }
        UiElement best = null;
        HudBox bestBox = null;
        for (UiElement part : this.parts) {
            HudBox box = part.box(this.screen());
            if (box == null || !box.contains(mouseX, mouseY) || part.isWindow() && part != window) {
                continue;
            }
            if (best == null || goesFirst(part, box, best, bestBox)) {
                best = part;
                bestBox = box;
            }
        }
        return best;
    }

    private static boolean goesFirst(UiElement part, HudBox box, UiElement other, HudBox otherBox) {
        if (part.isHidden() == other.isHidden()) {
            return box.width() * box.height() < otherBox.width() * otherBox.height();
        }
        return part.isHidden() ? isUnder(box, other, otherBox) : !isUnder(otherBox, part, box);
    }

    /** A hidden part nobody could point at, because all of its place is under one that is shown. A window can be dragged away. */
    private static boolean isUnder(HudBox hidden, UiElement shown, HudBox shownBox) {
        return !shown.isWindow() && !shownBox.equals(hidden) && shownBox.equals(shownBox.around(hidden));
    }

    /** Where a hint stands that must not hide what is beside the mouse: under it, or over it at the bottom of the screen. */
    private static Vector2ic under(int screenWidth, int screenHeight, int mouseX, int mouseY, int width, int height) {
        int below = mouseY + HINT_AWAY;
        return new Vector2i(Math.max(HINT_EDGE, Math.min(mouseX, screenWidth - width - HINT_EDGE)),
            below + height + HINT_EDGE <= screenHeight ? below : Math.max(HINT_EDGE, mouseY - HINT_AWAY - height));
    }

    /** The button of a strip or a title bar the player sees at this point, or null. A strip lies over the windows. */
    private PartButton buttonAt(double mouseX, double mouseY) {
        PartStrip strip = this.strip();
        if (strip != null) {
            return strip.buttonAt(mouseX, mouseY);
        }
        if (this.active == null || !this.active.isWindow() || this.isMoving()) {
            return null;
        }
        if (this.lastPress != null) {
            return this.lastPress.button();
        }
        WindowFrame frame = this.active.window(this.screen());
        return frame == null ? null : frame.buttonAt(mouseX, mouseY);
    }

    /** The same for a button in the content of a window. */
    private ButtonGrid.Button contentButtonAt(double mouseX, double mouseY) {
        return this.active == null || !this.active.isWindow() || this.isMoving() ? null
            : this.active.contentButtonAt(mouseX, mouseY, this.screen());
    }

    // =====================================================================
    // Drawing
    // =====================================================================

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean free = this.held == null;
        if (free) {
            this.point(mouseX, mouseY);
        }
        PartButton hovered = free ? this.buttonAt(mouseX, mouseY) : null;
        ButtonGrid.Button inside = free && hovered == null ? this.contentButtonAt(mouseX, mouseY) : null;
        if (hovered != null) {
            this.setTooltipForNextRenderPass(hovered.hint(this.active, this.screen()));
        } else if (inside != null && !inside.explanation().isEmpty()) {
            // Under the mouse, not beside it: the other buttons of the row stay in sight.
            this.setTooltipForNextRenderPass(Tooltip.splitTooltip(this.minecraft, Component.literal(inside.explanation())), ArrangeScreen::under, true);
        }
        for (UiElement part : this.parts) {
            part.hoverContent(part == this.active ? inside : null);
        }
        graphics.pose().pushPose();
        this.drawSamples(graphics, hovered);
        this.windows.draw(graphics, this.active, hovered);
        this.drawFrames(graphics);
        PartStrip strip = this.strip();
        if (strip != null) {
            // Nearer than the letters under it, for the same reason as each window.
            graphics.pose().translate(0.0F, 0.0F, 1.0F);
            this.drawStrip(graphics, strip, hovered);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popPose();
    }

    /** A sample of every part the game does not show now. The windows are drawn by their stack. */
    private void drawSamples(GuiGraphics graphics, PartButton hovered) {
        for (UiElement part : this.parts) {
            if (!part.isWindow() && !part.isDrawnByTheGame()) {
                part.draw(graphics);
            }
        }
        // What covers the whole screen shows itself while the mouse is on its switch.
        if (hovered == PartButton.COMPANION && !this.active.companion().isHidden() && !this.active.companion().isDrawnByTheGame()) {
            this.active.companion().draw(graphics);
        }
    }

    /** The frames. A window has an edge of its own. The active part last, so its frame lies over the others. */
    private void drawFrames(GuiGraphics graphics) {
        for (UiElement part : this.parts) {
            if (part != this.active) {
                this.drawFrame(graphics, part, UiTheme.Frame.PLAIN);
            }
        }
        if (this.active != null) {
            this.drawFrame(graphics, this.active, UiTheme.Frame.ACTIVE);
        }
    }

    private void drawFrame(GuiGraphics graphics, UiElement part, UiTheme.Frame look) {
        HudBox box = part.isWindow() ? null : part.box(this.screen());
        if (box != null) {
            UiTheme.frame(graphics, box, part.isHidden() ? UiTheme.Frame.HIDDEN : look);
        }
    }

    private void drawStrip(GuiGraphics graphics, PartStrip strip, PartButton hovered) {
        for (int i = 0; i < strip.buttons().size(); i++) {
            PartButton button = strip.buttons().get(i);
            HudBox box = strip.buttonBox(i);
            boolean enabled = this.active.canPress(button, this.screen());
            boolean lit = enabled && button == hovered;
            UiTheme.button(graphics, box.x(), box.y(), box.width(), box.height(), enabled, lit);
            button.icon(this.active).draw(graphics, box.x() + (box.width() - UiIcon.SIZE) / 2,
                box.y() + (box.height() - UiIcon.SIZE) / 2, UiTheme.onButton(enabled, lit));
        }
    }

    /** No blur and no darkening: the point of this screen is to see the interface while changing it. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    // =====================================================================
    // Mouse and keyboard
    // =====================================================================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Button 0 is the left mouse button.
        if (button != 0) {
            return false;
        }
        this.point(mouseX, mouseY);
        if (this.active == null) {
            return false;
        }
        PartButton pressed = this.buttonAt(mouseX, mouseY);
        if (this.calmTicksLeft > 0 && this.calmPart == this.active) {
            return true;
        }
        if (pressed != null) {
            this.press(pressed);
            return true;
        }
        this.windows.raise(this.active);
        ButtonGrid.Button inside = this.contentButtonAt(mouseX, mouseY);
        if (inside != null) {
            this.heldDial = this.active.dialOf(inside);
            if (this.heldDial != null) {
                this.held = this.active;
                this.held.holdDial(this.heldDial, mouseX, this.screen());
            } else {
                this.active.pressContent(inside, this.screen());
            }
            return true;
        }
        HudBox box = this.active.box(this.screen());
        // Between the buttons of a strip, or beside it, the part itself is not under the mouse.
        if (box == null || !box.contains(mouseX, mouseY)) {
            return true;
        }
        this.held = this.active;
        this.grip = new MouseGrip(mouseX, mouseY, box.x(), box.y());
        return true;
    }

    private void press(PartButton button) {
        UiElement part = this.active;
        PartStrip strip = this.strip();
        Press before = this.lastPress;
        HudBox place = strip == null && before == null ? part.window(this.screen()).buttonBox(button) : null;
        part.press(button, this.screen());
        this.windows.raise(part);
        if (button == PartButton.RESET) {
            // Everything is where it usually is: nothing is kept under the mouse.
            this.heldStrip = null;
            this.lastPress = null;
            return;
        }
        this.heldStrip = strip;
        this.lastPress = strip != null ? null : before != null ? before : new Press(part, button, place);
        if (button == PartButton.HIDE) {
            this.lastPress = null;
            this.calmPart = part;
            this.calmTicksLeft = CALM_TICKS;
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.heldDial != null) {
            this.held.holdDial(this.heldDial, mouseX, this.screen());
            return true;
        }
        if (button != 0 || this.grip == null) {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        if (this.grip.moveTo(mouseX, mouseY)) {
            this.held.moveTo(this.grip.left(mouseX), this.grip.top(mouseY), this.screen());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.held != null) {
            this.letGo();
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /**
     * Written at once, not only when the screen closes: a game window closed with this screen
     * open must not lose the place of what was dragged.
     */
    private void letGo() {
        if (this.heldDial != null) {
            this.heldDial.letGo();
            this.heldDial = null;
        }
        this.grip = null;
        this.held = null;
        HudPositions.save();
    }

    /** The mouse wheel over a part changes its size: away from the player for larger, toward them for smaller. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        // While something is being dragged nothing changes under it: the hold was taken at this size.
        if (this.held != null) {
            return false;
        }
        this.point(mouseX, mouseY);
        // On a strip it is the strip's part. Before the mouse was on any, the first one only has its strip.
        UiElement part = this.pointedAtAny ? this.active : null;
        if (part == null) {
            this.wheel.forget();
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int steps = this.wheel.add(part.id(), scrollY);
        if (steps != 0 && !part.isHidden()) {
            this.heldStrip = this.strip();
            for (int i = 0; i < Math.abs(steps); i++) {
                part.changeSize(this.screen(), steps > 0);
            }
            HudPositions.save();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.heldKey.repeats(keyCode)) {
            return true;
        }
        // The key that opens this screen also closes it. Escape is handled by Screen itself.
        if (UiKeys.ARRANGE.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        this.heldKey.released(keyCode);
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    /** Runs every game tick. The test parts come and go with debug mode. */
    @Override
    public void tick() {
        super.tick();
        if (this.calmTicksLeft > 0) {
            this.calmTicksLeft--;
        }
        List<UiElement> listed = UiElements.listed();
        if (this.held != null && !listed.contains(this.held)) {
            // The part the mouse holds is gone.
            this.letGo();
        }
        this.update(listed);
    }

    /** Runs when the screen closes, by its key, by Escape, or because another screen replaced it. */
    @Override
    public void removed() {
        this.letGo();
        super.removed();
    }

    /** The game goes on behind this screen, so what the parts show keeps changing. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
