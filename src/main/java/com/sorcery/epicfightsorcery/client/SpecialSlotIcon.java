package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.client.CooldownsShown.Cooling;
import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.defense.StyleDefense;
import com.sorcery.epicfightsorcery.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.special.SpecialIcons;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.skill.SkillContainer;

/**
 * Draws the slot of the special moves: the icon of the move a press gives now, with the movement
 * key that is held, in its own colors while a press works and gray while it does not. It stands in
 * a window in the color of the style ({@link SpecialWindow}), which lights up for a moment when the move begins.
 * <p>
 * Epic Fight's own drawing is not used. In 21.17.3 it paints a skill that is ready blue, which makes
 * the four styles look alike, and leaves one that is not in full color. Since nothing of it is
 * called, a newer Epic Fight that draws its icons differently changes nothing here.
 * <p>
 * A move on cooldown stands behind chains, with the seconds left ({@link SpecialCooldownView}).
 */
public final class SpecialSlotIcon {
    private SpecialSlotIcon() {}

    /** The sign with its dark edge: one pixel more than Epic Fight's slot of 32 on every side. */
    private static final int SIGN = 34;
    private static final int SIGN_OVER = 1;

    /** The player's age in ticks when a move last began. Only one player is on this screen. */
    private static int begunAt = Integer.MIN_VALUE / 2;

    private static final CooldownsShown COOLDOWNS = new CooldownsShown();
    /** Whose cooldowns those are. */
    private static WeakReference<Player> cooldownsOf = new WeakReference<>(null);

    /** A gray icon is also darker, so that it does not read as a white sign. */
    private static final float GRAY_LIGHT = 0.8F;

    /** The server has begun a special of the player on this screen. */
    public static void begun(SkillContainer slot) {
        begunAt = slot.getExecutor().getOriginal().tickCount;
    }

    /** The moves to draw as waiting, the newest first. */
    private static List<Cooling> cooling(Player player, float partialTick) {
        if (cooldownsOf.get() != player) {
            cooldownsOf = new WeakReference<>(player);
            COOLDOWNS.forget();
        }
        return COOLDOWNS.show(SpecialCooldowns.of(player), player.level().getGameTime(), partialTick);
    }

    /**
     * What the slot takes of the screen: its window, and over it the row of the moves that wait.
     *
     * @param x where Epic Fight puts the icon; y the same for its upper edge
     */
    public static HudBox room(int x, int y) {
        int above = SpecialCooldownView.GAP_TO_SLOT + SpecialCooldownView.SMALL;
        return new HudBox(x - SIGN_OVER - SpecialWindow.ICON, y - SIGN_OVER - SpecialWindow.ICON - above, SpecialWindow.SIZE, SpecialWindow.SIZE + above);
    }

    /** Called in every frame while the skill is in the slot. The slot's sliding in and out is in the pose already. */
    public static void draw(SkillContainer slot, GuiGraphics graphics, int x, int y, float partialTick) {
        // None for the moment between a weapon leaving the hand and the slot being emptied: the skill's own icon.
        Optional<SpecialMove> shown = SpecialMoves.moveShown(slot.getExecutor(), HeldKeys.now());
        FightingStyle style = SpecialMoves.styleInHand(slot.getExecutor()).orElse(FightingStyle.DEFAULT);
        ResourceLocation icon = shown.map(SpecialIcons::of).orElseGet(slot.getSkill()::getSkillTexture);
        List<Cooling> cooling = cooling(slot.getExecutor().getOriginal(), partialTick);
        Optional<Cooling> onSlot = cooling.stream().filter(one -> shown.filter(one.move()::equals).isPresent()).findFirst();
        boolean waits = onSlot.filter(Cooling::waits).isPresent();
        // In the block and after a parry the key is the Zone or the counter, and not this move.
        boolean works = !slot.isDisabled() && !StyleDefense.takesTheSpecialKey(slot.getExecutor()) && SpecialMoves.moveNow(slot.getExecutor(), HeldKeys.now()).isPresent();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int since = slot.getExecutor().getOriginal().tickCount - begunAt;
        SpecialWindow.draw(graphics, style, SpecialWindow.stateOf(since, works), x - SIGN_OVER, y - SIGN_OVER);
        float light = waits ? SpecialCooldownView.BEHIND_CHAINS : works ? 1.0F : GRAY_LIGHT;
        graphics.setColor(light, light, light, 1.0F);
        ResourceLocation sign = works || waits ? icon : DerivedTexture.of(icon, "gray", SpecialSlotIcon::gray);
        blit(graphics, sign, x - SIGN_OVER, y - SIGN_OVER, SIGN);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        onSlot.ifPresent(one -> SpecialCooldownView.drawOnSlot(graphics, one, x - SIGN_OVER, y - SIGN_OVER));
        SpecialCooldownView.drawOthers(graphics, style, cooling.stream().filter(one -> !onSlot.filter(one::equals).isPresent()).toList(),
            x - SIGN_OVER, y - SIGN_OVER);
    }

    /** The whole picture, whatever its size: from 0, 0 one whole of one whole. */
    private static void blit(GuiGraphics graphics, ResourceLocation picture, int x, int y, int size) {
        graphics.blit(picture, x, y, size, size, 0.0F, 0.0F, 1, 1, 1, 1);
    }

    private static NativeImage gray(NativeImage icon) {
        icon.applyToAllPixels(IconLook::gray);
        return icon;
    }
}
