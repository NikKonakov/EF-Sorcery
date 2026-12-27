package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * One element of the mod's interface, made by {@link UiBuilder}. This class is the "same
 * properties for every element": it asks {@link HudPositions} for the player's place, size and
 * choice to hide, keeps the element on the screen and draws it there.
 */
public final class UiElement {

    private final UiBuilder made;

    UiElement(UiBuilder made) {
        this.made = made;
        if (made.grid != null) {
            // The view of its buttons is its look: kept, and given back by its reset, like the look of any part.
            made.grid.viewIs(() -> HudPositions.look(made.id));
        }
    }

    public String id() {
        return this.made.id;
    }

    public Component name() {
        return Component.translatable(this.made.nameKey);
    }

    /** True when the player hid it with the eye on F7. */
    public boolean isHidden() {
        return HudPositions.isHidden(this.id());
    }

    /** False for an element that covers the whole screen: it can only be hidden. */
    public boolean hasPlace() {
        return !this.made.wholeScreen;
    }

    public boolean hasShortView() {
        return this.made.shortView;
    }

    /** True when the player can choose between looks, see {@link UiBuilder#look}, or between the views of its buttons, see {@link ButtonGrid#threeViews}. */
    public boolean hasLooks() {
        return this.made.looks.size() > 1 || this.hasViews();
    }

    private boolean hasViews() {
        return this.made.grid != null && this.made.grid.hasViews();
    }

    /** Which look it has, counted from 0: the player's choice, or the first when they made none or the mod no longer has it. */
    int lookIndex() {
        if (this.hasViews()) {
            return this.made.grid.view().ordinal();
        }
        String saved = HudPositions.look(this.id());
        String chosen = this.made.formerLooks.getOrDefault(saved, saved);
        for (int i = 0; i < this.made.looks.size(); i++) {
            if (this.made.looks.get(i).id().equals(chosen)) {
                return i;
            }
        }
        return 0;
    }

    int lookCount() {
        return this.hasViews() ? ButtonGrid.View.values().length : this.made.looks.size();
    }

    /** The name of one of its looks, counted from 0. */
    Component lookName(int look) {
        return this.hasViews() ? Component.translatable(ButtonGrid.View.values()[look].nameKey()) : this.made.looks.get(look).name();
    }

    /** One look further to the right or to the left, not saved yet. After the last one comes the first. */
    void changeLook(boolean toTheRight) {
        if (!this.hasLooks()) {
            return;
        }
        int next = Math.floorMod(this.lookIndex() + (toTheRight ? 1 : -1), this.lookCount());
        // Nothing is kept for the first look: it is what the element has when nobody chose.
        HudPositions.setLook(this.id(), next == 0 ? null : this.hasViews() ? ButtonGrid.View.values()[next].id() : this.made.looks.get(next).id());
    }

    /**
     * The same for a press of an arrow on this screen. The views of a window's buttons are not equally wide, so the window
     * keeps its right corner: the arrows stay under the mouse for the next press.
     */
    void changeLook(boolean toTheRight, UiSize screen) {
        HudBox before = this.box(screen);
        this.changeLook(toTheRight);
        HudBox after = this.box(screen);
        if (this.hasViews() && before != null && after != null && before.width() != after.width()) {
            HudPositions.holdTopRight(this.placeId(this.look()), before, after, screen);
        }
    }

    /** The look it has now, or null for an element with one drawing only. */
    private UiLook look() {
        return this.made.looks.isEmpty() ? null : this.made.looks.get(this.lookIndex());
    }

    private Function<UiSize, UiSize> designedSize(UiLook look) {
        return look == null ? this.made.designedSize : look.designedSize();
    }

    private UiBuilder.Painter painter() {
        UiLook look = this.look();
        return look == null ? this.made.painter : look.painter();
    }

    private UiPlace usualPlace(UiLook look) {
        return look == null || look.usualPlace() == null ? this.made.usualPlace : look.usualPlace();
    }

    /** True when it has a title bar with buttons, see {@link UiBuilder#window}. */
    public boolean isWindow() {
        return this.made.window;
    }

    /**
     * True for a window of which only the title bar is there: a minimized one, and on the
     * F7 screen a hidden one, so that it can be brought back at its place.
     */
    private boolean isOnlyTitleBar() {
        return this.made.window && (HudPositions.isMinimized(this.id()) || HudPositions.isHidden(this.id()));
    }

    public boolean isTestPart() {
        return this.made.testPart;
    }

    /** True when the F7 screen shows it right now. A test part is there only in debug mode. */
    public boolean isListed() {
        return this.made.listed.getAsBoolean();
    }

