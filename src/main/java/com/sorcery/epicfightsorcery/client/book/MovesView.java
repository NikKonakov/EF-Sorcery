package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.client.EmptySlotClient;
import com.sorcery.epicfightsorcery.client.FistsInBattle;
import com.sorcery.epicfightsorcery.client.charge.ChargeKey;
import com.sorcery.epicfightsorcery.client.fx.EffectSwitches;
import com.sorcery.epicfightsorcery.client.ui.FlashSign;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialIcons;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.Strengthened;
import com.sorcery.epicfightsorcery.combat.special.StrengthenedRules;
import com.sorcery.epicfightsorcery.combat.special.WhenFocusCounts;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.book.BookMove.Group;
import com.sorcery.epicfightsorcery.progress.book.BookMove.When;
import com.sorcery.epicfightsorcery.progress.book.BookMove;
import com.sorcery.epicfightsorcery.progress.book.GuideMove;
import com.sorcery.epicfightsorcery.progress.book.MoveOrder.Section;
import com.sorcery.epicfightsorcery.progress.book.MoveOrder;
import com.sorcery.epicfightsorcery.progress.book.MoveTrait;
import com.sorcery.epicfightsorcery.progress.book.MovesPage;
import com.sorcery.epicfightsorcery.progress.book.StylePage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ObjIntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Draws the guide to the moves of one fighting style on the Style page: the moves under the headings of the order the player has picked
 * ({@link MoveOrder}, {@link MoveOrderMenu}), in two columns, and at the foot the keys. A special has the icon of its slot, when it comes, and small
 * signs for what else it is good for ({@link TraitSign}); an ordinary hit is one line. The moves are {@link GuideMove}'s.
 * <p>
 * While the energy key is held the specials stand there as they are with Focus ({@link FocusShown}): the name of what it becomes, and below it what
 * is new about it. Whatever has no such form steps back. A name that burns reddish instead of blue belongs to a special that is another one in the Zone.
 * A bolt marks what can be a Black Flash.
 * <p>
 * The page says when and what. What is special about a move stands on the cursor, as a {@link HintTable}, and so does what a sign means.
 */
final class MovesView {

    // The page below its title, in GUI pixels from the page's corner.
    static final int LEFT = 10;
    static final int WIDTH = 280;
    static final int TOP = 27;
    static final int BOTTOM = 178;
    /** The keys at the foot, in two columns: a name and its key. */
    private static final int KEYS_Y = BOTTOM - 31;
    private static final int KEYS_X = 6;
    private static final int SECOND_KEYS_X = 156;
    private static final int HIT_KEY_X = 61;
    private static final int KEY_NAME_WIDTH = 72;
    private static final int KEY_WIDTH = 60;
    private static final int KEY_ROW = 13;
    private static final int KEYS_HEAD = 14;
    /** The last line: what the bolt means, and what the energy key does here. */
    private static final int LEGEND_Y = KEYS_Y + 37;
    private static final int FOCUS_LEGEND_X = 132;
    static final int FLASH_LEGEND_WIDTH = FOCUS_LEGEND_X - FlashSign.WIDTH - 6;
    static final int FOCUS_LEGEND_WIDTH = WIDTH - FOCUS_LEGEND_X;

