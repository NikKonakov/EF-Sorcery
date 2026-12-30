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
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import com.sorcery.epicfightsorcery.progress.vow.Vows;
import com.sorcery.epicfightsorcery.progress.vow.network.ChooseVowPayload;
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
    private static final int VOW_WIDTH = Backdrop.WIDTH - 2 * MARGIN - CONFIRM_WIDTH - RESET_WIDTH - 2 * GAP;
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
    private final UiButton vow;

    /** @param left the page's corner on the screen */
    TreeView(Font font, UiAccent accent, Player player, int left, int top) {
        this.font = font;
        this.accent = accent;
        this.player = player;
        this.left = left;
        this.top = top;
        DRAFT.knows(SorceryPlayers.skillTree(player));
        this.confirm = UiButton.text(CONFIRM_WIDTH, this::confirmWords, () -> !this.isUnchanged() && this.objection().isEmpty(), this::confirmDraft);
        this.confirm.setPosition(left + Backdrop.WIDTH - MARGIN - CONFIRM_WIDTH, top + BUTTONS_Y);
        this.reset = UiButton.text(RESET_WIDTH, () -> Component.translatable(TEXTS + "reset"), () -> !this.isUnchanged(), DRAFT::reset);
        this.reset.setPosition(left + Backdrop.WIDTH - MARGIN - CONFIRM_WIDTH - GAP - RESET_WIDTH, top + BUTTONS_Y);
        this.vow = UiButton.text(VOW_WIDTH, this::vowWords, () -> !DRAFT.wanted().vows().found().isEmpty(), DRAFT::turnVow);
        this.vow.setPosition(left + MARGIN, top + BUTTONS_Y);
    }

    /** The screen adds them to its widgets. */
    List<UiButton> buttons() {
        return List.of(this.confirm, this.reset, this.vow);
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
        this.vow.update();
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

    /** Over the buttons: what keeps the draft from being confirmed. */
    private void drawFoot(GuiGraphics graphics) {
        Optional<Component> objection = this.objection();
        if (objection.isPresent()) {
            graphics.drawString(this.font, objection.get(), this.left + MARGIN, this.top + BUTTONS_Y - 10, BookColors.WEAK, false);
        } else if (this.change().isReshuffle() && !DRAFT.wanted().firstReshuffleUsed()) {
            graphics.drawString(this.font, Component.translatable(TEXTS + "first_free"), this.left + MARGIN, this.top + BUTTONS_Y - 10, BookColors.GREEN, false);
        }
    }

    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        this.nodeAt(mouseX, mouseY).ifPresent(node -> this.hint(node).draw(graphics, mouseX, mouseY, screenWidth, screenHeight));
        if (this.vow.isMouseOver(mouseX, mouseY) || !this.vow.active && this.vow.isHovered()) {
            this.vowHint().draw(graphics, mouseX, mouseY, screenWidth, screenHeight);
        }
    }

    /** What the vow in the draft gives and takes, so that he reads it before he pays. */
    private HintBox vowHint() {
        Vows vows = DRAFT.wanted().vows();
        HintBox hint = new HintBox(this.font, this.accent);
        vows.kept().ifPresentOrElse(
            vow -> hint.add(Component.translatable(vow.nameKey()), BookColors.GOLD, 0)
                .add(Component.translatable(vow.nameKey() + ".gift"), BookColors.TEXT, HintBox.GAP)
                .add(Component.translatable(vow.nameKey() + ".sacrifice"), BookColors.WEAK, 0),
            () -> hint.add(this.vowWords(), BookColors.GOLD, 0));
        return hint.add(Component.translatable(TEXTS + (vows.found().isEmpty() ? "vow.where" : "vow.how"), SorceryConfig.VOWS.switchLevels.get()), BookColors.TEXT_DIM, HintBox.GAP);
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
        int levels = this.levels();
        return levels == 0 ? Component.translatable(TEXTS + "confirm") : Component.translatable(TEXTS + "confirm.levels", levels);
    }

    private Component vowWords() {
        return Component.translatable(TEXTS + "vow", DRAFT.wanted().vows().kept().map(vow -> Component.translatable(vow.nameKey())).orElseGet(() -> Component.translatable(TEXTS + "vow.none")));
    }

    /** The tree and the vow are two questions to the server, and only what is new is asked. */
    private void confirmDraft() {
        // Worked out first: the server's answer to the one takes the draft back to what it knows.
        boolean asksForAVow = this.vowAnswer() == AncientVows.Answer.OK;
        Optional<AncientVow> wanted = DRAFT.wanted().vows().kept();
        if (this.answer() == SkillTreeChanges.Answer.OK) {
            PacketDistributor.sendToServer(new ConfirmTreePayload(DRAFT.wanted()));
        }
        if (asksForAVow) {
            PacketDistributor.sendToServer(new ChooseVowPayload(wanted));
        }
    }

    private boolean isUnchanged() {
        return this.answer() == SkillTreeChanges.Answer.NOTHING_NEW && this.vowAnswer() == AncientVows.Answer.NOTHING_NEW;
    }

    /** What keeps the draft from being confirmed. Each part may be paid by itself and both together not. */
    private Optional<Component> objection() {
        SkillTreeChanges.Answer tree = this.answer();
        AncientVows.Answer vow = this.vowAnswer();
        if (tree != SkillTreeChanges.Answer.OK && tree != SkillTreeChanges.Answer.NOTHING_NEW) {
            return Optional.of(Component.translatable(TEXTS + "answer." + idOf(tree)));
        }
        if (vow != AncientVows.Answer.OK && vow != AncientVows.Answer.NOTHING_NEW) {
            return Optional.of(Component.translatable(TEXTS + "vow.answer." + idOf(vow)));
        }
        boolean isPayable = this.player.getAbilities().instabuild || this.player.experienceLevel >= this.levels();
        return isPayable ? Optional.empty() : Optional.of(Component.translatable(TEXTS + "answer." + idOf(SkillTreeChanges.Answer.TOO_FEW_LEVELS)));
    }

    private int levels() {
        return this.change().levels() + (this.vowAnswer() == AncientVows.Answer.NOTHING_NEW ? 0 : AncientVows.levelsFor(DRAFT.wanted().vows().kept()));
    }

    private SkillTreeChanges.Answer answer() {
        return SkillTreeChanges.answer(this.player, DRAFT.wanted());
    }

    private AncientVows.Answer vowAnswer() {
        return AncientVows.answer(this.player, DRAFT.wanted().vows().kept());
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