    /** The layer of the HUD it is drawn above, or null for "over everything". */
    net.minecraft.resources.ResourceLocation above() {
        return this.made.above;
    }

    // =====================================================================
    // Place and size
    // =====================================================================

    /** The size it is drawn at, 1 = as designed: the player's choice, lowered only when it would not fit on the screen. */
    public float size(UiSize screen) {
        if (this.made.wholeScreen) {
            return 1.0F;
        }
        UiFit fit = this.fit(screen, this.look());
        return fit == null ? 1.0F : fit.size();
    }

    /** How large its content is on this screen, or null while there is nothing to draw. Not for an element that covers the screen. */
    private UiFit fit(UiSize screen, UiLook look) {
        UiSize room = this.room(screen);
        if (this.made.fitter != null) {
            return this.made.fitter.fit(room, HudPositions.size(this.id()));
        }
        return this.fitted(this.inLimits(HudPositions.sizeOr(this.id(), 1.0F)), room, look);
    }

    private UiFit fitted(float wanted, UiSize room, UiLook look) {
        UiSize designed = this.designedSize(look).apply(room);
        return new UiFit(designed, HudSpots.fitSize(wanted, designed.width(), designed.height(), room.width(), room.height()));
    }

    /** What the content can use of the screen: all of it, or what a window's title bar leaves. */
    private UiSize room(UiSize screen) {
        return this.made.window ? new UiSize(screen.width(), screen.height() - WindowFrame.barHeight(barScale())) : screen;
    }

    private static float barScale() {
        return WindowFrame.scaleFor(guiScale());
    }

    private static int guiScale() {
        return (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale());
    }

    /** The part that covers the whole screen and is switched here, see {@link UiBuilder#wholeScreen}, or null. */
    UiElement companion() {
        for (UiElement element : UiElements.all()) {
            if (this.id().equals(element.made.switchedOn)) {
                return element;
            }
        }
        return null;
    }

    /** What the player can do to it on F7, from left to right. The same while it is hidden: what does not work then is off. */
    List<PartButton> buttons() {
        List<PartButton> buttons = new ArrayList<>();
        if (this.hasLooks()) {
            buttons.add(PartButton.PREVIOUS_LOOK);
            buttons.add(PartButton.NEXT_LOOK);
        }
        buttons.add(PartButton.SMALLER);
        buttons.add(PartButton.LARGER);
        if (this.made.window) {
            // As in Windows, the button that hides it is the last one.
            buttons.add(PartButton.RESET);
            if (this.made.shortView) {
                buttons.add(PartButton.VIEW);
            }
            buttons.add(PartButton.MINIMIZE);
            buttons.add(PartButton.HIDE);
            return buttons;
        }
        buttons.add(PartButton.HIDE);
        buttons.add(PartButton.RESET);
        if (this.companion() != null) {
            buttons.add(PartButton.COMPANION);
        }
        return buttons;
    }

    /** Whether a press on this button does something now. */
    boolean canPress(PartButton button, UiSize screen) {
        return (!this.isHidden() || button.worksWhileHidden()) && button.enabled(this, screen);
    }

    /** The strip with its buttons, or null for a window, which has them on its title bar, and while there is nothing to draw. */
    PartStrip strip(UiSize screen) {
        HudBox box = this.made.window || this.made.wholeScreen ? null : this.box(screen);
        return box == null ? null : PartStrip.of(box, this.topOfLooks(screen, box), this.buttons(), screen, guiScale());
    }

    /** Its window on this screen, or null when it has none or has nothing to draw. */
    WindowFrame window(UiSize screen) {
        HudBox box = this.made.window ? this.box(screen) : null;
        return box == null ? null : new WindowFrame(box, barScale(), this.isOnlyTitleBar(),
            this.isHidden() ? List.of(PartButton.HIDE) : this.buttons());
    }

    /** What to show when the mouse rests on this button of its content. */
    String explanation(ButtonGrid.Button button) {
        return this.made.grid == null ? "" : this.made.grid.explanation(button);
    }

    /** The button in its content at this point of the screen, or null: only a window made with {@link UiBuilder#buttonGrid} has any. */
    ButtonGrid.Button contentButtonAt(double pointX, double pointY, UiSize screen) {
        WindowFrame frame = this.made.grid == null ? null : this.window(screen);
        if (frame == null || frame.minimized()) {
            return null;
        }
        float size = this.fit(screen, null).size();
        return this.made.grid.at((pointX - frame.box().x()) / size, (pointY - frame.box().y() - frame.bar().height()) / size);
    }