    private static final int COLUMN_GAP = 10;
    private static final int COLUMN = (WIDTH - COLUMN_GAP) / 2;
    /** The height for the headings and the moves of one column. */
    static final int ROOM = KEYS_Y - TOP - 1;
    private static final int HEAD = 12;
    private static final int CARD = 19;
    private static final int HIT = 10;
    /** The most between two headings of one column, when there is room to spare. */
    private static final int WIDEST_GAP = 6;
    /** The most under each special, so that a name does not touch the words of the one above. It gets the spare room first. */
    private static final int WIDEST_AIR = 3;
    /** The icons of the specials at half their size. */
    private static final float ICON_SCALE = 0.5F;
    /** From the left of a column to its texts. */
    private static final int TEXT_X = 21;
    private static final int SIGN_ROW = 7;
    private static final int SIGN_WIDTH = TraitSign.SIZE + 3;
    static final int TEXT_WIDTH = COLUMN - TEXT_X;
    /** The line of the first heading ends before the funnel. */
    static final int HEAD_WIDTH = TEXT_WIDTH - MoveOrderMenu.SIZE;
    private static final int SPACE = 5;
    /** Between a name and its bolt. */
    private static final int FLASH_GAP = 3;
    /** The longest name that leaves room for the bolt. */
    static final int NAME_WIDTH = TEXT_WIDTH - FLASH_GAP - FlashSign.WIDTH;
    private static final float FAINT = 0.35F;

    private static final int SOLID = 0xFF000000;
    private static final String TEXT = "book.epicfight_sorcery.moves.";

    /** Where something stands on the screen, with its hint for the cursor. */
    private record Spot(int x, int y, int width, int height, Supplier<HintBox> hint) {
        boolean holds(int pointX, int pointY) {
            return pointX >= this.x && pointX < this.x + this.width && pointY >= this.y && pointY < this.y + this.height;
        }
    }

    private final Font font;
    private final UiAccent accent;
    private final FightingStyle style;
    private final MoveOrder order;
    private final List<List<Section>> columns;
    private final List<BookMove> lines;
    private final FocusShown focus;
    private final boolean flashIsOpen;
    /** The specials that become something else with Focus, with the names that turn. */
    private final Map<SpecialMove, BurningName> withFocus = new EnumMap<>(SpecialMove.class);
    /** Those that are another move in the Zone and stay as they are with Focus: only their fire. */
    private final Map<SpecialMove, BurningName> onlyInTheZone = new EnumMap<>(SpecialMove.class);
    private final int left;
    private final int top;
    /** Filled anew by every drawing. The first one under the cursor counts. */
    private final List<Spot> spots = new ArrayList<>();

    /**
     * @param letters     of the game's font, for the names that burn; empty when another font takes its place
     * @param step        his step of the style ladder: the page has the moves he has by then, and before Black Flash it does not say that name
     * @param left        the page's corner on the screen
     */
    MovesView(Font font, UiAccent accent, FightingStyle style, MoveOrder order, FocusShown focus, Optional<FontLetters> letters, StyleStep step, int left, int top) {
        this.font = font;
        this.accent = accent;
        this.style = style;
        this.order = order;
        this.columns = columnsOf(order.sections(GuideMove.of(style, step, SorceryConfig.SPECIAL::breaksBlock)));
        this.lines = MovesPage.of(style, step);
        this.focus = focus;
        this.flashIsOpen = step.isAtLeast(StyleStep.BLACK_FLASH);
        this.columns.stream().flatMap(List::stream).flatMap(section -> section.moves().stream()).filter(move -> !move.isHit() && Strengthened.changes(move.special()))
            .forEach(move -> this.withFocus.put(move.special(), new BurningName(font, letters, Component.translatable(move.line().nameKey()).getString(),
                Component.translatable(move.line().focusNameKey()).getString(), this.changesInTheZone(move), move.special().ordinal())));
        this.columns.stream().flatMap(List::stream).flatMap(section -> section.moves().stream()).filter(move -> this.changesInTheZone(move) && !this.withFocus.containsKey(move.special()))
            .forEach(move -> this.onlyInTheZone.put(move.special(), new BurningName(font, letters, Component.translatable(move.line().nameKey()).getString(), null, true, move.special().ordinal())));
        this.left = left;
        this.top = top;
    }

