package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.book.BookText;
import com.sorcery.epicfightsorcery.book.network.ChooseStylePayload;
import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.ui.HeldKey;
import com.sorcery.epicfightsorcery.client.ui.UiButton;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fist.StyleChoiceRules;
import com.sorcery.epicfightsorcery.fist.StyleChoiceRules.Answer;
import com.sorcery.epicfightsorcery.fist.StyleChoiceRules.Situation;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The window where a Sorcerer chooses the fighting style (the author's design of Dec 25): four
 * cards side by side, a button to confirm, and a question before anything happens. The step Rhythm
 * opens it for the first, free choice; the Styles button of the Style page opens it later, when the
 * player carries the Cursed Relic that a change uses up.
 * <p>
 * It is a screen of its own in the frame of the Style page, without the book's tabs. Closing it
 * leads back to the book. It decides nothing: it sends a wish, and the server answers with new
 * player data, or with nothing.
 */
final class StyleChoiceScreen extends Screen {

    private static final BookTab PAGE = BookTab.STYLE;
    private static final int WIDTH = Backdrop.WIDTH;
    private static final int HEIGHT = Backdrop.HEIGHT;
    private static final int TITLE_Y = 8;
    private static final int TITLE_GROUND = 20;
    private static final int BACK_Y = 5;

    private static final int GAP = 4;
    private static final int CARDS = FightingStyle.values().length;
    private static final int MARGIN = (WIDTH - CARDS * StyleCardButton.WIDTH - (CARDS - 1) * GAP) / 2;
    private static final int CARDS_Y = 25;
    private static final int FOOT_Y = 169;
    private static final int CONFIRM_WIDTH = 112;
    private static final int RELIC_SIZE = 16;
    private static final int RELIC_ROOM = RELIC_SIZE + 4;

    /** The question over the cards. */
    private static final int QUESTION_WIDTH = 216;
    private static final int QUESTION_HEIGHT = 92;
    private static final int QUESTION_X = (WIDTH - QUESTION_WIDTH) / 2;
    private static final int QUESTION_Y = 50;
    private static final int QUESTION_MARGIN = 8;
    private static final int QUESTION_TEXT_X = 50;
    private static final int ANSWER_WIDTH = 98;

    /** Behind the cards the galaxy is far away, and behind the question the cards are. */
    private static final int FAR = 0x90050409;
    private static final int FARTHER = 0xB4030206;

    private static final ResourceLocation RELIC = ResourceLocation.fromNamespaceAndPath(
            EpicFightSorcery.MOD_ID, "textures/item/cursed_relic_talisman_2_stirring.png");
    /** 16 frames, one under the other, 2 game ticks each, as in the texture's .mcmeta. */
    private static final int RELIC_FRAMES = 16;
    private static final int RELIC_FRAME_MILLIS = 100;

    /** The card the player clicked; at the start the style they have. */
    private FightingStyle selected;
    /** True while the question "are you sure" is open. */
    private boolean asking;
    /** Set when the widgets must be rebuilt; done in {@link #tick()}, never in the middle of a click. */
    private boolean needsRebuild;
    private final HeldKey heldKey = new HeldKey();
    /** Where the keyboard begins after a rebuild: at the selected card, and at Back while the question is open. */
    private AbstractWidget keyboardStart;
    private int left;
    private int top;

    StyleChoiceScreen(FightingStyle current) {
        super(Component.translatable("book.epicfight_sorcery.styles.title"));
        this.selected = current;
    }

    @Override
    protected void init() {
        // The same place on the screen as the book's page, so that the frame does not jump.
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT - BookTabButton.HEIGHT) / 2 + BookTabButton.HEIGHT;

        for (FightingStyle style : FightingStyle.values()) {
            StyleCardButton card = new StyleCardButton(this.left + MARGIN + style.ordinal() * (StyleCardButton.WIDTH + GAP),
                    this.top + CARDS_Y, style, style == this.selected, () -> this.select(style));
            card.active = !this.asking;
            if (style == this.selected) {
                this.keyboardStart = card;
            }
            this.addRenderableWidget(card);
        }
        Component back = Component.translatable("book.epicfight_sorcery.styles.back");
        StyleViewButton backButton = new StyleViewButton(this.font,
                this.left + WIDTH - MARGIN - StyleViewButton.widthOf(this.font, back), this.top + BACK_Y, back, false, this::onClose);
        backButton.active = !this.asking;
        this.addRenderableWidget(backButton);
        Component confirm = Component.translatable("book.epicfight_sorcery.path.confirm", nameOf(this.selected));
        UiButton confirmButton = UiButton.text(CONFIRM_WIDTH, () -> confirm, () -> !this.asking && this.answer().isYes(),
                () -> this.ask(true));
        confirmButton.setPosition(this.left + WIDTH - MARGIN - CONFIRM_WIDTH, this.top + FOOT_Y);
        this.addRenderableWidget(confirmButton);
        if (this.asking) {
            this.initQuestion(back);
        }
    }

    /** After the cards, because widgets are drawn in the order they are added. */
    private void initQuestion(Component back) {
        this.addRenderableOnly((graphics, mouseX, mouseY, partialTick) -> this.drawQuestion(graphics));
        int buttonsY = this.top + QUESTION_Y + QUESTION_HEIGHT - QUESTION_MARGIN - UiButton.SIZE + 1;
        Component yes = Component.translatable("book.epicfight_sorcery.styles.yes");
        // A fight can begin while the question is open.
        UiButton yesButton = UiButton.text(ANSWER_WIDTH, () -> yes, () -> this.answer().isYes(), this::sayYes);
        yesButton.setPosition(this.left + QUESTION_X + QUESTION_MARGIN, buttonsY);
        this.addRenderableWidget(yesButton);
        UiButton noButton = UiButton.text(ANSWER_WIDTH, () -> back, () -> true, () -> this.ask(false));
        noButton.setPosition(this.left + QUESTION_X + QUESTION_WIDTH - QUESTION_MARGIN - ANSWER_WIDTH, buttonsY);
        this.addRenderableWidget(noButton);
        this.keyboardStart = noButton;
    }

    /** Minecraft would take the first button that can be pressed. In the question that is "Yes". */
    @Override
    protected void setInitialFocus() {
        if (this.minecraft != null && this.minecraft.getLastInputType().isKeyboard()) {
            this.setInitialFocus(this.keyboardStart);
        }
    }

    /** What the server would say to the selected style now, as far as this client knows. */
    private Answer answer() {
        return StyleChoiceRules.answer(ClientStyleChoice.now(), this.selected);
    }

    private void select(FightingStyle style) {
        this.selected = style;
        this.needsRebuild = true;
    }

    private void ask(boolean ask) {
        this.asking = ask;
        this.needsRebuild = true;
    }

    private void sayYes() {
        // Only a wish: the server checks it. If it agrees, the player data changes and the book shows it.
        PacketDistributor.sendToServer(new ChooseStylePayload(this.selected));
        this.asking = false;
        this.onClose();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.needsRebuild) {
            this.needsRebuild = false;
            this.rebuildWidgets();
        }
    }

    /** Escape and the book's key: first out of the question, then back to the book. */
    @Override
    public void onClose() {
        if (this.asking) {
            this.ask(false);
        } else if (this.minecraft != null) {
            this.minecraft.setScreen(new SorceryBookScreen());
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Or holding Enter on "Confirm" would answer the question too.
        if (this.heldKey.repeats(keyCode)) {
            return true;
        }
        if (BookKeys.OPEN_BOOK.matches(keyCode, scanCode)) {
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

    /** False keeps a single-player world running, as with the book. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PAGE.window().drawBehind(graphics, this.left, this.top);
        graphics.pose().pushPose();
        graphics.pose().translate(this.left, this.top, 0.0F);
        graphics.drawManaged(() -> PAGE.backdrop().draw(graphics::fill, Util.getMillis()));
        graphics.pose().popPose();
        graphics.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, FAR);
        graphics.fill(this.left, this.top, this.left + WIDTH, this.top + TITLE_GROUND, BookColors.PLATE);
        PAGE.window().drawFrame(graphics, this.left, this.top);

        Situation now = ClientStyleChoice.now();
        Component title = now.chosen() ? Component.translatable("book.epicfight_sorcery.styles.title.change") : this.getTitle();
        graphics.drawString(this.font, title, this.left + MARGIN, this.top + TITLE_Y, BookColors.GOLD, false);
        this.drawNote(graphics, now);
    }

    /** Left of the button: what the choice costs, or why it cannot be made now. */
    private void drawNote(GuiGraphics graphics, Situation now) {
        int x = this.left + MARGIN;
        int y = this.top + FOOT_Y + 2;
        int width = WIDTH - 2 * MARGIN - CONFIRM_WIDTH - 6;
        if (now.chosen()) {
            int frame = (int) (Util.getMillis() / RELIC_FRAME_MILLIS % RELIC_FRAMES);
            graphics.blit(RELIC, x, y, 0.0F, frame * (float) RELIC_SIZE, RELIC_SIZE, RELIC_SIZE, RELIC_SIZE, RELIC_FRAMES * RELIC_SIZE);
            x += RELIC_ROOM;
            width -= RELIC_ROOM;
        }
        Component note = switch (this.answer()) {
            case IN_A_FIGHT -> Component.translatable("message.epicfight_sorcery.style.in_a_fight");
            case NO_RELIC -> Component.translatable("message.epicfight_sorcery.style.no_relic");
            case FREE -> Component.translatable("book.epicfight_sorcery.styles.first");
            default -> Component.translatable("book.epicfight_sorcery.styles.cost", price(now));
        };
        this.drawLines(graphics, note, x, y, width, BookColors.TEXT_DIM);
    }

    private void drawQuestion(GuiGraphics graphics) {
        graphics.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, FARTHER);
        int x = this.left + QUESTION_X;
        int y = this.top + QUESTION_Y;
        UiTheme.hint(graphics, x, y, QUESTION_WIDTH, QUESTION_HEIGHT, PAGE.accent());
        StyleSign.drawIcon(graphics, this.selected, x + QUESTION_MARGIN, y + 9);
        Situation now = ClientStyleChoice.now();
        Component question = Component.translatable(this.selected == now.current()
                ? "book.epicfight_sorcery.styles.ask.keep" : "book.epicfight_sorcery.styles.ask.take", nameOf(this.selected));
        graphics.drawString(this.font, question, x + QUESTION_TEXT_X, y + 10, BookColors.GOLD, false);
        Component what = switch (this.answer()) {
            case IN_A_FIGHT -> Component.translatable("message.epicfight_sorcery.style.in_a_fight");
            case FREE -> Component.translatable("book.epicfight_sorcery.styles.free", price(now));
            default -> Component.translatable("book.epicfight_sorcery.styles.ask.cost", price(now), now.relics());
        };
        this.drawLines(graphics, what, x + QUESTION_TEXT_X, y + 23, QUESTION_WIDTH - QUESTION_TEXT_X - QUESTION_MARGIN, BookColors.TEXT);
    }

    private void drawLines(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : this.font.split(text, width)) {
            graphics.drawString(this.font, line, x, y, color, false);
            y += this.font.lineHeight;
        }
    }

    private static Component nameOf(FightingStyle style) {
        return Component.translatable(BookText.nameKey(style));
    }

    /** "one Cursed Relic", "3 Cursed Relics", or "nothing" when the config asks for none. */
    static Component price(Situation now) {
        return switch (now.price()) {
            case 0 -> Component.translatable("book.epicfight_sorcery.styles.price.none");
            case 1 -> Component.translatable("book.epicfight_sorcery.styles.price.one");
            default -> Component.translatable("book.epicfight_sorcery.styles.price.many", now.price());
        };
    }
}
