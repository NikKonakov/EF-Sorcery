package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The screen on which a player arranges the mod's interface, for example when another mod draws
 * at the same place (the author's requests of 2026-12-22). It opens and closes with
 * {@link UiKeys#ARRANGE}; the game goes on behind it.
 * <p>
 * One list holds every element of {@link UiElements}: its name, a short description, and its
 * buttons, which are at the same place in every row. Nothing is written next to the elements
 * themselves, so controls cannot lie on each other however close two elements are. On the
 * screen an element has a frame: hold the mouse on it and drag. The mouse wheel over it changes
 * its size. An element that is not shown in the game right now is drawn as a sample, so the
 * player sees what they move.
 * <p>
 * The one exception stands beside its element because the author asked for it there (2026-12-23):
 * an element with several looks has two arrows at its top left, {@link LookStrip}, that go through
 * them. Where the list lies over the arrows, the list wins.
 * <p>
 * The list can be dragged by its title and folded up to it. It steps out of the way while an
 * element is dragged, and folds up when the element is dropped where the list was. Every change
 * is written at once to a file on this computer ({@link HudPositions}).
 */
public final class ArrangeScreen extends Screen {

    /** Tunes how long "Reset all" waits for the second press, in game ticks: 60 is three seconds. */
    private static final int RESET_TICKS = 60;
    /**
     * Tunes how long a button takes no second click, in game ticks: 10 is half a second. A
     * double-click must neither confirm "Reset all" nor hit what a folding list put under the mouse.
     */
    private static final int CALM_TICKS = 10;
    /** Tunes how far the mouse has to move with the button held before a press counts as dragging, in GUI pixels. */
    private static final double DRAG_START = 2.0;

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

    private record ListPlace(boolean folded, Integer x, Integer y) {
    }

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
    private boolean folded;
    private int firstRow;
    /** Where the player dragged the list, or null while it stands in the middle. */
    private Integer listX;
    private Integer listY;
    /** How the list was before it stepped aside by itself, or null while it stands where the player has it. */
    private ListPlace before;
    private int resetTicksLeft;
    /** Counts down after the list folded or opened; until 0 the screen takes no clicks. */
    private int calmTicksLeft;

    /** The element picked by a click on its row: it is grabbed first where elements lie on each other. */
    private String picked;
    /** What is being dragged: the id of an element, or the list. */
    private String dragging;
    private boolean draggingList;
    /** Where on the dragged thing the mouse took hold, so it does not jump under the cursor. */
    private double grabX;
    private double grabY;
    /** Where the mouse was pressed, and whether it has moved far enough since to be dragging. */
    private double pressX;
    private double pressY;
    private boolean moving;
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
        List<Row> made = new ArrayList<>();
        for (UiElement element : UiElements.listed()) {
            made.add(this.row(element));
        }
        this.rows = made;
        this.fold = this.addRenderableWidget(UiButton.icon(
            () -> this.folded ? UiIcon.UNFOLD : UiIcon.FOLD,
            () -> Component.translatable(this.folded ? "ui.epicfight_sorcery.arrange.unfold" : "ui.epicfight_sorcery.arrange.fold"),
            () -> true, () -> this.setFolded(!this.folded)));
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
            () -> true, () -> {
                HudPositions.setHidden(id, !HudPositions.isHidden(id));
                HudPositions.save();
            }));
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
                this.stepAsideFor(element);
            }));
    }

    /**
     * Where an element's arrows are, or null when there are none to press: it has one look only,
     * nothing is drawn of it, something is being dragged, or the player opened the list over them.
     */
    private LookStrip lookStrip(UiElement element) {
        if (!element.hasLooks() || this.dragging != null || this.draggingList || HudPositions.isHidden(element.id())) {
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
        if (this.before != null) {
            // The player's own word: the list opens where it was before it stepped aside.
            this.listX = this.before.x();
            this.listY = this.before.y();
            this.before = null;
        }
        this.folded = nowFolded;
        this.calmTicksLeft = CALM_TICKS;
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
        this.layout = ArrangeLayout.of(this.width, this.height, this.listX, this.listY, this.rows.size(), this.folded);
        this.firstRow = ArrangeLayout.firstRow(this.firstRow, this.rows.size(), this.layout.rows());
        boolean listThere = this.dragging == null;
        for (int i = 0; i < this.rows.size(); i++) {
            Row row = this.rows.get(i);
            int shownRow = i - this.firstRow;
            boolean visible = listThere && !this.folded && shownRow >= 0 && shownRow < this.layout.rows();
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
        this.resetAll.visible = listThere && !this.folded;
        this.resetAll.setX(this.layout.x() + ArrangeLayout.PAD);
        this.resetAll.setY(this.layout.footerY());
        this.done.visible = listThere && !this.folded;
        this.done.setX(this.layout.x() + this.layout.width() - ArrangeLayout.PAD - DONE_WIDTH);
        this.done.setY(this.layout.footerY());
    }

    private UiSize screen() {
        return new UiSize(this.width, this.height);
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
     * The element a press at this point takes hold of, or null. The picked one comes first; then
     * the smallest, so a small element that lies on a large one can always be reached.
     */
    private UiElement elementAt(double mouseX, double mouseY) {
        UiElement best = null;
        int bestArea = Integer.MAX_VALUE;
        for (Row row : this.rows) {
            UiElement element = row.element();
            HudBox box = element.hasPlace() ? element.box(this.screen()) : null;
            if (box == null || !box.contains(mouseX, mouseY)) {
                continue;
            }
            if (element.id().equals(this.picked)) {
                return element;
            }
            int area = box.width() * box.height();
            if (area < bestArea) {
                best = element;
                bestArea = area;
            }
        }
        return best;
    }

    /** The element the mouse points at, in the list or on the screen, or null. */
    private UiElement pointedAt(double mouseX, double mouseY) {
        if (this.draggingList) {
            return null;
        }
        if (this.layout.contains(mouseX, mouseY)) {
            Row row = this.rowAt(mouseX, mouseY);
            return row == null ? null : row.element();
        }
        return this.elementAt(mouseX, mouseY);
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
        UiElement active = null;
        if (this.dragging == null) {
            active = this.pointedAt(mouseX, mouseY);
        } else {
            for (Row row : this.rows) {
                if (row.element().id().equals(this.dragging)) {
                    active = row.element();
                }
            }
        }
        this.drawElements(graphics, active);
        if (this.dragging == null) {
            this.drawList(graphics, active, mouseX, mouseY);
        }
        // The buttons, over the list. The HUD itself is drawn by the game behind this screen.
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** Every element's frame, a sample of the ones the game does not show now, and the name of the active one. */
    private void drawElements(GuiGraphics graphics, UiElement active) {
        for (Row row : this.rows) {
            UiElement element = row.element();
            boolean hidden = HudPositions.isHidden(element.id());
            if (!hidden && !element.isDrawnByTheGame() && (element.hasPlace() || element == active)) {
                element.draw(graphics);
            }
            HudBox box = element.hasPlace() ? element.box(this.screen()) : null;
            if (box != null && element != active) {
                UiTheme.frame(graphics, box, hidden ? UiTheme.Frame.HIDDEN : UiTheme.Frame.PLAIN);
            }
        }
        // Over every frame, and under the name of the active element.
        for (Row row : this.rows) {
            this.drawLookNames(graphics, row.element(), row.element() == active);
        }
        // The active one last, so its frame and its name lie over the others.
        HudBox box = active == null || !active.hasPlace() ? null : active.box(this.screen());
        if (box != null) {
            UiTheme.frame(graphics, box, UiTheme.Frame.ACTIVE);
            if (this.lookStrip(active) != null) {
                // Its name stands beside the arrows already.
                return;
            }
            Component name = active.name();
            int width = this.font.width(name) + 6;
            int x = HudSpots.onScreen(box.x() - 2, this.width, width);
            // Above the element where there is room, otherwise below it.
            int y = box.y() >= 15 ? box.y() - 15 : HudSpots.onScreen(box.y() + box.height() + 3, this.height, 12);
            graphics.fill(x, y, x + width, y + 12, UiTheme.WINDOW);
            graphics.drawString(this.font, name, x + 3, y + 2, UiTheme.GOLD, false);
        }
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
        graphics.drawString(this.font, this.fitted(Component.translatable("ui.epicfight_sorcery.arrange.help"), headerWidth),
            list.textX(), list.y() + 17, UiTheme.TEXT_DIM, false);
        if (this.folded) {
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
        if (this.calmTicksLeft > 0) {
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
                this.draggingList = true;
                this.before = null;
                this.grabX = mouseX - this.layout.x();
                this.grabY = mouseY - this.layout.y();
            }
            return true;
        }
        UiElement element = this.elementAt(mouseX, mouseY);
        if (element == null) {
            this.picked = null;
            return false;
        }
        // The mouse is free here too, so the buttons on a window's title bar work as on F8.
        WindowFrame window = HudPositions.isHidden(element.id()) ? null : element.window(this.screen());
        WindowButton pressed = window == null ? null : window.buttonAt(mouseX, mouseY);
        if (pressed != null) {
            element.press(pressed, this.screen());
            return true;
        }
        HudBox box = element.box(this.screen());
        this.dragging = element.id();
        this.moving = false;
        this.pressX = mouseX;
        this.pressY = mouseY;
        this.grabX = mouseX - box.x();
        this.grabY = mouseY - box.y();
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        int left = (int) Math.round(mouseX - this.grabX);
        int top = (int) Math.round(mouseY - this.grabY);
        if (button == 0 && this.draggingList) {
            this.listX = left;
            this.listY = top;
            this.placeButtons();
            // What is kept is a place on the screen, so the list follows at once when the mouse comes back.
            this.listX = this.layout.x();
            this.listY = this.layout.y();
            return true;
        }
        if (button == 0 && this.dragging != null) {
            // A click with a small shake must not count as moved: a moved element no longer
            // follows its usual place, such as the edge of the hotbar.
            this.moving |= Math.abs(mouseX - this.pressX) >= DRAG_START || Math.abs(mouseY - this.pressY) >= DRAG_START;
            if (!this.moving) {
                return true;
            }
            for (Row row : this.rows) {
                if (row.element().id().equals(this.dragging)) {
                    row.element().moveTo(left, top, this.screen());
                }
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.draggingList = false;
            if (this.dragging != null) {
                if (this.moving) {
                    for (Row row : this.rows) {
                        if (row.element().id().equals(this.dragging)) {
                            this.stepAsideFor(row.element());
                        }
                    }
                }
                this.dragging = null;
                // Written at once, not only when the screen closes: a game window closed with
                // this screen open must not lose the place.
                HudPositions.save();
            }
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /**
     * Moves the list out of the way when it lies on the element or on its arrows: above them where
     * the open list has room, otherwise it folds up beside them.
     */
    private void stepAsideFor(UiElement element) {
        if (!this.covers(element)) {
            return;
        }
        if (this.before == null) {
            this.before = new ListPlace(this.folded, this.listX, this.listY);
        }
        HudBox taken = this.withArrows(element);
        int above = taken.y() - ArrangeLayout.PAD - this.layout.height();
        // Without the calm time: the mouse is on the element or on its arrows, and the next press belongs to them.
        this.listX = this.layout.x();
        if (above >= 0) {
            this.listY = above;
        } else {
            this.folded = true;
            this.placeButtons();
            if (this.covers(element)) {
                this.listY = ArrangeLayout.titleBeside(taken, this.height);
            }
        }
        this.placeButtons();
    }

    /**
     * Puts the list back where the player had it, if it stepped aside, and has it step aside
     * again only if the arrows of a look still need it: they are the only way to another look.
     */
    private void comeBack() {
        int oldY = this.layout.y();
        boolean wasFolded = this.folded;
        if (this.before != null) {
            this.folded = this.before.folded();
            this.listX = this.before.x();
            this.listY = this.before.y();
            this.before = null;
            this.placeButtons();
        }
        for (Row row : this.rows) {
            if (row.element().hasLooks() && !HudPositions.isHidden(row.element().id())) {
                this.stepAsideFor(row.element());
            }
        }
        if (this.layout.y() != oldY || this.folded != wasFolded) {
            this.calmTicksLeft = CALM_TICKS;
        }
    }

    private boolean covers(UiElement element) {
        HudBox taken = this.withArrows(element);
        return taken != null && this.layout.covers(taken);
    }

    /** What an element takes of the screen: itself, and its two arrows when it has looks. Null when nothing is drawn of it. */
    private HudBox withArrows(UiElement element) {
        HudBox box = element.box(this.screen());
        return box == null || !element.hasLooks() ? box : box.around(this.stripBeside(element).arrows());
    }

    /**
     * The mouse wheel over the list moves through its rows; over an element it changes the
     * element's size: away from the player for larger, toward them for smaller.
     */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        // While something is being dragged nothing changes under it: the hold was taken at this size.
        if (this.dragging != null || this.draggingList) {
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
        } else if (!element.isMinimized()) {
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
        // From here straight to the free mouse for the windows of the test UI.
        if (UiKeys.WINDOWS.matches(keyCode, scanCode) && !WindowsScreen.windows().isEmpty()) {
            this.minecraft.setScreen(new WindowsScreen());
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
            if (listed.stream().noneMatch(element -> element.id().equals(this.dragging))) {
                // The part being dragged is gone. Any other drag goes on.
                this.dragging = null;
                HudPositions.save();
            }
            this.rebuildWidgets();
        }
    }

    /** Runs when the screen closes, by "Done", by Escape, or because another screen replaced it. */
    @Override
    public void removed() {
        this.dragging = null;
        HudPositions.save();
        super.removed();
    }

    /** The game goes on behind this screen, so what the elements show keeps changing. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