    /**
     * A heading stays with its moves: what does not fit under the ones before it begins the second column. Only when the rest is too long for that
     * column too, the moves of that heading go on in it under the same heading again.
     */
    static List<List<Section>> columnsOf(List<Section> sections) {
        List<Section> first = new ArrayList<>();
        List<Section> second = new ArrayList<>(sections);
        while (!second.isEmpty() && heightOf(first) + heightOf(second.getFirst()) <= ROOM) {
            first.add(second.removeFirst());
        }
        if (heightOf(second) > ROOM) {
            Section cut = second.getFirst();
            int height = heightOf(first) + HEAD;
            int fits = 0;
            while (height + heightOf(cut.moves().get(fits)) <= ROOM) {
                height += heightOf(cut.moves().get(fits));
                fits++;
            }
            if (fits > 0) {
                first.add(new Section(cut.head(), cut.moves().subList(0, fits)));
                second.set(0, new Section(cut.head(), cut.moves().subList(fits, cut.moves().size())));
            }
        }
        return List.of(first, second);
    }

    static int heightOf(List<Section> column) {
        return column.stream().mapToInt(MovesView::heightOf).sum();
    }

    static int heightOf(Section section) {
        return HEAD + section.moves().stream().mapToInt(MovesView::heightOf).sum();
    }

    private static int heightOf(GuideMove move) {
        return move.isHit() ? HIT : CARD;
    }

    /** What is left for the words beside this many signs. */
    static int whenWidth(int signs) {
        return TEXT_WIDTH - signs * SIGN_WIDTH;
    }

    /** For a player who wants little motion, and for a tester: the names change at once and do not burn. */
    private static boolean isStill() {
        return Minecraft.getInstance().options.hideLightningFlash().get() || !EffectSwitches.BURNING_NAMES.isOn();
    }

    /** Before he has the step Black Flash there is no Zone for him, and the book does not say its name. */
    private boolean changesInTheZone(GuideMove move) {
        return this.flashIsOpen && !move.isHit() && move.special().hasAFormInTheZone();
    }

    private boolean isWithFocus() {
        return this.focus.isShown(isStill());
    }

    void draw(GuiGraphics graphics) {
        this.spots.clear();
        int x = this.left + LEFT;
        // One dark ground for all texts: stars and dust would make them hard to read.
        graphics.fill(x - 4, this.top + TOP - 3, x + WIDTH + 4, this.top + BOTTOM + 14, BookColors.PLATE);
        for (List<Section> column : this.columns) {
            int left = x;
            // First the names: their fire reaches up into the words above it, and those stay in front.
            eachMove(column, this.top + TOP, (move, y) -> this.drawName(graphics, move, left, y));
            this.drawColumn(graphics, column, left, this.top + TOP);
            x += COLUMN + COLUMN_GAP;
        }
        this.drawKeys(graphics, this.left + LEFT, this.top + KEYS_Y);
        this.drawLegend(graphics, this.left + LEFT, this.top + LEGEND_Y);
    }

    private void drawColumn(GuiGraphics graphics, List<Section> column, int x, int top) {
        int gap = gapOf(column);
        int air = airOf(column);
        int y = top;
        for (Section section : column) {
            this.drawHead(graphics, section.head(), x, y);
            y += heightOf(section) + air * specialsIn(List.of(section)) + gap;
        }
        eachMove(column, top, (move, at) -> {
            if (move.isHit()) {
                this.drawHit(graphics, move, x, at);
            } else {
                this.drawSpecial(graphics, move, x, at);
            }
        });
    }

    private static int gapOf(List<Section> column) {
        return Math.clamp((ROOM - heightOf(column) - airOf(column) * specialsIn(column)) / Math.max(1, column.size() - 1), 0, WIDEST_GAP);
    }

    private static int airOf(List<Section> column) {
        return Math.clamp((ROOM - heightOf(column)) / Math.max(1, specialsIn(column)), 0, WIDEST_AIR);
    }

    private static int specialsIn(List<Section> column) {
        return (int) column.stream().flatMap(section -> section.moves().stream()).filter(move -> !move.isHit()).count();
    }

