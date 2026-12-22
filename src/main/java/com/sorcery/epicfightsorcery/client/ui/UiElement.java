package com.sorcery.epicfightsorcery.client.ui;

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
    }

    public String id() {
        return this.made.id;
    }

    public Component name() {
        return Component.translatable(this.made.nameKey);
    }

    public Component about() {
        return Component.translatable(this.made.aboutKey);
    }

    /** False for an element that covers the whole screen: it can only be hidden. */
    public boolean hasPlace() {
        return !this.made.wholeScreen;
    }

    public boolean hasShortView() {
        return this.made.shortView;
    }

    public boolean isTestPart() {
        return this.made.testPart;
    }

    /** True when the arranging screen lists it right now. A test part is listed only in debug mode. */
    public boolean isListed() {
        return this.made.listed.getAsBoolean();
    }

    /** The layer of the HUD it is drawn above, or null for "over everything". */
    net.minecraft.resources.ResourceLocation above() {
        return this.made.above;
    }

    /** False for a test part, which registers a layer of its own. */
    boolean hasLayer() {
        return this.made.painter != null;
    }

    // =====================================================================
    // Place and size
    // =====================================================================

    /** The size it is drawn at, 1 = as designed: the player's choice, lowered only when it would not fit on the screen. */
    public float size(UiSize screen) {
        if (this.made.wholeScreen) {
            return 1.0F;
        }
        if (this.made.ownPlacement != null) {
            return this.made.ownPlacement.size(screen);
        }
        return this.fitted(this.inLimits(HudPositions.sizeOr(this.id(), 1.0F)), screen);
    }

    private float fitted(float wanted, UiSize screen) {
        UiSize designed = this.made.designedSize.apply(screen);
        return HudSpots.fitSize(wanted, designed.width(), designed.height(), screen.width(), screen.height());
    }

    /** Where it is and how large, or null while it has nothing to draw on this screen. */
    public HudBox box(UiSize screen) {
        if (this.made.wholeScreen) {
            return new HudBox(0, 0, screen.width(), screen.height());
        }
        if (this.made.ownPlacement != null) {
            return this.made.ownPlacement.box(screen);
        }
        UiSize designed = this.made.designedSize.apply(screen);
        if (designed.width() <= 0 || designed.height() <= 0) {
            return null;
        }
        float size = this.size(screen);
        UiSize drawn = new UiSize(HudSpots.scaled(designed.width(), size), HudSpots.scaled(designed.height(), size));
        UiPlace.Corner usual = this.made.usualPlace.on(screen, drawn);
        // The player's place wins over the usual one, and neither is ever off the screen.
        return new HudBox(
            HudPositions.x(this.id(), usual.left(), screen.width(), drawn.width()),
            HudPositions.y(this.id(), usual.top(), screen.height(), drawn.height()),
            drawn.width(), drawn.height());
    }

    /** The size one step smaller or larger leads to. The same as {@code current} at a limit. */
    float step(float current, boolean larger) {
        return this.inLimits(HudSpots.stepSize(current, larger));
    }

    /** True when one more step changes the size, so the button for it does something. */
    boolean canStep(UiSize screen, boolean larger) {
        if (!this.hasPlace()) {
            return false;
        }
        float current = this.size(screen);
        float next = this.step(current, larger);
        if (this.made.ownPlacement == null) {
            // On a small screen the element may have no room to get larger.
            next = this.fitted(next, screen);
        }
        int now = HudSpots.sizePercent(current);
        int then = HudSpots.sizePercent(next);
        return larger ? then > now : then < now;
    }

    private float inLimits(float size) {
        return Math.max(this.made.smallest, Math.min(this.made.largest, HudSpots.clampSize(size)));
    }

    // =====================================================================
    // Drawing
    // =====================================================================

    /** Called by Minecraft every frame as one layer of the HUD. */
    void renderLayer(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (this.isDrawnByTheGame()) {
            this.draw(graphics);
        }
    }

    /** True when the game itself draws it this frame. While it does not, the arranging screen draws a sample. */
    boolean isDrawnByTheGame() {
        Minecraft minecraft = Minecraft.getInstance();
        // hideGui is F1.
        if (minecraft.player == null || minecraft.options.hideGui || HudPositions.isHidden(this.id())) {
            return false;
        }
        if (this.made.asideForF3 && minecraft.gui.getDebugOverlay().showDebugScreen() && !HudPositions.isMoved(this.id())) {
            return false;
        }
        return this.made.shown.getAsBoolean();
    }

    /** Draws it at its place and size, whether or not the game would show it now. */
    void draw(GuiGraphics graphics) {
        if (this.made.painter == null) {
            return;
        }
        UiSize screen = new UiSize(graphics.guiWidth(), graphics.guiHeight());
        HudBox box = this.box(screen);
        if (box == null) {
            return;
        }
        float size = this.size(screen);
        // The painter draws from 0, 0 at the designed size; these lines put that at the
        // element's place and make it the size the player chose.
        graphics.pose().pushPose();
        graphics.pose().translate((float) box.x(), (float) box.y(), 0.0F);
        graphics.pose().scale(size, size, 1.0F);
        this.made.painter.draw(graphics, this.made.wholeScreen ? screen : this.made.designedSize.apply(screen));
        graphics.pose().popPose();
    }
}