    /** True when the mouse is on its content and that has more rows than room: the wheel moves the rows then, and changes no size. */
    boolean scrollsAt(double pointX, double pointY, UiSize screen) {
        WindowFrame frame = this.made.grid == null ? null : this.window(screen);
        return frame != null && !frame.minimized() && this.made.grid.scrolls()
            && frame.box().contains(pointX, pointY) && pointY >= frame.box().y() + frame.bar().height();
    }

    /** Moves the rows of its content, down for a positive number. Not saved: a window opens at its top. */
    void scrollContent(int rows) {
        if (this.made.grid != null) {
            this.made.grid.scroll(rows);
        }
    }

    /** The number whose bar this button of its content is, or null. */
    UiDial dialOf(ButtonGrid.Button button) {
        UiDial dial = this.made.grid == null ? null : this.made.grid.dialWith(button);
        return dial != null && dial.bar == button ? dial : null;
    }

    /** The mouse holds the bar of a number at this place of the screen, or beside it: it follows as far as the bar goes. */
    void holdDial(UiDial dial, double pointX, UiSize screen) {
        WindowFrame frame = this.window(screen);
        if (frame != null) {
            dial.hold((pointX - frame.box().x()) / this.fit(screen, null).size() - this.made.grid.leftOf(dial.bar));
        }
    }

    /** Lights the button of its content the mouse is on, or none for null. */
    void hoverContent(ButtonGrid.Button button) {
        if (this.made.grid != null) {
            this.made.grid.hover(button);
        }
    }

    /** What a place the player gives it is saved under. Each look has its own. */
    private String placeId(UiLook look) {
        return look == null ? this.id() : HudSpots.placeId(this.id(), look.id());
    }

    /**
     * What its place is read from. That is the look's own, once the player moved this look; until
     * then a place from before the element had looks still counts, but not for a look that
     * belongs somewhere else.
     */
    private String readPlaceId(UiLook look) {
        String own = this.placeId(look);
        return look == null || look.usualPlace() != null || HudPositions.isMoved(own) ? own : this.id();
    }

    /** True when the player moved it, in the look it has now. */
    public boolean isMoved() {
        return HudPositions.isMoved(this.readPlaceId(this.look()));
    }

    /** Puts its top left corner at these pixels, pulled back onto the screen if needed. Not written to the file yet. */
    void moveTo(int left, int top, UiSize screen) {
        HudBox box = this.box(screen);
        if (box != null) {
            HudPositions.moveTo(this.placeId(this.look()), left, top, screen.width(), screen.height(), box.width(), box.height());
        }
    }

    /** Where it is and how large, or null while it has nothing to draw on this screen. */
    public HudBox box(UiSize screen) {
        return this.box(screen, this.look());
    }

    /**
     * The top edge that is free above it in every look: that of the highest look standing in the
     * same corner of the screen. The strip goes above it, so they stay where they are while the
     * player clicks through the looks, and never lie on one of them.
     *
     * @param now where it is in the look it has
     */
    int topOfLooks(UiSize screen, HudBox now) {
        int top = now.y();
        for (UiLook look : this.made.looks) {
            HudBox box = this.box(screen, look);
            if (box != null && box.overlaps(now)) {
                top = Math.min(top, box.y());
            }
        }
        return top;
    }

    private HudBox box(UiSize screen, UiLook look) {
        if (this.made.wholeScreen) {
            return new HudBox(0, 0, screen.width(), screen.height());
        }
        UiFit fit = this.fit(screen, look);
        if (fit == null || fit.designed().width() <= 0 || fit.designed().height() <= 0) {
            return null;
        }
        UiSize drawn = fit.drawn();
        if (this.made.window) {
            drawn = WindowFrame.outer(drawn, barScale(), Minecraft.getInstance().font.width(this.name()),
                this.buttons().size(), this.isOnlyTitleBar());
        }
        UiPlace.Corner usual = this.usualPlace(look).on(screen, drawn);
        // The player's place wins over the usual one, and neither is ever off the screen.
        String place = this.readPlaceId(look);
        HudBox box = new HudBox(
            HudPositions.x(place, usual.left(), screen.width(), drawn.width()),
            HudPositions.y(place, usual.top(), screen.height(), drawn.height()),
            drawn.width(), drawn.height());
        // Worked out anew each time and not saved: it holds at another GUI scale too, and when the bar is moved.
        return this.made.bar == null ? box : box.clearOf(this.made.bar.apply(screen));
    }

    /** The size one step smaller or larger leads to. The same as {@code current} at a limit. */
    float step(float current, boolean larger) {
        return this.inLimits(HudSpots.stepSize(current, larger));
    }