    /** @param at is told each move and where it stands */
    private static void eachMove(List<Section> column, int y, ObjIntConsumer<GuideMove> at) {
        int gap = gapOf(column);
        int air = airOf(column);
        for (Section section : column) {
            y += HEAD;
            for (GuideMove move : section.moves()) {
                at.accept(move, y);
                y += heightOf(move) + (move.isHit() ? 0 : air);
            }
            y += gap;
        }
    }

    /** The name of a special that turns with Focus, or only the fire above one that does not. */
    private void drawName(GuiGraphics graphics, GuideMove move, int x, int y) {
        BurningName name = this.withFocus.getOrDefault(move.special(), this.onlyInTheZone.get(move.special()));
        if (name != null && !move.isHit()) {
            name.draw(graphics, x + TEXT_X, y, this.focus, isStill());
        }
    }

    private void drawHead(GuiGraphics graphics, MoveTrait trait, int x, int y) {
        TraitSign.of(trait).draw(graphics, x + 3, y - 2);
        Component name = Component.translatable(trait.nameKey());
        int end = x + TEXT_X + this.font.width(name);
        graphics.drawString(this.font, name, x + TEXT_X, y, BookColors.GOLD, false);
        graphics.fill(end + SPACE, y + 4, x + COLUMN - (y == this.top + TOP ? MoveOrderMenu.SIZE : 0), y + 5, SOLID | this.accent.dark());
        this.spots.add(new Spot(x, y - 2, end - x, HEAD, () -> this.hintOf(trait)));
    }

