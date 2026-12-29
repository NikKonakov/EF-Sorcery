package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiButton;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadder;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.progress.tree.PointWell;
import com.sorcery.epicfightsorcery.progress.tree.SkillNode;
import com.sorcery.epicfightsorcery.progress.tree.SkillTreeChanges;
import com.sorcery.epicfightsorcery.progress.tree.SkillVariation;
import com.sorcery.epicfightsorcery.progress.tree.TreeBranch;
import com.sorcery.epicfightsorcery.progress.tree.TreeDraft;
import com.sorcery.epicfightsorcery.progress.tree.network.ConfirmTreePayload;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The page of the skill tree, for a Sorcerer in the place of the trials: three branches side by side, a tier under a tier, and below them what
 * the draft costs. A click changes only the draft ({@link TreeDraft}); the button "Confirm" sends it to the server. What a node says about
 * itself comes from the rules the server asks too ({@link PointWell}, {@link SkillTreeChanges#answer}).
 */
final class TreeView {
    private static final int MARGIN = 10;
    private static final int HEAD_Y = 23;
    private static final int FIRST_Y = 34;
    /** Left of the branches: the number of the tier. */
    private static final int TIER_WIDTH = 14;
    private static final int GAP = 3;
    private static final int COLUMN = (Backdrop.WIDTH - 2 * MARGIN - TIER_WIDTH - 2 * GAP) / 3;
    private static final int ROW = 11;
    private static final int TIER_GAP = 2;
    private static final int BUTTONS_Y = Backdrop.HEIGHT - 3 - UiButton.SIZE;
    private static final int CONFIRM_WIDTH = 92;
    private static final int RESET_WIDTH = 44;
    private static final String TEXTS = "tree.epicfight_sorcery.";
    private static final String[] NUMBERS = {"I", "II", "III", "IV", "V"};

    /** Kept while the game runs, so that a look at another page does not throw the draft away. */
    private static final TreeDraft DRAFT = new TreeDraft();

    private final Font font;
    private final UiAccent accent;
    private final Player player;
    private final int left;
    private final int top;
    private final UiButton confirm;
    private final UiButton reset;

    /** @param left the page's corner on the screen */
    TreeView(Font font, UiAccent accent, Player player, int left, int top) {
        this.font = font;
        this.accent = accent;
        this.player = player;
        this.left = left;
        this.top = top;
        DRAFT.knows(SorceryPlayers.skillTree(player));
        this.confirm = UiButton.text(CONFIRM_WIDTH, this::confirmWords, () -> this.answer() == SkillTreeChanges.Answer.OK,
            () -> PacketDistributor.sendToServer(new ConfirmTreePayload(DRAFT.wanted())));
        this.confirm.setPosition(left + Backdrop.WIDTH - MARGIN - CONFIRM_WIDTH, top + BUTTONS_Y);
        this.reset = UiButton.text(RESET_WIDTH, () -> Component.translatable(TEXTS + "reset"), () -> this.answer() != SkillTreeChanges.Answer.NOTHING_NEW, DRAFT::reset);
        this.reset.setPosition(left + Backdrop.WIDTH - MARGIN - CONFIRM_WIDTH - GAP - RESET_WIDTH, top + BUTTONS_Y);
    }

    /** The screen adds them to its widgets. */
    List<UiButton> buttons() {
        return List.of(this.confirm, this.reset);
    }

    /** "Skill tree: 2 of 5 points free". */
    Component title() {
        return Component.translatable(TEXTS + "title", Math.max(0, PointWell.pointsLeft(DRAFT.wanted(), this.step(), tuning())), PointWell.points(this.step(), tuning()));
    }

    /** True when the click was for the tree: the left button for the point, the right one for the variation. */
    boolean click(double mouseX, double mouseY, int button) {
        Optional<SkillNode> node = this.nodeAt(mouseX, mouseY);
        if (node.isEmpty() || button > 1) {
            return false;
        }
        if (button == 0) {
            DRAFT.click(node.get(), this.step(), tuning(), EnergySkill::isInUse);
        } else {
            DRAFT.turnVariation(node.get(), EnergySkill::isInUse);
        }
        return true;
    }

    void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        DRAFT.knows(SorceryPlayers.skillTree(this.player));
        this.confirm.update();
        this.reset.update();
        int opened = PointWell.tierOf(this.step());
        for (int tier = 1; tier <= SkillNode.TIERS; tier++) {
            graphics.drawString(this.font, NUMBERS[tier - 1], this.left + MARGIN, this.top + tierY(tier) + 2, tier <= opened ? BookColors.GOLD : BookColors.LINK_CLOSED, false);
        }
        for (TreeBranch branch : TreeBranch.values()) {
            Component name = Component.translatable(TEXTS + "branch." + branch.id());
            graphics.drawString(this.font, name, this.columnX(branch) + (COLUMN - this.font.width(name)) / 2, this.top + HEAD_Y, BookColors.TEXT, false);
            for (int tier = 1; tier <= SkillNode.TIERS; tier++) {
                List<SkillNode> nodes = SkillNode.of(branch, tier);
                for (int row = 0; row < nodes.size(); row++) {
                    this.drawNode(graphics, nodes.get(row), this.columnX(branch), this.top + tierY(tier) + row * ROW, mouseX, mouseY);
                }
            }
        }
        this.drawFoot(graphics);
    }

    private void drawNode(GuiGraphics graphics, SkillNode node, int x, int y, int mouseX, int mouseY) {
        boolean taken = DRAFT.wanted().has(node);
        boolean his = SorceryPlayers.skillTree(this.player).has(node);
        boolean free = !taken && this.refusal(node).isEmpty();
        boolean lit = holds(x, y, mouseX, mouseY) && (taken || free);
        // Green is new in the draft, red would go with it, gold is his already.
        int edge = taken ? (his ? BookColors.GOLD : BookColors.GREEN) : his ? BookColors.WEAK : free ? 0xFF000000 | this.accent.base() : BookColors.RULE;
        graphics.fill(x, y, x + COLUMN, y + ROW - 1, edge);
        graphics.fill(x + 1, y + 1, x + COLUMN - 1, y + ROW - 2, taken ? BookColors.BOX_TAKEN : lit ? BookColors.BOX_HOVER : BookColors.BOX);
        int color = taken ? BookColors.GOLD : free ? BookColors.TEXT : node.isBuilt() ? BookColors.TEXT_DIM : BookColors.LINK_CLOSED;
        graphics.drawString(this.font, nameOf(node), x + 3, y + 1, color, false);
        if (taken && !TreeDraft.choices(node, EnergySkill::isInUse).isEmpty()) {
            // A small lamp at the end: filled while a variation is chosen.
            int lamp = x + COLUMN - 7;
            graphics.fill(lamp, y + 3, lamp + 4, y + 7, BookColors.FOCUS);
            if (DRAFT.wanted().variationOf(node).isEmpty()) {
                graphics.fill(lamp + 1, y + 4, lamp + 3, y + 6, BookColors.BOX);
            }
        }
    }

    /** The place of the vow, and over the buttons what keeps the draft from being confirmed. */
    private void drawFoot(GuiGraphics graphics) {
        String vow = DRAFT.wanted().vow();
        graphics.drawString(this.font, Component.translatable(TEXTS + "vow", vow.isEmpty() ? Component.translatable(TEXTS + "vow.none") : Component.translatable(TEXTS + "vow." + vow)),
            this.left + MARGIN, this.top + BUTTONS_Y + 7, BookColors.TEXT_DIM, false);
        SkillTreeChanges.Answer answer = this.answer();
        if (answer != SkillTreeChanges.Answer.OK && answer != SkillTreeChanges.Answer.NOTHING_NEW) {
            graphics.drawString(this.font, Component.translatable(TEXTS + "answer." + idOf(answer)), this.left + MARGIN, this.top + BUTTONS_Y - 10, BookColors.WEAK, false);
        } else if (answer == SkillTreeChanges.Answer.OK && this.change().isReshuffle() && !DRAFT.wanted().firstReshuffleUsed()) {
            graphics.drawString(this.font, Component.translatable(TEXTS + "first_free"), this.left + MARGIN, this.top + BUTTONS_Y - 10, BookColors.GREEN, false);
        }
    }

    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        this.nodeAt(mouseX, mouseY).ifPresent(node -> this.hint(node).draw(graphics, mouseX, mouseY, screenWidth, screenHeight));
    }

    private HintBox hint(SkillNode node) {
        HintBox hint = new HintBox(this.font, this.accent).add(nameOf(node), BookColors.GOLD, 0)
            .add(Component.translatable(TEXTS + "node." + node.id() + ".desc"), BookColors.TEXT, HintBox.GAP);
        if (!DRAFT.wanted().has(node)) {
            this.refusal(node).ifPresent(refusal -> hint.add(this.words(refusal, node), BookColors.WEAK, HintBox.GAP));
            return hint;
        }
        List<SkillVariation> choices = TreeDraft.choices(node, EnergySkill::isInUse);
        if (!choices.isEmpty()) {
            Optional<SkillVariation> chosen = DRAFT.wanted().variationOf(node);
            hint.add(Component.translatable(TEXTS + "variation", chosen.map(one -> Component.translatable(TEXTS + "variation." + one.id()))
                .orElseGet(() -> Component.translatable(TEXTS + "variation.none"))), BookColors.FOCUS, HintBox.GAP);
            chosen.ifPresent(one -> hint.add(Component.translatable(TEXTS + "variation." + one.id() + ".desc"), BookColors.TEXT, 0));
            hint.add(Component.translatable(TEXTS + "variation.how"), BookColors.TEXT_DIM, 0);
        }
        return hint;
    }

    private Component words(PointWell.Refusal refusal, SkillNode node) {
        String key = TEXTS + "refusal." + idOf(refusal);
        return switch (refusal) {
            case STEP -> Component.translatable(key, Component.translatable(StyleLadder.nameKey(StyleStep.values()[node.tier() - 1])));
            case TOO_DEEP -> Component.translatable(key, tuning().pointsBelow());
            case NEEDS_ANOTHER -> Component.translatable(key, node.needs().map(TreeView::nameOf).orElseThrow());
            case NOT_BUILT, SWITCHED_OFF, NO_POINT -> Component.translatable(key);
        };
    }

    private Component confirmWords() {
        int levels = this.change().levels();
        return levels == 0 ? Component.translatable(TEXTS + "confirm") : Component.translatable(TEXTS + "confirm.levels", levels);
    }

    private SkillTreeChanges.Answer answer() {
        return SkillTreeChanges.answer(this.player, DRAFT.wanted());
    }

    private PointWell.Change change() {
        return PointWell.change(SorceryPlayers.skillTree(this.player), DRAFT.wanted(), tuning());
    }

    private Optional<PointWell.Refusal> refusal(SkillNode node) {
        return DRAFT.refusal(node, this.step(), tuning(), EnergySkill::isInUse);
    }

    private StyleStep step() {
        return SkillTreeChanges.stepOf(this.player);
    }

    private static PointWell.Tuning tuning() {
        return SorceryConfig.TREE.tuning();
    }

    private static Component nameOf(SkillNode node) {
        return Component.translatable(TEXTS + "node." + node.id());
    }

    /** The end of a text's key. */
    private static String idOf(Enum<?> word) {
        return word.name().toLowerCase(Locale.ROOT);
    }

    private Optional<SkillNode> nodeAt(double mouseX, double mouseY) {
        for (TreeBranch branch : TreeBranch.values()) {
            for (int tier = 1; tier <= SkillNode.TIERS; tier++) {
                List<SkillNode> nodes = SkillNode.of(branch, tier);
                for (int row = 0; row < nodes.size(); row++) {
                    if (holds(this.columnX(branch), this.top + tierY(tier) + row * ROW, mouseX, mouseY)) {
                        return Optional.of(nodes.get(row));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean holds(int x, int y, double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + COLUMN && mouseY >= y && mouseY < y + ROW - 1;
    }

    private int columnX(TreeBranch branch) {
        return this.left + MARGIN + TIER_WIDTH + branch.ordinal() * (COLUMN + GAP);
    }

    /** Below the head of the page: a tier is as high as the branch with the most nodes in it needs. */
    private static int tierY(int tier) {
        int y = FIRST_Y;
        for (int above = 1; above < tier; above++) {
            y += rowsOf(above) * ROW + TIER_GAP;
        }
        return y;
    }

    private static int rowsOf(int tier) {
        int most = 0;
        for (TreeBranch branch : TreeBranch.values()) {
            most = Math.max(most, SkillNode.of(branch, tier).size());
        }
        return most;
    }
}
