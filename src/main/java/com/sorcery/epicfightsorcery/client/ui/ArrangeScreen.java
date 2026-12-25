package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The one screen for the mod's interface: a player arranges it here, for example when another mod
 * draws at the same place, and uses the windows of the test UI (the author's requests of
 * 2026-12-22, and of 2026-12-24 to have one key for both). In play the mouse turns the camera, so
 * {@link UiKeys#ARRANGE} opens this screen to free it, and closes it again; the game goes on
 * behind it.
 * <p>
 * One list holds every element of {@link UiElements}: its name, a short description, and its
 * buttons, which are at the same place in every row. Nothing is written next to the elements
 * themselves, so controls cannot lie on each other however close two elements are. On the
 * screen an element has a frame: hold the mouse on it and drag. The mouse wheel over it changes
 * its size. An element that is not shown in the game right now is drawn as a sample, so the
 * player sees what they move.
 * <p>
 * A window is used where it is, as in Windows: its title bar has the buttons ({@link WindowButton}),
 * and a click brings it to the front ({@link WindowStack}). A window can also hold buttons ({@link ButtonGrid}). A window that was hidden completely
 * leaves a dim title bar here, with the button that brings it back. Its row in the list has the
 * same buttons.
 * <p>
 * The one exception stands beside its element because the author asked for it there (2026-12-23):
 * an element with several looks has two arrows at its top left, {@link LookStrip}, that go through
 * them. Where the list lies over the arrows, the list wins.
 * <p>
 * The list can be dragged by its title and folded up to it, and is there again the next time as
 * the player left it. It steps out of the way while an element is dragged, and folds up when the
 * element is dropped where the list was, or when it would open over the title bar of a window
 * ({@link ArrangeLayout#aside}). Every change to the interface is written at once to a file on
 * this computer ({@link HudPositions}).
 */
public final class ArrangeScreen extends Screen {

    /** Tunes how long "Reset all" waits for the second press, in game ticks: 60 is three seconds. */
    private static final int RESET_TICKS = 60;
    /**
     * Tunes how long a button takes no second click, in game ticks: 10 is half a second. A
     * double-click must neither confirm "Reset all", nor hit what a folding list put under the
     * mouse, nor bring back the window it has just hidden.
     */
    private static final int CALM_TICKS = 10;

    static final int RESET_ALL_WIDTH = 120;
    static final int DONE_WIDTH = 80;

    /** An element with its buttons. A button the element has no use for is null. */
    private record Row(UiElement element, UiButton smaller, UiButton larger, UiButton eye, UiButton minimize, UiButton view,
                       UiButton reset, UiButton previousLook, UiButton nextLook) {
        /** The buttons in the list. The arrows for the looks are not among them: they stand beside the element. */
        List<UiButton> buttons() {
            List<UiButton> all = new ArrayList<>();
            for (UiButton button : new UiButton[] {smaller, larger, eye, minimize, view, reset}) {
                if (button != null) {
                    all.add(button);
                }
            }
            return all;
        }
    }

    /**
     * How the list stands.
     *
     * @param x its left edge, or null for the middle of the screen
     * @param y its top edge, or null for the usual one
     */
    private record ListPlace(boolean folded, Integer x, Integer y) {
    }

    /** How the player left the list, also after the screen closed, until the game is closed. */
    private static ListPlace playersListPlace = new ListPlace(false, null, null);

    private List<Row> rows = List.of();
    /**
     * The strip whose arrow was pressed last, and its element's id, while the mouse has not left
     * the arrows. The looks differ in width, so the element's corner moves with every press; the
     * strip waits with following it, or the second press of a player who clicks through all
     * looks would miss.
     */
    private LookStrip heldStrip;
    private String heldStripOf;
    private UiButton fold;
    private UiButton resetAll;
    private UiButton done;

    private ArrangeLayout layout;
    private int firstRow;
    /** How the list stands now: as the player left it, or where it stepped aside to by itself. */
    private ListPlace listPlace = playersListPlace;
    /** The player opened the list, or moved the open one, while this screen is open: then it may lie on the title bars. */
    private boolean openedByPlayer;
    private int resetTicksLeft;
    /** Counts down after a button changed what is under the mouse; until 0 the screen takes no clicks. */
    private int calmTicksLeft;
    /** The window whose button did it, which alone takes no clicks then, or null for the whole screen. */
    private UiElement calmWindow;

    /** The element picked by a click on its row: it is grabbed first where elements lie on each other. */
    private String picked;
    /** What the mouse holds: this element, or the list when it is null. Without a grip the mouse holds nothing. */
    private MouseGrip grip;
    private UiElement held;
    private final WindowStack windows = new WindowStack();
    /** What the wheel is turned over is an element's id, or "" for the list. */
    private final WheelSteps wheel = new WheelSteps();
    private final HeldKey heldKey = new HeldKey();

    public ArrangeScreen() {
        super(Component.translatable("ui.epicfight_sorcery.arrange.title"));
    }

    // =====================================================================
    // The buttons
    // =====================================================================

    @Override
    protected void init() {
        // The window may have another size now.
        this.heldStrip = null;
        this.heldStripOf = null;
        List<UiElement> listed = UiElements.listed();
        this.windows.update(listed);
        List<Row> made = new ArrayList<>();
        for (UiElement element : listed) {
            made.add(this.row(element));
        }
        this.rows = made;
        this.fold = this.addRenderableWidget(UiButton.icon(
            () -> this.listPlace.folded() ? UiIcon.UNFOLD : UiIcon.FOLD,
            () -> Component.translatable(this.listPlace.folded() ? "ui.epicfight_sorcery.arrange.unfold" : "ui.epicfight_sorcery.arrange.fold"),
            () -> true, () -> this.setFolded(!this.listPlace.folded())));
        this.resetAll = this.addRenderableWidget(UiButton.text(RESET_ALL_WIDTH,
            () -> Component.translatable(this.resetTicksLeft > 0
                ? "ui.epicfight_sorcery.arrange.reset_all.sure" : "ui.epicfight_sorcery.arrange.reset_all"),
            () -> this.resetTicksLeft <= RESET_TICKS - CALM_TICKS || this.resetTicksLeft == 0, this::pressResetAll));
        this.done = this.addRenderableWidget(UiButton.text(DONE_WIDTH, () -> Component.translatable("gui.done"), () -> true, this::onClose));
        this.placeButtons();
        this.comeBack();
        this.calmTicksLeft = 0;
    }

    private Row row(UiElement element) {
        String id = element.id();
        UiButton smaller = null;
        UiButton larger = null;
        if (element.hasPlace()) {
            smaller = this.addRenderableWidget(UiButton.icon(() -> UiIcon.SMALLER,
                () -> Component.translatable("ui.epicfight_sorcery.arrange.smaller"),
                () -> element.canStep(this.screen(), false), () -> element.changeSize(this.screen(), false)));
            larger = this.addRenderableWidget(UiButton.icon(() -> UiIcon.LARGER,
                () -> Component.translatable("ui.epicfight_sorcery.arrange.larger"),
                () -> element.canStep(this.screen(), true), () -> element.changeSize(this.screen(), true)));
        }
        UiButton eye = this.addRenderableWidget(UiButton.icon(
            () -> HudPositions.isHidden(id) ? UiIcon.HIDDEN : UiIcon.SHOWN,
            () -> Component.translatable(HudPositions.isHidden(id)
                ? "ui.epicfight_sorcery.arrange.show" : "ui.epicfight_sorcery.arrange.hide"),
            () -> true, () -> element.press(WindowButton.HIDE, this.screen())));
        // The same buttons as on the window's own title bar.
        UiButton minimize = element.isWindow() ? this.windowButton(WindowButton.MINIMIZE, element) : null;
        UiButton view = element.hasShortView() ? this.windowButton(WindowButton.VIEW, element) : null;
        UiButton reset = this.addRenderableWidget(UiButton.icon(() -> UiIcon.RESET,
            () -> Component.translatable("ui.epicfight_sorcery.arrange.reset"),
            () -> HudPositions.isChanged(id), () -> {
                HudPositions.reset(id);
                HudPositions.save();
            }));
        return new Row(element, smaller, larger, eye, minimize, view, reset,
            this.lookButton(element, false), this.lookButton(element, true));
    }

    /** One of the two arrows, or null for an element with one look only. */
    private UiButton lookButton(UiElement element, boolean toTheRight) {
        if (!element.hasLooks()) {
            return null;
        }
        return this.addRenderableWidget(UiButton.iconBesideText(() -> toTheRight ? UiIcon.NEXT : UiIcon.PREVIOUS,
            () -> Component.translatable(toTheRight
                ? "ui.epicfight_sorcery.arrange.next_look" : "ui.epicfight_sorcery.arrange.previous_look"),
            () -> {
                this.heldStrip = this.lookStrip(element);
                this.heldStripOf = element.id();
                element.changeLook(toTheRight);
                // A look may stand in the middle of the screen, where the list is.
                this.stepAside(this.taken(element));
            }));
    }

    /**
     * Where an element's arrows are, or null when there are none to press: it has one look only,
     * nothing is drawn of it, something is being dragged, or the player opened the list over them.
     */
    private LookStrip lookStrip(UiElement element) {
        if (!element.hasLooks() || this.isMoving() || HudPositions.isHidden(element.id())) {
            return null;
        }
        if (element.id().equals(this.heldStripOf)) {
            return this.heldStrip;
        }
        LookStrip strip = this.stripBeside(element);
        return strip == null || this.layout.covers(strip.arrows()) ? null : strip;
    }

    /** Where the arrows of an element with looks belong, whatever lies there. Null when nothing is drawn of it. */
    private LookStrip stripBeside(UiElement element) {
        HudBox box = element.box(this.screen());
        if (box == null) {
            return null;
        }
        // Room for the longest of the names, so the strip is as wide with every look.
        int textWidth = this.font.width(element.name());
        for (int look = 0; look < element.lookCount(); look++) {
            textWidth = Math.max(textWidth, this.font.width(this.lookText(element, look)));
        }
        return LookStrip.of(box, element.topOfLooks(this.screen(), box), textWidth, this.screen());
    }

    /** The look's name and its place in the row, "Round window 1/4". */
    private Component lookText(UiElement element, int look) {
        return Component.translatable("ui.epicfight_sorcery.arrange.look",
            element.lookName(look), look + 1, element.lookCount());
    }

    private UiButton windowButton(WindowButton button, UiElement element) {
        String id = element.id();
        return this.addRenderableWidget(UiButton.icon(() -> button.icon(id), () -> button.hint(id),
            () -> button.enabled(id), () -> element.press(button, this.screen())));
    }

    private void setFolded(boolean nowFolded) {
        // The player's own word: the list opens where it was before it stepped aside.
        playersListPlace = new ListPlace(nowFolded, playersListPlace.x(), playersListPlace.y());
        this.listPlace = playersListPlace;
        this.openedByPlayer = !nowFolded;
        this.calm(null);
    }

    /** @param window the only thing that takes no clicks for a moment, or null for the whole screen */
    private void calm(UiElement window) {
        this.calmTicksLeft = CALM_TICKS;
        this.calmWindow = window;
    }

    /**
     * The first press only asks: one slip of the mouse must not undo everything the player
     * arranged. Only what the list shows is put back, so with debug mode off a tester's panel
     * stays where it was put.
     */
    private void pressResetAll() {
        if (this.resetTicksLeft <= 0) {
            this.resetTicksLeft = RESET_TICKS;
            return;
        }
        this.resetTicksLeft = 0;
        for (Row row : this.rows) {
            HudPositions.reset(row.element().id());
        }
        HudPositions.save();
    }

    /**
     * Works out where the list is and puts every button at its place. Buttons of rows that are
     * scrolled away, of the folded list, and all of them while an element is dragged, are made
     * invisible, which also means they take no clicks.
     */
    private void placeButtons() {
        this.layout = ArrangeLayout.of(this.width, this.height, this.listPlace.x(), this.listPlace.y(), this.rows.size(),
            this.listPlace.folded());
        this.firstRow = ArrangeLayout.firstRow(this.firstRow, this.rows.size(), this.layout.rows());
        boolean listThere = !this.isMovingElement();
        for (int i = 0; i < this.rows.size(); i++) {
            Row row = this.rows.get(i);
            int shownRow = i - this.firstRow;
            boolean visible = listThere && !this.listPlace.folded() && shownRow >= 0 && shownRow < this.layout.rows();
            for (UiButton button : row.buttons()) {
                button.visible = visible;
                button.setY(this.layout.rowButtonY(shownRow));
            }
            if (row.smaller() != null) {
                row.smaller().setX(this.layout.smallerX());
                row.larger().setX(this.layout.largerX());
            }
            row.eye().setX(this.layout.eyeX());
            if (row.minimize() != null) {
                row.minimize().setX(this.layout.minimizeX());
            }
            if (row.view() != null) {
                row.view().setX(this.layout.viewX());
            }
            row.reset().setX(this.layout.resetX());
            if (row.previousLook() != null) {
                LookStrip strip = this.lookStrip(row.element());
                row.previousLook().visible = strip != null;
                row.nextLook().visible = strip != null;
                if (strip != null) {
                    row.previousLook().setX(strip.previousX());
                    row.previousLook().setY(strip.y());
                    row.nextLook().setX(strip.nextX());
                    row.nextLook().setY(strip.y());
                }
            }
        }
        this.fold.visible = listThere;
        this.fold.setX(this.layout.foldX());
        this.fold.setY(this.layout.foldY());
        this.resetAll.visible = listThere && !this.listPlace.folded();
        this.resetAll.setX(this.layout.x() + ArrangeLayout.PAD);
        this.resetAll.setY(this.layout.footerY());
        this.done.visible = listThere && !this.listPlace.folded();
        this.done.setX(this.layout.x() + this.layout.width() - ArrangeLayout.PAD - DONE_WIDTH);
        this.done.setY(this.layout.footerY());
    }

    private UiSize screen() {
        return new UiSize(this.width, this.height);
    }

    private boolean isMoving() {
        return this.grip != null && this.grip.isDragging();
    }

    private boolean isMovingElement() {
        return this.isMoving() && this.held != null;
    }

    // =====================================================================
    // What the mouse is on
    // =====================================================================

    /** The row of the list the mouse is in, or null. */
    private Row rowAt(double mouseX, double mouseY) {
        int shownRow = this.layout.rowAt(mouseX, mouseY);
        int row = this.firstRow + shownRow;
        return shownRow < 0 || row >= this.rows.size() ? null : this.rows.get(row);
    }

    /**
     * The element a press at this point takes hold of, or null. The picked one comes first, then
     * a title bar, which is the handle of its window. Otherwise it is what is shown before what is
     * hidden, and the smallest, so a small element that lies on a large one can always be reached.
     * Of two windows only the one on top counts.
     */
    private UiElement elementAt(double mouseX, double mouseY) {
        UiElement named = this.lookNamedAt(mouseX, mouseY);
        if (named != null) {
            return named;
        }
        UiElement window = this.windows.at(mouseX, mouseY, this.screen());
        boolean onTitle = window != null && window.window(this.screen()).bar().contains(mouseX, mouseY);
        UiElement best = null;
        int bestArea = Integer.MAX_VALUE;
        boolean bestHidden = false;
        for (Row row : this.rows) {
            UiElement element = row.element();
            HudBox box = element.hasPlace() ? element.box(this.screen()) : null;
            if (box == null || !box.contains(mouseX, mouseY)) {
                continue;
            }
            if (element.id().equals(this.picked)) {
                return element;
            }
            if (onTitle || element.isWindow() && element != window) {
                continue;
            }
            boolean hidden = !element.isWindow() && HudPositions.isHidden(element.id());
            int area = box.width() * box.height();
            if (best == null || (hidden == bestHidden ? area < bestArea : bestHidden)) {
                best = element;
                bestArea = area;
                bestHidden = hidden;
            }
        }
        return onTitle ? window : best;
    }

    /** The element whose arrows and name are at this point, or null. They lie over the windows. */
    private UiElement lookNamedAt(double mouseX, double mouseY) {
        for (Row row : this.rows) {
            LookStrip strip = this.lookStrip(row.element());
            if (strip != null && strip.box().contains(mouseX, mouseY)) {
                return row.element();
            }
        }
        return null;
    }

    /** The element the mouse points at, in the list or on the screen, or null. */
    private UiElement pointedAt(double mouseX, double mouseY) {
        if (this.layout.contains(mouseX, mouseY)) {
            Row row = this.rowAt(mouseX, mouseY);
            return row == null ? null : row.element();
        }
        return this.elementAt(mouseX, mouseY);
    }

    /** The button of a window the player sees at this point, or null: the list and the names of the looks lie over the windows. */
    private WindowButton windowButtonAt(UiElement window, double mouseX, double mouseY) {
        if (window == null || this.layout.contains(mouseX, mouseY) || this.lookNamedAt(mouseX, mouseY) != null) {
            return null;
        }
        return window.window(this.screen()).buttonAt(mouseX, mouseY);
    }

    /** The same for a button in the content of a window. */
    private ButtonGrid.Button contentButtonAt(UiElement window, double mouseX, double mouseY) {
        if (window == null || this.layout.contains(mouseX, mouseY) || this.lookNamedAt(mouseX, mouseY) != null) {
            return null;
        }
        return window.contentButtonAt(mouseX, mouseY, this.screen());
    }

    // =====================================================================
    // Drawing
    // =====================================================================

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.heldStrip != null && !this.heldStrip.arrows().contains(mouseX, mouseY)) {
            this.heldStrip = null;
            this.heldStripOf = null;
            // Not earlier: the list must not come back under a mouse that clicks through the looks.
            this.placeButtons();
            this.comeBack();
        }
        this.placeButtons();
        UiElement active = this.grip == null ? this.pointedAt(mouseX, mouseY) : this.held;
        UiElement window = this.grip == null ? this.windows.at(mouseX, mouseY, this.screen()) : null;
        WindowButton hovered = this.windowButtonAt(window, mouseX, mouseY);
        if (hovered != null) {
            active = window;
            this.setTooltipForNextRenderPass(hovered.hint(window.id()));
        }
        ButtonGrid.Button inside = this.contentButtonAt(window, mouseX, mouseY);
        if (inside != null) {
            this.setTooltipForNextRenderPass(Component.literal(inside.explanation()));
        }
        for (Row row : this.rows) {
            row.element().hoverContent(row.element() == window ? inside : null);
        }
        graphics.pose().pushPose();
        this.drawSamples(graphics, active);
        this.windows.draw(graphics, window, hovered);
        this.drawFrames(graphics, active, this.grip == null && this.layout.contains(mouseX, mouseY));
        // Nearer than the letters under it, for the same reason as each window.
        graphics.pose().translate(0.0F, 0.0F, 1.0F);
        if (!this.isMovingElement()) {
            this.drawList(graphics, active, mouseX, mouseY);
        }
        // The buttons, over the list. The rest of the HUD is drawn by the game behind this screen.
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popPose();
    }

    /** A sample of every element the game does not show now. The windows are drawn by their stack. */
    private void drawSamples(GuiGraphics graphics, UiElement active) {
        for (Row row : this.rows) {
            UiElement element = row.element();
            if (!element.isWindow() && !HudPositions.isHidden(element.id()) && !element.isDrawnByTheGame()
                    && (element.hasPlace() || element == active)) {
                element.draw(graphics);
            }
        }
    }

    /**
     * Every element's frame, and the name of the active one. A window has its own edge and its
     * name on it, so it gets a frame only to be found from its row in the list.
     */
    private void drawFrames(GuiGraphics graphics, UiElement active, boolean fromTheList) {
        for (Row row : this.rows) {
            UiElement element = row.element();
            HudBox box = element.hasPlace() ? element.box(this.screen()) : null;
            if (box != null && element != active && !element.isWindow()) {
                UiTheme.frame(graphics, box, HudPositions.isHidden(element.id()) ? UiTheme.Frame.HIDDEN : UiTheme.Frame.PLAIN);
            }
        }
        // Over every frame, and under the name of the active element.
        for (Row row : this.rows) {
            this.drawLookNames(graphics, row.element(), row.element() == active);
        }
        // The active one last, so its frame and its name lie over the others.
        HudBox box = active == null || !active.hasPlace() ? null : active.box(this.screen());
        if (box == null || active.isWindow() && !fromTheList) {
            return;
        }
        UiTheme.frame(graphics, box, UiTheme.Frame.ACTIVE);
        if (active.isWindow() || this.lookStrip(active) != null) {
            // Its name stands on its title bar or beside the arrows already.
            return;
        }
        Component name = HudPositions.isHidden(active.id())
            ? Component.translatable("ui.epicfight_sorcery.arrange.name_hidden", active.name()) : active.name();
        int width = this.font.width(name) + 6;
        int x = HudSpots.onScreen(box.x() - 2, this.width, width);
        // Above the element where there is room, otherwise below it.
        int y = box.y() >= 15 ? box.y() - 15 : HudSpots.onScreen(box.y() + box.height() + 3, this.height, 12);
        graphics.fill(x, y, x + width, y + 12, UiTheme.WINDOW);
        graphics.drawString(this.font, name, x + 3, y + 2, UiTheme.GOLD, false);
    }

    /** The text beside the arrows. The arrows themselves are drawn with the other buttons. */
    private void drawLookNames(GuiGraphics graphics, UiElement element, boolean active) {
        LookStrip strip = this.lookStrip(element);
        if (strip == null) {
            return;
        }
        graphics.fill(strip.x(), strip.y(), strip.x() + strip.width(), strip.y() + LookStrip.HEIGHT, UiTheme.WINDOW);
        graphics.drawString(this.font, element.name(), strip.textX(), strip.y() + 1, active ? UiTheme.GOLD : UiTheme.TEXT, false);
        graphics.drawString(this.font, this.lookText(element, element.lookIndex()), strip.textX(), strip.y() + 11, UiTheme.TEXT_DIM, false);
    }

    private void drawList(GuiGraphics graphics, UiElement active, int mouseX, int mouseY) {
        ArrangeLayout list = this.layout;
        UiTheme.window(graphics, list.x(), list.y(), list.width(), list.height());
        int headerWidth = list.foldX() - ArrangeLayout.PAD - list.textX();
        graphics.drawString(this.font, this.fitted(this.title, headerWidth), list.textX(), list.y() + 6, UiTheme.GOLD, false);
        graphics.drawString(this.font, this.fitted(this.help(), headerWidth), list.textX(), list.y() + 17, UiTheme.TEXT_DIM, false);
        if (list.folded()) {
            return;
        }
        for (int i = 0; i < list.rows() && this.firstRow + i < this.rows.size(); i++) {
            this.drawRow(graphics, this.rows.get(this.firstRow + i), i, active, mouseX, mouseY);
        }
        if (this.rows.size() > list.rows()) {
            // The bar: its length is the share of the list that is seen.
            int top = list.rowY(0) + 1;
            int height = list.rows() * ArrangeLayout.ROW - 2;
            int left = list.x() + list.width() - ArrangeLayout.PAD - ArrangeLayout.SCROLL + 1;
            graphics.fill(left, top, left + ArrangeLayout.SCROLL, top + height, UiTheme.ROW);
            int from = top + height * this.firstRow / this.rows.size();
            int to = top + height * (this.firstRow + list.rows()) / this.rows.size();
            graphics.fill(left, from, left + ArrangeLayout.SCROLL, to, UiTheme.WINDOW_EDGE);
        }
    }

    private Component help() {
        return Component.translatable("ui.epicfight_sorcery.arrange.help", UiKeys.ARRANGE.getTranslatedKeyMessage());
    }

    private void drawRow(GuiGraphics graphics, Row row, int shownRow, UiElement active, int mouseX, int mouseY) {
        ArrangeLayout list = this.layout;
        UiElement element = row.element();
        int top = list.rowY(shownRow);
        boolean lit = element == active;
        boolean hidden = HudPositions.isHidden(element.id());
        int right = list.x() + list.width() - ArrangeLayout.PAD - ArrangeLayout.SCROLL;
        graphics.fill(list.x() + 4, top + 1, right, top + ArrangeLayout.ROW - 1, lit ? UiTheme.ROW_ACTIVE : UiTheme.ROW);
        if (element.id().equals(this.picked)) {
            graphics.fill(list.x() + 4, top + 1, list.x() + 6, top + ArrangeLayout.ROW - 1, UiTheme.GOLD);
        }
        int textWidth = list.textWidth(element.isWindow(), element.hasShortView());
        Component name = element.name();
        // A hidden element says so in words too, not only with its sign.
        Component about = hidden ? Component.translatable("ui.epicfight_sorcery.arrange.is_hidden") : element.about();
        graphics.drawString(this.font, this.fitted(name, textWidth), list.textX(), top + 4,
            lit ? UiTheme.GOLD : hidden ? UiTheme.TEXT_DIM : UiTheme.TEXT, false);
        graphics.drawString(this.font, this.fitted(about, textWidth), list.textX(), top + 14,
            hidden ? UiTheme.RED : UiTheme.TEXT_DIM, false);
        if (element.hasPlace()) {
            Component percent = Component.translatable("ui.epicfight_sorcery.arrange.percent",
                HudSpots.sizePercent(element.size(this.screen())));
            graphics.drawString(this.font, percent,
                list.percentX() + (ArrangeLayout.PERCENT - this.font.width(percent)) / 2, top + 9, UiTheme.TEXT, false);
        }
        // A text too long for its room, as in another language, is shown whole when the mouse is on it.
        boolean cut = this.font.width(name) > textWidth || this.font.width(element.about()) > textWidth;
        if (cut && mouseX >= list.textX() && mouseX < list.textX() + textWidth
                && mouseY >= top && mouseY < top + ArrangeLayout.ROW) {
            this.setTooltipForNextRenderPass(Component.empty().append(name).append("\n").append(element.about()));
        }
    }

    /** The text, or its start with "..." when it is wider than this. */
    private String fitted(Component text, int width) {
        String whole = text.getString();
        if (this.font.width(whole) <= width) {
            return whole;
        }
        return this.font.plainSubstrByWidth(whole, Math.max(0, width - this.font.width("..."))) + "...";
    }

    /** No blur and no darkening: the point of this screen is to see the HUD while arranging it. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    // =====================================================================
    // Mouse and keyboard
    // =====================================================================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.placeButtons();
        UiElement window = this.windows.at(mouseX, mouseY, this.screen());
        if (this.calmTicksLeft > 0 && (this.calmWindow == null || this.calmWindow == window)) {
            return true;
        }
        // The buttons come first; "true" means one of them took the click.
        boolean onButton = super.mouseClicked(mouseX, mouseY, button);
        // A button that keeps the keyboard's focus is pressed again by Space or Enter: a jump by
        // habit while the game goes on behind must not switch anything.
        this.setFocused(null);
        if (onButton) {
            return true;
        }
        // Button 0 is the left mouse button.
        if (button != 0) {
            return false;
        }
        if (this.layout.contains(mouseX, mouseY)) {
            // A click on the list never goes through to an element under it.
            Row row = this.rowAt(mouseX, mouseY);
            if (row != null && mouseX < this.layout.textX() + this.layout.textWidth(row.minimize() != null, row.view() != null)) {
                this.picked = row.element().id().equals(this.picked) ? null : row.element().id();
            } else if (this.layout.onHeader(mouseX, mouseY)) {
                this.held = null;
                this.grip = new MouseGrip(mouseX, mouseY, this.layout.x(), this.layout.y());
            }
            return true;
        }
        // The buttons on a title bar come before any element that lies there.
        WindowButton pressed = this.windowButtonAt(window, mouseX, mouseY);
        if (pressed != null) {
            this.windows.raise(window);
            window.press(pressed, this.screen());
            if (pressed == WindowButton.HIDE) {
                this.calm(window);
            }
            return true;
        }
        ButtonGrid.Button inside = this.contentButtonAt(window, mouseX, mouseY);
        if (inside != null) {
            this.windows.raise(window);
            inside.press();
            return true;
        }
        UiElement element = this.elementAt(mouseX, mouseY);
        if (element == null) {
            this.picked = null;
            return false;
        }
        this.windows.raise(element);
        HudBox box = element.box(this.screen());
        this.held = element;
        this.grip = new MouseGrip(mouseX, mouseY, box.x(), box.y());
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button != 0 || this.grip == null) {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        if (!this.grip.moveTo(mouseX, mouseY)) {
            return true;
        }
        int left = this.grip.left(mouseX);
        int top = this.grip.top(mouseY);
        if (this.held != null) {
            this.held.moveTo(left, top, this.screen());
            return true;
        }
        this.listPlace = new ListPlace(this.listPlace.folded(), left, top);
        this.placeButtons();
        // What is kept is a place on the screen, so the list follows at once when the mouse comes back.
        this.listPlace = new ListPlace(this.listPlace.folded(), this.layout.x(), this.layout.y());
        // A list that folded up by itself does not count as folded by the player.
        playersListPlace = new ListPlace(playersListPlace.folded(), this.layout.x(), this.layout.y());
        this.openedByPlayer = !this.listPlace.folded();
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.grip != null) {
            if (this.isMovingElement()) {
                this.stepAside(this.taken(this.held));
            }
            this.letGo();
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /**
     * Written at once, not only when the screen closes: a game window closed with this screen
     * open must not lose the place of what was dragged.
     */
    private void letGo() {
        this.grip = null;
        this.held = null;
        HudPositions.save();
    }

    /** Moves the list out of the way when it lies on any of these, see {@link ArrangeLayout#aside}. */
    private void stepAside(List<HudBox> wanted) {
        if (wanted.stream().noneMatch(this.layout::covers)) {
            return;
        }
        // It must not step from one thing onto the next.
        List<HudBox> free = Stream.of(wanted, this.looksAndArrows(), this.windowControls()).flatMap(List::stream).toList();
        ArrangeLayout aside = this.layout.aside(free, this.windows.frames(this.screen()).stream().map(WindowFrame::box).toList(), this.screen());
        this.listPlace = new ListPlace(aside.folded(), aside.x(), aside.y());
        // Without the calm time: the mouse is on the element or on its arrows, and the next press belongs to them.
        this.placeButtons();
    }

    /**
     * Puts the list back where the player had it, if it stepped aside, and has it step aside
     * again only if something still needs it: the arrows of a look, which are the only way to
     * another look, and what there is to press on the windows unless the player opened the list over them.
     */
    private void comeBack() {
        int oldY = this.layout.y();
        boolean wasFolded = this.listPlace.folded();
        this.listPlace = playersListPlace;
        this.placeButtons();
        this.stepAside(this.looksAndArrows());
        if (!this.openedByPlayer) {
            this.stepAside(this.windowControls());
        }
        if (this.layout.y() != oldY || this.listPlace.folded() != wasFolded) {
            this.calm(null);
        }
    }

    /** What there is to press on the windows: their title bars, and the whole of a window that holds buttons. */
    private List<HudBox> windowControls() {
        return this.rows.stream().map(row -> row.element().controls(this.screen())).filter(Objects::nonNull).toList();
    }

    private List<HudBox> looksAndArrows() {
        return this.rows.stream().map(Row::element)
            .filter(element -> element.hasLooks() && !HudPositions.isHidden(element.id()))
            .flatMap(element -> this.taken(element).stream()).toList();
    }

    /** What an element takes of the screen: itself, and its two arrows when it has looks. Empty when nothing is drawn of it. */
    private List<HudBox> taken(UiElement element) {
        HudBox box = element.box(this.screen());
        if (box == null) {
            return List.of();
        }
        return List.of(element.hasLooks() ? box.around(this.stripBeside(element).arrows()) : box);
    }

    /**
     * The mouse wheel over the list moves through its rows; over an element it changes the
     * element's size: away from the player for larger, toward them for smaller.
     */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        // While something is being dragged nothing changes under it: the hold was taken at this size.
        if (this.grip != null) {
            return false;
        }
        boolean overList = this.layout.contains(mouseX, mouseY);
        UiElement element = overList ? null : this.elementAt(mouseX, mouseY);
        if (!overList && element == null) {
            this.wheel.forget();
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int steps = this.wheel.add(overList ? "" : element.id(), scrollY);
        if (overList) {
            this.firstRow = ArrangeLayout.firstRow(this.firstRow - steps, this.rows.size(), this.layout.rows());
        } else if (!element.isWindow() || !element.window(this.screen()).minimized()) {
            // Of a title bar alone the size does not change, so the wheel would change something unseen.
            for (int i = 0; i < Math.abs(steps); i++) {
                element.changeSize(this.screen(), steps > 0);
            }
        }
        return true;
    }

    /**
     * No button has the keyboard's focus when the screen opens. Minecraft would give it to the
     * first one after a keyboard was used, for example to type a command, and a jump by habit
     * would press it. Tab still starts to walk through the buttons.
     */
    @Override
    protected void setInitialFocus() {
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Or holding Enter on "Reset all" would confirm it too.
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

    /** Runs every game tick. The test parts come and go with debug mode, so the list is made anew when they do. */
    @Override
    public void tick() {
        super.tick();
        if (this.resetTicksLeft > 0) {
            this.resetTicksLeft--;
        }
        if (this.calmTicksLeft > 0) {
            this.calmTicksLeft--;
        }
        List<UiElement> listed = UiElements.listed();
        if (!listed.equals(this.rows.stream().map(Row::element).toList())) {
            if (this.held != null && !listed.contains(this.held)) {
                // The part the mouse holds is gone. Any other drag goes on.
                this.letGo();
            }
            this.rebuildWidgets();
        }
    }

    /** Runs when the screen closes, by "Done", by Escape, or because another screen replaced it. */
    @Override
    public void removed() {
        this.letGo();
        super.removed();
    }

    /** The game goes on behind this screen, so what the elements show keeps changing. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
