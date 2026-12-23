package com.sorcery.epicfightsorcery.client.ui;

import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Builds the mod's interface: every element a player sees over the game is declared here, once,
 * and gets the same properties as all the others (the author's request of 2026-12-22).
 * <p>
 * An element says what it is called, how large it is, where it usually stands and how it is
 * drawn. In return it can be moved, sized, hidden and reset on the arranging screen, is never
 * off the screen, and keeps all of that after the game was closed. The feature writes none of
 * it and asks for none of it:
 * <pre>{@code
 * UiBuilder.element("zone_timer")
 *     .name("ui.epicfight_sorcery.zone_timer")
 *     .about("ui.epicfight_sorcery.zone_timer.about")
 *     .size(80, 12)
 *     .place(UiPlace.topRight(4, 4))
 *     .shownWhen(ZoneTimer::isRunning)
 *     .draw(ZoneTimer::draw)
 *     .register();
 * }</pre>
 * Call it from the constructor of a client-only {@code @Mod} class, as
 * {@code client/hud/SorceryHudClient} does: Minecraft asks for the layers of the HUD soon after
 * that, and an element registered later is not drawn.
 * <p>
 * A panel for testing says {@link #testPart} and {@link #window} too: then it is there only in
 * debug mode, and has a title bar with buttons to shorten, minimize and hide it, as a window of
 * Windows has (the author's request of 2026-12-22).
 */
public final class UiBuilder {

    /** Draws an element with its top left corner at 0, 0. Moving and sizing the drawing is done around it. */
    @FunctionalInterface
    public interface Painter {
        /** @param size the element's designed size on this screen, as it gave it with {@link UiBuilder#size} */
        void draw(GuiGraphics graphics, UiSize size);
    }

    /** Works out how large an element is drawn, for one with a rule of its own for that. */
    @FunctionalInterface
    public interface Fitter {
        /**
         * @param room   the room there is: the screen, without the title bar of a window
         * @param chosen the size the player gave the element, or null while they gave it none
         * @return the designed size and the size to draw it at, or null while there is nothing to draw
         */
        UiFit fit(UiSize room, Float chosen);
    }

    /** An id is a word of the places file, where a dot has a meaning and a space separates. */
    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");

    final String id;
    String nameKey;
    String aboutKey;
    Function<UiSize, UiSize> designedSize;
    UiPlace usualPlace;
    float smallest = HudSpots.SMALLEST_SIZE;
    float largest = HudSpots.LARGEST_SIZE;
    BooleanSupplier shown = () -> true;
    BooleanSupplier listed = () -> true;
    Painter painter;
    Fitter fitter;
    boolean window;
    ResourceLocation above;
    boolean wholeScreen;
    boolean asideForF3;
    boolean testPart;
    boolean shortView;

    private UiBuilder(String id) {
        this.id = id;
    }

    /**
     * Starts a new element.
     *
     * @param id small letters, digits and "_". The player's places are saved under it, so it
     *           never changes once players have it.
     */
    public static UiBuilder element(String id) {
        if (id == null || !ID.matcher(id).matches()) {
            throw new IllegalArgumentException("the id of an interface element is small letters, digits and _, not \"" + id + "\"");
        }
        return new UiBuilder(id);
    }

    /** The key of the element's name in en_us.json: two or three words. */
    public UiBuilder name(String key) {
        this.nameKey = key;
        return this;
    }

    /** The key of the short description in en_us.json. About 25 letters fit on the arranging screen. */
    public UiBuilder about(String key) {
        this.aboutKey = key;
        return this;
    }

    /** The designed size, in GUI pixels. */
    public UiBuilder size(int width, int height) {
        UiSize size = new UiSize(width, height);
        return this.size(screen -> size);
    }

    /** A designed size that depends on the screen or on a text. A width of 0 means: no room, draw nothing. */
    public UiBuilder size(Function<UiSize, UiSize> onScreen) {
        this.designedSize = onScreen;
        return this;
    }

    /** Where the element stands while the player has not moved it. */
    public UiBuilder place(UiPlace place) {
        this.usualPlace = place;
        return this;
    }

    /** How small and how large the player can make it. Not called: 30% to 150%, which are also the outer limits. */
    public UiBuilder sizeLimits(float smallestSize, float largestSize) {
        this.smallest = HudSpots.clampSize(smallestSize);
        this.largest = HudSpots.clampSize(largestSize);
        return this;
    }

    /**
     * When the game shows it. Asked every frame, only while there is a player. An element of a
     * Sorcerer's HUD asks for that here too: nothing else does. Not called: always.
     */
    public UiBuilder shownWhen(BooleanSupplier rule) {
        this.shown = rule;
        return this;
    }

    /**
     * How it is drawn. The arranging screen calls it too, as a sample, also while
     * {@link #shownWhen} says no: it has to draw something sensible then.
     */
    public UiBuilder draw(Painter how) {
        this.painter = how;
        return this;
    }

    /** Draws it right above this layer of the HUD, see {@code VanillaGuiLayers}. Not called: over everything. */
    public UiBuilder above(ResourceLocation layer) {
        this.above = layer;
        return this;
    }

    /** Not drawn while the F3 screen is open, unless the player moved it: for a usual place F3 writes over. */
    public UiBuilder stepsAsideForF3() {
        this.asideForF3 = true;
        return this;
    }

    /** It covers the whole screen, like a frame or a tint: it can be hidden, but has no place and no size. */
    public UiBuilder wholeScreen() {
        this.wholeScreen = true;
        return this;
    }

    /** A part of the test UI: it is drawn, and is on the arranging screen, only while this says yes. */
    public UiBuilder testPart(BooleanSupplier debugMode) {
        this.testPart = true;
        this.listed = debugMode;
        return this;
    }

    /**
     * In place of {@link #size}: the element has a rule of its own for how large it is drawn, for
     * example because it starts smaller than designed.
     */
    public UiBuilder fit(Fitter rule) {
        this.fitter = rule;
        return this;
    }

    /**
     * It stands in a window: a title bar with its name and with buttons that shorten it (with
     * {@link #hasShortView}), leave only the title bar, and hide it. {@link WindowsScreen} frees
     * the mouse for them. The window also draws the ground; {@link #draw} draws only the content,
     * under the title bar.
     */
    public UiBuilder window() {
        this.window = true;
        return this;
    }

    /** It can be switched to a short view, and asks {@link HudPositions#isShort} which one to draw. */
    public UiBuilder hasShortView() {
        this.shortView = true;
        return this;
    }

    /** Checks the declaration, adds the element to the interface and returns it. */
    public UiElement register() {
        UiElement element = this.build();
        UiElements.add(element);
        return element;
    }

    /** A mistake in a declaration stops the game at its start with a sentence, not later with a missing element. */
    UiElement build() {
        this.require(this.nameKey != null, "a name");
        this.require(this.aboutKey != null, "a short description, about(...)");
        this.require(this.smallest <= this.largest, "a smallest size that is not above its largest");
        this.require(this.painter != null, "draw(...)");
        this.require(this.wholeScreen || (this.designedSize == null) != (this.fitter == null), "either a size or fit(...)");
        this.require(this.wholeScreen || this.usualPlace != null, "a usual place, place(...)");
        this.require(!this.wholeScreen || !this.window, "either wholeScreen() or window(), not both");
        return new UiElement(this);
    }

    private void require(boolean there, String what) {
        if (!there) {
            throw new IllegalStateException("the interface element \"" + this.id + "\" needs " + what);
        }
    }
}
