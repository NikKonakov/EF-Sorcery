package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.PathAura;
import com.sorcery.epicfightsorcery.client.book.backdrop.PathBackdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.StyleBackdrop;
import com.sorcery.epicfightsorcery.client.charge.ChargeKey;
import com.sorcery.epicfightsorcery.client.ui.UiButton;
import com.sorcery.epicfightsorcery.combat.fist.StyleChoiceRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.progress.book.BookRules;
import com.sorcery.epicfightsorcery.progress.book.BookState;
import com.sorcery.epicfightsorcery.progress.book.BookStep;
import com.sorcery.epicfightsorcery.progress.book.BookText;
import com.sorcery.epicfightsorcery.progress.book.EnergyPage;
import com.sorcery.epicfightsorcery.progress.book.StepNode;
import com.sorcery.epicfightsorcery.progress.book.StylePage;
import com.sorcery.epicfightsorcery.progress.book.StyleProgress.SpecialGoal;
import com.sorcery.epicfightsorcery.progress.book.network.BookOpenedPayload;
import com.sorcery.epicfightsorcery.progress.book.network.ChoosePathPayload;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Sorcery book: the mod's own screen with the tabs Path, CE, Style
 * and Trials (design doc section 11). It is a plain Minecraft screen, so an
 * Epic Fight update cannot break it.
 * <p>
 * The screen only draws {@link ClientBookState}. The one thing it can ask
 * for is the path choice, and the server decides that. The choice of a
 * fighting style has a window of its own, {@link StyleChoiceScreen}.
 * <p>
 * Buttons (tabs, cards, confirm) are widgets, created in {@link #init()}.
 * Everything else is painted in {@link #renderBackground}, which Minecraft
 * calls before it draws the widgets.
 */
public class SorceryBookScreen extends Screen {

    // --- Layout, in GUI pixels. With its tabs the page is 300 x 220, and the window's frame is 10 wide:
    // --- together Minecraft's smallest GUI of 320 x 240, so the book works at every GUI scale.
    private static final int PANEL_WIDTH = Backdrop.WIDTH;
    private static final int PANEL_HEIGHT = Backdrop.HEIGHT;
    private static final int MARGIN = 10;
    private static final int CONTENT_WIDTH = PANEL_WIDTH - 2 * MARGIN;
    private static final int TITLE_Y = 8;
    /** The small book at the right end of the title. */
    static final int BOOK_ICON_X = PANEL_WIDTH - MARGIN - BookIcon.SIZE;
    static final int BOOK_ICON_Y = 3;
    /** Where a tab's own content starts, below the title and its rule. */
    private static final int BODY_Y = 26;

    private static final int CARD_GAP = 6;
    private static final int CARD_WIDTH = (CONTENT_WIDTH - 2 * CARD_GAP) / 3;
    private static final int CARD_HEIGHT = 114;
    /** The awakening: the time to look at the page first, and when the Human card begins to close. In milliseconds. */
    private static final int AWAKENING_WAITS = 350;
    private static final int OTHER_CARD_CLOSES = 800;
    private static final int CONFIRM_WIDTH = 170;

    /** How far the diagram of the Style page reaches from its first step. */
    static final int SPIRAL_X = 112;
    static final int SPIRAL_Y = 60;

    /** Where the Style page's buttons end on the right, and their top. */
    private static final int STYLE_VIEWS_RIGHT = BOOK_ICON_X - 7;
    private static final int STYLE_VIEWS_Y = 5;
    /** The hint of the button that changes the style, with two lines of text, ends above it. */
    private static final int CHANGE_HINT_ROOM = 42;
    /** The top of the plate with the kills. */
    private static final int STYLE_PLATE_Y = 30;
    /** The line at the foot of the Style page while a step calls. */
    private static final int STYLE_NOTE_Y = MovesView.BOTTOM + 4;

    /** The tab that was open last time, so the book reopens where the player left it. */
    private static BookTab lastTab = BookTab.PATH;

    /** What the Style page can show. */
    private enum StyleView {
        /** The diagram of the steps. */
        STEPS,
        /** The guide to the moves. */
        MOVES,
        /** The four styles side by side. */
        STYLES;

        Component title() {
            return Component.translatable("book.epicfight_sorcery.style.view." + this.name().toLowerCase(Locale.ROOT));
        }
    }

    /** What the Style page showed last. Kept like the tab. */
    private static StyleView lastStyleView = StyleView.STEPS;

    /** The chain on the button that changes the style. Kept like the tab, so that it moves when the player looks at it. */
    private static final StylesLock STYLES_LOCK = new StylesLock();

    private BookTab tab = lastTab;
    /** The snapshot the widgets were built from. A newer one triggers a rebuild. */
    private BookState shown = BookState.EMPTY;
    /** The card the player clicked but has not confirmed yet, or null. */
    private SorceryPath selected;
    /** When the choice was made on this open book, or null. A book opened later shows its cards closed already. */
    private Long choiceMadeAt;
    /** When the book began to show that the player has awakened, or null. Only an open book, or the first one after it, does. */
    private Long awakeningAt;
    /** Set when the widgets must be rebuilt; done in {@link #tick()}, never in the middle of a click. */
    private boolean needsRebuild;
    /** The diagram of the Style page; null on the other tabs and for a Human. */
    private StepDiagramView diagram;
    /** The Cursed Energy page; null on the other tabs and for a Human. */
    private EnergyView energy;
    /** The guide to the moves; null while the Style page shows its steps, on the other tabs and for a Human. */
    private MovesView moves;
    /** Kept while the page is made anew. */
    private final FocusShown focusShown = new FocusShown();
    /** Read once for this book, and not again with every new page. */
    @Nullable
    private Optional<FontLetters> letters;
    /** The funnel on that page and its window with the orders; null while the page shows something else. */
    private MoveOrderMenu orders;
    /** The kills with each special the next step still asks for, beside the steps; null while it asks for none. */
    private KillsLeftView killsLeft;
    /** The burned palm on the step that calls the player to choose a style, or null. */
    private BrandButton brand;
    /** The four styles side by side; null while the page shows something else. */
    private StylesView styles;
    /** The button that opens the choice of a style later on, or null. */
    private StyleViewButton changeButton;
    /** The tree of the Trials page, for a Human; null on the other tabs. */
    private TrialsView trials;
    /** What stands on that page once he is a Sorcerer: the skill tree. */
    private TreeView tree;
    /** The tab the widgets and the diagram were made for. A click changes the tab at once and these at the next tick. */
    private BookTab widgetsTab;
    /** The black lightning of the Style page. */
    private CrackView cracks = new CrackView(false);

    private int left;
    private int top;

    public SorceryBookScreen() {
        super(Component.translatable("book.epicfight_sorcery.title"));
    }

    /** Opens the book and tells the server, which then hides the "!" icon. */
    public static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        SorceryBookScreen screen = new SorceryBookScreen();
        BookState state = ClientBookState.get();
        if (state.awakeningUnseen() && state.isSorcerer()) {
            screen.showAwakening();
        }
        showStepsIfTheyCall(state);
        PacketDistributor.sendToServer(new BookOpenedPayload());
        minecraft.setScreen(screen);
    }

    /** The step that calls the player stands among the steps, so the Style page opens on them then. */
    private static void showStepsIfTheyCall(BookState state) {
        if (state.styleCalls()) {
            lastStyleView = StyleView.STEPS;
        }
    }

    /** The player left the world: the next one's chain has nothing to do with this one's. */
    static void forgetWorld() {
        STYLES_LOCK.forget();
    }

    /** Why {@link #openToSeeCracks} would show nothing now, or null when it would. */
    public static String whyNoCracks() {
        if (!ClientBookState.get().isSorcerer()) {
            return "Only a Sorcerer has steps on the Style page. Type /sorcery path sorcerer first.";
        }
        return CrackView.allowed() ? null
            : "The black lightning is switched off: by hints.enabled in the config, or by Minecraft's Hide Lightning Flashes.";
    }

    /** Opens the Style page with one black lightning after the other, for a tester. */
    public static void openToSeeCracks() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        lastTab = BookTab.STYLE;
        lastStyleView = StyleView.STEPS; // the lightning strikes at the steps
        SorceryBookScreen screen = new SorceryBookScreen();
        screen.cracks = new CrackView(true);
        minecraft.setScreen(screen); // the server is not told: what is new in the book stays new for the player
    }

    /** Opens the Path page and shows there how the path changes from Human to Sorcerer. */
    void showAwakening() {
        this.tab = BookTab.PATH;
        lastTab = BookTab.PATH;
        this.awakeningAt = Util.getMillis() + AWAKENING_WAITS;
    }

    @Override
    protected void init() {
        this.shown = ClientBookState.get();
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = (this.height - PANEL_HEIGHT - BookTabButton.HEIGHT) / 2 + BookTabButton.HEIGHT;

        for (BookTab bookTab : BookTab.values()) {
            this.addRenderableWidget(new BookTabButton(this.left + BookTabButton.leftOf(bookTab), this.top + BookTabButton.TOP,
                    bookTab, this.shown.isSorcerer(), this.tab, this.look(), () -> this.selectTab(bookTab)));
        }

        if (this.tab == BookTab.PATH) {
            this.initPathTab();
        }
        boolean stylePage = this.tab == BookTab.STYLE && this.shown.isSorcerer();
        this.brand = null;
        this.styles = null;
        this.changeButton = null;
        boolean ordersOpen = this.orders != null && this.orders.isOpen();
        this.orders = null;
        if (stylePage) {
            this.initStyleTab(ordersOpen);
        }
        this.moves = stylePage && lastStyleView == StyleView.MOVES
                ? new MovesView(this.font, this.look().accent(), this.shown.fightingStyle(), MoveOrderMenu.order(), this.focusShown, this.letters(),
                    this.shown.styleStep(), this.left, this.top) : null;
        if (this.moves == null) {
            this.focusShown.stop();
        } else {
            this.focusShown.isBack(SorceryConfig.ENERGY.keyToggle.get());
        }
        this.diagram = this.shown.isSorcerer() && this.moves == null && this.styles == null ? this.createDiagram() : null;
        this.energy = this.tab == BookTab.CE && this.shown.isSorcerer()
                ? new EnergyView(this.font, this.look().accent(), EnergyPage.nodes(this.shown.ceSteps()), this.left, this.top) : null;
        List<SpecialGoal> asked = this.shown.style().specials();
        this.killsLeft = stylePage && lastStyleView == StyleView.STEPS && !asked.isEmpty()
                ? new KillsLeftView(this.font, this.look().accent(), this.shown.fightingStyle(), asked, this.left + MARGIN, this.top + STYLE_PLATE_Y) : null;
        if (stylePage && this.diagram != null && this.shown.styleCalls()) {
            int step = StyleChoiceRules.FROM.place();
            this.brand = new BrandButton(this.diagram.xFrom(0)[step], this.diagram.yFrom(0)[step],
                    Component.translatable("book.epicfight_sorcery.styles.title"), this::chooseStyle);
            this.addRenderableWidget(this.brand);
        }
        this.trials = this.tab == BookTab.FEATS && !this.shown.isSorcerer()
                ? new TrialsView(this.font, this.look().accent(), this.shown, this.left, this.top) : null;
        this.tree = this.tab == BookTab.FEATS && this.shown.isSorcerer()
                ? new TreeView(this.font, this.look().accent(), this.minecraft.player, this.left, this.top) : null;
        if (this.tree != null) {
            this.tree.buttons().forEach(this::addRenderableWidget);
        }
        this.widgetsTab = this.tab;
    }

    private void initPathTab() {
        boolean canChoose = BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen());
        if (!canChoose) {
            this.selected = null;
        }

        for (SorceryPath path : SorceryPath.values()) {
            PathCardButton card = new PathCardButton(this.cardX(path), this.top + BODY_Y, CARD_WIDTH, CARD_HEIGHT,
                    path, this.markFor(path, canChoose), () -> this.chainOn(path), () -> this.selectCard(path));
            // An inactive widget ignores clicks: locked cards, and every card once the choice is made.
            card.active = canChoose && path.playable();
            this.addRenderableWidget(card);
        }

        if (canChoose && this.selected != null) {
            Component label = Component.translatable("book.epicfight_sorcery.path.confirm",
                    Component.translatable(BookText.nameKey(this.selected)));
            UiButton confirm = UiButton.text(CONFIRM_WIDTH, () -> label, () -> true, this::confirmChoice);
            confirm.setPosition(this.left + (PANEL_WIDTH - CONFIRM_WIDTH) / 2,
                    this.top + PANEL_HEIGHT - MARGIN - UiButton.SIZE);
            this.addRenderableWidget(confirm);
        }
    }

    /** Left of the small book: the buttons that switch between the steps, the moves and the four styles. */
    private void initStyleTab(boolean ordersOpen) {
        int x = this.left + STYLE_VIEWS_RIGHT;
        for (StyleView view : StyleView.values()) {
            x -= StyleViewButton.widthOf(this.font, view.title());
        }
        for (StyleView view : StyleView.values()) {
            this.addRenderableWidget(new StyleViewButton(this.font, x, this.top + STYLE_VIEWS_Y, view.title(), lastStyleView == view,
                    this.look().accent(), () -> this.show(view)));
            x += StyleViewButton.widthOf(this.font, view.title());
        }
        if (!this.shown.style().chosen()) {
            STYLES_LOCK.isAbsent();
        }
        switch (lastStyleView) {
            case STEPS -> {
            }
            case MOVES -> this.initOrders(ordersOpen);
            case STYLES -> this.initStyles();
        }
    }

    /** The funnel over the right end of the moves. */
    private void initOrders(boolean open) {
        MoveOrderMenu menu = new MoveOrderMenu(this.font, this.look().accent(), this.left + MovesView.LEFT + MovesView.WIDTH + 2,
                this.top + MovesView.TOP - 4, open, () -> this.needsRebuild = true);
        this.orders = menu;
        this.addRenderableOnly((graphics, mouseX, mouseY, partialTick) -> menu.drawWindow(graphics));
        menu.buttons().forEach(this::addRenderableWidget);
    }

    /** The triangle, and under its plate the button to the choice, once there is one. */
    private void initStyles() {
        this.styles = new StylesView(this.font, this.shown.fightingStyle(), StyleLook.of(this.shown) != StyleLook.UNCHOSEN, this.left, this.top);
        this.styles.medals().forEach(this::addRenderableWidget);
        this.addRenderableOnly((graphics, mouseX, mouseY, partialTick) -> this.styles.drawOver(graphics));
        boolean chosen = this.shown.style().chosen();
        if (!chosen && !this.shown.styleCalls()) {
            return;
        }
        Component name = Component.translatable("book.epicfight_sorcery.styles." + (chosen ? "change" : "choose"));
        int x = this.left + StylesView.PLATE_X + (StylePanel.WIDTH - StyleViewButton.widthOf(this.font, name)) / 2;
        int y = this.top + StylesView.UNDER_PLATE_Y;
        if (chosen) {
            this.changeButton = new StyleViewButton(this.font, x, y, name, false, this.look().accent(),
                    () -> STYLES_LOCK.motion(stylesClosed(), Util.getMillis()), this::chooseStyle);
            this.changeButton.active = !stylesClosed();
            this.addRenderableWidget(this.changeButton);
        } else {
            this.addRenderableWidget(new StyleViewButton(this.font, x, y, name, false, this.look().accent(), this::chooseStyle));
        }
    }

    /** The colour of the open page and its frame. The Style page has the one of the player's style. */
    private PageLook look() {
        return this.tab == BookTab.STYLE ? StyleLook.of(this.shown).page() : this.tab.look();
    }

    /** True while the player does not carry what a change of the style uses up. */
    private static boolean stylesClosed() {
        StyleChoiceRules.Situation now = ClientStyleChoice.now();
        return !StyleChoiceRules.canPay(now.relics(), now.price());
    }

    private void chooseStyle() {
        Minecraft.getInstance().setScreen(new StyleChoiceScreen(this.shown.fightingStyle()));
    }

    private void show(StyleView view) {
        lastStyleView = view;
        this.needsRebuild = true;
    }

    private PathCardButton.Mark markFor(SorceryPath path, boolean canChoose) {
        if (!path.playable()) {
            return PathCardButton.Mark.CLOSED;
        }
        if (!canChoose) {
            return path == this.shown.path() ? PathCardButton.Mark.CURRENT : PathCardButton.Mark.CLOSED;
        }
        return path == this.selected ? PathCardButton.Mark.SELECTED : PathCardButton.Mark.NONE;
    }

    /** The chain on a path's card at this moment, or null when there is none. */
    private ChainMotion chainOn(SorceryPath path) {
        long now = Util.getMillis();
        if (!path.playable()) {
            // Not in this version, so it was always closed.
            return ChainMotion.at(path.ordinal(), ChainMotion.LONG_AGO, now);
        }
        if (BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen())) {
            return null;
        }
        if (path == this.shown.path()) {
            // A Human who had chosen to stay one had this card closed. It breaks open once.
            boolean breaks = this.awakeningAt != null && this.shown.pathChosen()
                    && now - this.awakeningAt < ChainMotion.BROKEN;
            return breaks ? ChainMotion.breaking(now - this.awakeningAt) : null;
        }
        if (this.awakeningAt != null) {
            long since = now - this.awakeningAt - (this.shown.pathChosen() ? OTHER_CARD_CLOSES : 0);
            return since < 0 ? null : ChainMotion.at(path.ordinal(), since, now);
        }
        return ChainMotion.at(path.ordinal(),
                this.choiceMadeAt == null ? ChainMotion.LONG_AGO : now - this.choiceMadeAt, now);
    }

    /**
     * How long the light of the player's path has been on, in milliseconds, or a number below zero
     * while it is still dark. It goes on with the choice, or when the chain on its card breaks.
     */
    private long sincePathLit() {
        if (this.awakeningAt != null) {
            return Util.getMillis() - this.awakeningAt - (this.shown.pathChosen() ? ChainMotion.SPRINGS_OPEN : 0);
        }
        return this.choiceMadeAt == null ? Long.MAX_VALUE : Util.getMillis() - this.choiceMadeAt;
    }

    /** True on the Path page once the player's path is decided, and not before the chain on its card has broken. */
    private boolean pathIsLit() {
        // The cards come one tick after a click on the tab. Until then there is nothing to light.
        return this.tab == BookTab.PATH && this.widgetsTab == BookTab.PATH && this.sincePathLit() >= 0
                && !BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen());
    }

    private int cardX(SorceryPath path) {
        return this.left + MARGIN + path.ordinal() * (CARD_WIDTH + CARD_GAP);
    }

    private void selectTab(BookTab newTab) {
        this.tab = newTab;
        lastTab = newTab;
        showStepsIfTheyCall(this.shown);
        this.selected = null;
        this.needsRebuild = true;
        if (newTab == BookTab.FEATS) {
            TrialsView.showLight(this.shown);
        }
    }

    private void selectCard(SorceryPath path) {
        this.selected = path;
        this.needsRebuild = true;
    }

    private void confirmChoice() {
        if (this.selected != null) {
            // Only a request: the server checks it. If it agrees, the player data changes and the
            // client gets the new state on the next tick.
            PacketDistributor.sendToServer(new ChoosePathPayload(this.selected));
            this.selected = null;
            this.needsRebuild = true;
        }
    }

    private Optional<FontLetters> letters() {
        if (this.letters == null) {
            this.letters = BurningName.letters(this.minecraft.getResourceManager());
        }
        return this.letters;
    }

    @Override
    public void tick() {
        super.tick();
        this.focusShown.tick();
        // A new snapshot is a new object, so comparing references is enough to notice it.
        BookState latest = ClientBookState.get();
        if (latest != this.shown && (latest.hasNew() || latest.awakeningUnseen())) {
            // Progress arrived while the book is open. The player is looking at it, so tell the
            // server again that the book was seen; otherwise the "!" icon would show on closing.
            // This cannot repeat forever: the server's answer has the flag cleared.
            PacketDistributor.sendToServer(new BookOpenedPayload());
        }
        if (latest.awakeningUnseen() && !this.shown.awakeningUnseen() && latest.isSorcerer()) {
            // The player has awakened with the book open. A choice made in the book does not come here:
            // the server marks it as seen at once.
            this.showAwakening();
            this.needsRebuild = true;
        }
        if (this.tab == BookTab.PATH && latest.pathChosen()
                && BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen())) {
            // The server has just agreed to the choice, and the player is looking: the other card closes now.
            this.choiceMadeAt = Util.getMillis();
        }
        if (this.changeButton != null) {
            // A relic can be picked up while the book is open.
            this.changeButton.active = !stylesClosed();
        }
        if (this.needsRebuild || latest != this.shown) {
            this.needsRebuild = false;
            this.rebuildWidgets(); // removes all widgets and runs init() again
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // The key that opens the book also closes it. Escape is handled by Screen itself.
        if (BookKeys.OPEN_BOOK.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        if (keyCode == InputConstants.KEY_ESCAPE && this.ordersAreOpen()) {
            this.orders.close();
            return true;
        }
        if (this.moves != null && ChargeKey.CHARGE.matches(keyCode, scanCode)) {
            this.focusShown.press(SorceryConfig.ENERGY.keyToggle.get());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (ChargeKey.CHARGE.matches(keyCode, scanCode)) {
            this.focusShown.letGo(SorceryConfig.ENERGY.keyToggle.get());
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    /** The energy key is a mouse button as a rule. */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (ChargeKey.CHARGE.matchesMouse(button)) {
            this.focusShown.letGo(SorceryConfig.ENERGY.keyToggle.get());
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** A click beside the window with the orders closes it, and still does what it does there. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.ordersAreOpen() && !this.orders.holds(mouseX, mouseY)) {
            this.orders.close();
        }
        if (this.moves != null && ChargeKey.CHARGE.matchesMouse(button)) {
            this.focusShown.press(SorceryConfig.ENERGY.keyToggle.get());
            return true;
        }
        if (this.tree != null && this.widgetsTab == this.tab && this.tree.click(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean ordersAreOpen() {
        return this.orders != null && this.orders.isOpen();
    }

    /** False keeps a single-player world running while the book is open. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick); // the usual blur and dimming

        // From the back to the front: flames and sparks, the page, the dark ground of its title, the frame.
        BookWindow window = this.look().window();
        window.drawBehind(graphics, this.left, this.top);
        this.drawBackdrop(graphics);
        graphics.fill(this.left, this.top, this.left + PANEL_WIDTH, this.top + TITLE_Y + 12, BookColors.PLATE);
        window.drawFrame(graphics, this.left, this.top);
        GhostTab.draw(graphics, this.left + GhostTab.left(),
                this.top - BookTabButton.HEIGHT, Util.getMillis(), GhostTab.calm());
        // Behind every text and every step, and in front of the dark ground of the title.
        boolean stylePage = this.tab == BookTab.STYLE && this.widgetsTab == BookTab.STYLE;
        this.cracks.update(stylePage ? this.diagram : null, window, this.left, this.top);
        this.cracks.drawBehindTexts(graphics, this.left, this.top);

        graphics.drawString(this.font, this.tabTitle(), this.left + MARGIN, this.top + TITLE_Y, BookColors.GOLD, false);
        BookIcon.draw(graphics, this.left + BOOK_ICON_X, this.top + BOOK_ICON_Y);

        switch (this.tab) {
            case PATH -> this.drawPathTab(graphics);
            case CE -> this.drawCeTab(graphics, mouseX, mouseY);
            case STYLE -> this.drawStyleTab(graphics, mouseX, mouseY);
            case FEATS -> {
                if (this.trials != null && this.widgetsTab == this.tab) {
                    this.trials.draw(graphics, mouseX, mouseY);
                }
                if (this.tree != null && this.widgetsTab == this.tab) {
                    this.tree.draw(graphics, mouseX, mouseY);
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick); // the background with the page, then the buttons
        if (this.shown.styleCalls() && this.tab != BookTab.STYLE) {
            // Something waits on the Style page: the same "!" as on the HUD.
            BookHudIcon.drawBadge(graphics, this.left + BookTabButton.leftOf(BookTab.STYLE) + 6, this.top + BookTabButton.TOP + 4);
        }
        this.cracks.drawOverTabs(graphics, this.left, this.top);
        if (this.pathIsLit() && this.sincePathLit() < PathAura.BURST_LASTS) {
            SorceryPath path = this.shown.path();
            graphics.drawManaged(() -> PathAura.drawBurst(graphics::fill, this.cardX(path), this.top + BODY_Y, CARD_WIDTH,
                    CARD_HEIGHT, BookColors.of(path) & 0xFFFFFF, this.sincePathLit() / (double) PathAura.BURST_LASTS));
        }
        if (this.widgetsTab == this.tab) {
            if (this.brand != null && this.brand.isHovered()) {
                this.brandHint().draw(graphics, mouseX, mouseY, this.width, this.height);
            } else if (this.changeButton != null && this.changeButton.isHovered()) {
                // Above the button: the padlock under it has to stay in sight.
                this.changeHint().drawAt(graphics, this.left + StylesView.PLATE_X, this.changeButton.getY() - CHANGE_HINT_ROOM, this.width, this.height);
            } else if (this.diagram != null) {
                this.diagram.drawHint(graphics, mouseX, mouseY, this.width, this.height);
            } else if (this.energy != null) {
                this.energy.drawHint(graphics, mouseX, mouseY, this.width, this.height);
            }
            if (this.killsLeft != null) {
                this.killsLeft.drawHint(graphics, mouseX, mouseY, this.width, this.height);
            }
            if (this.trials != null) {
                this.trials.drawHint(graphics, mouseX, mouseY, this.width, this.height);
            }
            if (this.tree != null) {
                this.tree.drawHint(graphics, mouseX, mouseY, this.width, this.height);
            }
            if (this.moves != null && !this.ordersAreOpen()) {
                this.moves.drawHint(graphics, mouseX, mouseY, this.width, this.height);
            }
        }
    }

    /** The hint of the step that calls: what it is, as always, and what a click does. */
    private HintBox brandHint() {
        BookStep step = StylePage.LADDER.get(StyleChoiceRules.FROM.place());
        return new HintBox(this.font, this.look().accent())
                .add(Component.translatable(step.nameKey()), BookColors.GREEN, 0)
                .tell(Component.translatable(step.descriptionKey()), HintBox.GAP)
                .add(Component.translatable("book.epicfight_sorcery.styles.click"), BookColors.GOLD, HintBox.GAP);
    }

    private HintBox changeHint() {
        Component price = StyleChoiceScreen.price(ClientStyleChoice.now());
        return new HintBox(this.font, this.look().accent())
                .add(Component.translatable("book.epicfight_sorcery.styles.title.change"), BookColors.GOLD, 0)
                .add(Component.translatable(stylesClosed()
                        ? "book.epicfight_sorcery.styles.closed" : "book.epicfight_sorcery.styles.cost", price), BookColors.TEXT, HintBox.GAP);
    }

    /** The moving picture of the open page. Collected first, then sent to the graphics card in one go. */
    private void drawBackdrop(GuiGraphics graphics) {
        graphics.pose().pushPose();
        graphics.pose().translate(this.left, this.top, 0.0F);
        graphics.drawManaged(() -> {
            if (this.tab == BookTab.STYLE) {
                StyleBackdrop.GALAXY.draw(graphics::fill, Util.getMillis(), StyleLook.of(this.shown).trail());
            } else {
                this.tab.backdrop().draw(graphics::fill, Util.getMillis());
            }
            if (this.pathIsLit()) {
                PathBackdrop.lightRoad(graphics::fill, this.shown.path().ordinal(), Util.getMillis());
            }
        });
        graphics.pose().popPose();
    }

    private Component tabTitle() {
        Component title = Component.translatable(this.tab.titleKey());
        if (this.tab == BookTab.STYLE && this.shown.isSorcerer()) {
            // "Powerhouse": the buttons beside it say what the page shows. A Human has no style to name.
            return Component.translatable(BookText.nameKey(this.shown.fightingStyle()));
        }
        if (this.trials != null && this.widgetsTab == this.tab) {
            return this.trials.title(title);
        }
        if (this.tree != null && this.widgetsTab == this.tab) {
            return this.tree.title();
        }
        return title;
    }

    // ------------------------------------------------------------------ Path tab

    private void drawPathTab(GuiGraphics graphics) {
        // The cards and the confirm button are widgets; the light of the chosen path and the line under the
        // cards are painted here, behind them.
        if (this.pathIsLit()) {
            SorceryPath path = this.shown.path();
            graphics.drawManaged(() -> PathAura.draw(graphics::fill, this.cardX(path), this.top + BODY_Y, CARD_WIDTH, CARD_HEIGHT,
                    BookColors.of(path) & 0xFFFFFF, path == SorceryPath.SORCERER,
                    Math.min(1.0, this.sincePathLit() / (double) PathAura.BURST_LASTS), Util.getMillis()));
        }

        if (BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen())) {
            Component hint = Component.translatable("book.epicfight_sorcery.path.hint");
            this.plate(graphics, this.left + MARGIN, this.top + BODY_Y + CARD_HEIGHT + 6, this.font.width(hint), 1);
            graphics.drawString(this.font, hint, this.left + MARGIN, this.top + BODY_Y + CARD_HEIGHT + 6, BookColors.TEXT_DIM, false);
        }
    }

    // ------------------------------------------------------------------ CE tab

    private void drawCeTab(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!this.shown.isSorcerer()) {
            this.drawSorcererOnly(graphics);
            return;
        }
        // After a click on the tab, init() makes the page at the next tick. Until then there is none.
        if (this.energy != null) {
            this.energy.draw(graphics, mouseX, mouseY);
        }
    }

    // ------------------------------------------------------------------ Diagrams

    /** The diagram of the open tab, or null when the tab has none. */
    private StepDiagramView createDiagram() {
        return switch (this.tab) {
            case STYLE -> {
                List<StepNode> nodes = StylePage.nodes(this.shown.style());
                yield new StepDiagramView(this.font, this.look().accent(), nodes, SpiralTree.place(StepNode.parents(nodes),
                        this.left + StyleBackdrop.CENTER_X, this.top + StyleBackdrop.CENTER_Y, SPIRAL_X, SPIRAL_Y));
            }
            case PATH, CE, FEATS -> null;
        };
    }

    private void drawDiagram(GuiGraphics graphics, int mouseX, int mouseY) {
        // After a click on another tab, init() makes its diagram at the next tick. Until then there is none.
        if (this.diagram != null && this.widgetsTab == this.tab) {
            this.diagram.draw(graphics, mouseX, mouseY);
        }
    }

    // ------------------------------------------------------------------ Style tab

    private void drawStyleTab(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!this.shown.isSorcerer()) {
            this.drawSorcererOnly(graphics);
            return;
        }
        if (this.showsMoves()) {
            this.moves.draw(graphics);
        } else if (this.styles != null && this.widgetsTab == this.tab) {
            this.drawStyles(graphics);
            return;
        } else {
            if (this.brand != null) {
                this.brand.drawCircles(graphics);
            }
            this.drawDiagram(graphics, mouseX, mouseY);
            if (this.killsLeft != null) {
                this.killsLeft.draw(graphics);
            }
            if (this.brand != null) {
                this.drawCall(graphics);
            }
        }
    }

    /** What lies under the medals. Before Rhythm the place of the button says when the choice comes. */
    private void drawStyles(GuiGraphics graphics) {
        this.styles.draw(graphics);
        if (!this.shown.style().chosen() && !this.shown.styleCalls()) {
            Component from = Component.translatable("book.epicfight_sorcery.style_step." + StyleChoiceRules.FROM.id());
            Component later = Component.translatable("book.epicfight_sorcery.styles.later", from);
            graphics.drawString(this.font, later, this.left + StylesView.PLATE_X + (StylePanel.WIDTH - this.font.width(later)) / 2,
                    this.top + StylesView.UNDER_PLATE_Y + 3, BookColors.TEXT_DIM, false);
        }
    }

    /** The line at the foot of the Style page while the step Rhythm calls the player to choose a style. */
    private void drawCall(GuiGraphics graphics) {
        Component call = Component.translatable("book.epicfight_sorcery.styles.calls");
        int width = this.font.width(call);
        int x = this.left + (PANEL_WIDTH - width) / 2;
        this.plate(graphics, x, this.top + STYLE_NOTE_Y, width, 1);
        graphics.drawString(this.font, call, x, this.top + STYLE_NOTE_Y, BookColors.TEXT_DIM, false);
    }

    /** False for the one tick after a click on another tab, until init() has made that tab's page. */
    private boolean showsMoves() {
        return this.moves != null && this.widgetsTab == this.tab;
    }

    // ------------------------------------------------------------------ Shared helpers

    /** The message a Human sees on the CE and Style tabs. */
    private void drawSorcererOnly(GuiGraphics graphics) {
        // A Human who already used the cards cannot choose any more; only the relic is left.
        boolean canChoose = BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen());
        Component text = Component.translatable(canChoose
                ? "book.epicfight_sorcery.sorcerer_only" : "book.epicfight_sorcery.sorcerer_only.chosen");
        this.plate(graphics, this.left + MARGIN, this.top + BODY_Y + 4, CONTENT_WIDTH, this.linesOf(text, CONTENT_WIDTH, 4));
        this.drawWrapped(graphics, text,
                this.left + MARGIN, this.top + BODY_Y + 4, CONTENT_WIDTH, BookColors.TEXT_DIM, 4);
    }

    /** The dark ground behind {@code lines} lines of text at (x, y). */
    private void plate(GuiGraphics graphics, int x, int y, int width, int lines) {
        graphics.fill(x - 3, y - 3, x + width + 3, y + lines * this.font.lineHeight + 1, BookColors.PLATE);
    }

    /** How many lines {@link #drawWrapped} will draw. */
    private int linesOf(Component text, int width, int maxLines) {
        return Math.min(maxLines, this.font.split(text, width).size());
    }

    /**
     * Draws text wrapped to a width, at most {@code maxLines} lines.
     *
     * @return the y position just below the last line drawn
     */
    private int drawWrapped(GuiGraphics graphics, Component text, int x, int y, int width, int color, int maxLines) {
        List<FormattedCharSequence> lines = this.font.split(text, width);
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            graphics.drawString(this.font, lines.get(i), x, y, color, false);
            y += this.font.lineHeight;
        }
        return y;
    }
}