    private void drawSpecial(GuiGraphics graphics, GuideMove move, int x, int y) {
        BurningName name = this.withFocus.get(move.special());
        boolean isWithFocus = this.isWithFocus();
        boolean isFaint = isWithFocus && name == null;
        if (isFaint) {
            RenderSystem.enableBlend();
            graphics.setColor(1.0F, 1.0F, 1.0F, FAINT);
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(ICON_SCALE, ICON_SCALE, 1.0F);
        graphics.blit(BrawlerColour.ofIcon(isWithFocus ? SpecialIcons.withFocus(move.special()) : SpecialIcons.of(move.special())),
            0, 0, 0.0F, 0.0F, StyleSign.SIZE, StyleSign.SIZE, StyleSign.SIZE, StyleSign.SIZE);
        graphics.pose().popPose();
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        String shown = name == null ? Component.translatable(move.line().nameKey()).getString() : name.now(isWithFocus);
        if (name == null) {
            graphics.drawString(this.font, shown, x + TEXT_X, y, isFaint ? UiTheme.TEXT_OFF : BookColors.TEXT, false);
        }
        if (move.flash()) {
            this.drawFlash(graphics, move, x + TEXT_X + this.font.width(shown) + FLASH_GAP, y - 2);
        }
        Component below = isWithFocus && name != null ? Component.translatable(move.line().focusShortKey()) : this.whenOf(move);
        graphics.drawString(this.font, below, x + TEXT_X, y + this.font.lineHeight,
            isFaint ? UiTheme.TEXT_OFF : isWithFocus ? BookColors.FOCUS : SOLID | this.accent.light(), false);
        // With Focus the words below the name need the room, and some of the signs would no longer be true.
        List<MoveTrait> signs = isWithFocus ? List.of() : this.order.signsOf(move);
        int sign = x + COLUMN - signs.size() * SIGN_WIDTH;
        for (MoveTrait trait : signs) {
            TraitSign.of(trait).draw(graphics, sign, y + SIGN_ROW);
            this.spots.add(new Spot(sign - 1, y + SIGN_ROW - 1, SIGN_WIDTH, TraitSign.SIZE + 2, () -> this.hintOf(trait)));
            sign += SIGN_WIDTH;
        }
        this.addMove(move, x, y);
    }

    private void drawFlash(GuiGraphics graphics, GuideMove move, int x, int y) {
        FlashSign.draw(graphics, x, y, this.flashIsOpen);
        this.spots.add(new Spot(x - 1, y - 1, FlashSign.WIDTH + 2, FlashSign.HEIGHT + 1, () -> this.flashHint(move)));
    }

    private HintBox flashHint(GuideMove move) {
        // With both, the Black Flash comes in place of the new part. The long rush is there only because it has been paid.
        String text = move.isHit() ? "flash.series" : move.special() == SpecialMove.CHASE_OFF ? "flash.rush"
            : move.special() == SpecialMove.LIVER_BLOW ? "flash.hook"
            : move.special().waitsForABlow() ? "flash.stance" : this.isWithFocus() ? "flash.focus" : "flash.desc";
        return this.flashIsOpen
            ? this.hintOf(Component.translatable(StylePage.LADDER.getLast().nameKey()), TEXT + text, ChargeKey.CHARGE.getTranslatedKeyMessage())
            : new HintBox(this.font, this.accent).add(LivingMarks.line(this.font, LivingMarks.IN_A_NAME, LivingMarks.FIRST_OF_HINT_NAME), 0);
    }

    private void drawHit(GuiGraphics graphics, GuideMove move, int x, int y) {
        boolean isFaint = this.isWithFocus();
        graphics.drawString(this.font, Component.translatable(move.line().nameKey()), x + TEXT_X, y, isFaint ? UiTheme.TEXT_OFF : BookColors.TEXT_DIM, false);
        if (move.flash()) {
            this.drawFlash(graphics, move, x + TEXT_X + this.font.width(Component.translatable(move.line().nameKey())) + FLASH_GAP, y - 1);
        }
        // The series is what a click always gives.
        if (move.line().when() != When.IN_A_ROW) {
            Component when = this.whenOf(move);
            graphics.drawString(this.font, when, x + COLUMN - this.font.width(when), y, isFaint ? UiTheme.TEXT_OFF : SOLID | this.accent.base(), false);
        }
        this.addMove(move, x, y);
    }

    private Component whenOf(GuideMove move) {
        return Component.translatable(move.whenKey(this.order == MoveOrder.WHEN));
    }

    private void addMove(GuideMove move, int x, int y) {
        this.spots.add(new Spot(x, y, COLUMN, heightOf(move), () -> this.isWithFocus() ? this.hintWithFocus(move) : this.hintOf(move)));
    }

    /** The two buttons of all moves in the head line, then what every Sorcerer has a key for, and the mode of Epic Fight without which none of the moves comes. */
    private void drawKeys(GuiGraphics graphics, int x, int y) {
        graphics.drawString(this.font, Component.translatable(TEXT + "keys"), x, y, BookColors.GOLD, false);
        graphics.fill(x, y + 10, x + WIDTH, y + 11, SOLID | this.accent.dark());
        this.drawButton(graphics, "hit", Group.HITS, x + HIT_KEY_X, y);
        this.drawButton(graphics, "special", Group.STARTERS, x + SECOND_KEYS_X, y);
        List<BookMove> keys = MovesPage.part(this.lines, Group.ENERGY);
        y += KEYS_HEAD;
        for (int i = 0; i <= keys.size(); i++) {
            int left = x + (i % 2 == 0 ? KEYS_X : SECOND_KEYS_X);
            int top = y + i / 2 * KEY_ROW;
            BookMove move = i < keys.size() ? keys.get(i) : null;
            graphics.drawString(this.font, Component.translatable(move == null ? TEXT + "battle" : move.nameKey()), left, top, BookColors.TEXT, false);
            KeySign.of(move == null ? BookMove.Key.BATTLE_MODE : move.key()).draw(graphics, this.font, left + KEY_NAME_WIDTH, top, KEY_WIDTH);
            if (move != null) {
                this.spots.add(new Spot(left - 2, top - 3, KEY_NAME_WIDTH + KEY_WIDTH, KEY_ROW, () -> hintOf(this.font, this.accent, this.style, move)));
            }
        }
    }

    private void drawLegend(GuiGraphics graphics, int x, int y) {
        FlashSign.draw(graphics, x, y - 1, this.flashIsOpen);
        int words = x + FlashSign.WIDTH + FLASH_GAP;
        if (this.flashIsOpen) {
            graphics.drawString(this.font, Component.translatable(TEXT + "flash"), words, y, BookColors.TEXT_DIM, false);
        } else {
            // They stand still: there is no room above them for a hop.
            graphics.drawString(this.font, "???", words, y, BookColors.MARK, false);
        }
        graphics.drawString(this.font, this.focusLegend(), x + FOCUS_LEGEND_X, y, BookColors.FOCUS, false);
    }

    private Component focusLegend() {
        if (this.isWithFocus()) {
            StyleStep from = SorceryConfig.SPECIAL.energyFrom();
            // A setting may name the step that is still closed.
            return Component.translatable(TEXT + "focus.on",
                from == StyleStep.BLACK_FLASH && !this.flashIsOpen ? "???" : Component.translatable("book.epicfight_sorcery.style_step." + from.id()));
        }
        String text = TEXT + (SorceryConfig.ENERGY.keyToggle.get() ? "focus.press" : "focus.hold");
        int room = FOCUS_LEGEND_WIDTH - this.font.width(Component.translatable(text, ""));
        return Component.translatable(text, this.font.plainSubstrByWidth(ChargeKey.CHARGE.getTranslatedKeyMessage().getString(), room));
    }

    /** "Special", its key, and "hold" while that key also gives the ordinary hit. */
    private void drawButton(GuiGraphics graphics, String id, Group group, int x, int y) {
        Component name = Component.translatable(TEXT + id);
        BookMove move = MovesPage.part(this.lines, group).getFirst();
        KeySign key = KeySign.of(move.key());
        int next = x + this.font.width(name) + SPACE;
        graphics.drawString(this.font, name, x, y, BookColors.TEXT, false);
        key.draw(graphics, this.font, next, y, KEY_WIDTH);
        if (KeySign.pressOf(move) == BookMove.Press.HOLD) {
            graphics.drawString(this.font, Component.translatable(TEXT + "hold"), next + key.width(this.font, KEY_WIDTH) + SPACE, y, BookColors.TEXT_DIM, false);
        }
        if (group == Group.HITS) {
            this.spots.add(new Spot(x, y - 3, next + key.width(this.font, KEY_WIDTH) - x, KEY_ROW, () -> this.hintOf(name, TEXT + "bare")));
        }
    }

    /** Draws the hint of what is under the cursor. Call it last, after the page's buttons. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        for (Spot spot : this.spots) {
            if (spot.holds(mouseX, mouseY)) {
                spot.hint().get().draw(graphics, mouseX, mouseY, screenWidth, screenHeight);
                return;
            }
        }
    }

    private HintBox hintOf(MoveTrait trait) {
        return this.hintOf(Component.translatable(trait.nameKey()), trait.descriptionKey());
    }

    private HintBox hintOf(Component name, String text, Object... numbers) {
        return new HintBox(this.font, this.accent).add(name, BookColors.GOLD, 0).add(Component.translatable(text, numbers), BookColors.TEXT, HintBox.GAP);
    }

    /** What the hint of a move says on this page. Beside a move to the side is no room for both of its moments, so they stand here. In the Zone it may be another one. */
    private HintBox hintOf(GuideMove move) {
        return hintOf(this.font, this.accent, this.style, move.line(), move.isToTheSide() ? row("when", Component.translatable(TEXT + "side_or_dodge")) : "",
            this.changesInTheZone(move) ? row("in_the_zone", Component.translatable(TEXT + "zone." + move.special().id())) : "");
    }

    /** The same for what it becomes. An ordinary hit and a special without such a form send the second impact, as before. A slow one says when. */
    private HintBox hintWithFocus(GuideMove move) {
        BookMove line = move.line();
        boolean changes = this.withFocus.containsKey(move.special());
        String when = row("when", Component.translatable(move.isToTheSide() ? TEXT + "side_or_dodge" : line.when().aloneKey()));
        String table = when + (changes ? Component.translatable(line.focusDescriptionKey(), numbersOf(line)).getString() + HintTable.ROW_END : row("focus", Component.translatable(TEXT + "focus.impact")))
            + (!move.isHit() && WhenFocusCounts.kindOf(move.special()) == StrengthenedRules.Kind.SLOW ? row("press", Component.translatable(TEXT + "press.slow")) : "");
        return new HintBox(this.font, this.accent).add(Component.translatable(changes ? line.focusNameKey() : line.nameKey()), changes ? BookColors.FOCUS : BookColors.GOLD, 0)
            .tell(Component.literal(table), HintBox.GAP);
    }

    private static HintBox hintOf(Font font, UiAccent accent, FightingStyle style, BookMove move) {
        return hintOf(font, accent, style, move, "", "");
    }

    /** The hint of a move for a page that does not say when it comes. */
    static HintBox hintWithMoment(Font font, UiAccent accent, FightingStyle style, BookMove move) {
        return hintOf(font, accent, style, move, row("when", Component.translatable(move.when().aloneKey())), "");
    }

    /**
     * @param first rows above what the move does
     * @param last  rows below it
     */
    private static HintBox hintOf(Font font, UiAccent accent, FightingStyle style, BookMove move, String first, String last) {
        StringBuilder table = new StringBuilder(first).append(Component.translatable(move.descriptionKey(), numbersOf(move)).getString());
        if (move.when() == When.IN_A_ROW) {
            // True of every attack (combat/special/Protection). It stands once, in the hint of the first one.
            table.append(HintTable.ROW_END).append(row("attacks", Component.translatable(TEXT + "wind_up")));
            if (EmptySlotClient.isReachable()) {
                table.append(row("hands_full", Component.translatable(
                    TEXT + (isFreedByBattleMode() ? "empty_slot_in_battle" : "empty_slot"), EmptySlotClient.KEY.getTranslatedKeyMessage())));
            }
        }
        MovesPage.styleKey(style, move).ifPresent(own -> table.append(HintTable.ROW_END)
                .append(Component.translatable(TEXT + "this_style").getString()).append(HintTable.LABEL_END).append(Component.translatable(own).getString()));
        if (!last.isEmpty()) {
            table.append(HintTable.ROW_END).append(last);
        }
        return new HintBox(font, accent).add(Component.translatable(move.nameKey()), BookColors.GOLD, 0).tell(Component.literal(table.toString()), HintBox.GAP);
    }

    private static boolean isFreedByBattleMode() {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        return patch != null && patch.getOriginal() != null && FistsInBattle.leavesTheItem(patch.getOriginal(), patch);
    }

    private static String row(String label, Component words) {
        return Component.translatable(TEXT + label).getString() + HintTable.LABEL_END + words.getString() + HintTable.ROW_END;
    }

    /** What the texts of two moves take from the settings: the step from which specials carry energy, and how many leaps come in a row. */
    private static Object[] numbersOf(BookMove move) {
        if (move.key() == BookMove.Key.CHARGE) {
            return new Object[] {Component.translatable("book.epicfight_sorcery.style_step." + SorceryConfig.SPECIAL.energyFrom().id())};
        }
        if (move.id().equals(SpecialMove.CHASE_FORWARD.id())) {
            ChaseRules.Limits limits = SorceryConfig.SPECIAL.chaseLimits();
            return new Object[] {Math.min(limits.leaps(), limits.leapsUncharged()), limits.leaps()};
        }
        return new Object[0];
    }
}
