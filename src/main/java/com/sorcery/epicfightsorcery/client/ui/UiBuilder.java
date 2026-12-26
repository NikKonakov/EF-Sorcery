package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * drawn. In return it can be moved, sized, hidden and reset while F7 is open, is never
 * off the screen, and keeps all of that after the game was closed. The feature writes none of
 * it and asks for none of it:
 * <pre>{@code
 * UiBuilder.element("zone_timer")
 *     .name("ui.epicfight_sorcery.zone_timer")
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
 * An element that can look in several ways says {@link #look} once for each in place of a size and
 * a drawing, and the player switches between them on F7.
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
    Function<UiSize, UiSize> designedSize;
    UiPlace usualPlace;
    /** A bar that is not the mod's and that the element never lies on, or null. */
    Function<UiSize, HudBox> bar;
    float smallest = HudSpots.SMALLEST_SIZE;
    float largest = HudSpots.LARGEST_SIZE;
    BooleanSupplier shown = () -> true;
    BooleanSupplier listed = () -> true;
    Painter painter;
    Fitter fitter;
    boolean window;
    /** The buttons that are its content, or null. */
    ButtonGrid grid;
    /** The looks in the order the arrows go through them; empty for an element with one drawing only. */
    final List<UiLook> looks = new ArrayList<>();
    /** The ids of looks the mod no longer has, and the look that took the place of each. */
    final Map<String, String> formerLooks = new HashMap<>();
    ResourceLocation above;
    boolean wholeScreen;
    /** The id of the part whose strip has the switch of this one. Only for one that covers the screen. */
    String switchedOn;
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

    /**
     * It never lies on this bar of the game or of another mod: put there, by the player too, it
     * stands right above the bar. For an element that is easily dropped on a bar nobody sees at
     * that moment. Not called: the player may put it anywhere.
     */
    public UiBuilder clearOf(Function<UiSize, HudBox> barOnScreen) {
        this.bar = barOnScreen;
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
     * How it is drawn. The F7 screen calls it too, as a sample, also while
     * {@link #shownWhen} says no: it has to draw something sensible then.
     */
    public UiBuilder draw(Painter how) {
        this.painter = how;
        return this;
    }

    /**
     * One of several looks, in place of {@link #size} and {@link #draw}. Call it once for each
     * look, in the order the arrows on F7 go through them. The first one is
     * what a player sees who never chose; it is also what remains of a choice whose look was
     * removed from the mod.
     *
     * @param lookId   small letters, digits and "_". The player's choice is saved as this word, so
     *                 it never changes once players have it.
     * @param nameKey  the key of the look's name in en_us.json: two or three words
     * @param onScreen its designed size, which may depend on the screen; a width of 0 means: no
     *                 room, draw nothing
     * @param how      how it is drawn
     */
    public UiBuilder look(String lookId, String nameKey, Function<UiSize, UiSize> onScreen, Painter how) {
        return this.look(lookId, nameKey, onScreen, null, how);
    }

    /**
     * The same for a look with a usual place of its own, for one that belongs somewhere else on
     * the screen than the others. {@link #place} is still needed: it is where the others stand.
     */
    public UiBuilder look(String lookId, String nameKey, Function<UiSize, UiSize> onScreen, UiPlace usually, Painter how) {
        if (lookId == null || !ID.matcher(lookId).matches()) {
            throw new IllegalArgumentException("the id of a look is small letters, digits and _, not \"" + lookId + "\"");
        }
        this.looks.add(new UiLook(lookId, nameKey, onScreen, usually, how));
        return this;
    }

    /** The same for a look of one fixed size, in GUI pixels. */
    public UiBuilder look(String lookId, String nameKey, int width, int height, Painter how) {
        UiSize size = new UiSize(width, height);
        return this.look(lookId, nameKey, screen -> size, how);
    }

    /**
     * A look the mod no longer has. Whoever chose it sees another one from now on, instead of the first. A place they
     * dragged the old one to is not kept.
     *
     * @param lookId  the id it had
     * @param instead the id of the look that takes its place
     */
    public UiBuilder formerLook(String lookId, String instead) {
        this.formerLooks.put(lookId, instead);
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

    /**
     * It covers the whole screen, like a frame or a tint: it can be hidden, but has no place and no
     * size, and so no corner for a strip of buttons. Its switch is on the strip of another part.
     *
     * @param partId the id of that part: one that says the same as this one
     */
    public UiBuilder wholeScreen(String partId) {
        this.wholeScreen = true;
        this.switchedOn = partId;
        return this;
    }

    /** The player sees it only after switching it on with the eye on the F7 screen. Not called: it is there at once. */
    public UiBuilder hiddenAtFirst() {
        HudPositions.hideAtFirst(this.id);
        return this;
    }

    /** A part of the test UI: it is drawn, and is on the F7 screen, only while this says yes. */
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
     * It stands in a window: a title bar with its name and, while {@link ArrangeScreen} is open, with
     * buttons for its size, to shorten it (with {@link #hasShortView}), to leave only the title bar,
     * and to hide it. The window also draws the ground; {@link #draw} draws only the content,
     * under the title bar.
     */
    public UiBuilder window() {
        this.window = true;
        return this;
    }

    /**
     * In place of {@link #size} and {@link #draw}: its content is rows of buttons, which can be
     * pressed on {@link ArrangeScreen}. Only for a {@link #window}.
     */
    public UiBuilder buttonGrid(ButtonGrid buttons) {
        this.grid = buttons;
        this.fitter = buttons::fit;
        this.painter = buttons::draw;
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
        this.require(this.smallest <= this.largest, "a smallest size that is not above its largest");
        if (!this.looks.isEmpty()) {
            this.checkLooks();
            // From here on an element with looks is like any other; UiElement asks which look it is.
            this.designedSize = this.looks.getFirst().designedSize();
            this.painter = this.looks.getFirst().painter();
        }
        this.require(this.painter != null, "draw(...) or look(...)");
        this.require(this.wholeScreen || (this.designedSize == null) != (this.fitter == null), "either a size or fit(...)");
        this.require(this.wholeScreen || this.usualPlace != null, "a usual place, place(...)");
        this.require(!this.wholeScreen || !this.window, "either wholeScreen(...) or window(), not both");
        this.require(!this.wholeScreen || this.switchedOn != null, "the part whose strip has its switch, wholeScreen(id)");
        this.require(this.grid == null || this.window, "window() for its buttonGrid(...)");
        return new UiElement(this);
    }

    private void checkLooks() {
        this.require(this.painter == null && this.designedSize == null && this.fitter == null && !this.wholeScreen,
            "either looks or a size and draw(...) of its own, not both");
        this.require(this.looks.stream().map(UiLook::id).distinct().count() == this.looks.size(), "a different id for each look");
        for (Map.Entry<String, String> former : this.formerLooks.entrySet()) {
            this.require(this.looks.stream().noneMatch(look -> look.id().equals(former.getKey())), "a former look that is not one of its looks");
            this.require(this.looks.stream().anyMatch(look -> look.id().equals(former.getValue())), "the look \"" + former.getValue() + "\" in place of a former one");
        }
        for (UiLook look : this.looks) {
            this.require(look.nameKey() != null && look.designedSize() != null && look.painter() != null,
                "a name, a size and a drawing for its look \"" + look.id() + "\"");
        }
    }

    private void require(boolean there, String what) {
        if (!there) {
            throw new IllegalStateException("the interface element \"" + this.id + "\" needs " + what);
        }
    }
}
