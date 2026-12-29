package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sorcery.epicfightsorcery.client.SkillKeyClient;
import com.sorcery.epicfightsorcery.client.book.backdrop.EnergyFlame;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.progress.book.BookText;
import com.sorcery.epicfightsorcery.progress.book.StepNode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * The Cursed Energy page: the fire and the five stages in a row above ({@link StageRow}), and under them the skills of cursed energy with what sets each
 * of them off. Everything is on one page, with no pages of its own to switch.
 * <p>
 * <b>For the time being</b> what the stages and the skills ask for is not settled; it comes together with the balance. Until then a stage is a number,
 * the open ones are today's steps of {@link com.sorcery.epicfightsorcery.progress.book.EnergyPage}, and the list names every skill the player has, with no locks.
 */
final class EnergyView {

    private static final int MARGIN = 10;

    /** The fire, smaller than it is drawn for: its middle and its size. */
    private static final int FIRE_X = 31;
    private static final int FIRE_Y = 58;
    private static final float FIRE_SIZE = 0.6F;

    /** Half a stage's pane. */
    private static final int HALF_WIDTH = 12;
    private static final int HALF_HEIGHT = 13;
    private static final int HERE_Y = 73;
    private static final int BESIDE_THE_FIRE = 58;
    private static final int KEY_LINE_Y = 94;
    private static final int RULE_Y = 105;
    private static final int SKILLS_Y = 109;
    private static final int SKILL_HEIGHT = 22;
    private static final int LINE = 9;
    private static final int[] COLUMNS = {10, 106, 198};
    /** The skills that need no key stand at the foot, one behind the other. */
    private static final int OTHERS_Y = 176;
    private static final int RIGHT = 290;
    private static final int GAP = 6;
    private static final int KEY_MOST = 90;
    /** The numbers are drawn twice as large as text. */
    private static final int LARGE = 2;
    private static final int NUMBER = 0xFFF6ECFF;
    private static final int NUMBER_CLOSED = 0xFF808084;
    private static final int DIGIT_WIDTH = 5;
    private static final int DIGIT_HEIGHT = 7;

    private record SkillLine(Component name, Component how) {}

    private final Font font;
    private final UiAccent accent;
    private final List<StepNode> stages;
    private final int open;
    private final int left;
    private final int top;
    private final List<SkillLine> withTheKey = new ArrayList<>();
    private final List<SkillLine> without = new ArrayList<>();

    /** @param stages the five stages as the book knows them; what is open comes first */
    EnergyView(Font font, UiAccent accent, List<StepNode> stages, int left, int top) {
        this.font = font;
        this.accent = accent;
        this.stages = stages;
        this.left = left;
        this.top = top;
        this.open = (int) stages.stream().takeWhile(stage -> stage.state() == StepNode.State.EARNED).count();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        for (EnergySkill skill : EnergySkill.values()) {
            if (skill.has(player) && !skill.isPartOfAnother() && skill.suits(SorceryPlayers.view(player).fightingStyle())) {
                (skill.comesWithTheKey() ? this.withTheKey : this.without)
                    .add(new SkillLine(Component.translatable(BookText.skillKey(skill.id())), Component.translatable(BookText.skillHowKey(skill.id()))));
            }
        }
    }

