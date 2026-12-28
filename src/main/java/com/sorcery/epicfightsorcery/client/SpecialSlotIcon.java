package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.client.CooldownsShown.Cooling;
import com.sorcery.epicfightsorcery.client.book.CooldownArt;
import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.defense.StyleDefense;
import com.sorcery.epicfightsorcery.defense.ZoneReady;
import com.sorcery.epicfightsorcery.flash.FlashForesight;
import com.sorcery.epicfightsorcery.flash.FlashView;
import com.sorcery.epicfightsorcery.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.special.SpecialIcons;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialPress;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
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
 * <p>
 * A special that would be a Black Flash if he pressed now stands in a frame of black and red.
 * <p>
 * In the state after a Black Flash the special on the run shows what the Zone makes of it, unless the energy key is on ({@link FlashReady#iconInTheZone}).
 * <p>
 * While he blocks, the key is the Zone and no special, and so is the slot ({@link #drawZone}).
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

    /** For how many ticks the slot flashes when the Zone is there, and how white the first moment is. */
    private static final double FLASH = 2.0;
    private static final double FLASH_WHITE = 0.6;
    /** The frame of the window lies so far outside of the icon. */
    private static final int FRAME_OVER = 3;
    /** The frame around a special that would be a Black Flash if he pressed now. */
    private static final int FLASH_BLACK = 0xFF07050D;
    private static final int FLASH_RED = 0xFFD3122A;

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
        List<Cooling> cooling = cooling(slot.getExecutor().getOriginal(), partialTick);
        Optional<ZoneReady> zone = slot.isDisabled() ? Optional.empty() : ZoneReady.of(slot.getExecutor(), partialTick);
        FightingStyle style = SpecialPress.styleInHand(slot.getExecutor()).orElse(FightingStyle.DEFAULT);
        int since = slot.getExecutor().getOriginal().tickCount - begunAt;
        if (zone.isPresent()) {
            drawZone(graphics, style, zone.get(), since, x - SIGN_OVER, y - SIGN_OVER);
            SpecialCooldownView.drawOthers(graphics, style, cooling, x - SIGN_OVER, y - SIGN_OVER);
            return;
        }
        // None for the moment between a weapon leaving the hand and the slot being emptied: the skill's own icon.
        Optional<SpecialMove> shown = SpecialPress.moveShown(slot.getExecutor(), HeldKeys.now());
        Player player = slot.getExecutor().getOriginal();
        ResourceLocation icon = shown.map(move -> FlashReady.iconInTheZone(player, move).orElseGet(() -> SpecialIcons.of(move))).orElseGet(slot.getSkill()::getSkillTexture);
        Optional<Cooling> onSlot = cooling.stream().filter(one -> shown.filter(one.move()::equals).isPresent()).findFirst();
        boolean waits = onSlot.filter(Cooling::waits).isPresent();
        // In the block and after a parry the key is the Zone or the counter, and not this move.
        boolean works = !slot.isDisabled() && !StyleDefense.takesTheSpecialKey(slot.getExecutor()) && SpecialPress.moveNow(slot.getExecutor(), HeldKeys.now()).isPresent();
        drawWindow(graphics, style, SpecialWindow.stateOf(since, works), icon, works, waits, x - SIGN_OVER, y - SIGN_OVER);
        if (works && shown.filter(move -> isABlackFlashNow(player, move, style)).isPresent()) {
            drawBlackFlashFrame(graphics, x - SIGN_OVER, y - SIGN_OVER);
        }
        onSlot.ifPresent(one -> SpecialCooldownView.drawOnSlot(graphics, one.since(), one.left(), x - SIGN_OVER, y - SIGN_OVER));
        SpecialCooldownView.drawOthers(graphics, style, cooling.stream().filter(one -> !onSlot.filter(one::equals).isPresent()).toList(),
            x - SIGN_OVER, y - SIGN_OVER);
    }

    /** The energy key is on, and with a press now this special would be a Black Flash: his gauge is full, and still will be when the blow lands. */
    private static boolean isABlackFlashNow(Player player, SpecialMove move, FightingStyle style) {
        FlashView flash = SorceryPlayers.view(player).flash();
        long now = player.level().getGameTime();
        // A special of the Zone comes only when the Zone lasts until its blow, and the gauge stays full for as long as the Zone lasts.
        return FlashReady.comesNow(player, move) && (FlashReady.iconInTheZone(player, move).isPresent() ? flash.isLocked(now)
            : FlashForesight.isPromised(flash, now, move, style, SorceryConfig.SPECIAL::lengths));
    }

    /** A black frame with a red line in it, around the window of the style. */
    private static void drawBlackFlashFrame(GuiGraphics graphics, int x, int y) {
        for (int ring = 0; ring < 3; ring++) {
            int over = FRAME_OVER + ring;
            graphics.renderOutline(x - over, y - over, SIGN + 2 * over, SIGN + 2 * over, ring == 1 ? FLASH_RED : FLASH_BLACK);
        }
    }

    /** The window with a sign in it: in color while a press works, darker behind chains, else gray. */
    private static void drawWindow(GuiGraphics graphics, FightingStyle style, SpecialWindow.State state, ResourceLocation icon, boolean works, boolean waits, int x, int y) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        SpecialWindow.draw(graphics, style, state, x, y);
        float light = waits ? SpecialCooldownView.BEHIND_CHAINS : works ? 1.0F : GRAY_LIGHT;
        graphics.setColor(light, light, light, 1.0F);
        blit(graphics, works || waits ? BrawlerColour.ofIcon(icon) : DerivedTexture.of(icon, "gray", SpecialSlotIcon::gray), x, y, SIGN);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /**
     * The Zone of the style: gray while he waits behind his guard for a blow, in color with a lit frame and a short
     * flash while the key gives it, behind chains while it rests. {@code hud/ZoneArrows} says the same at the crosshair.
     */
    private static void drawZone(GuiGraphics graphics, FightingStyle style, ZoneReady zone, int sinceBegun, int x, int y) {
        SpecialWindow.State state = zone.isThere() ? SpecialWindow.State.USED : SpecialWindow.stateOf(sinceBegun, false);
        drawWindow(graphics, style, state, SpecialIcons.zone(style), zone.isThere(), zone.rests(), x, y);
        if (zone.isThere() && zone.since() < FLASH && !Minecraft.getInstance().options.hideLightningFlash().get()) {
            int white = (int) Math.round(255.0 * FLASH_WHITE * (1.0 - zone.since() / FLASH));
            graphics.fill(x - FRAME_OVER, y - FRAME_OVER, x + SIGN + FRAME_OVER, y + SIGN + FRAME_OVER, white << 24 | 0xFFFFFF);
        }
        if (zone.restLeft() > -CooldownArt.OVER) {
            SpecialCooldownView.drawOnSlot(graphics, zone.restSince(), zone.restLeft(), x, y);
        }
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