    /** True when one more step changes the size, so the button for it does something. */
    boolean canStep(UiSize screen, boolean larger) {
        // Of a title bar alone the size does not change, so nobody would see what the step did.
        if (!this.hasPlace() || this.isOnlyTitleBar()) {
            return false;
        }
        float current = this.size(screen);
        float next = this.step(current, larger);
        if (this.made.fitter == null) {
            // On a small screen the element may have no room to get larger.
            next = this.fitted(next, this.room(screen), this.look()).size();
        }
        int now = HudSpots.sizePercent(current);
        int then = HudSpots.sizePercent(next);
        return larger ? then > now : then < now;
    }

    /** One step smaller or larger, counted from the size it is drawn at, not saved yet. */
    void changeSize(UiSize screen, boolean larger) {
        // Nothing is written at a limit: an element the player never sized must not count as sized because they tried.
        if (this.canStep(screen, larger)) {
            HudPositions.setSize(this.id(), this.step(this.size(screen), larger));
        }
    }

    /** Presses one of its buttons, and saves what it changed: a game closed right after must not lose it. */
    void press(PartButton button, UiSize screen) {
        if (!this.canPress(button, screen)) {
            return;
        }
        HudBox before = this.box(screen);
        button.change(this, screen);
        this.keepTitleBar(before, screen);
        HudPositions.save();
    }

    /** Presses a button in its content, which can make the window higher or lower. */
    void pressContent(ButtonGrid.Button button, UiSize screen) {
        HudBox before = this.box(screen);
        button.press();
        this.keepTitleBar(before, screen);
        HudPositions.save();
    }

    /** A window that got another size grows down and to the left: the button under the mouse stays there. */
    private void keepTitleBar(HudBox before, UiSize screen) {
        HudBox after = this.box(screen);
        if (this.made.window && before != null && after != null && !before.equals(after)) {
            HudPositions.keepTopRight(this.placeId(this.look()), before, after, screen);
        }
    }

    private float inLimits(float size) {
        return Math.max(this.made.smallest, Math.min(this.made.largest, HudSpots.clampSize(size)));
    }

    // =====================================================================
    // Drawing
    // =====================================================================

    /** Called by Minecraft every frame as one layer of the HUD. */
    void renderLayer(GuiGraphics graphics, DeltaTracker deltaTracker) {
        // While F7 is open its screen draws the windows, with their buttons, to light up what the mouse is on.
        if (this.isDrawnByTheGame() && !(this.made.window && Minecraft.getInstance().screen instanceof ArrangeScreen)) {
            this.draw(graphics);
        }
    }

    /** True when the game itself draws it this frame. While it does not, the F7 screen draws a sample. */
    boolean isDrawnByTheGame() {
        Minecraft minecraft = Minecraft.getInstance();
        // hideGui is F1.
        if (minecraft.player == null || minecraft.options.hideGui || HudPositions.isHidden(this.id())) {
            return false;
        }
        if (this.made.asideForF3 && minecraft.gui.getDebugOverlay().showDebugScreen() && !this.isMoved()) {
            return false;
        }
        return this.isListed() && this.made.shown.getAsBoolean();
    }

    /** Draws it at its place and size, whether or not the game would show it now. */
    void draw(GuiGraphics graphics) {
        this.draw(graphics, false, null);
    }

    /**
     * The same for a window whose buttons can be clicked now.
     *
     * @param live    true while the mouse is free for them; without it a window has no buttons
     * @param hovered the button the mouse is on, or null
     */
    void draw(GuiGraphics graphics, boolean live, PartButton hovered) {
        UiSize screen = new UiSize(graphics.guiWidth(), graphics.guiHeight());
        HudBox box = this.box(screen);
        if (box == null) {
            return;
        }
        int top = box.y();
        WindowFrame window = this.window(screen);
        if (window != null) {
            UiWindow.draw(graphics, window, this, live, hovered);
            if (window.minimized()) {
                return;
            }
            top += window.bar().height();
        }
        UiFit fit = this.made.wholeScreen ? new UiFit(screen, 1.0F) : this.fit(screen, this.look());
        // The painter draws from 0, 0 at the designed size; these lines put that at the
        // element's place and make it the size the player chose.
        graphics.pose().pushPose();
        graphics.pose().translate((float) box.x(), (float) top, 0.0F);
        graphics.pose().scale(fit.size(), fit.size(), 1.0F);
        this.painter().draw(graphics, fit.designed());
        graphics.pose().popPose();
    }
}