    void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        long now = Util.getMillis();
        this.drawFire(graphics, now);
        graphics.drawManaged(() -> StageRow.drawGlow(graphics::fill, this.left, this.top, this.open));
        int hovered = this.stageAt(mouseX, mouseY, now);
        for (int stage = 0; stage < this.stages.size(); stage++) {
            this.drawStage(graphics, stage, stage == hovered, now);
        }
        graphics.drawManaged(() -> StageRow.drawChains(graphics::fill, this.left, this.top, this.open, now));
        if (this.open > 0) {
            Component here = text("here");
            int middle = StageRow.x(this.open - 1, this.open) - this.font.width(here) / 2;
            graphics.drawString(this.font, here, this.left + Math.max(BESIDE_THE_FIRE, middle), this.top + HERE_Y, BookColors.GOLD, false);
        }
        this.drawSkills(graphics);
    }

    private void drawFire(GuiGraphics graphics, long now) {
        ClientEnergy energy = ClientEnergy.now();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(this.left + FIRE_X, this.top + FIRE_Y, 0.0F);
        pose.scale(FIRE_SIZE, FIRE_SIZE, 1.0F);
        graphics.drawManaged(() -> EnergyFlame.draw(graphics::fill, 0, 0, energy.fullness(), energy.focus(), now));
        pose.popPose();
    }

    private void drawStage(GuiGraphics graphics, int stage, boolean hovered, long now) {
        boolean isOpen = stage < this.open;
        int x = this.left + StageRow.x(stage, this.open);
        int y = this.top + StageRow.y(stage, this.open, now);
        BookPictures.stagePane(graphics, x, y, isOpen, hovered);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x - DIGIT_WIDTH * LARGE / 2.0F, y + StepArt.PANE_MIDDLE - DIGIT_HEIGHT * LARGE / 2.0F, 0.0F);
        pose.scale(LARGE, LARGE, 1.0F);
        graphics.drawString(this.font, String.valueOf(stage + 1), 0, 0, isOpen ? NUMBER : NUMBER_CLOSED, false);
        pose.popPose();
    }

    private void drawSkills(GuiGraphics graphics) {
        int y = this.top + KEY_LINE_Y;
        int x = this.write(graphics, text("skills"), this.left + MARGIN, y, BookColors.GOLD);
        x = this.write(graphics, text(SorceryConfig.ENERGY.keyToggle.get() ? "press" : "hold"), x, y, BookColors.TEXT_DIM);
        KeySign key = KeySign.of(SkillKeyClient.KEY);
        key.draw(graphics, this.font, x, y, KEY_MOST);
        this.write(graphics, text("then"), x + key.width(this.font, KEY_MOST) + GAP - 1, y, BookColors.TEXT_DIM);
        graphics.fill(this.left + MARGIN, this.top + RULE_Y, this.left + RIGHT, this.top + RULE_Y + 1, BookColors.RULE);

        for (int i = 0; i < this.withTheKey.size(); i++) {
            int column = this.left + COLUMNS[i % COLUMNS.length];
            int row = this.top + SKILLS_Y + i / COLUMNS.length * SKILL_HEIGHT;
            graphics.drawString(this.font, this.withTheKey.get(i).name(), column, row, BookColors.TEXT, false);
            graphics.drawString(this.font, this.withTheKey.get(i).how(), column, row + LINE, BookColors.CURSED_ENERGY, false);
        }
        if (this.without.isEmpty()) {
            return;
        }
        int line = this.top + OTHERS_Y;
        int start = this.write(graphics, text("without"), this.left + MARGIN, line, BookColors.TEXT_DIM);
        int at = start;
        for (SkillLine skill : this.without) {
            if (at > start && at + this.font.width(skill.name()) + GAP + this.font.width(skill.how()) > this.left + RIGHT) {
                at = start;
                line += LINE;
            }
            at = this.write(graphics, skill.name(), at, line, BookColors.TEXT);
            at = this.write(graphics, skill.how(), at, line, BookColors.CURSED_ENERGY) + GAP;
        }
    }

    /** @return where the next word begins */
    private int write(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(this.font, text, x, y, color, false);
        return x + this.font.width(text) + GAP;
    }

    private static Component text(String key) {
        return Component.translatable("book.epicfight_sorcery.energy." + key);
    }

    /** Draws the hint of the stage under the cursor: what an open one gives, what the next one asks for. A stage nobody can reach yet says nothing. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        int hovered = this.stageAt(mouseX, mouseY, Util.getMillis());
        if (hovered >= 0) {
            StepHint.of(this.font, this.accent, this.stages.get(hovered)).draw(graphics, mouseX, mouseY, screenWidth, screenHeight);
        }
    }

    /** The stage under the cursor that has something to say, or -1. */
    private int stageAt(int mouseX, int mouseY, long now) {
        for (int stage = 0; stage < this.stages.size(); stage++) {
            boolean over = Math.abs(mouseX - this.left - StageRow.x(stage, this.open)) <= HALF_WIDTH
                && Math.abs(mouseY - this.top - StageRow.y(stage, this.open, now)) <= HALF_HEIGHT;
            if (over && this.stages.get(stage).state() != StepNode.State.LOCKED) {
                return stage;
            }
        }
        return -1;
    }
}
