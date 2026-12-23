package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Frees the mouse for the windows of the test UI (the author's request of 2026-12-22: a panel
 * has to be hidden, minimized and opened again on the panel itself, as in Windows). In play the
 * mouse turns the camera, so {@link UiKeys#WINDOWS} opens this screen and closes it again; the
 * game goes on behind it.
 * <p>
 * A window is used where it is: its title bar has the buttons ({@link WindowButton}) and is
 * dragged to move it, and the mouse wheel over it changes its size. A strip above the hotbar has
 * a button for every window. That is the way back for one that was hidden completely.
 * <p>
 * The common screen on F7 ({@link ArrangeScreen}) does the same from its list, for every element
 * of the interface. Both keep everything in {@link HudPositions}, so they never disagree.
 */
public final class WindowsScreen extends Screen {

    /**
     * Tunes how long no second click counts at the place where a window was hidden, in game
     * ticks: 10 is half a second. The strip can move under the mouse then, and a double-click
     * must not hit it.
     */
    private static final int CALM_TICKS = 10;
    /** Tunes how far the mouse has to move with the button held before a press counts as dragging, in GUI pixels. */
    private static final double DRAG_START = 2.0;

    /** A window with its button on the strip. */
    private record Entry(UiElement element, UiButton chip) {}

    private List<Entry> entries = List.of();
    /** The windows from the lowest to the one on top: a click brings a window to the front while this screen is open. */
    private List<UiElement> stack = List.of();
    private WindowStrip strip;
    private int calmTicksLeft;
    private final WheelSteps wheel = new WheelSteps();
    private final HeldKey heldKey = new HeldKey();

    /** Where the mouse was pressed last. */
    private double pressX;
    private double pressY;
    /** The window being dragged, where on it the mouse took hold, and whether it has moved far enough yet. */
    private UiElement dragged;
    private double grabX;
    private double grabY;
    private boolean moving;

    public WindowsScreen() {
        super(Component.translatable("ui.epicfight_sorcery.windows.title"));
    }

    /** The windows there are right now, also the hidden ones. None while debug mode is off. */
    static List<UiElement> windows() {
        return UiElements.listed().stream().filter(UiElement::isWindow).toList();
    }

    // =====================================================================
    // The strip
    // =====================================================================

    @Override
    protected void init() {
        List<Entry> made = new ArrayList<>();
        for (UiElement element : windows()) {
            String id = element.id();
            // As wide as the longer of its two texts, so nothing moves under the mouse.
            int width = this.font.width(chipText(element, true)) + 12;
            made.add(new Entry(element, this.addRenderableWidget(UiButton.text(width,
                () -> chipText(element, HudPositions.isHidden(id)), () -> true, () -> {
                    HudPositions.setHidden(id, !HudPositions.isHidden(id));
                    HudPositions.save();
                }))));
        }
        this.entries = made;
        this.stack = new ArrayList<>(made.stream().map(Entry::element).toList());
        this.placeStrip();
    }

    private static Component chipText(UiElement element, boolean hidden) {
        return hidden ? Component.translatable("ui.epicfight_sorcery.windows.hidden", element.name()) : element.name();
    }

    private Component help() {
        return Component.translatable("ui.epicfight_sorcery.windows.help", UiKeys.WINDOWS.getTranslatedKeyMessage());
    }

    /** The strip is gone while a window is dragged, so it is in the way of nothing. */
    private void placeStrip() {
        List<HudBox> bars = new ArrayList<>();
        for (Entry entry : this.entries) {
            WindowFrame window = this.shown(entry.element());
            if (window != null) {
                bars.add(window.bar());
            }
        }
        this.strip = WindowStrip.of(this.screen(), this.font.width(this.help()),
            this.entries.stream().map(entry -> entry.chip().getWidth()).toList(), bars);
        for (int i = 0; i < this.entries.size(); i++) {
            UiButton chip = this.entries.get(i).chip();
            chip.setX(this.strip.buttons().get(i).x());
            chip.setY(this.strip.buttons().get(i).y());
            chip.visible = this.dragged == null;
        }
    }

    private UiSize screen() {
        return new UiSize(this.width, this.height);
    }

    // =====================================================================
    // What the mouse is on
    // =====================================================================

    /** The window of an element, or null while it is hidden or has nothing to draw. */
    private WindowFrame shown(UiElement element) {
        return HudPositions.isHidden(element.id()) ? null : element.window(this.screen());
    }

    /** The window at this point, or null. The strip lies over the windows. */
    private UiElement windowAt(double mouseX, double mouseY) {
        if (this.strip.box().contains(mouseX, mouseY)) {
            return null;
        }
        for (UiElement element : this.stack.reversed()) {
            WindowFrame window = this.shown(element);
            if (window != null && window.box().contains(mouseX, mouseY)) {
                return element;
            }
        }
        return null;
    }

    // =====================================================================
    // Drawing
    // =====================================================================

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.placeStrip();
        UiElement pointed = this.dragged == null ? this.windowAt(mouseX, mouseY) : null;
        graphics.pose().pushPose();
        for (UiElement element : this.stack) {
            WindowFrame window = this.shown(element);
            if (window == null) {
                continue;
            }
            // Each window a step nearer than the one before: letters with a shadow stand a
            // little in front of their ground, and would be drawn over the window above them.
            graphics.pose().translate(0.0F, 0.0F, 1.0F);
            WindowButton hovered = element == pointed ? window.buttonAt(mouseX, mouseY) : null;
            element.draw(graphics, true, hovered);
            if (hovered != null) {
                this.setTooltipForNextRenderPass(hovered.hint(element.id()));
            }
        }
        graphics.pose().translate(0.0F, 0.0F, 1.0F);
        if (this.dragged == null) {
            HudBox box = this.strip.box();
            UiTheme.window(graphics, box.x(), box.y(), box.width(), box.height());
            graphics.drawString(this.font, this.help(), box.x() + WindowStrip.PAD, box.y() + WindowStrip.PAD, UiTheme.TEXT_DIM, false);
        }
        // The strip's buttons, over it. The rest of the HUD is drawn by the game behind this screen.
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popPose();
    }

    /** No blur and no darkening: the game goes on and stays visible. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    // =====================================================================
    // Mouse and keyboard
    // =====================================================================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.calmTicksLeft > 0 && Math.abs(mouseX - this.pressX) < DRAG_START && Math.abs(mouseY - this.pressY) < DRAG_START) {
            return true;
        }
        this.pressX = mouseX;
        this.pressY = mouseY;
        this.placeStrip();
        boolean onChip = super.mouseClicked(mouseX, mouseY, button);
        // A button that keeps the keyboard's focus is pressed again by Space: a jump by habit must not switch anything.
        this.setFocused(null);
        UiElement element = onChip || button != 0 ? null : this.windowAt(mouseX, mouseY);
        if (element == null) {
            return onChip;
        }
        this.stack.remove(element);
        this.stack.add(element);
        WindowFrame window = this.shown(element);
        WindowButton pressed = window.buttonAt(mouseX, mouseY);
        if (pressed != null) {
            element.press(pressed, this.screen());
            this.calmTicksLeft = pressed == WindowButton.HIDE ? CALM_TICKS : 0;
        } else if (window.bar().contains(mouseX, mouseY)) {
            this.dragged = element;
            this.moving = false;
            this.grabX = mouseX - window.box().x();
            this.grabY = mouseY - window.box().y();
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        WindowFrame window = button != 0 || this.dragged == null ? null : this.shown(this.dragged);
        if (window == null) {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        // A click with a small shake must not count as moved: a moved window no longer follows its usual place.
        this.moving |= Math.abs(mouseX - this.pressX) >= DRAG_START || Math.abs(mouseY - this.pressY) >= DRAG_START;
        if (this.moving) {
            HudPositions.moveTo(this.dragged.id(), (int) Math.round(mouseX - this.grabX), (int) Math.round(mouseY - this.grabY),
                this.width, this.height, window.box().width(), window.box().height());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.dragged != null) {
            this.dragged = null;
            HudPositions.save();
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** The wheel over an open window changes its size: away from the player for larger, toward them for smaller. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        UiElement element = this.dragged == null ? this.windowAt(mouseX, mouseY) : null;
        if (element == null || element.isMinimized()) {
            this.wheel.forget();
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int steps = this.wheel.add(element.id(), scrollY);
        for (int i = 0; i < Math.abs(steps); i++) {
            element.changeSize(this.screen(), steps > 0);
        }
        return true;
    }

    /** No button has the keyboard's focus at the start, for the same reason as on {@link ArrangeScreen}. */
    @Override
    protected void setInitialFocus() {
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.heldKey.repeats(keyCode)) {
            return true;
        }
        // The key that opens this screen also closes it. Escape is handled by Screen itself.
        if (UiKeys.WINDOWS.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        if (UiKeys.ARRANGE.matches(keyCode, scanCode)) {
            this.minecraft.setScreen(new ArrangeScreen());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        this.heldKey.released(keyCode);
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    /** Runs every game tick. The windows come and go with debug mode. */
    @Override
    public void tick() {
        super.tick();
        if (this.calmTicksLeft > 0) {
            this.calmTicksLeft--;
        }
        List<UiElement> now = windows();
        if (now.isEmpty()) {
            this.onClose();
        } else if (!now.equals(this.entries.stream().map(Entry::element).toList())) {
            this.dragged = null;
            this.rebuildWidgets();
        }
    }

    /** Runs when the screen closes, by its key, by Escape, or because another screen replaced it. */
    @Override
    public void removed() {
        this.dragged = null;
        HudPositions.save();
        super.removed();
    }

    /** The game goes on behind this screen, so a fight can be watched while a window is moved out of its way. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
